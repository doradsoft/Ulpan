import SwiftUI

/// Orders that come in the same round. The ones of `plain` show the number, and the others show as many things.
enum ReelGroup: Equatable {
    case few, ten, teens, plain
}

/// A number that is missing next to a word. `masculine` is the form of the number. Keep everything here in sync with Compose.
struct ReelOrder {
    /// The numbers as they stand next to a noun. 8 is left out, because without niqqud both of its forms look the same.
    static let male = [1: "אחד", 2: "שני", 3: "שלושה", 4: "ארבעה", 5: "חמישה", 6: "שישה", 7: "שבעה", 9: "תשעה", 10: "עשרה", 12: "שנים עשר", 13: "שלושה עשר", 14: "ארבעה עשר", 15: "חמישה עשר", 16: "שישה עשר", 17: "שבעה עשר"]
    static let female = [1: "אחת", 2: "שתי", 3: "שלוש", 4: "ארבע", 5: "חמש", 6: "שש", 7: "שבע", 9: "תשע", 10: "עשר", 12: "שתים עשרה", 13: "שלוש עשרה", 14: "ארבע עשרה", 15: "חמש עשרה", 16: "שש עשרה", 17: "שבע עשרה"]

    let number: Int, masculine: Bool, picture: String
    var before: String?, after: String?
    let group: ReelGroup

    init(_ number: Int, _ masculine: Bool, _ picture: String, before: String? = nil, after: String? = nil, _ group: ReelGroup) {
        self.number = number
        self.masculine = masculine
        self.picture = picture
        self.before = before
        self.after = after
        self.group = group
    }

    var forms: [String] { [Self.male[number]!, Self.female[number]!] }
    var answer: String { forms[masculine ? 0 : 1] }
    var parts: [String] { [before, answer, after].compactMap { $0 } }
    var text: String { parts.joined(separator: " ") }
    var said: Reading? {
        let all = parts.compactMap { Reading.lookup($0) }
        return all.dropFirst().reduce(all.first) { said, next in said.map { $0 + next } }
    }

    /// The words on the reel: this number and one next to it, in both forms. It never starts at the answer.
    func words() -> [String] {
        let other = [number + 1, number - 1].filter { Self.male[$0] != nil && Self.female[$0] != nil && ($0 > 10) == (number > 10) }.shuffled()[0]
        let words = [number, other].flatMap { [Self.male[$0]!, Self.female[$0]!] }.shuffled()
        return words[0] == answer ? words.reversed() : words
    }

    static let all = [
        ReelOrder(1, true, "book", before: "ספר", .few),
        ReelOrder(2, true, "house", after: "בתים", .few),
        ReelOrder(3, true, "apple", after: "תפוחים", .few),
        ReelOrder(4, true, "ball", after: "כדורים", .few),
        ReelOrder(5, true, "balloon", after: "בלונים", .few),
        ReelOrder(1, false, "cookie", before: "עוגייה", .few),
        ReelOrder(2, false, "car", after: "מכוניות", .few),
        ReelOrder(3, false, "banana", after: "בננות", .few),
        ReelOrder(4, false, "cake", after: "עוגות", .few),
        ReelOrder(5, false, "candy", after: "סוכריות", .few),
        ReelOrder(5, true, "pencil", after: "עפרונות", .ten),
        ReelOrder(6, true, "key", after: "מפתחות", .ten),
        ReelOrder(7, true, "fork_meat", after: "מזלגות", .ten),
        ReelOrder(9, true, "chair_kid", after: "כיסאות", .ten),
        ReelOrder(4, true, "window", after: "חלונות", .ten),
        ReelOrder(3, false, "juice", after: "כוסות", .ten),
        ReelOrder(6, false, "egg", after: "ביצים", .ten),
        ReelOrder(7, false, "stone", after: "אבנים", .ten),
        ReelOrder(9, false, "spoon", after: "כפות", .ten),
        ReelOrder(10, false, "tooth", after: "שיניים", .ten),
        ReelOrder(12, true, "book", after: "ספרים", .teens),
        ReelOrder(13, true, "key", after: "מפתחות", .teens),
        ReelOrder(15, true, "orange", after: "תפוזים", .teens),
        ReelOrder(17, true, "ball", after: "כדורים", .teens),
        ReelOrder(12, false, "egg", after: "ביצים", .teens),
        ReelOrder(13, false, "stone", after: "אבנים", .teens),
        ReelOrder(14, false, "spoon", after: "כפות", .teens),
        ReelOrder(16, false, "banana", after: "בננות", .teens),
        ReelOrder(5, false, "bus_side", before: "קו", .plain),
        ReelOrder(4, false, "books", before: "כיתה", .plain),
        ReelOrder(7, false, "book", before: "עמוד", .plain),
        ReelOrder(6, false, "house", before: "דירה", .plain),
        ReelOrder(3, true, "balloon", before: "פי", .plain),
        ReelOrder(4, true, "tree_green", before: "פי", .plain),
        ReelOrder(3, true, "clock", after: "במרץ", .plain),
        ReelOrder(9, true, "leaves", after: "באב", .plain),
    ]
}

/// A machine with a reel of number words, and a button that prints them.
struct ReelMachine {
    static let question = "מה המספר?", countAgain = "סופרים שוב", otherNumber = "מספר אחר", inMale = "זה בזכר", inFemale = "זה בנקבה"

    let orders: [ReelOrder], reels: [[String]]
    /// How many orders were printed.
    private(set) var done = 0
    /// The word that shows, in the reel of this order.
    private(set) var shown = 0
    private(set) var miss = Self.countAgain

    init(_ orders: [ReelOrder]) {
        self.orders = orders
        reels = orders.map { $0.words() }
    }

    init(_ group: ReelGroup, _ count: Int) {
        // Both forms are needed in every round.
        let some = ReelOrder.all.filter { $0.group == group }.shuffled(), men = some.filter(\.masculine), women = some.filter { !$0.masculine }
        self.init((Array(men.prefix(count / 2)) + Array(women.prefix(count - count / 2))).shuffled())
    }

    var order: ReelOrder { orders[min(done, orders.count - 1)] }
    var reel: [String] { reels[min(done, orders.count - 1)] }

    mutating func turn(_ by: Int) -> String {
        shown = ((shown + by) % reel.count + reel.count) % reel.count
        return reel[shown]
    }

    mutating func stamp() -> Bool? {
        let word = reel[shown]
        guard word == order.answer else {
            miss = order.forms.contains(word) ? (order.masculine ? Self.inMale : Self.inFemale) : order.group == .plain ? Self.otherNumber : Self.countAgain
            return false
        }
        done += 1
        if done == orders.count { return true }
        shown = 0
        return nil
    }
}

enum GenderTask {
    case sort(MelachotSort), reel(ReelMachine)

    static let sorting = MelachotSorting(question: "זכר או נקבה?", source: "התואר שמתאים למילה מגלה את המין שלה", done: "הכול במקום!", miss: "מין אחר")
    static let places = [MelachotThing("זכר", "kid_boy"), MelachotThing("נקבה", "kid_girl"), MelachotThing("גם וגם", "kids")]
    static let simple = [[
        MelachotThing("ספר", "book", said: "ספר גדול"),
        MelachotThing("תפוח", "apple", said: "תפוח אדום"),
        MelachotThing("כדור", "ball", said: "כדור חדש"),
        MelachotThing("כלב", "dog", said: "כלב קטן"),
        MelachotThing("בית", "house", said: "בית יפה"),
        MelachotThing("בלון", "balloon", said: "בלון אדום")
    ], [
        MelachotThing("בננה", "banana", said: "בננה צהובה"),
        MelachotThing("מכונית", "car", said: "מכונית חדשה"),
        MelachotThing("עוגה", "cake", said: "עוגה טעימה"),
        MelachotThing("פרה", "cow", said: "פרה גדולה"),
        MelachotThing("סוכרייה", "candy", said: "סוכרייה קטנה"),
    ]]
    static let tricky = [[
        MelachotThing("גרב", "sock", said: "גרב חדש"),
        MelachotThing("מזלג", "fork_meat", said: "מזלג נקי"),
        MelachotThing("משקפיים", "glasses", said: "משקפיים חדשים"),
        MelachotThing("מכנסיים", "pants", said: "מכנסיים ארוכים"),
        MelachotThing("אופניים", "bicycle", said: "אופניים מהירים"),
        MelachotThing("צומת", "place_junction", said: "צומת מרכזי")
    ], [
        MelachotThing("כוס", "glass_full", said: "כוס מלאה"),
        MelachotThing("עין", "eye", said: "עין פקוחה"),
        MelachotThing("יד", "hand", said: "יד ימנית"),
        MelachotThing("אבן", "stone", said: "אבן כבדה"),
        MelachotThing("אש", "flame", said: "אש חמה"),
        MelachotThing("שן", "tooth", said: "שן לבנה")
    ], [
        MelachotThing("סכין", "kitchen_knife", said: "סכין חד או חדה"),
        MelachotThing("שמש", "sun", said: "שמש חם או חמה"),
        MelachotThing("רוח", "wind", said: "רוח חזק או חזקה"),
        MelachotThing("מטבע", "coin", said: "מטבע קטן או קטנה"),
    ]]

    var key: String {
        switch self {
        case .sort(let round): round.cards.map(\.thing.name).joined(separator: ",")
        case .reel(let round): round.orders.map { "\($0.number)\($0.picture)" }.joined(separator: ",")
        }
    }

    static func deal(level: Level) -> [GenderTask] {
        func sort(_ things: [[MelachotThing]]) -> GenderTask {
            let cards = things.indices.flatMap { i in things[i].map { MelachotCard(thing: $0, place: i) } }
            return .sort(MelachotSort(sorting, Array(places.prefix(things.count)), cards.shuffled()))
        }
        if level == .teen { return [.reel(ReelMachine(.teens, 4)), sort(tricky.map { Array($0.shuffled().prefix(2)) }), .reel(ReelMachine(.plain, 4)), .reel(ReelMachine(.teens, 3)), .reel(ReelMachine(.plain, 4))] }
        let things = (level == .big ? Array(tricky.prefix(2)) : simple).map { $0.shuffled() }, group: ReelGroup = level == .big ? .ten : .few
        return [sort(things.map { Array($0.prefix(3)) }), .reel(ReelMachine(group, 3)), sort(things.map { Array($0.dropFirst(3)) }), .reel(ReelMachine(group, 4))]
    }
}

struct GenderGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [GenderTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "GENDER_NUMBERS:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    GenderTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: GenderTask) -> some View {
        switch task {
        case .sort(let round): MelachotSortBoard(s: s, round: round, total: rounds.count)
        case .reel(let round): ReelBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private struct ReelBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ReelMachine
    let total: Int
    @State private var turned: CGFloat = 0
    @State private var steps = 0
    @State private var shake: CGFloat = 0

    private var order: ReelOrder { round.order }
    private var word: String { s.solved ? order.answer : round.reel[round.shown] }

    var body: some View {
        VStack(spacing: 10) {
            VStack(spacing: 10) {
                GeometryReader { area in tray(area.size).frame(width: area.size.width, height: area.size.height) }
                    .padding(8).background(Color(hex: "FFF6DC"), in: RoundedRectangle(cornerRadius: 20))
                    .accessibilityElement(children: .ignore).accessibilityLabel("\(order.number)")
                HStack(spacing: 8) {
                    if let after = order.after { name(after) }
                    VStack(spacing: 4) {
                        arrow("▲", -1, "up")
                        window
                        arrow("▼", 1, "down")
                    }
                    if let before = order.before { name(before) }
                }
                .frame(height: 174)
            }
            .padding(12).background(Color(hex: "D9544A"), in: RoundedRectangle(cornerRadius: 28))
            HStack(spacing: 8) {
                receipts
                if !s.solved {
                    Button(action: stamp) { label("מדפיסים", 22, .white).frame(width: 120, height: 64).background(Color(hex: "3F8F46"), in: RoundedRectangle(cornerRadius: 20)) }
                        .buttonStyle(AnswerStyle(preview: {})).accessibilityIdentifier("print")
                }
            }
            .frame(height: 76)
        }
        .onAppear { s.begin(total: total, question: ReelMachine.question, source: "מסובבים את הגלגל, ואז מדפיסים", hint: true) }
    }

    @ViewBuilder private func tray(_ size: CGSize) -> some View {
        if order.group == .plain {
            let side = max(1, min(size.height * 0.8, size.width * 0.42, 170))
            HStack(spacing: 20) {
                art(order.picture).frame(width: side, height: side)
                label("\(order.number)", 84)
            }
        } else {
            let count = order.number
            let room = { (columns: Int) in min(size.width / CGFloat(columns), size.height / CGFloat((count + columns - 1) / columns)) }
            let columns = (1...count).max { room($0) < room($1) } ?? 1
            let side = max(1, min(room(columns), 120))
            VStack(spacing: 0) {
                ForEach(Array(stride(from: 0, to: count, by: columns)), id: \.self) { first in
                    HStack(spacing: 0) { ForEach(first..<min(first + columns, count), id: \.self) { _ in art(order.picture).padding(side * 0.06).frame(width: side, height: side) } }
                }
            }
        }
    }

    private var window: some View {
        let shape = RoundedRectangle(cornerRadius: 14), reel = round.reel, now = reel.firstIndex(of: word) ?? 0
        return Button { s.reader.preview(word) } label: {
            GeometryReader { area in
                ForEach(-1...1, id: \.self) { i in
                    label(reel[(now + i + reel.count) % reel.count], 26).lineLimit(1).padding(.horizontal, 6)
                        .frame(width: area.size.width, height: area.size.height).offset(y: area.size.height * 0.62 * (CGFloat(i) + turned)).opacity(1 - min(1, abs(Double(i) + Double(turned)) * 0.7))
                }
            }
            .background(.white).clipShape(shape).overlay(shape.strokeBorder(Color(hex: s.hint && word == order.answer ? "5FAE4B" : "3F4757"), lineWidth: 4))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(DragGesture(minimumDistance: 8).onChanged { move in
            let now = Int((move.translation.height / 44).rounded(.towardZero))
            if now != steps {
                turn(now > steps ? -1 : 1)
                steps = now
            }
        }.onEnded { _ in steps = 0 }), preview: { s.reader.preview(word) }))
        .teaches("reel", !s.solved, (0.5, 0.8), (0.5, 0.2)).modifier(Shake(amount: shake)).accessibilityLabel(word).accessibilityIdentifier("reel")
    }

    private func arrow(_ sign: String, _ by: Int, _ id: String) -> some View {
        Button { turn(by) } label: { label(sign, 20, .white).frame(maxWidth: .infinity).frame(height: 44).background(Color(hex: "B23B33"), in: RoundedRectangle(cornerRadius: 12)) }
            .buttonStyle(AnswerStyle(preview: {})).accessibilityIdentifier(id)
    }

    private func name(_ text: String) -> some View {
        Button { s.reader.preview(text) } label: { label(text, 24).lineLimit(1).frame(maxWidth: .infinity).frame(height: 72).background(Color(hex: "FFE9B0"), in: RoundedRectangle(cornerRadius: 14)) }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(text) }))
    }

    /// The words that were printed, from the right.
    private var receipts: some View {
        let printed = Array(round.orders.prefix(s.solved ? round.orders.count : round.done))
        return VStack(spacing: 6) {
            ForEach(Array(stride(from: 0, to: printed.count, by: 2)), id: \.self) { first in
                HStack(spacing: 6) {
                    ForEach(Array((first..<min(first + 2, printed.count)).reversed()), id: \.self) { i in
                        Button { say(printed[i]) } label: { label(printed[i].text, 15).lineLimit(1).padding(.horizontal, 8).padding(.vertical, 5).background(.white, in: RoundedRectangle(cornerRadius: 10)) }
                            .buttonStyle(AnswerStyle(preview: { say(printed[i]) }))
                    }
                }
            }
        }
        .frame(maxWidth: .infinity)
    }

    private func say(_ order: ReelOrder) { if let said = order.said { s.reader.preview(said) } }

    private func turn(_ by: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        s.reader.preview(round.turn(by))
        turned = CGFloat(by)
        withAnimation(.spring(response: 0.35, dampingFraction: 0.6)) { turned = 0 }
    }

    private func stamp() {
        guard !s.solved else { return }
        s.dismissHint()
        let now = order, result = round.stamp()
        guard let result else { return say(now) }
        if !result {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(result, completionName: result ? GenderTask.sorting.done : nil, missName: round.miss)
    }
}
