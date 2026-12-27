import SwiftUI

struct HebrewGame: View {
    @ObservedObject var s: GameSession

    var body: some View {
        switch s.id {
        case "TYPING": TypingGame(s: s)
        case "TRACE": TraceGame(s: s)
        case "CIPHER": CipherGame(s: s)
        case "PHONEMES": SoundTrainGame(s: s)
        case "RHYMES": RhymeGame(s: s)
        case "CURSIVE_MATCH": CursiveMatchGame(s: s)
        case "ARTICULATION": ArticulationGame(s: s, reader: s.reader)
        default: NiqqudGame(s: s)
        }
    }
}

extension Reading {
    // Highlight each letter for its entire name. A mnemonic's gershayim stay with the preceding letter.
    static func spelled(_ text: String, names: [Reading]) -> Reading {
        let spelling = text.map(String.init).joined(separator: "|").replacingOccurrences(of: "|״", with: "״")
        let ipa = names.map { $0.ipa.replacingOccurrences(of: " ", with: ",") }
        return Reading(spelling, ipa.joined(separator: ",|"))
    }
}

struct WritingWord {
    let word: String
    let source: String
    let whole: Reading
    let letters: [Reading]
    let spelling: Reading

    init(_ word: String, source: String) {
        self.word = word
        self.source = source
        let models = HebrewLessons.shared.letters
        whole = Reading.lookup(word) ?? Reading(word, "")
        let letters = word.map { models[String($0)]!.reading }
        self.letters = letters
        spelling = .spelled(word, names: letters)
    }

    static func deal(level: Level, today: HebrewDay) -> [WritingWord] {
        var decks = studyTopics(today).map { topic -> [(String, String)] in
            var pool = topic.words.filter {
                switch level {
                case .baby, .little: return $0.count <= 4
                case .big: return true
                case .teen: return $0.count >= 5
                }
            }.shuffled()
            if level == .baby { pool.sort { $0.count < $1.count } }
            return pool.map { ($0, topic.source) }
        }
        var seen = Set<String>()
        var result = [WritingWord]()
        while result.count < 5 && decks.contains(where: { !$0.isEmpty }) {
            for i in decks.indices {
                while !decks[i].isEmpty {
                    let (text, source) = decks[i].removeFirst()
                    if seen.insert(text).inserted {
                        result.append(WritingWord(text, source: source))
                        break
                    }
                }
                if result.count == 5 { break }
            }
        }
        return result
    }
}

struct TypingProgress {
    let word: String
    let input: String

    static func plain(_ text: String) -> String {
        let kept = text.unicodeScalars.filter {
            switch $0.value {
            case 0x591...0x5bd, 0x5bf, 0x5c1...0x5c2, 0x5c4...0x5c5, 0x5c7, 0x200e, 0x200f:
                return false
            default: return true
            }
        }
        return String(kept).trimmingCharacters(in: .whitespacesAndNewlines)
    }

    var typed: String { Self.plain(input) }
    var prefix: String { word.commonPrefix(with: typed) }
    var locked: Int { self.prefix.count }
    var wrong: Bool { typed.count > locked }

    func edit(_ proposed: String) -> String {
        guard proposed.utf16.count <= 48, typed != word else { return input }
        let next = Self.plain(proposed)
        if wrong { return prefix.hasPrefix(next) ? prefix : input }
        guard next.hasPrefix(prefix) else { return input }
        if word.hasPrefix(next) {
            if word == next { return proposed }
            var clean = proposed
            while clean.last?.isWhitespace == true { clean.removeLast() }
            return clean
        }
        let n = word.commonPrefix(with: next).unicodeScalars.count
        if n == word.unicodeScalars.count { return word }
        return String(next.unicodeScalars.prefix(n + 1)).trimmingCharacters(in: .whitespacesAndNewlines)
    }
}

private struct TypingGame: View {
    @ObservedObject var s: GameSession
    @State private var words = [WritingWord]()

    var body: some View {
        // Keep the host mounted while the first deal is being prepared.
        ZStack {
            if words.indices.contains(s.stage) {
                TypingBoard(s: s, reader: s.reader, lesson: words[s.stage])
                    .id(s.stage)
            }
        }.onAppear {
            if words.isEmpty {
                words = DealHistory.dealFresh(key: "TYPING:\(s.level.rawValue)",
                                              signature: { $0.map(\.word).joined(separator: ",") }) {
                    WritingWord.deal(level: s.level, today: s.today)
                }
            }
        }
    }
}

private struct TypingBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let lesson: WritingWord
    @State private var draft = ""
    @State private var rejected = false
    @State private var selected: Int?

    private var progress: TypingProgress { TypingProgress(word: lesson.word, input: draft) }

    private func submit() {
        guard !s.solved, !progress.typed.isEmpty else { return }
        rejected = progress.typed != lesson.word
        s.answer(!rejected)
    }

    var body: some View {
        VStack(spacing: 8) {
            HStack(spacing: 4) {
                ForEach(lesson.letters.indices, id: \.self) { i in
                    LetterCell(reader: reader, lesson: lesson, index: i, selected: selected,
                               correct: i < progress.locked, wrong: i == progress.locked && progress.wrong) {
                        selected = i
                        reader.read(lesson.letters[i])
                    }
                }
                Button {
                    selected = nil
                    reader.read(lesson.whole, followedBy: [lesson.spelling])
                } label: {
                    Image(systemName: "speaker.wave.2.fill").frame(width: 40, height: 44)
                }.accessibilityLabel("האזנה למילה ולאותיות")
            }.frame(maxHeight: 94)
            HebrewField(text: Binding(get: { draft }, set: {
                draft = $0
                rejected = false
                // A word that is typed to its end needs no button.
                if progress.typed == lesson.word { submit() }
            }),
                        word: lesson.word, solved: s.solved, submit: submit)
                .frame(height: 50)
                .padding(.horizontal, 14)
                .background(.white, in: RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(
                    progress.wrong || rejected ? Color.red : Color.tealGame, lineWidth: 2))
                .accessibilityLabel("הקלידו את המילה")
            if rejected || progress.wrong {
                Text("המילה שונה מהדוגמה").foregroundStyle(.red).accessibilityAddTraits(.updatesFrequently)
            }
            if !s.solved {
                Tile("בדיקה", selected: true) { submit() }
                    .disabled(progress.typed.isEmpty)
                    .frame(maxHeight: 52)
            }
        }
        .foregroundStyle(Color.ink)
        .frame(maxWidth: 620)
        .onAppear {
            s.begin(total: 5, question: "הקלידו את המילה", source: lesson.source,
                    narration: [lesson.whole, lesson.spelling])
        }
    }
}

private struct LetterCell: View {
    @ObservedObject var reader: BoardReader
    let lesson: WritingWord
    let index: Int
    let selected: Int?
    let correct: Bool
    let wrong: Bool
    let tap: () -> Void

    private var highlighted: Bool {
        let position = lesson.word.index(lesson.word.startIndex, offsetBy: index)
        return reader.highlight(for: lesson.whole)?.contains(position) == true ||
            reader.highlight(for: lesson.spelling)?.contains(position) == true ||
            selected == index && reader.highlight(for: lesson.letters[index]) != nil
    }

    var body: some View {
        let fill = highlighted ? Color.yellow.opacity(0.45) : correct ? Color.green.opacity(0.18)
            : wrong ? Color.red.opacity(0.16) : .white
        Button(action: tap) {
            Text(String(Array(lesson.word)[index]))
                .font(.perek(fixed: highlighted ? 52 : 40, highlighted ? .heavy : .semibold))
                .minimumScaleFactor(0.4)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(fill, in: RoundedRectangle(cornerRadius: 12))
                .overlay(alignment: .topLeading) {
                    if correct || wrong {
                        Image(systemName: correct ? "checkmark" : "xmark")
                            .font(.perek(.caption, .bold))
                            .foregroundStyle(correct ? Color.tealGame : .red).padding(3)
                    }
                }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(lesson.letters[index].text)
        .accessibilityValue(correct ? "נכון" : wrong ? "שגוי" : "טרם הוקלד")
    }
}

private final class PreferredHebrewField: UITextField {
    var requestHebrew = true
    override var textInputContextIdentifier: String? { "com.doradsoft.ulpan.writing" }
    override var textInputMode: UITextInputMode? {
        if requestHebrew,
           let hebrew = UITextInputMode.activeInputModes.first(where: { $0.primaryLanguage?.hasPrefix("he") == true }) {
            return hebrew
        }
        return super.textInputMode
    }
}

private struct HebrewField: UIViewRepresentable {
    static let lettering = UIFont(name: Perek.face(.medium), size: 29) ?? .systemFont(ofSize: 29, weight: .medium)

    @Binding var text: String
    let word: String
    let solved: Bool
    let submit: () -> Void

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIView(context: Context) -> PreferredHebrewField {
        let field = PreferredHebrewField()
        field.autocorrectionType = .no
        field.autocapitalizationType = .none
        field.spellCheckingType = .no
        field.returnKeyType = .done
        field.textAlignment = .right
        field.semanticContentAttribute = .forceRightToLeft
        field.adjustsFontSizeToFitWidth = true
        field.minimumFontSize = 18
        field.font = Self.lettering
        field.delegate = context.coordinator
        field.setContentCompressionResistancePriority(.defaultLow, for: .horizontal)
        DispatchQueue.main.async {
            field.becomeFirstResponder()
            // After the initial keyboard request, let the system globe switch languages.
            field.requestHebrew = false
        }
        return field
    }

    func updateUIView(_ field: PreferredHebrewField, context: Context) {
        context.coordinator.owner = self
        if field.text != text { context.coordinator.show(text, on: field) }
        if solved { field.resignFirstResponder() }
        field.isEnabled = !solved
    }

    final class Coordinator: NSObject, UITextFieldDelegate {
        var owner: HebrewField
        init(_ owner: HebrewField) { self.owner = owner }

        func show(_ value: String, on field: UITextField) {
            let progress = TypingProgress(word: owner.word, input: value)
            let styled = NSMutableAttributedString(string: value, attributes: [
                .font: HebrewField.lettering,
                .foregroundColor: UIColor(Color.tealGame)
            ])
            if progress.wrong {
                let start = progress.prefix.utf16.count
                styled.addAttributes([.underlineStyle: NSUnderlineStyle.single.rawValue,
                                      .foregroundColor: UIColor.systemRed],
                                     range: NSRange(location: start, length: styled.length - start))
            }
            field.attributedText = styled
            field.selectedTextRange = field.textRange(from: field.endOfDocument, to: field.endOfDocument)
        }

        func textField(_ field: UITextField, shouldChangeCharactersIn range: NSRange,
                       replacementString string: String) -> Bool {
            let current = field.text ?? ""
            guard !owner.solved, let change = Range(range, in: current) else { return false }
            let proposed = current.replacingCharacters(in: change, with: string)
            let next = TypingProgress(word: owner.word, input: current).edit(proposed)
            owner.text = next
            show(next, on: field)
            return false
        }

        func textFieldShouldReturn(_ textField: UITextField) -> Bool {
            owner.submit()
            return false
        }
    }
}
