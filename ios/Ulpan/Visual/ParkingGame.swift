import SwiftUI

struct ParkingMove: Decodable, Equatable, Sendable {
    let car, steps: Int

    init(_ car: Int, _ steps: Int) { self.car = car; self.steps = steps }

    init(from decoder: Decoder) throws {
        var row = try decoder.unkeyedContainer()
        car = try row.decode(Int.self)
        steps = try row.decode(Int.self)
    }
}

struct ParkingCar: Decodable, Sendable {
    let x, y, length: Int
    let vertical: Bool
    /// One bit per occupied square of the lot, for every possible position on this lane.
    let masks: [UInt64]

    init(from decoder: Decoder) throws {
        var row = try decoder.unkeyedContainer()
        let x = try row.decode(Int.self), y = try row.decode(Int.self)
        let length = try row.decode(Int.self), vertical = try row.decode(Int.self) == 1
        self.x = x
        self.y = y
        self.length = length
        self.vertical = vertical
        let lane = vertical ? x : 6 * y, stride = vertical ? 6 : 1
        masks = (0...(6 - length)).map { position in
            var mask: UInt64 = 0
            for i in 0..<length { mask |= 1 << (lane + (position + i) * stride) }
            return mask
        }
    }

    var start: Int { vertical ? y : x }
    func direction(_ sign: Int) -> String {
        if vertical { return sign < 0 ? "למעלה" : "למטה" }
        return sign < 0 ? "שמאלה" : "ימינה"
    }
}

struct ParkingLot: Decodable, Sendable {
    let cars: [ParkingCar]
    let moves: [ParkingMove]

    /// Three bits hold the changing coordinate of each car. Its lane and orientation are fixed.
    var start: UInt64 {
        cars.indices.reduce(UInt64(0)) { $0 | (UInt64(cars[$1].start) << ($1 * 3)) }
    }

    var signature: String {
        cars.map { "\($0.x),\($0.y),\($0.length),\($0.vertical)" }.joined(separator: "/")
    }

    func position(_ car: Int, in state: UInt64) -> Int { Int((state >> (car * 3)) & 7) }
    func solved(_ state: UInt64) -> Bool { position(0, in: state) + cars[0].length == 6 }

    private func occupied(_ state: UInt64) -> UInt64 {
        cars.indices.reduce(UInt64(0)) { $0 | cars[$1].masks[position($1, in: state)] }
    }

    /// Check every intermediate position. A free space beyond a blocker is unreachable.
    private func limits(_ car: Int, _ state: UInt64, _ occupied: UInt64) -> ClosedRange<Int> {
        let masks = cars[car].masks
        let origin = position(car, in: state)
        let obstacles = occupied & ~masks[origin]
        var low = origin, high = origin
        while low > 0 && masks[low - 1] & obstacles == 0 { low -= 1 }
        while high + 1 < masks.count && masks[high + 1] & obstacles == 0 { high += 1 }
        return (low - origin)...(high - origin)
    }

    func limits(_ car: Int, in state: UInt64) -> ClosedRange<Int> {
        limits(car, state, occupied(state))
    }

    private func replacing(_ car: Int, _ position: Int, in state: UInt64) -> UInt64 {
        let shift = car * 3
        return (state & ~(UInt64(7) << shift)) | (UInt64(position) << shift)
    }

    func applying(_ move: ParkingMove, to state: UInt64) -> UInt64? {
        guard !solved(state), cars.indices.contains(move.car), move.steps != 0,
              limits(move.car, in: state).contains(move.steps) else { return nil }
        return replacing(move.car, position(move.car, in: state) + move.steps, in: state)
    }

    /// A slide of any distance is one edge. Parent links recover a shortest route even after detours.
    func shortest(from state: UInt64) -> [ParkingMove]? {
        if solved(state) { return [] }
        var queue: [(state: UInt64, parent: Int, via: ParkingMove)] = [(state, -1, ParkingMove(0, 0))]
        var seen: Set<UInt64> = [state]
        var head = 0
        while head < queue.count {
            if Task.isCancelled { return nil }
            let current = queue[head].state
            let blocked = occupied(current)
            for car in cars.indices {
                let origin = position(car, in: current)
                for steps in limits(car, current, blocked) where steps != 0 {
                    let next = replacing(car, origin + steps, in: current)
                    guard seen.insert(next).inserted else { continue }
                    let move = ParkingMove(car, steps)
                    if solved(next) {
                        var path = [move]
                        var index = head
                        while index > 0 {
                            path.append(queue[index].via)
                            index = queue[index].parent
                        }
                        return Array(path.reversed())
                    }
                    queue.append((next, head, move))
                }
            }
            head += 1
        }
        return nil
    }
}

struct ParkingBook: Decodable {
    let boards: [ParkingLot]

    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "parking", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let pack = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("Missing parking lots")
        }
        return pack
    }()

    func pool(_ level: Level) -> [ParkingLot] {
        let lengths: ClosedRange<Int>
        switch level {
        case .baby: return []
        case .little: lengths = 2...3
        case .big: lengths = 4...6
        case .teen: lengths = 7...11
        }
        return boards.filter { lengths.contains($0.moves.count) }
    }

    func deal(_ level: Level) -> [ParkingLot] {
        let lots = pool(level).shuffled()
        return lots.prefix(4).sorted { $0.moves.count < $1.moves.count }
    }
}

struct ParkingRound {
    static let question = "פנו דרך למכונית האדומה"
    let lot: ParkingLot
    private(set) var state: UInt64
    private(set) var history = [UInt64]()
    private(set) var selected = 0

    init(_ lot: ParkingLot) {
        self.lot = lot
        state = lot.start
    }

    var complete: Bool { lot.solved(state) }

    func position(_ car: Int) -> Int { lot.position(car, in: state) }

    func rect(_ car: Int, unit: CGFloat, offset: CGFloat = 0) -> CGRect {
        let vehicle = lot.cars[car]
        let moving = CGFloat(position(car)) + offset
        let x = vehicle.vertical ? CGFloat(vehicle.x) : moving
        let y = vehicle.vertical ? moving : CGFloat(vehicle.y)
        return CGRect(x: x * unit, y: y * unit, width: CGFloat(vehicle.vertical ? 1 : vehicle.length) * unit,
                      height: CGFloat(vehicle.vertical ? vehicle.length : 1) * unit)
    }

    func travel(_ car: Int, translation: CGSize, unit: CGFloat) -> CGFloat {
        guard !complete, unit > 0 else { return 0 }
        let distance = (lot.cars[car].vertical ? translation.height : translation.width) / unit
        let range = lot.limits(car, in: state)
        return min(max(distance, CGFloat(range.lowerBound)), CGFloat(range.upperBound))
    }

    mutating func select(_ car: Int) {
        guard !complete, lot.cars.indices.contains(car) else { return }
        selected = car
    }

    @discardableResult
    mutating func slide(_ move: ParkingMove) -> Bool {
        guard let next = lot.applying(move, to: state) else { return false }
        history.append(state)
        state = next
        selected = move.car
        return true
    }

    mutating func undo() {
        if let previous = history.popLast() { state = previous }
    }

    mutating func reset() {
        state = lot.start
        history.removeAll()
        selected = 0
    }
}

/// The drawing is in car-local units. Only the artwork's coordinate system turns for a vertical car.
private struct ParkingVehicle: View {
    static let colors = ["E53935", "40BCD8", "FFC447", "9482EB", "55CD90", "F69349", "4F9CFA",
                         "D38BCA", "B0D551", "EADABD", "49C5BA", "EBB05D", "B5BCD7"]

    let index: Int
    let car: ParkingCar
    let selected, suggested: Bool

    var body: some View {
        Canvas { context, size in
            let unit = min(size.width, size.height)
            if car.vertical {
                context.translateBy(x: unit, y: 0)
                context.rotate(by: .degrees(90))
            }
            context.scaleBy(x: unit, y: unit)
            let end = CGFloat(car.length)
            let paint = Color(hex: Self.colors[index % Self.colors.count])
            let rubber = Color(hex: "132B39")
            func box(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ r: CGFloat) -> Path {
                Path(roundedRect: CGRect(x: x, y: y, width: w, height: h), cornerRadius: r)
            }
            let frame = box(0.075, 0.089, end - 0.15, 0.822, 0.207)
            context.fill(box(0.105, 0.14, end - 0.13, 0.82, 0.21), with: .color(.black.opacity(0.36)))
            for x in [CGFloat(0.27), end - 0.55] {
                for y in [CGFloat(0.025), 0.84] {
                    context.fill(box(x, y, 0.28, 0.135, 0.043), with: .color(rubber))
                }
            }
            context.fill(frame, with: .color(paint))
            context.fill(frame, with: .linearGradient(
                Gradient(colors: [.white.opacity(0.42), .clear, .clear, .black.opacity(0.24)]),
                startPoint: CGPoint(x: 0, y: 0.06), endPoint: CGPoint(x: 0, y: 0.93)))
            context.stroke(frame, with: .color(rubber), lineWidth: 0.034)

            // A long vehicle has a cargo roof behind its cab. Short cars have a rear window.
            if car.length == 3 {
                let roof = box(0.14, 0.152, 1.52, 0.696, 0.115)
                context.fill(roof, with: .color(.white.opacity(0.22)))
                context.stroke(roof, with: .color(rubber.opacity(0.34)), lineWidth: 0.025)
                for i in 0..<4 {
                    let y = 0.26 + CGFloat(i) * 0.15
                    context.fill(box(0.27, y, 1.25, 0.05, 0.025), with: .color(.white.opacity(0.48)))
                }
            } else {
                let rear = box(0.265, 0.21, 0.38, 0.58, 0.105)
                context.fill(rear, with: .color(rubber))
                context.fill(box(0.31, 0.255, 0.27, 0.49, 0.082), with: .color(Color(hex: "456A81")))
            }

            let cabin = end - 1.37
            for y in [CGFloat(0.13), 0.767] {
                context.fill(box(cabin, y, 0.75, 0.103, 0.047), with: .color(rubber))
            }
            context.fill(box(cabin, 0.24, 0.54, 0.52, 0.073), with: .color(.white.opacity(0.25)))
            var glass = Path()
            glass.move(to: CGPoint(x: end - 0.83, y: 0.21))
            glass.addLine(to: CGPoint(x: end - 0.55, y: 0.165))
            glass.addQuadCurve(to: CGPoint(x: end - 0.55, y: 0.835), control: CGPoint(x: end - 0.41, y: 0.5))
            glass.addLine(to: CGPoint(x: end - 0.83, y: 0.79))
            glass.closeSubpath()
            context.fill(glass, with: .linearGradient(Gradient(colors: [Color(hex: "80CDE1"), rubber]),
                                                      startPoint: CGPoint(x: end - 0.64, y: 0.15),
                                                      endPoint: CGPoint(x: end - 0.64, y: 0.8)))
            context.stroke(glass, with: .color(rubber), style: StrokeStyle(lineWidth: 0.034, lineJoin: .round))
            var shine = Path()
            shine.move(to: CGPoint(x: end - 0.765, y: 0.46))
            shine.addLine(to: CGPoint(x: end - 0.57, y: 0.31))
            context.stroke(shine, with: .color(.white.opacity(0.67)), style: StrokeStyle(lineWidth: 0.048, lineCap: .round))
            for y in [CGFloat(0.204), 0.654] {
                let lamp = box(end - 0.211, y, 0.106, 0.141, 0.047)
                context.fill(lamp, with: .color(Color(hex: "FFFFD2")))
                context.stroke(lamp, with: .color(rubber.opacity(0.5)), lineWidth: 0.018)
                context.fill(box(0.084, y, 0.071, 0.141, 0.032), with: .color(Color(hex: "B8292C")))
            }
            if index == 0 {
                var arrow = Path()
                arrow.move(to: CGPoint(x: 0.73, y: 0.5))
                arrow.addLine(to: CGPoint(x: 1.07, y: 0.5))
                arrow.move(to: CGPoint(x: 0.939, y: 0.38))
                arrow.addLine(to: CGPoint(x: 1.07, y: 0.5))
                arrow.addLine(to: CGPoint(x: 0.939, y: 0.62))
                context.stroke(arrow, with: .color(.white), style: StrokeStyle(lineWidth: 0.07, lineCap: .round, lineJoin: .round))
            }
            if selected || suggested {
                let halo = box(0.032, 0.043, end - 0.064, 0.914, 0.235)
                context.stroke(halo, with: .color(suggested ? Color(hex: "FFDF58") : .white), lineWidth: 0.065)
            }
        }
    }
}

/// A one-cell opening in the curb and an arrow remain visible beyond the right edge.
private struct ParkingSurface: View {
    let exitRow: Int
    let unit: CGFloat

    var body: some View {
        Canvas { context, _ in
            context.translateBy(x: unit * 0.16, y: unit * 0.16)
            context.scaleBy(x: unit, y: unit)
            let road = Path(roundedRect: CGRect(x: -0.12, y: -0.12, width: 6.24, height: 6.24), cornerRadius: 0.16)
            context.fill(road, with: .linearGradient(Gradient(colors: [Color(hex: "557277"), Color(hex: "30464F")]),
                                                      startPoint: .zero, endPoint: CGPoint(x: 6, y: 6)))
            context.stroke(road, with: .color(Color(hex: "1D3F41")), lineWidth: 0.056)
            let exit = CGFloat(exitRow)
            context.fill(Path(CGRect(x: 0, y: exit, width: 6, height: 1)), with: .color(.white.opacity(0.09)))
            var grid = Path()
            for v in 1..<6 {
                let n = CGFloat(v)
                grid.move(to: CGPoint(x: n, y: 0))
                grid.addLine(to: CGPoint(x: n, y: 6))
                grid.move(to: CGPoint(x: 0, y: n))
                grid.addLine(to: CGPoint(x: 6, y: n))
            }
            context.stroke(grid, with: .color(.white.opacity(0.52)),
                           style: StrokeStyle(lineWidth: 0.024, lineCap: .round, dash: [0.13, 0.12]))
            for i in 0..<12 {
                let n = CGFloat(i) / 2
                let stripe = i.isMultiple(of: 2) ? Color(hex: "FFCA58") : Color(hex: "FFF5DF")
                for edge in [CGFloat(-0.103), 6.007] {
                    context.fill(Path(CGRect(x: n, y: edge, width: 0.5, height: 0.096)), with: .color(stripe))
                    if edge < 0 || i / 2 != exitRow {
                        context.fill(Path(CGRect(x: edge, y: n, width: 0.096, height: 0.5)), with: .color(stripe))
                    }
                }
            }
            for i in 0..<6 {
                let left = CGFloat(i) + 0.385
                var mark = Path()
                mark.move(to: CGPoint(x: left, y: exit + 0.325))
                mark.addLine(to: CGPoint(x: left + 0.2, y: exit + 0.5))
                mark.addLine(to: CGPoint(x: left, y: exit + 0.675))
                context.stroke(mark, with: .color(.white.opacity(0.42)),
                               style: StrokeStyle(lineWidth: 0.068, lineCap: .round, lineJoin: .round))
            }
            let sign = Path(roundedRect: CGRect(x: 6, y: exit, width: 0.89, height: 1), cornerRadius: 0.1)
            context.fill(sign, with: .color(Color(hex: "078363")))
            var arrow = Path()
            arrow.move(to: CGPoint(x: 6.11, y: exit + 0.5))
            arrow.addLine(to: CGPoint(x: 6.73, y: exit + 0.5))
            arrow.move(to: CGPoint(x: 6.48, y: exit + 0.25))
            arrow.addLine(to: CGPoint(x: 6.73, y: exit + 0.5))
            arrow.addLine(to: CGPoint(x: 6.48, y: exit + 0.75))
            context.stroke(arrow, with: .color(.white), style: StrokeStyle(lineWidth: 0.103, lineCap: .round, lineJoin: .round))
        }
    }
}

struct ParkingGame: View {
    @ObservedObject var s: GameSession
    @State private var lots = [ParkingLot]()

    var body: some View {
        ZStack {
            if lots.indices.contains(s.stage) {
                ParkingBoard(s: s, round: ParkingRound(lots[s.stage]), total: lots.count).id(s.stage)
            }
        }
        .onAppear {
            guard lots.isEmpty else { return }
            lots = DealHistory.dealRounds(key: "PARKING:\(s.level.rawValue)", signature: \.signature) {
                ParkingBook.shared.deal(s.level)
            }
        }
    }
}

private struct ParkingBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ParkingRound
    let total: Int
    @GestureState private var drag: (car: Int, offset: CGFloat)? = nil
    @State private var guidance: ParkingMove?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var suggested: ParkingMove? { s.hint && drag == nil ? guidance : nil }
    private var selected: Int { drag?.car ?? round.selected }
    private var enabled: Bool { !s.solved && drag == nil }
    private var animation: Animation? { reduceMotion ? nil : .easeOut(duration: 0.16) }

    var body: some View {
        GeometryReader { space in
            let size = space.size
            if size.width > 440 && size.width > size.height * 1.35 {
                let panel = min(320, size.width * 0.38)
                HStack(spacing: 12) {
                    board(CGSize(width: size.width - panel - 12, height: size.height))
                    controls.frame(width: panel)
                }
                .frame(width: size.width, height: size.height)
            } else {
                VStack(spacing: 8) {
                    GeometryReader { area in
                        board(area.size).frame(width: area.size.width, height: area.size.height)
                    }
                    controls.frame(maxWidth: 440)
                }
            }
        }
        .frame(maxWidth: 1080, maxHeight: 900)
        .onAppear {
            s.begin(total: total, question: ParkingRound.question,
                    source: "גררו כל מכונית לאורך המסלול שלה או בחרו בה ולחצו על חץ",
                    hint: true, hintDuration: 5.5)
            s.onNumber = select
        }
        .task(id: s.hint ? round.state : nil) {
            guidance = nil
            guard s.hint, !s.solved else { return }
            let lot = round.lot, current = round.state
            let search = Task.detached(priority: .userInitiated) { lot.shortest(from: current)?.first }
            let move = await withTaskCancellationHandler {
                await search.value
            } onCancel: {
                search.cancel()
            }
            guard !Task.isCancelled, current == round.state, s.hint else { return }
            guidance = move
            if let move { round.select(move.car) }
        }
    }

    private var status: String {
        if s.solved { return "המכונית הגיעה ליציאה!" }
        if let step = suggested {
            let amount = abs(step.steps) == 1 ? "משבצת אחת" : "\(abs(step.steps)) משבצות"
            return "הזיזו \(amount) \(round.lot.cars[step.car].direction(step.steps))"
        }
        if round.lot.limits(selected, in: round.state) == (0...0) { return "המכונית חסומה" }
        if round.history.isEmpty { return "הגיעו אל החץ הירוק" }
        return "מספר המהלכים \(round.history.count)"
    }

    private var controls: some View {
        let ready = enabled && !round.history.isEmpty
        return VStack(spacing: 7) {
            Text(status).font(.perek(.headline, .bold)).foregroundStyle(Color.ink)
                .lineLimit(1).minimumScaleFactor(0.68)
            HStack(spacing: 6) {
                direction(-1)
                direction(1)
            }
            .environment(\.layoutDirection, .leftToRight)
            HStack(spacing: 6) {
                PuzzleCommand(s: s, name: PuzzleCommand.back, ready: ready, id: "parking-undo") {
                    guard ready else { return }
                    s.dismissHint()
                    withAnimation(animation) { round.undo() }
                }
                PuzzleCommand(s: s, name: PuzzleCommand.restart, color: "FDE9BF", ready: ready, id: "parking-restart") {
                    guard ready else { return }
                    s.dismissHint()
                    round.reset()
                }
            }
            .frame(height: 44)
            .disabled(!ready).allowsHitTesting(ready)
        }
    }

    private func direction(_ sign: Int) -> some View {
        let index = selected
        let car = round.lot.cars[index]
        let name = car.direction(sign)
        let icon = car.vertical ? (sign < 0 ? "arrow.up" : "arrow.down") : (sign < 0 ? "arrow.left" : "arrow.right")
        let ready = enabled && round.lot.limits(index, in: round.state).contains(sign)
        return Button {
            if ready { slide(ParkingMove(index, sign)) }
        } label: {
            HStack(spacing: 6) {
                Image(systemName: icon).font(.headline.bold())
                Text(name).font(.perek(.headline, .bold)).lineLimit(1).minimumScaleFactor(0.72)
            }
            .frame(maxWidth: .infinity, minHeight: 44)
            .foregroundStyle(ready ? Color.white : Color.ink.opacity(0.55))
            .background(ready ? Color.tealGame : Color(hex: "EEE9DA"), in: RoundedRectangle(cornerRadius: 15))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) }))
        .disabled(!ready).allowsHitTesting(ready)
        .accessibilityLabel(name)
        .accessibilityIdentifier(sign < 0 ? "parking-back" : "parking-forward")
    }

    private func board(_ size: CGSize) -> some View {
        let unit = max(1, min(size.width / 7.06, size.height / 6.32))
        return ZStack(alignment: .topLeading) {
            ParkingSurface(exitRow: round.lot.cars[0].y, unit: unit).accessibilityHidden(true)
            ForEach(round.lot.cars.indices, id: \.self) { index in
                vehicle(index, unit: unit)
            }
            if let step = suggested { hint(step, unit: unit) }
        }
        .frame(width: unit * 7.06, height: unit * 6.32)
        .coordinateSpace(name: "parking")
        .environment(\.layoutDirection, .leftToRight)
        .accessibilityIdentifier("parking-grid")
    }

    private func vehicle(_ index: Int, unit: CGFloat) -> some View {
        let car = round.lot.cars[index]
        let active = drag?.car == index
        let bounds = round.rect(index, unit: unit, offset: active ? drag?.offset ?? 0 : 0)
        let name = index == 0 ? "מכונית אדומה" : "מכונית"
        let lane = car.vertical ? "אנכית" : "אופקית"
        let gesture = DragGesture(minimumDistance: 5, coordinateSpace: .named("parking"))
            .updating($drag) { value, held, _ in
                held = (index, round.travel(index, translation: value.translation, unit: unit))
            }
            .onEnded { value in
                let distance = round.travel(index, translation: value.translation, unit: unit)
                let steps = Int(distance.rounded())
                if steps != 0 { slide(ParkingMove(index, steps)) }
                else if round.selected != index { select(index) }
            }
        return Button { select(index) } label: {
            ParkingVehicle(index: index, car: car, selected: selected == index, suggested: suggested?.car == index)
                .frame(width: bounds.width, height: bounds.height)
                .contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(gesture), preview: { s.reader.preview(name) }))
        .disabled(s.solved).allowsHitTesting(!s.solved)
        .accessibilityLabel("\(name), \(lane), שורה \(Int(bounds.minY / unit + 0.5) + 1), עמודה \(Int(bounds.minX / unit + 0.5) + 1) משמאל")
        .accessibilityValue(suggested?.car == index ? status : "")
        .accessibilityAddTraits(selected == index ? .isSelected : [])
        .accessibilityIdentifier("parking-car-\(index)")
        .position(x: bounds.midX + 0.16 * unit, y: bounds.midY + 0.16 * unit)
        .zIndex(active ? 2 : 1)
    }

    private func hint(_ move: ParkingMove, unit: CGFloat) -> some View {
        Canvas { context, _ in
            context.translateBy(x: 0.16 * unit, y: 0.16 * unit)
            let start = round.rect(move.car, unit: unit)
            let end = round.rect(move.car, unit: unit, offset: CGFloat(move.steps))
            let line = Color(hex: "FFDF58")
            let inset = 0.07 * unit
            let outline = Path(roundedRect: end.insetBy(dx: inset, dy: inset), cornerRadius: 0.2 * unit)
            context.fill(outline, with: .color(line.opacity(0.18)))
            context.stroke(outline, with: .color(line), style: StrokeStyle(lineWidth: 2.5, dash: [5, 4]))
            let direction: CGFloat = move.steps < 0 ? -1 : 1
            let vertical = round.lot.cars[move.car].vertical
            let dx: CGFloat = vertical ? 0 : direction
            let dy: CGFloat = vertical ? direction : 0
            let tip = CGPoint(x: end.midX, y: end.midY)
            var arrow = Path()
            arrow.move(to: CGPoint(x: start.midX, y: start.midY))
            arrow.addLine(to: tip)
            for sign in [CGFloat(-1), 1] {
                arrow.move(to: tip)
                arrow.addLine(to: CGPoint(x: tip.x - unit * (dx * 0.28 + dy * sign * 0.2),
                                          y: tip.y - unit * (dy * 0.28 + dx * sign * 0.2)))
            }
            context.stroke(arrow, with: .color(.ink), style: StrokeStyle(lineWidth: unit * 0.18, lineCap: .round))
            context.stroke(arrow, with: .color(line), style: StrokeStyle(lineWidth: unit * 0.094, lineCap: .round))
        }
        .zIndex(3).allowsHitTesting(false).accessibilityHidden(true)
    }

    private func select(_ index: Int) {
        guard !s.solved, round.lot.cars.indices.contains(index) else { return }
        s.dismissHint()
        round.select(index)
        s.reader.preview(index == 0 ? "מכונית אדומה" : "מכונית")
    }

    private func slide(_ move: ParkingMove) {
        guard !s.solved else { return }
        s.dismissHint()
        withAnimation(animation) { _ = round.slide(move) }
        if round.complete { s.answer(true) }
    }
}
