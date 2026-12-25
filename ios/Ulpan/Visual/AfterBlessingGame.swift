import SwiftUI

/// What the player puts in the booklet or next to a plate: a blessing, or the name of a measure or of its time. Volumes are never named. Keep in sync with Compose.
enum TableCard: String, CaseIterable {
    case hamazon = "ברכת המזון", meein = "מעין שלוש", michya = "על המחיה", gefen = "על הגפן", etz = "על העץ", nefashot = "בורא נפשות", nothing = "לא מברכים"
    case olive = "כזית", quarter = "רביעית", oliveTime = "כדי אכילת פרס", quarterTime = "כדי שתיית רביעית"

    var pictures: [String] {
        switch self {
        case .hamazon: ["bread"]
        case .meein: ["cake", "wine", "grapes"]
        case .michya: ["cake"]
        case .gefen: ["wine"]
        case .etz: ["pomegranate"]
        case .nefashot: ["apple", "egg"]
        default: []
        }
    }

    static let three: [TableCard] = [.michya, .gefen, .etz]
    static let blessings: [TableCard] = [.hamazon] + three + [.nefashot]
    /// Parts of one blessing, which are said together.
    var threefold: Bool { self == .meein || Self.three.contains(self) }
    /// Little children call all the three kinds by one name.
    func at(_ level: Level) -> TableCard { level == .little && threefold ? .meein : self }
}

enum TableFood: String, CaseIterable {
    case bread = "לחם", pita = "פיתה", cake = "עוגת חיטה", cookie = "עוגיית חיטה", pasta = "אטריות חיטה", juice = "מיץ ענבים"
    case grapes = "ענבים", pomegranate = "רימון", dates = "תמרים", figs = "תאנים", olives = "זיתים"
    case apple = "תפוח", banana = "בננה", pear = "אגס", orange = "תפוז", cucumber = "מלפפון", tomato = "עגבנייה", egg = "ביצה", rice = "אורז"
    case water = "מים קרים", milk = "חלב קר"

    var picture: String {
        switch self {
        case .bread: "bread"
        case .pita: "pita"
        case .cake: "cake"
        case .cookie: "cookie"
        case .pasta: "spaghetti"
        case .juice: "wine"
        case .grapes: "grapes"
        case .pomegranate: "pomegranate"
        case .dates: "dates"
        case .figs: "figs"
        case .olives: "olive"
        case .apple: "apple"
        case .banana: "banana"
        case .pear: "pear"
        case .orange: "orange"
        case .cucumber: "cucumber"
        case .tomato: "tomato"
        case .egg: "egg"
        case .rice: "rice_bowl"
        case .water, .milk: ""
        }
    }

    /// The color of a drink in a glass.
    var liquid: String? {
        switch self {
        case .juice: "7B2450"
        case .water: "8FD0EE"
        case .milk: "FFFDF6"
        default: nil
        }
    }

    var card: TableCard {
        switch self {
        case .bread, .pita: .hamazon
        case .cake, .cookie, .pasta: .michya
        case .juice: .gefen
        case .grapes, .pomegranate, .dates, .figs, .olives: .etz
        default: .nefashot
        }
    }

    var reason: String {
        switch self {
        case .bread: "לחם הוא פת"
        case .pita: "פיתה היא פת"
        case .rice: "אורז יוצא דופן"
        default:
            switch card {
            case .michya: "זה מחמשת מיני דגן"
            case .gefen: "זה פרי הגפן"
            case .etz: "זה משבעת המינים"
            default: "זה לא משבעת המינים"
            }
        }
    }

    var drink: Bool { liquid != nil }

    /// The name of its measure, and for the oldest also of the time of it.
    func measures(_ level: Level) -> [TableCard] {
        let measure: TableCard = drink ? .quarter : .olive
        return level == .teen ? [measure, drink ? .quarterTime : .oliveTime] : [measure]
    }

    /// A fruit that "על העץ" also covers after a fruit of the seven species.
    var tree: Bool { [.apple, .pear, .orange].contains(self) }
}

/// A part of a meal. `little` stops before the measure, and `slow` spreads the bites over a longer time than its measure allows.
struct TablePart {
    static let lessSolid = "פחות מכזית", lessLiquid = "פחות מרביעית", tooSlow = "עבר יותר מדי זמן"

    let food: TableFood
    var little = false, slow = false

    var bites: Int { little ? 1 : 3 }
    var counts: Bool { !little && !slow }
    var lacking: String { slow ? Self.tooSlow : food.drink ? Self.lessLiquid : Self.lessSolid }
}

/// The game decides what a boy eats and drinks and shows it, and then the player puts all that he says after the whole meal in his booklet.
struct TableMeal {
    static let question = "מה מברכים?", last = "ברכה אחרונה", done = "ברכנו על הכול!"
    static let enough = "הוא אכל שיעור", mealCovers = "ברכת המזון פוטרת הכול", treeCovers = "על העץ כולל כל פרי עץ", vineCovers = "על הגפן פוטר משקים"

    let level: Level
    let parts: [TablePart]
    let cards: [TableCard]
    private(set) var eaten: [Int]
    private(set) var placed = [TableCard]()

    init(_ level: Level, _ parts: [TablePart], _ cards: [TableCard]) {
        self.level = level
        self.parts = parts
        self.cards = cards
        eaten = parts.map { _ in 0 }
    }

    /// The gauge shows when something is less than the measure, and the time when something was eaten slowly.
    var timed: Bool { parts.contains(where: \.slow) }
    var measured: Bool { timed || parts.contains(where: \.little) }
    var source: String { timed ? "ברכה על כל הסעודה, לפי השיעור והזמן" : measured ? "ברכה על כל הסעודה, לפי השיעור" : "ברכה אחרונה על כל הסעודה יחד" }
    var key: String { parts.map { "\($0.food.rawValue)\($0.little)\($0.slow)" }.sorted().joined(separator: ",") }

    /// All that is said after the whole meal, in the order of the cards. Whatever is not less than its measure gets one blessing together with all that is like it.
    var right: [TableCard] {
        let foods = parts.filter(\.counts).map(\.food)
        if foods.isEmpty { return [.nothing] }
        if foods.contains(where: { $0.card == .hamazon }) { return [.hamazon] }
        let tree = foods.contains { $0.card == .etz }, vine = foods.contains { $0.card == .gefen }
        let said = foods.filter { !(tree && $0.tree) && !(vine && $0.drink && $0.card == .nefashot) }.map { $0.card.at(level) }
        return TableCard.allCases.filter(said.contains)
    }

    /// What is eaten now, or nil after the meal.
    var eating: Int? { parts.indices.first { eaten[$0] < parts[$0].bites } }

    mutating func bite() { if let eating { eaten[eating] += 1 } }

    /// Whoever already knows the blessing does not have to wait for the meal to end.
    mutating func put(_ card: TableCard) -> Bool? {
        eaten = parts.map(\.bites)
        guard !placed.contains(card) else { return nil }
        guard right.contains(card) else { return false }
        placed.append(card)
        return placed.count == right.count ? true : nil
    }

    /// Why `card` is not said after this meal.
    func reason(_ card: TableCard) -> String {
        let right = self.right
        if card == .nothing { return Self.enough }
        if right.contains(.hamazon) { return Self.mealCovers }
        if let part = parts.first(where: { !$0.counts && $0.food.card.at(level) == card }) { return part.lacking }
        if right.contains(.nothing) { return parts[0].lacking }
        if card == .nefashot {
            if parts.contains(where: { $0.food.tree }) { return Self.treeCovers }
            if parts.contains(where: { $0.food.drink && $0.food.card == card }) { return Self.vineCovers }
        }
        let missing = parts.first { $0.counts && right.contains($0.food.card.at(level)) && !placed.contains($0.food.card.at(level)) } ?? parts[0]
        return parts.count == 1 ? missing.food.reason : Self.told(missing.food)
    }

    private static func told(_ food: TableFood) -> String { "\(food.rawValue) \(food.reason)" }

    /// A food and its reason, as one line.
    static func reading(of text: String) -> Reading? {
        guard let food = TableFood.allCases.first(where: { told($0) == text }), let name = Reading.lookup(food.rawValue), let reason = Reading.lookup(food.reason) else { return nil }
        return name + reason
    }
}

/// Foods and drinks that wait for the names of their measures.
struct TableMeasures {
    static let question = "מה השיעור?", done = "אלה השיעורים!", isFood = "זה מאכל", isDrink = "זה משקה"

    let level: Level
    let foods: [TableFood]
    let cards: [TableCard]
    private(set) var placed: [[TableCard]]

    init(_ level: Level, _ foods: [TableFood], _ cards: [TableCard]) {
        self.level = level
        self.foods = foods
        self.cards = cards
        placed = foods.map { _ in [] }
    }

    func done(_ i: Int) -> Bool { placed[i].count == foods[i].measures(level).count }
    func reason(_ i: Int) -> String { foods[i].drink ? Self.isDrink : Self.isFood }

    mutating func put(_ card: TableCard, on i: Int) -> Bool? {
        guard !placed[i].contains(card) else { return nil }
        guard foods[i].measures(level).contains(card) else { return false }
        placed[i].append(card)
        return foods.indices.allSatisfy(done) ? true : nil
    }
}

enum TableTask {
    case meal(TableMeal), measures(TableMeasures)

    var key: String {
        switch self {
        case .meal(let round): round.key
        case .measures(let round): round.foods.map(\.rawValue).sorted().joined(separator: ",")
        }
    }

    /// Meals on whose blessings the sources agree. Cake with a fruit or a vegetable, and dates with a vegetable, are left out on purpose.
    static func deal(_ level: Level) -> [TableTask] {
        func many(_ card: TableCard, _ count: Int) -> [TableFood] { Array(TableFood.allCases.filter { $0.card == card && $0 != .rice }.shuffled().prefix(count)) }
        func one(_ card: TableCard) -> TableFood { many(card, 1)[0] }
        func oneOf(_ foods: TableFood...) -> TableFood { foods.randomElement()! }
        func whole(_ foods: [TableFood]) -> [TablePart] { foods.map { TablePart(food: $0) } }
        func table(_ parts: [TablePart], _ cards: [TableCard]) -> TableTask { .meal(TableMeal(level, parts.shuffled(), cards)) }
        // Eaten with bread, as a part of its meal.
        let side = oneOf(.egg, .cucumber, .tomato, .water), tree = oneOf(.apple, .pear, .orange), kinds = TableCard.three.shuffled(), all = TableCard.blessings
        switch level {
        case .baby, .little:
            let cards: [TableCard] = [.hamazon, .meein, .nefashot]
            return [
                table(whole([one(.hamazon), side]), cards),
                table(whole(many(.nefashot, 2)), cards),
                table(whole([one(kinds[0]), one(kinds[1])]), cards),
                table(whole([one(kinds[2])]), cards),
            ].shuffled()
        case .big:
            let solid = [one(.hamazon), one(.etz), one(.michya)].shuffled().prefix(2), drinks = [TableFood.water, .milk, .juice].shuffled().prefix(2)
            let nothing = [TablePart(food: .cucumber, little: true), TablePart(food: .water, little: true)]
            return [
                table(whole([one(kinds[0]), one(kinds[1])]), all),
                table(whole([one(.etz), tree]), all),
                .measures(TableMeasures(level, (solid + drinks).shuffled(), [.olive, .quarter])),
                table([TablePart(food: one(.michya)), TablePart(food: oneOf(.water, .cucumber), little: true)], all + [.nothing]),
                table(Bool.random() ? nothing : whole([one(.hamazon), .juice, side]), all + [.nothing]),
                table(whole([one(kinds[2]), .egg]), all),
            ]
        case .teen:
            let cards = all + [.nothing]
            let slow = Bool.random() ? [TablePart(food: oneOf(.apple, .cucumber, .water, .milk), slow: true)]
                : [TablePart(food: one(.michya)), TablePart(food: oneOf(.water, .milk, .cucumber), slow: true)]
            return [
                .measures(TableMeasures(level, [one(.etz), .water].shuffled(), [.olive, .quarter, .oliveTime, .quarterTime])),
                table(whole([.rice, oneOf(.cucumber, .egg, .tomato)]), cards),
                // The juice is first, because it does not surely cover what was drunk before it.
                .meal(TableMeal(level, whole([.juice, oneOf(.water, .milk), .egg]), cards)),
                table(slow, cards),
                table(whole([one(.michya), one(.etz), tree]), cards),
                table(whole(Bool.random() ? [one(.michya), .juice, one(.etz), .egg] : [one(.hamazon), .juice, .egg, .cucumber]), cards),
            ]
        }
    }
}

struct AfterBlessingGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [TableTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "AFTER_BLESSING:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    TableTask.deal(s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: TableTask) -> some View {
        switch task {
        case .meal(let round): TableMealBoard(s: s, round: round, total: rounds.count)
        case .measures(let round): TableMeasuresBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

/// A plate or a glass, with `bites` taken from it. The food itself, or the whole glass, is a part of the way `away` to a `mouth`.
private struct TableDish: View {
    let food: TableFood
    let bites: Int
    let side: CGFloat
    var away: CGFloat = 0
    var mouth = CGSize.zero

    var body: some View {
        ZStack {
            if let liquid = food.liquid {
                ZStack {
                    DrinkGlass().fill(Color(hex: "EAF4F9"))
                    Color(hex: liquid).frame(height: side).offset(y: side * (0.9 - 0.72 * (1 - CGFloat(bites) / 3))).opacity(bites < 3 ? 1 : 0).animation(.linear(duration: 0.4), value: bites).clipShape(DrinkGlass())
                    DrinkGlass().stroke(Color(hex: "9DB6C4"), style: StrokeStyle(lineWidth: side * 0.025, lineJoin: .round))
                }
                .rotationEffect(.degrees(28 * away)).scaleEffect(1 - 0.58 * away).offset(x: mouth.width * away, y: mouth.height * away)
            } else {
                PlateArt()
                if bites >= 3 {
                    Canvas { ctx, size in
                        for (x, y, r) in [(0.4, 0.45, 0.022), (0.56, 0.4, 0.016), (0.5, 0.58, 0.026), (0.62, 0.55, 0.018), (0.37, 0.6, 0.015)] as [(CGFloat, CGFloat, CGFloat)] {
                            ctx.fill(Path(ellipseIn: CGRect(x: size.width * (x - r), y: size.height * (y - r), width: size.width * r * 2, height: size.width * r * 2)),
                                     with: .color(Color(hex: "C49A5E")))
                        }
                    }
                } else {
                    art(food.picture).frame(width: side * 0.68, height: side * 0.68)
                        .overlay { Bitten(bites: bites).fill(.black).blendMode(.destinationOut) }.compositingGroup()
                        .scaleEffect(1 - 0.58 * away).offset(x: mouth.width * away, y: mouth.height * away)
                }
            }
        }
        .frame(width: side, height: side)
    }
}

/// A blessing card with pictures of what it is said for.
private struct TableFace: View {
    let card: TableCard

    var body: some View {
        VStack(spacing: 2) {
            if !card.pictures.isEmpty {
                HStack(spacing: 4) { ForEach(card.pictures, id: \.self) { art($0).frame(maxWidth: 46) } }
            } else if card == .nothing {
                PlateArt().aspectRatio(1, contentMode: .fit).overlay {
                    GeometryReader { area in
                        Path { path in
                            path.move(to: CGPoint(x: area.size.width * 0.15, y: area.size.height * 0.85))
                            path.addLine(to: CGPoint(x: area.size.width * 0.85, y: area.size.height * 0.15))
                        }
                        .stroke(Color(hex: "C0392B"), style: StrokeStyle(lineWidth: area.size.width * 0.09, lineCap: .round))
                    }
                }
            }
            label(card.rawValue, 17).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).staysOnCard()
        }
    }
}

private struct TableMealBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TableMeal
    let total: Int
    /// The part of the way of a bite to the mouth.
    @State private var flight: CGFloat = 0
    @State private var missed: TableCard?
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var booklet = CGRect.zero

    private var next: TableCard? { s.hint && !s.solved && round.eating == nil ? round.right.first { !round.placed.contains($0) } : nil }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in scene(area.size) }
                .background(LinearGradient(colors: [Color(hex: "FFF3D9"), Color(hex: "F6DDB4")], startPoint: .top, endPoint: .bottom)).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 82, narrow: 3, space: "table", name: { $0.rawValue }, shown: { !round.placed.contains($0) }, lit: { next == $0 }, shake: { missed == $0 ? shake : 0 },
                           hover: { point in over = point.map(booklet.contains) ?? false }, drop: { card, point in if booklet.contains(point) { give(card) } }, tap: give) { TableFace(card: $0) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "table")
        .onAppear {
            s.begin(total: total, question: TableMeal.question, source: round.source, hint: true)
            s.onNumber = { if round.cards.indices.contains($0) { give(round.cards[$0]) } }
        }
        .task { await eat() }
    }

    /// The boy eats by himself, one bite after another.
    private func eat() async {
        guard await wait(700) else { return }
        while !s.solved, let now = round.eating {
            withAnimation(.easeInOut(duration: 0.38)) { flight = 1 }
            guard await wait(380) else { return }
            round.bite()
            guard await wait(260) else { return }
            withAnimation(.easeInOut(duration: 0.3)) { flight = 0 }
            guard await wait(round.parts[now].slow ? 1200 : 420) else { return }
        }
    }

    private func wait(_ time: Int) async -> Bool {
        do { try await Task.sleep(for: .milliseconds(time)) } catch { return false }
        return true
    }

    private func give(_ card: TableCard) {
        guard !s.solved else { return }
        s.dismissHint()
        let why = round.reason(card), result = round.put(card)
        if result == false {
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? TableMeal.done : nil, missName: result ? nil : why)
        } else {
            s.reader.preview(card.rawValue)
        }
    }

    private func scene(_ size: CGSize) -> some View {
        let table = size.height * (round.measured ? 0.46 : 0.52), boy = max(1, min(table * 1.5, size.width * 0.8)), half = boy * 240 / 420 / 2, middle = half + 6
        let count = CGFloat(round.parts.count), each = min(size.width / count, 230), start = (size.width - each * count) / 2
        let extra: CGFloat = 34 + (round.measured ? 34 : 0) + (round.timed ? 32 : 0), side = max(1, min(each - 12, size.height - table - extra - 6))
        let mouth = CGPoint(x: middle, y: table - boy * 0.3), now = s.solved ? nil : round.eating
        return ZStack(alignment: .topLeading) {
            art("kid_boy").frame(width: half * 2, height: boy).offset(x: middle - half, y: table - boy * 0.62)
            Color(hex: "C98F5A").frame(height: max(0, size.height - table)).overlay(alignment: .top) { Color(hex: "E0AC78").frame(height: 9) }.offset(y: table)
            pages(size.width, table, middle * 2)
            ForEach(round.parts.indices, id: \.self) { i in
                // The first food is on the right.
                let x = start + each * (count - 1 - CGFloat(i))
                dish(i, side, now == i ? flight : 0, CGSize(width: mouth.x - x - each / 2, height: mouth.y - table - 4 - side / 2))
                    .padding(.horizontal, 6).frame(width: each, height: max(1, size.height - table - 4), alignment: .top).offset(x: x, y: table + 4).zIndex(now == i ? 1 : 0)
            }
        }
        .frame(width: size.width, height: size.height, alignment: .topLeading)
    }

    private func dish(_ i: Int, _ side: CGFloat, _ away: CGFloat, _ mouth: CGSize) -> some View {
        let part = round.parts[i], bites = s.solved ? part.bites : round.eaten[i], name = part.food.rawValue
        return Button { s.reader.preview(name) } label: {
            VStack(spacing: 0) {
                TableDish(food: part.food, bites: bites, side: side, away: away, mouth: mouth)
                label(name, 18, .white).lineLimit(1).minimumScaleFactor(0.6)
                if round.measured { TableGauge(part: part, bites: bites) }
                if round.timed { TableTimes(part: part, bites: bites) }
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) })).accessibilityLabel(name).accessibilityIdentifier("food-\(i)")
    }

    /// The booklet of blessings on the wall. All the parts of one blessing are on one green page.
    private func pages(_ wide: CGFloat, _ high: CGFloat, _ start: CGFloat) -> some View {
        let width = max(1, min(wide - start - 14, 380)), cards = s.solved ? round.right : TableCard.allCases.filter(round.placed.contains)
        let groups = [cards.filter(\.threefold), cards.filter { !$0.threefold }].filter { !$0.isEmpty }
        return Button { s.reader.preview(TableMeal.last) } label: {
            VStack(spacing: 5) {
                label(TableMeal.last, 18, Color(hex: "2F4F8A")).lineLimit(1)
                ForEach(groups, id: \.self) { page in
                    VStack(spacing: 0) { ForEach(page, id: \.self) { label($0.rawValue, 18, .white).lineLimit(1).minimumScaleFactor(0.6) } }
                        .padding(.horizontal, 4).padding(.vertical, 3).frame(maxWidth: .infinity).background(Color(hex: "3FA35B"), in: RoundedRectangle(cornerRadius: 10))
                }
                if !s.solved {
                    label("?", 20, Color(hex: "B39F6C")).frame(maxWidth: .infinity, maxHeight: 54)
                        .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(Color(hex: "CDBB8E"), lineWidth: 2))
                }
            }
            .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top).background(Color(hex: "FFFAEB"), in: RoundedRectangle(cornerRadius: 13))
            .padding(6).background(Color(hex: over || next != nil ? "FFC23C" : "2F4F8A"), in: RoundedRectangle(cornerRadius: 18))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(TableMeal.last) })).frame(width: width, height: max(1, high - 20)).modifier(Placed(space: "table") { booklet = $0 })
        .offset(x: start + (wide - start - width) / 2, y: 10).accessibilityLabel(TableMeal.last).accessibilityIdentifier("booklet")
    }
}

private struct TableMeasuresBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TableMeasures
    let total: Int
    @State private var picked: TableCard?
    @State private var over: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var waiting: Int? { s.hint && !s.solved ? round.foods.indices.first { !round.done($0) } : nil }
    private var next: TableCard? { waiting.flatMap { i in round.foods[i].measures(round.level).first { !round.placed[i].contains($0) } } }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in plates(CGSize(width: max(1, area.size.width - 16), height: max(1, area.size.height - 16))).frame(width: area.size.width, height: area.size.height) }
                .background(Color(hex: "C98F5A"), in: RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 58, words: true, endless: true, space: "measures", name: { $0.rawValue }, shown: { _ in true }, lit: { picked == $0 || next == $0 }, shake: { _ in 0 },
                           hover: { point in over = point.flatMap(under) }, drop: { card, point in if let i = under(point) { give(card, i) } }, tap: { card in
                    s.dismissHint()
                    picked = picked == card ? nil : card
                    s.reader.preview(card.rawValue)
                }) { label($0.rawValue, 17).lineLimit(1).minimumScaleFactor(0.7) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "measures")
        .onAppear { s.begin(total: total, question: TableMeasures.question, source: "הניחו ליד כל מאכל ומשקה את שם השיעור", hint: true) }
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ card: TableCard, _ i: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(card, on: i)
        if result == false {
            missed = i
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? TableMeasures.done : nil, missName: result ? nil : round.reason(i))
        } else {
            s.reader.preview(card.rawValue)
        }
    }

    private func plates(_ size: CGSize) -> some View {
        let count = round.foods.count, columns = size.width > 604 || count == 2 ? count : 2
        let rows = stride(from: 0, to: count, by: columns).map { Array($0..<min($0 + columns, count)) }
        let width = max(1, min((size.width - 8 * CGFloat(columns - 1)) / CGFloat(columns), 270))
        let height = max(1, min((size.height - 8 * CGFloat(rows.count - 1)) / CGFloat(rows.count), width * 1.4))
        return VStack(spacing: 8) {
            ForEach(rows, id: \.self) { row in
                HStack(spacing: 8) { ForEach(row.reversed(), id: \.self) { plate($0, width, height) } }
            }
        }
    }

    private func plate(_ i: Int, _ width: CGFloat, _ height: CGFloat) -> some View {
        let food = round.foods[i], full = s.solved || round.done(i), shape = RoundedRectangle(cornerRadius: 18), lit = over == i || waiting == i
        return Button { if let picked { give(picked, i) } else { s.reader.preview(food.rawValue) } } label: {
            VStack(spacing: 4) {
                GeometryReader { area in
                    TableDish(food: food, bites: 0, side: max(1, min(area.size.width, area.size.height))).frame(width: area.size.width, height: area.size.height)
                }
                label(food.rawValue, 18).lineLimit(1).minimumScaleFactor(0.7)
                ForEach(s.solved ? food.measures(round.level) : round.placed[i], id: \.self) { card in
                    label(card.rawValue, 17, .white).lineLimit(1).minimumScaleFactor(0.7).padding(.vertical, 2).frame(maxWidth: .infinity)
                        .background(Color(hex: "3FA35B"), in: RoundedRectangle(cornerRadius: 8))
                }
            }
            .padding(8).frame(width: width, height: height).background(Color(hex: full ? "E6F5E4" : "FFF8E8"), in: shape)
            .overlay(shape.strokeBorder(Color(hex: full ? "3FA35B" : lit ? "E79D13" : "E3CFA4"), lineWidth: lit || full ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(food.rawValue) })).modifier(Placed(space: "measures") { frames[i] = $0 })
        .modifier(Shake(amount: missed == i ? shake : 0)).accessibilityLabel(food.rawValue).accessibilityIdentifier("plate-\(i)")
    }
}

/// How much was eaten, against the measure. It fills from the right.
private struct TableGauge: View {
    let part: TablePart
    let bites: Int

    var body: some View {
        let mark: CGFloat = 0.62, much = (part.little ? 0.36 : 0.3) * CGFloat(bites)
        GeometryReader { area in
            let w = area.size.width
            ZStack(alignment: .topLeading) {
                label((part.food.drink ? TableCard.quarter : .olive).rawValue, 14).fixedSize().position(x: w * (1 - mark), y: 8)
                Capsule().fill(Color(hex: "E3DCCB")).frame(width: w, height: 12).offset(y: 19)
                Capsule().fill(Color(hex: much < mark ? "E79D13" : "3FA35B")).frame(width: w * much, height: 12).offset(x: w * (1 - much), y: 19)
                Rectangle().fill(Color.ink).frame(width: 3, height: 17).offset(x: w * (1 - mark) - 1.5, y: 16)
            }
        }
        .frame(height: 34).animation(.linear(duration: 0.4), value: bites).accessibilityElement().accessibilityLabel(much < mark ? "פחות מהשיעור" : "שיעור שלם")
    }
}

/// When every bite was taken. The green part is the time of the measure, and it starts on the right.
private struct TableTimes: View {
    let part: TablePart
    let bites: Int

    var body: some View {
        VStack(alignment: .trailing, spacing: 0) {
            label((part.food.drink ? TableCard.quarterTime : .oliveTime).rawValue, 14).lineLimit(1).minimumScaleFactor(0.7)
            Canvas { ctx, size in
                let w = size.width, y = size.height / 2
                ctx.fill(Path(roundedRect: CGRect(x: 0, y: y - 1.5, width: w, height: 3), cornerRadius: 1.5), with: .color(Color(hex: "C9BFA8")))
                ctx.fill(Path(roundedRect: CGRect(x: w * 0.64, y: y - 7, width: w * 0.36, height: 14), cornerRadius: 5), with: .color(Color(hex: "B9E2B4")))
                let times: [CGFloat] = part.slow ? [0.04, 0.52, 0.94] : [0.04, 0.16, 0.28]
                for time in times.prefix(bites) {
                    ctx.fill(Path(ellipseIn: CGRect(x: w * (1 - time) - 5, y: y - 5, width: 10, height: 10)), with: .color(Color(hex: "B5542E")))
                }
            }
            .frame(height: 15)
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
    }
}

private struct PlateArt: View {
    var body: some View {
        GeometryReader { area in
            let side = min(area.size.width, area.size.height)
            ZStack {
                Circle().fill(.black.opacity(0.2)).offset(y: side * 0.025)
                Circle().fill(Color(hex: "FDFDFB"))
                Circle().strokeBorder(Color(hex: "D5E3EC"), lineWidth: side * 0.025)
                Circle().stroke(Color(hex: "E9F0F4"), lineWidth: side * 0.015).padding(side * 0.17)
            }
            .frame(width: side, height: side).frame(width: area.size.width, height: area.size.height)
        }
    }
}

private struct DrinkGlass: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.addLines(([(0.24, 0.06), (0.76, 0.06), (0.68, 0.94), (0.32, 0.94)] as [(CGFloat, CGFloat)]).map { CGPoint(x: rect.width * $0.0, y: rect.height * $0.1) })
        path.closeSubpath()
        return path
    }
}

/// Every bite takes three round pieces out of the top.
private struct Bitten: Shape {
    let bites: Int

    func path(in rect: CGRect) -> Path {
        var path = Path()
        let r = rect.width * 0.17
        for bite in 0..<bites {
            for k in 0..<3 {
                let x = rect.width * (0.12 + 0.38 * CGFloat(k)), y = rect.height * (0.08 + 0.34 * CGFloat(bite) + (k == 1 ? 0.05 : 0))
                path.addEllipse(in: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2))
            }
        }
        if bites > 1 { path.addRect(CGRect(x: 0, y: 0, width: rect.width, height: rect.height * 0.34)) }
        return path
    }
}
