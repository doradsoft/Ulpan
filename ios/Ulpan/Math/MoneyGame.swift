import SwiftUI

/// Israeli money, by its value in agorot. Keep in sync with Compose.
enum Money {
    static let coins = [10, 50, 100, 200, 500, 1000]
    static let notes = [2000, 5000, 10_000, 20_000]
    static let cash = coins + notes

    private static func shekels(_ n: Int) -> String { maleCount(n, one: "ʃˈekel", many: "ʃkalˈim") }

    /// ₪6.50 or 50 אג׳, the way an Israeli price tag shows it.
    static func text(_ agorot: Int) -> String {
        if agorot < 100 { return "\(agorot)\u{a0}אג׳" }
        return agorot % 100 == 0 ? "₪\(agorot / 100)" : "₪\(agorot / 100).\(agorot % 100)"
    }

    static func reading(_ agorot: Int) -> Reading {
        let whole = agorot / 100, part = agorot % 100
        let sound: String
        if whole == 0 {
            sound = "\(spokenTens[part / 10]),ʔaɡoʁˈot"
        } else if part == 0 {
            sound = shekels(whole)
        } else if part == 50 {
            sound = whole == 1 ? "ʃˈekel,vaχˈetsi" : shekels(whole) + ",vaχˈetsi"
        } else {
            sound = shekels(whole) + ",ve\(spokenTens[part / 10]),ʔaɡoʁˈot"
        }
        return Reading(text(agorot), sound)
    }

    /// The reading of a price that `text` wrote.
    static func reading(of text: String) -> Reading? {
        if text.hasSuffix("אג׳"), let agorot = Int(text.prefix { $0.isNumber }) { return reading(agorot) }
        guard text.hasPrefix("₪") else { return nil }
        let parts = text.dropFirst().split(separator: ".").map { Int($0) }
        guard let whole = parts.first ?? nil else { return nil }
        return reading(whole * 100 + (parts.count > 1 ? parts[1] ?? 0 : 0))
    }

    /// The fewest coins and notes for a sum. Taking the largest first is best with Israeli money.
    static func fewest(_ sum: Int) -> [Int] {
        var rest = sum, pieces = [Int]()
        for piece in cash.reversed() {
            while rest >= piece {
                pieces.append(piece)
                rest -= piece
            }
        }
        return pieces
    }
}

enum MoneyTask: CaseIterable {
    /// The machine of BABY takes the one coin with its number.
    case machine, pay, breakUp, change, fewest

    var question: String {
        switch self {
        case .machine: "איזה מטבע מתאים למספר?"
        case .pay: "שלמו בדיוק את המחיר"
        case .breakUp: "פרטו לכסף קטן"
        case .change: "החזירו ללקוח עודף"
        case .fewest: "שלמו בכמה שפחות מטבעות ושטרות"
        }
    }

    var source: String {
        switch self {
        case .machine: "הכניסו מטבע וקבלו הפתעה"
        case .pay: "הקישו על מטבע במגש כדי להחזיר אותו לקופה"
        case .breakUp: "אותו סכום, ביותר מטבעות"
        case .change: "כמה כסף צריך לחזור אליו?"
        case .fewest: "התחילו מהגדולים"
        }
    }
}

/// Something on the counter, with its price in agorot.
struct Goods: Hashable {
    let id: String
    let price: Int
    var picture: String { "object_\(id)" }
}

/// The rules of one customer, kept apart from the view.
struct Sale {
    static let paidText = "הלקוח שילם", altogether = "ביחד", giveBack = "יש להחזיר לו", breakThis = "פרטו", fewerPieces = "אפשר בפחות"
    /// "The apple costs", for everything that is sold.
    static let costs = [
        "apple": "התפוח עולה",
        "candy": "הסוכריה עולה",
        "pencil": "העיפרון עולה",
        "cookie": "העוגייה עולה",
        "balloon": "הבלון עולה",
        "banana": "הבננה עולה",
        "lemon": "הלימון עולה",
        "strawberry": "התות עולה",
        "egg": "הביצה עולה",
        "flower": "הפרח עולה",
        "carrot": "הגזר עולה",
        "book": "הספר עולה",
        "umbrella": "המטרייה עולה",
        "hammer": "הפטיש עולה",
        "socks": "הגרביים עולים",
        "drum": "התוף עולה",
        "scissors": "המספריים עולים",
        "bell": "הפעמון עולה",
        "jug": "הכד עולה",
        "bouquet": "הזר עולה",
        "pants": "המכנסיים עולים",
        "corn": "התירס עולה",
        "grapes": "הענבים עולים",
        "coat": "המעיל עולה",
        "glasses": "המשקפיים עולים",
        "clock": "השעון עולה",
    ]
    static let toys = ["balloon", "drum", "car", "rocket", "boat", "bell", "train", "crown", "elephant", "duck", "ring"]
    private static let littleGoods = ["apple", "candy", "pencil", "cookie", "balloon", "banana", "lemon", "strawberry", "egg", "flower", "carrot"]
    private static let bigGoods = ["book", "umbrella", "hammer", "socks", "drum", "scissors", "bell", "jug", "bouquet", "pants", "corn", "grapes"]
    private static let largeGoods = ["coat", "glasses", "drum", "umbrella", "clock", "pants"]
    private static let trayRoom = 12

    let task: MoneyTask
    let goods: [Goods]
    /// What the customer gave, or the money to break.
    let paid: Int
    /// The pieces that the player can use, without limit.
    let drawer: [Int]
    /// Whether the sum on the tray is always shown. It also shows when the tray holds too much.
    var counts = false
    private(set) var tray = [Int]()

    init(_ task: MoneyTask, _ goods: [Goods], paid: Int = 0, drawer: [Int]) {
        self.task = task
        self.goods = goods
        self.paid = paid
        self.drawer = task == .breakUp ? drawer.filter { $0 < paid } : drawer
    }

    var price: Int { goods.reduce(0) { $0 + $1.price } }
    var sum: Int { tray.reduce(0, +) }
    /// What the tray has to hold.
    var target: Int {
        switch task {
        case .breakUp: paid
        case .change: paid - price
        default: price
        }
    }

    /// One line of the bill: a label and its amount.
    struct Line {
        let label: String
        let amount: Int
        var reading: Reading {
            let money = Money.reading(amount), words = Reading.lookup(label) ?? Reading(label, "")
            return Reading("\(words.spelling) \(money.text)", "\(words.pronunciation) \(money.ipa)")
        }
    }

    /// The deal in order: what each thing costs, what the customer paid and what goes back.
    var bill: [Line] {
        if task == .machine { return [] }
        if task == .breakUp { return [Line(label: Self.breakThis, amount: paid)] }
        var lines = goods.map { Line(label: Self.costs[$0.id]!, amount: $0.price) }
        if goods.count > 1 { lines.append(Line(label: Self.altogether, amount: price)) }
        if task == .change { lines += [Line(label: Self.paidText, amount: paid), Line(label: Self.giveBack, amount: target)] }
        return lines
    }

    var narration: [Reading] { task == .machine ? [Money.reading(target)] : bill.map(\.reading) }

    /// Puts a piece on the tray. The machine answers false for another coin than its own.
    mutating func put(_ value: Int) -> Bool? {
        guard drawer.contains(value), tray.count < Self.trayRoom else { return nil }
        if task == .machine {
            guard tray.isEmpty else { return nil }
            guard value == target else { return false }
        }
        tray.append(value)
        return settled
    }

    mutating func takeBack(_ place: Int) -> Bool? {
        guard tray.indices.contains(place) else { return nil }
        tray.remove(at: place)
        return settled
    }

    /// The round ends by itself on the right sum. Every combination counts, except when the task asks for the fewest pieces.
    private var settled: Bool? {
        guard sum == target else { return nil }
        return task != .fewest || tray.count == Money.fewest(target).count
    }

    /// The next piece of the shortest way to the target, or nil when the tray holds too much.
    var nextPiece: Int? {
        let rest = target - sum
        return drawer.filter { $0 <= rest }.max()
    }

    var signature: String { "\(task):\(paid):" + goods.map { "\($0.id)\($0.price)" }.joined(separator: ",") }

    static func deal(level: Level) -> [Sale] {
        func pick(_ from: [String], _ prices: [Int]) -> [Goods] { zip(from.shuffled(), prices).map { Goods(id: $0, price: $1) } }
        func uneven(_ range: ClosedRange<Int>) -> Int { range.filter { $0 % 10 != 0 }.randomElement()! * 100 }
        var sales: [Sale]
        switch level {
        case .baby:
            let gifts = toys.shuffled(), coins = [100, 200, 500, 1000]
            sales = coins.shuffled().enumerated().map { index, coin in
                let others = coins.filter { $0 != coin }.shuffled().prefix(min(index + 1, 3))
                return Sale(.machine, [Goods(id: gifts[index], price: coin)], drawer: (others + [coin]).shuffled())
            }
        case .little:
            // Sums that no single coin pays.
            let sums = Array([300, 400, 600, 700, 800, 900].shuffled().prefix(2))
            let items = pick(littleGoods, sums), drawer = [100, 200, 500, 1000], small = Array(drawer.prefix(3))
            let left = littleGoods.filter { id in !items.contains { $0.id == id } }
            sales = [
                Sale(.pay, [items[0]], drawer: small),
                Sale(.breakUp, [], paid: [200, 500, 1000].randomElement()!, drawer: small),
                Sale(.pay, [items[1]], drawer: drawer),
                Sale(.change, pick(left, [Int.random(in: 3...9) * 100]), paid: 1000, drawer: small),
            ]
        case .big:
            let items = pick(bigGoods, [Int.random(in: 3...9) * 100 + 50, uneven(21...98)])
            let drawer = [50, 100, 200, 500, 1000, 2000, 5000]
            let left = bigGoods.filter { id in !items.contains { $0.id == id } }
            let change = [(2000, 11...18), (5000, 21...44), (10_000, 52...89)].shuffled().prefix(2).sorted { $0.0 < $1.0 }
            sales = [
                Sale(.pay, [items[0]], drawer: Array(drawer.prefix(5))),
                Sale(.breakUp, [], paid: [100, 2000, 5000, 10_000].randomElement()!, drawer: drawer),
            ]
            sales += change.map { Sale(.change, pick(left, [uneven($0.1)]), paid: $0.0, drawer: Array(drawer.dropLast())) }
            sales.append(Sale(.pay, [items[1]], drawer: drawer))
        case .teen:
            func agorot(_ range: ClosedRange<Int>) -> Int {
                Int.random(in: range) * 100 + [10, 20, 30, 40, 60, 70, 80, 90].randomElement()!
            }
            let drawer = Array(Money.cash.dropLast()), names = bigGoods.shuffled()
            let exact = (71...199).filter { $0 % 10 != 0 && (4...6).contains(Money.fewest($0 * 100).count) }.randomElement()! * 100
            let large = largeGoods.shuffled().first { !names.prefix(6).contains($0) }!
            sales = [
                Sale(.change, [Goods(id: names[5], price: agorot(2...8))], paid: 1000, drawer: Array(drawer.prefix(6))),
                Sale(.fewest, [Goods(id: large, price: exact)], drawer: Money.cash),
                Sale(.change, [Goods(id: names[0], price: agorot(12...18)), Goods(id: names[1], price: agorot(5...19))], paid: 5000, drawer: drawer),
                Sale(.change, [Goods(id: names[2], price: Int.random(in: 12...19) * 100),
                               Goods(id: names[3], price: Int.random(in: 15...29) * 100),
                               Goods(id: names[4], price: Int.random(in: 11...24) * 100 + 50)], paid: 10_000, drawer: drawer),
            ]
        }
        for index in sales.indices { sales[index].counts = level == .little || level == .big }
        return sales
    }
}

struct MoneyGame: View {
    @ObservedObject var s: GameSession
    @State private var sales = [Sale]()

    var body: some View {
        ZStack {
            if sales.indices.contains(s.stage) {
                Shop(s: s, sale: sales[s.stage], total: sales.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if sales.isEmpty {
                sales = DealHistory.dealFresh(key: "SHEKELS:\(s.level.rawValue)",
                                              signature: { $0.map(\.signature).joined(separator: ";") }) {
                    Sale.deal(level: s.level)
                }
            }
        }
    }
}

private struct Shop: View {
    @ObservedObject var s: GameSession
    @State var sale: Sale
    let total: Int
    @State private var held: Int?
    @State private var drag = CGSize.zero
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var fall: CGFloat = 0
    @State private var inside = [String]()

    private var next: Int? {
        guard s.hint else { return nil }
        return sale.task == .machine ? sale.target : sale.nextPiece
    }

    var body: some View {
        GeometryReader { area in
            VStack(spacing: 8) {
                if sale.task == .machine {
                    machine
                } else {
                    // The bill stands beside the counter on a wide screen, and under it on a phone.
                    if area.size.width > 560 {
                        HStack(spacing: 8) {
                            counter
                            bill.frame(width: 270).frame(maxHeight: .infinity).background(billPaper)
                        }
                    } else {
                        counter
                        bill.background(billPaper)
                    }
                    tray.frame(height: area.size.height * 0.24)
                }
                if !s.solved { till(width: area.size.width - 16).zIndex(1) }
            }
        }
        // The till stands in the same order on both platforms.
        .environment(\.layoutDirection, .leftToRight)
        .padding(.vertical, 4)
        .onAppear {
            inside = Array(Sale.toys.filter { $0 != sale.goods.first?.id }.shuffled().prefix(5))
            s.begin(total: total, question: sale.task.question, source: sale.task.source, hint: true, narration: sale.narration)
            fall = s.solved ? 1 : 0
            s.onNumber = { index in
                if sale.drawer.indices.contains(index) { insert(sale.drawer[index]) }
            }
        }
    }

    private func jolt() {
        shake = 1
        withAnimation(.linear(duration: 0.5)) { shake = 0 }
    }

    private func insert(_ value: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let before = sale.tray.count
        var changed = sale
        let result = changed.put(value)
        withAnimation(.spring(response: 0.35, dampingFraction: 0.55)) { sale = changed }
        if result == true && sale.task == .machine {
            withAnimation(.interpolatingSpring(stiffness: 60, damping: 7)) { fall = 1 }
        }
        if let result {
            settle(result, wrong: value)
        } else if changed.tray.count > before {
            s.reader.preview(Money.reading(value))
        }
    }

    private func settle(_ right: Bool, wrong: Int?) {
        if !right {
            missed = sale.task == .machine ? wrong : nil
            jolt()
        }
        s.answer(right, completionName: Money.text(sale.target),
                 missName: sale.task == .machine ? wrong.map { Money.text($0) } : Sale.fewerPieces)
    }

    private func takeBack(_ place: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        var changed = sale
        let result = changed.takeBack(place)
        withAnimation(.easeOut(duration: 0.15)) { sale = changed }
        if let result { settle(result, wrong: nil) }
    }

    private var billPaper: some View {
        RoundedRectangle(cornerRadius: 18).fill(Color.paper)
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color(hex: "E79D13"), lineWidth: 2))
    }

    /// The deal, line after line. A tap or a hold reads a line.
    private var bill: some View {
        let lines = sale.bill, size: CGFloat = lines.count > 4 ? 17 : 21
        return VStack(spacing: 2) {
            ForEach(lines.indices, id: \.self) { index in
                let line = lines[index], last = sale.task == .change && index == lines.count - 1
                Button { s.reader.preview(line.reading) } label: {
                    HStack {
                        label(line.label, size, color: last ? Color(hex: "B53A24") : .ink)
                        Spacer(minLength: 8)
                        label(Money.text(line.amount), size, color: last ? Color(hex: "B53A24") : .ink)
                    }
                    .environment(\.layoutDirection, .rightToLeft)
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(line.reading) }))
                .accessibilityIdentifier("bill-\(index)")
            }
        }
        .padding(.horizontal, 14).padding(.vertical, 6)
    }

    private func picture(_ name: String, _ side: CGFloat) -> some View {
        Group {
            if let image = Art.load(name) { Image(uiImage: image).resizable().scaledToFit() }
        }
        .frame(width: side, height: side)
    }

    private func label(_ text: String, _ size: CGFloat, color: Color = .ink) -> some View {
        Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.bold)).foregroundStyle(color).lineLimit(1).fixedSize()
    }

    private var machine: some View {
        GeometryReader { area in
            let height = min(area.size.height, area.size.width * 1.35) * 0.97, width = height * 0.72
            ZStack {
                Canvas { ctx, size in MoneyArt.machine(size, lit: next != nil, in: &ctx) }
                let spots: [(CGFloat, CGFloat)] = [(-0.22, 0.36), (0, 0.41), (0.22, 0.36), (-0.12, 0.25), (0.12, 0.25)]
                ForEach(Array(zip(spots, inside).enumerated()), id: \.offset) { _, toy in
                    picture("object_\(toy.1)", width * 0.2).position(x: width * (0.5 + toy.0.0), y: height * toy.0.1)
                }
                label("\(sale.target / 100)", width * 0.2)
                    .frame(width: width * 0.32, height: width * 0.24)
                    .background(Color.paper, in: RoundedRectangle(cornerRadius: 12))
                    .position(x: width * 0.44, y: height * 0.66)
                if s.solved, let gift = sale.goods.first {
                    picture(gift.picture, width * 0.34).position(x: width / 2, y: height * (0.52 + 0.36 * fall))
                }
            }
            .frame(width: width, height: height)
            .position(x: area.size.width / 2, y: area.size.height / 2)
        }
        .background(Color(hex: "FFF1D6"), in: RoundedRectangle(cornerRadius: 24))
        .accessibilityElement(children: .contain).accessibilityIdentifier("machine")
    }

    /// What is sold and, when the player is the cashier, what the customer gave.
    private var counter: some View {
        GeometryReader { area in
            let groups = CGFloat(sale.goods.count + (sale.paid > 0 ? 1 : 0))
            let side = min(area.size.height * 0.52, area.size.width / groups * 0.7, 150)
            ZStack(alignment: .bottom) {
                Canvas { ctx, size in MoneyArt.shop(size, in: &ctx) }
                HStack(alignment: .bottom, spacing: 0) {
                    if sale.paid > 0 {
                        spoken(sale.paid) {
                            VStack(spacing: 0) {
                                if sale.task == .change { tag(Sale.paidText, 15) }
                                MoneyPiece(value: sale.paid, unit: side * 0.74).padding(.vertical, side * 0.12)
                            }
                        }
                        .accessibilityIdentifier("paid")
                    }
                    ForEach(sale.goods.reversed(), id: \.self) { item in
                        spoken(item.price) {
                            VStack(spacing: 0) {
                                tag(Money.text(item.price), 22)
                                picture(item.picture, side)
                            }
                        }
                        .accessibilityIdentifier("goods-\(item.id)")
                    }
                }
                .padding(.bottom, area.size.height * 0.1)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 24))
    }

    /// A tap or a hold reads the price.
    private func spoken<V: View>(_ value: Int, @ViewBuilder _ content: () -> V) -> some View {
        Button { s.reader.preview(Money.reading(value)) } label: { content() }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(Money.reading(value)) }))
            .frame(maxWidth: .infinity)
            .accessibilityLabel(Money.text(value))
    }

    private func tag(_ text: String, _ size: CGFloat) -> some View {
        label(text, size).padding(.horizontal, 10).padding(.vertical, 2)
            .background(Color.paper, in: RoundedRectangle(cornerRadius: 10))
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color(hex: "E79D13"), lineWidth: 2))
    }

    /// The money that the player hands over. A tap puts a piece back.
    private var tray: some View {
        let pieces = s.solved && sale.tray.isEmpty ? Money.fewest(sale.target) : sale.tray
        return GeometryReader { area in
            let unit = min(area.size.height * (pieces.count > 4 ? 0.4 : 0.66), area.size.width < 500 ? 64 : 84)
            ZStack {
                RoundedRectangle(cornerRadius: 22).fill(Color(hex: "8A5B36"))
                RoundedRectangle(cornerRadius: 18).fill(Color(hex: "2F6F62")).padding(5)
                if pieces.isEmpty { label("העבירו לכאן כסף", 18, color: Color(hex: "B9DDD2")) }
                VStack(spacing: 4) {
                    ForEach(Array(rows(pieces, unit: unit, width: area.size.width - 100).enumerated()), id: \.offset) { _, row in
                        HStack(spacing: 6) {
                            ForEach(row, id: \.self) { place in
                                Button { takeBack(place) } label: { MoneyPiece(value: pieces[place], unit: unit) }
                                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(Money.reading(pieces[place])) }))
                                    .disabled(s.solved)
                                    .transition(.scale(scale: 0.5))
                                    .accessibilityLabel(Money.text(pieces[place])).accessibilityIdentifier("placed-\(place)")
                            }
                        }
                    }
                }
                .padding(.leading, 76)
                if !pieces.isEmpty && (s.solved || sale.counts || sale.sum > sale.target) {
                    label(Money.text(pieces.reduce(0, +)), 18, color: sale.sum > sale.target ? Color(hex: "B53A24") : .ink)
                        .padding(.horizontal, 8).padding(.vertical, 2)
                        .background(Color.paper, in: RoundedRectangle(cornerRadius: 10))
                        .frame(maxWidth: .infinity, alignment: .leading).padding(.leading, 13)
                        .accessibilityIdentifier("tray-sum")
                }
            }
        }
        .modifier(MoneyShake(amount: sale.task == .fewest ? shake : 0))
    }

    /// Breaks the pieces into lines that fit the tray.
    private func rows(_ pieces: [Int], unit: CGFloat, width: CGFloat) -> [[Int]] {
        var rows = [[Int]](), used: CGFloat = 0
        for place in pieces.indices {
            let size = MoneyPiece.size(pieces[place], unit: unit).width + 6
            if rows.isEmpty || used + size > width {
                rows.append([])
                used = 0
            }
            rows[rows.count - 1].append(place)
            used += size
        }
        return rows
    }

    /// The till. A tap or a drag upwards moves a piece from its compartment.
    private func till(width: CGFloat) -> some View {
        let count = sale.drawer.count
        let columns = count > 5 && width < 560 ? (count + 1) / 2 : count
        let cell = max(30, min((width - 6 * CGFloat(columns - 1)) / CGFloat(columns), 104))
        return VStack(spacing: 8) {
            VStack(spacing: 6) {
                ForEach(Array(stride(from: 0, to: count, by: columns)), id: \.self) { start in
                    let line = Array(sale.drawer[start..<min(start + columns, count)])
                    HStack(spacing: 6) { ForEach(line, id: \.self) { compartment($0, cell: cell) } }
                        .zIndex(held.map { line.contains($0) } == true ? 1 : 0)
                }
            }
            .zIndex(1)
        }
        .padding(8).frame(maxWidth: .infinity)
        .background(Color(hex: "5B6673"), in: RoundedRectangle(cornerRadius: 20))
    }

    private func compartment(_ value: Int, cell: CGFloat) -> some View {
        let height = min(cell, 82) * 0.86, note = Money.notes.contains(value)
        let unit = min(cell * (note ? 0.55 : 0.8), height * 0.92), lit = next == value
        let shape = RoundedRectangle(cornerRadius: 12)
        let movement = DragGesture(minimumDistance: 6).onChanged { move in
            if held != value { s.reader.preview(Money.reading(value)) }
            held = value
            drag = move.translation
        }.onEnded { move in
            held = nil
            drag = .zero
            if move.translation.height < -height * 0.5 { insert(value) }
        }
        return Button { insert(value) } label: {
            ZStack {
                shape.fill(Color(hex: "3F4955"))
                // The next one in the compartment stays behind while a piece is dragged.
                MoneyPiece(value: value, unit: unit)
                MoneyPiece(value: value, unit: unit).scaleEffect(held == value ? 1.12 : 1)
                    .modifier(MoneyShake(amount: missed == value ? shake : 0))
                    .offset(held == value ? drag : .zero)
            }
            .frame(width: cell, height: height)
            .overlay(shape.strokeBorder(lit ? Color(hex: "FFC94A") : Color(hex: "7C8896"), lineWidth: lit ? 4 : 1).allowsHitTesting(false))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(Money.reading(value)) }))
        .zIndex(held == value ? 1 : 0)
        .accessibilityLabel(Money.text(value)).accessibilityIdentifier("cash-\(value)")
    }
}

private struct MoneyShake: GeometryEffect {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func effectValue(size: CGSize) -> ProjectionTransform {
        ProjectionTransform(CGAffineTransform(translationX: CGFloat(sin(Double(amount) * 22)) * 10 * amount, y: 0))
    }
}

/// One coin or note. The drawing is simplified and shows only the value.
private struct MoneyPiece: View {
    let value: Int
    let unit: CGFloat

    /// The space a piece takes when a 26 mm coin is `unit` wide. Diameters are from the Bank of Israel.
    static func size(_ value: Int, unit: CGFloat) -> CGSize {
        let diameters: [Int: CGFloat] = [10: 22, 50: 26, 100: 18, 200: 21.6, 500: 24, 1000: 23]
        guard let diameter = diameters[value] else { return CGSize(width: unit * 1.62, height: unit * 0.84) }
        return CGSize(width: unit * diameter / 26, height: unit * diameter / 26)
    }

    var body: some View {
        let size = Self.size(value, unit: unit), coin = Money.coins.contains(value)
        ZStack(alignment: coin ? .center : .trailing) {
            Canvas { ctx, size in
                if coin { MoneyArt.coin(value, size, in: &ctx) } else { MoneyArt.note(value, size, in: &ctx) }
            }
            Text("\(value < 100 ? value : value / 100)")
                .font(.custom("Assistant-ExtraLight", size: coin ? size.width * 0.46 : size.height * 0.5).weight(.heavy))
                .foregroundStyle(!coin ? .white : Color(hex: value == 1000 || value < 100 ? "5E3A0C" : "39434E"))
                .lineLimit(1).fixedSize().padding(.trailing, coin ? 0 : size.width * 0.09)
        }
        .frame(width: size.width, height: size.height)
    }
}

/// The drawings match Compose.
private enum MoneyArt {
    private static func circle(_ size: CGSize, _ radius: CGFloat, down: CGFloat = 0) -> Path {
        Path(ellipseIn: CGRect(x: size.width / 2 - radius, y: size.height / 2 - radius + down, width: radius * 2, height: radius * 2))
    }

    private static func block(_ size: CGSize, _ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat, corner: CGFloat) -> Path {
        Path(roundedRect: CGRect(x: size.width * x, y: size.height * y, width: size.width * width, height: size.height * height),
             cornerRadius: size.width * corner)
    }

    static func coin(_ value: Int, _ size: CGSize, in ctx: inout GraphicsContext) {
        let r = min(size.width, size.height) / 2, bronze = value < 100
        ctx.fill(circle(size, r * 0.97, down: r * 0.06), with: .color(.black.opacity(0.2)))
        let metal = GraphicsContext.Shading.linearGradient(
            Gradient(colors: bronze ? [Color(hex: "E9B877"), Color(hex: "B87333")] : [Color(hex: "F4F6F8"), Color(hex: "AEB7C1")]),
            startPoint: .zero, endPoint: CGPoint(x: size.width, y: size.height))
        var rim = circle(size, r * 0.95)
        if value == 500 {
            // The five shekel coin has twelve sides.
            rim = Path()
            for i in 0..<12 {
                let angle = (CGFloat(i) + 0.5) * .pi / 6
                let at = CGPoint(x: size.width / 2 + cos(angle) * r * 0.98, y: size.height / 2 + sin(angle) * r * 0.98)
                if i == 0 { rim.move(to: at) } else { rim.addLine(to: at) }
            }
            rim.closeSubpath()
        }
        ctx.fill(rim, with: metal)
        ctx.stroke(rim, with: .color(Color(hex: bronze ? "96591F" : "8C96A1")), lineWidth: r * 0.05)
        if value == 1000 {
            ctx.fill(circle(size, r * 0.68), with: .linearGradient(Gradient(colors: [Color(hex: "FFE08A"), Color(hex: "D9A02B")]),
                                                                  startPoint: .zero, endPoint: CGPoint(x: size.width, y: size.height)))
        } else {
            ctx.stroke(circle(size, r * 0.78), with: .color(.black.opacity(0.2)), lineWidth: r * 0.035)
        }
    }

    static func note(_ value: Int, _ size: CGSize, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        let colors = [2000: "C94A4A", 5000: "4E9A5B", 10_000: "E08A2E", 20_000: "3F7DC0"]
        ctx.fill(Path(roundedRect: CGRect(x: 0, y: 0, width: w, height: h), cornerRadius: h * 0.08), with: .color(Color(hex: colors[value]!)))
        ctx.stroke(Path(roundedRect: CGRect(x: w * 0.04, y: h * 0.08, width: w * 0.92, height: h * 0.84), cornerRadius: h * 0.08),
                   with: .color(.white.opacity(0.28)), lineWidth: h * 0.03)
        // Two almond branches stand in for the portrait.
        for i in 0..<5 {
            let x = w * (0.14 + CGFloat(i) * 0.075), y = h * (0.72 - CGFloat(i) * 0.1), dot = h * 0.035
            ctx.fill(Path(ellipseIn: CGRect(x: x, y: y - h * 0.12, width: w * 0.05, height: h * 0.14)), with: .color(.white.opacity(0.5)))
            ctx.fill(Path(ellipseIn: CGRect(x: x + w * 0.05 - dot, y: y + h * 0.05 - dot, width: dot * 2, height: dot * 2)),
                     with: .color(.white.opacity(0.75)))
        }
    }

    /// The surprise machine of BABY, with toys behind the glass and a slot beside the number.
    static func machine(_ size: CGSize, lit: Bool, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        ctx.fill(Path(ellipseIn: CGRect(x: w * 0.1, y: h * 0.93, width: w * 0.8, height: h * 0.07)), with: .color(Color(hex: "402A10").opacity(0.2)))
        ctx.fill(block(size, 0.14, 0.5, 0.72, 0.46, corner: 0.08), with: .color(Color(hex: "C83E3E")))
        ctx.fill(block(size, 0.14, 0.5, 0.72, 0.07, corner: 0.04), with: .color(Color(hex: "E55B51")))
        let glass = Path(ellipseIn: CGRect(x: w * 0.1, y: h * 0.29 - w * 0.4, width: w * 0.8, height: w * 0.8))
        ctx.fill(glass, with: .color(Color(hex: "DFF3FB")))
        ctx.stroke(glass, with: .color(Color(hex: "9CC9DD")), lineWidth: w * 0.02)
        ctx.fill(block(size, 0.38, 0.005, 0.24, 0.045, corner: 0.03), with: .color(Color(hex: "F2B233")))
        ctx.fill(block(size, 0.33, 0.83, 0.34, 0.1, corner: 0.04), with: .color(Color(hex: "3B2020")))
        ctx.fill(block(size, 0.67, 0.61, 0.1, 0.15, corner: 0.02), with: .color(Color(hex: lit ? "FFC94A" : "E2E6EA")))
        ctx.fill(block(size, 0.71, 0.635, 0.02, 0.1, corner: 0.01), with: .color(Color(hex: "2B2F36")))
    }

    /// A striped awning over the counter of the shop.
    static func shop(_ size: CGSize, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height, stripe = w / 12, drop = min(h * 0.13, stripe * 0.9)
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(
            Gradient(colors: [Color(hex: "FFF1D6"), Color(hex: "FBE0B4")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h)))
        for i in 0..<12 {
            let color = Color(hex: i % 2 == 0 ? "2E9E8A" : "FFFBF2"), x = CGFloat(i) * stripe
            ctx.fill(Path(CGRect(x: x, y: 0, width: stripe, height: drop)), with: .color(color))
            ctx.fill(Path(ellipseIn: CGRect(x: x, y: drop - stripe / 2, width: stripe, height: stripe)), with: .color(color))
        }
        ctx.fill(Path(CGRect(x: 0, y: h * 0.84, width: w, height: h * 0.16)), with: .color(Color(hex: "B98352")))
        ctx.fill(Path(CGRect(x: 0, y: h * 0.84, width: w, height: h * 0.035)), with: .color(Color(hex: "D9A873")))
    }
}
