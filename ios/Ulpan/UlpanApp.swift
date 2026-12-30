import SwiftUI

@main
struct UlpanApp: App {
    var body: some Scene {
        WindowGroup {
            LibraryRoot()
                .environment(\.layoutDirection, .rightToLeft)
                .environment(\.locale, Locale(identifier: "he_IL"))
                .font(.perek(19))
                .tint(.tealGame).foregroundStyle(Color.ink)
                .preferredColorScheme(.light)
        }
    }
}

struct LibraryRoot: View {
    @Environment(\.scenePhase) private var phase
    @StateObject private var reader = BoardReader()
    @State private var level = Level.big
    @State private var session: GameSession?

    var body: some View {
        ZStack {
            Color.paper.ignoresSafeArea()
            Home(level: $level) { lesson, age, today in
                level = age
                session = GameSession(lesson: lesson, level: age, today: today, reader: reader)
            }
            .opacity(session == nil ? 1 : 0)
            .disabled(session != nil)
            .accessibilityElement(children: .contain)
            .accessibilityHidden(session != nil)

            if let s = session {
                GameScreen(s: s, reader: reader, exit: {
                    s.leave()
                    session = nil
                }, restart: { nextLevel in
                    s.leave()
                    level = nextLevel ?? s.level
                    Analytics.visit.level(level)
                    session = s.restarted(at: nextLevel)
                })
                .id(ObjectIdentifier(s))
            }
        }
        .onChange(of: phase) { _, value in
            if value != .active { reader.stop() }
            if value == .background { Analytics.visit.pause() }
            if value == .active { Analytics.visit.resume() }
        }
        #if DEBUG && targetEnvironment(simulator)
        .task {
            guard let id = ProcessInfo.processInfo.environment["ULPAN_CAPTURE"] else { return }
            if id != "HOME" {
                guard let lesson = Catalog.shared.cards.first(where: { $0.id == id }) else { return }
                let age = LibraryFilter().level(for: lesson, preferred: level)
                let game = GameSession(lesson: lesson, level: age, today: .today(), reader: reader)
                session = game
                while game.question.isEmpty && !Task.isCancelled {
                    try? await Task.sleep(for: .milliseconds(100))
                }
            }
            guard !Task.isCancelled else { return }
            let marker = FileManager.default.temporaryDirectory.appendingPathComponent("ulpan-ready")
            try? id.write(to: marker, atomically: true, encoding: .utf8)
        }
        #endif
    }
}

extension EnvironmentValues {
    @Entry var gameViewportWidth: CGFloat? = nil
    @Entry var pageWideBook: Bool = false
}

struct GameScreen: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let exit: () -> Void
    let restart: (Level?) -> Void
    @Environment(\.scenePhase) private var scenePhase
    @State private var choosing = false
    @State private var studying = false
    @State private var pageWideBook = false
    @FocusState private var focused: Bool
    private var readingSiddur: Bool { s.id == "PRAYER_ORDER" && s.showingDetail }

    var body: some View {
        GeometryReader { g in
            let compact = g.size.height < 500
            VStack(spacing: compact ? 2 : 6) {
                toolbar(width: g.size.width)
                prompt.frame(height: compact ? 28 : 40)
                Taught(teacher: s.teacher) { Paired(pairs: s.pairs) { board } }.frame(maxWidth: .infinity, maxHeight: .infinity)
                    .disabled(["LIGHT_SEQUENCE", "SHOFAR", "HAMAN", "SEA_LAND"].contains(s.id) && (studying || choosing))
                    .accessibilityElement(children: .contain)
                    .accessibilityIdentifier("board-" + s.id)
                    .environment(\.gameViewportWidth, g.size.width)
                    .environment(\.pageWideBook, pageWideBook)
                footer.frame(height: compact ? 44 : 60)
            }
            .frame(maxWidth: 1150).padding(.horizontal, compact ? 6 : 12)
            .frame(maxWidth: .infinity)
        }
        .background(Color.paper)
        .onChange(of: s.stage) { _, _ in pageWideBook = false }
        .focusable(!s.writing || s.solved)
        .onChange(of: !s.writing || s.solved) { _, acceptsFocus in focused = acceptsFocus }
        .focusEffectDisabled()
        .focused($focused)
        .onAppear { if !s.writing || s.solved { focused = true } }
        .accessibilityAction(.escape) { goBack() }
        .onKeyPress(.escape) {
            goBack()
            return .handled
        }
        .onKeyPress(.return) {
            guard !studying, !choosing, !s.showingDetail, !s.writing else { return .ignored }
            if s.solved { advance(); return .handled }
            guard let enter = s.onEnter else { return .ignored }
            enter()
            return .handled
        }
        .onKeyPress(.space, phases: [.down, .up]) { press in
            guard !studying, !choosing, !s.writing, let hold = s.onSpace else { return .ignored }
            hold(press.phase == .down)
            return .handled
        }
        .onKeyPress(phases: .down) { press in
            guard !studying, !choosing, !s.showingDetail, !s.writing, !s.solved, press.modifiers.intersection([.command, .control, .option]).isEmpty,
                  let c = press.characters.lowercased().first else { return .ignored }
            if let digit = c.wholeNumberValue, digit > 0, let number = s.onNumber {
                number(digit - 1)
                return .handled
            }
            let letters = Array("abcdefghijklmnopqrstuvwxyz")
            if let index = letters.firstIndex(of: c) ?? Array("אבגדהוזחטיכלמנסעפצקרשת").firstIndex(of: c),
               let letter = s.onLetter {
                letter(index)
                return .handled
            }
            return .ignored
        }
        .onDisappear { s.onNumber = nil; s.onLetter = nil; s.onEnter = nil; s.onSpace = nil }
        .disabled(readingSiddur)
        .allowsHitTesting(!studying && !readingSiddur)
        .accessibilityHidden(studying || readingSiddur)
        .overlay {
            if readingSiddur {
                // Keep the board mounted and pause its automatic advance while reading.
                SiddurReader(level: s.level, close: closeSiddur)
            } else if studying, let study = StudyText.units[s.id] {
                StudyPage(id: s.id, text: study) { studying = false }
            }
        }
    }

    private func closeSiddur() {
        s.showingDetail = false
        focused = true
    }

    private func goBack() {
        if readingSiddur { closeSiddur(); return }
        if studying { studying = false } else { exit() }
    }

    @ViewBuilder private var board: some View {
        switch s.lesson.screen {
        case "Math": MathGame(s: s)
        case "Continents": ContinentsGame(s: s)
        case "Quiz": QuizGame(s: s)
        case "Science": ScienceGame(s: s)
        case "Visual": VisualGame(s: s)
        case "Hebrew": HebrewGame(s: s)
        case "Language": LanguageGame(s: s)
        case "Sacred": SacredGame(s: s)
        default: Text("המשחק אינו זמין")
        }
    }

    private func toolbar(width: CGFloat) -> some View {
        HStack(spacing: 1) {
            Button(action: exit) {
                Art("ulpan").frame(width: 48, height: 44)
                    .overlay(alignment: .bottomLeading) {
                        Image(systemName: "house.fill").font(.caption.bold()).foregroundStyle(.white)
                            .padding(4).background(Color.tealGame, in: Circle())
                    }
            }
            .accessibilityLabel("לאולפן").accessibilityIdentifier("home")
            VStack(spacing: 0) {
                Text(s.lesson.title).font(.perek(23)).bold()
                Text("\(s.lesson.progress) \(s.progressOverride ?? s.stage + 1) מתוך \(s.total)")
                    .font(.perek(.subheadline, .bold)).foregroundStyle(Color.tealGame)
            }
            .lineLimit(1).minimumScaleFactor(0.5).frame(maxWidth: .infinity)
            if s.id == "PRAYER_ORDER", s.level >= .big {
                Button {
                    reader.stop()
                    s.showingDetail = true
                } label: {
                    VStack(spacing: 0) {
                        Image(systemName: "book.fill").font(.headline)
                        Text("סידור").font(.perek(.caption, .bold))
                    }.frame(width: 44, height: 44)
                }
                .accessibilityLabel("סידור").accessibilityIdentifier("siddur-open")
            }
            if s.id == "PRAYER_ORDER", s.level == .teen, !AmidahPages.compact(width) {
                Button { pageWideBook.toggle() } label: {
                    Text(pageWideBook ? "שני עמודים" : "דפדוף")
                        .font(.perek(.subheadline, .bold)).lineLimit(1).minimumScaleFactor(0.7)
                        .frame(width: 96, height: 44)
                        .background(.white, in: RoundedRectangle(cornerRadius: 12))
                        .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color.tealGame))
                }
                .accessibilityLabel(pageWideBook ? "הצגת שני עמודים יחד" : "מעבר לדפדוף בסידור")
                .accessibilityIdentifier("amidah-layout")
            }
            if StudyText.units[s.id] != nil {
                Button {
                    reader.stop()
                    s.dismissHint()
                    studying = true
                    Analytics.visit.study()
                } label: {
                    VStack(spacing: 0) {
                        Image(systemName: "book.fill").font(.headline)
                        Text("לימוד").font(.perek(.caption, .bold))
                    }.frame(width: 44, height: 44)
                }
                .accessibilityLabel("לימוד").accessibilityIdentifier("study")
            }
            if s.hasHint {
                Button { s.toggleHint() } label: {
                    Image(systemName: s.hint ? "lightbulb.fill" : "lightbulb").frame(width: 42, height: 44)
                }
                .accessibilityLabel("רמז").disabled(s.solved)
            }
            Button { choosing = true } label: {
                Image(systemName: s.level.symbol).frame(width: 42, height: 44)
            }
            .accessibilityLabel("דרגת קושי").accessibilityValue(s.level.accessibleLabel)
            .accessibilityIdentifier("age")
            .popover(isPresented: $choosing) {
                DifficultyPicker(s: s) { newLevel in
                    choosing = false
                    if s.level != newLevel { restart(newLevel) }
                }.presentationCompactAdaptation(.popover)
            }
            Button { reader.soundOn.toggle() } label: {
                Image(systemName: reader.soundOn ? "speaker.wave.2.fill" : "speaker.slash.fill")
                    .frame(width: 42, height: 44)
            }
            .accessibilityLabel(reader.soundOn ? "השתקת הצליל" : "הפעלת הצליל")
            .accessibilityIdentifier("sound")
        }.font(.perek(.title2))
    }

    private var prompt: some View {
        Button { s.repeatPrompt(replay: true) } label: {
            HStack(spacing: 6) {
                if !s.solved && reader.soundOn {
                    Image(systemName: "speaker.wave.2").font(.subheadline)
                }
                if s.solved {
                    Text(s.next == nil ? "יישר כוח! סיימתם את כל הסבבים" : "כל הכבוד!")
                } else {
                    SpokenPrompt(text: s.question, reader: reader)
                }
            }
            .lineLimit(2).minimumScaleFactor(0.58).multilineTextAlignment(.center)
            .font(.perek(.title3, .bold)).frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .buttonStyle(.plain).accessibilityIdentifier("prompt").disabled(s.solved)
    }

    private var footer: some View {
        HStack(spacing: 8) {
            message.frame(maxWidth: .infinity)
            if s.canSkip {
                Tile("דילוג לשלב הבא") { if let next = s.next, s.canSkip { s.jump(to: next, solved: false) } }
                    .frame(width: 130).accessibilityIdentifier("skip")
            }
        }
    }

    @ViewBuilder private var message: some View {
        if s.solved {
            AdvanceButton(final: s.next == nil,
                          active: !s.writing && scenePhase == .active && !choosing && !studying && !s.showingDetail && reader.choiceLines.isEmpty,
                          advance: advance)
                .id(s.boardID).frame(maxWidth: 420).accessibilityIdentifier("advance")
        } else if s.retrying {
            SpokenPrompt(text: "נסו שוב", reader: reader).font(.perek(.title2, .bold))
                .foregroundStyle(Color(hex: "A23D18")).accessibilityAddTraits(.isStaticText)
                .accessibilityIdentifier("retry")
        } else {
            VStack(spacing: 0) {
                if reader.failed { Text("הקריינות אינה זמינה").foregroundStyle(.secondary) }
                Text(s.source).lineLimit(3).multilineTextAlignment(.center)
            }.font(.perek(.subheadline)).minimumScaleFactor(0.7)
        }
    }

    private func advance() {
        guard s.solved else { return }
        if let next = s.next { s.jump(to: next, solved: false) }
        else { restart(nil) }
    }
}

private struct SpokenPrompt: View {
    let text: String
    @ObservedObject var reader: BoardReader
    var body: some View {
        let active = reader.reading(text).flatMap { reader.emphasis(for: $0) }
        SpokenText(text: text, active: active, emphasis: .perek(.title, .bold))
    }
}

extension Level {
    var accessibleLabel: String { "\(label), \(ageDescription)" }
}

struct AgeLabel: View {
    let level: Level?

    var body: some View {
        VStack(spacing: 1) {
            Text(level?.label ?? "הכל").font(.perek(.subheadline, .bold))
            // Isolate the number from the Hebrew layout, especially the trailing plus.
            Text(verbatim: "\u{2066}\(level?.ageRange ?? " ")\u{2069}")
                .font(.perek(.caption, .medium)).foregroundStyle(Color.tealGame)
                .environment(\.layoutDirection, .leftToRight)
        }
        .lineLimit(1).minimumScaleFactor(0.6)
    }
}

private struct DifficultyPicker: View {
    @ObservedObject var s: GameSession
    let change: (Level) -> Void
    @State private var dragging: Level?

    var body: some View {
        VStack {
            Text("דרגת קושי").font(.perek(.headline))
            HStack(spacing: 0) {
                ForEach(Level.allCases) { age in
                    let allowed = s.lesson.levels.contains(age)
                    Button {
                        if allowed { change(age) }
                    } label: {
                        VStack(spacing: 6) {
                            Image(systemName: age.symbol).font(.title2).frame(height: 36)
                            Circle().fill(age == (dragging ?? s.level) ? Color.tealGame : .white)
                                .overlay(Circle().stroke(Color.tealGame, lineWidth: 3)).frame(width: 30, height: 30)
                            AgeLabel(level: age).frame(height: 36)
                        }.frame(width: 64)
                    }
                    .buttonStyle(.plain).disabled(!allowed).grayscale(allowed ? 0 : 1).opacity(allowed ? 1 : 0.35)
                    .accessibilityLabel(age.accessibleLabel)
                    .accessibilityIdentifier("level-" + String(describing: age).uppercased())
                    .accessibilityAddTraits(age == s.level ? .isSelected : [])
                }
            }
            .background(Rectangle().fill(Color.tealGame.opacity(0.35)).frame(height: 5).padding(.horizontal, 30))
            .simultaneousGesture(DragGesture(minimumDistance: 8).onChanged { gesture in
                let index = 3 - Int(floor(gesture.location.x / 64))
                if let candidate = Level(rawValue: index), s.lesson.levels.contains(candidate) { dragging = candidate }
                else { dragging = nil }
            }.onEnded { _ in
                if let dragging { change(dragging) }
                dragging = nil
            })
        }.padding(12).background(Color.paper)
    }
}
