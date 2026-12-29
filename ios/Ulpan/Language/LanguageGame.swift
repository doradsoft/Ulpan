import SwiftUI

struct LanguageGame: View {
    @ObservedObject var s: GameSession

    var body: some View {
        if let pack = AdventureLibrary.shared.pack(for: s.id) {
            AdventureGame(s: s, pack: pack)
        } else {
            LanguageCourseGame(s: s)
        }
    }
}

private struct LanguageCourseGame: View {
    @ObservedObject var s: GameSession
    @State private var course: LanguageCourse?
    private var pack: LanguagePack? { LanguageLibrary.shared.pack(for: s.id) }

    var body: some View {
        ZStack {
            if let pack, let course, course.exercises.indices.contains(s.stage) {
                let index = s.stage
                LanguageBoard(s: s, reader: s.reader, pack: pack, exercise: course.exercises[index],
                              total: course.exercises.count, review: index >= course.mainCount) {
                    if self.course?.missedOnce(index) == true { s.addReviewExercise() }
                }
                .id(index)
            } else if pack == nil {
                Text("המשחק אינו זמין")
            }
        }
        .onAppear {
            guard course == nil, let pack else { return }
            course = DealHistory.dealFresh(key: "\(s.id):\(s.level.rawValue)",
                                           signature: { $0.exercises.map(\.target.text).joined(separator: "|") }) {
                LanguageCourse(id: s.id, level: s.level, today: s.today, pack: pack)
            }
        }
    }
}

private struct LanguageBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let pack: LanguagePack
    let exercise: LanguageExercise
    let total: Int
    let review: Bool
    let onMiss: () -> Void

    @State private var wrongPicture: Int?
    @State private var draft = ""
    @State private var positions = [Int]()
    @State private var rejected = false
    @FocusState private var editing: Bool

    private var target: LanguageTerm { exercise.target }
    private var direction: LayoutDirection { pack.rtl ? .rightToLeft : .leftToRight }
    private var showModel: Bool { exercise.kind == .picture || s.level == .big || s.solved || s.hint }
    private var canSubmit: Bool {
        exercise.kind == .spelling ? !draft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty :
            positions.count == exercise.tiles.count
    }

    var body: some View {
        VStack(spacing: 4) {
            if review {
                Text("חזרה").font(.perek(.subheadline, .bold)).padding(.horizontal, 12)
                    .background(Color(hex: "FFEDC1"), in: Capsule())
                    .accessibilityIdentifier("language-review")
            }
            if exercise.kind == .picture {
                listenButton
                pictures
            } else {
                practice
            }
        }
        .onAppear {
            s.onNumber = exercise.kind == .spelling ? nil : choose
            s.onEnter = exercise.kind == .sentence ? submit : nil
            let source = exercise.kind == .picture ? "לחיצה ארוכה על תמונה משמיעה את שמה בעברית" : target.source ?? ""
            s.begin(total: total, question: pack.instructions[exercise.kind], source: source, hint: true, autoplay: { listen(replay: false) })
        }
    }

    private func listen(replay: Bool) { reader.recite(target.text, in: pack, replay: replay) }

    private var listenButton: some View {
        // The whole sign replays the prompt, and each word of a sentence reads itself.
        HStack(spacing: 10) {
            Button { listen(replay: true) } label: {
                Image(systemName: reader.soundOn ? "speaker.wave.2.fill" : "speaker.slash.fill")
                    .foregroundStyle(Color.tealGame).frame(minWidth: 32, minHeight: 44).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("האזנה ב\(pack.label)").accessibilityIdentifier("language-replay")
            VStack(spacing: 0) {
                if exercise.kind != .picture {
                    Text(target.he).font(.perek(.title3, .bold))
                }
                if showModel {
                    let line = pack.reading(target.text) ?? Reading(target.text, "")
                    SpokenWords(line: line, active: reader.emphasis(for: line), font: .perek(.title2, .bold),
                                emphasis: .perek(.title, .heavy)) { reader.previewWord($0, of: target.text, in: pack) }
                        .environment(\.layoutDirection, direction)
                        .accessibilityIdentifier("language-model")
                } else if !reader.soundOn || reader.failed {
                    Text("להצגת הכתוב לחצו על רמז").font(.perek(.subheadline, .bold))
                } else {
                    Text("האזנה ב\(pack.label)").font(.perek(.subheadline, .bold))
                }
                if exercise.kind == .picture && (s.solved || s.hint) {
                    Text([target.he, target.source].compactMap { $0 }.joined(separator: " · "))
                        .font(.perek(.headline)).foregroundStyle(Color.tealGame)
                }
            }
        }
        .multilineTextAlignment(.center).lineLimit(2).minimumScaleFactor(0.65)
        .padding(.horizontal, 14).frame(minHeight: 44)
        .background(Color(hex: s.lesson.fill), in: RoundedRectangle(cornerRadius: 16))
        .contentShape(Rectangle())
        .onTapGesture { listen(replay: true) }
        .disabled(!reader.soundOn)
    }

    private var pictures: some View {
        GeometryReader { area in
            let count = exercise.choices.count
            let columns = area.size.width > area.size.height * 1.2 ? count : 2
            let rows = (count + columns - 1) / columns
            let width = max(1, (area.size.width - CGFloat(columns - 1) * 8) / CGFloat(columns))
            let height = max(1, (area.size.height - CGFloat(rows - 1) * 8) / CGFloat(rows))
            VStack(spacing: 8) {
                ForEach(0..<rows, id: \.self) { row in
                    HStack(spacing: 8) {
                        ForEach(row * columns..<min(count, (row + 1) * columns), id: \.self) { i in
                            picture(i).frame(width: width, height: height)
                        }
                    }
                }
            }
            .frame(maxWidth: .infinity)
        }
    }

    private func picture(_ index: Int) -> some View {
        let item = exercise.choices[index]
        let correct = (s.solved || s.hint) && item == target
        let wrong = s.retrying && wrongPicture == index && !s.hint
        let edge: Color = correct ? .tealGame : wrong ? .red : Color(hex: "DFCEB3")
        return Button { choose(index) } label: {
            VStack(spacing: 3) {
                Art(item.art).frame(maxWidth: .infinity, maxHeight: .infinity)
                if s.id == pack.cards.parasha {
                    // Many objects share each chapter painting. Name the one this choice represents.
                    Text(item.he).font(.perek(.title3, .bold)).lineLimit(1).minimumScaleFactor(0.65)
                }
            }
            .padding(10)
            .background(correct ? Color(hex: "DFF1E7") : .white, in: RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(edge, lineWidth: correct || wrong ? 4 : 2))
            .overlay(alignment: .topLeading) {
                Group {
                    if correct || wrong { Image(systemName: correct ? "checkmark" : "xmark") }
                    else { Text("\(index + 1)") }
                }
                .font(.perek(.headline)).foregroundStyle(wrong ? Color.red : .tealGame)
                .frame(width: 30, height: 30).background(.white, in: Circle()).padding(4)
            }
        }
        .buttonStyle(AnswerStyle(preview: { reader.say(item.he) }))
        .accessibilityLabel(item.he)
        .accessibilityAddTraits(correct ? .isSelected : [])
        .accessibilityIdentifier("language-picture-\(index)")
        .disabled(s.solved)
    }

    private func choose(_ index: Int) {
        guard !s.solved else { return }
        if exercise.kind == .sentence {
            guard exercise.tiles.indices.contains(index), !positions.contains(index) else { return }
            positions.append(index)
            let tile = exercise.tiles[index]
            if pack.id == .english, let meaning = target.meanings?[tile] {
                reader.choose(meaning, after: pack.reading(tile))
            } else {
                reader.say(tile, in: pack)
            }
            s.dismissHint()
            return
        }
        guard let (right, meaning) = exercise.pictureChoice(index) else { return }
        wrongPicture = right ? nil : index
        if !right { onMiss() }
        if pack.id == .english {
            reader.choose(meaning)
            s.answer(right)
        } else {
            s.answer(right, completionName: target.he)
        }
    }

    private var practice: some View {
        GeometryReader { area in
            let wide = area.size.width > 600 && area.size.width > area.size.height
            let layout = wide ? AnyLayout(HStackLayout(spacing: 12)) : AnyLayout(VStackLayout(spacing: 8))
            ScrollView {
                layout {
                    Art(target.art)
                        .frame(width: wide ? area.size.width * 0.34 : nil,
                               height: wide ? max(80, area.size.height - 10) : min(230, max(66, area.size.height * 0.32)))
                    VStack(spacing: 10) {
                        listenButton
                        if exercise.kind == .spelling { spelling } else { sentence }
                        if !s.solved {
                            Tile("בדיקה", selected: true, action: submit)
                                .disabled(!canSubmit).opacity(canSubmit ? 1 : 0.45)
                                .accessibilityIdentifier("language-check")
                        }
                    }
                    .frame(maxWidth: 610)
                }
                .padding(.horizontal, 4).padding(.vertical, 4)
                .frame(maxWidth: .infinity, minHeight: max(1, area.size.height))
            }
            .scrollBounceBehavior(.basedOnSize)
            .scrollDismissesKeyboard(.interactively)
        }
    }

    private var spelling: some View {
        TextField("", text: $draft)
            .font(.perek(.title2, .bold)).multilineTextAlignment(.center)
            .keyboardType(target.text.allSatisfy(\.isASCII) ? .asciiCapable : .default)
            .textInputAutocapitalization(.never).autocorrectionDisabled()
            .environment(\.layoutDirection, direction)
            .submitLabel(.done).focused($editing).onSubmit(submit)
            .onChange(of: draft) { _, _ in rejected = false }
            .frame(minHeight: 50).background(.white, in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(rejected ? Color.red : .tealGame, lineWidth: 2))
            .accessibilityLabel("המילה ב\(pack.label)").accessibilityIdentifier("language-spelling")
            .disabled(s.solved)
    }

    private var sentence: some View {
        VStack(spacing: 8) {
            HStack {
                Button {
                    _ = positions.popLast()
                    rejected = false
                } label: {
                    Image(systemName: "arrow.uturn.backward").frame(width: 44, height: 44)
                }
                .accessibilityLabel("ביטול המילה האחרונה").accessibilityIdentifier("language-undo")
                .disabled(positions.isEmpty || s.solved)
                CenteredWrap(hSpacing: 7, vSpacing: 2) {
                    ForEach(positions, id: \.self) { index in
                        Button { reader.say(exercise.tiles[index], in: pack) } label: {
                            Text(verbatim: exercise.tiles[index]).font(.perek(.title3, .bold)).frame(minHeight: 34)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                    }
                }
                .frame(maxWidth: .infinity, minHeight: 44)
                .environment(\.layoutDirection, direction)
                .accessibilityElement(children: .contain).accessibilityIdentifier("language-phrase")
            }
            .padding(.horizontal, 8).background(.white, in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(rejected ? Color.red : .tealGame, lineWidth: 2))
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 98), spacing: 8)], spacing: 8) {
                ForEach(exercise.tiles.indices, id: \.self) { index in
                    let tile = exercise.tiles[index]
                    let used = positions.contains(index)
                    Tile(tile, selected: used, preview: { reader.say(tile, in: pack) }) {
                        choose(index)
                    }
                    .disabled(used || s.solved).opacity(used ? 0.5 : 1)
                    .accessibilityIdentifier("language-tile-\(index)")
                }
            }
            .environment(\.layoutDirection, direction)
        }
    }

    private func submit() {
        guard canSubmit, !s.solved else { return }
        let correct = exercise.kind == .spelling ? exercise.accepts(draft) : exercise.accepts(positions: positions)
        rejected = !correct
        if correct { editing = false } else { onMiss() }
        if exercise.kind == .spelling, pack.id == .english, let meaning = pack.spellingMeaning(draft) {
            reader.choose(meaning)
        }
        s.answer(correct)
    }
}
