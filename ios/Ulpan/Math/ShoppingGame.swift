import SwiftUI

/// One round of the shopping game. Keep in sync with Compose.
enum ShoppingTask {
    case shop(ShopTrip), meals(MealPlan), receipt(ReceiptCheck)

    var key: String {
        switch self {
        case .shop(let trip): "\(trip.list.map { "\($0.product)\($0.amount)" })"
        case .meals(let plan): plan.foods.map { "\($0.product)\($0.last)" }.joined(separator: ",")
        case .receipt(let check): check.lines.map { "\($0.product)\($0.amount)" }.joined(separator: ",")
        }
    }

    static func deal(level: Level) -> [ShoppingTask] {
        func shop(_ list: [ShopNeed], _ packs: [ShopPack]) -> ShoppingTask {
            .shop(ShopTrip(list: list, packs: list.flatMap { need in packs.filter { $0.product == need.product }.shuffled() }))
        }
        func one(_ product: ShopProduct, _ amount: Int, _ packs: [ShopPack]) -> ShoppingTask { shop([ShopNeed(product: product, amount: amount)], packs) }
        func pack(_ product: ShopProduct, _ amount: Int, _ shekels: Int, _ deal: ShopDeal = .plain) -> ShopPack {
            ShopPack(product: product, amount: amount, price: shekels * 100, deal: deal)
        }
        // The bigger package is sometimes cheaper, and sometimes not.
        let pasta = [pack(.pasta, 500, 6), pack(.pasta, 1000, 11)]
        let juice = [pack(.juice, 1, 7), pack(.juice, 2, 15)]
        let yogurt = [pack(.yogurt, 1, 4), pack(.yogurt, 4, 14)]
        let rice = [pack(.rice, 500, 5), pack(.rice, 1000, 8), pack(.rice, 2000, 18)]
        let almonds = [pack(.almonds, 250, 10), pack(.almonds, 400, 18), pack(.almonds, 500, 21)]
        guard level == .teen else {
            return [
                Bool.random() ? one(.pasta, [1000, 1500, 2000].randomElement()!, pasta) : one(.yogurt, Int.random(in: 4...6), yogurt),
                one(.juice, [2, 4].randomElement()!, juice),
                .meals(.deal(days: 4, extra: 0)),
                shop([ShopNeed(product: .rice, amount: [1000, 1500, 2000].randomElement()!), ShopNeed(product: .soap, amount: 2)],
                     Array(rice.prefix(2)) + [pack(.soap, 1, 9), pack(.soap, 1, 6)]),
                .receipt(.deal(size: 4, mistakes: 1)),
            ]
        }
        let deals = [
            one(.socks, 3, [pack(.socks, 1, 20, .oneFree), pack(.socks, 1, 12)]),
            one(.soap, 2, [pack(.soap, 1, 12, .half), pack(.soap, 1, 12, .percent(30))]),
            one(.snack, 2, [pack(.snack, 1, 13, .pair(2400)), pack(.snack, 1, 11)]),
            one(.notebook, 2, [pack(.notebook, 1, 20, .percent(25)), pack(.notebook, 1, 20, .off(400)), pack(.notebook, 1, 22, .half)]),
        ].shuffled()
        let first = Bool.random() ? one(.almonds, [750, 1000].randomElement()!, almonds) : one(.rice, 3000, rice)
        let last = Bool.random()
            ? shop([ShopNeed(product: .juice, amount: 3), ShopNeed(product: .soap, amount: 2)], juice + [pack(.soap, 1, 8, .half), pack(.soap, 1, 7)])
            : shop([ShopNeed(product: .yogurt, amount: 6), ShopNeed(product: .snack, amount: 3)], yogurt + [pack(.snack, 1, 8, .oneFree), pack(.snack, 1, 6)])
        return [first, deals[0], .meals(.deal(days: 5, extra: 1)), deals[1], .receipt(.deal(size: 5, mistakes: 2)), last]
    }
}

struct ShoppingGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [ShoppingTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "SMART_SHOPPING:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    ShoppingTask.deal(level: s.level)
                }
            }
        }
    }

    @ViewBuilder private func board(_ task: ShoppingTask) -> some View {
        switch task {
        // Dragging needs left to right, so these boards put their rows in the Hebrew order by themselves.
        case .shop(let trip): ShopBoard(s: s, round: trip, total: rounds.count).environment(\.layoutDirection, .leftToRight)
        case .meals(let plan): MealBoard(s: s, round: plan, total: rounds.count).environment(\.layoutDirection, .leftToRight)
        case .receipt(let check): ReceiptBoard(s: s, round: check, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.perek(size, .heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

// MARK: - What is sold

enum ShopMeasure { case grams, liters, units }

enum ShopProduct: String, CaseIterable {
    case pasta = "פסטה", rice = "אורז", almonds = "שקדים", juice = "מיץ", yogurt = "יוגורט", socks = "גרביים", soap = "סבון", notebook = "מחברת"
    case snack = "חטיף", bread = "לחם", milk = "חלב", corn = "תירס", strawberry = "תות", grapes = "ענבים", apple = "תפוח", pencil = "עיפרון"

    var picture: String {
        switch self {
        case .juice: "juice_bottle"
        case .yogurt: "yogurt_cup"
        case .milk: "milk_carton"
        default: "\(self)"
        }
    }

    var measure: ShopMeasure {
        switch self {
        case .pasta, .rice, .almonds: .grams
        case .juice: .liters
        default: .units
        }
    }
}

/// An offer on one package. The values are the price of a pair, the percents and the agorot that go down.
enum ShopDeal: Equatable {
    case plain, oneFree, half, pair(Int), percent(Int), off(Int)

    static let halfPrice = "השני בחצי מחיר"

    /// The price of `count` packages that cost `price` each.
    func cost(_ price: Int, _ count: Int) -> Int {
        switch self {
        case .plain: price * count
        case .oneFree: price * ((count + 1) / 2)
        case .half: price * count - count / 2 * price / 2
        case .pair(let value): count / 2 * value + count % 2 * price
        case .percent(let value): price * count * (100 - value) / 100
        case .off(let value): (price - value) * count
        }
    }

    var reading: Reading? {
        func shekels(_ agorot: Int) -> String { maleCount(agorot / 100, one: "ʃˈekel", many: "ʃkalˈim") }
        switch self {
        case .plain: return nil
        case .oneFree: return Reading("1+1", "ʔeχˈad,plˈus,ʔeχˈad")
        case .half: return say(Self.halfPrice)
        case .pair(let value): return Reading("2\u{a0}ב־\(Money.text(value))", "ʃnˈajim,be" + shekels(value))
        case .percent(let value):
            let spoken = [20: "ʔesʁˈim", 25: "ʔesʁˈim,veχamiʃˈa", 30: "ʃloʃˈim"][value] ?? ""
            return Reading("\(value)%\u{a0}הנחה", spoken + ",ʔaχuzˈej,hanaχˈa")
        case .off(let value): return Reading("\(Money.text(value))\u{a0}הנחה", shekels(value) + ",hanaχˈa")
        }
    }
}

/// One package on the shelf, with its amount and its price tag.
struct ShopPack {
    let product: ShopProduct
    let amount, price: Int
    var deal = ShopDeal.plain

    var picture: String { product == .yogurt && amount == 4 ? "yogurt_four" : product.picture }
    var size: Reading? { product.measure == .units && amount == 1 ? nil : Self.reading(product.measure, amount) }

    var reading: Reading {
        var all = say(product.rawValue)
        for part in [size, Money.reading(price), deal.reading].compactMap({ $0 }) { all = all + part }
        return all
    }

    func cost(_ count: Int) -> Int { deal.cost(price, count) }

    /// The price of 100 grams, a liter or one unit when two are bought, for the tag that turns over at the end.
    var unitPrice: Int { cost(2) * (product.measure == .grams ? 100 : 1) / (amount * 2) }

    var unitText: String {
        switch product.measure {
        case .grams: "\(Money.text(unitPrice)) ל־100\u{a0}גרם"
        case .liters: "\(Money.text(unitPrice)) לליטר"
        case .units: "\(Money.text(unitPrice)) ליחידה"
        }
    }

    /// An amount of a product: grams, liters or units.
    static func reading(_ measure: ShopMeasure, _ n: Int) -> Reading {
        switch measure {
        case .grams:
            switch n {
            case 1000: return Reading("1\u{a0}ק״ג", "kˈilo,ʔeχˈad")
            case 1500: return Reading("1.5\u{a0}ק״ג", "kˈilo,vaχˈetsi")
            case 2000: return Reading("2\u{a0}ק״ג", "ʃnˈej,kˈilo")
            case 3000: return Reading("3\u{a0}ק״ג", "ʃloʃˈa,kˈilo")
            default: return Kitchen.grams(n)
            }
        case .liters: return Reading("\(n)\u{a0}ליטר", maleCount(n, one: "lˈiteʁ", many: "lˈiteʁ"))
        case .units: return Reading("\(n)\u{a0}יחידות", ["ʃtˈej", "ʃalˈoʃ", "ʔˈaʁba", "χamˈeʃ", "ʃˈeʃ"][n - 2] + ",jeχidˈot")
        }
    }
}

/// A line of the shopping list.
struct ShopNeed {
    let product: ShopProduct
    let amount: Int

    var reading: Reading { say(product.rawValue) + ShopPack.reading(product.measure, amount) }
}

// MARK: - The shelf and the cart

/// A shelf with real price tags, a shopping list and a budget that only the cheapest way keeps. The round ends by itself when everything on
/// the list is in the cart and the budget is kept. A full list that costs more is a miss, and the player takes things out of the cart.
struct ShopTrip {
    static let question = "קנו הכול בתקציב", budgetWord = "תקציב", payLess = "אפשר לשלם פחות", inBudget = "קנינו בתקציב!"
    static let room = 10

    let list: [ShopNeed]
    let packs: [ShopPack]
    /// The cheapest way, as a count for every pack.
    let best: [Int]
    /// The places of the packs in the cart, in the order of buying.
    private(set) var cart = [Int]()

    init(list: [ShopNeed], packs: [ShopPack]) {
        self.list = list
        self.packs = packs
        best = Self.cheapest(list, packs)
    }

    /// With the same price, fewer packs are better.
    static func cheapest(_ list: [ShopNeed], _ packs: [ShopPack]) -> [Int] {
        var best = [Int](repeating: 0, count: packs.count)
        for need in list {
            let places = packs.indices.filter { packs[$0].product == need.product }
            var price = Int.max, size = 0
            func fill(_ at: Int, _ left: Int, _ paid: Int, _ counts: [Int]) {
                if left <= 0 {
                    let all = counts.reduce(0, +)
                    if paid < price || (paid == price && all < size) {
                        price = paid
                        size = all
                        for (i, place) in places.enumerated() { best[place] = i < counts.count ? counts[i] : 0 }
                    }
                    return
                }
                guard at < places.count else { return }
                let pack = packs[places[at]]
                for count in 0...((left + pack.amount - 1) / pack.amount) {
                    fill(at + 1, left - count * pack.amount, paid + pack.cost(count), counts + [count])
                }
            }
            fill(0, need.amount, 0, [])
        }
        return best
    }

    var budget: Int { packs.indices.reduce(0) { $0 + packs[$1].cost(best[$1]) } }
    func count(_ pack: Int) -> Int { cart.filter { $0 == pack }.count }
    var sum: Int { packs.indices.reduce(0) { $0 + packs[$1].cost(count($1)) } }
    func bought(_ need: ShopNeed) -> Int { cart.reduce(0) { $0 + (packs[$1].product == need.product ? packs[$1].amount : 0) } }
    var full: Bool { list.allSatisfy { bought($0) >= $0.amount } }

    mutating func add(_ pack: Int) -> Bool? {
        guard packs.indices.contains(pack), cart.count < Self.room, !(full && sum <= budget) else { return nil }
        cart.append(pack)
        return full ? sum <= budget : nil
    }

    mutating func remove(_ place: Int) -> Bool? {
        guard cart.indices.contains(place) else { return nil }
        cart.remove(at: place)
        return full && sum <= budget ? true : nil
    }

    /// What the hint shows: a pack to add, or else a place in the cart to clear.
    var extra: Int? { cart.indices.last { count(cart[$0]) > best[cart[$0]] } }
    var nextPack: Int? { extra == nil ? packs.indices.first { count($0) < best[$0] } : nil }
}

private struct ShopBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ShopTrip
    let total: Int
    @State private var shake: CGFloat = 0
    @State private var held: Int?
    @State private var drag = CGSize.zero
    @State private var over = false
    @State private var cartFrame = CGRect.zero

    var body: some View {
        VStack(spacing: 8) {
            HStack(spacing: 10) {
                meter
                notes
            }
            GeometryReader { area in
                shelves(area.size).frame(width: area.size.width, height: area.size.height)
            }
            .zIndex(1)
            cart
        }
        .coordinateSpace(name: "shop")
        .onAppear {
            s.begin(total: total, question: ShopTrip.question, source: "משווים את המחיר לאותה כמות. תרגיל לימודי, לא ייעוץ צרכני", hint: true,
                    narration: [budgetReading])
            s.onNumber = { buy($0) }
        }
    }

    private var budgetReading: Reading { say(ShopTrip.budgetWord) + Money.reading(round.budget) }

    private func settle(_ result: Bool?) {
        guard let result else { return }
        if !result {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(result, completionName: result ? ShopTrip.inBudget : nil, missName: ShopTrip.payLess)
    }

    private func buy(_ pack: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let before = round.cart.count, result = round.add(pack)
        if result == nil && round.cart.count > before { s.reader.preview(round.packs[pack].reading) }
        settle(result)
    }

    private var notes: some View {
        VStack(alignment: .trailing, spacing: 0) {
            ForEach(Array(round.list.enumerated()), id: \.offset) { _, need in
                let done = round.bought(need) >= need.amount
                Button { s.reader.preview(need.reading) } label: {
                    label((done ? "✓ " : "") + need.reading.text, 19, done ? Color(hex: "2E8B45") : .ink).lineLimit(1).minimumScaleFactor(0.7)
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(need.reading) }))
            }
        }
        .padding(.horizontal, 12).padding(.vertical, 5).frame(maxWidth: .infinity, alignment: .trailing)
        .background(Color(hex: "FFF7D6"), in: RoundedRectangle(cornerRadius: 12))
        .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color(hex: "E4C768"), lineWidth: 2))
        .accessibilityElement(children: .contain).accessibilityIdentifier("list")
    }

    private var meter: some View {
        let sum = round.sum, budget = max(1, round.budget), over = sum > budget
        return Button { s.reader.preview(budgetReading) } label: {
            VStack(spacing: 2) {
                HStack {
                    label(sum > 0 ? Money.text(sum) : "", 20, Color(hex: over ? "C92F2F" : "2E8B45"))
                    Spacer(minLength: 4)
                    label(budgetReading.text, 18)
                }
                GeometryReader { area in
                    Color(hex: over ? "D9483B" : "55B06B").frame(width: area.size.width * min(1, CGFloat(sum) / CGFloat(budget)))
                        .frame(maxWidth: .infinity, alignment: .trailing)
                        .animation(.easeOut(duration: 0.3), value: sum)
                }
                .frame(height: 20).background(Color(hex: "E3E0D6")).clipShape(Capsule())
            }
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(budgetReading) })).accessibilityIdentifier("budget")
    }

    private func shelves(_ size: CGSize) -> some View {
        let groups = round.list.map { need in round.packs.indices.filter { round.packs[$0].product == need.product } }
        // On a wide screen two shelves stand side by side.
        let rows = size.width > 620 ? [groups] : groups.map { [$0] }
        let height = max(1, min((size.height - 8 * CGFloat(rows.count - 1)) / CGFloat(rows.count), 330))
        return VStack(spacing: 8) {
            ForEach(Array(rows.enumerated()), id: \.offset) { _, row in
                HStack(spacing: 12) {
                    ForEach(Array(row.reversed().enumerated()), id: \.offset) { _, shelf in
                        HStack(spacing: 8) { ForEach(shelf, id: \.self) { package($0, shelf) } }
                            .frame(maxWidth: .infinity).padding(.horizontal, 8).padding(.top, 8).padding(.bottom, 18)
                            .background(alignment: .bottom) { Capsule().fill(Color(hex: "8A5A33")).frame(height: 14) }
                            .background(Color(hex: "F3E3C6"), in: RoundedRectangle(cornerRadius: 14))
                            .zIndex(shelf.contains(held ?? -1) ? 1 : 0)
                    }
                }
                .frame(height: height).zIndex(row.joined().contains(held ?? -1) ? 1 : 0)
            }
        }
    }

    private func package(_ i: Int, _ shelf: [Int]) -> some View {
        let pack = round.packs[i], shape = RoundedRectangle(cornerRadius: 18)
        let largest = shelf.map { round.packs[$0].amount }.max() ?? 1
        let scale = pack.amount == largest || pack.product == .yogurt ? 1 : 0.72 + 0.28 * CGFloat(pack.amount) / CGFloat(largest)
        let lit = s.hint && !s.solved && round.nextPack == i, chosen = s.solved && round.best[i] > 0
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("shop")).onChanged { value in
            if held != i { s.reader.lift(pack.reading) }
            held = i
            drag = value.translation
            over = cartFrame.contains(value.location)
        }.onEnded { value in
            held = nil
            drag = .zero
            over = false
            if cartFrame.contains(value.location) { s.reader.drop { buy(i) } }
        }
        return Button { buy(i) } label: {
            VStack(spacing: 2) {
                if let deal = pack.deal.reading {
                    label(deal.text, 15, .white).lineLimit(1).minimumScaleFactor(0.6).padding(.horizontal, 7).padding(.vertical, 1)
                        .background(Color(hex: "E5432F"), in: RoundedRectangle(cornerRadius: 8))
                }
                GeometryReader { area in
                    art(pack.picture).frame(width: area.size.width * scale, height: area.size.height * scale, alignment: .bottom)
                        .frame(width: area.size.width, height: area.size.height, alignment: .bottom).carried(held == i, drag)
                }
                .zIndex(1)
                VStack(spacing: 0) {
                    label(Money.text(pack.price), 22)
                    if s.solved {
                        label(pack.unitText, 14, Color(hex: "1E6B36")).multilineTextAlignment(.center)
                    } else if let size = pack.size {
                        label(size.text, 14)
                    }
                }
                .padding(.vertical, 2).frame(maxWidth: .infinity).background(Color(hex: "FFE36B"), in: RoundedRectangle(cornerRadius: 8))
            }
            .padding(6).frame(maxWidth: 190, maxHeight: .infinity).background(.white, in: shape)
            .overlay(shape.strokeBorder(Color(hex: chosen ? "3FA35B" : lit ? "E79D13" : "DFD5BF"), lineWidth: chosen || lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(pack.reading) }))
        .teaches("card", !s.solved && i == 0, (0.5, 0.4), (0.5, 1.6)).zIndex(held == i ? 1 : 0).allowsHitTesting(!s.solved)
        .accessibilityLabel(pack.reading.text).accessibilityIdentifier("pack-\(i)")
    }

    private var cart: some View {
        GeometryReader { area in
            let side = min(66, (area.size.width - 24) / CGFloat(max(round.cart.count, 1)))
            ZStack(alignment: .top) {
                Canvas { ctx, size in wires(size, in: &ctx) }
                HStack(spacing: 0) {
                    ForEach(Array(round.cart.enumerated()), id: \.offset) { place, pack in
                        let lit = s.hint && !s.solved && round.extra == place, reading = round.packs[pack].reading
                        Button {
                            guard !s.solved else { return }
                            s.dismissHint()
                            settle(round.remove(place))
                        } label: {
                            art(round.packs[pack].picture).padding(2).frame(width: side, height: 66)
                                .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(lit ? Color(hex: "E79D13") : .clear, lineWidth: 4))
                        }
                        .buttonStyle(AnswerStyle(preview: { s.reader.preview(reading) }))
                        .accessibilityLabel(reading.text).accessibilityIdentifier("cart-\(place)")
                    }
                }
                .padding(.top, 10)
            }
            .onAppear { cartFrame = area.frame(in: .named("shop")) }
            .onChange(of: area.frame(in: .named("shop"))) { _, frame in cartFrame = frame }
        }
        .frame(height: 104).modifier(Shake(amount: shake)).accessibilityElement(children: .contain).accessibilityIdentifier("cart")
    }

    private func wires(_ size: CGSize, in ctx: inout GraphicsContext) {
        let w = size.width, floor = size.height - 18
        let basket = Path(roundedRect: CGRect(x: 2, y: 4, width: w - 4, height: floor - 4), cornerRadius: 14)
        ctx.fill(basket, with: .color(Color(hex: "EFF3F6")))
        var lines = Path()
        for i in 1...13 {
            lines.move(to: CGPoint(x: w * CGFloat(i) / 14, y: 8))
            lines.addLine(to: CGPoint(x: w * (0.03 + 0.94 * CGFloat(i) / 14), y: floor))
        }
        for i in 1...2 {
            lines.move(to: CGPoint(x: 0, y: floor * CGFloat(i) / 3))
            lines.addLine(to: CGPoint(x: w, y: floor * CGFloat(i) / 3))
        }
        ctx.stroke(lines, with: .color(Color(hex: "CBD4DC")), lineWidth: 2)
        ctx.stroke(basket, with: .color(Color(hex: over ? "E79D13" : "7C8794")), lineWidth: 4)
        for x in [CGFloat(0.16), 0.84] {
            ctx.fill(Path(ellipseIn: CGRect(x: w * x - 9, y: size.height - 18, width: 18, height: 18)), with: .color(Color(hex: "3A4250")))
        }
    }
}

// MARK: - The refrigerator

/// Something to eat, and the last day on which it is good.
struct MealFood: Hashable {
    let product: ShopProduct
    let last: Int

    var reading: Reading { say(product.rawValue) + say(MealPlan.until) + MealPlan.days[last].reading }
}

/// The refrigerator before the week. Every day gets one thing, and nothing may spoil. A choice after which the week cannot be finished is a
/// miss at once. With more food than days, the round ends when every day is full, and what is left should not have been bought.
struct MealPlan {
    static let days = WeekDay.allCases.prefix(5)
    static let dayNames = days.map(\.label)
    static let until = "טוב עד", question = "מה אוכלים כל יום?", spoiled = "זה כבר יתקלקל", eatFirst = "משהו אחר יתקלקל קודם"
    static let nothingWasted = "שמרנו על האוכל!"
    static let fresh: [ShopProduct] = [.yogurt, .milk, .bread, .strawberry, .grapes, .apple]

    let foods: [MealFood]
    /// The food of every day.
    private(set) var plan: [MealFood?]
    private(set) var missed: String?

    init(foods: [MealFood], days: Int) {
        self.foods = foods
        plan = Array(repeating: nil, count: days)
    }

    /// One thing for every day and `extra` more, which spoils before anybody can eat it.
    static func deal(days: Int, extra: Int) -> MealPlan {
        while true {
            let lasts = (0..<days).map { Int.random(in: $0..<days) }
            // At least one day has to be saved for something that spoils soon.
            if lasts.filter({ $0 < days - 1 }).count < 2 || lasts == Array(0..<days) { continue }
            let all = lasts + (0..<extra).map { _ in Int.random(in: 0..<(days - 2)) }
            return MealPlan(foods: zip(all, fresh.shuffled()).map { MealFood(product: $1, last: $0) }.shuffled(), days: days)
        }
    }

    func waits(_ food: MealFood) -> Bool { !plan.contains(food) }

    private static func possible(_ plan: [MealFood?], _ foods: [MealFood]) -> Bool {
        var rest = foods.filter { !plan.contains($0) }.sorted { $0.last < $1.last }
        for day in plan.indices where plan[day] == nil {
            guard let next = rest.firstIndex(where: { $0.last >= day }) else { return false }
            rest.remove(at: next)
        }
        return true
    }

    mutating func put(_ food: MealFood, day: Int) -> Bool? {
        guard plan[day] == nil, waits(food) else { return nil }
        var next = plan
        next[day] = food
        missed = food.last < day ? Self.spoiled : Self.possible(next, foods) ? nil : Self.eatFirst
        guard missed == nil else { return false }
        plan = next
        return plan.contains(nil) ? nil : true
    }

    /// The first free day and the food that spoils first.
    var step: (food: MealFood, day: Int)? {
        guard let day = plan.firstIndex(of: nil) else { return nil }
        return foods.filter { waits($0) && $0.last >= day }.min { $0.last < $1.last }.map { ($0, day) }
    }
}

private struct MealBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MealPlan
    let total: Int
    @State private var picked: MealFood?
    @State private var wrong: MealFood?
    @State private var held: MealFood?
    @State private var over: Int?
    @State private var drag = CGSize.zero
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    var body: some View {
        GeometryReader { area in
            VStack(spacing: 12) {
                HStack(spacing: 6) { ForEach(round.plan.indices.reversed(), id: \.self) { column($0) } }
                    .frame(height: max(1, (area.size.height - 12) * 0.38))
                fridge.zIndex(1)
            }
        }
        .coordinateSpace(name: "meals").modifier(HasCards { round.foods.flatMap { [round.waits($0), picked == $0] } })
        .onAppear {
            let more = round.foods.count > round.plan.count
            s.begin(total: total, question: MealPlan.question,
                    source: more ? "יש יותר אוכל מימים: מה שנשאר היה עדיף לא לקנות" : "קודם אוכלים את מה שמתקלקל ראשון", hint: true)
        }
    }

    private func give(_ food: MealFood, _ day: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(food, day: day)
        guard let result else { return }
        if !result {
            wrong = food
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(result, completionName: result ? MealPlan.nothingWasted : nil, missName: round.missed)
    }

    private func column(_ day: Int) -> some View {
        let food = round.plan[day], weekday = MealPlan.days[day], shape = RoundedRectangle(cornerRadius: 16)
        let lit = !s.solved && (over == day || (s.hint && round.step?.day == day) || (picked != nil && food == nil))
        return Button {
            if let picked { give(picked, day) } else { s.reader.preview(weekday.reading) }
        } label: {
            VStack(spacing: 0) {
                label(weekday.label, 17, .white).lineLimit(1).minimumScaleFactor(0.6).padding(.vertical, 4).frame(maxWidth: .infinity).background(Color(hex: "2F78C8"))
                ZStack {
                    Color.white
                    if let food { art(food.product.picture).frame(maxWidth: 120, maxHeight: 120).padding(4) }
                }
            }
            .clipShape(shape)
            .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : food != nil ? "3FA35B" : "B8D4E3"), lineWidth: lit ? 4 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(weekday.reading) }))
        .modifier(Placed(space: "meals") { frames[day] = $0 })
        .accessibilityLabel(weekday.label).accessibilityIdentifier("day-\(day)")
    }

    /// The refrigerator with two glass shelves.
    private var fridge: some View {
        GeometryReader { area in
            let width = area.size.width - 28, height = area.size.height - 28
            let columns = area.size.width > 620 ? round.foods.count : (round.foods.count + 1) / 2
            let rows = stride(from: 0, to: round.foods.count, by: columns).map { Array(round.foods[$0..<min($0 + columns, round.foods.count)]) }
            let side = max(1, min((width - 10 * CGFloat(columns - 1)) / CGFloat(columns), 170))
            let tall = max(1, min((height - 12 * CGFloat(rows.count - 1)) / CGFloat(rows.count), side * 1.35))
            VStack(spacing: 12) {
                ForEach(rows, id: \.self) { row in
                    HStack(spacing: 10) { ForEach(row, id: \.self) { card($0).frame(width: side, height: tall).zIndex(held == $0 ? 1 : 0) } }
                        .zIndex(row.contains { $0 == held } ? 1 : 0)
                }
            }
            .frame(width: area.size.width, height: area.size.height)
        }
        .background(Color(hex: "DCEEF7"), in: RoundedRectangle(cornerRadius: 22))
        .overlay(RoundedRectangle(cornerRadius: 22).strokeBorder(Color(hex: "AEBAC6"), lineWidth: 6).allowsHitTesting(false))
        .accessibilityElement(children: .contain).accessibilityIdentifier("fridge")
    }

    private func card(_ food: MealFood) -> some View {
        let shape = RoundedRectangle(cornerRadius: 18), gone = !round.waits(food)
        let lit = !s.solved && (picked == food || (s.hint && round.step?.food == food))
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("meals")).onChanged { value in
            if held != food {
                s.pairs.lift()
                s.reader.lift(food.reading)
            }
            held = food
            drag = value.translation
            over = frames.first { $0.value.contains(value.location) }?.key
            s.pairs.over("meals", value.location)
        }.onEnded { value in
            held = nil
            drag = .zero
            over = nil
            if let day = frames.first(where: { $0.value.contains(value.location) })?.key { s.pairs.drop("meals", value.location) { give(food, day) } }
        }
        return Button {
            guard !s.solved else { return }
            s.pairs.tap("meals", read: { s.reader.preview(food.reading) }, drop: { point in
                if let day = frames.first(where: { $0.value.contains(point) })?.key { give(food, day) }
            }, otherwise: {
                s.dismissHint()
                picked = picked == food ? nil : food
                s.reader.preview(food.reading)
            })
        } label: {
            VStack(spacing: 2) {
                art(food.product.picture).frame(maxWidth: .infinity, maxHeight: .infinity).carried(held == food, drag).zIndex(1)
                label("\(MealPlan.until)\n\(MealPlan.dayNames[food.last])", 15).multilineTextAlignment(.center).minimumScaleFactor(0.7)
                    .frame(maxWidth: .infinity).background(Color(hex: "FFE36B"), in: RoundedRectangle(cornerRadius: 8))
            }
            .padding(6).background(.white, in: shape)
            .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(food.reading) }))
        .teaches("card", !s.solved && !gone, (0.5, 0.4), (0.5, -1.2)).modifier(Shake(amount: wrong == food ? shake : 0))
        .opacity(gone ? 0 : 1).allowsHitTesting(!gone).accessibilityHidden(gone)
        .accessibilityLabel(food.reading.text).accessibilityIdentifier("food-\(round.foods.firstIndex(of: food) ?? 0)")
    }
}

// MARK: - The receipt

enum ReceiptMistake: String, CaseIterable {
    case twice = "חייבו פעמיים", price = "המחיר לא נכון", strange = "את זה לא קנינו", deal = "המבצע לא ירד"
}

/// A line of the receipt. `right` is what it should have cost.
struct ReceiptLine {
    let product: ShopProduct
    let count, amount, right: Int
    var mistake: ReceiptMistake?

    var name: Reading { count == 1 ? say(product.rawValue) : say(product.rawValue) + ShopPack.reading(.units, count) }
    var reading: Reading { name + Money.reading(amount) }
}

/// The things that were bought with their price tags, and a receipt with mistakes. The round ends when every mistake is found.
struct ReceiptCheck {
    static let oneQuestion = "מצאו את הטעות בקבלה", twoQuestion = "מצאו שתי טעויות בקבלה", altogether = "ביחד"
    static let lineRight = "השורה הזאת נכונה", fixed = "הקבלה תוקנה"
    private static let sold: [ShopProduct: Int] = [.bread: 8, .milk: 7, .corn: 13, .pasta: 6, .rice: 9, .juice: 12, .soap: 5, .notebook: 10,
                                                   .almonds: 21, .socks: 15, .apple: 3, .pencil: 4]

    let goods: [(pack: ShopPack, count: Int)]
    let lines: [ReceiptLine]
    /// The places of the found lines.
    private(set) var found = Set<Int>()

    init(goods: [(pack: ShopPack, count: Int)], lines: [ReceiptLine]) {
        self.goods = goods
        self.lines = lines
    }

    static func deal(size: Int, mistakes: Int) -> ReceiptCheck {
        let names = Array(sold.keys).shuffled(), hard = mistakes > 1
        let offer: ShopDeal? = hard ? (Bool.random() ? .oneFree : .half) : nil
        let goods = names.prefix(size).enumerated().map { i, product -> (pack: ShopPack, count: Int) in
            let base = sold[product, default: 1] * 100
            if i == 0, let offer { return (ShopPack(product: product, amount: 1, price: base * 2, deal: offer), 2) }
            return (ShopPack(product: product, amount: 1, price: base + (hard ? [0, 50, 90].randomElement()! : 0)), 1)
        }
        let kinds = ([.twice, .price, .strange] + (hard ? [.deal] : [])).shuffled().prefix(mistakes) as ArraySlice<ReceiptMistake>
        // The deal is on the first thing, a wrong price is on the second and the third is charged twice.
        var lines = [ReceiptLine]()
        for (i, item) in goods.enumerated() {
            let product = item.pack.product, right = item.pack.cost(item.count)
            if i == 0 && kinds.contains(.deal) {
                lines.append(ReceiptLine(product: product, count: item.count, amount: item.pack.price * item.count, right: right, mistake: .deal))
            } else if i == 1 && kinds.contains(.price) {
                lines.append(ReceiptLine(product: product, count: item.count, amount: right + [200, 300, 500].randomElement()!, right: right, mistake: .price))
            } else {
                lines.append(ReceiptLine(product: product, count: item.count, amount: right, right: right))
            }
            if i == 2 && kinds.contains(.twice) { lines.append(ReceiptLine(product: product, count: item.count, amount: right, right: 0, mistake: .twice)) }
        }
        if kinds.contains(.strange) {
            lines.append(ReceiptLine(product: names[size], count: 1, amount: sold[names[size], default: 1] * 100, right: 0, mistake: .strange))
        }
        return ReceiptCheck(goods: goods.shuffled(), lines: lines.shuffled())
    }

    var mistakes: Int { lines.filter { $0.mistake != nil }.count }
    var question: String { mistakes == 1 ? Self.oneQuestion : Self.twoQuestion }
    var sum: Int { lines.indices.reduce(0) { $0 + (found.contains($1) ? lines[$1].right : lines[$1].amount) } }
    /// The next line that the hint shows.
    var next: Int? { lines.indices.first { lines[$0].mistake != nil && !found.contains($0) } }

    /// Either of two equal lines can be the one that is charged twice.
    func hit(_ line: Int) -> Int? {
        lines[line].mistake != nil ? line : lines.firstIndex { $0.mistake == .twice && $0.product == lines[line].product }
    }

    mutating func mark(_ line: Int) -> Bool? {
        guard let hit = hit(line) else { return false }
        guard found.insert(hit).inserted else { return nil }
        return found.count == mistakes ? true : nil
    }
}

private struct ReceiptBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ReceiptCheck
    let total: Int
    @State private var wrong: Int?
    @State private var shake: CGFloat = 0

    var body: some View {
        GeometryReader { area in
            if area.size.width > 620 {
                HStack(spacing: 18) {
                    belt.frame(width: max(1, (area.size.width - 18) * 0.54))
                    paper.frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            } else {
                VStack(spacing: 10) {
                    belt.frame(height: max(1, (area.size.height - 10) * 0.46))
                    paper.frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
        }
        .onAppear {
            s.begin(total: total, question: round.question, source: "משווים בין הקבלה למה שקנינו", hint: true)
            s.onNumber = { if round.lines.indices.contains($0) { mark($0) } }
        }
    }

    private func mark(_ line: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let before = round.found.count, result = round.mark(line)
        if result == false {
            wrong = line
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? ReceiptCheck.fixed : nil, missName: ReceiptCheck.lineRight)
        } else if round.found.count > before, let hit = round.hit(line), let mistake = round.lines[hit].mistake {
            s.reader.preview(mistake.rawValue)
        }
    }

    /// What was bought, on the belt of the till.
    private var belt: some View {
        GeometryReader { area in
            let rows = stride(from: 0, to: round.goods.count, by: 3).map { Array($0..<min($0 + 3, round.goods.count)) }
            let tall = max(1, min((area.size.height - 20 - 8 * CGFloat(rows.count - 1)) / CGFloat(rows.count), 210))
            VStack(spacing: 8) {
                ForEach(rows, id: \.self) { row in
                    HStack(spacing: 8) { ForEach(row, id: \.self) { goods($0) } }.frame(height: tall)
                }
            }
            .padding(10).frame(width: area.size.width, height: area.size.height)
        }
        .background(Color(hex: "3A4250"), in: RoundedRectangle(cornerRadius: 20))
        .accessibilityElement(children: .contain).accessibilityIdentifier("belt")
    }

    private func goods(_ i: Int) -> some View {
        let item = round.goods[i], reading = item.pack.reading
        return Button { s.reader.preview(reading) } label: {
            VStack(spacing: 2) {
                if let deal = item.pack.deal.reading {
                    label(deal.text, 14, .white).lineLimit(1).minimumScaleFactor(0.6).padding(.horizontal, 7).background(Color(hex: "E5432F"), in: RoundedRectangle(cornerRadius: 8))
                }
                HStack(spacing: 0) {
                    ForEach(0..<item.count, id: \.self) { _ in art(item.pack.picture).frame(maxWidth: .infinity, maxHeight: .infinity) }
                }
                label(Money.text(item.pack.price), 18).padding(.horizontal, 12).background(Color(hex: "FFE36B"), in: RoundedRectangle(cornerRadius: 8))
            }
            .padding(6).frame(maxWidth: 180, maxHeight: .infinity).background(.white, in: RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(reading) })).accessibilityLabel(reading.text)
    }

    private var paper: some View {
        let sum = say(ReceiptCheck.altogether) + Money.reading(round.sum)
        return VStack(spacing: 0) {
            ForEach(round.lines.indices, id: \.self) { row($0) }
            Rectangle().fill(Color(hex: "9AA3AD")).frame(height: 2).padding(.top, 6)
            Button { s.reader.preview(sum) } label: {
                HStack {
                    label(ReceiptCheck.altogether, 21, s.solved ? Color(hex: "2E8B45") : .ink)
                    Spacer(minLength: 4)
                    label(Money.text(round.sum), 21, s.solved ? Color(hex: "2E8B45") : .ink)
                }
                .padding(.horizontal, 8).padding(.vertical, 7)
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(sum) })).accessibilityIdentifier("sum")
        }
        .padding(.horizontal, 14).padding(.vertical, 16).frame(maxWidth: 380).background(.white, in: TornPaper())
        .accessibilityElement(children: .contain).accessibilityIdentifier("receipt")
    }

    private func row(_ i: Int) -> some View {
        let line = round.lines[i], seen = round.found.contains(i), lit = s.hint && !s.solved && round.next == i
        let shape = RoundedRectangle(cornerRadius: 8)
        return Button { mark(i) } label: {
            HStack(spacing: 8) {
                VStack(alignment: .leading, spacing: 0) {
                    label(line.name.text, 19).lineLimit(1)
                    if seen, let mistake = line.mistake { label(mistake.rawValue, 14, Color(hex: "B53A24")) }
                }
                Spacer(minLength: 4)
                label(Money.text(line.amount), 19, seen ? Color(hex: "B53A24") : .ink).strikethrough(seen)
                if seen && line.right > 0 { label(Money.text(line.right), 19, Color(hex: "2E8B45")) }
            }
            .padding(.horizontal, 8).padding(.vertical, 7)
            .background(seen ? Color(hex: "FFE1DC") : lit ? Color(hex: "FFE9B8") : .clear, in: shape)
            .overlay(shape.strokeBorder(seen ? Color(hex: "D33A44") : .clear, lineWidth: 3))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(line.reading) }))
        .modifier(Shake(amount: wrong == i ? shake : 0)).accessibilityLabel(line.reading.text).accessibilityIdentifier("charge-\(i)")
    }
}

/// Paper with teeth where the till cut it.
private struct TornPaper: Shape {
    func path(in r: CGRect) -> Path {
        let tooth: CGFloat = 9, count = max(1, Int(r.width / (tooth * 2))), step = r.width / CGFloat(count)
        var path = Path()
        path.move(to: CGPoint(x: r.minX, y: r.minY + tooth))
        for i in 0..<count {
            let x = r.minX + CGFloat(i) * step
            path.addLine(to: CGPoint(x: x + step / 2, y: r.minY))
            path.addLine(to: CGPoint(x: x + step, y: r.minY + tooth))
        }
        for i in 0..<count {
            let x = r.maxX - CGFloat(i) * step
            path.addLine(to: CGPoint(x: x, y: r.maxY - tooth))
            path.addLine(to: CGPoint(x: x - step / 2, y: r.maxY))
        }
        path.addLine(to: CGPoint(x: r.minX, y: r.maxY - tooth))
        path.closeSubpath()
        return path
    }
}
