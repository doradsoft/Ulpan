import SwiftUI

struct AdventureGame: View {
    @ObservedObject var s: GameSession
    let pack: AdventurePack
    @State private var rounds = [Adventure]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                board(rounds[s.stage]).id(s.stage)
            }
        }
        .frame(maxWidth: 950, maxHeight: .infinity)
        .onAppear {
            guard rounds.isEmpty else { return }
            rounds = DealHistory.dealFresh(key: "\(s.id):\(s.level.rawValue)", attempts: 5,
                                           signature: { $0.first?.opening ?? "" }) {
                pack.deal(s.id, level: s.level)
            }
        }
    }

    @ViewBuilder private func board(_ exercise: Adventure) -> some View {
        switch exercise {
        case .room(let task): AdventureRoom(s: s, pack: pack, total: rounds.count, task: task)
        case .story(let task): AdventureStory(s: s, pack: pack, total: rounds.count, task: task)
        case .shop(let task): AdventureShop(s: s, pack: pack, total: rounds.count, task: task)
        }
    }
}

extension AdventurePack {
    @MainActor func choose(_ word: Word, reader: BoardReader) {
        if id == .english {
            reader.choose(word.he, after: reading(word.text))
        } else {
            preview([word.text], reader: reader)
        }
    }

    @MainActor func preview(_ lines: [String], reader: BoardReader) {
        let readings = lines.compactMap(reading)
        if let first = readings.first { reader.read(first, followedBy: Array(readings.dropFirst())) }
    }
}

/// Keep the listening control and the activity mounted when the device turns.
struct AdventurePage<Board: View>: View {
    @ObservedObject var s: GameSession
    let pack: AdventurePack
    let total: Int
    let exercise: Adventure
    @ViewBuilder let board: () -> Board

    private var story: Bool {
        if case .story = exercise { return true }
        return false
    }

    var body: some View {
        GeometryReader { area in
            let wide = area.size.width > area.size.height * 1.32
            let layout = wide ? AnyLayout(HStackLayout(spacing: 8)) : AnyLayout(VStackLayout(spacing: 8))
            let height = story ? min(255, area.size.height * 0.43) : min(124, area.size.height * 0.24)
            layout {
                AdventureSpeech(s: s, reader: s.reader, pack: pack, exercise: exercise)
                    .frame(width: wide ? area.size.width * (story ? 0.36 : 0.31) : nil, height: wide ? nil : max(56, height))
                board().frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .onAppear {
            let caption = story ? "לחיצה ארוכה על תמונה משמיעה את המשפט" : "לחיצה ארוכה על תמונה משמיעה אותה באנגלית"
            s.begin(total: total, question: exercise.instruction, source: caption,
                    hint: true, hintDuration: story ? 12 : 6, autoplay: { s.speakInstructions(exercise.lines.compactMap(pack.reading)) })
        }
    }
}

private struct AdventureSpeech: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let pack: AdventurePack
    let exercise: Adventure

    var body: some View {
        let model = exercise.visibleLines(s.level, hint: s.hint, solved: s.solved, audioAvailable: reader.soundOn && !reader.failed)
            .map { pack.reading($0) ?? Reading($0, "", speaker: pack.speaker) }
        let shape = RoundedRectangle(cornerRadius: 18)
        return HStack(spacing: 4) {
            Button {
                reader.recite(exercise.lines.compactMap(pack.reading), replay: true)
            } label: {
                Image(systemName: reader.soundOn ? "speaker.wave.2.fill" : "speaker.slash.fill")
                    .font(.title3).foregroundStyle(.white).frame(width: 44, height: 44)
                    .background(Color.tealGame, in: Circle())
            }
            .buttonStyle(.plain).disabled(!reader.soundOn)
            .accessibilityLabel("האזנה באנגלית").accessibilityIdentifier("language-replay")
            if case .story(let task) = exercise, !task.ordering, let question = model.last {
                VStack(spacing: 4) {
                    if model.count > 1 { scrollable(Array(model.dropLast())) }
                    wordLine(question, size: 18)
                        .lineLimit(2).minimumScaleFactor(0.65).multilineTextAlignment(.center)
                        .foregroundStyle(Color.tealGame).layoutPriority(1)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                scrollable(model)
            }
        }
        .padding(6).foregroundStyle(Color.ink)
        .background(Color(hex: s.lesson.fill), in: shape)
        .overlay(shape.stroke(Color(hex: s.lesson.edge)))
    }

    private func scrollable(_ lines: [Reading]) -> some View {
        GeometryReader { area in
            ScrollViewReader { proxy in
                ScrollView {
                    transcript(lines)
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity, minHeight: area.size.height)
                }
                .scrollBounceBehavior(.basedOnSize)
                .onChange(of: lines.firstIndex { reader.highlight(for: $0) != nil }) { _, index in
                    if let index { proxy.scrollTo(index) }
                }
                .onChange(of: s.solved || s.hint, initial: true) { _, visible in
                    if visible { proxy.scrollTo("translation") }
                }
            }
        }
    }

    private func wordLine(_ line: Reading, size: CGFloat) -> some View {
        SpokenWords(line: line, active: reader.emphasis(for: line), font: .perek(fixed: size, .bold),
                    emphasis: .perek(fixed: size * 1.18, .heavy)) { reader.previewWord($0, of: line) }
            .environment(\.layoutDirection, pack.rtl ? .rightToLeft : .leftToRight)
            .frame(maxWidth: .infinity)
            .disabled(!reader.soundOn)
    }

    private func transcript(_ lines: [Reading]) -> some View {
        let size: CGFloat = lines.count > 2 ? 17 : 21
        return VStack(spacing: 2) {
            if !lines.isEmpty {
                ForEach(lines.indices, id: \.self) { i in
                    wordLine(lines[i], size: size).id(i)
                }
            } else {
                Text("הקשיבו לסיפור").font(.perek(.title3, .bold))
                Text("להצגת הטקסט לחצו על רמז").font(.perek(.subheadline))
            }
            if s.solved || s.hint {
                Text(exercise.meaning).font(.perek(.headline)).foregroundStyle(Color.tealGame)
                    .accessibilityIdentifier("adventure-translation").id("translation")
            }
        }
    }
}

struct AdventureActions: View {
    let undo: () -> Void
    let clear: (() -> Void)?
    let canUndo: Bool
    let canCheck: Bool
    let submit: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            Button(action: undo) { Image(systemName: "arrow.uturn.backward").frame(width: 44, height: 44) }
                .accessibilityLabel("ביטול הבחירה האחרונה").accessibilityIdentifier("language-undo")
                .disabled(!canUndo)
            if let clear {
                Button(action: clear) { Image(systemName: "trash").frame(width: 44, height: 44) }
                    .accessibilityLabel("ריקון הסל").accessibilityIdentifier("shop-clear")
                    .disabled(!canUndo)
            }
            Tile(clear == nil ? "בדיקת הסדר" : "הגשה", selected: canCheck, action: submit)
                .accessibilityIdentifier("adventure-check").disabled(!canCheck)
        }
        .frame(maxWidth: 410).font(.perek(.title3, .bold))
    }
}
