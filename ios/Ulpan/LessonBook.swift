import FlipBook
import SwiftUI

/// A locked lesson renders a normal interactive page, without a reader or turn gestures.
struct LessonBookPages {
    let count, current: Int
    let unlocked: Bool

    var showsReader: Bool { unlocked && count > 1 }
    var previousEnabled: Bool { showsReader && current > 0 }
    var nextEnabled: Bool { showsReader && current + 1 < count }

    var descriptors: [FlipBookPageDescriptor<Int>] {
        (0..<count).map { FlipBookPageDescriptor(id: $0, hasCompanion: false) }
    }

    func configuration(reduceMotion: Bool) -> FlipBookConfiguration {
        // Scroll leaves the edges tappable for days and blessings, even at the spine.
        FlipBookConfiguration(transitionStyle: .scroll, layoutDirection: .rightToLeft, reduceMotion: reduceMotion)
    }
}

extension CGSize {
    /// The bounds of a book turned on its side, in whole points.
    var turnedBook: CGSize { CGSize(width: height.rounded(.down), height: width.rounded(.down)) }
}

private extension View {
    /// FlipBook scrolls horizontally. Rotate the Hebrew reader so a rightward
    /// turn goes up, then rotate each sheet back inside its swapped bounds.
    /// The pager needs whole points: when it is 611⅓ points long, as on a 3x phone,
    /// a swipe turns the sheet without reporting it, and the title stays on the old month.
    @ViewBuilder func orientBook(_ axis: Axis, sheet: Bool = false) -> some View {
        if axis == .vertical {
            GeometryReader { area in
                let book = area.size.turnedBook
                self.frame(width: book.width, height: book.height)
                    .rotationEffect(.degrees(sheet ? 90 : -90))
                    .position(x: area.size.width / 2, y: area.size.height / 2)
            }
            .environment(\.layoutDirection, .leftToRight)
        } else {
            self
        }
    }
}

/// FlipBook owns gestures, transitions and cancellation. Only completed turns update
/// the game's page binding. Destinations remain in the same hierarchy as the tray.
struct LessonBook<Content: View, Destinations: View>: View {
    let count: Int
    @Binding var page: Int
    let unlocked: Bool
    var axis: Axis = .horizontal
    let hintPage: Int?
    let title: (Int) -> String
    @ViewBuilder let destinations: (Int) -> Destinations
    @ViewBuilder let content: (Int) -> Content
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.verticalSizeClass) private var verticalSize
    @State private var turns = FlipBookTurnController()

    var body: some View {
        let pages = LessonBookPages(count: count, current: page, unlocked: unlocked)
        if pages.showsReader {
            // Give a landscape phone's full height to the calendar grid.
            let beside = axis == .vertical && verticalSize == .compact
            let layout = beside ? AnyLayout(HStackLayout(spacing: 4)) : AnyLayout(VStackLayout(spacing: 4))
            let controls = beside ? AnyLayout(VStackLayout(spacing: 8)) : AnyLayout(HStackLayout(spacing: 8))
            layout {
                FlipBookReader(
                    pages: pages.descriptors,
                    selection: $page,
                    configuration: pages.configuration(reduceMotion: reduceMotion),
                    turnController: turns,
                    appearance: FlipBookAppearance(accessibilityIdentifier: "flip-book")
                ) { index, _ in
                    content(index)
                        .environment(\.layoutDirection, .rightToLeft)
                        .environment(\.locale, Locale(identifier: "he_IL"))
                        .preferredColorScheme(.light)
                        .orientBook(axis, sheet: true)
                }
                .orientBook(axis)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background { destinations(page) }
                controls {
                    navigation(next: beside, pages: pages)
                    Text(title(page))
                        .font(.perek(.headline, .bold)).foregroundStyle(Color.ink)
                        .lineLimit(beside ? 2 : 1).minimumScaleFactor(0.62)
                        .frame(maxWidth: .infinity)
                        .accessibilityValue("\(page + 1)")
                        .accessibilityIdentifier("flip-page-label")
                    navigation(next: !beside, pages: pages)
                }
                .frame(width: beside ? 90 : nil)
                .environment(\.layoutDirection, .rightToLeft)
            }
        } else {
            content(page)
        }
    }

    private func navigation(next: Bool, pages: LessonBookPages) -> some View {
        let enabled = next ? pages.nextEnabled : pages.previousEnabled
        let lit = hintPage.map { next ? $0 > page : $0 < page } ?? false
        let name = next ? "הבא" : "הקודם"
        let direction = FlipBookLayoutDirection.rightToLeft
        let key: KeyEquivalent = axis == .vertical
            ? (next ? .upArrow : .downArrow)
            : (next ? direction.forwardKey : direction.backwardKey)
        return Button {
            if next { turns.turnForward() } else { turns.turnBackward() }
        } label: {
            HStack(spacing: 4) {
                if next { Image(systemName: axis == .vertical ? "chevron.up" : "chevron.left") }
                Text(name).font(.perek(.subheadline, .bold))
                if !next { Image(systemName: axis == .vertical ? "chevron.down" : "chevron.right") }
            }
            .environment(\.layoutDirection, .leftToRight)
            .foregroundStyle(Color.ink)
            .frame(width: 82, height: 44)
            .background(lit ? Color(hex: "FFE599") : Color.white, in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12)
                .strokeBorder(lit ? Color(hex: "C77207") : Color.tealGame, lineWidth: lit ? 3 : 1))
        }
        .buttonStyle(.plain).disabled(!enabled).opacity(enabled ? 1 : 0.42)
        .keyboardShortcut(key, modifiers: [])
        .accessibilityLabel(name)
        .accessibilityValue(lit ? "רמז" : "")
        .accessibilityIdentifier(next ? "flip-next" : "flip-prev")
    }
}
