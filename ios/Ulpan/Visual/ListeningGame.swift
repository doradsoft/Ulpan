import AVFoundation
import CoreMotion
import SwiftUI
import UIKit

/// The run on the board, its clock, and the moments that its pictures move by.
@MainActor
final class ListeningPlay: ObservableObject {
    private(set) var run: CallRun
    private(set) var stage: Int
    @Published var started: Bool
    /// The syllable that is heard now, or how many there are once the call was heard.
    @Published private(set) var syllable = -1
    private(set) var called = Date.distantPast
    private(set) var jumped = Date.distantPast
    private(set) var turned = Date.distantPast
    private var rattle = Rattle()
    /// Milliseconds that the board was played. It stands still while the player is away.
    private var now = 0
    static let step = 40

    init(_ round: ListeningRound, stage: Int) {
        run = CallRun(round)
        self.stage = stage
        started = stage > 0
    }

    var haman: Bool { run.round.haman }
    /// Different for every call that has to be heard.
    var turn: Int { stage * 100_000 + run.attempt }

    /// Only a real change draws the board again.
    private func change(_ body: (inout CallRun) -> Void) {
        let old = run
        var next = run
        body(&next)
        let same = old.phase == next.phase && old.index == next.index && old.place == next.place && old.attempt == next.attempt
        if !same { objectWillChange.send() }
        run = next
        let date = Date()
        if old.attempt != next.attempt {
            called = date
            // Nothing of the next call was heard yet.
            syllable = -1
        }
        if old.place != next.place { jumped = date }
        if old.phase != next.phase { turned = date }
    }

    func start() { change { $0.start() } }

    func move(to place: CallPlace) {
        if run.phase == .ready || run.phase == .done || run.phase == .missed && !haman { return }
        change { $0.move(to: place) }
    }

    func strike() { rattle.burst(now) }
    func shaken() { rattle.pulse(now) }
    func lift() { rattle.lift() }
    func follow(_ point: CGPoint, least: CGFloat) {
        rattle.follow(0, point.x, least: least, now)
        rattle.follow(1, point.y, least: least, now)
    }

    func tick() {
        now += Self.step
        if haman { move(to: rattle.on(now) ? .land : .sea) }
        change { $0.tick(Self.step) }
    }

    func retry(_ round: ListeningRound?) {
        syllable = -1
        change { $0.retry(round) }
    }

    /// Reads the call of now. The run hears when its key word begins and when it ends.
    func recite(_ reader: BoardReader) async {
        let reading = run.call.spoken
        var going: Bool { !Task.isCancelled && (run.phase == .listen || run.phase == .open) }
        func reached(_ index: Int) {
            guard run.phase == .listen || run.phase == .open else { return }
            syllable = index
            if index >= run.call.key { change { $0.open() } }
        }
        while going {
            change { $0.rewind() }
            syllable = -1
            switch await reader.narrate(reading, onSyllable: { reached($0) }) {
            case .whole: break
            case .silent:
                // Without a voice the words still come one after the other.
                for index in reading.spans.indices where going {
                    reached(index)
                    try? await Task.sleep(for: .milliseconds(210))
                }
            case .stopped:
                // The player asked for the question again. The call waits for its end.
                repeat { try? await Task.sleep(for: .milliseconds(200)) } while !Task.isCancelled && !reader.idle
                continue
            }
            guard going else { return }
            change { $0.spoken() }
            syllable = reading.spans.count
            return
        }
    }
}

/// Feels the phone itself.
private final class ShakeMonitor {
    private let manager = CMMotionManager()
    private var last = 0.0

    func start(_ shaken: @escaping () -> Void) {
        guard manager.isDeviceMotionAvailable, !manager.isDeviceMotionActive else { return }
        manager.deviceMotionUpdateInterval = 1.0 / 50.0
        manager.startDeviceMotionUpdates(to: .main) { [weak self] motion, _ in
            guard let self, let motion else { return }
            let own = motion.userAcceleration
            guard (own.x * own.x + own.y * own.y + own.z * own.z).squareRoot() > 0.92, motion.timestamp - last >= 0.08 else { return }
            last = motion.timestamp
            shaken()
        }
    }

    func stop() { manager.stopDeviceMotionUpdates() }
}

final class ListeningSounds {
    private var players = [String: AVAudioPlayer]()

    static func url(_ name: String) -> URL? { Bundle.main.url(forResource: name, withExtension: "wav") }

    func play(_ name: String, loop: Bool = false) {
        if players[name] == nil, let url = Self.url(name) { players[name] = try? AVAudioPlayer(contentsOf: url) }
        guard let player = players[name] else { return }
        player.numberOfLoops = loop ? -1 : 0
        player.currentTime = 0
        player.play()
    }

    func stop(_ name: String) { players[name]?.stop() }

    func release() {
        players.values.forEach { $0.stop() }
        players.removeAll()
    }
}

struct ListeningGame: View {
    static let seaQuestion = Reading("קפ|צו ל|צד ש|תש|מ|עו", "kif|tsˈu la|tsˈad ʃe|tiʃ|mˈe|ʔu")
    static let hamanQuestion = Reading("הר|עי|שו רק כש|שומ|עים ה|מן", "haʁ|ʔˈi|ʃu ʁˈak kʃe|ʃom|ʔˈim ha|mˈan")

    @ObservedObject var s: GameSession
    @State private var rounds: [ListeningRound] = []

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                ListeningBoard(s: s, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .onAppear {
            guard rounds.isEmpty else { return }
            rounds = DealHistory.dealRounds(key: "\(s.id):\(s.level.rawValue)", signature: \.signature) {
                ListeningBook.shared.deal(s.id, s.level)
            }
        }
    }
}

private struct ListeningBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject private var reader: BoardReader
    let round: ListeningRound
    let total: Int
    @StateObject private var play: ListeningPlay
    @Environment(\.scenePhase) private var scene
    @Environment(\.isEnabled) private var enabled
    @State private var shakes = ShakeMonitor()
    @State private var sounds = ListeningSounds()
    @State private var press: CGPoint?
    @State private var swiped = false

    init(s: GameSession, round: ListeningRound, total: Int) {
        self.s = s
        self.round = round
        self.total = total
        reader = s.reader
        _play = StateObject(wrappedValue: ListeningPlay(round, stage: s.stage))
    }

    private struct Moment: Equatable {
        let active: Bool
        let value: Int
    }

    private var active: Bool { play.started && enabled && scene == .active && !s.solved }
    private var noisy: Bool { play.haman && play.run.place == .land && active }

    var body: some View {
        let phase = play.run.phase
        ZStack {
            GeometryReader { space in
                TimelineView(.animation(minimumInterval: 1 / 60, paused: !enabled || scene != .active)) { time in
                    if play.haman {
                        MegillahScene(play: play, level: s.level, solved: s.solved, marked: s.hint, noisy: noisy,
                                      size: space.size, date: time.date)
                    } else {
                        ShoreScene(play: play, level: s.level, solved: s.solved, hint: s.hint, size: space.size, date: time.date)
                    }
                }
                .contentShape(Rectangle())
                .gesture(play.haman ? nil : jumping(space.size))
                .simultaneousGesture(play.haman ? swinging(space.size) : nil)
                .onContinuousHover { hover in
                    guard play.haman else { return }
                    if case .active(let point) = hover { play.follow(point, least: 45) } else { play.lift() }
                }
                .overlay { controls(space.size) }
            }
            if !play.started {
                Button {
                    reader.stop()
                    play.started = true
                } label: {
                    Text("מתחילים").font(.perek(.title, .bold)).foregroundStyle(.white)
                        .padding(.horizontal, 32).frame(minHeight: 60)
                        .background(Color.tealGame, in: RoundedRectangle(cornerRadius: 20))
                }
                .buttonStyle(.plain).accessibilityIdentifier("listening-start")
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .frame(maxWidth: 940)
        // Left and right are the same for everyone.
        .environment(\.layoutDirection, .leftToRight)
        .onAppear(perform: begin)
        .onDisappear {
            shakes.stop()
            sounds.release()
        }
        // Later stages start by themselves, after their question.
        .task(id: Moment(active: active, value: phase == .ready ? 1 : 0)) {
            guard active, phase == .ready else { return }
            guard await rest(s.stage > 0 ? 700 : 250), await quietReader() else { return }
            play.start()
        }
        .task(id: Moment(active: active, value: play.turn)) {
            if active, play.run.attempt > 0 { await play.recite(reader) }
        }
        .task(id: active) {
            while active, await rest(ListeningPlay.step) {
                // The time stands still while the question is read again.
                if reader.idle || [.listen, .open, .missed].contains(play.run.phase) { play.tick() }
            }
        }
        .task(id: Moment(active: active, value: phase == .missed ? 1 : 0)) {
            guard active, phase == .missed, await rest(2500), await quietReader() else { return }
            // Whoever still makes noise is not ready to listen.
            while play.haman, play.run.place == .land { guard await rest(100) else { return } }
            play.retry(play.haman ? nil : ListeningBook.shared.dealSea(s.level, stage: s.stage))
        }
        .onChange(of: phase) { _, new in
            if new == .done { s.answer(true) }
            if new == .missed { s.answer(false) }
        }
        .onChange(of: active, initial: true) { _, on in
            guard play.haman else { return }
            if on { shakes.start { MainActor.assumeIsolated { play.shaken() } } } else { shakes.stop() }
        }
        .onChange(of: noisy && reader.soundOn) { _, on in
            if on { sounds.play("gragger", loop: true) } else { sounds.stop("gragger") }
        }
        .onChange(of: play.run.place) { _, place in
            if !play.haman, place == .sea, reader.soundOn, active { sounds.play("splash") }
        }
    }

    private func begin() {
        let source = play.haman ? round.source ?? "מרעישים, ואז משתתקים ומקשיבים"
            : s.level == .baby ? "מקשיבים וקופצים"
            : round.calls.contains { $0.decoy } ? "לא כל מילה מקפיצה, ומי שטועה חוזר להתחלה" : "מי שטועה חוזר להתחלה"
        s.begin(total: total, question: (play.haman ? ListeningGame.hamanQuestion : ListeningGame.seaQuestion).text,
                source: source, hint: !(play.haman && s.level == .baby), hintDuration: 5)
        s.onNumber = { index in
            if play.haman { if index == 0 { play.strike() } }
            else if let place = CallPlace(rawValue: index) { play.move(to: place) }
        }
        var seen = Set<Reading>()
        reader.prepare(round.calls.map(\.spoken).filter { seen.insert($0).inserted })
    }

    /// Whether the time passed without an interruption.
    private func rest(_ milliseconds: Int) async -> Bool {
        do { try await Task.sleep(for: .milliseconds(milliseconds)) } catch { return false }
        return !Task.isCancelled
    }

    private func quietReader() async -> Bool {
        while !reader.idle { guard await rest(100) else { return false } }
        return !Task.isCancelled
    }

    /// A swipe jumps at once, and a tap jumps to its side.
    private func jumping(_ size: CGSize) -> some Gesture {
        DragGesture(minimumDistance: 0)
            .onChanged { touch in
                if touch.startLocation != press { swiped = false }
                press = touch.startLocation
                guard !swiped, abs(touch.translation.width) > 36 else { return }
                swiped = true
                play.move(to: touch.translation.width < 0 ? .sea : .land)
            }
            .onEnded { touch in
                if !swiped { play.move(to: touch.startLocation.x < size.width * 0.52 ? .sea : .land) }
                swiped = false
                press = nil
            }
    }

    private func swinging(_ size: CGSize) -> some Gesture {
        DragGesture(minimumDistance: 0)
            .onChanged { touch in
                if press == nil {
                    play.lift()
                    if MegillahScene.gragger(size).insetBy(dx: -8, dy: -8).contains(touch.startLocation) { play.strike() }
                }
                press = touch.startLocation
                play.follow(touch.location, least: 22)
            }
            .onEnded { _ in
                press = nil
                play.lift()
            }
    }

    /// The pictures are one drawing. These are its parts for a screen reader.
    @ViewBuilder private func controls(_ size: CGSize) -> some View {
        if play.haman {
            let place = MegillahScene.gragger(size)
            Color.clear.frame(width: place.width, height: place.height)
                .teaches("rattle", play.run.phase == .ready, (0.15, 0.3), (0.85, 0.3), (0.15, 0.3), (0.85, 0.3))
                .accessibilityElement().accessibilityLabel("רעשן").accessibilityAddTraits(.isButton)
                .accessibilityAction { play.strike() }.accessibilityIdentifier("gragger")
                .position(x: place.midX, y: place.midY).allowsHitTesting(false)
        } else {
            HStack(spacing: 0) {
                ForEach([CallPlace.sea, .land], id: \.rawValue) { side in
                    Color.clear.frame(width: size.width * (side == .sea ? 0.52 : 0.48))
                        .accessibilityElement().accessibilityLabel(side == .sea ? "ים" : "יבשה").accessibilityAddTraits(.isButton)
                        .accessibilityAction { play.move(to: side) }.accessibilityIdentifier("side-\(side.rawValue)")
                }
            }
            .teaches("jump", play.run.phase == .ready, (0.78, 0.7), (0.25, 0.7)).allowsHitTesting(false)
        }
    }
}

/// How far something is that takes `duration` seconds from `start`, from 0 to 1.
private func part(_ date: Date, since start: Date, _ duration: Double, wait: Double = 0) -> CGFloat {
    CGFloat(min(1, max(0, (date.timeIntervalSince(start) - wait) / duration)))
}

private let calling: Set<CallRun.Phase> = [.listen, .open, .react, .noise, .hush, .rest]

/// One dot for each call, from the right.
private struct CallSteps: View {
    let run: CallRun
    let solved: Bool

    var body: some View {
        HStack(spacing: 6) {
            ForEach(run.round.calls.indices.reversed(), id: \.self) { index in
                Circle().fill(Color(hex: solved || index < run.index ? "1F9D55" : "C9D6D6")).frame(width: 11, height: 11)
            }
        }
        .padding(.horizontal, 10).padding(.vertical, 6).background(.white.opacity(0.8), in: Capsule())
        .accessibilityHidden(true)
    }
}

private struct Bubble: ViewModifier {
    func body(content: Content) -> some View {
        content.foregroundStyle(Color(hex: "25414C")).background(.white, in: RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: "25414C"), lineWidth: 3))
    }
}

private struct Backdrop: View {
    let name: String
    var body: some View {
        if let image = Art.load(name) { Image(uiImage: image).resizable().accessibilityHidden(true) }
    }
}

extension Reading {
    /// What was heard until now.
    func heard(_ syllable: Int) -> String {
        guard syllable >= 0, !spans.isEmpty else { return "" }
        return String(text[..<spans[min(syllable, spans.count - 1)].upperBound])
    }
}

private struct ShoreScene: View {
    @ObservedObject var play: ListeningPlay
    let level: Level
    let solved, hint: Bool
    let size: CGSize
    let date: Date

    var body: some View {
        let run = play.run
        let w = size.width, h = size.height
        let live = !solved && calling.contains(run.phase)
        ZStack(alignment: .topLeading) {
            Backdrop(name: "object_shore").frame(width: w, height: h)
            if hint, live {
                let sea = run.call.target == .sea
                Color(hex: "FFE45C").opacity(0.44).frame(width: w * (sea ? 0.52 : 0.48), height: h).offset(x: sea ? 0 : w * 0.52)
            }
            label("ים", "11506E").position(x: 42, y: h * 0.27)
            label("יבשה", "7A4D12").position(x: w - 52, y: h * 0.27)
            caller(run, live: live)
            if live || run.phase == .missed { bubble(run) }
            boy(run)
            CallSteps(run: run, solved: solved).position(x: w / 2, y: h - 20)
        }
        .frame(width: w, height: h)
    }

    private func label(_ text: String, _ color: String) -> some View {
        Text(text).font(.perek(fixed: size.height < 380 ? 18 : 23, .bold)).foregroundStyle(Color(hex: color))
            .padding(.horizontal, 12).padding(.vertical, 3).background(.white.opacity(0.87), in: RoundedRectangle(cornerRadius: 14))
            .accessibilityHidden(true)
    }

    /// A friend who shows toddlers the way, and teases the older ones.
    private func caller(_ run: CallRun, live: Bool) -> some View {
        let trick = run.call.trick
        let way: CGFloat = !live || (level != .baby && !trick) ? 0 : (run.call.target == .land ? 1 : -1) * (trick ? -1 : 1)
        let lead = way == 0 ? 0 : part(date, since: play.called, 0.72, wait: 0.15)
        let tall = size.height * 0.29
        return ZStack {
            Art("object_kid_girl").frame(width: tall * 240 / 410, height: tall)
            Art("object_megaphone").frame(width: tall * 0.37, height: tall * 0.37).rotationEffect(.degrees(8))
                .scaleEffect(x: -1).offset(x: -tall * 0.32, y: -tall * 0.17)
        }
        .position(x: size.width * (0.52 + 0.18 * way * lead), y: size.height * (0.355 - 0.09 * sin(lead * .pi)))
    }

    private func bubble(_ run: CallRun) -> some View {
        let tall = min(84, size.height * 0.16)
        // Reading ahead does not help. After a mistake the whole call stays, to compare it with what was heard.
        let whole = level == .baby || run.phase == .missed
        let text = whole ? run.call.spoken.text : run.call.spoken.heard(play.syllable)
        return HStack(spacing: 10) {
            Text(text).font(.perek(fixed: min(42, max(22, size.height * 0.075)), .bold)).lineLimit(1)
                .accessibilityIdentifier("call")
            if let art = run.call.art, !text.isEmpty { Art(art).frame(width: tall - 10, height: tall - 10) }
        }
        .padding(.horizontal, 18).frame(minWidth: tall).frame(height: tall).modifier(Bubble())
        .scaleEffect(0.5 + 0.5 * part(date, since: play.called, 0.22))
        .position(x: size.width * 0.52, y: size.height * 0.025 + tall / 2)
    }

    private func boy(_ run: CallRun) -> some View {
        let tall = size.height * 0.4, wide = size.height * 0.4 * 240 / 420
        let wet = run.place == .sea
        let jump = part(date, since: play.jumped, 0.36)
        let from: CGFloat = wet ? 0.78 : 0.25, to: CGFloat = wet ? 0.25 : 0.78
        let time = date.timeIntervalSinceReferenceDate
        let cheer: CGFloat = solved ? abs(CGFloat(sin(time * 6))) * 0.12 : 0
        let fall = run.phase == .missed ? part(date, since: play.turned, 1) : 0
        let splash = wet ? part(date, since: play.jumped, 0.6, wait: 0.25) : 1
        return ZStack(alignment: .topLeading) {
            // Only the part above the water shows.
            Art(solved ? "object_kid_boy_lift" : "object_kid_boy").frame(width: wide, height: tall)
                .mask(alignment: .top) { Rectangle().frame(width: wide * 1.4, height: tall * (wet ? 0.64 : 1.2)) }
            if wet {
                Ellipse().fill(Color(hex: "7FD0EF")).overlay(Ellipse().strokeBorder(Color(hex: "D8F4FF"), lineWidth: 3))
                    .frame(width: wide * 1.24, height: tall * 0.1)
                    .mask(alignment: .bottom) { Rectangle().frame(width: wide * 1.3, height: tall * 0.055) }
                    .offset(x: -wide * 0.12, y: tall * 0.59)
            }
        }
        .frame(width: wide, height: tall, alignment: .topLeading)
        .rotationEffect(.degrees(9 * Double(sin(fall * 4 * .pi))))
        .overlay(alignment: .bottom) {
            if splash > 0, splash < 1 {
                Art("object_splash").frame(width: wide * 2.3, height: wide * 1.6)
                    .scaleEffect(x: 0.5 + min(splash, 0.5), y: splash < 0.5 ? 0.2 + splash * 1.6 : 1.4 - splash * 0.8, anchor: .bottom)
                    .opacity(min(1, 2 - splash * 2)).fixedSize()
            }
        }
        .position(x: size.width * (from + (to - from) * jump), y: size.height * 0.7 - tall * (0.34 * sin(jump * .pi) + cheer))
        .accessibilityHidden(true)
    }
}

private struct MegillahScene: View {
    @ObservedObject var play: ListeningPlay
    let level: Level
    let solved, marked, noisy: Bool
    let size: CGSize
    let date: Date

    /// Where the gragger is on a board of this size.
    static func gragger(_ size: CGSize) -> CGRect {
        let tall = size.height * (size.height > size.width ? 0.32 : 0.37)
        return CGRect(x: size.width / 2 - tall * 5 / 12, y: size.height * 0.95 - tall, width: tall * 5 / 6, height: tall)
    }

    var body: some View {
        let run = play.run
        let w = size.width, h = size.height
        let tall = h > w
        let time = date.timeIntervalSinceReferenceDate
        let place = Self.gragger(size)
        ZStack(alignment: .topLeading) {
            Backdrop(name: "object_shul").frame(width: w, height: h)
            Art("object_dad").frame(width: h * 0.48, height: h * 0.48).position(x: w / 2, y: h * 0.255)
            scroll(run, tall: tall)
            ForEach(0..<2, id: \.self) { index in
                let child = h * (tall ? 0.29 : 0.34)
                let side = w * 0.04 + child * 0.3
                let jump = noisy || solved ? abs(CGFloat(sin(time * 9 + Double(index)))) * child * 0.14 : 0
                Art(index == 0 ? "object_kid_boy_lift" : "object_kid_friend").frame(width: child, height: child)
                    .position(x: index == 0 ? side : w - side, y: h * 0.95 - child / 2 - jump)
            }
            Art("object_gragger").frame(width: place.width, height: place.height)
                .rotationEffect(.degrees(noisy ? 34 * sin(time * 20) : -8), anchor: UnitPoint(x: 0.5, y: 0.91))
                .position(x: place.midX, y: place.midY)
            if run.phase == .hush, !solved { gabbai }
            CallSteps(run: run, solved: solved).position(x: w / 2, y: h - 20)
        }
        .frame(width: w, height: h)
    }

    private func scroll(_ run: CallRun, tall: Bool) -> some View {
        let height = size.height * (tall ? 0.43 : 0.4)
        let shut = run.phase == .missed ? sin(part(date, since: play.turned, 0.5) * .pi) : 0
        let width = min(size.width * 0.9, 720) * (1 - shut * 0.6)
        let inner = CGSize(width: max(1, min(size.width * 0.9, 720) - 48), height: max(1, height - 20))
        return ZStack {
            Color(hex: "FDF3D8").border(Color(hex: "D5B06C"), width: 2)
            if level == .baby {
                if calling.contains(run.phase), !solved { name(run.call, tall: tall, inner) }
            } else {
                VerseText(words: words(run), size: inner).equatable().frame(width: inner.width, height: inner.height)
            }
        }
        .frame(width: width, height: height).clipped()
        .overlay {
            HStack {
                ForEach(0..<2, id: \.self) { index in
                    if index == 1 { Spacer(minLength: 0) }
                    RoundedRectangle(cornerRadius: 10)
                        .fill(LinearGradient(colors: ["A5672F", "DBA066", "7D4A23"].map { Color(hex: $0) }, startPoint: .leading, endPoint: .trailing))
                        .frame(width: 20)
                }
            }
            .frame(width: width + 18, height: height + 24)
        }
        .position(x: size.width / 2, y: size.height * 0.19 + height / 2)
    }

    @ViewBuilder private func name(_ call: ListeningCall, tall: Bool, _ space: CGSize) -> some View {
        let text = Text(call.spoken.text).font(.perek(fixed: min(54, space.height * 0.28), .bold))
            .foregroundStyle(Color(hex: "2B2018")).lineLimit(1).minimumScaleFactor(0.5).accessibilityIdentifier("call")
        if tall {
            VStack(spacing: 2) { text; Art(call.art ?? "") }.frame(width: space.width, height: space.height)
        } else {
            HStack(spacing: 18) { Art(call.art ?? ""); text }.frame(width: space.width, height: space.height)
        }
    }

    /// The gabbai asks for quiet, because every word has to be heard.
    private var gabbai: some View {
        let man = size.height * 0.56
        let away = 1 - part(date, since: play.turned, 0.25)
        return ZStack(alignment: .topLeading) {
            Art("object_guest").frame(width: man, height: man)
                .position(x: size.width * 0.98 - man * 0.29 + man * away, y: size.height * 0.98 - man / 2)
            Text("ששש...").font(.perek(fixed: min(34, max(20, size.height * 0.06)), .bold))
                .environment(\.layoutDirection, .rightToLeft)
                .padding(.horizontal, 16).padding(.vertical, 5).modifier(Bubble())
                .frame(width: size.width - man * 0.52, alignment: .trailing).offset(y: size.height * 0.43)
        }
    }

    /// The verse with the looks of each word. The word that is read now stands out.
    private func words(_ run: CallRun) -> [VerseText.Word] {
        let waiting = run.phase == .missed || run.phase == .ready
        return run.round.calls.enumerated().flatMap { c, call -> [VerseText.Word] in
            let reading = call.spoken, parts = reading.words
            let heard = c == run.index && !solved && !waiting
            let whole = play.syllable >= reading.spans.count
            let at = heard && reading.spans.indices.contains(play.syllable) ? reading.spans[play.syllable].lowerBound : nil
            return parts.enumerated().map { w, word in
                let begun = whole || (at.map { $0 >= word.lowerBound } ?? false)
                let past = solved || !waiting && (c < run.index || heard && begun)
                let now = at.map { word.contains($0) } ?? false
                let look: VerseText.Look = marked && call.target == .land && w == parts.count - 1 ? .marked
                    : now ? .now : past ? .past : level == .teen && !solved ? .covered : .coming
                return VerseText.Word(text: String(reading.text[word]), look: look)
            }
        }
    }
}

struct VerseText: View, Equatable {
    enum Look { case coming, past, now, marked, covered }
    struct Word: Equatable {
        let text: String
        let look: Look
    }

    let words: [Word]
    let size: CGSize

    nonisolated static func == (a: Self, b: Self) -> Bool { a.words == b.words && a.size == b.size }

    var body: some View {
        let points = Self.fit(words.map(\.text).joined(separator: " "), in: size)
        Text(styled).font(.perek(fixed: points, .bold)).lineSpacing(points * 0.12)
            .multilineTextAlignment(.center).minimumScaleFactor(0.6)
            .environment(\.layoutDirection, .rightToLeft).accessibilityIdentifier("verse")
    }

    /// The largest letters that keep the whole verse on the scroll.
    nonisolated static func fit(_ text: String, in size: CGSize) -> CGFloat {
        var points: CGFloat = 44
        while points > 12 {
            let font = UIFont(name: Perek.face(.bold), size: points) ?? .boldSystemFont(ofSize: points)
            let style = NSMutableParagraphStyle()
            style.lineSpacing = points * 0.12
            let box = (text as NSString).boundingRect(with: CGSize(width: size.width - 4, height: .greatestFiniteMagnitude),
                                                      options: [.usesLineFragmentOrigin, .usesFontLeading],
                                                      attributes: [.font: font, .paragraphStyle: style], context: nil)
            if box.height <= size.height - 4 { break }
            points -= 1
        }
        return points
    }

    private var styled: AttributedString {
        var result = AttributedString()
        for (index, word) in words.enumerated() {
            if index > 0 { result.append(AttributedString(" ")) }
            var part = AttributedString(word.text)
            switch word.look {
            case .coming: part.foregroundColor = Color(hex: "8D7A5C")
            case .past: part.foregroundColor = Color(hex: "2B2018")
            case .now:
                part.foregroundColor = Color(hex: "2B2018")
                part.backgroundColor = Color(hex: "FFD35C")
            case .marked:
                part.foregroundColor = Color.white
                part.backgroundColor = Color(hex: "D9473A")
            case .covered:
                // The same color for the word and its cover.
                part.foregroundColor = Color(hex: "EBD9AF")
                part.backgroundColor = Color(hex: "EBD9AF")
            }
            result.append(part)
        }
        return result
    }
}
