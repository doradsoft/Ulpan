import SwiftUI

/// One round of road safety. Keep in sync with Compose.
enum RoadTask {
    case cross(Crossing), signs(SignStreets), press(SignPress), priority(Junction)

    var key: String {
        switch self {
        case .cross(let round): "\(round.spots.map(\.rawValue)):\(round.bike)"
        case .signs(let round): "\(round.signs.map(\.rawValue))"
        case .press(let round): "\(round.order.rawValue)"
        case .priority(let round): "\(round.id):\(round.turn)"
        }
    }

    static func deal(level: Level) -> [RoadTask] {
        var used = Set<RoadSign>()
        func street(_ spots: [RoadSpot], bike: Bool = false) -> RoadTask { .cross(Crossing(spots: spots.shuffled(), bike: bike)) }
        func signs(_ pool: [RoadSign], _ count: Int) -> RoadTask {
            let signs = Array(pool.filter { !used.contains($0) }.shuffled().prefix(count))
            used.formUnion(signs)
            return .signs(SignStreets(signs: signs, tray: signs.shuffled()))
        }
        switch level {
        case .baby:
            return [street([.light]), street([.light, .parked]), street([.light, .bus]), street([.light, .parked, .bus])]
        case .big:
            let press = SignPress.deal(count: 3).map { RoadTask.press($0) }
            let pool = RoadSign.allCases.filter { $0 != .noStopping }
            return [press[0], street([.zebra, .parked, .bus], bike: true), press[1], signs(pool, 4), press[2]]
        case .teen:
            let junctions = Junction.deal(count: 4).map { RoadTask.priority($0) }
            return Array(junctions.prefix(2)) + [signs(Array(RoadSign.allCases.dropFirst(4)), 6)] + Array(junctions.suffix(2))
        default:
            let simple = Array(RoadSign.allCases.prefix(6))
            return [street([.light, .parked]), signs(simple, 3), street([.zebra, .bus]), signs(simple, 3), street([.zebra, .parked, .bus])]
        }
    }
}

struct RoadGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [RoadTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        // Left and right are places in the street, so the boards do not follow the direction of the text.
        .environment(\.layoutDirection, .leftToRight)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "ROAD_SAFETY:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    RoadTask.deal(level: s.level)
                }
            }
        }
    }

    @ViewBuilder private func board(_ task: RoadTask) -> some View {
        switch task {
        case .cross(let round): CrossBoard(s: s, round: round, total: rounds.count)
        case .signs(let round): SignBoard(s: s, round: round, total: rounds.count)
        case .press(let round): PressBoard(s: s, round: round, total: rounds.count)
        case .priority(let round): JunctionBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String, _ width: CGFloat, _ height: CGFloat? = nil) -> some View {
    if let image = Art.load("object_\(name)") {
        Image(uiImage: image).resizable().scaledToFit().frame(width: width, height: height ?? width)
    }
}

/// What the last mistake was about, above a street.
private struct RuleSign: View {
    let text: String

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 14)
        Text(text).font(.custom("Assistant-ExtraLight", size: 20).weight(.bold)).foregroundStyle(Color.ink).multilineTextAlignment(.center)
            .padding(.horizontal, 12).padding(.vertical, 5)
            .background(.white, in: shape).overlay(shape.stroke(Color(hex: "D3202B"), lineWidth: 3))
            .padding(8).frame(maxHeight: .infinity, alignment: .top)
            .allowsHitTesting(false).accessibilityIdentifier("rule")
    }
}

// MARK: - Crossing

/// The places where somebody could step on the road.
enum RoadSpot: Int, CaseIterable {
    case zebra, light, parked, bus

    var name: String { ["מעבר חצייה", "מעבר עם רמזור", "בין מכוניות חונות", "ליד אוטובוס"][rawValue] }
    var safe: Bool { self == .zebra || self == .light }
}

/// A living street. The player chooses where to cross, looks both ways where there is no light, and goes when the road is clear.
/// Small children cross with their father, and only the bigger boy with the bike is alone.
struct Crossing {
    static let question = "חוצים בבטחה"
    static let done = "הגענו בשלום"
    static let hiddenRule = "הנהגים לא רואים אותנו כאן"
    static let redRule = "באדום עומדים"
    static let carsRule = "מחכים שהכביש יתפנה"
    static let lookRule = "מסתכלים שמאלה, ימינה ושוב שמאלה"
    static let bikeRule = "יורדים מהאופניים"
    static let left = "שמאלה", right = "ימינה", go = "חוצים!", down = "יורדים"
    /// Seconds in one round of the traffic.
    static let cycle: Double = 9

    let spots: [RoadSpot]
    let bike: Bool
    /// Where the walkers stand, or nil before the player chose.
    private(set) var at: Int?
    private(set) var looks = [Bool]()
    private(set) var walking: Bool
    private(set) var told: String?

    init(spots: [RoadSpot], bike: Bool) {
        self.spots = spots
        self.bike = bike
        at = spots.count == 1 ? 0 : nil
        walking = !bike
    }

    var safeSpot: Int { spots.firstIndex { $0.safe } ?? 0 }
    var light: Bool { spots[safeSpot] == .light }
    var seen: Bool { light || looks.count == 3 }
    var source: String { spots.count > 1 ? "איפה הכי בטוח לחצות? הקישו על המקום" : "חכו לאיש הירוק והקישו על חוצים" }

    private static func phase(_ clock: Double) -> Double { clock.truncatingRemainder(dividingBy: cycle) }
    /// The green man is on exactly as long as there is time to cross.
    static func green(_ clock: Double) -> Bool { clear(clock) }
    /// Whether nobody drives here for as long as it takes to cross.
    static func clear(_ clock: Double) -> Bool { (4.7...8).contains(phase(clock)) }

    /// Returns false at a dangerous place.
    mutating func walk(_ spot: Int) -> Bool? {
        guard spots[spot].safe else {
            told = Self.hiddenRule
            return false
        }
        told = nil
        at = spot
        return nil
    }

    /// Left, right and left again. Another order starts over.
    mutating func look(left: Bool) {
        told = nil
        if looks.count < 3 && left == (looks.count % 2 == 0) {
            looks.append(left)
        } else {
            looks = left ? [true] : []
        }
    }

    mutating func getDown() {
        told = nil
        walking = true
    }

    /// Whether the walkers may go. They stay on the sidewalk after a mistake.
    mutating func go(at clock: Double) -> Bool {
        told = !walking ? Self.bikeRule : !seen ? Self.lookRule : !Self.clear(clock) ? (light ? Self.redRule : Self.carsRule) : nil
        return told == nil
    }

    /// Where the cars are, from 0 at their start of the road to 1 at its end, with their lane.
    func cars(_ clock: Double) -> [(lane: Int, place: CGFloat)] {
        let time = Self.phase(clock)
        func drive(_ offset: Double, _ lane: Int, from: Double = -0.2) -> (lane: Int, place: CGFloat) {
            (lane, CGFloat(from + (time - offset) / 2.4 * 1.4))
        }
        var cars = [drive(0.9, 0), drive(2.1, 0), drive(0.3, 1), drive(1.6, 1)]
        guard light else { return cars }
        // At a red light the first car of each lane waits before the crossing, and it starts when the light changes.
        let x = (Double(safeSpot) + 0.5) / Double(spots.count)
        for (lane, stop) in [x - 0.3, 1 - x - 0.3].enumerated() {
            if time > 4 {
                let part = min(1, (time - 4) / 0.9)
                cars.append((lane, CGFloat(-0.2 + (stop + 0.2) * part * (2 - part))))
            } else if clock >= Self.cycle {
                cars.append(drive(0, lane, from: stop))
            }
        }
        return cars
    }
}

private struct CrossBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Crossing
    let total: Int
    @State private var began = Date()
    /// The street stands still while the walkers cross.
    @State private var frozen: Double?
    @State private var way: CGFloat = 0

    private var crossing: Bool { frozen != nil }
    private func clock(_ date: Date) -> Double { frozen ?? max(0, date.timeIntervalSince(began)) }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                ZStack {
                    TimelineView(.animation(minimumInterval: 1 / 40, paused: s.solved || crossing)) { time in street(area.size, clock(time.date)) }
                    if !s.solved && !crossing { places(area.size) }
                    if let told = round.told, !s.solved { RuleSign(text: told) }
                }
                .frame(width: area.size.width, height: area.size.height)
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved { controls }
        }
        .onAppear {
            began = Date()
            if s.solved { way = 1 }
            s.begin(total: total, question: Crossing.question, source: round.source, hint: true)
            s.onNumber = { index in if round.spots.indices.contains(index) { walk(index) } }
        }
    }

    private func walk(_ spot: Int) {
        guard !s.solved, !crossing else { return }
        s.dismissHint()
        var next = round
        let result = next.walk(spot)
        withAnimation(.easeInOut(duration: 0.5)) { round = next }
        if result == false { s.answer(false, completionName: nil, missName: next.told) } else { s.reader.preview(round.spots[spot].name) }
    }

    private func go() {
        guard !s.solved, !crossing else { return }
        s.dismissHint()
        let now = clock(Date())
        guard round.go(at: now) else { return s.answer(false, completionName: nil, missName: round.told) }
        frozen = now
        withAnimation(.linear(duration: 1.7)) { way = 1 }
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(1.7))
            s.answer(true, completionName: Crossing.done)
        }
    }

    private func places(_ size: CGSize) -> some View {
        HStack(spacing: 0) {
            ForEach(round.spots.indices, id: \.self) { i in
                Button { walk(i) } label: { Color.clear.frame(maxWidth: .infinity, maxHeight: .infinity).contentShape(Rectangle()) }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.spots[i].name) }))
                    .accessibilityLabel(round.spots[i].name).accessibilityIdentifier("spot-\(i)")
            }
        }
        .frame(width: size.width, height: size.height)
    }

    private var controls: some View {
        let ready = round.at != nil && !crossing
        let next = !s.hint || !ready ? nil : !round.walking ? Crossing.down : !round.seen ? (round.looks.count % 2 == 0 ? Crossing.left : Crossing.right) : Crossing.go
        return HStack(spacing: 8) {
            if !round.light { control("שמאלה ◀", Crossing.left, "2F78C8", ready, next) { look(true) } }
            if !round.walking { control("יורדים", Crossing.down, "B5542E", ready, next) { getDown() } }
            control("חוצים!", Crossing.go, "2E8B45", ready, next) { go() }
            if !round.light { control("▶ ימינה", Crossing.right, "2F78C8", ready, next) { look(false) } }
        }
        .frame(height: 66)
    }

    private func look(_ left: Bool) {
        s.dismissHint()
        withAnimation(.easeInOut(duration: 0.22)) { round.look(left: left) }
        s.reader.preview(left ? Crossing.left : Crossing.right)
    }

    private func getDown() {
        s.dismissHint()
        withAnimation(.easeInOut(duration: 0.3)) { round.getDown() }
        s.reader.preview(Crossing.down)
    }

    private func control(_ text: String, _ words: String, _ color: String, _ ready: Bool, _ next: String?, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text("\u{200F}" + text).font(.custom("Assistant-ExtraLight", size: 20).weight(.heavy)).foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.7)
                .frame(maxWidth: 190, maxHeight: .infinity)
                .background(Color(hex: !ready ? "C9CDD3" : words == next ? "E79D13" : color), in: RoundedRectangle(cornerRadius: 18))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(words) })).disabled(!ready).accessibilityIdentifier("control-\(words)")
    }

    private func street(_ size: CGSize, _ clock: Double) -> some View {
        let w = size.width, h = size.height, cell = w / CGFloat(round.spots.count), car = min(w * 0.26, h * 0.24)
        func middle(_ spot: Int) -> CGFloat { (CGFloat(spot) + 0.5) * cell }
        let cars = s.solved ? [] : round.cars(clock).filter { $0.place > -0.25 && $0.place < 1.3 }
        let safe = middle(round.safeSpot), lamp = CGSize(width: h * 0.1, height: h * 0.22)
        return ZStack {
            Canvas { ctx, size in ground(size, in: &ctx) }
            art("house", h * 0.22).position(x: safe + min(w * 0.12, h * 0.2), y: h * 0.13)
            ForEach(cars.indices, id: \.self) { i in
                // Traffic keeps to the right, so the near lane comes from the left.
                let near = cars[i].lane == 0
                art(near ? "car" : "taxi", car).scaleEffect(x: near ? -1 : 1)
                    .position(x: w * (near ? cars[i].place : 1 - cars[i].place), y: h * (near ? 0.585 : 0.385))
            }
            ForEach(round.spots.indices, id: \.self) { i in
                if round.spots[i] == .parked {
                    art("taxi", cell * 0.5).scaleEffect(x: -1).position(x: middle(i) - cell * 0.29, y: h * 0.69)
                    art("car", cell * 0.5).scaleEffect(x: -1).position(x: middle(i) + cell * 0.29, y: h * 0.69)
                } else if round.spots[i] == .bus {
                    art("bus_side", min(cell * 1.05, h * 0.5)).position(x: middle(i), y: h * 0.64)
                }
            }
            fog(size)
            WalkersView(bike: round.bike, down: round.walking, way: way, side: min(h * 0.27, w * 0.34), height: h)
                .position(x: round.at.map(middle) ?? w / 2, y: h / 2)
            if round.light {
                Canvas { ctx, size in lampArt(size, green: Crossing.green(clock), in: &ctx) }
                    .frame(width: lamp.width, height: lamp.height)
                    .position(x: safe - min(cell * 0.33, h * 0.18) - lamp.width / 2, y: h * 0.05 + lamp.height / 2)
            }
        }
        .frame(width: w, height: h)
        .allowsHitTesting(false)
        .accessibilityElement().accessibilityLabel(round.light ? (Crossing.green(clock) ? "איש ירוק" : "איש אדום") : "כביש")
        .accessibilityValue(Crossing.clear(clock) ? "פנוי" : "מכוניות נוסעות").accessibilityIdentifier("street-scene")
    }

    /// What was not looked at yet is hidden.
    private func fog(_ size: CGSize) -> some View {
        let on = round.at != nil && !round.seen && !crossing && !s.solved
        let edge = size.width * (CGFloat(round.at ?? 0) + 0.5) / CGFloat(round.spots.count)
        return ZStack {
            ForEach([true, false], id: \.self) { left in
                let width = left ? edge : size.width - edge
                LinearGradient(colors: [Color(hex: "2B3140"), Color(hex: "2B3140").opacity(0.55)], startPoint: left ? .leading : .trailing, endPoint: left ? .trailing : .leading)
                    .frame(width: max(0, width), height: size.height * 0.46)
                    .position(x: left ? width / 2 : edge + width / 2, y: size.height * 0.51)
                    .opacity(on && round.looks.last != left ? 0.8 : 0)
            }
        }
    }

    private func ground(_ size: CGSize, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        func band(_ y: CGFloat, _ height: CGFloat, _ color: String) {
            ctx.fill(Path(CGRect(x: 0, y: h * y, width: w, height: h * height)), with: .color(Color(hex: color)))
        }
        band(0, 0.2, "D8F0F6")
        band(0.14, 0.1, "8DBB62")
        band(0.22, 0.06, "D5D2C8")
        band(0.28, 0.46, "6B7280")
        band(0.74, 0.26, "D5D2C8")
        for i in 0..<16 {
            let x = w * CGFloat(i) / 16
            for y in [0.27, 0.735] {
                ctx.fill(Path(CGRect(x: x, y: h * CGFloat(y), width: w / 16, height: h * 0.014)), with: .color(i % 2 == 0 ? .white : Color(hex: "9AA3AF")))
            }
            ctx.fill(Path(CGRect(x: x + w * 0.012, y: h * 0.483, width: w * 0.036, height: h * 0.01)), with: .color(.white))
        }
        for (i, spot) in round.spots.enumerated() where spot.safe {
            let cell = w / CGFloat(round.spots.count), wide = min(cell * 0.66, h * 0.36), left = cell * (CGFloat(i) + 0.5) - wide / 2
            ctx.fill(Path(CGRect(x: left, y: h * 0.284, width: wide, height: h * 0.45)), with: .color(Color(hex: "6B7280")))
            for stripe in 0..<7 {
                ctx.fill(Path(CGRect(x: left, y: h * (0.3 + 0.0625 * CGFloat(stripe)), width: wide, height: h * 0.036)), with: .color(.white))
            }
        }
    }

    /// The light for people: a red man that stands and a green man that walks.
    private func lampArt(_ size: CGSize, green: Bool, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        ctx.fill(Path(CGRect(x: w * 0.46, y: h * 0.55, width: w * 0.08, height: h * 0.45)), with: .color(Color(hex: "5C6675")))
        ctx.fill(Path(roundedRect: CGRect(x: w * 0.12, y: 0, width: w * 0.76, height: h * 0.62), cornerRadius: w * 0.16), with: .color(Color(hex: "20242C")))
        for go in [false, true] {
            let x = w / 2, y = h * (go ? 0.455 : 0.165), on = go == green, r = w * 0.26
            let color = Color(hex: go ? "38D26B" : "FF4136"), ink = on ? color : color.opacity(0.2)
            if on { ctx.fill(Path(ellipseIn: CGRect(x: x - w * 0.36, y: y - w * 0.36, width: w * 0.72, height: w * 0.72)), with: .color(color.opacity(0.28))) }
            ctx.fill(Path(ellipseIn: CGRect(x: x - r * 0.25, y: y - r * 0.95, width: r * 0.5, height: r * 0.5)), with: .color(ink))
            func limb(_ a: CGPoint, _ b: CGPoint, _ width: CGFloat) {
                var line = Path()
                line.addLines([a, b])
                ctx.stroke(line, with: .color(ink), style: StrokeStyle(lineWidth: r * width, lineCap: .round))
            }
            let spread: CGFloat = go ? 0.5 : 0.16, neck = CGPoint(x: x, y: y - r * 0.35), hip = CGPoint(x: x, y: y + r * 0.2)
            limb(neck, hip, 0.38)
            for side in [CGFloat(-1), 1] {
                limb(hip, CGPoint(x: x + side * r * spread, y: y + r * 0.95), 0.24)
                limb(neck, CGPoint(x: x + side * r * (spread + 0.12), y: y + r * 0.1), 0.18)
            }
        }
    }
}

/// The walkers from behind. `way` goes from the near sidewalk at 0 to the far one at 1.
private struct WalkersView: View, Animatable {
    let bike, down: Bool
    var way: CGFloat
    let side, height: CGFloat

    var animatableData: CGFloat {
        get { way }
        set { way = newValue }
    }

    var body: some View {
        let shrink = 1 - 0.25 * way, y = height * (0.35 - 0.66 * way)
        ZStack {
            if bike { art("bicycle", side * 0.72 * shrink).offset(x: down ? side * 0.42 : 0, y: side * (down ? 0.24 : 0.34)) }
            art("\(bike ? "boy" : "pair")_back_\(sin(way * 34) > 0 ? 1 : 0)", side * shrink)
        }
        .frame(width: side, height: side)
        .offset(y: y)
    }
}

// MARK: - Signs on the street

/// Israeli road signs, each with a drawn place that needs it. The first six are the simple ones.
enum RoadSign: Int, CaseIterable {
    case crosswalk, children, stop, bikePath, railway, light, bump, parking, noEntry, roundabout, deadEnd, noStopping

    var name: String {
        ["מעבר חצייה", "זהירות, ילדים", "עצור", "שביל אופניים", "פסי רכבת", "רמזור לפנינו", "פס האטה", "חניה", "אין כניסה", "מעגל תנועה",
         "דרך ללא מוצא", "אין עצירה"][rawValue]
    }

    /// What is seen on the street that needs the sign.
    var street: String {
        ["פסים לבנים", "ילדים ליד בית ספר", "קו לבן לפני צומת", "שביל אדום", "כביש שחוצה מסילה", "צומת עם רמזורים", "פס בולט בכביש", "מכוניות בשורה",
         "מכוניות באות מולנו", "כיכר", "קיר בסוף הדרך", "מדרכה אדומה לבנה"][rawValue]
    }

    var picture: String {
        ["sign_crosswalk", "sign_children", "sign_stop", "sign_bike_path", "sign_railway", "sign_light", "sign_bump", "sign_parking", "sign_no_entry",
         "sign_roundabout", "sign_dead_end", "sign_no_stopping"][rawValue]
    }

    var place: String {
        ["place_crosswalk", "place_school", "place_junction", "place_bike_path", "place_railway", "place_lights", "place_bump", "place_car_park",
         "place_one_way", "place_roundabout", "place_dead_end", "place_curb"][rawValue]
    }
}

/// The player puts every sign on the post of the street that needs it.
struct SignStreets {
    static let question = "הציבו את התמרורים"

    let signs, tray: [RoadSign]
    private(set) var placed = Set<RoadSign>()
    private(set) var picked: RoadSign?

    init(signs: [RoadSign], tray: [RoadSign]) {
        self.signs = signs
        self.tray = tray
    }

    mutating func pick(_ sign: RoadSign) {
        if tray.contains(sign) && !placed.contains(sign) { picked = sign }
    }

    /// Returns false on the wrong post, and true when every street has its sign.
    mutating func put(_ sign: RoadSign, on place: RoadSign) -> Bool? {
        guard !placed.contains(sign), !placed.contains(place) else { return nil }
        picked = nil
        guard sign == place else { return false }
        placed.insert(sign)
        return placed.count == signs.count ? true : nil
    }
}

private struct StreetFrames: PreferenceKey {
    static let defaultValue = [RoadSign: CGRect]()
    static func reduce(value: inout [RoadSign: CGRect], nextValue: () -> [RoadSign: CGRect]) {
        value.merge(nextValue()) { $1 }
    }
}

private struct SignBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SignStreets
    let total: Int
    @State private var held: RoadSign?
    @State private var drag = CGSize.zero
    @State private var over: RoadSign?
    @State private var missed: RoadSign?
    @State private var shake: CGFloat = 0
    @State private var frames = [RoadSign: CGRect]()

    private var hinted: RoadSign? {
        guard s.hint else { return nil }
        return round.picked ?? round.tray.first { !round.placed.contains($0) }
    }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in streets(area.size) }
            if !s.solved { tray.zIndex(1) }
        }
        .coordinateSpace(name: "signs").modifier(HasCards { round.tray.flatMap { [round.placed.contains($0), round.picked == $0] } })
        .onPreferenceChange(StreetFrames.self) { frames = $0 }
        .onAppear {
            s.begin(total: total, question: SignStreets.question, source: "התבוננו ברחובות: מה הנהגים צריכים לדעת כאן?", hint: true)
            s.onNumber = { index in if round.tray.indices.contains(index) { pick(round.tray[index]) } }
        }
    }

    private func pick(_ sign: RoadSign) {
        guard !s.solved else { return }
        round.pick(sign)
        s.reader.preview(sign.name)
    }

    private func give(_ sign: RoadSign, _ place: RoadSign) {
        guard !s.solved else { return }
        s.dismissHint()
        var next = round
        let result = next.put(sign, on: place)
        let landed = next.placed.count > round.placed.count
        withAnimation(.spring(response: 0.4, dampingFraction: 0.45)) { round = next }
        switch result {
        case true?: s.answer(true, completionName: sign.name)
        case false?:
            missed = sign
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: sign.name)
        case nil: if landed { s.reader.preview(sign.name) }
        }
    }

    private func streets(_ size: CGSize) -> some View {
        let count = round.signs.count
        let columns = size.width > size.height * 1.5 ? min(3, count) : count == 3 || size.width < 300 ? 1 : 2
        let lines = (count + columns - 1) / columns
        let cell = CGSize(width: (size.width - 8 * CGFloat(columns - 1)) / CGFloat(columns), height: (size.height - 8 * CGFloat(lines - 1)) / CGFloat(lines))
        let height = max(1, min(cell.height, cell.width / 1.2)), width = max(1, min(height * 1.6, cell.width))
        return VStack(spacing: 8) {
            ForEach(0..<lines, id: \.self) { line in
                HStack(spacing: 8) {
                    ForEach(Array(round.signs[(line * columns)..<min(count, (line + 1) * columns)]), id: \.self) { street($0, CGSize(width: width, height: height)) }
                }
            }
        }
        .frame(width: size.width, height: size.height)
    }

    /// A street with an empty post, or with its sign.
    private func street(_ place: RoadSign, _ size: CGSize) -> some View {
        let full = s.solved || round.placed.contains(place), side = size.height * 0.5
        let lit = !full && (over == place || hinted == place || round.picked != nil)
        return Button { if let sign = round.picked { give(sign, place) } else { s.reader.preview(place.street) } } label: {
            ZStack {
                if let image = Art.load("object_\(place.place)") { Image(uiImage: image).resizable().scaledToFill().frame(width: size.width, height: size.height) }
                ZStack(alignment: .top) {
                    RoundedRectangle(cornerRadius: 2).fill(Color(hex: "8E97A5")).frame(width: side * 0.08, height: size.height * 0.68).padding(.top, size.height * 0.3)
                    if full {
                        art(place.picture, side).padding(.top, size.height * 0.05).transition(.scale(scale: 0.1))
                    } else {
                        Circle().fill(.white.opacity(lit ? 0.95 : 0.75))
                            .overlay(Circle().strokeBorder(Color(hex: lit ? "E79D13" : "8E97A5"), style: StrokeStyle(lineWidth: lit ? 4 : 2, dash: [8, 5])))
                            .overlay(Text("?").font(.custom("Assistant-ExtraLight", size: 32).weight(.heavy)).foregroundStyle(Color(hex: "5C6675")))
                            .frame(width: side * 0.88, height: side * 0.88).padding(.top, size.height * 0.08)
                    }
                }
                .frame(width: side, height: size.height, alignment: .top)
                .position(x: size.width - side / 2 - 6, y: size.height / 2)
            }
            .frame(width: size.width, height: size.height).clipShape(RoundedRectangle(cornerRadius: 18)).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(place.street) })).disabled(full).modifier(Placed(space: "signs") { _ in })
        .background(GeometryReader { area in Color.clear.preference(key: StreetFrames.self, value: [place: area.frame(in: .named("signs"))]) })
        .accessibilityLabel(full ? place.name : place.street).accessibilityIdentifier("street-\(place.rawValue)")
    }

    private var tray: some View {
        ViewThatFits(in: .horizontal) {
            cards(100)
            cards(74)
            cards(48)
        }
        .padding(8).frame(maxWidth: .infinity).background(Color(hex: "E8D8BC"), in: RoundedRectangle(cornerRadius: 20))
    }

    private func cards(_ side: CGFloat) -> some View {
        HStack(spacing: 8) {
            ForEach(round.tray, id: \.self) { card($0, side) }
        }
    }

    private func card(_ sign: RoadSign, _ side: CGFloat) -> some View {
        let gone = round.placed.contains(sign), lit = sign == round.picked || sign == hinted, shape = RoundedRectangle(cornerRadius: 18)
        func under(_ point: CGPoint) -> RoadSign? { frames.first { $0.value.contains(point) }?.key }
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("signs")).onChanged { value in
            if held != sign {
                s.pairs.lift()
                s.reader.preview(sign.name)
            }
            held = sign
            drag = value.translation
            over = under(value.location)
            s.pairs.over("signs", value.location)
        }.onEnded { value in
            held = nil
            drag = .zero
            over = nil
            if let place = under(value.location) { s.pairs.drop("signs", value.location) { give(sign, place) } }
        }
        return Button {
            s.pairs.tap("signs", read: { s.reader.preview(sign.name) }, drop: { point in if let place = under(point) { give(sign, place) } }, otherwise: { pick(sign) })
        } label: {
            ZStack {
                shape.fill(.white)
                art(sign.picture, side * 0.84).carried(held == sign, drag)
            }
            .frame(width: side, height: side).overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(sign.name) }))
        .teaches("card", !s.solved && sign == round.tray.first { !round.placed.contains($0) }, (0.5, 0.4), (0.5, -1.2))
        .modifier(Shake(amount: missed == sign ? shake : 0)).zIndex(held == sign ? 1 : 0)
        .opacity(gone ? 0 : 1).allowsHitTesting(!gone)
        .accessibilityHidden(gone).accessibilityLabel(sign.name).accessibilityIdentifier("sign-\(sign.rawValue)")
    }
}

// MARK: - The sign factory

/// The shape of a sign tells what it does.
enum SignShape: Int, CaseIterable {
    case triangle, redCircle, blueCircle, blueSquare

    var name: String { ["משולש מזהיר", "עיגול אדום אוסר", "עיגול כחול מורה", "ריבוע כחול מודיע"][rawValue] }
    var picture: String { ["shape_triangle", "shape_red_circle", "shape_blue_circle", "shape_blue_square"][rawValue] }
    var blue: Bool { self == .blueCircle || self == .blueSquare }
}

enum SignSymbol: Int, CaseIterable {
    case children, bicycle, train, light, number, letter, arrow, person

    var word: String { ["ילדים", "אופניים", "רכבת", "רמזור", "חמישים", "חניה", "חץ", "הולך רגל"][rawValue] }
    var picture: String {
        ["symbol_children", "symbol_bicycle", "symbol_train", "symbol_light", "symbol_number", "symbol_letter", "symbol_arrow", "symbol_person"][rawValue]
    }
}

enum SignOrder: Int, CaseIterable {
    case children, train, light, bikes, speed, bikePath, straight, parking, crosswalk

    var text: String {
        ["הזהירו: ילדים בדרך", "הזהירו: רכבת לפנינו", "הזהירו: רמזור לפנינו", "הזהירו: אופניים בדרך", "אסרו: לא מהר מחמישים",
         "הורו: כאן רק אופניים", "הורו: נוסעים ישר", "הודיעו: כאן חניון", "הודיעו: מעבר חצייה"][rawValue]
    }

    var shape: SignShape {
        switch self {
        case .children, .train, .light, .bikes: .triangle
        case .speed: .redCircle
        case .bikePath, .straight: .blueCircle
        case .parking, .crosswalk: .blueSquare
        }
    }

    var symbol: SignSymbol {
        switch self {
        case .children: .children
        case .train: .train
        case .light: .light
        case .bikes, .bikePath: .bicycle
        case .speed: .number
        case .straight: .arrow
        case .parking: .letter
        case .crosswalk: .person
        }
    }

    var picture: String {
        ["sign_children", "sign_railway", "sign_light", "sign_bikes", "sign_speed", "sign_bike_path", "sign_straight", "sign_parking", "sign_crosswalk"][rawValue]
    }
}

/// A shape and a symbol are pressed into the ordered sign.
struct SignPress {
    let order: SignOrder
    let symbols: [SignSymbol]
    /// Whether the line below the question tells what every shape means.
    let key: Bool
    private(set) var shape: SignShape?
    private(set) var symbol: SignSymbol?
    private(set) var missed: SignShape?

    init(order: SignOrder, symbols: [SignSymbol], key: Bool) {
        self.order = order
        self.symbols = symbols
        self.key = key
    }

    var source: String { key ? "משולש מזהיר, עיגול אדום אוסר, עיגול כחול מורה, ריבוע כחול מודיע" : "בחרו צורה, ואז סמל" }

    mutating func choose(_ next: SignShape) -> Bool? {
        shape = next
        return press()
    }

    mutating func choose(_ next: SignSymbol) -> Bool? {
        symbol = next
        return press()
    }

    /// The wrong part falls off, and the right one stays.
    private mutating func press() -> Bool? {
        guard shape != nil, symbol != nil else { return nil }
        if shape == order.shape && symbol == order.symbol { return true }
        missed = shape == order.shape ? nil : shape
        if shape != order.shape { shape = nil }
        if symbol != order.symbol { symbol = nil }
        return false
    }

    static func deal(count: Int) -> [SignPress] {
        SignShape.allCases.shuffled().prefix(count).enumerated().compactMap { index, shape in
            guard let order = SignOrder.allCases.filter({ $0.shape == shape }).randomElement() else { return nil }
            let others = SignSymbol.allCases.filter { $0 != order.symbol }.shuffled().prefix(3)
            return SignPress(order: order, symbols: (Array(others) + [order.symbol]).shuffled(), key: index == 0)
        }
    }
}

private struct PressBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SignPress
    let total: Int
    @State private var shake: CGFloat = 0
    @State private var stamp: CGFloat = 1

    var body: some View {
        VStack(spacing: 12) {
            GeometryReader { area in
                let side = max(1, min(area.size.width * 0.62, area.size.height * 0.74))
                ZStack {
                    Canvas { ctx, size in machine(size, in: &ctx) }
                    sign(side).frame(width: side, height: side).scaleEffect(stamp).modifier(Shake(amount: shake))
                }
                .frame(width: area.size.width, height: area.size.height)
            }
            .frame(maxWidth: 560)
            if !s.solved {
                HStack(spacing: 8) {
                    ForEach(SignShape.allCases, id: \.self) { shape in
                        choice(lit: shape == round.shape || s.hint && round.shape != round.order.shape && shape == round.order.shape, name: shape.name,
                               id: "shape-\(shape.rawValue)", read: shape.name) { act { $0.choose(shape) } } content: { art(shape.picture, $0 * 0.82) }
                    }
                }
                HStack(spacing: 8) {
                    ForEach(round.symbols, id: \.self) { symbol in
                        choice(lit: symbol == round.symbol || s.hint && round.shape == round.order.shape && symbol == round.order.symbol, name: symbol.word,
                               id: "symbol-\(symbol.rawValue)", read: nil) { act { $0.choose(symbol) } } content: { art(symbol.picture, $0 * 0.74) }
                    }
                }
            }
        }
        .onAppear {
            s.begin(total: total, question: round.order.text, source: round.source, hint: true)
            s.onNumber = { index in if SignShape.allCases.indices.contains(index) { act { $0.choose(SignShape.allCases[index]) } } }
        }
    }

    private func act(_ change: (inout SignPress) -> Bool?) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = change(&round)
        stamp = 1.25
        withAnimation(.spring(response: 0.35, dampingFraction: 0.4)) { stamp = 1 }
        guard let result else { return }
        if !result {
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
        }
        s.answer(result, completionName: round.order.text, missName: round.missed?.name)
    }

    @ViewBuilder private func sign(_ side: CGFloat) -> some View {
        if s.solved {
            art(round.order.picture, side)
        } else {
            ZStack {
                if let shape = round.shape {
                    art(shape.picture, side)
                } else {
                    Circle().fill(.white.opacity(0.8)).overlay(Circle().strokeBorder(Color(hex: "8E97A5"), style: StrokeStyle(lineWidth: 3, dash: [10, 7])))
                        .frame(width: side * 0.9, height: side * 0.9)
                }
                if let symbol = round.symbol {
                    let plain = symbol == .light || symbol == .person, triangle = round.shape == .triangle
                    let size = side * (symbol == .person ? 0.72 : triangle ? 0.32 : 0.5)
                    Group {
                        if round.shape?.blue == true && !plain, let image = Art.load("object_\(symbol.picture)") {
                            Image(uiImage: image).renderingMode(.template).resizable().scaledToFit().frame(width: size, height: size).foregroundStyle(.white)
                        } else {
                            art(symbol.picture, size)
                        }
                    }
                    .offset(y: triangle ? side * 0.13 : 0)
                }
            }
        }
    }

    private func choice<Content: View>(lit: Bool, name: String, id: String, read: String?, action: @escaping () -> Void,
                                       @ViewBuilder content: @escaping (CGFloat) -> Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: 18)
        return Button(action: action) {
            GeometryReader { area in content(area.size.width).frame(width: area.size.width, height: area.size.height) }
                .aspectRatio(1, contentMode: .fit).frame(maxWidth: 100)
                .background(Color(hex: "F1E9DA"), in: shape).overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "C9AE80"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { if let read { s.reader.preview(read) } })).accessibilityLabel(name).accessibilityIdentifier(id)
    }

    /// The arch of the press, and the belt below it.
    private func machine(_ size: CGSize, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height, post: CGFloat = 26
        for x in [CGFloat(0.08), 0.92] { ctx.fill(Path(CGRect(x: w * x - post / 2, y: post, width: post, height: max(0, h - post))), with: .color(Color(hex: "5C6675"))) }
        ctx.fill(Path(roundedRect: CGRect(x: w * 0.06, y: 0, width: w * 0.88, height: post * 1.3), cornerRadius: 12), with: .color(Color(hex: "3E4756")))
        ctx.fill(Path(roundedRect: CGRect(x: 0, y: h - post * 1.1, width: w, height: post * 1.1), cornerRadius: post / 2), with: .color(Color(hex: "20242C")))
        for i in 0..<12 {
            let x = w * (CGFloat(i) + 0.5) / 12, r = post * 0.28
            ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: h - post * 0.55 - r, width: r * 2, height: r * 2)), with: .color(Color(hex: "8E97A5")))
        }
        for i in 0..<8 {
            ctx.fill(Path(CGRect(x: w * (0.1 + 0.1 * CGFloat(i)), y: post * 0.4, width: w * 0.1, height: post * 0.5)), with: .color(Color(hex: i % 2 == 0 ? "FFD447" : "20242C")))
        }
    }
}

// MARK: - Who goes first

enum RoadUser: Int, CaseIterable {
    case red, blue, yellow, ambulance, walker

    var name: String { ["מכונית אדומה", "מכונית כחולה", "מכונית צהובה", "אמבולנס", "הולך רגל"][rawValue] }
    var picture: String { ["top_red", "top_blue", "top_yellow", "top_ambulance", "boy_back_0"][rawValue] }
}

/// A junction from above. The player sends everybody through it, one by one and in the right order, by the Israeli traffic regulations.
struct Junction {
    static let question = "מי עובר ראשון?"
    static let stopRule = "מחכים מול תמרור עצור"
    static let yieldRule = "נותנים זכות קדימה"
    static let rightRule = "מי שבא מימין קודם"
    static let leftRule = "פונים שמאלה? נותנים לרכב שממול"
    static let sirenRule = "אמבולנס עם סירנה עובר ראשון"
    static let walkerRule = "הולכי רגל במעבר חצייה קודמים"
    static let circleRule = "מי שבתוך המעגל קודם"

    /// A walker crosses the arm, and `inside` is already in the roundabout.
    enum Way { case straight, left, right, walk, inside }

    /// Somebody at an arm: 0 comes from below, 1 from the right, 2 from above and 3 from the left.
    struct Road {
        let user: RoadUser
        let arm: Int
        var way = Way.straight
        var turns: Bool { way == .left || way == .right }
    }

    struct Before {
        let first, second: RoadUser
        let rule: String
    }

    let id: Int
    let roads: [Road]
    let order: [Before]
    var signs = [Int: String]()
    var circle = false
    /// Quarter turns of the whole picture.
    var turn = 0
    private(set) var gone = [RoadUser]()
    private(set) var told: String?

    init(_ id: Int, _ roads: [Road], _ order: [Before], signs: [Int: String] = [:], circle: Bool = false) {
        self.id = id
        self.roads = roads
        self.order = order
        self.signs = signs
        self.circle = circle
    }

    static let every: [Junction] = [
        Junction(0, [Road(user: .red, arm: 3), Road(user: .blue, arm: 1), Road(user: .yellow, arm: 0)],
                 [Before(first: .red, second: .yellow, rule: stopRule), Before(first: .blue, second: .yellow, rule: stopRule)], signs: [0: "sign_stop"]),
        // Three cars without any sign: nobody is to the right of the first one.
        Junction(1, [Road(user: .blue, arm: 1), Road(user: .red, arm: 0), Road(user: .yellow, arm: 3)],
                 [Before(first: .blue, second: .red, rule: rightRule), Before(first: .red, second: .yellow, rule: rightRule)]),
        Junction(2, [Road(user: .blue, arm: 2), Road(user: .red, arm: 0, way: .left), Road(user: .yellow, arm: 1)],
                 [Before(first: .blue, second: .red, rule: leftRule), Before(first: .blue, second: .yellow, rule: stopRule),
                  Before(first: .red, second: .yellow, rule: stopRule)], signs: [1: "sign_stop"]),
        Junction(3, [Road(user: .ambulance, arm: 3), Road(user: .blue, arm: 1), Road(user: .red, arm: 0)],
                 [Before(first: .ambulance, second: .blue, rule: sirenRule), Before(first: .ambulance, second: .red, rule: sirenRule),
                  Before(first: .blue, second: .red, rule: rightRule)]),
        Junction(4, [Road(user: .walker, arm: 0, way: .walk), Road(user: .red, arm: 0), Road(user: .blue, arm: 1)],
                 [Before(first: .walker, second: .red, rule: walkerRule), Before(first: .red, second: .blue, rule: yieldRule)], signs: [1: "sign_yield"]),
        Junction(5, [Road(user: .blue, arm: 3, way: .inside), Road(user: .walker, arm: 0, way: .walk), Road(user: .red, arm: 0, way: .right)],
                 [Before(first: .blue, second: .red, rule: circleRule), Before(first: .walker, second: .red, rule: walkerRule)],
                 signs: [0: "sign_yield"], circle: true),
    ]

    static func deal(count: Int) -> [Junction] {
        every.shuffled().prefix(count).map { junction in
            var turned = junction
            turned.turn = Int.random(in: 0...3)
            return turned
        }
    }

    private func blocker(_ user: RoadUser) -> Before? { order.first { $0.second == user && !gone.contains($0.first) } }

    var next: RoadUser? { roads.first { !gone.contains($0.user) && blocker($0.user) == nil }?.user }

    /// Returns false when somebody else goes first, and true when the junction is empty.
    mutating func send(_ user: RoadUser) -> Bool? {
        guard !gone.contains(user) else { return nil }
        if let before = blocker(user) {
            told = before.rule
            return false
        }
        told = nil
        gone.append(user)
        return gone.count == roads.count ? true : nil
    }

    func spin(_ arm: Int, _ x: CGFloat, _ y: CGFloat) -> CGPoint {
        let angle = -CGFloat.pi / 2 * CGFloat((arm + turn) % 4)
        return CGPoint(x: 0.5 + x * cos(angle) - y * sin(angle), y: 0.5 + x * sin(angle) + y * cos(angle))
    }

    /// The place of a road user in a square of 1 by 1, at `t` from 0 to 1.
    func place(_ road: Road, _ t: CGFloat) -> CGPoint {
        switch road.way {
        case .walk: return spin(road.arm, 0.23 - 0.46 * t, 0.235)
        case .straight: return spin(road.arm, 0.08, 0.37 - 1.1 * t)
        case .left, .right:
            // A curve from this lane to the lane that leaves the junction.
            let side: CGFloat = road.way == .left ? -1 : 1, u = 1 - t
            let x = 0.08 * u * u + 2 * u * t * 0.08 + t * t * side * 0.7
            let y = 0.37 * u * u + 2 * u * t * side * 0.08 + t * t * side * 0.08
            return spin(road.arm, x, y)
        case .inside:
            // Half a turn against the clock, and out of the circle.
            let a = CGFloat.pi / 2 + 0.35 - min(1, t / 0.6) * (CGFloat.pi - 0.7), out = max(0, t - 0.6) / 0.4
            return spin(road.arm, 0.175 * cos(a), 0.175 * sin(a) - out * 0.6)
        }
    }

    func angle(_ road: Road, _ t: CGFloat) -> CGFloat {
        guard road.way != .walk else { return 0 }
        let b = min(1, t + 0.01), a = b - 0.02 < 0 ? 0 : b - 0.02
        let from = place(road, a), to = place(road, b)
        return atan2(to.x - from.x, from.y - to.y) * 180 / .pi
    }
}

private struct JunctionBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Junction
    let total: Int

    var body: some View {
        GeometryReader { area in
            let side = max(1, min(area.size.width, area.size.height))
            ZStack {
                ZStack {
                    Canvas { ctx, size in
                        ground(size.width, in: &ctx)
                        if !s.solved { for road in round.roads where road.turns && !round.gone.contains(road.user) { turnArrow(road, size.width, in: &ctx) } }
                    }
                    ForEach(round.signs.keys.sorted(), id: \.self) { arm in
                        let point = round.spin(arm, 0.24, 0.34)
                        art(round.signs[arm] ?? "", side * 0.13).position(x: point.x * side, y: point.y * side)
                    }
                    ForEach(round.roads.indices, id: \.self) { i in user(round.roads[i], side) }
                }
                .frame(width: side, height: side).clipShape(RoundedRectangle(cornerRadius: 24))
                .accessibilityElement(children: .contain).accessibilityIdentifier("junction")
                if let told = round.told, !s.solved { RuleSign(text: told) }
            }
            .frame(width: area.size.width, height: area.size.height)
        }
        .onAppear {
            s.begin(total: total, question: Junction.question, source: "הקישו על כל אחד לפי התור", hint: true)
            s.onNumber = { index in if round.roads.indices.contains(index) { send(round.roads[index].user) } }
        }
    }

    private func send(_ user: RoadUser) {
        guard !s.solved, !round.gone.contains(user) else { return }
        s.dismissHint()
        var next = round
        let result = next.send(user)
        withAnimation(.easeInOut(duration: 1.3)) { round = next }
        switch result {
        case true?: s.answer(true, completionName: user.name)
        case false?: s.answer(false, completionName: nil, missName: next.told)
        case nil: s.reader.preview(user.name)
        }
    }

    private func user(_ road: Junction.Road, _ side: CGFloat) -> some View {
        let left = s.solved || round.gone.contains(road.user), size = side * 0.17
        return Button { send(road.user) } label: {
            ZStack {
                if s.hint && round.next == road.user { Circle().fill(Color(hex: "FFE08A").opacity(0.7)).overlay(Circle().strokeBorder(Color(hex: "E79D13"), lineWidth: 3)) }
                ZStack {
                    art(road.user.picture, size * 0.94)
                    if road.turns {
                        TimelineView(.periodic(from: .now, by: 0.45)) { time in
                            blinkers(left: road.way == .left, size * 0.94)
                                .opacity(Int(time.date.timeIntervalSinceReferenceDate / 0.45) % 2 == 0 ? 1 : 0)
                        }
                    }
                }
                .modifier(Turning(round: round, road: road, t: left ? 1 : 0))
            }
            .frame(width: size, height: size).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(road.user.name) })).disabled(left)
        .accessibilityLabel(road.user.name).accessibilityIdentifier("mover-\(road.user.rawValue)")
        .modifier(Driving(round: round, road: road, side: side, t: left ? 1 : 0))
    }

    /// The orange lights at the side that the car turns to.
    private func blinkers(left: Bool, _ size: CGFloat) -> some View {
        ZStack {
            ForEach([-0.4, 0.4] as [CGFloat], id: \.self) { y in
                Circle().fill(Color(hex: "FF9500")).frame(width: size * 0.15, height: size * 0.15)
                    .background(Circle().fill(Color(hex: "FFB300").opacity(0.4)).frame(width: size * 0.3, height: size * 0.3))
                    .offset(x: size * (left ? -0.21 : 0.21), y: size * y)
            }
        }
    }

    /// Where a car that turns is going to.
    private func turnArrow(_ road: Junction.Road, _ s: CGFloat, in ctx: inout GraphicsContext) {
        let from: CGFloat = road.way == .left ? 0.16 : 0.2, to: CGFloat = road.way == .left ? 0.62 : 0.66, color = GraphicsContext.Shading.color(Color(hex: "FFB300"))
        let points = (0...20).map { i -> CGPoint in
            let point = round.place(road, from + (to - from) * CGFloat(i) / 20)
            return CGPoint(x: point.x * s, y: point.y * s)
        }
        var path = Path()
        path.addLines(points)
        ctx.stroke(path, with: color, style: StrokeStyle(lineWidth: s * 0.02, lineCap: .round, lineJoin: .round))
        var tip = ctx
        tip.translateBy(x: points[20].x, y: points[20].y)
        tip.rotate(by: .degrees(Double(round.angle(road, to))))
        var head = Path()
        head.addLines([CGPoint(x: 0, y: -s * 0.05), CGPoint(x: -s * 0.035, y: s * 0.01), CGPoint(x: s * 0.035, y: s * 0.01)])
        head.closeSubpath()
        tip.fill(head, with: color)
    }

    private func ground(_ s: CGFloat, in ctx: inout GraphicsContext) {
        func dot(_ x: CGFloat, _ y: CGFloat, _ r: CGFloat, _ color: String) {
            ctx.fill(Path(ellipseIn: CGRect(x: s * (x - r), y: s * (y - r), width: s * r * 2, height: s * r * 2)), with: .color(Color(hex: color)))
        }
        func turned(_ turns: Int, _ draw: (inout GraphicsContext) -> Void) {
            var part = ctx
            part.translateBy(x: s / 2, y: s / 2)
            part.rotate(by: .degrees(-90 * Double(turns)))
            part.translateBy(x: -s / 2, y: -s / 2)
            draw(&part)
        }
        ctx.fill(Path(CGRect(x: 0, y: 0, width: s, height: s)), with: .color(Color(hex: "8DBB62")))
        for (x, y) in [(0.12, 0.14), (0.88, 0.12), (0.1, 0.88), (0.9, 0.9)] as [(CGFloat, CGFloat)] {
            dot(x, y, 0.075, "5E9F46")
            dot(x - 0.015, y - 0.015, 0.045, "6FAE4A")
        }
        for arm in 0..<4 {
            turned(arm) { $0.fill(Path(CGRect(x: s * 0.3, y: s * 0.5, width: s * 0.4, height: s * 0.5)), with: .color(Color(hex: "D5D2C8"))) }
        }
        for arm in 0..<4 {
            turned(arm) { part in
                part.fill(Path(CGRect(x: s * 0.34, y: s * 0.5 - 1, width: s * 0.32, height: s * 0.5 + 1)), with: .color(Color(hex: "6B7280")))
                for i in 0..<4 {
                    part.fill(Path(CGRect(x: s * 0.4955, y: s * (0.8 + 0.055 * CGFloat(i)), width: s * 0.009, height: s * 0.03)), with: .color(.white))
                }
            }
        }
        if round.circle {
            dot(0.5, 0.5, 0.285, "D5D2C8")
            dot(0.5, 0.5, 0.26, "6B7280")
            dot(0.5, 0.5, 0.108, "FFFFFF")
            dot(0.5, 0.5, 0.1, "5E9F46")
            dot(0.47, 0.48, 0.018, "E5432F")
            dot(0.53, 0.51, 0.018, "FFD447")
            dot(0.49, 0.54, 0.018, "F27FA5")
        }
        for road in round.roads where road.way == .walk {
            turned(road.arm + round.turn) { part in
                for i in 0..<7 {
                    part.fill(Path(CGRect(x: s * (0.35 + 0.0435 * CGFloat(i)), y: s * 0.705, width: s * 0.026, height: s * 0.06)), with: .color(.white))
                }
            }
        }
    }
}

/// Moves a road user along its way.
private struct Driving: ViewModifier, Animatable {
    let round: Junction
    let road: Junction.Road
    let side: CGFloat
    var t: CGFloat

    var animatableData: CGFloat {
        get { t }
        set { t = newValue }
    }

    func body(content: Content) -> some View {
        let point = round.place(road, t)
        content.position(x: point.x * side, y: point.y * side)
    }
}

private struct Turning: ViewModifier, Animatable {
    let round: Junction
    let road: Junction.Road
    var t: CGFloat

    var animatableData: CGFloat {
        get { t }
        set { t = newValue }
    }

    func body(content: Content) -> some View { content.rotationEffect(.degrees(Double(round.angle(road, t)))) }
}
