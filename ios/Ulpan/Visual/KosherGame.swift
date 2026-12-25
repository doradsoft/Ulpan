import SwiftUI

/// A cabinet of the kitchen, or a station that makes a vessel kosher. Keep in sync with Compose.
enum KosherZone: String, CaseIterable {
    case meat = "בשרי", dairy = "חלבי", pareve = "פרווה", boil = "הגעלה", fire = "ליבון", broken = "אין תקנה"

    var hex: String {
        switch self {
        case .meat: "D8443C"
        case .dairy: "3B82D6"
        case .pareve: "4BA35A"
        case .boil: "3F9CC4"
        case .fire: "E07B2A"
        case .broken: "8A7B6A"
        }
    }

    var picture: String? {
        switch self {
        case .boil: "pot"
        case .fire: "flame"
        case .broken: "shards"
        default: nil
        }
    }

    static let foods: [KosherZone] = [.meat, .dairy, .pareve]
    static let stations: [KosherZone] = [.boil, .fire, .broken]
}

/// A food or a vessel, where it belongs and why.
enum KosherWare: CaseIterable {
    case chicken, steak, stew, milk, cheese, yogurt, butter, apple, carrot, egg, fish, bread, tomato, potato
    case chocolate, cookie, snack, cereal, can
    case meatSpoon, meatFork, meatKnife, meatPlate, dairySpoon, dairyFork, dairyKnife, dairyPlate
    case pot, spoon, grate, skewer, clay
    case rice, pasta

    static let foods: [KosherWare] = [.chicken, .steak, .stew, .milk, .cheese, .yogurt, .butter, .apple, .carrot, .egg, .fish, .bread, .tomato, .potato]
    static let packages: [KosherWare] = [.chocolate, .cookie, .snack, .cereal, .can]
    static let meatTools: [KosherWare] = [.meatSpoon, .meatFork, .meatKnife, .meatPlate]
    static let dairyTools: [KosherWare] = [.dairySpoon, .dairyFork, .dairyKnife, .dairyPlate]
    static let vessels: [KosherWare] = [.pot, .spoon, .grate, .skewer, .clay]

    private var parts: (picture: String, name: String, zone: KosherZone) {
        switch self {
        case .chicken: ("chicken", "עוף", .meat)
        case .steak: ("meat", "בשר", .meat)
        case .stew: ("soup", "מרק בשר", .meat)
        case .milk: ("milk_carton", "חלב", .dairy)
        case .cheese: ("cheese", "גבינה", .dairy)
        case .yogurt: ("yogurt", "יוגורט", .dairy)
        case .butter: ("butter", "חמאה", .dairy)
        case .apple: ("apple", "תפוח", .pareve)
        case .carrot: ("carrot", "גזר", .pareve)
        case .egg: ("egg", "ביצה", .pareve)
        case .fish: ("fish", "דג", .pareve)
        case .bread: ("bread", "לחם", .pareve)
        case .tomato: ("tomato", "עגבנייה", .pareve)
        case .potato: ("potato", "תפוח אדמה", .pareve)
        case .chocolate: ("chocolate", "כשר חלבי", .dairy)
        case .cookie: ("cookie", "בחזקת חלבי", .dairy)
        case .snack: ("snack", "כשר פרווה", .pareve)
        case .cereal: ("cereal", "כשר פרווה", .pareve)
        case .can: ("tin", "כשר בשרי", .meat)
        case .meatSpoon: ("spoon_meat", "כף בשרית", .meat)
        case .meatFork: ("fork_meat", "מזלג בשרי", .meat)
        case .meatKnife: ("knife_meat", "סכין בשרי", .meat)
        case .meatPlate: ("plate_meat", "צלחת בשרית", .meat)
        case .dairySpoon: ("spoon_dairy", "כף חלבית", .dairy)
        case .dairyFork: ("fork_dairy", "מזלג חלבי", .dairy)
        case .dairyKnife: ("knife_dairy", "סכין חלבי", .dairy)
        case .dairyPlate: ("plate_dairy", "צלחת חלבית", .dairy)
        case .pot: ("pot", "סיר מתכת", .boil)
        case .spoon: ("spoon", "כף מתכת", .boil)
        case .grate: ("grill_grate", "רשת צלייה", .fire)
        case .skewer: ("skewer", "שיפוד", .fire)
        case .clay: ("clay_pot", "סיר חרס", .broken)
        case .rice: ("rice_bowl", "אורז מסיר בשרי נקי", .pareve)
        case .pasta: ("noodles", "אטריות מסיר חלבי", .pareve)
        }
    }

    var picture: String { parts.picture }
    var name: String { parts.name }
    var zone: KosherZone { parts.zone }
    /// A package shows its label.
    var package: Bool { Self.packages.contains(self) }
    /// The pot that a food was cooked in.
    var badge: String? { self == .rice ? "pot_meat" : self == .pasta ? "pot_dairy" : nil }

    var reason: String {
        if package { return "קראו את התווית" }
        if Self.meatTools.contains(self) { return "זה כלי בשרי" }
        if Self.dairyTools.contains(self) { return "זה כלי חלבי" }
        switch zone {
        case .meat: return "זה בשר"
        case .dairy: return "זה מחלב"
        case .pareve: return "לא בשר ולא חלב"
        case .boil: return "בלע במים רותחים"
        case .fire: return "בלע על האש"
        case .broken: return "חרס לא פולט"
        }
    }
}

/// What goes together on a plate or next to a pot.
enum KosherMeal: String, CaseIterable {
    case dairyMeal = "ארוחה חלבית", meatMeal = "ארוחה בשרית", dairyPot = "סיר חלבי", meatPot = "סיר בשרי"
    /// Rice that was cooked in a clean pot of meat may be eaten with milk.
    case byShulchanAruch = "ארוחה חלבית לפי השולחן ערוך"
    /// The same rice is not eaten with milk to begin with.
    case byRema = "ארוחה חלבית לפי הרמ״א"
    static let mixed = "בשר וחלב לא יחד", remaNo = "לכתחילה לא"

    var dairy: Bool { self != .meatMeal && self != .meatPot }
    var tools: Bool { self == .dairyPot || self == .meatPot }
    var picture: String { (tools ? "pot_" : "plate_") + (dairy ? "dairy" : "meat") }

    /// Why `ware` does not belong here, or nil when it does.
    func refusal(_ ware: KosherWare) -> String? {
        if ware == .rice { return self == .byRema ? Self.remaNo : nil }
        if ware.zone == .pareve || (ware.zone == .dairy) == dairy { return nil }
        return tools ? ware.reason : Self.mixed
    }
}

/// How long a community waits after meat before milk.
enum WaitCustom: String, CaseIterable {
    case six = "מנהג רוב ישראל: שש שעות", three = "מנהג יוצאי גרמניה: שלוש שעות", one = "מנהג יהודי הולנד: שעה אחת"

    var hours: Int {
        switch self {
        case .six: 6
        case .three: 3
        case .one: 1
        }
    }
}

/// The player puts foods and vessels into the cabinets of a kosher kitchen, or vessels into the station that makes them kosher.
struct KosherSort {
    static let sortQuestion = "לאן זה שייך?", kasherQuestion = "איך מכשירים?", tidy = "המטבח כשר ומסודר!"

    let wares: [KosherWare]
    let zones: [KosherZone]
    private(set) var placed = [KosherWare]()

    init(_ wares: [KosherWare], _ zones: [KosherZone]) {
        self.wares = wares
        self.zones = zones
    }

    var kasher: Bool { zones[0].picture != nil }

    mutating func put(_ ware: KosherWare, in zone: KosherZone) -> Bool? {
        guard !placed.contains(ware) else { return nil }
        guard ware.zone == zone else { return false }
        placed.append(ware)
        return placed.count == wares.count ? true : nil
    }
}

/// The player serves everything that goes on one plate, or brings the vessels of one pot.
struct KosherGather {
    static let serveQuestion = "מה מגישים?", toolQuestion = "מה מתאים?", served = "בתיאבון!"

    let meal: KosherMeal
    let wares: [KosherWare]
    private(set) var placed = [KosherWare]()

    init(_ meal: KosherMeal, _ wares: [KosherWare]) {
        self.meal = meal
        self.wares = wares
    }

    var needed: [KosherWare] { wares.filter { meal.refusal($0) == nil } }

    mutating func put(_ ware: KosherWare) -> Bool? {
        guard !placed.contains(ware) else { return nil }
        guard needed.contains(ware) else { return false }
        placed.append(ware)
        return placed.count == needed.count ? true : nil
    }
}

/// After meat at `start` minutes of the day, the player turns the clock forward until milk is allowed by the `custom`.
struct MilkWait {
    static let question = "מתי מותר חלב?", ate = "אכלנו עוף בשעה", notYet = "עוד לא", sooner = "אפשר כבר קודם", open = "עכשיו מותר!"

    let custom: WaitCustom
    let start: Int
    let step: Int
    /// Minutes since the meal.
    private(set) var waited = 0

    init(_ custom: WaitCustom, start: Int, step: Int) {
        self.custom = custom
        self.start = start
        self.step = step
    }

    var goal: Int { custom.hours * 60 }
    var ready: Bool { waited == goal }
    var story: Reading { say(Self.ate) + ClockTime(start).reading }

    mutating func turn(to minutes: Int) { waited = min(11 * 60, max(0, (minutes + step / 2) / step * step)) }
}

/// What the boy gets after milk.
enum MouthBite: String, CaseIterable {
    case water = "מים לשטוף", bread = "לחם לקנח", chicken = "עוף"

    var picture: String {
        switch self {
        case .water: "item_bottle"
        case .bread: "bread"
        case .chicken: "chicken"
        }
    }
}

/// After milk a boy has a white moustache. Bread and water clean his mouth, and then he may eat meat.
struct MouthRinse {
    static let question = "מה עושים לפני בשר?", first = "קודם קינוח והדחה"

    let cards = MouthBite.allCases.shuffled()
    private(set) var given = [MouthBite]()

    mutating func give(_ bite: MouthBite) -> Bool? {
        guard !given.contains(bite) else { return nil }
        guard bite != .chicken || given.count == 2 else { return false }
        given.append(bite)
        return bite == .chicken ? true : nil
    }
}

enum KosherTask {
    case sort(KosherSort), gather(KosherGather), wait(MilkWait), rinse(MouthRinse)

    var key: String {
        switch self {
        case .sort(let round): round.wares.map { "\($0)" }.sorted().joined(separator: ",")
        case .gather(let round): round.meal.rawValue + round.wares.map { "\($0)" }.sorted().joined(separator: ",")
        case .wait(let round): "\(round.custom.hours)@\(round.start)"
        case .rinse(let round): "\(round.cards)"
        }
    }

    static func deal(level: Level) -> [KosherTask] {
        func pick(_ zone: KosherZone, _ count: Int) -> [KosherWare] { Array(KosherWare.foods.filter { $0.zone == zone }.shuffled().prefix(count)) }
        func side(_ count: Int) -> [KosherWare] { Array(pick(.pareve, 7).filter { $0 != .fish }.prefix(count)) }
        func meal(_ meal: KosherMeal) -> KosherTask {
            .gather(KosherGather(meal, (pick(meal.dairy ? .dairy : .meat, 2) + side(2) + pick(meal.dairy ? .meat : .dairy, 2)).shuffled()))
        }
        func sort(_ wares: [KosherWare], _ zones: [KosherZone]) -> KosherTask { .sort(KosherSort(wares.shuffled(), zones)) }
        switch level {
        case .baby:
            let meat = pick(.meat, 3), milk = pick(.dairy, 4)
            return [[meat[0], milk[0]], [meat[1], meat[2], milk[1]], [meat[0], meat[1], milk[2], milk[3]]].map { sort($0, [.meat, .dairy]) }
        case .little:
            let pareve = pick(.pareve, 7), meals = [meal(.dairyMeal), meal(.meatMeal)].shuffled()
            return [sort(pick(.meat, 1) + pick(.dairy, 2) + pareve[0..<2], KosherZone.foods), meals[0], sort(pick(.meat, 2) + pick(.dairy, 1) + pareve[2..<5], KosherZone.foods), meals[1]]
        case .big:
            let tools = KosherWare.meatTools.shuffled().prefix(3) + KosherWare.dairyTools.shuffled().prefix(3)
            return [sort(KosherWare.packages, KosherZone.foods), .wait(MilkWait(.six, start: Int.random(in: 11...14) * 60, step: 60)),
                    .gather(KosherGather(Bool.random() ? .dairyPot : .meatPot, tools.shuffled())), .rinse(MouthRinse())]
        case .teen:
            func cooked(_ meal: KosherMeal) -> KosherTask {
                let foods: [KosherWare] = [.rice, .pasta] + pick(.dairy, 1) + pick(.meat, 1) + side(1)
                return .gather(KosherGather(meal, foods.shuffled()))
            }
            func wait(_ custom: WaitCustom) -> KosherTask { .wait(MilkWait(custom, start: Int.random(in: 11...14) * 60 + 30, step: 30)) }
            let customs = WaitCustom.allCases.shuffled()
            return [sort(KosherWare.vessels, KosherZone.stations), wait(customs[0]), cooked(.byShulchanAruch), wait(customs[1]), cooked(.byRema)]
        }
    }
}

struct KosherGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [KosherTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "KOSHER_KITCHEN:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    KosherTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: KosherTask) -> some View {
        switch task {
        case .sort(let round): KosherSortBoard(s: s, round: round, total: rounds.count)
        case .gather(let round): KosherGatherBoard(s: s, round: round, total: rounds.count)
        case .wait(let round): MilkWaitBoard(s: s, round: round, total: rounds.count)
        case .rinse(let round): MouthRinseBoard(s: s, round: round, total: rounds.count)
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

/// A food with its pot, and its name or the label of the package.
private struct WareFace: View {
    let ware: KosherWare

    var body: some View {
        VStack(spacing: 0) {
            ZStack(alignment: .bottomLeading) {
                art(ware.picture)
                if let badge = ware.badge { art(badge).frame(width: 32, height: 32).offset(x: -20) }
            }
            .frame(maxHeight: .infinity)
            label(ware.name, 14).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).padding(.horizontal, ware.package ? 6 : 0)
                .background(ware.package ? Color(hex: "FFF3C4") : Color.clear, in: RoundedRectangle(cornerRadius: 6))
                .overlay(RoundedRectangle(cornerRadius: 6).strokeBorder(ware.package ? Color(hex: "C9A94B") : Color.clear, lineWidth: 1)).staysOnCard()
        }
    }
}

// MARK: - Cabinets

private struct KosherSortBoard: View {
    @ObservedObject var s: GameSession
    @State var round: KosherSort
    let total: Int
    @State private var picked: KosherWare?
    @State private var missed: KosherWare?
    @State private var over: KosherZone?
    @State private var shake: CGFloat = 0
    @State private var frames = [KosherZone: CGRect]()

    private var next: KosherWare? { s.hint && !s.solved ? picked ?? round.wares.first { !round.placed.contains($0) } : nil }

    var body: some View {
        VStack(spacing: 10) {
            HStack(spacing: 8) { ForEach(round.zones.reversed(), id: \.self) { column($0) } }
                .padding(8).background(Color(hex: "F1E3C8"), in: RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: round.wares, height: round.wares.count > 3 ? 92 : 112, narrow: 3, space: "kitchen", name: \.name, shown: { !round.placed.contains($0) },
                           lit: { picked == $0 || next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { ware, point in if let zone = under(point) { give(ware, zone) } }, tap: pick) { WareFace(ware: $0) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "kitchen")
        .onAppear {
            s.begin(total: total, question: round.kasher ? KosherSort.kasherQuestion : KosherSort.sortQuestion,
                    source: round.kasher ? "כבולעו כך פולטו: כל כלי נכשר בדרך שבה בלע" : "לכל מאכל וכלי יש ארון במטבח הכשר", hint: true)
            s.onNumber = { if round.wares.indices.contains($0), !round.placed.contains(round.wares[$0]) { pick(round.wares[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> KosherZone? { frames.first { $0.value.contains(point) }?.key }

    private func pick(_ ware: KosherWare) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == ware ? nil : ware
        s.reader.preview(ware.name)
    }

    private func give(_ ware: KosherWare, _ zone: KosherZone) {
        guard !s.solved, !round.placed.contains(ware) else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(ware, in: zone)
        if result == false {
            missed = ware
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? KosherSort.tidy : nil, missName: ware.reason) } else { s.reader.preview(ware.name) }
    }

    private func column(_ zone: KosherZone) -> some View {
        let shape = RoundedRectangle(cornerRadius: 16), inside = (s.solved ? round.wares : round.placed).filter { $0.zone == zone }
        let lit = over == zone || next?.zone == zone || (picked != nil && !s.solved)
        return Button { if let picked { give(picked, zone) } else { s.reader.preview(zone.rawValue) } } label: {
            VStack(spacing: 6) {
                label(zone.rawValue, 21, .white).lineLimit(1).minimumScaleFactor(0.7)
                if let picture = zone.picture { KosherStation(zone: zone, picture: picture).frame(maxWidth: .infinity, maxHeight: .infinity) }
                KosherCabinet(hex: zone.hex, wares: inside, open: zone.picture != nil || over == zone || !inside.isEmpty)
            }
            .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).background(Color(hex: zone.hex), in: shape)
            .overlay(shape.strokeBorder(lit ? Color(hex: "FFC23C") : Color.clear, lineWidth: 5))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(zone.rawValue) })).modifier(Placed(space: "kitchen") { frames[zone] = $0 })
        .accessibilityLabel(zone.rawValue).accessibilityIdentifier("zone-\(zone)")
    }
}

/// Boiling water, a fire, or shards.
private struct KosherStation: View {
    let zone: KosherZone
    let picture: String

    var body: some View {
        TimelineView(.animation(paused: zone == .broken)) { context in
            let time = CGFloat(context.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1.6) / 1.6)
            art(picture)
                .scaleEffect(x: zone == .fire ? 1 + 0.04 * sin(time * 6 * .pi) : 1, y: zone == .fire ? 1 + 0.07 * sin(time * 4 * .pi) : 1, anchor: .bottom)
                .padding(8).aspectRatio(1, contentMode: .fit)
                .overlay {
                    if zone == .boil {
                        Canvas { ctx, size in
                            for i in 0..<7 {
                                let part = (time + CGFloat(i) * 0.37).truncatingRemainder(dividingBy: 1), r = size.width * (0.025 + 0.03 * part)
                                let x = size.width * (0.24 + 0.087 * CGFloat(i)), y = size.height * (0.24 - 0.2 * part)
                                ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(.white.opacity(Double(1 - part) * 0.85)))
                            }
                        }
                    }
                }
        }
    }
}

/// A cabinet with two doors that swing open.
private struct KosherCabinet: View {
    let hex: String
    let wares: [KosherWare]
    let open: Bool

    var body: some View {
        GeometryReader { area in
            let high = area.size.height / 3
            ZStack {
                LinearGradient(colors: [Color(hex: "6E4C30"), Color(hex: "4A301D")], startPoint: .top, endPoint: .bottom)
                VStack(spacing: 0) {
                    ForEach(0..<3, id: \.self) { shelf in
                        VStack(spacing: 0) {
                            HStack(alignment: .bottom, spacing: 3) { ForEach(Array(wares.dropFirst(shelf * 2).prefix(2).reversed()), id: \.self) { art($0.picture) } }
                                .padding(.top, 5).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                            Rectangle().fill(Color(hex: "A57A4C")).frame(height: 6)
                        }
                        .frame(height: high)
                    }
                }
                .padding(.horizontal, 6)
                HStack(spacing: 0) {
                    door(true).scaleEffect(x: open ? 0.1 : 1, anchor: .leading)
                    door(false).scaleEffect(x: open ? 0.1 : 1, anchor: .trailing)
                }
                .animation(.easeInOut(duration: 0.42), value: open)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }

    private func door(_ left: Bool) -> some View {
        ZStack(alignment: left ? .trailing : .leading) {
            Color(hex: hex)
            Color.white.opacity(0.22)
            RoundedRectangle(cornerRadius: 6).strokeBorder(.white.opacity(0.35), lineWidth: 3).padding(9)
            RoundedRectangle(cornerRadius: 4).fill(Color(hex: "FFE7A8")).frame(width: 7, height: 34).padding(.horizontal, 15)
        }
        .overlay(Rectangle().strokeBorder(.black.opacity(0.2), lineWidth: 2))
    }
}

// MARK: - A plate

private struct KosherGatherBoard: View {
    @ObservedObject var s: GameSession
    @State var round: KosherGather
    let total: Int
    @State private var missed: KosherWare?
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero

    var body: some View {
        let meal = round.meal, needed = round.needed, inside = s.solved ? needed : round.placed
        VStack(spacing: 10) {
            Button { s.reader.preview(meal.rawValue) } label: {
                label(meal.rawValue, 23, .white).lineLimit(1).minimumScaleFactor(0.7).padding(.vertical, 7).frame(maxWidth: .infinity)
                    .background(Color(hex: (meal.dairy ? KosherZone.dairy : .meat).hex), in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(meal.rawValue) })).accessibilityIdentifier("title")
            ZStack {
                RoundedRectangle(cornerRadius: 24).fill(Color(hex: "D9A871"))
                if meal.tools { pot(needed.count, inside) } else { plate(needed.count, inside) }
                if over { RoundedRectangle(cornerRadius: 24).strokeBorder(Color(hex: "E79D13"), lineWidth: 5).allowsHitTesting(false) }
            }
            .modifier(Placed(space: "meal") { frame = $0 }).accessibilityElement(children: .contain).accessibilityIdentifier("table")
            if !s.solved {
                PrayerHand(s: s, cards: round.wares, height: 96, narrow: 3, space: "meal", name: \.name, shown: { !round.placed.contains($0) },
                           lit: { s.hint && needed.contains($0) }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.map { frame.contains($0) } ?? false },
                           drop: { ware, point in if frame.contains(point) { give(ware) } }, tap: give) { WareFace(ware: $0) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "meal")
        .onAppear {
            s.begin(total: total, question: meal.tools ? KosherGather.toolQuestion : KosherGather.serveQuestion,
                    source: meal.tools ? "לכל סיר כלים משלו" : "הגישו את כל מה שמתאים לצלחת", hint: true, narration: [say(meal.rawValue)])
            s.onNumber = { if round.wares.indices.contains($0) { give(round.wares[$0]) } }
        }
    }

    private func give(_ ware: KosherWare) {
        guard !s.solved, !round.placed.contains(ware) else { return }
        s.dismissHint()
        let result = round.put(ware)
        if result == false {
            missed = ware
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? (round.meal.tools ? KosherSort.tidy : KosherGather.served) : nil, missName: round.meal.refusal(ware))
        } else {
            s.reader.preview(ware.name)
        }
    }

    private func pot(_ count: Int, _ inside: [KosherWare]) -> some View {
        VStack(spacing: 8) {
            art(round.meal.picture).frame(maxHeight: .infinity)
            HStack(spacing: 8) {
                ForEach((0..<count).reversed(), id: \.self) { i in
                    ZStack { if inside.indices.contains(i) { art(inside[i].picture) } }
                        .padding(6).frame(maxWidth: 130, maxHeight: .infinity).background(.white.opacity(0.27), in: RoundedRectangle(cornerRadius: 14))
                }
            }
            .frame(maxHeight: .infinity)
        }
        .padding(10)
    }

    private func plate(_ count: Int, _ inside: [KosherWare]) -> some View {
        GeometryReader { area in
            let side = min(area.size.width, area.size.height) * 0.96, food = side * (count > 4 ? 0.24 : 0.28), middle = CGPoint(x: area.size.width / 2, y: area.size.height / 2)
            art(round.meal.picture).frame(width: side, height: side).position(middle)
            ForEach(0..<count, id: \.self) { i in
                let angle = 2 * CGFloat.pi * CGFloat(i) / CGFloat(count) - .pi / 2
                ZStack(alignment: .bottomTrailing) {
                    if inside.indices.contains(i) {
                        art(inside[i].picture).frame(width: food, height: food)
                        if let badge = inside[i].badge { art(badge).frame(width: food * 0.4, height: food * 0.4) }
                    } else {
                        Circle().strokeBorder(Color(hex: "889AA5").opacity(0.33), lineWidth: 2).frame(width: food * 0.62, height: food * 0.62)
                    }
                }
                .position(x: middle.x + side * 0.215 * cos(angle), y: middle.y + side * 0.215 * sin(angle))
            }
        }
    }
}

// MARK: - The clock

private struct MilkWaitBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MilkWait
    let total: Int
    @State private var spin: CGFloat?
    @State private var last = CGPoint.zero

    private var shown: Int { s.solved ? round.goal : round.waited }

    var body: some View {
        VStack(spacing: 10) {
            HStack(spacing: 8) {
                Button { s.reader.preview(round.custom.rawValue) } label: {
                    label(round.custom.rawValue, 17).lineLimit(3).minimumScaleFactor(0.7).multilineTextAlignment(.center).padding(8).frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background(Color(hex: "FFE36B"), in: RoundedRectangle(cornerRadius: 16))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.custom.rawValue) })).accessibilityIdentifier("custom")
                Button { s.reader.preview(round.story) } label: {
                    HStack(spacing: 6) {
                        label(round.story.text, 17).lineLimit(3).minimumScaleFactor(0.7).multilineTextAlignment(.center).frame(maxWidth: .infinity)
                        art("chicken").frame(width: 46, height: 46)
                    }
                    .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).background(.white, in: RoundedRectangle(cornerRadius: 16))
                    .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(Color(hex: "DFD5BF"), lineWidth: 2))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.story) })).accessibilityIdentifier("story")
            }
            .frame(height: 76)
            GeometryReader { area in
                let wide = area.size.width > 620
                let side = wide ? min(area.size.height, area.size.width * 0.5) : min(area.size.width, area.size.height * 0.62)
                if wide {
                    HStack(spacing: 30) {
                        VStack(spacing: 10) {
                            MilkFridge(open: s.solved).frame(maxWidth: .infinity, maxHeight: .infinity)
                            if !s.solved { buttons }
                        }
                        .frame(width: min(300, area.size.width - side - 30))
                        dial(side)
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    VStack(spacing: 10) {
                        dial(side)
                        HStack(spacing: 10) {
                            if !s.solved { buttons.frame(maxWidth: .infinity) }
                            MilkFridge(open: s.solved).frame(maxWidth: .infinity, maxHeight: .infinity)
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
        }
        .onAppear {
            s.begin(total: total, question: MilkWait.question, source: "סובבו את המחוג קדימה מהארוחה הבשרית", hint: true, narration: [round.story, say(round.custom.rawValue)])
            s.onNumber = { index in
                guard !s.solved else { return }
                s.dismissHint()
                round.turn(to: (index + 1) * 60)
                settle(try: false)
            }
        }
    }

    /// The clock rests. When it was let go, a wrong time is a miss.
    private func settle(try letGo: Bool) {
        if round.ready {
            s.answer(true, completionName: MilkWait.open)
        } else if letGo {
            s.answer(false, completionName: nil, missName: round.waited < round.goal ? MilkWait.notYet : MilkWait.sooner)
        } else {
            s.reader.preview(ClockTime(round.start + round.waited).reading)
        }
    }

    private func dial(_ side: CGFloat) -> some View {
        MilkDial(start: round.start, waited: shown, solved: s.solved, goal: s.hint && !s.solved ? round.goal : nil).frame(width: side, height: side)
            .contentShape(Circle())
            .teaches("dial", !s.solved) { size in Teacher.around(CGPoint(x: size.width / 2, y: size.height / 2), size.width * 0.36, from: -90, to: 30) }
            .gesture(DragGesture(minimumDistance: 0).onChanged { move in
                guard !s.solved else { return }
                if spin == nil {
                    s.dismissHint()
                    spin = CGFloat(round.waited)
                    last = move.startLocation
                }
                func angle(_ point: CGPoint) -> CGFloat { atan2(point.y - side / 2, point.x - side / 2) * 180 / .pi }
                var by = angle(move.location) - angle(last)
                if by > 180 { by -= 360 }
                if by < -180 { by += 360 }
                last = move.location
                let turned = min(660, max(0, (spin ?? 0) + by * 2))
                spin = turned
                round.turn(to: Int(turned.rounded()))
            }.onEnded { move in
                let moved = hypot(move.translation.width, move.translation.height) > 6
                spin = nil
                if moved, round.waited > 0, !s.solved { settle(try: true) }
            })
            .accessibilityElement().accessibilityLabel(ClockTime(round.start + shown).reading.text).accessibilityIdentifier("dial")
    }

    private var buttons: some View {
        HStack(spacing: 8) {
            ForEach([-round.step, round.step], id: \.self) { by in
                let lit = s.hint && (by > 0) == (round.waited < round.goal)
                Button {
                    guard !s.solved else { return }
                    s.dismissHint()
                    round.turn(to: round.waited + by)
                    settle(try: false)
                } label: {
                    label(by > 0 ? "+" : "−", 32, .white).frame(maxWidth: .infinity).frame(height: 62).background(Color(hex: lit ? "E79D13" : "2F78C8"), in: RoundedRectangle(cornerRadius: 18))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(ClockTime(round.start + max(0, round.waited + by)).reading) }))
                .accessibilityLabel(by > 0 ? "קדימה" : "אחורה").accessibilityIdentifier(by > 0 ? "later" : "earlier")
            }
        }
    }
}

/// An analog clock. Every hour since the meal is one more slice.
private struct MilkDial: View {
    let start: Int
    let waited: Int
    let solved: Bool
    let goal: Int?

    var body: some View {
        GeometryReader { area in
            let radius = area.size.width / 2
            Canvas { ctx, size in draw(size, in: &ctx) }
            ForEach(1..<13, id: \.self) { n in
                let a = CGFloat(n) * .pi / 6
                label("\(n)", radius > 130 ? 22 : 17).position(x: radius + radius * 0.73 * sin(a), y: radius - radius * 0.73 * cos(a))
            }
        }
        .allowsHitTesting(false)
    }

    private func draw(_ size: CGSize, in ctx: inout GraphicsContext) {
        let radius = size.width / 2, middle = CGPoint(x: radius, y: radius), dark = Color(hex: "133F39")
        func dot(_ r: CGFloat, _ color: Color) { ctx.fill(Path(ellipseIn: CGRect(x: radius - r, y: radius - r, width: r * 2, height: r * 2)), with: .color(color)) }
        func point(_ a: CGFloat, _ part: CGFloat) -> CGPoint { CGPoint(x: radius + sin(a) * radius * part, y: radius - cos(a) * radius * part) }
        func line(_ from: CGPoint, _ to: CGPoint, _ width: CGFloat, _ color: Color) {
            var path = Path()
            path.move(to: from)
            path.addLine(to: to)
            ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
        func hand(_ minutes: Int, _ turn: CGFloat, _ length: CGFloat, _ width: CGFloat, _ color: Color) {
            line(middle, point(CGFloat(minutes) / turn * 2 * .pi, length), radius * width, color)
        }
        dot(radius, Color(hex: "126558"))
        dot(radius * 0.93, Color(hex: "FFFDF6"))
        for part in 0..<((waited + 59) / 60) {
            let from = Double(start + part * 60) / 2 - 90, to = Double(start + min(waited, part * 60 + 60)) / 2 - 90
            var path = Path()
            path.move(to: middle)
            path.addArc(center: middle, radius: radius * 0.6, startAngle: .degrees(from), endAngle: .degrees(to), clockwise: false)
            path.closeSubpath()
            ctx.fill(path, with: .color(Color(hex: solved ? (part % 2 == 0 ? "8FD6A0" : "A9E2B6") : (part % 2 == 0 ? "FFD98A" : "FFE8B8"))))
        }
        for i in 0..<60 { line(point(CGFloat(i) * .pi / 30, i % 5 == 0 ? 0.85 : 0.89), point(CGFloat(i) * .pi / 30, 0.92), i % 5 == 0 ? 3 : 1, dark) }
        if let goal { hand(start + goal, 720, 0.56, 0.07, Color(hex: "E79D13").opacity(0.53)) }
        hand(start, 720, 0.5, 0.03, Color(hex: "D8443C"))
        hand(start + waited, 60, 0.8, 0.025, Color(hex: "7C8794"))
        hand(start + waited, 720, 0.52, 0.07, dark)
        dot(radius * 0.06, Color(hex: "E79D13"))
    }
}

/// A refrigerator with milk foods behind its door.
private struct MilkFridge: View {
    let open: Bool

    var body: some View {
        GeometryReader { area in
            let high = max(1, min(area.size.height, area.size.width * 1.35)), wide = high * 0.72, lock = wide * 0.2
            ZStack {
                RoundedRectangle(cornerRadius: 14).fill(Color(hex: "B9CBD6"))
                VStack(spacing: 6) {
                    HStack(alignment: .bottom, spacing: 8) {
                        art("yogurt")
                        art("milk_carton")
                    }
                    .frame(maxHeight: .infinity)
                    Rectangle().fill(Color(hex: "B9CBD6")).frame(height: 4)
                    art("cheese").frame(maxHeight: .infinity)
                }
                .padding(10).background(Color(hex: "F4FBFF"), in: RoundedRectangle(cornerRadius: 9)).padding(6)
                ZStack {
                    RoundedRectangle(cornerRadius: 9).fill(Color(hex: "3B82D6"))
                    RoundedRectangle(cornerRadius: 8).strokeBorder(Color(hex: "6BA4E6"), lineWidth: 3).padding(wide * 0.07)
                    RoundedRectangle(cornerRadius: 5).fill(Color(hex: "EAF3FC")).frame(width: wide * 0.07, height: high * 0.26).offset(x: -wide * 0.32, y: -high * 0.06)
                    // A lock until the time comes.
                    RoundedRectangle(cornerRadius: lock * 0.32).strokeBorder(Color(hex: "DCE5EC"), lineWidth: lock * 0.14).frame(width: lock * 0.72, height: lock * 1.1).offset(y: -lock * 0.35)
                    RoundedRectangle(cornerRadius: lock * 0.12).fill(Color(hex: "FFC93C")).frame(width: lock, height: lock * 0.8).offset(y: lock * 0.25)
                    Circle().fill(Color(hex: "7A5A12")).frame(width: lock * 0.2, height: lock * 0.2).offset(y: lock * 0.2)
                }
                .padding(6).scaleEffect(x: open ? 0.1 : 1, anchor: .trailing).animation(.easeInOut(duration: 0.9), value: open)
            }
            .frame(width: wide, height: high).position(x: area.size.width / 2, y: area.size.height / 2)
        }
        .accessibilityHidden(true)
    }
}

// MARK: - The boy

private struct MouthRinseBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MouthRinse
    let total: Int
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero

    private var next: MouthBite? { s.hint ? round.cards.first { !round.given.contains($0) && ($0 != .chicken || round.given.count == 2) } : nil }

    var body: some View {
        let clean = s.solved ? 1 : Double(round.given.count) / 2
        VStack(spacing: 10) {
            ZStack(alignment: .bottomLeading) {
                RoundedRectangle(cornerRadius: 24).fill(LinearGradient(colors: [Color(hex: "FFF1D2"), Color(hex: "F3D9A8")], startPoint: .top, endPoint: .bottom))
                ZStack {
                    art("clean_boy")
                    art("milk_boy").opacity(1 - clean).animation(.easeInOut(duration: 0.6), value: clean)
                }
                .padding(24).frame(maxWidth: .infinity, maxHeight: .infinity)
                art(s.solved ? "chicken" : "milk_carton").frame(width: 96, height: 96).padding(14)
                if over { RoundedRectangle(cornerRadius: 24).strokeBorder(Color(hex: "E79D13"), lineWidth: 5).allowsHitTesting(false) }
            }
            .modifier(Placed(space: "mouth") { frame = $0 }).accessibilityElement(children: .contain).accessibilityIdentifier("boy")
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 112, narrow: 3, space: "mouth", name: \.rawValue, shown: { !round.given.contains($0) },
                           lit: { next == $0 }, shake: { $0 == .chicken ? shake : 0 }, hover: { point in over = point.map { frame.contains($0) } ?? false },
                           drop: { bite, point in if frame.contains(point) { give(bite) } }, tap: give) { bite in
                    VStack(spacing: 0) {
                        art(bite.picture).frame(maxHeight: .infinity)
                        label(bite.rawValue, 16).lineLimit(1).minimumScaleFactor(0.7).staysOnCard()
                    }
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "mouth")
        .onAppear {
            s.begin(total: total, question: MouthRinse.question, source: "אחרי חלב וגבינה רכה. אחרי גבינה קשה יש מנהג להמתין", hint: true)
            s.onNumber = { if round.cards.indices.contains($0) { give(round.cards[$0]) } }
        }
    }

    private func give(_ bite: MouthBite) {
        guard !s.solved, !round.given.contains(bite) else { return }
        s.dismissHint()
        let result = round.give(bite)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? MilkWait.open : nil, missName: MouthRinse.first) } else { s.reader.preview(bite.rawValue) }
    }
}
