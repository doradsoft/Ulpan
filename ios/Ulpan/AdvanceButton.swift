import SwiftUI

/// SwiftUI cancels the task on leaving the board or opening a modal.
struct AdvanceButton: View {
    static let defaultDelay = Duration.milliseconds(1800)
    let final: Bool
    let active: Bool
    let advance: () -> Void
    @State private var elapsed: Duration = .zero
    @State private var used = false
    @Environment(\.accessibilityVoiceOverEnabled) private var voiceOver

    private func go() {
        guard !used else { return }
        used = true
        advance()
    }

    var body: some View {
        let duration: Duration = voiceOver ? .seconds(9) : Self.defaultDelay
        Tile(final ? "משחק נוסף" : "לשלב הבא", selected: true, action: go)
            .overlay {
                GeometryReader { g in
                    Color.white.opacity(0.19)
                        .frame(width: g.size.width * min(CGFloat(elapsed / duration), 1))
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .allowsHitTesting(false)
            }
            .task(id: active && !final) {
                guard active && !final else { return }
                let start = ContinuousClock.now - elapsed
                while elapsed < duration && !used {
                    do { try await Task.sleep(for: .milliseconds(32)) } catch { return }
                    elapsed = start.duration(to: .now)
                }
                if !Task.isCancelled { go() }
            }
    }
}
