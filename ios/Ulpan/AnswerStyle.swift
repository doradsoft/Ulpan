import SwiftUI

/// Kept in GestureState so a canceled drag never replaces a selection made by tapping.
typealias TrayDrag<Item> = (id: Item, point: CGPoint)

/// A single recognizer decides whether the player is listening, answering or dragging.
/// A recognized hold always wins, including when audio is muted or the card is picture-only.
struct AnswerStyle: PrimitiveButtonStyle {
    let drag: AnyGesture<DragGesture.Value>?
    let preview: (() -> Void)?

    init(drag: AnyGesture<DragGesture.Value>? = nil, preview: (() -> Void)? = nil) {
        self.drag = drag
        self.preview = preview
    }

    static var hold: LongPressGesture { LongPressGesture(minimumDuration: 0.5, maximumDistance: 8) }

    func makeBody(configuration: Configuration) -> some View { AnswerBody(configuration: configuration, drag: drag, preview: preview) }
}

/// Without a `drag` it can be the place of a card, and tells its name to the pairs of the board.
private struct AnswerBody: View {
    let configuration: PrimitiveButtonStyleConfiguration
    let drag: AnyGesture<DragGesture.Value>?
    let preview: (() -> Void)?
    @Environment(\.pairs) private var pairs
    @State private var id = UUID()
    @State private var name = Pairs.Name()

    private func click() {
        if let pairs, let preview, drag == nil {
            pairs.tapped(id, read: preview) { configuration.trigger() }
        } else {
            configuration.trigger()
        }
    }

    var body: some View {
        let hold = AnswerStyle.hold
            .onEnded { _ in preview?() }
        let tap = TapGesture().onEnded { click() }
        let label = configuration.label.contentShape(Rectangle())

        Group {
            if let drag {
                label.gesture(hold.exclusively(before: drag.exclusively(before: tap)))
            } else {
                label.gesture(hold.exclusively(before: tap))
            }
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { click() }
        .modifier(PreviewAction(preview: preview))
        .background(GeometryReader { area in tell(area.frame(in: .global)) })
    }

    private func tell(_ frame: CGRect) -> some View {
        if let preview { name.read = preview }
        name.screen = frame
        return Color.clear
            .onAppear { if preview != nil, drag == nil { pairs?.keep(id, name) } }
            .onDisappear { pairs?.forget(id) }
    }
}

/// A diagram uses one drawing for several numbered answers. Track the start of
/// the touch so that a hold can read the number without waiting for release.
struct AnswerSurface: ViewModifier {
    let allowSlide: Bool
    let preview: (CGPoint) -> Void
    let answer: (CGPoint) -> Void
    @GestureState private var origin: CGPoint? = nil

    init(allowSlide: Bool = false, preview: @escaping (CGPoint) -> Void, answer: @escaping (CGPoint) -> Void) {
        self.allowSlide = allowSlide
        self.preview = preview
        self.answer = answer
    }

    func body(content: Content) -> some View {
        let position = DragGesture(minimumDistance: 0).updating($origin) { drag, start, _ in
            start = drag.startLocation
        }
        let hold = AnswerStyle.hold.onEnded { _ in
            if let origin { preview(origin) }
        }
        let tap = SpatialTapGesture().onEnded { answer($0.location) }
        if allowSlide {
            let slide = DragGesture(minimumDistance: 8).onEnded { answer($0.location) }
            content.gesture(hold.exclusively(before: slide.exclusively(before: tap)).simultaneously(with: position))
        } else {
            content.gesture(hold.exclusively(before: tap).simultaneously(with: position))
        }
    }
}

struct PreviewAction: ViewModifier {
    let preview: (() -> Void)?

    func body(content: Content) -> some View {
        if let preview {
            content.accessibilityAction(named: Text("הקראה")) { preview() }
        } else {
            content
        }
    }
}
