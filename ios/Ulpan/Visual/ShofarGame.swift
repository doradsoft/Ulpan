import AVFoundation
import SwiftUI

/// Three groans or nine sobs, each group as long as the תקיעה of its set. שולחן ערוך אורח חיים תק״צ, ג.
enum Blast: String {
    case tekiah = "תקיעה", shevarim = "שברים", teruah = "תרועה"

    var count: Int { self == .tekiah ? 1 : self == .shevarim ? 3 : 9 }
    var units: Int { self == .tekiah ? 9 : self == .shevarim ? 3 : 1 }
    var color: Color { Color(hex: self == .tekiah ? "D99319" : self == .shevarim ? "2F93A5" : "D3603A") }
    var edge: Color { Color(hex: self == .tekiah ? "A4670A" : self == .shevarim ? "18626F" : "96391A") }
}

enum ShofarSet: String, CaseIterable {
    case tashrat = "תשר״ת", tashat = "תש״ת", tarat = "תר״ת", tekiah = "תקיעה", shevarim = "שברים", teruah = "תרועה"

    var parts: [Blast] {
        switch self {
        case .tashrat: [.tekiah, .shevarim, .teruah, .tekiah]
        case .tashat: [.tekiah, .shevarim, .tekiah]
        case .tarat: [.tekiah, .teruah, .tekiah]
        case .tekiah: [.tekiah]
        case .shevarim: [.shevarim]
        case .teruah: [.teruah]
        }
    }
}

struct ShofarRound: Equatable {
    /// Guided shows where every sound goes, memory only names the set and echo plays it first.
    enum Mode: String { case guided, memory, echo }

    let set: ShofarSet
    let mode: Mode
    var question: String { mode == .echo ? "הקשיבו ותקעו" : "תקעו " + set.rawValue }

    static func deal(_ level: Level) -> [ShofarRound] {
        let sets: [ShofarSet] = level == .little ? [.tashat, .tarat] : [.tashrat, .tashat, .tarat]
        func rounds(_ sets: [ShofarSet], _ mode: Mode) -> [ShofarRound] { sets.map { ShofarRound(set: $0, mode: mode) } }
        switch level {
        case .baby: return rounds([.tekiah] + [.shevarim, .teruah].shuffled(), .guided)
        case .little, .big: return rounds(sets.shuffled(), .guided) + rounds(Array(sets.shuffled().prefix(1)), .echo)
        case .teen: return rounds(sets.shuffled(), .memory) + rounds(Array(sets.shuffled().prefix(2)), .echo)
        }
    }
}

/// Times are in milliseconds. A sound counts by how long it was blown, and pauses are free.
struct ShofarRun {
    enum Blown { case note, done, short, extra, long }
    /// What an example has sounded after some time.
    struct Sounded { let notes: [[Int]], sounding, ended: Bool }

    /// A breath ends by itself, well after the longest תקיעה that a set asks for.
    static let breath = 8000

    let parts: [Blast]
    /// The longest single sob. A groan is up to three of them.
    let unit: Int
    /// For toddlers a long sound ends by itself and counts.
    let gentle: Bool
    /// The תקיעה is never shorter than everything between the two תקיעות, however it was blown.
    let targetUnits: Int
    private(set) var notes: [[Int]]
    private(set) var part = 0
    private var started: Int?

    init(_ set: ShofarSet, level: Level) {
        parts = set.parts
        switch level {
        case .baby: unit = 200
        case .little: unit = 350
        case .big: unit = 300
        case .teen: unit = 250
        }
        gentle = level == .baby
        targetUnits = 9 * max(1, set.parts.filter { $0 != .tekiah }.count)
        notes = set.parts.map { _ in [] }
    }

    var target: Int { targetUnits * unit }
    var blowing: Bool { started != nil }
    var done: Bool { part == parts.count }

    func limit(_ part: Int) -> Int { parts[part] == .tekiah ? Self.breath : parts[part].units * unit }
    func held(_ now: Int) -> Int { started.map { max(0, now - $0) } ?? 0 }

    mutating func press(_ now: Int) -> Bool {
        guard !done, !blowing else { return false }
        started = now
        return true
    }

    mutating func cancel() { started = nil }

    /// While blowing. Answers once, when a sound has become too long.
    mutating func tick(_ now: Int) -> Blown? {
        guard blowing, held(now) > limit(part) else { return nil }
        started = nil
        if parts[part] == .tekiah || gentle { return land(limit(part)) }
        // A mistake in the middle keeps the first תקיעה. שולחן ערוך הרב תק״צ, ט״ו.
        let middle = parts.firstIndex { $0 != .tekiah } ?? 0
        for index in middle..<parts.count { notes[index] = [] }
        part = middle
        return .long
    }

    mutating func release(_ now: Int) -> Blown? {
        guard blowing else { return nil }
        if let late = tick(now) { return late }
        let length = held(now)
        started = nil
        return land(length)
    }

    private mutating func land(_ length: Int) -> Blown {
        let kind = parts[part]
        if kind == .tekiah, length < target {
            // Nobody has to count to exactly nine. More sobs may follow.
            return part > 0 && parts[part - 1] == .teruah && length <= unit ? .extra : .short
        }
        if kind == .shevarim, length <= unit, !gentle { return .short }
        notes[part].append(length)
        if notes[part].count < kind.count { return .note }
        part += 1
        return done ? .done : .note
    }

    func example(_ time: Int) -> Sounded {
        var heard: [[Int]] = parts.map { _ in [] }
        var at = 0
        for (index, kind) in parts.enumerated() {
            let length = kind == .tekiah ? target : kind.units * unit * 68 / 100
            for n in 0..<kind.count {
                if time < at { return Sounded(notes: heard, sounding: false, ended: false) }
                heard[index].append(min(length, time - at))
                if time < at + length { return Sounded(notes: heard, sounding: true, ended: false) }
                at += length + (n + 1 < kind.count ? kind.units * unit * 32 / 100 : 500)
            }
        }
        return Sounded(notes: heard, sounding: false, ended: time >= at)
    }
}

/// One breath at a time. It fades quickly instead of being cut when the finger lifts.
final class ShofarSound {
    static var url: URL? { Bundle.main.url(forResource: "shofar", withExtension: "wav") }

    /// Two players, so that a quick sob does not cut the end of the one before it.
    private lazy var players: [AVAudioPlayer] = (0..<2).compactMap { _ in
        guard let url = Self.url, let player = try? AVAudioPlayer(contentsOf: url) else { return nil }
        player.prepareToPlay()
        return player
    }
    private var turn = 0
    private var current: AVAudioPlayer?

    func blow() {
        stop()
        guard !players.isEmpty else { return }
        turn += 1
        let player = players[turn % players.count]
        player.stop()
        player.currentTime = 0
        player.volume = 1
        player.play()
        current = player
    }

    func stop() {
        current?.setVolume(0, fadeDuration: 0.06)
        current = nil
    }

    func release() {
        stop()
        players.forEach { $0.stop() }
    }
}

struct ShofarGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [ShofarRound]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                ShofarBoard(s: s, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .onAppear {
            guard rounds.isEmpty else { return }
            rounds = DealHistory.dealRounds(key: "SHOFAR:\(s.level.rawValue)",
                                            signature: { $0.set.rawValue + ":" + $0.mode.rawValue }) {
                ShofarRound.deal(s.level)
            }
        }
    }
}

private struct ShofarBoard: View {
    /// Room after the line, for a תקיעה that is longer than it has to be.
    private static let axis: CGFloat = 1.28

    @ObservedObject var s: GameSession
    @ObservedObject private var reader: BoardReader
    let round: ShofarRound
    let total: Int
    @Environment(\.scenePhase) private var scene
    @Environment(\.isEnabled) private var enabled
    @State private var run: ShofarRun
    @State private var last: ShofarRun.Blown?
    @State private var fallen = [[Int]]()
    @State private var fall: CGFloat = 1
    @State private var shake: CGFloat = 0
    @State private var now = 0
    @State private var example: Int?
    @State private var heard: Bool
    @State private var sound = ShofarSound()
    @GestureState private var finger = false

    init(s: GameSession, round: ShofarRound, total: Int) {
        self.s = s
        reader = s.reader
        self.round = round
        self.total = total
        _run = State(initialValue: ShofarRun(round.set, level: s.level))
        _heard = State(initialValue: round.mode != .echo)
    }

    private var here: Bool { enabled && scene == .active }
    private var showing: ShofarRun.Sounded? { example.map { run.example(now - $0) } }
    private var guided: Bool { round.mode == .guided }
    private var ready: Bool { here && !s.solved && example == nil && heard }
    private var current: Blast? { run.done ? nil : run.parts[run.part] }
    private var held: Int { run.held(now) }
    private var reached: Bool { current == .tekiah && held >= run.target }
    private var middle: [Int] { run.parts.indices.filter { run.parts[$0] != .tekiah } }
    private var rows: [[Int]] { run.parts.count == 1 ? [[0]] : [[0], middle, [run.parts.count - 1]] }

    private static func clock() -> Int { Int(ProcessInfo.processInfo.systemUptime * 1000) }

    var body: some View {
        GeometryReader { space in
            if space.size.width > 480 && space.size.height < 390 {
                HStack(spacing: 10) {
                    VStack(spacing: 2) { ribbons; status }
                    horn.frame(width: space.size.width * 0.36)
                }
            } else {
                VStack(spacing: 5) {
                    ribbons.frame(height: space.size.height * (rows.count == 1 ? 0.3 : 0.48))
                    status
                    horn
                }
            }
        }
        .frame(maxWidth: 790, maxHeight: 820)
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("shofar-board")
        .onAppear {
            s.begin(total: total, question: round.question, source: "שולחן ערוך, אורח חיים תק״צ")
        }
        .onChange(of: here, initial: true) { _, playing in
            if playing {
                s.onSpace = { down in
                    if down { press() } else { release() }
                }
            } else {
                s.onSpace = nil
                leave()
            }
        }
        .onChange(of: finger) { _, down in if down { press() } else { release() } }
        .onChange(of: reader.soundOn) { _, on in if !on { sound.stop() } }
        .onDisappear {
            s.onSpace = nil
            leave()
            sound.release()
        }
        .task(id: Moving(blowing: run.blowing, example: example)) { await follow() }
        // An echo begins by itself once its question was read.
        .task(id: here && !heard && example == nil) {
            guard here, !heard, example == nil else { return }
            do { try await Task.sleep(for: .milliseconds(2400)) } catch { return }
            listen()
        }
    }

    private struct Moving: Equatable {
        let blowing: Bool
        let example: Int?
    }

    private func follow() async {
        guard run.blowing || example != nil else { return }
        var sounding = false
        while !Task.isCancelled {
            now = Self.clock()
            if let start = example {
                let state = run.example(now - start)
                if state.sounding != sounding {
                    sounding = state.sounding
                    if sounding && reader.soundOn { sound.blow() } else { sound.stop() }
                }
                if state.ended {
                    heard = true
                    example = nil
                    return
                }
            } else {
                let before = run.notes
                settle(run.tick(now), before)
                if !run.blowing { return }
            }
            do { try await Task.sleep(for: .milliseconds(16)) } catch { return }
        }
    }

    private func press() {
        guard ready else { return }
        now = Self.clock()
        guard run.press(now) else { return }
        reader.stop()
        last = nil
        if reader.soundOn { sound.blow() }
    }

    private func release() {
        guard run.blowing else { return }
        let before = run.notes
        let result = run.release(Self.clock())
        settle(result, before)
    }

    private func settle(_ result: ShofarRun.Blown?, _ before: [[Int]]) {
        guard let result else { return }
        sound.stop()
        if result != .extra { last = result }
        switch result {
        case .long:
            fallen = before
            fall = 0
            withAnimation(.easeIn(duration: 0.75)) { fall = 1 }
            s.answer(false)
        case .short:
            shake = 1
            withAnimation(.linear(duration: 0.4)) { shake = 0 }
        case .done:
            s.answer(true, completionName: round.mode == .echo ? round.set.rawValue : nil)
        case .note, .extra: break
        }
    }

    private func listen() {
        guard here, !s.solved, example == nil else { return }
        run.cancel()
        sound.stop()
        reader.stop()
        last = nil
        now = Self.clock()
        example = now
    }

    /// Leaving the board is not a mistake. The interrupted sound does not count.
    private func leave() {
        run.cancel()
        example = nil
        sound.stop()
    }

    private var message: String {
        guard !s.solved, let current else { return round.set.rawValue }
        if showing != nil || !heard { return "מקשיבים" }
        if last == .long {
            return "ארוך מדי! " + (middle.count > 1 ? "השברים־תרועה" : "ה" + run.parts[middle[0]].rawValue) + " מההתחלה"
        }
        if last == .short { return current == .tekiah ? "קצרה מדי. תוקעים עד הקו" : "קצר מדי לשבר" }
        if reached { return "הגעתם לקו, אפשר לעצור" }
        let count = run.notes[run.part].count
        if !guided && count == 0 && current != .tekiah { return "ומה עכשיו?" }
        switch current {
        case .tekiah: return "תקיעה ארוכה, עד הקו"
        case .shevarim: return "שברים · \(count) מתוך 3"
        case .teruah: return "תרועה, נגיעות קצרות · \(count) מתוך 9"
        }
    }

    private var status: some View {
        Text(message).font(.perek(.title3, .bold))
            .foregroundStyle(last == .long || last == .short ? Color(hex: "9B431F") : Color.tealGame)
            .lineLimit(1).minimumScaleFactor(0.6).frame(maxWidth: .infinity).frame(height: 32)
            .accessibilityIdentifier("shofar-status")
    }

    private var ribbons: some View {
        let shown = showing
        let notes = shown?.notes ?? run.notes
        return VStack(spacing: 4) {
            ForEach(rows, id: \.self) { row in
                VStack(spacing: 2) {
                    HStack(spacing: 6) {
                        ForEach(row, id: \.self) { index in
                            name(index, of: row, notes: notes, example: shown != nil)
                        }
                        Spacer(minLength: 0)
                    }
                    .frame(height: 26)
                    Canvas { context, size in draw(row, notes: notes, example: shown != nil, in: &context, size) }
                        .environment(\.layoutDirection, .leftToRight)
                        .modifier(Shake(amount: row.contains(run.part) ? shake : 0))
                        .accessibilityHidden(true)
                }
            }
        }
        .overlay {
            GeometryReader { space in
                let x = space.size.width * (1 - 1 / Self.axis)
                Path { path in
                    path.move(to: CGPoint(x: x, y: 0))
                    path.addLine(to: CGPoint(x: x, y: space.size.height))
                }
                .stroke(Color(hex: reached ? "2C9A5B" : "B88B2C"),
                        style: StrokeStyle(lineWidth: reached ? 5 : 3, dash: reached ? [] : [7, 5]))
            }
            .environment(\.layoutDirection, .leftToRight)
            .allowsHitTesting(false)
        }
        .padding(.horizontal, 14).padding(.vertical, 8)
        .background(Color(hex: "FFF7E6"), in: RoundedRectangle(cornerRadius: 26))
        .overlay(RoundedRectangle(cornerRadius: 26).stroke(Color(hex: "EAD5A8"), lineWidth: 2).allowsHitTesting(false))
    }

    @ViewBuilder private func name(_ index: Int, of row: [Int], notes: [[Int]], example: Bool) -> some View {
        let known = s.solved || guided || index < run.part || !notes[index].isEmpty
        let turn = !s.solved && !example && index == run.part
        if known && (guided || !example) {
            Button { if !example && !run.blowing { s.say(run.parts[index].rawValue) } } label: {
                Text(run.parts[index].rawValue).font(.perek(.headline, .bold)).lineLimit(1).minimumScaleFactor(0.6)
                    .foregroundStyle(turn ? .white : Color(hex: "6D5733"))
                    .padding(.horizontal, 11).frame(maxHeight: .infinity)
                    .background(turn ? Color.tealGame : .clear, in: Capsule())
            }
            .buttonStyle(.plain)
        } else if index == row.first {
            Text("?").font(.perek(.headline, .bold)).foregroundStyle(Color(hex: "6D5733")).padding(.horizontal, 11)
        }
    }

    /// Hebrew reads from the right, and so does the breath.
    private func draw(_ row: [Int], notes: [[Int]], example: Bool, in context: inout GraphicsContext, _ size: CGSize) {
        let scale = size.width / (CGFloat(run.targetUnits) * Self.axis)
        for (place, index) in row.enumerated() {
            let kind = run.parts[index]
            let width = kind == .tekiah ? run.targetUnits : kind.units
            func note(_ n: Int, _ units: CGFloat, ghost: Bool, drop: CGFloat = 0) {
                let right = size.width - CGFloat(place * 9 + n * width) * scale
                // Every sound keeps its true length. The small gap belongs to the end of its place.
                let wide = max(5, min(units, CGFloat(run.targetUnits) * Self.axis) * scale - 2)
                let area = CGRect(x: right - wide, y: drop * drop * 60, width: wide, height: size.height).insetBy(dx: 0.75, dy: 0.75)
                let shape = Path(roundedRect: area, cornerRadius: min(9, wide / 2))
                context.opacity = (ghost ? 0.17 : 1) * (1 - drop)
                context.fill(shape, with: .color(kind.color))
                context.opacity = (ghost ? 0.4 : 1) * (1 - drop)
                context.stroke(shape, with: .color(ghost ? kind.color : kind.edge), lineWidth: 1.5)
            }
            if guided { for n in 0..<kind.count { note(n, CGFloat(width), ghost: true) } }
            let live = !example && run.blowing && index == run.part
            for (n, length) in (live ? notes[index] + [held] : notes[index]).enumerated() {
                note(n, CGFloat(length) / CGFloat(run.unit), ghost: false)
            }
            if fall < 1, kind != .tekiah, fallen.indices.contains(index) {
                for (n, length) in fallen[index].enumerated() {
                    note(n, CGFloat(length) / CGFloat(run.unit), ghost: false, drop: fall)
                }
            }
        }
    }

    private var horn: some View {
        let sounding = run.blowing || showing?.sounding == true
        return ZStack {
            RadialGradient(colors: [Color(hex: "FFE3B8"), Color(hex: "FBD0A4")], center: .center, startRadius: 0, endRadius: 330)
            Art("logo_shofar").padding(.vertical, 8).scaleEffect(sounding ? 1.05 : 1)
            if sounding { waves.padding(.vertical, 8) }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .clipShape(RoundedRectangle(cornerRadius: 26))
        .contentShape(Rectangle())
        .gesture(DragGesture(minimumDistance: 0).updating($finger) { _, down, _ in down = true })
        .teaches("blow", s.stage == 0 && ready, (0.5, 0.55), (0.5, 0.56))
        .accessibilityElement()
        .accessibilityLabel("השופר. לוחצים ומחזיקים כדי לתקוע, ומרימים כדי להפסיק")
        // VoiceOver passes the touches on, because the length of the press is the whole game.
        .accessibilityAddTraits(.allowsDirectInteraction)
        .accessibilityIdentifier("shofar")
        .overlay(alignment: .bottomTrailing) {
            if !s.solved {
                Tile(round.mode == .echo && heard ? "▶ שוב" : "▶ השמעה", action: listen)
                    .frame(width: 112).disabled(example != nil).opacity(example == nil ? 1 : 0.5)
                    .accessibilityIdentifier("shofar-listen").padding(10)
            }
        }
    }

    private var waves: some View {
        Canvas { context, size in
            let unit = min(size.width, size.height) / 96
            let wave = CGFloat(now % 450) / 450
            let bell = CGPoint(x: size.width / 2 + 28 * unit, y: size.height / 2 - 26 * unit)
            for index in 0..<3 {
                let reach = (11 + 8 * CGFloat(index) + 5 * wave) * unit
                let arc = Path { path in
                    path.addArc(center: bell, radius: reach, startAngle: .degrees(228), endAngle: .degrees(312), clockwise: false)
                }
                context.opacity = (1 - CGFloat(index) * 0.22) * (1 - wave * 0.4)
                context.stroke(arc, with: .color(Color(hex: "C26A1C")), style: StrokeStyle(lineWidth: 2.4 * unit, lineCap: .round))
            }
        }
        .environment(\.layoutDirection, .leftToRight)
        .allowsHitTesting(false)
    }
}
