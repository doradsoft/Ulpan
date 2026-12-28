import AVFoundation
import SwiftUI

/// A flash and its following gap are different phases even when the next light is identical.
struct LightSequenceRun {
    enum Phase: Equatable {
        case ready, lead, flash(Int), gap(Int), input(Int), won, missed, paused, finished
    }

    static let question = "זכרו את סדר האורות"
    let level: Level
    let count, initial, flashMilliseconds: Int
    private(set) var phase = Phase.ready
    private(set) var sequence = [Int]()
    private(set) var lit: Int?
    private(set) var recalled = 0

    init(level: Level) {
        self.level = level
        switch level {
        case .baby, .little: (count, initial, flashMilliseconds) = (3, 2, 600)
        case .big: (count, initial, flashMilliseconds) = (4, 3, 450)
        case .teen: (count, initial, flashMilliseconds) = (6, 4, 330)
        }
    }

    var delay: Int? {
        switch phase {
        case .lead: 300
        case .flash: flashMilliseconds
        case .gap: 180
        case .input: lit == nil ? nil : 170
        case .won: 600
        default: nil
        }
    }

    var accepting: Bool {
        if case .input = phase { return true }
        return false
    }

    @MainActor mutating func start() {
        guard phase == .ready || phase == .missed else { return }
        let size = initial, choices = count, previous = sequence.prefix(initial)
        sequence = DealHistory.dealFresh(key: "LIGHT_SEQUENCE:\(level.rawValue)",
                                         signature: { (steps: [Int]) in steps.map(String.init).joined() }) {
            var opening = (0..<size).map { _ in Int.random(in: 0..<choices) }
            if opening.elementsEqual(previous) { opening[0] = (opening[0] + 1) % choices }
            return opening
        }
        recalled = 0
        phase = .lead
    }

    mutating func tick() {
        lit = nil
        switch phase {
        case .won: phase = .lead
        case .lead: flash(0)
        case .flash(let index): phase = .gap(index)
        case .gap(let index):
            if index + 1 < sequence.count { flash(index + 1) }
            else { phase = .input(0) }
        default: break
        }
    }

    private mutating func flash(_ index: Int) {
        phase = .flash(index)
        lit = sequence[index]
    }

    /// Only a fully recalled prefix earns a point for each of its lights.
    mutating func tap(_ light: Int) -> Bool {
        guard case .input(let index) = phase, (0..<count).contains(light) else { return false }
        if light != sequence[index] {
            lit = nil
            phase = .missed
        } else {
            lit = light
            if index + 1 == sequence.count {
                recalled = sequence.count
                sequence.append(Int.random(in: 0..<count))
                phase = .won
            } else {
                phase = .input(index + 1)
            }
        }
        return true
    }

    mutating func replay() {
        guard accepting else { return }
        lit = nil
        phase = .lead
    }

    mutating func pause() {
        guard phase != .ready, phase != .missed, phase != .finished else { return }
        lit = nil
        phase = .paused
    }

    mutating func resume() {
        if phase == .paused { phase = .lead }
    }

    mutating func finish() -> Bool {
        guard phase != .ready, phase != .finished else { return false }
        lit = nil
        phase = .finished
        return true
    }

    func best(in defaults: UserDefaults = .standard) -> Int {
        let key = "ulpan.light-sequence.best.\(level.rawValue)"
        let old = defaults.integer(forKey: key)
        if recalled > old { defaults.set(recalled, forKey: key) }
        return max(old, recalled)
    }
}

final class LightSounds {
    private var players = [Int: AVAudioPlayer]()
    private var current: AVAudioPlayer?

    static func url(_ light: Int) -> URL? {
        Bundle.main.url(forResource: "light_\(light)", withExtension: "wav")
    }

    func play(_ light: Int) {
        if players[light] == nil, let url = Self.url(light) {
            players[light] = try? AVAudioPlayer(contentsOf: url)
        }
        current?.stop()
        current = players[light]
        current?.currentTime = 0
        current?.play()
    }

    func release() {
        current?.stop()
        current = nil
        players.removeAll()
    }
}

struct LightSequenceGame: View {
    @ObservedObject var s: GameSession
    @ObservedObject private var reader: BoardReader
    @Environment(\.scenePhase) private var scene
    @Environment(\.isEnabled) private var enabled
    @State private var run: LightSequenceRun
    @State private var best = 0
    @State private var sounds = LightSounds()

    private static let pads = [
        ("sun.max.fill", "שמש זהובה", "FFCC4D"), ("drop.fill", "טיפה כחולה", "61B9FF"),
        ("leaf.fill", "עלה ירוק", "9CDE62"), ("star.fill", "כוכב סגול", "C490FF"),
        ("heart.fill", "לב אדום", "FF797D"), ("diamond.fill", "יהלום בצבע מנטה", "51E4C9"),
    ]

    init(s: GameSession) {
        self.s = s
        reader = s.reader
        _run = State(initialValue: LightSequenceRun(level: s.level))
    }

    private var active: Bool { enabled && scene == .active }

    var body: some View {
        let phase = run.phase
        GeometryReader { space in
            if space.size.height < 390 && space.size.width > 480 {
                HStack(spacing: 12) {
                    board
                    VStack(spacing: 12) { scores; actions }.frame(width: 190)
                }
            } else {
                VStack(spacing: 10) { scores; board; actions }
            }
        }
        .frame(maxWidth: 790, maxHeight: 760)
        .onAppear {
            best = run.best()
            s.begin(total: 1, question: LightSequenceRun.question, source: "לכל אור צורה וצליל משלו")
        }
        .onChange(of: active, initial: true) { _, playing in
            if playing {
                s.onNumber = tap
                s.onEnter = start
                run.resume()
            } else {
                s.onNumber = nil
                s.onEnter = nil
                run.pause()
                sounds.release()
                if run.phase == .paused { reader.stop() }
            }
        }
        .onChange(of: reader.soundOn) { _, on in if !on { sounds.release() } }
        .onDisappear {
            s.onNumber = nil
            s.onEnter = nil
            sounds.release()
        }
        // A replay, a tap or a lifecycle change cancels the previous timer.
        .task(id: phase) {
            guard active, phase == run.phase, let delay = run.delay else { return }
            do { try await Task.sleep(for: .milliseconds(delay)) } catch { return }
            guard !Task.isCancelled, phase == run.phase else { return }
            run.tick()
            if let light = run.lit, reader.soundOn { sounds.play(light) }
        }
    }

    private func start() {
        guard run.phase == .ready || run.phase == .missed else { return }
        s.begin(total: 1, question: LightSequenceRun.question, source: "לחצו על האורות לפי הסדר שראיתם", autoplay: {})
        run.start()
    }

    private func tap(_ light: Int) {
        guard run.tap(light) else { return }
        if reader.soundOn { sounds.play(light) }
        if run.phase == .missed {
            s.answer(false)
        } else if run.phase == .won {
            best = run.best()
            Analytics.visit.board(last: false)
            reader.applaud(last: false)
        }
    }

    private var board: some View {
        GeometryReader { space in
            let cols = run.count == 4 ? 2 : 3
            let rows = run.count / cols
            let side = min((space.size.width - 12) / CGFloat(cols), (space.size.height - 12) / CGFloat(rows))
            let size = max(1, min(220, side - 10))
            let columns = Array(repeating: GridItem(.fixed(size), spacing: 10), count: cols)
            LazyVGrid(columns: columns, spacing: 10) {
                ForEach(0..<run.count, id: \.self) { index in
                    pad(index, size: size)
                }
            }
            .frame(width: size * CGFloat(cols) + 10 * CGFloat(cols - 1))
            .padding(10)
            .background(LinearGradient(colors: [Color(hex: "383C75"), Color(hex: "1B2149")],
                                       startPoint: .top, endPoint: .bottom), in: RoundedRectangle(cornerRadius: 26))
            .accessibilityElement(children: .contain)
            .accessibilityIdentifier("light-board")
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }

    private func pad(_ index: Int, size: CGFloat) -> some View {
        let (symbol, name, hex) = Self.pads[index]
        let color = Color(hex: hex)
        let on = run.lit == index
        let shape = RoundedRectangle(cornerRadius: size * 0.29)
        return Button { tap(index) } label: {
            Image(systemName: symbol)
                .font(.system(size: size * 0.4, weight: .medium))
                .foregroundStyle(on ? Color(hex: "171A39") : color)
                .frame(width: size, height: size)
                .background(color.opacity(on ? 1 : 0.12), in: shape)
                .overlay(shape.strokeBorder(on ? .white : color, lineWidth: on ? 5 : 2))
                .shadow(color: color.opacity(on ? 0.8 : 0), radius: 9)
                .overlay(alignment: .topTrailing) {
                    Text("\(index + 1)").font(.perek(fixed: min(22, size * 0.18), .bold))
                        .foregroundStyle(on ? Color.ink : .white).padding(size * 0.1)
                }
                .contentShape(shape)
        }
        .buttonStyle(.plain)
        .disabled(!run.accepting)
        .accessibilityLabel("\(index + 1), \(name)")
        .accessibilityValue(on ? "מואר" : "כבוי")
        .accessibilityIdentifier("light-\(index)")
    }

    private var status: String {
        switch run.phase {
        case .ready: "מוכנים?"
        case .won: "כל הכבוד!"
        case .input(let count): "תורכם · \(count) מתוך \(run.sequence.count)"
        case .missed, .finished: "אורך הרצף שזכרתם · \(run.recalled)"
        default: "הביטו באורות"
        }
    }

    private var scores: some View {
        VStack(spacing: 7) {
            HStack(spacing: 6) {
                Text("אורך הרצף \(max(run.initial, run.sequence.count))")
                    .frame(maxWidth: .infinity, minHeight: 32)
                    .background(Color(hex: "E7DEFF"), in: Capsule())
                Text("שיא אישי \(best)")
                    .frame(maxWidth: .infinity, minHeight: 32)
                    .background(Color(hex: "FFEDC1"), in: Capsule())
                    .accessibilityIdentifier("light-best")
            }
            .font(.perek(.headline, .bold)).foregroundStyle(Color.tealGame)
            .lineLimit(1).minimumScaleFactor(0.62)
            Text(status).font(.perek(.title2, .bold)).foregroundStyle(Color.ink)
                .multilineTextAlignment(.center).lineLimit(2).minimumScaleFactor(0.72)
                .accessibilityIdentifier("light-status")
        }
        .frame(maxWidth: 410)
    }

    private var actions: some View {
        Group {
            if run.phase == .ready {
                Tile("מתחילים", selected: true, action: start).accessibilityIdentifier("light-start")
            } else if run.phase != .finished {
                HStack(spacing: 6) {
                    if run.phase == .missed {
                        Tile("משחק חדש", selected: true, action: start).accessibilityIdentifier("light-new")
                    } else {
                        Tile("שוב מהתחלה", selected: true) { run.replay() }
                            .disabled(!run.accepting).opacity(run.accepting ? 1 : 0.5)
                            .accessibilityIdentifier("light-replay")
                    }
                    Tile("סיום המשחק") {
                        if run.finish() {
                            sounds.release()
                            s.answer(true)
                        }
                    }.accessibilityIdentifier("light-end")
                }
            }
        }
        .frame(maxWidth: 410)
    }
}
