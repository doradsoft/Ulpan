import FlipBook
import SwiftUI

/// A locked lesson renders a normal interactive page, without a reader or turn gestures.
struct LessonBookPages {
    let count, current: Int
    let unlocked: Bool

    var showsReader: Bool { unlocked && count > 1 }
    var previousEnabled: Bool { showsReader && current > 0 }
    var nextEnabled: Bool { showsReader && current + 1 < count }

    // Avoid a double reversal of RTL scroll turns in Swift 0.1.0 (flip-book
    // #473). Order physical leaves left to right just once. The rightmost
    // leaf is the first page and selection always uses the game's logical ID.
    var physicalOrder: ReversedCollection<Range<Int>> { (0..<count).reversed() }

    func configuration(reduceMotion: Bool) -> FlipBookConfiguration {
        // Scroll leaves the edges tappable for days and blessings, even at the spine.
        FlipBookConfiguration(transitionStyle: .scroll, layoutDirection: .leftToRight, reduceMotion: reduceMotion)
    }
}

/// FlipBook owns gestures, transitions and cancellation. Only completed turns update
/// the game's page binding. Destinations remain in the same hierarchy as the tray.
struct LessonBook<Content: View, Destinations: View>: View {
    let count: Int
    @Binding var page: Int
    let unlocked: Bool
    let hintPage: Int?
    let title: (Int) -> String
    @ViewBuilder let destinations: (Int) -> Destinations
    @ViewBuilder let content: (Int) -> Content
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var turns = FlipBookTurnController()

    var body: some View {
        let pages = LessonBookPages(count: count, current: page, unlocked: unlocked)
        if pages.showsReader {
            VStack(spacing: 4) {
                FlipBookReader(
                    pages: pages.physicalOrder.map { FlipBookPageDescriptor(id: $0, hasCompanion: false) },
                    selection: $page,
                    configuration: pages.configuration(reduceMotion: reduceMotion),
                    turnController: turns,
                    appearance: FlipBookAppearance(accessibilityIdentifier: "flip-book")
                ) { index, _ in
                    content(index)
                        .environment(\.layoutDirection, .rightToLeft)
                        .environment(\.locale, Locale(identifier: "he_IL"))
                        .preferredColorScheme(.light)
                }
                .environment(\.layoutDirection, .leftToRight)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background { destinations(page) }
                HStack(spacing: 8) {
                    navigation(next: false, enabled: pages.previousEnabled)
                    Text(title(page))
                        .font(.perek(.headline, .bold)).foregroundStyle(Color.ink)
                        .lineLimit(1).minimumScaleFactor(0.62)
                        .frame(maxWidth: .infinity)
                        .accessibilityValue("\(page + 1)")
                        .accessibilityIdentifier("flip-page-label")
                    navigation(next: true, enabled: pages.nextEnabled)
                }
                .environment(\.layoutDirection, .rightToLeft)
            }
        } else {
            content(page)
        }
    }

    private func navigation(next: Bool, enabled: Bool) -> some View {
        let lit = hintPage.map { next ? $0 > page : $0 < page } ?? false
        let name = next ? "הבא" : "הקודם"
        let direction = FlipBookLayoutDirection.rightToLeft
        return Button {
            turns.turnToPage(id: page + (next ? 1 : -1))
        } label: {
            HStack(spacing: 4) {
                if next { Image(systemName: "chevron.left") }
                Text(name).font(.perek(.subheadline, .bold))
                if !next { Image(systemName: "chevron.right") }
            }
            .environment(\.layoutDirection, .leftToRight)
            .foregroundStyle(Color.ink)
            .frame(width: 82, height: 44)
            .background(lit ? Color(hex: "FFE599") : Color.white, in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12)
                .strokeBorder(lit ? Color(hex: "C77207") : Color.tealGame, lineWidth: lit ? 3 : 1))
        }
        .buttonStyle(.plain).disabled(!enabled).opacity(enabled ? 1 : 0.42)
        .keyboardShortcut(next ? direction.forwardKey : direction.backwardKey, modifiers: [])
        .accessibilityLabel(name)
        .accessibilityValue(lit ? "רמז" : "")
        .accessibilityIdentifier(next ? "flip-next" : "flip-prev")
    }
}
