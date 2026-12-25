import SwiftUI

/// A height on a doorpost, as a `part` of it from the top. Keep in sync with Compose.
enum MezuzahHeight: CaseIterable {
    case edge, third, middle, low

    var name: String {
        switch self {
        case .edge: "ליד המשקוף"
        case .third: "השליש העליון"
        case .middle: "באמצע"
        case .low: "למטה"
        }
    }

    var part: CGFloat {
        switch self {
        case .edge: 0.09
        case .third: 0.27
        case .middle: 0.3
        case .low: 0.34
        }
    }
}

/// A place on one of the doorposts, as the player sees them.
struct MezuzahPlace: Hashable {
    let right: Bool
    let height: MezuzahHeight
}

/// How the mezuzah stands, by custom.
enum MezuzahTilt: String, CaseIterable {
    case ashkenaz = "מנהג אשכנז: באלכסון", sepharad = "מנהג ספרד: זקופה"

    /// The angle that the player turns it from, and the angle where it rests.
    var start: Int { self == .sepharad ? 45 : 0 }
    var rest: Int { self == .sepharad ? 0 : -30 }
    var miss: String { self == .sepharad ? "זקופה" : "הראש כלפי פנים" }
    func right(_ angle: Int) -> Bool { self == .sepharad ? angle == 0 : (-45 ... -30).contains(angle) }
}

/// A room or a door, and whether it needs a mezuzah.
enum MezuzahRoom: String, CaseIterable {
    case entrance = "דלת הכניסה", living = "סלון", bedroom = "חדר שנה", kitchen = "מטבח", children = "חדר ילדים", study = "חדר לימוד"
    case bath = "חדר רחצה", toilet = "שירותים", sukkah = "סוכת החג", closet = "ארון מטאטאים"

    private var look: (picture: String, hex: String) {
        switch self {
        case .entrance: ("door", "F6D9A8")
        case .living: ("couch", "FFE9B8")
        case .bedroom: ("bed", "D5E4F8")
        case .kitchen: ("soup", "FBD8C6")
        case .children: ("teddy", "DDF0CC")
        case .study: ("books", "E9DDF5")
        case .bath: ("bathtub", "CDEBF0")
        case .toilet: ("toilet", "DFE7EA")
        case .sukkah: ("sukkah", "DCEFD6")
        case .closet: ("broom", "E8DCC8")
        }
    }

    var picture: String { look.picture }
    var hex: String { look.hex }
    var needs: Bool { ![.bath, .toilet, .sukkah, .closet].contains(self) }
}

/// A passage of the Torah by its opening words. The first two are in a mezuzah, and all four are in tefillin.
enum MezuzahPassage: String, CaseIterable {
    case shema = "שמע ישראל", vehaya = "והיה אם שמוע", kadesh = "קדש לי כל בכור", come = "והיה כי יביאך"
}

/// A door between two rooms in a plan from above.
struct MezuzahHinge: Hashable {
    let opensUp, hingeRight: Bool
}

/// A doorway that somebody is entering. The mezuzah goes on the right of whoever enters, in the upper third, and `tilt` also asks for its angle.
/// From `inside` the player sees the entering child from the front, so that right is on the left.
struct MezuzahFixing {
    static let question = "קבעו את המזוזה", done = "המזוזה במקום!"
    static let rightSide = "בצד ימין של הנכנס", fromLintel = "רחוק מהמשקוף", higher = "גבוה יותר", upperThird = "בשליש העליון"

    let inside: Bool
    let tilt: MezuzahTilt?
    let look: Int
    private(set) var placed = false
    private(set) var angle: Int

    init(inside: Bool = false, tilt: MezuzahTilt? = nil, look: Int) {
        self.inside = inside
        self.tilt = tilt
        self.look = look
        angle = tilt?.start ?? 0
    }

    var goal: MezuzahPlace { MezuzahPlace(right: !inside, height: .third) }

    func reason(_ place: MezuzahPlace) -> String {
        if place.right != goal.right { return Self.rightSide }
        switch place.height {
        case .edge: return Self.fromLintel
        case .middle: return Self.upperThird
        default: return Self.higher
        }
    }

    mutating func put(_ place: MezuzahPlace) -> Bool? {
        guard !placed else { return nil }
        guard place == goal else { return false }
        placed = true
        return tilt == nil ? true : nil
    }

    mutating func turn(_ by: Int) -> Bool? {
        guard placed, let tilt else { return nil }
        angle += by
        if tilt.right(angle) { return true }
        guard angle <= tilt.start else {
            angle = tilt.start
            return false
        }
        return nil
    }
}

/// A house from the side. Every room that needs a mezuzah gets one.
struct MezuzahHouse {
    static let question = "איפה צריך מזוזה?", noNeed = "פטור ממזוזה", ready = "הבית מוכן!"

    let rooms: [MezuzahRoom]
    private(set) var done = Set<MezuzahRoom>()

    init(_ needs: [MezuzahRoom], _ exempt: [MezuzahRoom]) { rooms = (needs + exempt).shuffled() }

    var needs: [MezuzahRoom] { rooms.filter(\.needs) }

    mutating func fix(_ room: MezuzahRoom) -> Bool? {
        guard !done.contains(room) else { return nil }
        guard room.needs else { return false }
        done.insert(room)
        return done.count == needs.count ? true : nil
    }
}

/// The two passages are written on the parchment in their order, and then it is rolled from its end to its beginning.
struct MezuzahScroll {
    static let question = "מה כתוב בקלף?", inTefillin = "זה בתפילין", rollIt = "גללו את הקלף", done = "הקלף בתוך הבית!"

    let cards = MezuzahPassage.allCases.shuffled()
    private(set) var written = [MezuzahPassage]()
    /// How much of the parchment is rolled.
    private(set) var rolled: CGFloat = 0

    var full: Bool { written.count == 2 }
    var next: MezuzahPassage { written.isEmpty ? .shema : .vehaya }

    mutating func write(_ passage: MezuzahPassage) -> Bool? {
        guard !full, !written.contains(passage) else { return nil }
        guard passage == next else { return false }
        written.append(passage)
        return nil
    }

    mutating func roll(to part: CGFloat) -> Bool? {
        guard full, rolled < 1 else { return nil }
        rolled = part > 0.96 ? 1 : max(0, part)
        return rolled == 1 ? true : nil
    }
}

/// Plans of doors between two rooms. Whoever enters goes to where the door opens.
struct MezuzahHinges {
    static let question = "ימין לפי הדלת", miss = "נכנסים לאן שהדלת נפתחת"

    let doors: [MezuzahHinge]
    private(set) var at = 0

    init(_ doors: [MezuzahHinge]) { self.doors = doors }

    var door: MezuzahHinge { doors[min(at, doors.count - 1)] }

    /// `right` is the side of the plan that got the mezuzah.
    mutating func fix(right: Bool) -> Bool? {
        guard at < doors.count else { return nil }
        guard doors[at].opensUp == right else { return false }
        at += 1
        return at == doors.count ? true : nil
    }
}

enum MezuzahTask {
    case fix(MezuzahFixing), house(MezuzahHouse), scroll(MezuzahScroll), hinges(MezuzahHinges)

    var key: String {
        switch self {
        case .fix(let round): "\(round.inside)\(round.tilt?.rawValue ?? "")\(round.look)"
        case .house(let round): round.rooms.map(\.rawValue).sorted().joined(separator: ",")
        case .scroll(let round): "\(round.cards)"
        case .hinges(let round): round.doors.map { "\($0.opensUp)\($0.hingeRight)" }.joined(separator: ",")
        }
    }

    static func deal(level: Level) -> [MezuzahTask] {
        switch level {
        case .baby, .little:
            return [.fix(MezuzahFixing(look: Int.random(in: 0..<3))), .house(MezuzahHouse([.entrance, .living, .bedroom], [.toilet])),
                    .fix(MezuzahFixing(look: Int.random(in: 3..<6))), .house(MezuzahHouse([.entrance, .kitchen, .children, .study], [.bath, .toilet]))]
        case .big:
            let needs = [MezuzahRoom.entrance, .living, .kitchen, .children].shuffled().prefix(3)
            return [.fix(MezuzahFixing(inside: true, look: Int.random(in: 0..<6))), .scroll(MezuzahScroll()), .house(MezuzahHouse(Array(needs), [.bath, .toilet, .sukkah]))]
        case .teen:
            let tilts = MezuzahTilt.allCases.shuffled(), needs = [MezuzahRoom.study, .kitchen, .living, .bedroom].shuffled().prefix(3)
            let doors = [true, false, Bool.random()].map { MezuzahHinge(opensUp: $0, hingeRight: Bool.random()) }
            return [.fix(MezuzahFixing(tilt: tilts[0], look: Int.random(in: 0..<3))), .hinges(MezuzahHinges(doors.shuffled())), .fix(MezuzahFixing(tilt: tilts[1], look: Int.random(in: 3..<6))),
                    .house(MezuzahHouse(Array(needs), [.sukkah, .closet, Bool.random() ? .bath : .toilet]))]
        }
    }
}

struct MezuzahGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [MezuzahTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "MEZUZAH:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    MezuzahTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: MezuzahTask) -> some View {
        switch task {
        case .fix(let round): MezuzahFixingBoard(s: s, round: round, total: rounds.count)
        case .house(let round): MezuzahHouseBoard(s: s, round: round, total: rounds.count)
        case .scroll(let round): MezuzahScrollBoard(s: s, round: round, total: rounds.count)
        case .hinges(let round): MezuzahHingesBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

/// The one mezuzah that is dragged to its places.
private struct MezuzahHand: View {
    @ObservedObject var s: GameSession
    let space: String
    var lit = false
    let shake: CGFloat
    let hover: (CGPoint?) -> Void
    let drop: (CGPoint) -> Void

    var body: some View {
        PrayerHand(s: s, cards: [0], height: 104, narrow: 3, space: space, name: { _ in "מזוזה" }, shown: { _ in true }, lit: { _ in lit }, shake: { _ in shake }, hover: hover,
                   drop: { _, point in drop(point) }, tap: { _ in s.reader.preview("מזוזה") }) { _ in art("mezuzah").padding(4) }
            .zIndex(1)
    }
}

// MARK: - The door

private struct MezuzahFixingBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MezuzahFixing
    let total: Int
    @State private var over: MezuzahPlace?
    @State private var shake: CGFloat = 0
    @State private var frames = [MezuzahPlace: CGRect]()

    private static let woods = [0x9C6236, 0x5F7F9E, 0x7A4E7E, 0x4E7D5B, 0xB4553F, 0x6B5A48]
    private func wood(_ light: Double) -> Color {
        let hex = Self.woods[round.look]
        func channel(_ shift: Int) -> Double { min(1, max(0, Double(hex >> shift & 255) / 255 + light)) }
        return Color(red: channel(16), green: channel(8), blue: channel(0))
    }

    var body: some View {
        let there = s.solved || round.placed
        VStack(spacing: 10) {
            if let title = round.tilt?.rawValue {
                Button { s.reader.preview(title) } label: {
                    label(title, 22, .white).lineLimit(1).minimumScaleFactor(0.7).padding(.vertical, 6).frame(maxWidth: .infinity).background(Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 14))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(title) })).accessibilityIdentifier("title")
            }
            GeometryReader { area in
                let high = area.size.height * 0.95, wide = min(area.size.width * 0.92, high * 0.86)
                ZStack(alignment: .bottom) {
                    Canvas { ctx, size in wall(size, in: &ctx) }
                    VStack(spacing: 0) {
                        UnevenRoundedRectangle(topLeadingRadius: 12, topTrailingRadius: 12).fill(wood(-0.1)).frame(height: high * 0.1)
                        HStack(spacing: 0) {
                            post(false, high * 0.9, there).frame(width: wide * 0.21)
                            MezuzahDoorway(inside: round.inside).frame(width: wide * 0.58)
                            post(true, high * 0.9, there).frame(width: wide * 0.21)
                        }
                        .frame(height: high * 0.9)
                    }
                    .frame(width: wide, height: high)
                }
                .frame(width: area.size.width, height: area.size.height)
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                if round.placed { turns } else {
                    MezuzahHand(s: s, space: "door", lit: s.hint, shake: shake, hover: { point in over = point.flatMap(under) }, drop: { point in if let place = under(point) { give(place) } })
                }
            }
        }
        .coordinateSpace(name: "door")
        .onAppear {
            s.begin(total: total, question: MezuzahFixing.question, source: round.inside ? "מבט מתוך הבית: הילד נכנס אלינו" : "הילד נכנס בדלת", hint: true,
                    narration: [round.tilt?.rawValue].compactMap { $0 }.map(say))
        }
    }

    private func under(_ point: CGPoint) -> MezuzahPlace? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ place: MezuzahPlace) {
        guard !s.solved, !round.placed else { return }
        s.dismissHint()
        let result = round.put(place)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? MezuzahFixing.done : nil, missName: round.reason(place)) }
    }

    private func turn(_ by: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        var next = round
        let result = next.turn(by)
        withAnimation(.easeInOut(duration: 0.3)) { round = next }
        if let result { s.answer(result, completionName: result ? MezuzahFixing.done : nil, missName: round.tilt?.miss) }
    }

    private func post(_ right: Bool, _ high: CGFloat, _ there: Bool) -> some View {
        ZStack(alignment: .top) {
            LinearGradient(colors: [wood(0.13), wood(0)], startPoint: .leading, endPoint: .trailing)
            ForEach(1..<3, id: \.self) { i in Rectangle().fill(.white.opacity(0.33)).frame(height: 2).offset(y: high * CGFloat(i) / 3) }
            VStack(spacing: 0) {
                ForEach(MezuzahHeight.allCases, id: \.self) { height in
                    let place = MezuzahPlace(right: right, height: height), lit = over == place || (s.hint && !there && place == round.goal)
                    Button { give(place) } label: { (lit ? Color(hex: "FFC23C").opacity(0.6) : Color.clear).frame(height: high * height.part).contentShape(Rectangle()) }
                        .buttonStyle(AnswerStyle(preview: { s.reader.preview(height.name) })).modifier(Placed(space: "door") { frames[place] = $0 }).accessibilityLabel(height.name).accessibilityIdentifier("place-\(right)-\(height)")
                }
            }
            if there, right == round.goal.right {
                art("mezuzah").frame(height: high * 0.22).rotationEffect(.degrees(Double(s.solved ? round.tilt?.rest ?? 0 : round.angle))).offset(y: high * 0.14).allowsHitTesting(false)
            }
        }
        .frame(height: high)
    }

    private var turns: some View {
        HStack(spacing: 14) {
            ForEach([-15, 15], id: \.self) { by in
                Button { turn(by) } label: {
                    HStack(spacing: 6) {
                        if by < 0 { arrow(by) }
                        art("mezuzah").rotationEffect(.degrees(Double(by) * 2)).padding(.vertical, 10)
                        if by > 0 { arrow(by) }
                    }
                    .frame(width: 150, height: 110).background(.white, in: RoundedRectangle(cornerRadius: 18))
                    .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: s.hint && by < 0 ? "E79D13" : "DFD5BF"), lineWidth: s.hint && by < 0 ? 5 : 2))
                }
                .buttonStyle(AnswerStyle(preview: {})).accessibilityLabel(by < 0 ? "שמאלה" : "ימינה").accessibilityIdentifier(by < 0 ? "turn-left" : "turn-right")
            }
        }
    }

    private func arrow(_ by: Int) -> some View {
        Image(systemName: by < 0 ? "arrow.counterclockwise" : "arrow.clockwise").font(.system(size: 28, weight: .bold)).foregroundStyle(Color(hex: "2F78C8"))
    }

    /// Stones outside, or wallpaper inside.
    private func wall(_ size: CGSize, in ctx: inout GraphicsContext) {
        func box(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ hex: String, _ corner: CGFloat = 0) {
            ctx.fill(Path(roundedRect: CGRect(x: x, y: y, width: w, height: h), cornerRadius: corner), with: .color(Color(hex: hex)))
        }
        if round.inside {
            box(0, 0, size.width, size.height, "F7E3C0")
            for i in 0..<15 { box(size.width * CGFloat(i) / 14 - 4, 0, 8, size.height, "F1D5A6") }
            box(0, size.height * 0.96, size.width, size.height * 0.04, "B98A5A")
            return
        }
        box(0, 0, size.width, size.height, "CDB48A")
        let high = max(1, size.height / 11), wide = high * 2
        for y in 0..<11 {
            for x in -1...Int(size.width / wide) {
                box(CGFloat(x) * wide + CGFloat(y % 2) * wide / 2 + 1, CGFloat(y) * high + 1, wide - 2, high - 2, (x * 7 + y * 3 + round.look) % 4 == 0 ? "E6D0A6" : "DDC698", 4)
            }
        }
        box(0, size.height * 0.96, size.width, size.height * 0.04, "9A8F80")
    }
}

/// What is behind the door, with the child who enters.
private struct MezuzahDoorway: View {
    let inside: Bool

    var body: some View {
        GeometryReader { area in
            let w = area.size.width, h = area.size.height
            ZStack(alignment: .bottom) {
                LinearGradient(colors: inside ? [Color(hex: "8FD3F4"), Color(hex: "E3F6FD")] : [Color(hex: "FFF0CC"), Color(hex: "FFE0A3")], startPoint: .top, endPoint: .bottom)
                Rectangle().fill(Color(hex: inside ? "8CC56A" : "C98F5A")).frame(height: h * (inside ? 0.34 : 0.28))
                if inside {
                    Path { path in
                        path.move(to: CGPoint(x: w * 0.36, y: h * 0.66))
                        path.addLine(to: CGPoint(x: w * 0.64, y: h * 0.66))
                        path.addLine(to: CGPoint(x: w, y: h))
                        path.addLine(to: CGPoint(x: 0, y: h))
                    }
                    .fill(Color(hex: "E3CFA4"))
                    art("tree_green").frame(width: w * 0.42, height: w * 0.42).position(x: w * 0.21, y: h * 0.3 + w * 0.21)
                    ZStack {
                        art("child")
                        art("child_happy")
                    }
                    .frame(height: h * 0.62)
                } else {
                    art("couch").frame(width: w * 0.75, height: w * 0.75).offset(y: -h * 0.24)
                    art("boy_back_0").frame(height: h * 0.6)
                }
            }
            .frame(width: w, height: h)
        }
        .clipped().allowsHitTesting(false).accessibilityHidden(true)
    }
}

// MARK: - The house

private struct MezuzahHouseBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MezuzahHouse
    let total: Int
    @State private var over: MezuzahRoom?
    @State private var shake: CGFloat = 0
    @State private var frames = [MezuzahRoom: CGRect]()

    var body: some View {
        VStack(spacing: 0) {
            Canvas { ctx, size in roof(size, in: &ctx) }.frame(height: 46)
            GeometryReader { area in
                let columns = area.size.width > 620 ? (round.rooms.count == 4 ? 4 : 3) : 2
                let rows = stride(from: 0, to: round.rooms.count, by: columns).map { Array(round.rooms[$0..<min($0 + columns, round.rooms.count)]) }
                VStack(spacing: 6) { ForEach(rows, id: \.self) { row in HStack(spacing: 6) { ForEach(row.reversed(), id: \.self) { cell($0) } } } }.padding(6).background(Color(hex: "8A5B36"))
            }
            .padding(.bottom, 10)
            if !s.solved { MezuzahHand(s: s, space: "house", shake: shake, hover: { point in over = point.flatMap(under) }, drop: { point in if let room = under(point) { give(room) } }) }
        }
        .coordinateSpace(name: "house")
        .onAppear {
            s.begin(total: total, question: MezuzahHouse.question, source: "חדר שגרים בו צריך מזוזה בפתח", hint: true)
            s.onNumber = { if round.rooms.indices.contains($0) { give(round.rooms[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> MezuzahRoom? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ room: MezuzahRoom) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.fix(room)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? MezuzahHouse.ready : nil, missName: MezuzahHouse.noNeed) } else { s.reader.preview(room.rawValue) }
    }

    private func cell(_ room: MezuzahRoom) -> some View {
        let done = s.solved ? room.needs : round.done.contains(room), lit = over == room || (s.hint && room.needs && !done)
        return Button { give(room) } label: {
            HStack(spacing: 0) {
                VStack(spacing: 4) {
                    art(room.picture).frame(maxHeight: 130)
                    label(room.rawValue, 17).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center)
                }
                .padding(6).frame(maxWidth: .infinity, maxHeight: .infinity)
                // The doorpost of the room.
                GeometryReader { area in
                    Color(hex: "B98A5A")
                    if done { art("mezuzah").frame(width: 28, height: area.size.height * 0.45).offset(y: 14) }
                }
                .frame(width: 28)
            }
            .background(Color(hex: room.hex)).overlay(Rectangle().strokeBorder(lit ? Color(hex: "E79D13") : Color.clear, lineWidth: 5))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(room.rawValue) })).modifier(Placed(space: "house") { frames[room] = $0 })
        .accessibilityLabel(room.rawValue).accessibilityIdentifier("room-\(room)")
    }

    private func roof(_ size: CGSize, in ctx: inout GraphicsContext) {
        func line(_ part: CGFloat) -> (CGPoint, CGPoint) {
            let x = size.width * 0.14 * (1 - part)
            return (CGPoint(x: x, y: size.height * part), CGPoint(x: size.width - x, y: size.height * part))
        }
        let top = line(0), bottom = line(1)
        var tiles = Path()
        tiles.addLines([top.0, top.1, bottom.1, bottom.0])
        ctx.fill(tiles, with: .color(Color(hex: "C4553D")))
        for i in 1..<3 {
            let row = line(CGFloat(i) / 3)
            ctx.stroke(Path { $0.addLines([row.0, row.1]) }, with: .color(Color(hex: "A2412C")), lineWidth: 3)
        }
    }
}

// MARK: - The parchment

private struct MezuzahScrollBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MezuzahScroll
    let total: Int
    @State private var missed: MezuzahPassage?
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero
    @State private var from: CGFloat?

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in sheet(CGSize(width: max(1, area.size.width - 44), height: max(1, area.size.height - 44))).padding(22) }
                .background(Color(hex: "7A5233"), in: RoundedRectangle(cornerRadius: 24)).overlay(RoundedRectangle(cornerRadius: 24).strokeBorder(over ? Color(hex: "FFC23C") : Color.clear, lineWidth: 5))
                .contentShape(Rectangle())
                .teaches("roll", round.full && !s.solved, (0.2, 0.5), (0.7, 0.5))
                .gesture(DragGesture(minimumDistance: 0).onChanged { move in
                    guard round.full, !s.solved else { return }
                    let start = from ?? round.rolled
                    from = start
                    roll(to: start + move.translation.width / max(1, frame.width))
                }.onEnded { move in
                    from = nil
                    // A tap rolls a quarter.
                    if round.full, !s.solved, abs(move.translation.width) < 6 { withAnimation { roll(to: round.rolled + 0.25) } }
                })
                .modifier(Placed(space: "scroll") { frame = $0 }).accessibilityElement(children: .contain).accessibilityIdentifier("parchment")
            if !s.solved {
                if round.full {
                    Button { s.reader.preview(MezuzahScroll.rollIt) } label: { label(MezuzahScroll.rollIt, 24).padding(14).frame(maxWidth: .infinity).background(.white, in: RoundedRectangle(cornerRadius: 16)) }
                        .buttonStyle(AnswerStyle(preview: { s.reader.preview(MezuzahScroll.rollIt) })).accessibilityIdentifier("roll-it")
                } else {
                    PrayerHand(s: s, cards: round.cards, height: 72, narrow: 2, words: true, space: "scroll", name: \.rawValue, shown: { !round.written.contains($0) },
                               lit: { s.hint && round.next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.map { frame.contains($0) } ?? false },
                               drop: { passage, point in if frame.contains(point) { give(passage) } }, tap: give) { passage in
                        label("\(passage.rawValue)…", 20).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).padding(4)
                    }
                    .zIndex(1)
                }
            }
        }
        .coordinateSpace(name: "scroll")
        .onAppear {
            s.begin(total: total, question: MezuzahScroll.question, source: "שתי פרשיות, ואז גוללים מהסוף להתחלה", hint: true)
            s.onNumber = { index in
                guard !s.solved else { return }
                if round.full { roll(to: round.rolled + 0.25) } else if round.cards.indices.contains(index) { give(round.cards[index]) }
            }
        }
    }

    private func give(_ passage: MezuzahPassage) {
        guard !s.solved, !round.full, !round.written.contains(passage) else { return }
        s.dismissHint()
        if round.write(passage) == false {
            missed = passage
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
            s.answer(false, completionName: nil, missName: passage == .vehaya ? MezuzahPassage.shema.rawValue : MezuzahScroll.inTefillin)
        } else {
            s.reader.preview(round.full ? MezuzahScroll.rollIt : passage.rawValue)
        }
    }

    private func roll(to part: CGFloat) {
        s.dismissHint()
        if round.roll(to: part) == true { s.answer(true, completionName: MezuzahScroll.done) }
    }

    private func sheet(_ size: CGSize) -> some View {
        let high = min(size.height, size.width * 0.9), part = s.solved ? 1 : round.rolled, open = size.width * (1 - part), lines = s.solved ? [.shema, .vehaya] : round.written
        // The roll grows a little as the parchment gets shorter.
        let roll = high * (0.1 + 0.16 * part)
        return ZStack(alignment: .leading) {
            LinearGradient(colors: [Color(hex: "FFF6DC"), Color(hex: "F0DDB0")], startPoint: .top, endPoint: .bottom)
                .overlay(alignment: .trailing) {
                    VStack(spacing: 12) { ForEach(0..<2, id: \.self) { i in passage(i, lines, high) } }.padding(18).frame(width: size.width, height: high)
                }
                .frame(width: max(0, open), height: high).clipped().offset(x: size.width - open)
            if s.solved {
                art("mezuzah").frame(width: size.width, height: high)
            } else if round.full, let image = Art.load("object_scroll_rolled") {
                Image(uiImage: image).resizable().frame(width: roll, height: high).offset(x: min(size.width - roll, size.width - open - roll / 2))
                if round.rolled == 0 { Image(systemName: "arrow.right").font(.system(size: 64, weight: .heavy)).foregroundStyle(Color(hex: "E79D13")).offset(x: roll + 10) }
            }
        }
        .frame(width: size.width, height: size.height, alignment: .leading)
    }

    @ViewBuilder private func passage(_ i: Int, _ lines: [MezuzahPassage], _ high: CGFloat) -> some View {
        ZStack {
            if i < lines.count {
                VStack(spacing: 6) {
                    label("\(lines[i].rawValue)…", 27, Color(hex: "2B2320")).lineLimit(1).minimumScaleFactor(0.7)
                    Canvas { ctx, size in
                        for y in 0..<4 {
                            let at = size.height * (0.15 + CGFloat(y) * 0.25)
                            ctx.stroke(Path { $0.addLines([CGPoint(x: y == 3 ? size.width * 0.35 : 0, y: at), CGPoint(x: size.width, y: at)]) }, with: .color(Color(hex: "3A2F28").opacity(0.33)),
                                       style: StrokeStyle(lineWidth: 5, dash: [17, 6, 26, 6, 11, 6]))
                        }
                    }
                    .frame(height: high * 0.2)
                }
            } else {
                RoundedRectangle(cornerRadius: 12).strokeBorder(Color(hex: "A9854E").opacity(0.4), lineWidth: 2)
                label("\(i + 1)", 26, Color(hex: "A9854E"))
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

// MARK: - The hinge

private struct MezuzahHingesBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MezuzahHinges
    let total: Int
    @State private var over: Bool?
    @State private var shake: CGFloat = 0
    @State private var frames = [Bool: CGRect]()

    var body: some View {
        let door = round.door
        VStack(spacing: 10) {
            GeometryReader { area in
                let gap = min(area.size.width * 0.36, area.size.height * 0.34), middle = CGPoint(x: area.size.width / 2, y: area.size.height / 2), boy = gap * 0.9
                ZStack {
                    Canvas { ctx, size in plan(size, door, gap, in: &ctx) }
                    // Whoever enters stands in front of the door that opens away.
                    if s.hint || s.solved {
                        ZStack {
                            if door.opensUp { art("boy_back_0") } else {
                                art("child")
                                art("child_happy")
                            }
                        }
                        .frame(width: boy, height: boy).position(x: middle.x, y: middle.y + (door.opensUp ? 1 : -1) * (24 + boy / 2))
                    }
                    ForEach([false, true], id: \.self) { right in post(right, door).position(x: middle.x + (right ? 1 : -1) * (gap / 2 + 37), y: middle.y) }
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24)).accessibilityElement(children: .contain).accessibilityIdentifier("plan")
            if !s.solved {
                HStack(spacing: 6) { ForEach(round.doors.indices.reversed(), id: \.self) { i in Capsule().fill(i < round.at ? Color(hex: "3FA35B") : Color.black.opacity(0.13)).frame(height: 12) } }
                MezuzahHand(s: s, space: "hinge", shake: shake, hover: { point in over = point.flatMap(under) }, drop: { point in if let right = under(point) { give(right) } })
            }
        }
        .coordinateSpace(name: "hinge")
        .onAppear { s.begin(total: total, question: MezuzahHinges.question, source: "היכר ציר: מבט מלמעלה על פתח בין שני חדרים", hint: true) }
    }

    private func under(_ point: CGPoint) -> Bool? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ right: Bool) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.fix(right: right)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? MezuzahFixing.done : nil, missName: MezuzahHinges.miss) }
    }

    private func post(_ right: Bool, _ door: MezuzahHinge) -> some View {
        let lit = over == right || (s.hint && door.opensUp == right)
        return Button { give(right) } label: {
            ZStack {
                Circle().fill(lit ? Color(hex: "FFC23C").opacity(0.8) : Color.white.opacity(0.53))
                Circle().strokeBorder(Color(hex: "E79D13"), lineWidth: 3)
                if s.solved, door.opensUp == right { art("mezuzah").padding(8) }
            }
            .frame(width: 86, height: 86)
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview("מזוזת הפתח") })).modifier(Placed(space: "hinge") { frames[right] = $0 })
        .accessibilityLabel(right ? "ימין" : "שמאל").accessibilityIdentifier("post-\(right)")
    }

    /// Two rooms from above, their wall, and a door that swings over one of them.
    private func plan(_ size: CGSize, _ door: MezuzahHinge, _ gap: CGFloat, in ctx: inout GraphicsContext) {
        let y = size.height / 2, tile: CGFloat = 46, left = size.width / 2 - gap / 2
        func box(_ rect: CGRect, _ hex: String) { ctx.fill(Path(rect), with: .color(Color(hex: hex))) }
        for (i, colors) in [("E9CFA0", "DDBD86"), ("CFE3EC", "BCD6E2")].enumerated() {
            let top = CGFloat(i) * y
            box(CGRect(x: 0, y: top, width: size.width, height: y), colors.0)
            for x in 0...Int(size.width / tile) {
                for r in 0...Int(y / tile) where (x + r) % 2 == 0 { box(CGRect(x: CGFloat(x) * tile, y: top + CGFloat(r) * tile, width: tile, height: min(tile, y - CGFloat(r) * tile)), colors.1) }
            }
        }
        box(CGRect(x: 0, y: y - 13, width: left, height: 26), "6B4A34")
        box(CGRect(x: left + gap, y: y - 13, width: size.width - left - gap, height: 26), "6B4A34")
        let hinge = CGPoint(x: door.hingeRight ? left + gap : left, y: y), up: CGFloat = door.opensUp ? -1 : 1
        let start = door.hingeRight ? 180.0 : 0, end = door.opensUp ? 270.0 : 90
        var arc = Path()
        // From the wall to the open door, by the short way.
        arc.addArc(center: hinge, radius: gap, startAngle: .degrees(start == 0 && end == 270 ? 360 : start), endAngle: .degrees(end), clockwise: (start == 180) != door.opensUp)
        var swept = arc
        swept.addLine(to: hinge)
        swept.closeSubpath()
        ctx.fill(swept, with: .color(Color(hex: "2F78C8").opacity(0.33)))
        ctx.stroke(arc, with: .color(Color(hex: "2F78C8")), style: StrokeStyle(lineWidth: 3, dash: [8, 6]))
        ctx.stroke(Path { $0.addLines([hinge, CGPoint(x: hinge.x, y: y + gap * up)]) }, with: .color(Color(hex: "B4631F")), style: StrokeStyle(lineWidth: 13, lineCap: .round))
        ctx.fill(Path(ellipseIn: CGRect(x: hinge.x - 9, y: y - 9, width: 18, height: 18)), with: .color(Color(hex: "6B4225")))
    }
}
