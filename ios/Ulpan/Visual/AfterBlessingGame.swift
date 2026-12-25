import SwiftUI

/// What the player puts next to a plate: a blessing, or the name of a measure or of its time. Volumes are never named. Keep in sync with Compose.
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

    static let threefold: [TableCard] = [.michya, .gefen, .etz]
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

    /// A fruit that "על העץ" also covers after a fruit of the seven species.
    var tree: Bool { [.apple, .pear, .orange].contains(self) }
}

/// Somebody's plate. `little` stops before the measure, and `slow` spreads the bites over a longer time than its measure allows.
/// In a `meal` everything is eaten together with bread. `names` asks for the names of the measures and not for the blessing.
struct TablePlate {
    static let inMeal = "סעודת לחם", lessSolid = "פחות מכזית", lessLiquid = "פחות מרביעית", tooSlow = "עבר יותר מדי זמן"
    static let mealCovers = "ברכת המזון פוטרת הכול", treeCovers = "על העץ כולל כל פרי עץ", thisIsFood = "זה מאכל", thisIsDrink = "זה משקה"

    let foods: [TableFood]
    var little = false, slow = false, meal = false, names = false

    var drink: Bool { foods[0].liquid != nil }
    var bites: Int { names ? 0 : little ? 1 : 3 }
    var label: String { meal ? Self.inMeal : foods.map(\.rawValue).joined(separator: " + ") }
    var reading: Reading { meal ? say(Self.inMeal) : foods.dropFirst().reduce(say(foods[0].rawValue)) { $0 + say($1.rawValue) } }

    /// All that belongs here, in the order of the cards. One blessing of the three kinds joins its parts.
    func answer(_ level: Level) -> [TableCard] {
        if names {
            let measure: TableCard = drink ? .quarter : .olive
            return level == .teen ? [measure, drink ? .quarterTime : .oliveTime] : [measure]
        }
        if little || slow { return [.nothing] }
        if meal { return [.hamazon] }
        let tree = foods.contains { $0.card == .etz }
        let cards = foods.filter { !(tree && $0.tree) }.map { level == .little && TableCard.threefold.contains($0.card) ? TableCard.meein : $0.card }
        return TableCard.allCases.filter(cards.contains)
    }

    /// Why `card` does not belong here, after `placed` were already put.
    func reason(_ level: Level, _ card: TableCard, placed: [TableCard]) -> Reading {
        if names { return say(drink ? Self.thisIsDrink : Self.thisIsFood) }
        if little { return say(drink ? Self.lessLiquid : Self.lessSolid) }
        if slow { return say(Self.tooSlow) }
        if meal { return say(Self.mealCovers) }
        if card == .nefashot, foods.contains(where: { $0.card == .etz }), foods.contains(where: { $0.tree }) {
            return say(Self.treeCovers)
        }
        return say((foods.first { level == .little || !placed.contains($0.card) } ?? foods[0]).reason)
    }
}

/// A table after a meal. The player eats what is on the plates, and then puts the right last blessing next to each.
struct BlessingTable {
    static let question = "אוכלים, ואז מברכים", namesQuestion = "מה השיעור?", eatFirst = "קודם אוכלים"
    static let allBlessed = "ברכנו על הכול!", allNamed = "אלה השיעורים!"

    let level: Level
    let plates: [TablePlate]
    let cards: [TableCard]
    private(set) var eaten: [Int]
    private(set) var placed: [[TableCard]]

    init(_ level: Level, _ plates: [TablePlate], _ cards: [TableCard]) {
        self.level = level
        self.plates = plates
        self.cards = cards
        eaten = plates.map { _ in 0 }
        placed = plates.map { _ in [] }
    }

    var names: Bool { plates[0].names }
    /// The gauge shows when some plates have less than the measure, and the time when some were eaten slowly.
    var timed: Bool { plates.contains { $0.slow } }
    var measured: Bool { timed || plates.contains { $0.little } }
    var source: String {
        names ? "הניחו ליד כל צלחת וכוס את שם השיעור" : timed ? "אכלו הכול, ובדקו את השיעור ואת הזמן"
            : measured ? "אכלו הכול, ובדקו אם הגיעו לשיעור" : "אכלו שיעור שלם, ואז הניחו ברכה ליד הצלחת"
    }
    var key: String { plates.map { "\($0.foods.map(\.rawValue))\($0.little)\($0.slow)" }.sorted().joined(separator: ",") }

    func finished(_ plate: Int) -> Bool { eaten[plate] >= plates[plate].bites }
    func done(_ plate: Int) -> Bool { Set(placed[plate]) == Set(plates[plate].answer(level)) }

    mutating func eat(_ plate: Int) { if !finished(plate) { eaten[plate] += 1 } }

    /// Returns nil also when the plate still has something to eat.
    mutating func put(_ card: TableCard, on plate: Int) -> Bool? {
        guard finished(plate), !done(plate), !placed[plate].contains(card) else { return nil }
        guard plates[plate].answer(level).contains(card) else { return false }
        placed[plate].append(card)
        return plates.indices.allSatisfy(done) ? true : nil
    }

    static func deal(_ level: Level) -> [BlessingTable] {
        func pick(_ cards: [TableCard]) -> [TableFood] {
            var used = [TableFood]()
            for card in cards { used.append(TableFood.allCases.filter { $0.card == card && $0 != .rice && !used.contains($0) }.randomElement()!) }
            return used
        }
        func whole(_ foods: [TableFood]) -> [TablePlate] { foods.map { TablePlate(foods: [$0]) } }
        func table(_ plates: [TablePlate], _ cards: [TableCard]) -> BlessingTable { BlessingTable(level, plates.shuffled(), cards) }
        let three = TableCard.threefold, all = [.hamazon] + three + [.nefashot]
        switch level {
        case .baby, .little:
            let cards: [TableCard] = [.hamazon, .meein, .nefashot], kinds = three.shuffled()
            return [table(whole(pick([.hamazon, .nefashot])), cards), table(whole(pick([.hamazon, kinds[0], .nefashot])), cards),
                    table(whole(pick([kinds[1], kinds[2], .nefashot, Bool.random() ? .hamazon : .nefashot])), cards)]
        case .big:
            let fruit: TableFood = [.apple, .pear, .orange, .banana].randomElement()!
            let solid = Array(pick([.hamazon, .etz, .nefashot]).filter { $0.liquid == nil }.shuffled().prefix(2))
            let drinks = [TableFood.water, .milk, .juice].shuffled().prefix(4 - solid.count)
            let less = [TableFood.bread, .pita, .cake, .apple, .cucumber, .pear, .water, .milk, .juice].shuffled(), rest = less.dropFirst()
            return [
                table(whole(pick([.etz, [.michya, .gefen, .hamazon].randomElement()!, .etz]) + [fruit]), all),
                table((solid + drinks).map { TablePlate(foods: [$0], names: true) }, [.olive, .quarter]),
                table([TablePlate(foods: [less[0]], little: true)] + whole(pick([.gefen, .etz])), all + [.nothing]),
                table([TablePlate(foods: [rest.first { $0.liquid == nil }!], little: true), TablePlate(foods: [rest.first { $0.liquid != nil }!], little: true)]
                    + whole(pick([.michya, .hamazon])), all + [.nothing]),
            ]
        case .teen:
            let slow = [TableFood.apple, .cucumber, .cake, .water, .milk].shuffled()
            let together = [
                TablePlate(foods: [.bread, [.apple, .egg, .cucumber].randomElement()!], meal: true), TablePlate(foods: [.dates, .cucumber]),
                TablePlate(foods: [.cake, .juice]), TablePlate(foods: [.cake, .egg]), TablePlate(foods: [.figs, .olives]), TablePlate(foods: [.cookie, .grapes]),
            ].shuffled()
            let covered = TablePlate(foods: [[.dates, .figs, .grapes].randomElement()!, [.apple, .pear, .orange].randomElement()!])
            return [
                table([TablePlate(foods: pick([.etz]), names: true), TablePlate(foods: [.water], names: true)], [.olive, .quarter, .oliveTime, .quarterTime]),
                table([TablePlate(foods: [slow[0]], slow: true)] + whole([slow[1], .rice]), all + [.nothing]),
                table(Array(together.prefix(2)) + [covered], all + [.nothing]),
                table([TablePlate(foods: [slow[2]], slow: true), TablePlate(foods: [slow[3]], little: true)] + whole(pick([.etz, .hamazon])), all + [.nothing]),
                table(Array(together[2..<5]), all + [.nothing]),
            ]
        }
    }
}

struct AfterBlessingGame: View {
    @ObservedObject var s: GameSession
    @State private var tables = [BlessingTable]()

    var body: some View {
        ZStack {
            if tables.indices.contains(s.stage) { TableBoard(s: s, round: tables[s.stage], total: tables.count).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if tables.isEmpty {
                tables = DealHistory.dealFresh(key: "AFTER_BLESSING:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    BlessingTable.deal(s.level)
                }
            }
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

// Dragging needs left to right, so the board puts its rows in the Hebrew order by itself.
private struct TableBoard: View {
    @ObservedObject var s: GameSession
    @State var round: BlessingTable
    let total: Int
    @State private var picked: TableCard?
    @State private var held: TableCard?
    @State private var over: Int?
    @State private var missed: Int?
    @State private var drag = CGSize.zero
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var nextPlate: Int? { s.hint && !s.solved ? round.plates.indices.first { !round.done($0) } : nil }
    private var nextCard: TableCard? {
        guard let plate = nextPlate, round.finished(plate) else { return nil }
        return round.plates[plate].answer(round.level).first { !round.placed[plate].contains($0) }
    }

    var body: some View {
        GeometryReader { area in
            let wide = area.size.width > 620
            VStack(spacing: 10) {
                GeometryReader { space in
                    plates(CGSize(width: max(1, space.size.width - 16), height: max(1, space.size.height - 16)), wide).frame(width: space.size.width, height: space.size.height)
                }
                .background(Color(hex: "C98F5A"), in: RoundedRectangle(cornerRadius: 24))
                if !s.solved { hand(area.size.width, wide).zIndex(1) }
            }
        }
        .coordinateSpace(name: "table")
        .onAppear {
            s.begin(total: total, question: round.names ? BlessingTable.namesQuestion : BlessingTable.question, source: round.source, hint: true)
            s.onNumber = { if round.cards.indices.contains($0) { pick(round.cards[$0]) } }
        }
    }

    private func pick(_ card: TableCard) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == card ? nil : card
        s.reader.preview(card.rawValue)
    }

    private func give(_ card: TableCard, _ plate: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        guard round.finished(plate) else { return s.reader.preview(BlessingTable.eatFirst) }
        let before = round.placed[plate], result = round.put(card, on: plate)
        if result == false {
            missed = plate
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? (round.names ? BlessingTable.allNamed : BlessingTable.allBlessed) : nil,
                     missName: result ? nil : round.plates[plate].reason(round.level, card, placed: before).text)
        } else {
            s.reader.preview(card.rawValue)
        }
    }

    private func plates(_ size: CGSize, _ wide: Bool) -> some View {
        let count = round.plates.count, columns = wide || count == 2 ? count : 2
        let rows = stride(from: 0, to: count, by: columns).map { Array($0..<min($0 + columns, count)) }
        let width = max(1, min((size.width - 8 * CGFloat(columns - 1)) / CGFloat(columns), 270))
        let height = max(1, min((size.height - 8 * CGFloat(rows.count - 1)) / CGFloat(rows.count), width * 1.8))
        return VStack(spacing: 8) {
            ForEach(rows, id: \.self) { row in
                HStack(spacing: 8) { ForEach(row.reversed(), id: \.self) { plate($0, width, height) } }
            }
        }
    }

    private func plate(_ i: Int, _ width: CGFloat, _ height: CGFloat) -> some View {
        let plate = round.plates[i], full = s.solved || round.done(i), bites = s.solved ? plate.bites : round.eaten[i], shape = RoundedRectangle(cornerRadius: 18)
        let lit = over == i || nextPlate == i || (picked != nil && !full && round.finished(i))
        return Button {
            if let picked { return give(picked, i) }
            if !s.solved {
                s.dismissHint()
                withAnimation(.easeOut(duration: 0.4)) { round.eat(i) }
            }
            s.reader.preview(plate.reading)
        } label: {
            VStack(spacing: 4) {
                dishes(plate, bites).frame(maxWidth: .infinity, maxHeight: .infinity)
                label(plate.label, 18).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center)
                if round.measured { gauge(plate, bites) }
                if round.timed { times(plate, bites) }
                ForEach(s.solved ? plate.answer(round.level) : round.placed[i], id: \.self) { card in
                    label(card.rawValue, 17, .white).lineLimit(1).minimumScaleFactor(0.7).padding(.vertical, 2).frame(maxWidth: .infinity)
                        .background(Color(hex: "3FA35B"), in: RoundedRectangle(cornerRadius: 8))
                }
            }
            .padding(8).frame(width: width, height: height).background(Color(hex: full ? "E6F5E4" : "FFF8E8"), in: shape)
            .overlay(shape.strokeBorder(Color(hex: full ? "3FA35B" : lit ? "E79D13" : "E3CFA4"), lineWidth: lit || full ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(plate.reading) })).modifier(Shake(amount: missed == i ? shake : 0))
        .background(GeometryReader { area in
            Color.clear.onAppear { frames[i] = area.frame(in: .named("table")) }
                .onChange(of: area.frame(in: .named("table"))) { _, frame in frames[i] = frame }
        })
        .accessibilityLabel(plate.label).accessibilityIdentifier("plate-\(i)")
    }

    private func dishes(_ plate: TablePlate, _ bites: Int) -> some View {
        GeometryReader { area in
            let one = plate.foods.count == 1, side = max(1, min(area.size.height, area.size.width / (one ? 1 : 1.75)))
            ZStack {
                ForEach(Array(plate.foods.enumerated()), id: \.offset) { i, food in
                    dish(food, bites, side - 4).offset(x: one ? 0 : (area.size.width - side) / 2 * (i == 0 ? 1 : -1))
                }
            }
            .frame(width: area.size.width, height: area.size.height)
        }
    }

    @ViewBuilder private func dish(_ food: TableFood, _ bites: Int, _ side: CGFloat) -> some View {
        if let liquid = food.liquid {
            ZStack {
                DrinkGlass().fill(Color(hex: "EAF4F9"))
                Color(hex: liquid).frame(height: side).offset(y: side * (0.9 - 0.72 * (1 - CGFloat(bites) / 3))).opacity(bites < 3 ? 1 : 0).clipShape(DrinkGlass())
                DrinkGlass().stroke(Color(hex: "9DB6C4"), style: StrokeStyle(lineWidth: side * 0.025, lineJoin: .round))
            }
            .frame(width: side, height: side)
        } else {
            ZStack {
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
                }
            }
            .frame(width: side, height: side)
        }
    }

    /// How much was eaten, against the measure. It fills from the right.
    private func gauge(_ plate: TablePlate, _ bites: Int) -> some View {
        let mark: CGFloat = 0.62, part = (plate.little ? 0.36 : 0.3) * CGFloat(bites)
        return GeometryReader { area in
            let w = area.size.width
            ZStack(alignment: .topLeading) {
                label((plate.drink ? TableCard.quarter : .olive).rawValue, 14).fixedSize().position(x: w * (1 - mark), y: 8)
                Capsule().fill(Color(hex: "E3DCCB")).frame(width: w, height: 12).offset(y: 19)
                Capsule().fill(Color(hex: part < mark ? "E79D13" : "3FA35B")).frame(width: w * part, height: 12).offset(x: w * (1 - part), y: 19)
                Rectangle().fill(Color.ink).frame(width: 3, height: 17).offset(x: w * (1 - mark) - 1.5, y: 16)
            }
        }
        .frame(height: 34).accessibilityElement().accessibilityLabel(part < mark ? "פחות מהשיעור" : "שיעור שלם")
    }

    /// When every bite was taken. The green part is the time of the measure, and it starts on the right.
    private func times(_ plate: TablePlate, _ bites: Int) -> some View {
        VStack(alignment: .trailing, spacing: 0) {
            label((plate.drink ? TableCard.quarterTime : .oliveTime).rawValue, 14).lineLimit(1).minimumScaleFactor(0.7)
            Canvas { ctx, size in
                let w = size.width, y = size.height / 2
                ctx.fill(Path(roundedRect: CGRect(x: 0, y: y - 1.5, width: w, height: 3), cornerRadius: 1.5), with: .color(Color(hex: "C9BFA8")))
                ctx.fill(Path(roundedRect: CGRect(x: w * 0.64, y: y - 7, width: w * 0.36, height: 14), cornerRadius: 5), with: .color(Color(hex: "B9E2B4")))
                for time in (plate.slow ? [0.04, 0.52, 0.94] : [0.04, 0.16, 0.28] as [CGFloat]).prefix(bites) {
                    ctx.fill(Path(ellipseIn: CGRect(x: w * (1 - time) - 5, y: y - 5, width: 10, height: 10)), with: .color(Color(hex: "B5542E")))
                }
            }
            .frame(height: 15)
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
    }

    private func hand(_ space: CGFloat, _ wide: Bool) -> some View {
        let count = round.cards.count, columns = wide ? count : count == 4 ? 2 : min(count, 3)
        let width = max(1, min((space - 8 * CGFloat(columns - 1)) / CGFloat(columns), 190)), height: CGFloat = round.names ? 58 : count <= 3 ? 96 : 82
        let rows = stride(from: 0, to: count, by: columns).map { Array(round.cards[$0..<min($0 + columns, count)]) }
        return VStack(spacing: 8) {
            ForEach(rows, id: \.self) { row in
                HStack(spacing: 8) { ForEach(row.reversed(), id: \.self) { booklet($0, width, height) } }.zIndex(row.contains { $0 == held } ? 1 : 0)
            }
        }
        .frame(maxWidth: .infinity)
    }

    /// A blessing card with pictures of what it is said for.
    private func booklet(_ card: TableCard, _ width: CGFloat, _ height: CGFloat) -> some View {
        let shape = RoundedRectangle(cornerRadius: 18), lit = picked == card || nextCard == card
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("table")).onChanged { move in
            if held != card { s.reader.preview(card.rawValue) }
            held = card
            drag = move.translation
            over = frames.first { $0.value.contains(move.location) }?.key
        }.onEnded { move in
            held = nil
            drag = .zero
            over = nil
            if let plate = frames.first(where: { $0.value.contains(move.location) })?.key { give(card, plate) }
        }
        return Button { pick(card) } label: {
            VStack(spacing: 2) {
                if !card.pictures.isEmpty {
                    HStack(spacing: 4) { ForEach(card.pictures.reversed(), id: \.self) { art($0).frame(maxWidth: 46) } }.carried(held == card, drag)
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
                    .carried(held == card, drag)
                }
                label(card.rawValue, 17).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center)
            }
            .padding(.horizontal, 4).padding(.vertical, 5).frame(width: width, height: height).background(.white, in: shape)
            .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(card.rawValue) }))
        .teaches("card", !s.solved, (0.5, 0.4), (0.5, -1.2)).carried(held == card && card.pictures.isEmpty && card != .nothing, drag).zIndex(held == card ? 1 : 0)
        .accessibilityLabel(card.rawValue).accessibilityIdentifier("card-\(card)")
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
