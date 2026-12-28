import SwiftUI

/// Joins cards with places in every game that has both. A card is dragged to its place, or both are tapped, and either of them may be
/// the first. The names of both are heard, one after the other. Keep in sync with Compose.
@MainActor
final class Pairs: ObservableObject {
    /// A part of the board that takes cards, in the coordinate space of the board and on the screen.
    struct Place {
        let space: String
        let frame, screen: CGRect
        var card: Card?
    }

    /// A card that is also a place, but not for itself.
    struct Card {
        let key: AnyHashable
        let read: () -> Void
    }

    /// Something that can be tapped and tells its name.
    final class Name {
        var read: () -> Void = {}
        var screen = CGRect.zero
    }

    /// The cards of a board. `state` changes whenever the board accepted a card or one was picked.
    final class Cards {
        var state: () -> [Bool] = { [] }
        /// A single thing goes to any place, so a place never waits for it.
        var single = false
    }

    private let reader: BoardReader
    /// The hint shows a card as if it was picked.
    var quiet: () -> Void = {}
    /// How many answers were given in this round.
    var answers = 0
    /// A place that was tapped before its card.
    private(set) var chosen: UUID? {
        didSet { if chosen != oldValue { draw() } }
    }
    /// Where the ring is drawn on the screen.
    @Published private(set) var ring: CGRect?
    private var places = [UUID: Place]()
    private var names = [UUID: Name]()
    private var cards = [UUID: Cards]()
    private var heard: UUID?
    private var above: UUID?
    private var watch: Task<Void, Never>?

    init(reader: BoardReader) { self.reader = reader }

    private func draw() {
        let now = chosen.flatMap { places[$0]?.screen }
        if ring != now { ring = now }
    }

    func begin() {
        rest()
        answers = 0
        chosen = nil
    }

    func keep(_ id: UUID, _ place: Place) {
        places[id] = place
        if chosen == id { draw() }
    }
    func keep(_ id: UUID, _ name: Name) { names[id] = name }
    func keep(_ id: UUID, _ hand: Cards) { cards[id] = hand }

    func forget(_ id: UUID) {
        if chosen == id { chosen = nil }
        places[id] = nil
        names[id] = nil
        cards[id] = nil
    }

    private func state() -> [[Bool]] { cards.sorted { $0.key.uuidString < $1.key.uuidString }.map { $0.value.state() } + [Array(repeating: true, count: answers)] }

    /// A place was tapped. Without a card that waits for it, it waits for one.
    func tapped(_ id: UUID, read: () -> Void, click: () -> Void) {
        guard let name = names[id], !cards.isEmpty,
              let place = places.max(by: { Self.shared($0.value.screen, name.screen) < Self.shared($1.value.screen, name.screen) }),
              Self.shared(place.value.screen, name.screen) > 0.4 else { return click() }
        activate(place.key, read: read, click: click)
    }

    /// A hosted page has its own SwiftUI coordinate space. Match its tap to the same
    /// game-space destination that receives a drag from the tray.
    func tapped(_ space: String, at point: CGPoint, read: () -> Void, click: () -> Void) {
        guard !cards.isEmpty, let id = under(space, point, nil) else { return click() }
        activate(id, read: read, click: click)
    }

    private func activate(_ id: UUID, read: () -> Void, click: () -> Void) {
        let again = chosen == id
        quiet()
        let before = state()
        reader.stop()
        reader.politely {
            read()
            click()
        }
        let waits = !again && !cards.values.contains { $0.single } && state() == before
        chosen = waits ? id : nil
    }

    /// A card was tapped. It goes to the place that waits, and else it does what a tap on it does. The cards of an `endless` board stay after they were used.
    func tap(_ space: String, endless: Bool = false, read: () -> Void, drop: (CGPoint) -> Void, otherwise: () -> Void) {
        let place = chosen.flatMap { places[$0] }
        chosen = nil
        guard let place, place.space == space else { return otherwise() }
        quiet()
        let before = state()
        reader.politely {
            read()
            drop(CGPoint(x: place.frame.midX, y: place.frame.midY))
        }
        if !endless, state() == before { otherwise() }
    }

    /// A canceled lift must leave a destination tapped first waiting for its card.
    func lift() { rest() }

    /// Reads the name of a place that a card is held over for a moment.
    func over(_ space: String, _ point: CGPoint, card: AnyHashable? = nil) {
        let id = under(space, point, card)
        guard id != above else { return }
        above = id
        watch?.cancel()
        guard let id else { return }
        watch = Task { [weak self] in
            try? await Task.sleep(for: .milliseconds(180))
            if !Task.isCancelled { self?.hear(id) }
        }
    }

    /// A card was dropped.
    func drop(_ space: String, _ point: CGPoint, card: AnyHashable? = nil, _ act: () -> Void) {
        watch?.cancel()
        chosen = nil
        if let id = under(space, point, card) { hear(id) }
        reader.politely(act)
        rest()
    }

    private func rest() {
        watch?.cancel()
        above = nil
        heard = nil
    }

    private func under(_ space: String, _ point: CGPoint, _ card: AnyHashable?) -> UUID? {
        places.first { $0.value.space == space && $0.value.frame.contains(point) && (card == nil || $0.value.card?.key != card) }?.key
    }

    /// Reads the name of a place once, after the name of the card that is held over it.
    private func hear(_ id: UUID) {
        guard heard != id, let place = places[id] else { return }
        heard = id
        let name = names.values.max { Self.shared($0.screen, place.screen) < Self.shared($1.screen, place.screen) }
        guard let read = place.card?.read ?? name.flatMap({ Self.shared($0.screen, place.screen) > 0.4 ? $0.read : nil }) else { return }
        reader.politely {
            reader.forget()
            read()
        }
    }

    /// How much of both areas is common to them.
    private static func shared(_ a: CGRect, _ b: CGRect) -> CGFloat {
        let common = a.intersection(b)
        guard !common.isNull, !common.isEmpty else { return 0 }
        let both = common.width * common.height
        return both / (a.width * a.height + b.width * b.height - both)
    }

    /// The names of places that have only a number, or nothing at all, until their card comes.
    nonisolated static let placeNames = ["מקום ראשון", "מקום שני", "מקום שלישי", "מקום רביעי", "מקום חמישי", "מקום שישי", "מקום שביעי", "מקום שמיני"]
}

private struct PairsKey: EnvironmentKey { static let defaultValue: Pairs? = nil }

extension EnvironmentValues {
    var pairs: Pairs? {
        get { self[PairsKey.self] }
        set { self[PairsKey.self] = newValue }
    }
}

/// Remembers where a place is on the board of the coordinate space `space`.
struct Placed: ViewModifier {
    let space: String
    var card: Pairs.Card?
    let keep: (CGRect) -> Void
    @Environment(\.pairs) private var pairs
    @State private var id = UUID()

    func body(content: Content) -> some View {
        content.background(GeometryReader { area in
            let frame = area.frame(in: .named(space)), screen = area.frame(in: .global)
            Color.clear
                .onAppear {
                    keep(frame)
                    pairs?.keep(id, Pairs.Place(space: space, frame: frame, screen: screen, card: card))
                }
                .onChange(of: frame) { _, new in
                    keep(new)
                    pairs?.keep(id, Pairs.Place(space: space, frame: new, screen: screen, card: card))
                }
                .onChange(of: screen) { _, new in pairs?.keep(id, Pairs.Place(space: space, frame: frame, screen: new, card: card)) }
                .onDisappear { pairs?.forget(id) }
        })
    }
}

/// Tells the pairs of the board about its cards.
struct HasCards: ViewModifier {
    var single = false
    let state: () -> [Bool]
    @Environment(\.pairs) private var pairs
    @State private var id = UUID()
    @State private var cards = Pairs.Cards()

    func body(content: Content) -> some View {
        cards.state = state
        cards.single = single
        return content.onAppear { pairs?.keep(id, cards) }.onDisappear { pairs?.forget(id) }
    }
}

/// The board of a round, with a ring around a place that waits for its card.
struct Paired<Content: View>: View {
    @ObservedObject var pairs: Pairs
    @ViewBuilder let content: () -> Content

    var body: some View {
        content().environment(\.pairs, pairs).overlay {
            GeometryReader { area in
                let corner = area.frame(in: .global).origin
                if let ring = pairs.ring {
                    let shape = RoundedRectangle(cornerRadius: 18)
                    ZStack {
                        shape.stroke(.white, lineWidth: 9)
                        shape.stroke(Color(hex: "E79D13"), lineWidth: 5)
                    }
                    .frame(width: ring.width, height: ring.height).position(x: ring.midX - corner.x, y: ring.midY - corner.y)
                }
            }
            .allowsHitTesting(false).accessibilityHidden(true).environment(\.layoutDirection, .leftToRight)
        }
    }
}
