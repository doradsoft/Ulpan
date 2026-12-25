import SwiftUI

/// What is put on, in this order. Keep everything here in sync with Compose.
enum TefillinPiece: String, CaseIterable {
    case tallit = "טלית", yad = "של יד", rosh = "של ראש"

    var picture: String { self == .tallit ? "garment_gadol" : "tefillin_\(self)" }
    var before: String { "קודם \(rawValue)" }
}

/// A place on the body. The writing hand is the strong one. The places are parts of the picture, from its top left.
enum TefillinSpot: CaseIterable {
    case hair, brow, chest, strongArm, strongHand, weakArm, weakHand

    var frame: CGRect {
        let (x, y, width, height): (CGFloat, CGFloat, CGFloat, CGFloat) = switch self {
        case .hair: (0.5, 0.13, 0.4, 0.15)
        case .brow: (0.5, 0.27, 0.4, 0.13)
        case .chest: (0.5, 0.7, 0.42, 0.5)
        case .strongArm: (0.2, 0.58, 0.2, 0.24)
        case .strongHand: (0.17, 0.86, 0.24, 0.28)
        case .weakArm: (0.8, 0.58, 0.2, 0.24)
        case .weakHand: (0.83, 0.86, 0.24, 0.28)
        }
        return CGRect(x: x - width / 2, y: y - height / 2, width: width, height: height)
    }

    var name: String {
        switch self {
        case .hair: "שיער"
        case .brow: "מצח"
        case .chest: "גוף"
        case .strongArm, .strongHand: "היד שכותבת"
        case .weakArm, .weakHand: "היד השנייה"
        }
    }
}

/// Everything is put on in its order and in its place: the arm and its seven turns, the head, and then the turns of the hand.
/// Nothing is said between the arm and the head.
struct TefillinDress {
    static let question = "מניחים תפילין", done = "בוקר טוב!", weakHand = "על היד החלשה", higher = "גבוה יותר", head = "על הראש", arm = "על הזרוע", body = "על הגוף", noTalk = "לא מדברים עכשיו", whatsUp = "מה נשמע?"
    static let source = "על היד שלא כותבים בה, ובראש היכן שמתחיל השיער"
    static let windQuestion = "שבע כריכות", handQuestion = "כורכים על כף היד", inOrder = "לפי הסדר"
    /// The turns around the forearm, from the elbow to the wrist, and the turns around the hand. The shape of those is a matter of custom, so every one of them is good.
    static let allTurns = 7, handTurns = 3

    let lefty: Bool, pieces: [TefillinPiece]
    private(set) var worn = [TefillinPiece]()
    private(set) var turns = 0, hand = 0

    var winding: Bool { worn.contains(.yad) && turns < Self.allTurns }
    var handing: Bool { worn.contains(.rosh) && hand < Self.handTurns }
    var done: Bool { hand == Self.handTurns }

    init(lefty: Bool, tallit: Bool) {
        self.lefty = lefty
        pieces = tallit ? [.tallit, .yad, .rosh] : [.yad, .rosh]
    }

    var next: TefillinPiece? { worn.count < pieces.count ? pieces[worn.count] : nil }

    /// Somebody talks to the boy after the arm and before the head.
    var disturbed: Bool { worn.last == .yad && !winding }

    /// Puts it on, or tells what is wrong.
    mutating func put(_ piece: TefillinPiece, on spot: TefillinSpot) -> String? {
        guard let next, !worn.contains(piece), !winding else { return nil }
        guard piece == next else { return next.before }
        let fault: String?
        switch piece {
        case .tallit: fault = [.chest, .strongArm, .weakArm].contains(spot) ? nil : Self.body
        case .yad:
            switch spot {
            case .weakArm: fault = nil
            case .weakHand: fault = Self.higher
            case .strongArm, .strongHand: fault = Self.weakHand
            default: fault = Self.arm
            }
        case .rosh: fault = spot == .hair ? nil : spot == .brow ? Self.higher : Self.head
        }
        if fault == nil { worn.append(piece) }
        return fault
    }

    /// A pass over the arm at `place`, which goes from 0 at the elbow to 1 at the wrist, or a tap. A turn far from the last one has to wait.
    mutating func wind(_ place: CGFloat?) -> Bool {
        if handing {
            hand += 1
        } else if winding {
            if let place, !(-0.6...2.2).contains(place * CGFloat(Self.allTurns) - CGFloat(turns)) { return false }
            turns += 1
        }
        return true
    }
}

/// What was put on last comes off first, so the head never stays without the arm.
struct TefillinUndress {
    static let question = "חולצים תפילין", done = "הכול בתיק!"

    let lefty: Bool, pieces: [TefillinPiece]
    private(set) var worn: [TefillinPiece]

    init(lefty: Bool, tallit: Bool) {
        self.lefty = lefty
        pieces = tallit ? [.tallit, .yad, .rosh] : [.yad, .rosh]
        worn = pieces
    }

    mutating func take(_ piece: TefillinPiece) -> Bool? {
        guard worn.contains(piece) else { return nil }
        guard piece == worn.last else { return false }
        worn.removeLast()
        return worn.isEmpty ? true : nil
    }
}

/// The box slides over the head and the knot slides down its back, until both are in their places.
struct TefillinHead {
    static let question = "איפה הבית והקשר?", done = "בדיוק במקום!", backward = "אחורה יותר", forward = "קדימה יותר", higher = "גבוה יותר", lower = "נמוך יותר", house = "הבית", knot = "הקשר"

    /// From the forehead over the top of the head, on a picture 400 wide.
    static let top = [(98, 150), (102, 112), (116, 80), (140, 54), (174, 34), (214, 27), (256, 32), (296, 52), (326, 84)].map { CGPoint(x: $0.0, y: $0.1) }

    /// From the back of the head down the neck.
    static let nape = [(344, 116), (350, 156), (347, 200), (336, 240), (318, 270), (304, 304), (312, 338), (326, 372)].map { CGPoint(x: $0.0, y: $0.1) }

    /// The box is all behind the first hair and before the soft place of a baby's head, and all of the knot is where the skull ends, over the hollow.
    static let boxPlace: ClosedRange<CGFloat> = 0.33...0.58, knotPlace: ClosedRange<CGFloat> = 0.31...0.47

    private(set) var box: CGFloat = Bool.random() ? 0.04 : 0.85
    private(set) var tied: CGFloat = Bool.random() ? 0.05 : 0.97
    private(set) var boxed = false, knotted = false

    var solved: Bool { boxed && knotted }

    mutating func slide(knot: Bool, to part: CGFloat) {
        if knot, !knotted { tied = min(1, max(0, part)) }
        if !knot, !boxed { box = min(1, max(0, part)) }
    }

    /// The finger left one of them where it is. Tells which way to go when it is not in its place.
    mutating func rest(knot: Bool) -> String? {
        guard !(knot ? knotted : boxed) else { return nil }
        let part = knot ? tied : box, good = knot ? Self.knotPlace : Self.boxPlace
        if part < good.lowerBound { return knot ? Self.lower : Self.backward }
        if part > good.upperBound { return knot ? Self.higher : Self.forward }
        if knot { knotted = true } else { boxed = true }
        return nil
    }

    static func at(_ path: [CGPoint], _ part: CGFloat) -> CGPoint {
        let way = min(1, max(0, part)) * CGFloat(path.count - 1), i = min(Int(way), path.count - 2), left = way - CGFloat(i)
        return CGPoint(x: path[i].x + (path[i + 1].x - path[i].x) * left, y: path[i].y + (path[i + 1].y - path[i].y) * left)
    }

    static func nearest(_ path: [CGPoint], _ point: CGPoint) -> CGFloat {
        func away(_ part: CGFloat) -> CGFloat {
            let here = at(path, part)
            return hypot(here.x - point.x, here.y - point.y)
        }
        return (0...100).map { CGFloat($0) / 100 }.min { away($0) < away($1) } ?? 0
    }
}

/// A set of cards and places.
enum TefillinSet: CaseIterable {
    /// One strip with all four passages for the arm (place 4), and four strips for the head.
    case rooms
    case rashi, tam, ashkenaz, sepharad, shin

    var question: String {
        switch self {
        case .rooms: "איזה קלף לאן?"
        case .rashi, .tam: "מה סדר הפרשיות?"
        case .ashkenaz, .sepharad: "מה מברכים?"
        case .shin: "איזו שין בכל צד?"
        }
    }
    var source: String {
        switch self {
        case .rooms: "ארבעה בתים בשל ראש, בית אחד בשל יד"
        case .rashi, .tam: "הסדר מימין לשמאל, למי שעומד מול המניח"
        case .ashkenaz: "הרמ״א: ואחר כך אומרים ברוך שם"
        case .sepharad: "השולחן ערוך, כשלא מפסיקים בין של יד לשל ראש"
        case .shin: "ימין ושמאל של מי שמניח"
        }
    }
    var title: String? {
        switch self {
        case .rashi: "לפי רש״י"
        case .tam: "לפי רבינו תם"
        case .ashkenaz: "מנהג אשכנז"
        case .sepharad: "מנהג ספרד"
        default: nil
        }
    }
    var cards: [String] {
        switch self {
        case .rooms: ["ארבע פרשיות"] + Array(repeating: "פרשייה אחת", count: 4)
        case .rashi, .tam: ["קדש", "והיה כי יביאך", "שמע", "והיה אם שמוע"]
        case .ashkenaz, .sepharad: ["להניח תפילין", "על מצוות תפילין", "בלי ברכה נוספת"]
        case .shin: ["שלשה ראשים", "ארבעה ראשים"]
        }
    }
    /// How a place is called before its card comes.
    func slot(_ i: Int) -> String {
        switch self {
        case .rooms where i == 4: TefillinPiece.yad.rawValue
        case .shin: i == 0 ? "ימין" : "שמאל"
        default: Pairs.placeNames[i]
        }
    }
    /// The places where every card may go to. A card without places stays in the hand.
    var right: [Set<Int>] {
        switch self {
        case .rooms: [[4]] + Array(repeating: [0, 1, 2, 3], count: 4)
        case .rashi: [[0], [1], [2], [3]]
        case .tam: [[0], [1], [3], [2]]
        case .ashkenaz: [[0], [1], []]
        case .sepharad: [[0], [], [1]]
        case .shin: [[0], [1]]
        }
    }
    var done: String {
        switch self {
        case .rooms: "הכול בפנים!"
        case .rashi, .tam: "הסדר נכון!"
        case .ashkenaz, .sepharad: "אמן!"
        case .shin: "יפה מאוד!"
        }
    }
}

/// Cards that are put in their places.
struct TefillinMatch {
    static let notHere = "לא כאן", rightSide = "ימין", leftSide = "שמאל"

    let set: TefillinSet, order: [Int]
    /// The card in every place.
    private(set) var placed = [Int: Int]()

    init(_ set: TefillinSet) {
        self.set = set
        order = Array(set.cards.indices).shuffled()
    }

    mutating func put(_ card: Int, in slot: Int) -> Bool? {
        guard placed[slot] == nil, !placed.values.contains(card) else { return nil }
        guard set.right[card].contains(slot) else { return false }
        placed[slot] = card
        return placed.count == set.right.filter { !$0.isEmpty }.count ? true : nil
    }
}

/// A day of the year. On a day that is a sign by itself there are no תפילין.
enum TefillinDay: String, CaseIterable {
    case tuesday = "יום שלישי", newMonth = "ראש חודש", hanukkah = "חנוכה", purim = "פורים", ninthOfAv = "תשעה באב במנחה"
    case shabbat = "שבת", newYear = "ראש השנה", kippur = "יום כיפור", shavuot = "שבועות"

    var worn: Bool { ![.shabbat, .newYear, .kippur, .shavuot].contains(self) }
}

/// The leaves of the year. Every day of תפילין is stamped.
struct TefillinDays {
    static let question = "מתי מניחים תפילין?", done = "הכול נכון!", sign = "היום הוא אות"

    let days: [TefillinDay]
    private(set) var stamped = Set<TefillinDay>()

    init() { days = (TefillinDay.allCases.filter(\.worn).shuffled().prefix(5) + TefillinDay.allCases.filter { !$0.worn }.shuffled().prefix(3)).shuffled() }

    mutating func stamp(_ day: TefillinDay) -> Bool? {
        guard !stamped.contains(day) else { return nil }
        guard day.worn else { return false }
        stamped.insert(day)
        return stamped.count == days.filter(\.worn).count ? true : nil
    }
}

enum TefillinTask {
    case dress(TefillinDress), undress(TefillinUndress), head(TefillinHead), match(TefillinMatch), days(TefillinDays)

    var key: String {
        switch self {
        case .dress(let round): "dress\(round.lefty)"
        case .undress(let round): "undress\(round.lefty)"
        case .head(let round): "\(round.box)\(round.tied)"
        case .match(let round): "\(round.set)\(round.order)"
        case .days(let round): "\(round.days)"
        }
    }

    static func deal(level: Level) -> [TefillinTask] {
        guard level == .teen else {
            let lefty = Bool.random()
            return [.dress(TefillinDress(lefty: lefty, tallit: false)), .head(TefillinHead()), .match(TefillinMatch(.rooms)), .undress(TefillinUndress(lefty: !lefty, tallit: false))]
        }
        let orders: [TefillinSet] = Bool.random() ? [.rashi, .tam] : [.tam, .rashi]
        return [.dress(TefillinDress(lefty: Int.random(in: 0..<3) > 0, tallit: true)), .match(TefillinMatch(orders[0])), .match(TefillinMatch(Bool.random() ? .ashkenaz : .sepharad)),
                Bool.random() ? .match(TefillinMatch(.shin)) : .days(TefillinDays()), .match(TefillinMatch(orders[1]))]
    }
}

struct TefillinGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [TefillinTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "TEFILLIN:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    TefillinTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: TefillinTask) -> some View {
        switch task {
        case .dress(let round): TefillinDressBoard(s: s, round: round, total: rounds.count)
        case .undress(let round): TefillinUndressBoard(s: s, round: round, total: rounds.count)
        case .head(let round): TefillinHeadBoard(s: s, round: round, total: rounds.count)
        case .match(let round): TefillinMatchBoard(s: s, round: round, total: rounds.count)
        case .days(let round): TefillinDaysBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

private let morning = LinearGradient(colors: [Color(hex: "8FD3F4"), Color(hex: "FFE7B8")], startPoint: .top, endPoint: .bottom)
private let blue = LinearGradient(colors: [Color(hex: "7FA9DC"), Color(hex: "5B7FB8")], startPoint: .top, endPoint: .bottom)
private let leather = Color(hex: "17181D"), parchment = Color(hex: "FFF3D0"), glow = Color(hex: "FFC23C")

// MARK: - Putting on

/// The boy in the mirror of the player. He writes with the hand that holds the pencil, so the other arm is the weak one.
private struct TefillinBoy<Cover: View>: View {
    let lefty: Bool
    let worn: [TefillinPiece]
    var turns = 0, hand = 0
    @ViewBuilder let cover: (CGSize) -> Cover

    var body: some View {
        GeometryReader { area in
            ZStack(alignment: .topLeading) {
                ZStack(alignment: .topLeading) {
                    art("tefillin_boy")
                    ForEach(TefillinPiece.allCases.filter(worn.contains), id: \.self) { art("tefillin_\($0)_worn") }
                    Canvas { ctx, size in
                        for y in (0..<turns).map({ 0.72 + CGFloat($0) * 0.0245 }) + (0..<hand).map({ 0.9 + CGFloat($0) * 0.021 }) {
                            let strap = Path { $0.addLines([CGPoint(x: size.width * (0.86 - 0.17 * y), y: size.height * (0.004 + y)), CGPoint(x: size.width * (1.02 - 0.2 * y), y: size.height * (y - 0.004))]) }
                            ctx.stroke(strap, with: .color(leather), style: StrokeStyle(lineWidth: size.height * 0.013, lineCap: .round))
                        }
                    }
                    art("pencil").frame(width: area.size.width * 0.2, height: area.size.width * 0.2).offset(x: area.size.width * 0.06, y: area.size.height * 0.8)
                }
                .scaleEffect(x: lefty ? -1 : 1)
                cover(area.size)
            }
        }
        .aspectRatio(400 / 450, contentMode: .fit)
    }

    /// Where `spot` is on a picture of this size. A boy who writes with his left hand is the same picture, mirrored.
    static func frame(_ spot: TefillinSpot, _ lefty: Bool, _ size: CGSize) -> CGRect {
        let part = spot.frame, x = lefty ? 1 - part.maxX : part.minX
        return CGRect(x: x * size.width, y: part.minY * size.height, width: part.width * size.width, height: part.height * size.height)
    }
}

private struct TefillinDressBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TefillinDress
    let total: Int
    @State private var over: TefillinSpot?
    @State private var picked: TefillinPiece?
    @State private var shake: CGFloat = 0
    @State private var frames = [TefillinSpot: CGRect]()

    var body: some View {
        VStack(spacing: 10) {
            ZStack(alignment: .topLeading) {
                if !s.solved && (round.winding || round.handing) {
                    TefillinArm(turns: round.turns, hand: round.handing ? round.hand : nil, mirrored: round.lefty, lit: s.hint, preview: { s.reader.preview(s.question) }, turn: wind)
                        .modifier(Shake(amount: shake))
                } else {
                    let turns = s.solved ? TefillinDress.allTurns : round.turns, hand = s.solved ? TefillinDress.handTurns : round.hand
                    TefillinBoy(lefty: round.lefty, worn: s.solved ? round.pieces : round.worn, turns: turns, hand: hand) { size in
                        ForEach(TefillinSpot.allCases, id: \.self) { spot in place(spot, size) }
                    }
                    .padding(.top, 8).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                }
                if round.disturbed && !s.solved {
                    Button(action: talk) {
                        VStack(spacing: 2) {
                            art("clean_boy").frame(height: 50)
                            label(TefillinDress.whatsUp, 17).lineLimit(1)
                        }
                        .frame(width: 116, height: 92).background(.white, in: RoundedRectangle(cornerRadius: 18))
                    }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(TefillinDress.whatsUp) })).padding(8).accessibilityLabel(TefillinDress.whatsUp).accessibilityIdentifier("friend")
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(morning).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved && !round.winding && !round.handing {
                PrayerHand(s: s, cards: round.pieces, height: 104, narrow: 3, space: "dress", name: { $0.rawValue }, shown: { !round.worn.contains($0) }, lit: { picked == $0 || (s.hint && $0 == round.next) },
                           shake: { $0 == round.next ? shake : 0 }, hover: { point in over = point.flatMap(under) }, drop: { piece, point in if let spot = under(point) { put(piece, spot) } }, tap: { piece in
                    picked = piece
                    s.reader.preview(piece.rawValue)
                }) { piece in
                    VStack(spacing: 0) {
                        art(piece.picture)
                        label(piece.rawValue, 18).lineLimit(1).staysOnCard()
                    }
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "dress")
        .onAppear { s.begin(total: total, question: TefillinDress.question, source: TefillinDress.source, hint: true) }
    }

    private func place(_ spot: TefillinSpot, _ size: CGSize) -> some View {
        let frame = TefillinBoy<EmptyView>.frame(spot, round.lefty, size)
        return Button { if let picked, !round.worn.contains(picked) { put(picked, spot) } else { s.reader.preview(spot.name) } } label: {
            RoundedRectangle(cornerRadius: 18).fill(lit(spot) ? glow.opacity(0.53) : Color.white.opacity(0.001))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(spot.name) })).frame(width: frame.width, height: frame.height).modifier(Placed(space: "dress") { frames[spot] = $0 })
        .position(x: frame.midX, y: frame.midY).accessibilityLabel(spot.name).accessibilityIdentifier("spot-\(spot)")
    }

    private func lit(_ spot: TefillinSpot) -> Bool {
        guard !s.solved else { return false }
        let goal: TefillinSpot? = round.next == .yad ? .weakArm : round.next == .rosh ? .hair : round.next == .tallit ? .chest : nil
        return over == spot || (s.hint && goal == spot)
    }

    private func under(_ point: CGPoint) -> TefillinSpot? { TefillinSpot.allCases.first { frames[$0]?.contains(point) == true } }

    private func put(_ piece: TefillinPiece, _ spot: TefillinSpot) {
        guard !s.solved else { return }
        s.dismissHint()
        let before = round.worn.count
        if let fault = round.put(piece, on: spot) { return miss(fault) }
        guard round.worn.count > before else { return }
        picked = nil
        ask(after: piece.rawValue)
    }

    private func wind(_ place: CGFloat?) {
        guard !s.solved else { return }
        s.dismissHint()
        guard round.wind(place) else { return miss(TefillinDress.inOrder) }
        if round.done { s.answer(true, completionName: TefillinDress.done) } else if round.disturbed { ask(after: nil) }
    }

    /// The question changes with what the boy does.
    private func ask(after name: String?) {
        s.question = round.winding ? TefillinDress.windQuestion : round.handing ? TefillinDress.handQuestion : TefillinDress.question
        let source = round.winding ? "כך נהוג. העבירו אצבע למעלה ולמטה, מהמרפק אל כף היד" : round.handing ? "הכריכות על כף היד הן לפי המנהג, וכל כריכה טובה" : TefillinDress.source
        if let name { s.ask(s.question, source: source, after: name) } else { s.ask(s.question, source: source) }
    }

    private func talk() {
        guard !s.solved else { return }
        miss(TefillinDress.noTalk)
    }

    private func miss(_ reason: String) {
        shake = 1
        withAnimation(.linear(duration: 0.9)) { shake = 0 }
        s.answer(false, completionName: nil, missName: reason)
    }
}

// MARK: - Taking off

private struct TefillinUndressBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TefillinUndress
    let total: Int
    @State private var held: TefillinPiece?
    @State private var drag = CGSize.zero
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var bag = CGRect.zero

    var body: some View {
        VStack(spacing: 10) {
            TefillinBoy(lefty: round.lefty, worn: s.solved ? [] : round.worn) { size in
                if !s.solved { ForEach(round.worn, id: \.self) { handle($0, size) } }
            }
            .padding(.top, 8).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom).background(morning, in: RoundedRectangle(cornerRadius: 24)).zIndex(1)
            HStack(spacing: 8) {
                art("tefillin_bag").frame(width: 88, height: 88)
                ForEach(Array(round.pieces.reversed()), id: \.self) { piece in
                    ZStack { if s.solved || !round.worn.contains(piece) { art(piece.picture) } }.frame(width: 66, height: 70)
                }
            }
            .padding(10).background(over ? Color(hex: "FFD35A") : Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 20)).modifier(Placed(space: "undress") { bag = $0 })
        }
        .coordinateSpace(name: "undress")
        .onAppear { s.begin(total: total, question: TefillinUndress.question, source: "של ראש אף פעם לא נשארות לבד", hint: true) }
    }

    private func handle(_ piece: TefillinPiece, _ size: CGSize) -> some View {
        let spot: TefillinSpot = piece == .rosh ? .hair : piece == .yad ? .weakArm : .chest, last = piece == round.worn.last
        let frame = TefillinBoy<EmptyView>.frame(spot, round.lefty, size)
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("undress")).onChanged { move in
            held = piece
            drag = move.translation
            over = near(move.location)
        }.onEnded { move in
            held = nil
            drag = .zero
            over = false
            if near(move.location) { take(piece) }
        }
        return Button { take(piece) } label: {
            ZStack {
                RoundedRectangle(cornerRadius: 18).fill(s.hint && last ? glow.opacity(0.53) : Color.white.opacity(0.001))
                if held == piece { art(piece.picture).scaleEffect(1.3).offset(drag) }
            }
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(piece.rawValue) }))
        .modifier(Shake(amount: last ? shake : 0)).frame(width: frame.width, height: frame.height).position(x: frame.midX, y: frame.midY)
        .zIndex(held == piece ? 1 : 0).accessibilityLabel(piece.rawValue).accessibilityIdentifier("worn-\(piece)")
    }

    private func near(_ point: CGPoint) -> Bool { bag.insetBy(dx: -30, dy: -30).contains(point) }

    private func take(_ piece: TefillinPiece) {
        guard !s.solved, let last = round.worn.last else { return }
        s.dismissHint()
        let result = round.take(piece)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? TefillinUndress.done : nil, missName: last.before) }
    }
}

// MARK: - The strap

/// A forearm with `turns` of the strap around it, and `hand` of them around the hand, which is nil before its time. A pass of the finger
/// over the arm is a turn. It tells its place, from 0 at the elbow to 1 at the wrist, or nil for a tap. `mirrored` has the hand at the left.
private struct TefillinArm: View {
    let turns: Int, hand: Int?
    let mirrored: Bool, lit: Bool
    let preview: () -> Void
    let turn: (CGFloat?) -> Void
    @State private var finger: CGPoint?
    @State private var side: CGFloat = 0

    private let from: CGFloat = 0.14, long: CGFloat = 0.62

    /// The hand comes to the middle and grows for its turns.
    private var grow: CGFloat { hand == nil ? 1 : 1.7 }
    private func shift(_ size: CGSize) -> CGFloat { hand == nil ? 0 : (mirrored ? 0.36 : -0.36) * size.width * grow }

    /// A point of the screen on the drawing.
    private func inside(_ point: CGPoint, _ size: CGSize) -> CGPoint {
        let x = (point.x - shift(size) - size.width / 2) / grow
        return CGPoint(x: size.width / 2 + (mirrored ? -x : x), y: size.height / 2 + (point.y - size.height / 2) / grow)
    }

    var body: some View {
        GeometryReader { area in
            ZStack(alignment: .top) {
                Canvas { ctx, size in draw(size, in: &ctx) }.scaleEffect(x: mirrored ? -grow : grow, y: grow).offset(x: shift(area.size)).animation(.easeInOut(duration: 0.7), value: hand == nil)
                    .frame(width: area.size.width, height: area.size.height).contentShape(Rectangle())
                    .teaches("strap", true, (0.5, 0.25), (0.5, 0.75), (0.5, 0.25))
                    .gesture(DragGesture(minimumDistance: 0).onChanged { move in
                        guard hypot(move.translation.width, move.translation.height) > 8 else { return }
                        if finger == nil { side = move.startLocation.y < area.size.height / 2 ? -1 : 1 }
                        let point = inside(move.location, area.size), away = point.y - area.size.height / 2
                        finger = point
                        if abs(away) > 16, (away < 0 ? -1 : 1) != side {
                            side = -side
                            turn((point.x / area.size.width - from) / long)
                        }
                    }.onEnded { _ in
                        if finger == nil { turn(nil) }
                        finger = nil
                    })
                    .accessibilityElement().accessibilityLabel(TefillinDress.windQuestion).accessibilityValue("\(hand ?? turns)").accessibilityAction { turn(nil) }
                    .accessibilityAction(named: Text("הקראה")) { preview() }.accessibilityIdentifier("arm")
                if hand == nil {
                    let all = turns == TefillinDress.allTurns
                    label("\(turns)", 36, all ? .white : .ink).frame(width: 72, height: 72).background(all ? Color(hex: "6FB65A") : .white, in: Circle()).padding(12).allowsHitTesting(false)
                }
            }
        }
    }

    private func draw(_ size: CGSize, in ctx: inout GraphicsContext) {
        let thick = min(size.height * 0.24, size.width * 0.26), middle = size.height / 2, palm = size.width * 0.86, edge = Color(hex: "E0AE68")
        func line(_ a: CGPoint, _ b: CGPoint, _ width: CGFloat, _ color: Color) {
            ctx.stroke(Path { $0.addLines([a, b]) }, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
        for (color, grow) in [(edge, CGFloat(5)), (Color(hex: "F1C27D"), 0)] {
            for i in 0..<4 {
                let y = middle + (CGFloat(i) - 1.5) * thick * 0.2
                line(CGPoint(x: palm, y: y), CGPoint(x: size.width * (0.965 - abs(CGFloat(i) - 1.3) * 0.012), y: y), thick * 0.17 + grow, color)
            }
            line(CGPoint(x: palm, y: middle - thick * 0.2), CGPoint(x: palm - thick * 0.05, y: middle - thick * 0.62), thick * 0.2 + grow, color)
            ctx.fill(Path(ellipseIn: CGRect(x: palm - thick * 0.42 - grow / 2, y: middle - thick * 0.42 - grow / 2, width: thick * 0.72 + grow, height: thick * 0.84 + grow)), with: .color(color))
            ctx.fill(Path { path in
                path.move(to: CGPoint(x: -20, y: middle - thick * 0.58 - grow / 2))
                path.addQuadCurve(to: CGPoint(x: palm, y: middle - thick * 0.34 - grow / 2), control: CGPoint(x: size.width * 0.4, y: middle - thick * 0.56 - grow / 2))
                path.addLine(to: CGPoint(x: palm, y: middle + thick * 0.34 + grow / 2))
                path.addQuadCurve(to: CGPoint(x: -20, y: middle + thick * 0.58 + grow / 2), control: CGPoint(x: size.width * 0.4, y: middle + thick * 0.56 + grow / 2))
                path.closeSubpath()
            }, with: .color(color))
        }
        line(CGPoint(x: size.width * 0.07, y: middle - thick * 0.2), CGPoint(x: size.width * 0.07, y: middle + thick * 0.2), 5, edge)
        let all = TefillinDress.allTurns, lean = size.width * 0.018, wide = min(size.width * 0.034, 24)
        func x(_ i: Int) -> CGFloat { size.width * (from + long * (CGFloat(i) + 0.5) / CGFloat(all)) }
        func half(_ i: Int) -> CGFloat { thick * (0.55 - 0.03 * CGFloat(i)) }
        line(CGPoint(x: 0, y: middle - thick * 0.3), CGPoint(x: x(0) - lean, y: middle - half(0)), wide, leather)
        for i in 0..<all {
            let turn = Path { path in
                path.move(to: CGPoint(x: x(i) - lean, y: middle - half(i)))
                path.addQuadCurve(to: CGPoint(x: x(i) + lean, y: middle + half(i)), control: CGPoint(x: x(i) + lean * 1.6, y: middle))
            }
            let color = i < turns ? leather : Color.white.opacity(i == turns ? 0.8 : 0.27), part: CGFloat = i < turns ? 1 : lit && i == turns ? 0.9 : 0.45
            ctx.stroke(turn, with: .color(color), style: StrokeStyle(lineWidth: wide * part, lineCap: .round))
        }
        // From the wrist and around the palm.
        func top(_ i: Int) -> CGPoint { CGPoint(x: palm + thick * (-0.2 + 0.2 * CGFloat(i)), y: middle - thick * (0.4 - 0.02 * CGFloat(i * i))) }
        func low(_ i: Int) -> CGPoint { CGPoint(x: palm + thick * (-0.12 + 0.2 * CGFloat(i)), y: middle + thick * (0.4 - 0.02 * CGFloat(i * i))) }
        let wrist = CGPoint(x: x(all - 1) + lean, y: middle + half(all - 1)), count = hand ?? turns
        for i in 0..<(hand ?? 0) {
            if i == 0 { line(wrist, low(0), wide * 0.8, leather) }
            line(low(i), top(i), wide * 0.8, leather)
        }
        guard hand != nil || turns < all else { return }
        let start: CGPoint
        if let hand { start = hand == 0 ? wrist : top(hand - 1) } else { start = turns == 0 ? CGPoint(x: x(0) - lean, y: middle - half(0)) : CGPoint(x: x(turns - 1) + lean, y: middle + half(turns - 1)) }
        let end = finger ?? CGPoint(x: hand != nil ? palm : x(turns), y: middle + thick * (count % 2 == 0 ? -1.1 : 1.1))
        line(start, end, wide * 0.8, leather)
        ctx.fill(Path(ellipseIn: CGRect(x: end.x - wide * 0.8, y: end.y - wide * 0.8, width: wide * 1.6, height: wide * 1.6)), with: .color(Color(hex: "FFD35A")))
    }
}

// MARK: - The head

private struct TefillinHeadBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TefillinHead
    let total: Int
    @State private var shake: CGFloat = 0
    @State private var held: Bool?

    var body: some View {
        GeometryReader { area in
            let k = area.size.width / 400
            ZStack(alignment: .topLeading) {
                art("tefillin_profile")
                Canvas { ctx, _ in draw(k, in: &ctx) }.modifier(Shake(amount: shake)).contentShape(Rectangle())
                    .teaches("head", !s.solved) { _ in
                        [round.box, min(1, round.box + 0.15), max(0, round.box - 0.15), round.box].map { TefillinHead.at(TefillinHead.top, $0) }.map { CGPoint(x: $0.x * k, y: $0.y * k) }
                    }
                    .gesture(DragGesture(minimumDistance: 2).onChanged { move in
                        guard !s.solved else { return }
                        s.dismissHint()
                        let start = CGPoint(x: move.startLocation.x / k, y: move.startLocation.y / k), point = CGPoint(x: move.location.x / k, y: move.location.y / k)
                        let knot = held ?? nearKnot(start)
                        held = knot
                        round.slide(knot: knot, to: TefillinHead.nearest(knot ? TefillinHead.nape : TefillinHead.top, point))
                    }.onEnded { _ in
                        if let held { rest(held) }
                        held = nil
                    })
                    .accessibilityElement().accessibilityLabel(TefillinHead.question).accessibilityIdentifier("head")
                name(TefillinHead.house).offset(x: area.size.width * 0.02, y: area.size.height * 0.02)
                name(TefillinHead.knot).offset(x: area.size.width * 0.8, y: area.size.height * 0.72)
            }
        }
        .aspectRatio(400 / 420, contentMode: .fit)
        .padding(.top, 44).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom).background(morning).clipShape(RoundedRectangle(cornerRadius: 24))
        .onAppear { s.begin(total: total, question: TefillinHead.question, source: "הבית מהמקום שמתחיל בו השיער, והקשר בסוף הגולגולת, מעל הגומה", hint: true) }
    }

    private func name(_ text: String) -> some View {
        Button { s.reader.preview(text) } label: { label(text, 20).padding(.horizontal, 10).padding(.vertical, 4).background(.white, in: RoundedRectangle(cornerRadius: 12)) }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(text) }))
    }

    private func nearKnot(_ point: CGPoint) -> Bool {
        let box = TefillinHead.at(TefillinHead.top, round.box), knot = TefillinHead.at(TefillinHead.nape, round.tied)
        return hypot(knot.x - point.x, knot.y - point.y) < hypot(box.x - point.x, box.y - point.y) - 24
    }

    private func rest(_ knot: Bool) {
        guard !s.solved else { return }
        if let way = round.rest(knot: knot) {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
            s.answer(false, completionName: nil, missName: way)
        } else if round.solved { s.answer(true, completionName: TefillinHead.done, missName: TefillinHead.done) }
    }

    private func draw(_ k: CGFloat, in ctx: inout GraphicsContext) {
        func big(_ point: CGPoint) -> CGPoint { CGPoint(x: point.x * k, y: point.y * k) }
        func circle(_ at: CGPoint, _ r: CGFloat, _ color: Color) { ctx.fill(Path(ellipseIn: CGRect(x: (at.x - r) * k, y: (at.y - r) * k, width: r * 2 * k, height: r * 2 * k)), with: .color(color)) }
        func strap(_ a: CGPoint, _ b: CGPoint, _ c: CGPoint) {
            ctx.stroke(Path { path in
                path.move(to: big(a))
                path.addQuadCurve(to: big(c), control: big(b))
            }, with: .color(leather), style: StrokeStyle(lineWidth: 11 * k, lineCap: .round))
        }
        if s.hint && !s.solved {
            for (path, good) in [(TefillinHead.top, TefillinHead.boxPlace), (TefillinHead.nape, TefillinHead.knotPlace)] {
                for i in 0...12 { circle(TefillinHead.at(path, good.lowerBound + (good.upperBound - good.lowerBound) * CGFloat(i) / 12), 17, glow.opacity(0.67)) }
            }
        }
        let here = TefillinHead.at(TefillinHead.top, round.box), end = TefillinHead.at(TefillinHead.nape, round.tied), green = Color(hex: "6FB65A")
        let back = TefillinHead.at(TefillinHead.top, round.box + 0.06), front = TefillinHead.at(TefillinHead.top, round.box - 0.06)
        strap(here, CGPoint(x: (here.x + end.x) / 2 + 10, y: (here.y + end.y) / 2 + 26), end)
        strap(end, CGPoint(x: end.x - 6, y: end.y + 50), CGPoint(x: 284, y: 404))
        var box = ctx
        box.translateBy(x: here.x * k, y: here.y * k)
        box.rotate(by: .radians(Double(atan2(back.y - front.y, back.x - front.x))))
        box.fill(Path(roundedRect: CGRect(x: -34 * k, y: -9 * k, width: 74 * k, height: 14 * k), cornerRadius: 3 * k), with: .color(leather))
        box.fill(Path(roundedRect: CGRect(x: -24 * k, y: -50 * k, width: 46 * k, height: 44 * k), cornerRadius: 3 * k), with: .color(leather))
        if round.boxed { box.fill(Path(ellipseIn: CGRect(x: -10 * k, y: -37 * k, width: 18 * k, height: 18 * k)), with: .color(green)) }
        circle(end, 17, leather)
        circle(end, 8, round.knotted ? green : Color(hex: "3A3C46"))
    }
}

// MARK: - Cards and places

private struct TefillinMatchBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TefillinMatch
    let total: Int
    @State private var over: Int?
    @State private var picked: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    var body: some View {
        VStack(spacing: 10) {
            if let title = round.set.title {
                Button { s.reader.preview(title) } label: { label(title, 22, .white).padding(8).frame(maxWidth: .infinity).background(Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 14)) }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(title) })).accessibilityIdentifier("title")
            }
            GeometryReader { area in
                board(area.size).frame(maxWidth: 620).frame(width: area.size.width, height: area.size.height)
            }
            .padding(12).background(blue).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: round.order, height: round.set == .shin ? 104 : 76, narrow: round.order.count == 5 ? 3 : 2, words: true, space: "match", name: { round.set.cards[$0] }, shown: { !round.placed.values.contains($0) }, lit: { picked == $0 },
                           shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) }, drop: { card, point in if let slot = under(point) { put(card, slot) } }, tap: { card in
                    picked = card
                    s.reader.preview(round.set.cards[card])
                }) { card in face(card, 19).frame(maxWidth: .infinity, maxHeight: .infinity).background(parchment) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "match")
        .onAppear { s.begin(total: total, question: round.set.question, source: round.set.source, hint: true, narration: round.set.title.map { [say($0)] } ?? []) }
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func put(_ card: Int, _ slot: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.put(card, in: slot)
        if result == false {
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? round.set.done : nil, missName: TefillinMatch.notHere) }
    }

    @ViewBuilder private func face(_ card: Int, _ size: CGFloat) -> some View {
        if round.set == .shin { art("shin_\(card + 3)").padding(8) } else { label(round.set.cards[card], size).lineLimit(3).padding(4) }
    }

    private func slot(_ slot: Int, empty: Color = Color(hex: "4A4D59")) -> some View {
        let card = round.placed[slot], name = card.map { round.set.cards[$0] } ?? round.set.slot(slot), bright = card == nil && (over == slot || (s.hint && picked.map { round.set.right[$0].contains(slot) } == true))
        return Button {
            if card == nil, let picked { put(picked, slot) } else { s.reader.preview(name) }
        } label: {
            ZStack {
                RoundedRectangle(cornerRadius: 10).fill(card != nil ? parchment : bright ? glow : empty)
                if let card { face(card, 17) }
            }
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) })).modifier(Placed(space: "match") { frames[slot] = $0 })
        .accessibilityLabel(card.map { round.set.cards[$0] } ?? "\(slot + 1)").accessibilityIdentifier("slot-\(slot)")
    }

    @ViewBuilder private func board(_ size: CGSize) -> some View {
        let wide = min(size.width, 620)
        switch round.set {
        case .rooms, .rashi, .tam:
            // The box from its front, open. The first place is at the right of whoever looks at it.
            let rooms = round.set == .rooms, high = max(1, size.height * (rooms ? 0.34 : 0.62))
            VStack(spacing: 14) {
                VStack(spacing: 0) {
                    HStack(spacing: 6) { ForEach((0..<4).reversed(), id: \.self) { slot($0) } }.padding(8).frame(width: wide * 0.9, height: high).background(leather)
                    base(rooms ? TefillinPiece.rosh.rawValue : "", wide)
                }
                if rooms {
                    VStack(spacing: 0) {
                        slot(4).padding(8).frame(width: wide * 0.42, height: high).background(leather)
                        base(TefillinPiece.yad.rawValue, wide * 0.55)
                    }
                }
            }
        case .ashkenaz, .sepharad:
            HStack(spacing: 12) {
                ForEach([1, 0], id: \.self) { i in
                    let piece: TefillinPiece = i == 0 ? .yad : .rosh
                    VStack(spacing: 8) {
                        Button { s.reader.preview(piece.rawValue) } label: {
                            VStack(spacing: 8) {
                                art(piece.picture).frame(height: size.height * 0.42)
                                label(piece.rawValue, 22, .white)
                            }
                        }
                        .buttonStyle(AnswerStyle(preview: { s.reader.preview(piece.rawValue) }))
                        slot(i, empty: .white.opacity(0.33)).frame(height: max(1, min(size.height * 0.3, 110)))
                    }
                }
            }
        case .shin:
            // He looks at the player, so his right side is at the left.
            HStack(spacing: 8) {
                side(0, TefillinMatch.rightSide)
                ZStack {
                    art("tefillin_boy")
                    art("tefillin_rosh_worn")
                }
                .frame(width: wide * 0.36)
                side(1, TefillinMatch.leftSide)
            }
        }
    }

    private func base(_ text: String, _ width: CGFloat) -> some View {
        label(text, 18, .white).frame(width: width, height: 30).background(leather, in: RoundedRectangle(cornerRadius: 6))
    }

    private func side(_ i: Int, _ name: String) -> some View {
        VStack(spacing: 6) {
            slot(i).aspectRatio(1, contentMode: .fit)
            Button { s.reader.preview(name) } label: { label(name, 20, .white) }.buttonStyle(AnswerStyle(preview: { s.reader.preview(name) }))
        }
        .padding(8).background(leather, in: RoundedRectangle(cornerRadius: 14))
    }
}

// MARK: - The days

private struct TefillinDaysBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TefillinDays
    let total: Int
    @State private var missed: TefillinDay?
    @State private var shake: CGFloat = 0

    var body: some View {
        GeometryReader { area in
            let columns = area.size.width > 620 ? 4 : 2, rows = stride(from: 0, to: round.days.count, by: columns).map { Array(round.days[$0..<min($0 + columns, round.days.count)]) }
            VStack(spacing: 10) {
                ForEach(rows, id: \.self) { row in HStack(spacing: 10) { ForEach(row.reversed(), id: \.self) { leaf($0) } } }
            }
        }
        .onAppear {
            s.begin(total: total, question: TefillinDays.question, source: "שבת ויום טוב הם אות בעצמם", hint: true)
            s.onNumber = { if round.days.indices.contains($0) { stamp(round.days[$0]) } }
        }
    }

    private func leaf(_ day: TefillinDay) -> some View {
        let done = round.stamped.contains(day)
        return Button { stamp(day) } label: {
            VStack(spacing: 4) {
                Color(hex: "C94B3C").frame(height: 14)
                Spacer(minLength: 0)
                label(day.rawValue, 21).lineLimit(2).padding(.horizontal, 6)
                if done { art("tefillin_rosh").frame(maxHeight: 80) }
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity).background(s.hint && day.worn && !done ? Color(hex: "FFD98A") : parchment).clipShape(RoundedRectangle(cornerRadius: 18))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(day.rawValue) })).modifier(Shake(amount: missed == day ? shake : 0)).accessibilityLabel(day.rawValue).accessibilityIdentifier("day-\(day)")
    }

    private func stamp(_ day: TefillinDay) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.stamp(day)
        if result == false {
            missed = day
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? TefillinDays.done : nil, missName: TefillinDays.sign) } else { s.reader.preview(day.rawValue) }
    }
}
