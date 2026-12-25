import SwiftUI

/// The money of six countries. Keep in sync with Compose.
enum WorldMoney: String, CaseIterable {
    case shekel = "ILS", dollar = "USD", euro = "EUR", pound = "GBP", yen = "JPY", franc = "CHF"

    var name: String {
        switch self {
        case .shekel: "שקל"
        case .dollar: "דולר"
        case .euro: "אירו"
        case .pound: "לירה שטרלינג"
        case .yen: "ין"
        case .franc: "פרנק"
        }
    }

    var country: String {
        switch self {
        case .shekel: "ישראל"
        case .dollar: "ארצות הברית"
        case .euro: "צרפת"
        case .pound: "בריטניה"
        case .yen: "יפן"
        case .franc: "שווייץ"
        }
    }

    var symbol: String {
        switch self {
        case .shekel: "₪"
        case .dollar: "$"
        case .euro: "€"
        case .pound: "£"
        case .yen: "¥"
        case .franc: "Fr"
        }
    }

    var picture: String {
        switch self {
        case .shekel: "card_israel"
        case .dollar: "card_usa"
        case .euro: "card_france"
        case .pound: "card_britain"
        case .yen: "card_japan"
        case .franc: "card_switzerland"
        }
    }

    var color: String {
        switch self {
        case .shekel: "2F78C8"
        case .dollar: "4E8F5B"
        case .euro: "C77D2E"
        case .pound: "7A5BA8"
        case .yen: "B8465A"
        case .franc: "2F8C94"
        }
    }

    func text(_ n: Int) -> String { "\(symbol)\(n)" }

    /// An amount in whole units, up to 2999. Only shekels, dollars, euros and yens are exchanged.
    func amount(_ n: Int) -> Reading {
        if self == .shekel { return Money.reading(n * 100) }
        let word = self == .dollar ? "dˈolaʁ" : self == .euro ? "ʔˈeʁo" : "jˈen"
        if n <= 1000 { return Reading(text(n), maleCount(n, one: word, many: word)) }
        if n % 1000 == 0 { return Reading(text(n), "ʔalpˈajim,\(word)") }
        return Reading(text(n), (n < 2000 ? "ʔˈelef,ve" : "ʔalpˈajim,ve") + maleCount(n % 1000, one: word, many: word))
    }

    /// The reading of an amount that `text` wrote.
    static func reading(of text: String) -> Reading? {
        for money in [WorldMoney.dollar, .euro, .yen] where text.hasPrefix(money.symbol) {
            if let n = Int(text.dropFirst()), (1...2999).contains(n) { return money.amount(n) }
        }
        return nil
    }
}

/// One line of the board: how many agorot `per` units cost. A counter buys from the customer for `buy` and sells for `sell`.
struct ExchangeRate {
    static let buyWord = "קנייה", sellWord = "מכירה"

    let money: WorldMoney
    let sell: Int
    var buy: Int?
    var per = 1

    func shekels(_ n: Int, at agorot: Int? = nil) -> Int { n * (agorot ?? sell) / per / 100 }
    var reading: Reading { money.amount(per) + Money.reading(sell) }
}

/// One round of the currency game.
enum CurrencyTask {
    case postcards(Postcards), exchange(Exchange), shops(WorldShops), rate(RateMove)

    var key: String {
        switch self {
        case .postcards(let round): "\(round.codes):\(round.cards.map(\.rawValue).sorted())"
        case .exchange(let round): "\(round.story.text):\(round.target)"
        case .shops(let round): round.shops.map { $0.money.text($0.price) }.joined(separator: ",")
        case .rate(let round): "\(round.start):\(round.target)"
        }
    }

    static func deal(level: Level) -> [CurrencyTask] {
        let shekels = [1, 2, 5, 10, 20, 50, 100, 200]
        func costs(_ money: WorldMoney, _ price: Int) -> Reading { say(Exchange.itemCosts) + money.amount(price) }
        guard level == .teen else {
            let first: [WorldMoney] = [.shekel, .dollar, .euro, [.pound, .yen, .franc].randomElement()!]
            let second: [WorldMoney] = [.dollar, .euro] + [.shekel, .pound, .yen, .franc].shuffled().prefix(2)
            let dollar = ExchangeRate(money: .dollar, sell: [300, 400].randomElement()!), euro = ExchangeRate(money: .euro, sell: [400, 500].randomElement()!)
            let price = Int.random(in: 4...12), euros = Int.random(in: 3...12), have = euro.shekels(euros)
            return [
                .postcards(Postcards(cards: first.shuffled(), codes: false)),
                .exchange(Exchange(rates: [dollar], question: Exchange.payQuestion, story: costs(.dollar, price), picture: "camera", tag: WorldMoney.dollar.text(price),
                                   money: .shekel, drawer: Array(shekels.prefix(6)), target: dollar.shekels(price), live: true)),
                .postcards(Postcards(cards: second.shuffled(), codes: true)),
                .exchange(Exchange(rates: [euro], question: Exchange.changeQuestion, story: say(Exchange.weHave) + Money.reading(have * 100), picture: "suitcase",
                                   tag: Money.text(have * 100), money: .euro, drawer: [1, 2, 5, 10, 20], target: euros, live: true)),
            ]
        }
        // The counter sells dear and buys cheap.
        let board = [ExchangeRate(money: .dollar, sell: 370, buy: 350), ExchangeRate(money: .euro, sell: 410, buy: 390)]
        func counter(_ buys: Bool) -> CurrencyTask {
            let rate = board.randomElement()!, amount = [50, 100].randomElement()!, buy = rate.buy ?? rate.sell
            return .exchange(Exchange(
                rates: board, question: buys ? Exchange.payerQuestion : Exchange.takerQuestion,
                story: say(buys ? Exchange.customerBuys : Exchange.customerSells) + rate.money.amount(amount), picture: "suitcase", tag: rate.money.text(amount),
                money: .shekel, drawer: shekels, target: rate.shekels(amount, at: buys ? rate.sell : buy), live: false,
                trap: rate.shekels(amount, at: buys ? buy : rate.sell), reason: buys ? Exchange.sellRate : Exchange.buyRate, buyColumn: !buys))
        }
        let abroad = Bool.random()
            ? ExchangeRate(money: .dollar, sell: Int.random(in: 32...38) * 10) : ExchangeRate(money: .yen, sell: 250, per: 100)
        let price = (abroad.money == .dollar ? [20, 30, 40, 50] : [400, 600, 800, 1000]).randomElement()!
        let drop = Bool.random()
        return [
            .postcards(Postcards(cards: WorldMoney.allCases.shuffled(), codes: true)),
            .exchange(Exchange(rates: [abroad], question: Exchange.payQuestion, story: costs(abroad.money, price), picture: "camera", tag: abroad.money.text(price),
                               money: .shekel, drawer: shekels, target: abroad.shekels(price), live: false)),
            counter(true),
            .shops(.deal()),
            counter(false),
            .rate(RateMove(start: drop ? 400 : 330, target: (drop ? [330, 340, 350, 360] : [370, 380, 390, 400]).randomElement()!)),
        ]
    }
}

struct CurrencyGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [CurrencyTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "CURRENCY:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    CurrencyTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: CurrencyTask) -> some View {
        switch task {
        case .postcards(let round): PostcardBoard(s: s, round: round, total: rounds.count)
        case .exchange(let round): ExchangeBoard(s: s, round: round, total: rounds.count)
        case .shops(let round): WorldShopsBoard(s: s, round: round, total: rounds.count)
        case .rate(let round): RateMoveBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

/// A picture that fills its place and is cut at the edges.
private func cover(_ name: String) -> some View {
    Color.clear.overlay { if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFill() } }.clipped()
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

/// A foreign note is a colored paper with its value and symbol, and not a copy of the real one.
private struct ForeignNote: View {
    let money: WorldMoney
    let text: String
    let width: CGFloat

    var body: some View {
        let height = width * 0.56, shape = RoundedRectangle(cornerRadius: height * 0.14)
        ZStack {
            shape.fill(Color(hex: money.color)).shadow(color: .black.opacity(0.2), radius: 0, y: height * 0.04)
            Circle().fill(.white.opacity(0.2)).frame(width: height * 0.72)
            shape.strokeBorder(.white.opacity(0.55), lineWidth: height * 0.03).padding(.horizontal, width * 0.05).padding(.vertical, height * 0.1)
            label(text, width * (text.count > 3 ? 0.22 : 0.3), .white).lineLimit(1).fixedSize()
        }
        .frame(width: width, height: height)
    }
}

/// One coin or note of `value` whole units.
private struct WorldPiece: View {
    let money: WorldMoney
    let value: Int
    let width: CGFloat

    var body: some View {
        if money == .shekel { MoneyPiece(value: value * 100, unit: width * 0.6) } else { ForeignNote(money: money, text: money.text(value), width: width) }
    }
}

/// The dark board of the exchange counter. `lit` is the column that the hint points at: true for buying.
private struct RateBoard: View {
    @ObservedObject var s: GameSession
    let rates: [ExchangeRate]
    var lit: Bool?

    var body: some View {
        let two = rates.contains { $0.buy != nil }
        // Three columns are narrow on a phone, and a single rate is the headline of the board.
        let size: CGFloat = two ? 17 : rates.count == 1 ? 27 : 20
        VStack(spacing: 6) {
            if two {
                HStack(spacing: 6) {
                    cell(ExchangeRate.sellWord, 14, lit == false)
                    cell(ExchangeRate.buyWord, 14, lit == true)
                    cell(" ", 14, false)
                }
            }
            ForEach(Array(rates.enumerated()), id: \.offset) { _, rate in
                Button { s.reader.preview(rate.reading) } label: {
                    HStack(spacing: 6) {
                        cell(Money.text(rate.sell), size, lit == false)
                        if let buy = rate.buy { cell(Money.text(buy), size, lit == true) }
                        cell(rate.money.text(rate.per), size, false)
                    }
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(rate.reading) }))
            }
        }
        .padding(10).frame(maxWidth: .infinity).accessibilityElement(children: .contain).accessibilityIdentifier("board")
    }

    private func cell(_ text: String, _ size: CGFloat, _ bright: Bool) -> some View {
        label(text, size, bright ? .white : Color(hex: "FFE36B")).lineLimit(1).minimumScaleFactor(0.6).padding(.vertical, 3).frame(maxWidth: .infinity)
            .background(Color(hex: bright ? "E79D13" : "343A46"), in: RoundedRectangle(cornerRadius: 6))
    }
}

private let boardShape = RoundedRectangle(cornerRadius: 16)

// MARK: - Postcards

/// Postcards from the world. The player puts the money of every country on its postcard, by its symbol or by its international code.
struct Postcards {
    static let question = "איך משלמים כאן?", allMatched = "טסנו סביב העולם!"

    let cards: [WorldMoney]
    let codes: Bool
    let notes: [WorldMoney]
    private(set) var matched = Set<WorldMoney>()

    init(cards: [WorldMoney], codes: Bool) {
        self.cards = cards
        self.codes = codes
        notes = cards.shuffled()
    }

    func label(_ money: WorldMoney) -> String { codes ? money.rawValue : money.symbol }

    mutating func put(_ note: WorldMoney, on card: WorldMoney) -> Bool? {
        guard !matched.contains(note), !matched.contains(card) else { return nil }
        guard note == card else { return false }
        matched.insert(note)
        return matched.count == cards.count ? true : nil
    }
}

private struct PostcardBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Postcards
    let total: Int
    @State private var picked: WorldMoney?
    @State private var missed: WorldMoney?
    @State private var held: WorldMoney?
    @State private var over: WorldMoney?
    @State private var drag = CGSize.zero
    @State private var shake: CGFloat = 0
    @State private var frames = [WorldMoney: CGRect]()

    private var next: WorldMoney? { s.hint && !s.solved ? picked ?? round.notes.first { !round.matched.contains($0) } : nil }

    var body: some View {
        GeometryReader { area in
            let wide = area.size.width > 620, notesInRow = !wide && round.notes.count > 4 ? 3 : round.notes.count
            let noteWidth = max(1, min((area.size.width - 10 * CGFloat(notesInRow - 1)) / CGFloat(notesInRow), 130))
            VStack(spacing: 10) {
                GeometryReader { space in cards(space.size, columns: wide && round.cards.count > 4 ? 3 : 2) }
                if !s.solved {
                    VStack(spacing: 10) {
                        ForEach(lines(round.notes, notesInRow), id: \.self) { line in
                            HStack(spacing: 10) { ForEach(line.reversed(), id: \.self) { note($0, noteWidth) } }.zIndex(line.contains { $0 == held } ? 1 : 0)
                        }
                    }
                    .frame(maxWidth: .infinity).zIndex(1)
                }
            }
        }
        .coordinateSpace(name: "postcards").modifier(HasCards { round.notes.flatMap { [round.matched.contains($0), picked == $0] } })
        .onAppear {
            s.begin(total: total, question: Postcards.question, source: round.codes ? "בכל העולם כותבים את אותן שלוש אותיות" : "לכל מטבע יש סימן", hint: true)
        }
    }

    private func lines(_ all: [WorldMoney], _ size: Int) -> [[WorldMoney]] {
        stride(from: 0, to: all.count, by: size).map { Array(all[$0..<min($0 + size, all.count)]) }
    }

    private func give(_ note: WorldMoney, _ card: WorldMoney) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let before = round.matched.count, result = round.put(note, on: card)
        if result == false {
            missed = note
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? Postcards.allMatched : nil, missName: note.name)
        } else if round.matched.count > before {
            s.reader.preview(note.name)
        }
    }

    private func cards(_ size: CGSize, columns: Int) -> some View {
        let rows = lines(round.cards, columns)
        let limit = max(1, (size.height - 10 * CGFloat(rows.count - 1)) / CGFloat(rows.count))
        let width = max(1, min((size.width - 10 * CGFloat(columns - 1)) / CGFloat(columns), limit * 1.35)), height = min(limit, width)
        return VStack(spacing: 10) {
            ForEach(rows, id: \.self) { row in
                HStack(spacing: 10) { ForEach(row.reversed(), id: \.self) { card($0, width, height) } }
            }
        }
        .frame(width: size.width, height: size.height)
    }

    private func card(_ money: WorldMoney, _ width: CGFloat, _ height: CGFloat) -> some View {
        let done = round.matched.contains(money), shape = RoundedRectangle(cornerRadius: 12)
        let lit = !s.solved && (over == money || next == money || (picked != nil && !done))
        return Button {
            if let picked { give(picked, money) } else { s.reader.preview(money.country) }
        } label: {
            VStack(spacing: 2) {
                ZStack {
                    cover(money.picture).clipShape(RoundedRectangle(cornerRadius: 6))
                    if done { ForeignNote(money: money, text: round.label(money), width: width * 0.5) }
                }
                label(done ? "\(money.country) · \(money.name)" : money.country, 16).lineLimit(1).minimumScaleFactor(0.6).frame(maxWidth: .infinity, alignment: .trailing)
            }
            .padding(7).frame(width: width, height: height).background(.white, in: shape)
            .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : done ? "3FA35B" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(money.country) }))
        .modifier(Placed(space: "postcards") { frames[money] = $0 })
        .accessibilityLabel(money.country).accessibilityIdentifier("card-\(money.rawValue)")
    }

    private func note(_ money: WorldMoney, _ width: CGFloat) -> some View {
        let gone = round.matched.contains(money), lit = picked == money || next == money, shape = RoundedRectangle(cornerRadius: 18)
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("postcards")).onChanged { value in
            if held != money {
                s.pairs.lift()
                s.reader.preview(money.name)
            }
            held = money
            drag = value.translation
            over = frames.first { $0.value.contains(value.location) }?.key
            s.pairs.over("postcards", value.location)
        }.onEnded { value in
            held = nil
            drag = .zero
            over = nil
            if let card = frames.first(where: { $0.value.contains(value.location) })?.key { s.pairs.drop("postcards", value.location) { give(money, card) } }
        }
        return Button {
            guard !s.solved else { return }
            s.pairs.tap("postcards", read: { s.reader.preview(money.name) }, drop: { point in
                if let card = frames.first(where: { $0.value.contains(point) })?.key { give(money, card) }
            }, otherwise: {
                s.dismissHint()
                picked = picked == money ? nil : money
                s.reader.preview(money.name)
            })
        } label: {
            ForeignNote(money: money, text: round.label(money), width: width * 0.88).frame(width: width, height: width * 0.66).carried(held == money, drag).background(.white, in: shape)
                .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(money.name) }))
        .teaches("card", !s.solved && !gone, (0.5, 0.4), (0.5, -1.2)).modifier(Shake(amount: missed == money ? shake : 0))
        .zIndex(held == money ? 1 : 0).opacity(gone ? 0 : 1).allowsHitTesting(!gone).accessibilityHidden(gone)
        .accessibilityLabel(money.name).accessibilityIdentifier("note-\(money.rawValue)")
    }
}

// MARK: - The exchange counter

/// The player reads the rate and puts the right money on the tray, and the round ends by itself on the right sum. With `live` the tray shows
/// its worth in the other money. The sum of the wrong column is a `trap`, which is a miss with a `reason`.
struct Exchange {
    static let payQuestion = "שלמו בשקלים", changeQuestion = "החליפו לאירו", payerQuestion = "כמה הוא משלם?", takerQuestion = "כמה הוא מקבל?"
    static let itemCosts = "המחיר:", weHave = "יש לנו", customerBuys = "הלקוח קונה", customerSells = "הלקוח מוכר"
    static let sellRate = "הדלפק מוכר לו", buyRate = "הדלפק קונה ממנו"
    static let room = 14

    let rates: [ExchangeRate]
    let question: String
    let story: Reading
    let picture, tag: String
    let money: WorldMoney
    let drawer: [Int]
    let target: Int
    let live: Bool
    var trap: Int?
    var reason: String?
    var buyColumn: Bool?
    var tray = [Int]()

    var sum: Int { tray.reduce(0, +) }
    private var settled: Bool? { sum == target ? true : nil }
    /// The sum of the wrong column can also be on the way to the right one, so it is a miss only when it stays on the tray.
    var trapped: Bool { sum == trap }

    mutating func put(_ value: Int) -> Bool? {
        guard drawer.contains(value), tray.count < Self.room, sum != target else { return nil }
        tray = (tray + [value]).sorted(by: >)
        return settled
    }

    mutating func takeBack(_ place: Int) -> Bool? {
        guard tray.indices.contains(place) else { return nil }
        tray.remove(at: place)
        return settled
    }

    var next: Int? { drawer.filter { $0 <= target - sum }.max() }

    /// The sum on the tray and, when it is a whole amount, its worth in the other money.
    var sumText: String {
        let own = money.amount(max(sum, 1)).text, rate = rates[0]
        guard live else { return own }
        if money != .shekel { return "\(own) = \u{200E}\(Money.text(rate.shekels(sum) * 100))" }
        return sum * 100 % rate.sell == 0 ? "\(own) = \u{200E}\(rate.money.text(sum * 100 / rate.sell))" : own
    }
}

private struct ExchangeBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Exchange
    let total: Int
    @State private var slipped = false
    @State private var shake: CGFloat = 0
    @State private var held: Int?
    @State private var over = false
    @State private var drag = CGSize.zero
    @State private var trayFrame = CGRect.zero

    var body: some View {
        GeometryReader { area in
            let two = round.rates[0].buy != nil, top = max(1, (area.size.height - 170) * 0.54)
            VStack(spacing: 8) {
                HStack(spacing: 10) {
                    RateBoard(s: s, rates: round.rates, lit: s.hint || slipped || s.solved ? round.buyColumn : nil)
                        .frame(maxHeight: .infinity).background(Color(hex: "20242C"), in: boardShape)
                        .frame(width: max(1, (area.size.width - 10) * (two ? 0.6 : 0.53)))
                    offer
                }
                .frame(height: top)
                tray
                if !s.solved { drawer(area.size.width).zIndex(1) }
            }
        }
        .coordinateSpace(name: "exchange")
        .onAppear {
            s.begin(total: total, question: round.question, source: "שערי תרגול בלבד, לא השער של היום", hint: true, narration: [round.story])
            s.onNumber = { if round.drawer.indices.contains($0) { pay(round.drawer[$0]) } }
        }
        .task(id: round.tray) {
            guard round.trapped, !s.solved else { return }
            try? await Task.sleep(for: .seconds(2.5))
            if !Task.isCancelled { settle(false) }
        }
    }

    private func settle(_ result: Bool?) {
        guard let result else { return }
        if !result {
            slipped = true
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(result, completionName: result ? round.money.text(round.target) : nil, missName: round.reason)
    }

    private func pay(_ value: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let before = round.tray.count, result = round.put(value)
        if result == nil && round.tray.count > before { s.reader.preview(round.money.amount(value)) }
        settle(result)
    }

    /// What is exchanged, with its price tag.
    private var offer: some View {
        Button { s.reader.preview(round.story) } label: {
            VStack(spacing: 4) {
                label(round.story.text, 18).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center)
                art(round.picture).frame(maxWidth: .infinity, maxHeight: .infinity)
                label(round.tag, 24).lineLimit(1).padding(.horizontal, 14).background(Color(hex: "FFE36B"), in: RoundedRectangle(cornerRadius: 8))
            }
            .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).background(.white, in: boardShape)
            .overlay(boardShape.strokeBorder(Color(hex: "DFD5BF"), lineWidth: 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.story) })).accessibilityIdentifier("story")
    }

    private var tray: some View {
        GeometryReader { area in
            let width: CGFloat = round.tray.count > 6 ? 66 : 84, columns = max(1, Int((area.size.width - 30) / (width + 6)))
            let rows = stride(from: 0, to: round.tray.count, by: columns).map { Array($0..<min($0 + columns, round.tray.count)) }
            ZStack(alignment: .bottomLeading) {
                RoundedRectangle(cornerRadius: 22).fill(Color(hex: over ? "E79D13" : "8A5B36"))
                RoundedRectangle(cornerRadius: 18).fill(Color(hex: "2F6F62")).padding(5)
                VStack(spacing: 4) {
                    ForEach(rows, id: \.self) { row in
                        HStack(spacing: 6) {
                            ForEach(row.reversed(), id: \.self) { place in
                                let value = round.tray[place]
                                Button {
                                    guard !s.solved else { return }
                                    s.dismissHint()
                                    settle(round.takeBack(place))
                                } label: { WorldPiece(money: round.money, value: value, width: width) }
                                .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.money.amount(value)) }))
                                .accessibilityLabel(round.money.text(value)).accessibilityIdentifier("placed-\(place)")
                            }
                        }
                    }
                }
                .frame(width: area.size.width, height: area.size.height)
                if !round.tray.isEmpty {
                    label(round.sumText, 19, round.sum > round.target ? Color(hex: "B53A24") : .ink).lineLimit(1)
                        .padding(.horizontal, 8).padding(.vertical, 2).background(.white, in: RoundedRectangle(cornerRadius: 10)).padding(13)
                        .allowsHitTesting(false).accessibilityIdentifier("sum")
                }
            }
            .onAppear { trayFrame = area.frame(in: .named("exchange")) }
            .onChange(of: area.frame(in: .named("exchange"))) { _, frame in trayFrame = frame }
        }
        .modifier(Shake(amount: shake)).accessibilityElement(children: .contain).accessibilityIdentifier("tray")
    }

    private func drawer(_ space: CGFloat) -> some View {
        let count = round.drawer.count, columns = count > 5 && space < 620 ? (count + 1) / 2 : count
        let width = max(1, min((space - 8 * CGFloat(columns - 1)) / CGFloat(columns), 112))
        let rows = stride(from: 0, to: count, by: columns).map { Array(round.drawer[$0..<min($0 + columns, count)]) }
        return VStack(spacing: 8) {
            ForEach(rows, id: \.self) { row in
                HStack(spacing: 8) { ForEach(row.reversed(), id: \.self) { cash($0, width) } }.zIndex(row.contains { $0 == held } ? 1 : 0)
            }
        }
        .frame(maxWidth: .infinity)
    }

    private func cash(_ value: Int, _ width: CGFloat) -> some View {
        let shape = RoundedRectangle(cornerRadius: 18), lit = s.hint && round.next == value, reading = round.money.amount(value)
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("exchange")).onChanged { move in
            if held != value { s.reader.preview(reading) }
            held = value
            drag = move.translation
            over = trayFrame.contains(move.location)
        }.onEnded { move in
            held = nil
            drag = .zero
            over = false
            if trayFrame.contains(move.location) { pay(value) }
        }
        return Button { pay(value) } label: {
            WorldPiece(money: round.money, value: value, width: min(width * 0.84, 92)).frame(width: width, height: min(width * 0.72, 70)).carried(held == value, drag).background(.white, in: shape)
                .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(reading) }))
        .teaches("card", !s.solved, (0.5, 0.4), (0.5, -1.2)).zIndex(held == value ? 1 : 0)
        .accessibilityLabel(reading.text).accessibilityIdentifier("cash-\(value)")
    }
}

// MARK: - Three shops

/// One shop abroad, and the price of the camera there.
struct WorldShop: Hashable {
    let money: WorldMoney
    let price: Int
}

/// The same camera in three countries. The player taps the shops from cheap to dear, and every right one shows its price in shekels.
struct WorldShops {
    static let question = "סדרו מהזול ליקר", cheaper = "יש זול יותר", inOrder = "מהזול ליקר!"

    let rates: [ExchangeRate]
    let shops: [WorldShop]
    private(set) var chosen = [WorldShop]()

    init(rates: [ExchangeRate], shops: [WorldShop]) {
        self.rates = rates
        self.shops = shops
    }

    static func deal() -> WorldShops {
        while true {
            let round = WorldShops(
                rates: [ExchangeRate(money: .dollar, sell: Int.random(in: 32...38) * 10), ExchangeRate(money: .euro, sell: Int.random(in: 39...44) * 10),
                        ExchangeRate(money: .yen, sell: 250, per: 100)],
                shops: [WorldShop(money: .dollar, price: [10, 20].randomElement()!), WorldShop(money: .euro, price: [10, 20].randomElement()!),
                        WorldShop(money: .yen, price: [1200, 1600, 2000, 2800].randomElement()!)].shuffled())
            let prices = round.order.map(round.shekels)
            if zip(prices, prices.dropFirst()).allSatisfy({ $1 - $0 >= 3 }) { return round }
        }
    }

    func shekels(_ shop: WorldShop) -> Int { rates.first { $0.money == shop.money }?.shekels(shop.price) ?? 0 }
    var order: [WorldShop] { shops.sorted { shekels($0) < shekels($1) } }

    mutating func choose(_ shop: WorldShop) -> Bool? {
        guard !chosen.contains(shop) else { return nil }
        guard shop == order[chosen.count] else { return false }
        chosen.append(shop)
        return chosen.count == shops.count ? true : nil
    }
}

private struct WorldShopsBoard: View {
    @ObservedObject var s: GameSession
    @State var round: WorldShops
    let total: Int
    @State private var wrong: WorldShop?
    @State private var shake: CGFloat = 0

    var body: some View {
        GeometryReader { area in
            let rates = RateBoard(s: s, rates: round.rates)
            if area.size.width > 620 {
                HStack(spacing: 14) {
                    stands
                    rates.frame(maxHeight: .infinity).background(Color(hex: "20242C"), in: boardShape).frame(width: 230)
                }
            } else {
                VStack(spacing: 10) {
                    rates.background(Color(hex: "20242C"), in: boardShape)
                    stands
                }
            }
        }
        .onAppear {
            s.begin(total: total, question: WorldShops.question, source: "אותה מצלמה בשלוש מדינות. שערי תרגול בלבד", hint: true)
            s.onNumber = { if round.shops.indices.contains($0) { choose(round.shops[$0]) } }
        }
    }

    private var stands: some View { VStack(spacing: 10) { ForEach(round.shops, id: \.self) { stand($0) } } }

    private func choose(_ shop: WorldShop) {
        guard !s.solved else { return }
        s.dismissHint()
        let before = round.chosen.count, result = round.choose(shop)
        if result == false {
            wrong = shop
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? WorldShops.inOrder : nil, missName: WorldShops.cheaper)
        } else if round.chosen.count > before {
            s.reader.preview(Money.reading(round.shekels(shop) * 100))
        }
    }

    private func stand(_ shop: WorldShop) -> some View {
        let place = round.chosen.firstIndex(of: shop), reading = shop.money.amount(shop.price)
        let lit = s.hint && !s.solved && round.chosen.count < round.shops.count && round.order[round.chosen.count] == shop
        return Button { choose(shop) } label: {
            HStack(spacing: 0) {
                VStack(spacing: 3) {
                    label(reading.text, 23).lineLimit(1).minimumScaleFactor(0.7).frame(maxWidth: .infinity).background(Color(hex: "FFE36B"), in: RoundedRectangle(cornerRadius: 8))
                    if place != nil { label(Money.text(round.shekels(shop) * 100), 21, Color(hex: "1E6B36")) }
                }
                .padding(6).frame(width: 112)
                GeometryReader { area in
                    ZStack(alignment: .topTrailing) {
                        cover(shop.money.picture)
                        art("camera").frame(height: area.size.height * 0.62).frame(width: area.size.width, height: area.size.height, alignment: .bottom)
                        if let place {
                            label("\(place + 1)", 20, .white).padding(.horizontal, 11).padding(.vertical, 2).background(Color(hex: "3FA35B"), in: Capsule()).padding(8)
                        }
                    }
                }
            }
            .background(.white).clipShape(boardShape)
            .overlay(boardShape.strokeBorder(Color(hex: lit ? "E79D13" : place != nil ? "3FA35B" : "DFD5BF"), lineWidth: lit || place != nil ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(reading) })).modifier(Shake(amount: wrong == shop ? shake : 0))
        .accessibilityLabel("\(shop.money.country) \(reading.text)").accessibilityIdentifier("shop-\(shop.money.rawValue)")
    }
}

// MARK: - A rate that moves

/// A bag costs 100 dollars. The player moves the rate until the bag costs the wanted shekels, and sees when the shekel gets stronger.
struct RateMove {
    static let question = "הזיזו את השער", shouldCost = "צריכה לעלות", stronger = "השקל התחזק!", weaker = "השקל נחלש!"
    static let low = 300, high = 430

    let start, target: Int
    private(set) var rate: Int

    init(start: Int, target: Int) {
        self.start = start
        self.target = target
        rate = start
    }

    mutating func move(to agorot: Int) { rate = min(Self.high, max(Self.low, Int((Double(agorot) / 10).rounded()) * 10)) }
    var settled: Bool { rate == target }
    var done: String { target < start ? Self.stronger : Self.weaker }
    static func part(_ rate: Int) -> CGFloat { CGFloat(rate - low) / CGFloat(high - low) }
}

private struct RateMoveBoard: View {
    @ObservedObject var s: GameSession
    @State var round: RateMove
    let total: Int

    var body: some View {
        // A solved round that is shown again starts from the wanted rate.
        let rate = s.solved ? round.target : round.rate, wish = say(RateMove.shouldCost) + Money.reading(round.target * 100)
        VStack(spacing: 12) {
            HStack(spacing: 10) {
                VStack(spacing: 10) {
                    Button { s.reader.preview(wish) } label: {
                        label("\(RateMove.shouldCost)\n\(Money.text(round.target * 100))", 23).multilineTextAlignment(.center).padding(8).frame(maxWidth: .infinity)
                            .background(Color(hex: "FFF7D6"), in: RoundedRectangle(cornerRadius: 12))
                            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color(hex: "E4C768"), lineWidth: 2))
                    }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(wish) })).accessibilityIdentifier("wish")
                    RateBoard(s: s, rates: [ExchangeRate(money: .dollar, sell: rate)]).frame(maxHeight: .infinity).background(Color(hex: "20242C"), in: boardShape)
                }
                VStack(spacing: 4) {
                    label("$100", 24).padding(.horizontal, 14).background(Color(hex: "FFE36B"), in: RoundedRectangle(cornerRadius: 8))
                    art("suitcase").frame(maxWidth: .infinity, maxHeight: .infinity)
                    label(Money.text(rate * 100), 36, Color(hex: rate == round.target ? "2E8B45" : "B53A24")).accessibilityIdentifier("price")
                }
                .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).background(.white, in: boardShape)
                .overlay(boardShape.strokeBorder(Color(hex: "DFD5BF"), lineWidth: 2))
            }
            HStack(spacing: 8) {
                step(-10)
                slider(rate)
                step(10)
            }
            .frame(height: 76)
        }
        .onAppear {
            s.begin(total: total, question: RateMove.question,
                    source: round.target < round.start ? "פחות שקלים לדולר: השקל חזק יותר" : "יותר שקלים לדולר: השקל חלש יותר", hint: true,
                    narration: [wish])
        }
    }

    private func settle() {
        guard !s.solved else { return }
        if round.settled { s.answer(true, completionName: round.done) } else { s.reader.preview(Money.reading(round.rate)) }
    }

    private func step(_ by: Int) -> some View {
        let lit = s.hint && !s.solved && (round.target > round.rate) == (by > 0)
        return Button {
            guard !s.solved else { return }
            s.dismissHint()
            round.move(to: round.rate + by)
            settle()
        } label: {
            label(by > 0 ? "+" : "−", 30, .white).frame(width: 54, height: 54).background(Color(hex: lit ? "E79D13" : "2F78C8"), in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(Money.reading(round.rate + by)) })).accessibilityIdentifier(by > 0 ? "up" : "down")
    }

    /// Cheap dollars are on the left and dear ones on the right.
    private func slider(_ rate: Int) -> some View {
        GeometryReader { area in
            let edge: CGFloat = 20, wide = max(1, area.size.width - edge * 2), middle = area.size.height / 2
            ZStack {
                Canvas { ctx, _ in
                    ctx.fill(Path(roundedRect: CGRect(x: edge, y: middle - 6, width: wide, height: 12), cornerRadius: 6), with: .color(Color(hex: "D9D2C0")))
                    ctx.fill(Path(roundedRect: CGRect(x: edge, y: middle - 6, width: wide * RateMove.part(rate), height: 12), cornerRadius: 6), with: .color(Color(hex: "4E8F5B")))
                    for value in stride(from: RateMove.low, through: RateMove.high, by: 10) {
                        ctx.fill(Path(ellipseIn: CGRect(x: edge + wide * RateMove.part(value) - 2, y: middle - 2, width: 4, height: 4)), with: .color(.white.opacity(0.4)))
                    }
                    ctx.fill(Path(CGRect(x: edge + wide * RateMove.part(round.start) - 1.5, y: middle - 24, width: 3, height: 48)), with: .color(Color(hex: "7C8794")))
                }
                Circle().fill(Color(hex: "E79D13")).overlay(Circle().fill(.white).padding(11)).shadow(radius: 2, y: 2)
                    .frame(width: 40, height: 40).position(x: edge + wide * RateMove.part(rate), y: middle)
            }
            .contentShape(Rectangle())
            .teaches("rate", !s.solved) { _ in
                let from = CGPoint(x: edge + wide * RateMove.part(round.start), y: middle)
                return [from, CGPoint(x: from.x + wide * 0.18, y: middle), CGPoint(x: from.x - wide * 0.12, y: middle)]
            }
            .gesture(DragGesture(minimumDistance: 2).onChanged { value in
                guard !s.solved else { return }
                s.dismissHint()
                round.move(to: RateMove.low + Int((value.location.x - edge) / wide * CGFloat(RateMove.high - RateMove.low)))
            }.onEnded { _ in settle() })
        }
        .accessibilityElement().accessibilityLabel(Money.text(rate)).accessibilityIdentifier("rate")
    }
}
