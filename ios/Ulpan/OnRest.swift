import SwiftUI

/// Calls `settled` when the player has moved `value` and then left it alone for a moment.
/// A right answer needs no button this way, and passing over it is still not enough. Keep in sync with Compose.
private struct OnRest<Value: Equatable>: ViewModifier {
    let value: Value
    let enabled: Bool
    let settled: () -> Void
    @State private var waiting: Task<Void, Never>?

    func body(content: Content) -> some View {
        content.onChange(of: value) {
            waiting?.cancel()
            guard enabled else { return }
            waiting = Task { @MainActor in
                try? await Task.sleep(for: .milliseconds(900))
                if !Task.isCancelled { settled() }
            }
        }
        .onDisappear { waiting?.cancel() }
    }
}

extension View {
    func onRest<Value: Equatable>(_ value: Value, enabled: Bool, settled: @escaping () -> Void) -> some View {
        modifier(OnRest(value: value, enabled: enabled, settled: settled))
    }
}
