import SwiftUI

/// Something with a size that everybody knows. Its `tag` is in a unit that hides how large it is, and `also` is the same size in another one. Keep in sync with Compose.
enum Sized: String, CaseIterable {
    case ant, pencil, shoe, door, elephant, bus

    private var facts: (name: String, mm: Int, tag: Reading, also: String) {
        switch self {
        case .ant: ("נמלה", 5, Length.reading(5, small: true), "0.5\u{a0}ס״מ")
        case .pencil: ("עיפרון", 180, Length.reading(180, small: true), "18\u{a0}ס״מ")
        case .shoe: ("נעל", 270, Length.reading(270, small: true), "27\u{a0}ס״מ")
        case .door: ("דלת", 2000, Length.reading(2000), "2\u{a0}מטרים")
        case .elephant: ("פיל", 3000, Length.reading(3000), "3\u{a0}מטרים")
        case .bus: ("אוטובוס", 12_000, Length.meters(12), "1,200\u{a0}ס״מ")
        }
    }

    var picture: String { self == .bus ? "object_bus_side" : "object_\(rawValue)" }
    var name: String { facts.name }
    var mm: Int { facts.mm }
    var tag: Reading { facts.tag }
    var also: String { facts.also }
}

/// The labels of sizes fell off, and each goes back to its own thing.
struct Sizes {
    static let question = "מה הגודל האמיתי?", giant = "ענק!", tiny = "זעיר!"

    let things, tags: [Sized]
    private(set) var placed = Set<Sized>()

    /// The sizes are far from each other, so knowing the units is enough.
    init() {
        let dealt = [Sized.ant, Bool.random() ? .pencil : .shoe, Bool.random() ? .door : .elephant, .bus]
        things = dealt.shuffled()
        tags = dealt.shuffled()
    }

    mutating func put(_ tag: Sized, on thing: Sized) -> Bool? {
        guard !placed.contains(tag), !placed.contains(thing) else { return nil }
        guard tag == thing else { return false }
        placed.insert(thing)
        return placed.count == things.count ? true : nil
    }
}

struct SizeBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Sizes
    let total: Int
    @State private var picked: Sized?
    /// The wrong label and the thing that got it.
    @State private var missed: (tag: Sized, thing: Sized)?
    @State private var over: Sized?
    @State private var grow: CGFloat = 1
    @State private var shake: CGFloat = 0
    @State private var frames = [Sized: CGRect]()

    private var next: Sized? { s.hint && !s.solved ? picked ?? round.tags.first { !round.placed.contains($0) } : nil }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let columns = area.size.width > 620 ? 4 : 2
                let rows = stride(from: 0, to: round.things.count, by: columns).map { Array(round.things[$0..<min($0 + columns, round.things.count)]) }
                VStack(spacing: 10) {
                    ForEach(rows, id: \.self) { row in HStack(spacing: 10) { ForEach(row.reversed(), id: \.self) { card($0) } } }
                }
            }
            if !s.solved {
                PrayerHand(s: s, cards: round.tags, height: 58, words: true, space: "sizes", name: \.tag.text, shown: { !round.placed.contains($0) },
                           lit: { picked == $0 || next == $0 }, shake: { missed?.tag == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { tag, point in if let thing = under(point) { give(tag, thing) } }, tap: pick) { label($0.tag.text, 22) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "sizes")
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: Sizes.question, source: "10 מ״מ הם 1 ס״מ, ו־100 ס״מ הם מטר אחד", hint: true)
            s.onNumber = { if round.tags.indices.contains($0), !round.placed.contains(round.tags[$0]) { pick(round.tags[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> Sized? { frames.first { $0.value.contains(point) }?.key }

    private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
        Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).lineLimit(1).minimumScaleFactor(0.7)
            .environment(\.layoutDirection, .rightToLeft)
    }

    private func pick(_ tag: Sized) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == tag ? nil : tag
        s.reader.preview(tag.tag)
    }

    private func give(_ tag: Sized, _ thing: Sized) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(tag, on: thing)
        if result == false {
            // The thing takes the size of its wrong label for a moment.
            missed = (tag, thing)
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
            withAnimation(.easeInOut(duration: 0.45)) { grow = tag.mm > thing.mm ? 3.4 : 0.08 }
            withAnimation(.spring(response: 0.45, dampingFraction: 0.5).delay(0.95)) { grow = 1 }
        }
        if let result {
            s.answer(result, completionName: round.things.last?.tag.text, missName: tag.mm > thing.mm ? Sizes.giant : Sizes.tiny)
        } else if round.placed.contains(tag) {
            s.reader.preview(tag.tag)
        }
    }

    private func card(_ thing: Sized) -> some View {
        let there = s.solved || round.placed.contains(thing), lit = over == thing || next == thing, shape = RoundedRectangle(cornerRadius: 20)
        return Button { if let picked { give(picked, thing) } else { s.reader.preview(thing.name) } } label: {
            VStack(spacing: 4) {
                ZStack {
                    if let image = Art.load(thing.picture) { Image(uiImage: image).resizable().scaledToFit() }
                }
                .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).scaleEffect(missed?.thing == thing ? grow : 1)
                VStack(spacing: 0) {
                    if there {
                        label(thing.tag.text, 20)
                        label("= \(thing.also)", 17, Color(hex: "9A6B14"))
                    }
                }
                .frame(maxWidth: .infinity).frame(height: 58).background(there ? Color(hex: "FFF7DC") : Color.black.opacity(0.13), in: RoundedRectangle(cornerRadius: 12))
            }
            .padding(8).background(Color(hex: "E3F1F7")).clipShape(shape)
            .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "B9D3DF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(thing.name) })).modifier(Placed(space: "sizes") { frames[thing] = $0 })
        .accessibilityLabel(thing.name).accessibilityIdentifier("size-\(thing.rawValue)")
    }
}
