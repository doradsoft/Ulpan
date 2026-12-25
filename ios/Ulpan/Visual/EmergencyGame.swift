import SwiftUI

/// One round of the emergency game. Keep in sync with Compose.
enum EmergencyTask {
    case call(EmergencyCall), shelter(ShelterSearch)

    var key: String {
        switch self {
        case .call(let round): "\(round.mishap):\(round.talk):\(round.choose)"
        case .shelter(let round): "\(round.scene)"
        }
    }

    static func deal(level: Level) -> [EmergencyTask] {
        func call(_ mishaps: [Mishap], talk: Bool = false, choose: Bool = false) -> EmergencyTask {
            .call(EmergencyCall(mishap: mishaps.randomElement()!, note: level == .little, talk: talk, choose: choose))
        }
        func shelter(_ scenes: [ShelterScene]) -> EmergencyTask {
            let scene = scenes.randomElement()!
            return .shelter(ShelterSearch(scene: scene, rooms: scene.rooms.shuffled()))
        }
        switch level {
        case .teen:
            // The same home, once in a siren and once in an earthquake: the door of the protected room is the difference.
            let home = [shelter([.homeSiren]), shelter([.highQuake])].shuffled()
            return [call([.gas, .wire], talk: true), home[0], call([.lamp, .bin, .abroad]), home[1],
                    shelter([.streetQuake, .tableQuake, .stairsQuake]), shelter([.innerSiren, .fieldSiren])]
        case .big:
            return [call([.burning, .hurt, .sick, .snake, .thief, .wallet], talk: true, choose: true), shelter([.stairsSiren]), call([.dark, .wire, .shelter]),
                    shelter([.groundQuake, .highQuake]), call([.homework, .ball, .teddy], choose: true), shelter([.innerSiren, .fieldSiren])]
        default:
            let basic = [call([.burning]), call([.hurt, .sick, .snake]), call([.thief, .wallet, .bag])].shuffled()
            return [basic[0], shelter([.homeSiren]), basic[1], shelter([.stairsSiren]), basic[2]]
        }
    }
}

struct EmergencyGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [EmergencyTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "EMERGENCY:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    EmergencyTask.deal(level: s.level)
                }
            }
        }
    }

    @ViewBuilder private func board(_ task: EmergencyTask) -> some View {
        switch task {
        case .call(let round): CallBoard(s: s, round: round, total: rounds.count).environment(\.layoutDirection, .leftToRight)
        case .shelter(let round): ShelterBoard(s: s, round: round, total: rounds.count).environment(\.layoutDirection, .leftToRight)
        }
    }
}

@ViewBuilder private func art(_ name: String, _ width: CGFloat, _ height: CGFloat? = nil) -> some View {
    if let image = Art.load("object_\(name)") {
        Image(uiImage: image).resizable().scaledToFit().frame(width: max(0, width), height: max(0, height ?? width))
    }
}

// MARK: - The phone

/// Who answers in Israel. The numbers are checked against the list of B144.
enum HelpLine: String, CaseIterable {
    case police = "100", ambulance = "101", fire = "102", power = "103", homeFront = "104", city = "106", abroad = "112", rescue = "1221"

    var name: String {
        switch self {
        case .police: "זה המספר של המשטרה"
        case .ambulance: "זה המספר של מד״א"
        case .fire: "זה המספר של הכבאים"
        case .power: "זה המספר של חברת החשמל"
        case .homeFront: "זה המספר של פיקוד העורף"
        case .city: "זה המספר של העירייה"
        case .abroad: "זה מספר החירום בחוץ לארץ"
        case .rescue: "זה המספר של איחוד הצלה"
        }
    }

    var vehicle: String {
        switch self {
        case .police: "police_car"
        case .ambulance, .abroad, .rescue: "ambulance"
        case .fire: "fire_engine"
        case .power, .city: "service_van"
        case .homeFront: "dispatcher"
        }
    }
}

/// Something that happened.
enum Mishap: CaseIterable {
    case burning, hurt, sick, thief, wallet, snake, bag, dark, wire, shelter, lamp, bin, gas, abroad, homework, ball, teddy

    var story: String {
        switch self {
        case .burning: "פרצה שריפה"
        case .hurt: "מישהו נפצע"
        case .sick: "סבא לא מרגיש טוב"
        case .thief: "גנבו לי את האופניים"
        case .wallet: "גנבו לי את הארנק"
        case .snake: "נחש הכיש מישהו"
        case .bag: "מצאנו חפץ חשוד"
        case .dark: "אין חשמל בכל הרחוב"
        case .wire: "חוט חשמל נפל לכביש"
        case .shelter: "איפה המקלט הקרוב?"
        case .lamp: "פנס הרחוב לא דולק"
        case .bin: "הפח ברחוב מלא"
        case .gas: "יש ריח חזק של גז"
        case .abroad: "אנחנו בחוץ לארץ וצריך עזרה"
        case .homework: "לא הבנתי את שיעורי הבית"
        case .ball: "הכדור נתקע על העץ"
        case .teddy: "לא מצאתי את הדובי"
        }
    }

    var picture: String {
        switch self {
        case .burning: "burning"
        case .hurt: "bandage"
        case .sick: "sick_man"
        case .thief: "bicycle"
        case .wallet: "wallet"
        case .snake: "snake"
        case .bag: "bag"
        case .dark: "dark_street"
        case .wire: "fallen_wire"
        case .shelter: "room_mamad"
        case .lamp: "street_lamp"
        case .bin: "bin_green"
        case .gas: "gas"
        case .abroad: "airplane"
        case .homework: "notebook"
        case .ball: "ball"
        case .teddy: "teddy"
        }
    }

    /// All the right numbers, the best one first. An empty list is no emergency, and a grown-up helps.
    var lines: [HelpLine] {
        switch self {
        case .burning, .gas: [.fire]
        case .hurt, .sick, .snake: [.ambulance, .rescue]
        case .thief, .wallet, .bag: [.police]
        case .dark: [.power]
        case .wire: [.power, .fire, .police]
        case .shelter: [.homeFront, .city]
        case .lamp, .bin: [.city]
        case .abroad: [.abroad]
        case .homework, .ball, .teddy: []
        }
    }
}

/// What can be told to the one who answers. The street and what happened are needed.
enum CallWords: String, CaseIterable {
    case food = "מה אוכלים היום?", place = "אנחנו ברחוב הזית", bye = "להתראות!", story = ""

    var needed: Bool { self == .place || self == .story }
}

/// A toy phone that never calls anybody. The player dials the number that helps, and the help comes. With `talk` the player also tells
/// where and what. With `choose` some stories are no emergency, and then the player asks a grown-up. The `note` shows three numbers.
struct EmergencyCall {
    static let callQuestion = "למי מתקשרים?", chooseQuestion = "מתקשרים או שואלים מבוגר?", tellQuestion = "מה מספרים למוקד?"
    static let helpComes = "עזרה בדרך", adultHelps = "מבוגר עוזר לנו"
    static let noNumber = "זה לא המספר שצריך", realEmergency = "זה חירום אמיתי", noEmergency = "זה לא מקרה חירום"
    static let stayOnLine = "לא מנתקים עדיין", notNow = "זה לא חשוב עכשיו"
    static let askAdult = "שואלים מבוגר", dial = "מתקשרים", erase = "מחיקה"
    static let source = "זה טלפון של משחק, והוא לא מתקשר באמת. למספרי חירום מתקשרים רק במקרה חירום אמיתי"

    let mishap: Mishap
    let note, talk, choose: Bool
    private(set) var digits = ""
    private(set) var telling = false
    private(set) var said = Set<CallWords>()
    private(set) var missed: String?

    init(mishap: Mishap, note: Bool = false, talk: Bool = false, choose: Bool = false) {
        self.mishap = mishap
        self.note = note
        self.talk = talk
        self.choose = choose
    }

    var question: String { telling ? Self.tellQuestion : choose ? Self.chooseQuestion : Self.callQuestion }
    var done: String { mishap.lines.isEmpty ? Self.adultHelps : Self.helpComes }

    /// The key that comes next: a digit, `#` to call or `<` to erase.
    var next: Character? {
        guard let best = mishap.lines.first?.rawValue else { return nil }
        if best == digits { return "#" }
        return best.hasPrefix(digits) ? Array(best)[digits.count] : "<"
    }

    mutating func press(_ digit: Character) {
        if digits.count < 4 { digits.append(digit) }
    }

    mutating func eraseDigit() { _ = digits.popLast() }

    /// Returns nil when somebody answers and wants to hear more.
    mutating func call() -> Bool? {
        let dialed = HelpLine(rawValue: digits)
        guard let line = dialed, mishap.lines.contains(line) else {
            missed = dialed == nil ? Self.noNumber : mishap.lines.isEmpty ? Self.noEmergency : dialed?.name
            digits = ""
            return false
        }
        missed = nil
        if !talk { return true }
        telling = true
        return nil
    }

    mutating func ask() -> Bool {
        missed = mishap.lines.isEmpty ? nil : Self.realEmergency
        return mishap.lines.isEmpty
    }

    mutating func tell(_ words: CallWords) -> Bool? {
        guard !said.contains(words) else { return nil }
        missed = words == .bye ? Self.stayOnLine : words == .food ? Self.notNow : nil
        guard words.needed else { return false }
        said.insert(words)
        return said.count == 2 ? true : nil
    }

    func text(_ words: CallWords) -> String { words == .story ? mishap.story : words.rawValue }
}

private struct CallBoard: View {
    @ObservedObject var s: GameSession
    @State var round: EmergencyCall
    let total: Int
    @State private var drive: CGFloat = 0

    var body: some View {
        GeometryReader { area in
            if area.size.width > 620 {
                HStack(spacing: 12) {
                    street
                    if !s.solved { phone.frame(width: 330) }
                }
            } else {
                VStack(spacing: 10) {
                    street
                    if !s.solved { phone.frame(height: min(340, area.size.height * 0.58)) }
                }
            }
        }
        .onAppear {
            if s.solved { drive = 1 }
            s.begin(total: total, question: round.question, source: EmergencyCall.source, hint: true,
                    narration: [Reading.lookup(round.mishap.story)].compactMap { $0 })
            s.onNumber = { index in if !round.telling && !s.solved { round.press(Character("\(index + 1)")) } }
        }
    }

    private func finish(_ result: Bool?) {
        guard let result else { return }
        s.answer(result, completionName: result ? round.done : nil, missName: round.missed)
        if result { withAnimation(.easeOut(duration: 1.4)) { drive = 1 } }
    }

    private func press(_ key: Character) {
        guard !s.solved else { return }
        s.dismissHint()
        switch key {
        case "#":
            let result = round.call()
            if result == nil { s.ask(round.question, source: EmergencyCall.source, after: round.mishap.story) }
            finish(result)
        case "<": round.eraseDigit()
        default: round.press(key)
        }
    }

    private func tell(_ words: CallWords) {
        guard !s.solved else { return }
        s.dismissHint()
        let before = round.said.count, result = round.tell(words)
        if result == nil && round.said.count > before { s.reader.preview(round.text(words)) }
        finish(result)
    }

    private var street: some View {
        GeometryReader { area in
            let size = area.size, side = max(1, min(size.height * 0.52, size.width * 0.46)), car = side * 0.9
            let help = round.mishap.lines.first?.vehicle ?? "family"
            ZStack(alignment: .topLeading) {
                Canvas { ctx, size in
                    let w = size.width, h = size.height
                    ctx.fill(Path(CGRect(origin: .zero, size: size)),
                             with: .linearGradient(Gradient(colors: [Color(hex: "BFE6F5"), Color(hex: "EFF9F4")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h)))
                    ctx.fill(Path(CGRect(x: 0, y: h * 0.62, width: w, height: h * 0.38)), with: .color(Color(hex: "9CCB72")))
                    ctx.fill(Path(CGRect(x: 0, y: h * 0.78, width: w, height: h * 0.17)), with: .color(Color(hex: "6B7280")))
                    for i in 0...8 {
                        ctx.fill(Path(CGRect(x: w * CGFloat(i) / 8, y: h * 0.857, width: w / 16, height: h * 0.012)), with: .color(.white))
                    }
                }
                art(round.mishap.picture, side).position(x: size.width * (round.note ? 0.3 : 0.36), y: size.height * 0.8 - side / 2)
                if s.solved {
                    art(help, car).scaleEffect(x: help == "service_van" ? -1 : 1)
                        .position(x: size.width * 0.75, y: size.height * 0.93 - car / 2)
                        .offset(x: size.width * 0.5 * (1 - drive)).accessibilityIdentifier("help")
                }
                Button { s.reader.preview(round.mishap.story) } label: {
                    Text(round.mishap.story).font(.custom("Assistant-ExtraLight", size: 21).weight(.bold)).foregroundStyle(Color.ink)
                        .multilineTextAlignment(.center).padding(.horizontal, 14).padding(.vertical, 5)
                        .background(.white, in: RoundedRectangle(cornerRadius: 18))
                        .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: "B8D4E3"), lineWidth: 3))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.mishap.story) }))
                .accessibilityIdentifier("story").padding(10).frame(maxWidth: .infinity)
                if round.note && !s.solved {
                    note(min(46, size.height * 0.17)).padding(.trailing, 10).padding(.top, 30).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
                }
            }
            .frame(width: size.width, height: size.height)
        }
        .clipShape(RoundedRectangle(cornerRadius: 24)).accessibilityElement(children: .contain).accessibilityIdentifier("street")
    }

    private func note(_ side: CGFloat) -> some View {
        VStack(spacing: 4) {
            ForEach([HelpLine.police, .ambulance, .fire], id: \.self) { line in
                Button { s.reader.preview(line.name) } label: {
                    HStack(spacing: 8) {
                        Text(line.rawValue).font(.custom("Assistant-ExtraLight", size: 24).weight(.heavy)).foregroundStyle(Color.ink)
                        art(line.vehicle, side)
                    }
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(line.name) }))
            }
        }
        .padding(8).background(Color(hex: "FFF2A8"), in: RoundedRectangle(cornerRadius: 10))
    }

    private var phone: some View {
        VStack(spacing: 7) {
            if round.telling {
                GeometryReader { area in
                    art("dispatcher", min(area.size.width, area.size.height)).frame(maxWidth: .infinity, maxHeight: .infinity)
                }
                .accessibilityHidden(true)
                ForEach(CallWords.allCases, id: \.self) { words in
                    key(round.text(words), fill: round.said.contains(words) ? "2E8B45" : "4A5166",
                        lit: s.hint && words.needed && !round.said.contains(words), read: round.text(words), id: "say-\(words)") { tell(words) }
                }
            } else {
                Text(round.digits.isEmpty ? "– – –" : round.digits).font(.custom("Assistant-ExtraLight", size: 28).weight(.heavy)).tracking(6)
                    .foregroundStyle(round.digits.isEmpty ? Color(hex: "9DB8AC") : Color.ink)
                    .frame(maxWidth: 420, maxHeight: .infinity).background(Color(hex: "D8F0E4"), in: RoundedRectangle(cornerRadius: 12))
                    .accessibilityLabel(round.digits.isEmpty ? "ריק" : round.digits).accessibilityIdentifier("screen")
                ForEach(["123", "456", "789", "<0#"], id: \.self) { row in
                    HStack(spacing: 8) {
                        ForEach(Array(row), id: \.self) { digit in
                            let call = digit == "#", erase = digit == "<"
                            key(call ? "✆" : erase ? "⌫" : String(digit), fill: call ? "2E8B45" : erase ? "6B7783" : "4A5166",
                                lit: s.hint && round.next == digit, read: call ? EmergencyCall.dial : erase ? EmergencyCall.erase : nil,
                                size: 24, id: "key-\(digit)") { press(digit) }
                        }
                    }
                    .frame(maxWidth: 420)
                }
                if round.choose {
                    key(EmergencyCall.askAdult, fill: "8A5AAE", lit: s.hint && round.mishap.lines.isEmpty, read: EmergencyCall.askAdult, id: "adult") {
                        guard !s.solved else { return }
                        s.dismissHint()
                        finish(round.ask())
                    }
                }
            }
        }
        .padding(10).frame(maxWidth: .infinity, maxHeight: .infinity).background(Color(hex: "2B2F3A"), in: RoundedRectangle(cornerRadius: 26))
    }

    private func key(_ text: String, fill: String, lit: Bool, read: String?, size: CGFloat = 19, id: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(verbatim: "\u{200F}\(text)").font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(.white)
                .lineLimit(1).minimumScaleFactor(0.7).padding(.horizontal, 6)
                .frame(maxWidth: 420, maxHeight: .infinity)
                .background(Color(hex: lit ? "E79D13" : fill), in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(AnswerStyle(preview: { if let read { s.reader.preview(read) } }))
        .accessibilityLabel(read ?? text).accessibilityIdentifier(id)
    }
}

// MARK: - The safest place

enum ShelterRoom: String, CaseIterable {
    case mamad, stairs, inner, table, elevator, window, balcony, yard, lie, tree, pole, car

    var name: String {
        switch self {
        case .mamad: "ממ״ד"
        case .stairs: "חדר מדרגות"
        case .inner: "חדר פנימי"
        case .table: "מתחת לשולחן"
        case .elevator: "מעלית"
        case .window: "ליד החלון"
        case .balcony: "מרפסת"
        case .yard: "שטח פתוח"
        case .lie: "שוכבים ומגינים על הראש"
        case .tree: "ליד העץ"
        case .pole: "ליד עמוד חשמל"
        case .car: "בתוך המכונית"
        }
    }

    var isOut: Bool { [.yard, .lie, .tree, .pole, .car].contains(self) }
}

/// A place, what happens in it, and the choices. The safest room is the first, by the order of the Home Front Command.
enum ShelterScene: CaseIterable {
    case homeSiren, stairsSiren, innerSiren, fieldSiren, groundQuake, highQuake, stairsQuake, tableQuake, streetQuake

    var shakes: Bool { [.groundQuake, .highQuake, .stairsQuake, .tableQuake, .streetQuake].contains(self) }

    var story: String {
        switch self {
        case .homeSiren: "אנחנו בבית"
        case .stairsSiren: "אין ממ״ד בבית"
        case .innerSiren: "אין ממ״ד ואין חדר מדרגות"
        case .fieldSiren: "אנחנו בשטח פתוח, ואין מבנה קרוב"
        case .groundQuake: "אנחנו ליד היציאה"
        case .highQuake: "אנחנו בקומה גבוהה"
        case .stairsQuake: "קומה גבוהה בלי ממ״ד"
        case .tableQuake: "אי אפשר לצאת מהחדר"
        case .streetQuake: "אנחנו ברחוב"
        }
    }

    var rooms: [ShelterRoom] {
        switch self {
        case .homeSiren, .highQuake: [.mamad, .window, .elevator, .balcony]
        case .stairsSiren: [.stairs, .window, .elevator, .inner]
        case .innerSiren: [.inner, .window, .balcony, .yard]
        case .fieldSiren: [.lie, .car, .tree, .pole]
        case .groundQuake: [.yard, .mamad, .elevator, .window]
        case .stairsQuake: [.stairs, .table, .elevator, .window]
        case .tableQuake: [.table, .window, .elevator, .balcony]
        case .streetQuake: [.yard, .tree, .pole, .elevator]
        }
    }

    /// Why a room is wrong here.
    func why(_ room: ShelterRoom) -> String {
        switch room {
        case .elevator: ShelterSearch.noElevator
        case .window, .balcony: ShelterSearch.awayFromWindows
        case .tree, .pole: shakes ? ShelterSearch.awayFromTall : ShelterSearch.betterPlace
        case .car: ShelterSearch.leaveCar
        case .yard: ShelterSearch.goInside
        default: ShelterSearch.betterPlace
        }
    }
}

/// The family is moved to the safest place. A protected room also has a door: closed in a siren, open in an earthquake.
struct ShelterSearch {
    static let whereQuestion = "לאן הולכים?", doorQuestion = "מה עושים עם הדלת?"
    static let siren = "נשמעת אזעקה", quake = "האדמה רועדת"
    static let noElevator = "לא נכנסים למעלית", awayFromWindows = "מתרחקים מחלונות", goInside = "נכנסים למקום מוגן"
    static let betterPlace = "יש מקום בטוח יותר", awayFromTall = "מתרחקים מעצים ומעמודים", leaveCar = "יוצאים מהמכונית"
    static let closeDoor = "סוגרים את הדלת", openDoor = "משאירים פתוחה"
    static let mustClose = "באזעקה סוגרים את הדלת", mustOpen = "הדלת עלולה להיתקע"
    static let safeSiren = "נשארים עד שפיקוד העורף מודיע", safeQuake = "כאן בטוח"
    static let source = "לפי הנחיות פיקוד העורף. המשחק לא מחליף את ההנחיות העדכניות"

    let scene: ShelterScene
    let rooms: [ShelterRoom]
    private(set) var atDoor = false
    private(set) var missed: String?

    init(scene: ShelterScene, rooms: [ShelterRoom]) {
        self.scene = scene
        self.rooms = rooms
    }

    var safest: ShelterRoom { scene.rooms[0] }
    var story: [String] { [scene.shakes ? Self.quake : Self.siren, scene.story] }
    var done: String { scene.shakes ? Self.safeQuake : Self.safeSiren }

    /// Returns nil when the family is in the protected room and the door is next.
    mutating func go(_ room: ShelterRoom) -> Bool? {
        guard room == safest else {
            missed = scene.why(room)
            return false
        }
        missed = nil
        if room != .mamad { return true }
        atDoor = true
        return nil
    }

    mutating func door(close: Bool) -> Bool {
        missed = close != scene.shakes ? nil : close ? Self.mustOpen : Self.mustClose
        return missed == nil
    }
}

private struct ShelterBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ShelterSearch
    let total: Int
    @State private var began = Date()
    @State private var shake: CGFloat = 0
    @State private var held = false
    @State private var drag = CGSize.zero
    @State private var over: ShelterRoom?
    @State private var frames = [ShelterRoom: CGRect]()

    var body: some View {
        VStack(spacing: 8) {
            sign
            GeometryReader { area in house(area.size).frame(width: area.size.width, height: area.size.height) }
            if !s.solved { controls.frame(height: 96).zIndex(1) }
        }
        .coordinateSpace(name: "shelter")
        .onAppear {
            began = Date()
            s.begin(total: total, question: ShelterSearch.whereQuestion, source: ShelterSearch.source, hint: true,
                    narration: round.story.compactMap { Reading.lookup($0) })
            s.onNumber = { index in if round.rooms.indices.contains(index) { go(round.rooms[index]) } }
        }
    }

    private func finish(_ result: Bool) {
        if !result {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(result, completionName: result ? round.done : nil, missName: round.missed)
    }

    private func go(_ room: ShelterRoom) {
        guard !s.solved, !round.atDoor else { return }
        s.dismissHint()
        if let result = round.go(room) { finish(result) } else {
            s.ask(ShelterSearch.doorQuestion, source: ShelterSearch.source, after: room.name)
        }
    }

    private func door(close: Bool) {
        guard !s.solved else { return }
        s.dismissHint()
        finish(round.door(close: close))
    }

    private var sign: some View {
        let missed = s.solved ? nil : round.missed
        return HStack(spacing: 10) {
            TimelineView(.animation(minimumInterval: 1 / 30, paused: s.solved)) { time in
                Canvas { ctx, size in symbol(size, CGFloat(time.date.timeIntervalSince(began)), in: &ctx) }
            }
            .frame(width: 40, height: 40).accessibilityHidden(true)
            VStack(spacing: 0) {
                ForEach(missed.map { [$0] } ?? round.story, id: \.self) { line in
                    Button { s.reader.preview(line) } label: {
                        Text(line).font(.custom("Assistant-ExtraLight", size: 20).weight(.bold)).foregroundStyle(Color.ink).multilineTextAlignment(.center)
                    }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(line) }))
                }
            }
        }
        .padding(.horizontal, 14).padding(.vertical, 5).background(.white, in: RoundedRectangle(cornerRadius: 18))
        .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: missed == nil ? "B8D4E3" : "D33A44"), lineWidth: 3))
    }

    /// Soft waves for the siren, and a trembling line for the earth.
    private func symbol(_ size: CGSize, _ clock: CGFloat, in ctx: inout GraphicsContext) {
        let w = size.width, middle = CGPoint(x: w / 2, y: size.height / 2)
        if round.scene.shakes {
            var line = Path()
            line.move(to: CGPoint(x: 0, y: middle.y))
            for i in 1...8 {
                let swing = size.height * 0.36 * sin(CGFloat(i) * 0.39) * (0.6 + 0.4 * sin(clock * 6)) * (s.solved ? 0 : 1)
                line.addLine(to: CGPoint(x: w * CGFloat(i) / 8, y: middle.y + (i % 2 == 0 ? swing : -swing)))
            }
            ctx.stroke(line, with: .color(Color(hex: "8A5A33")), lineWidth: 3)
        } else {
            func circle(_ r: CGFloat) -> Path { Path(ellipseIn: CGRect(x: middle.x - r, y: middle.y - r, width: r * 2, height: r * 2)) }
            ctx.fill(circle(w * 0.16), with: .color(Color(hex: "E8785E")))
            guard !s.solved else { return }
            for i in 0...1 {
                let wave = (clock * 0.5 + CGFloat(i) * 0.5).truncatingRemainder(dividingBy: 1)
                ctx.stroke(circle(w * (0.16 + 0.32 * wave)), with: .color(Color(hex: "E8785E").opacity(Double(1 - wave))), lineWidth: 2.5)
            }
        }
    }

    private func house(_ size: CGSize) -> some View {
        let indoor = round.rooms.filter(\.isOut).count <= 1
        let roof = indoor ? min(46, size.height * 0.12) : 0
        let limit = max(1, (size.width - 24) / 2), height = max(1, min((size.height - roof - 24) / 2, limit / 1.15)), width = min(limit, height * 1.7)
        return TimelineView(.animation(minimumInterval: 1 / 30, paused: !round.scene.shakes || s.solved)) { time in
            let clock = CGFloat(time.date.timeIntervalSince(began))
            VStack(spacing: 0) {
                if indoor { RoofShape().fill(Color(hex: "C8452C")).frame(width: width * 2 + 24, height: roof) }
                VStack(spacing: 8) {
                    ForEach([0, 2], id: \.self) { first in
                        HStack(spacing: 8) {
                            ForEach(round.rooms[first..<(first + 2)], id: \.self) { tile($0, width, height) }
                        }
                    }
                }
                .padding(indoor ? 8 : 0).background(indoor ? Color(hex: "8A5A33") : .clear)
            }
            .offset(x: round.scene.shakes && !s.solved ? sin(clock * 34) * 2.5 : 0)
        }
    }

    private func tile(_ room: ShelterRoom, _ width: CGFloat, _ height: CGFloat) -> some View {
        let here = room == round.safest && (s.solved || round.atDoor), shape = RoundedRectangle(cornerRadius: 12)
        let lit = over == room || (s.hint && !round.atDoor && room == round.safest)
        let picture = room == .mamad && s.solved && !round.scene.shakes ? "room_mamad_closed" : "room_\(room.rawValue)"
        return Button { go(room) } label: {
            ZStack(alignment: .top) {
                if let image = Art.load("object_\(picture)") {
                    Image(uiImage: image).resizable().scaledToFill().frame(width: width, height: height).clipped()
                }
                if here && room != .lie { art("family", height * 0.65, height * 0.72).frame(width: width, height: height, alignment: .bottom) }
                Text(room.name).font(.custom("Assistant-ExtraLight", size: 15).weight(.bold)).foregroundStyle(Color.ink)
                    .lineLimit(1).minimumScaleFactor(0.6).padding(.horizontal, 8)
                    .background(.white.opacity(0.88), in: RoundedRectangle(cornerRadius: 9)).padding(4)
            }
            .frame(width: width, height: height).clipShape(shape)
            .overlay(shape.strokeBorder(here ? Color(hex: "3FA35B") : lit ? Color(hex: "E79D13") : .clear, lineWidth: 5))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(room.name) }))
        .background(GeometryReader { area in
            let frame = area.frame(in: .named("shelter"))
            Color.clear.onAppear { frames[room] = frame }
                .onChange(of: frame) { _, new in
                    // The trembling of the house moves the frame a little, so only a real change is kept.
                    let old = frames[room] ?? .zero
                    if abs(new.midX - old.midX) > 5.5 || abs(new.midY - old.midY) > 1 || new.size != old.size { frames[room] = new }
                }
        })
        .accessibilityLabel(room.name).accessibilityIdentifier("room-\(room.rawValue)")
    }

    @ViewBuilder private var controls: some View {
        if round.atDoor {
            HStack(spacing: 10) {
                doorButton(ShelterSearch.closeDoor, close: true)
                doorButton(ShelterSearch.openDoor, close: false)
            }
        } else {
            let shape = RoundedRectangle(cornerRadius: 18)
            let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("shelter")).onChanged { value in
                held = true
                drag = value.translation
                over = frames.first { $0.value.contains(value.location) }?.key
            }.onEnded { value in
                held = false
                drag = .zero
                over = nil
                if let room = frames.first(where: { $0.value.contains(value.location) })?.key { go(room) }
            }
            Button { s.reader.preview(ShelterSearch.whereQuestion) } label: {
                ZStack {
                    shape.fill(.white)
                    art("family", 88).carried(held, drag)
                }
                .frame(width: 96, height: 96).overlay(shape.strokeBorder(Color(hex: s.hint ? "E79D13" : "DFD5BF"), lineWidth: s.hint ? 5 : 2))
            }
            .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(ShelterSearch.whereQuestion) }))
            .teaches("card", !s.solved, (0.5, 0.4), (0.5, -1.2)).modifier(Shake(amount: shake))
            .accessibilityLabel("משפחה").accessibilityIdentifier("family")
        }
    }

    private func doorButton(_ text: String, close: Bool) -> some View {
        Button { door(close: close) } label: {
            Text(text).font(.custom("Assistant-ExtraLight", size: 18).weight(.heavy)).foregroundStyle(.white).multilineTextAlignment(.center)
                .frame(maxWidth: 220, minHeight: 62)
                .background(Color(hex: s.hint && close != round.scene.shakes ? "E79D13" : "2F78C8"), in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(text) })).accessibilityIdentifier(close ? "close" : "open")
    }
}

private struct RoofShape: Shape {
    func path(in r: CGRect) -> Path {
        var path = Path()
        path.addLines([CGPoint(x: r.minX, y: r.maxY), CGPoint(x: r.minX + r.width * 0.12, y: r.minY),
                       CGPoint(x: r.minX + r.width * 0.88, y: r.minY), CGPoint(x: r.maxX, y: r.maxY)])
        path.closeSubpath()
        return path
    }
}
