import AVFoundation
import SwiftUI

/// Plays a bundled song over and over, below the voice, until it leaves the screen, the app pauses or sound is off.
struct LoopingSong: ViewModifier {
    let name: String
    let on: Bool
    @ObservedObject var reader: BoardReader
    @Environment(\.scenePhase) private var phase
    @State private var player: AVAudioPlayer?

    func body(content: Content) -> some View {
        content
            .onAppear(perform: update)
            .onChange(of: reader.soundOn) { update() }
            .onChange(of: phase) { update() }
            .onDisappear {
                player?.stop()
                player = nil
            }
    }

    private func update() {
        guard on, reader.soundOn, phase == .active else {
            player?.pause()
            return
        }
        if player == nil, let url = Self.url(name) {
            player = try? AVAudioPlayer(contentsOf: url)
            player?.numberOfLoops = -1
            player?.volume = 0.45
        }
        player?.play()
    }

    static func url(_ name: String) -> URL? { Bundle.main.url(forResource: name, withExtension: "m4a") }
}
