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
        let letters = word.map { models[String($0)]?.reading ?? Reading(String($0), "") }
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

    private func normalized(_ text: String) -> String {
        let clean = Self.plain(text)
        // A space at the next required position belongs to the word.
        if text.last == " ", word.hasPrefix(clean + " ") { return clean + " " }
        return clean
    }

    var typed: String { normalized(input) }
    var prefix: String { word.commonPrefix(with: typed) }
    var locked: Int { self.prefix.count }
    var wrong: Bool { typed.count > locked }

    func edit(_ proposed: String) -> String {
        guard proposed.utf16.count <= 48, typed != word else { return input }
        let next = normalized(proposed)
        if wrong { return prefix.hasPrefix(next) ? prefix : input }
        guard next.hasPrefix(prefix) else { return input }
        if word.hasPrefix(next) { return next }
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
                words = DealHistory.dealRounds(key: "TYPING:\(s.level.rawValue)", signature: \.word) {
                    WritingWord.deal(level: s.level, today: s.today)
                }
            }
        }
    }
}

struct TypingBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let lesson: WritingWord
    @State private var draft = ""
    @State private var rejected = false
    @State private var selected: Int?

    private var progress: TypingProgress { TypingProgress(word: lesson.word, input: draft) }

    private func submit(_ value: String) {
        guard !s.solved, !value.isEmpty else { return }
        let correct = TypingProgress(word: lesson.word, input: value).typed == lesson.word
        rejected = !correct
        s.answer(correct)
    }

    var body: some View {
        ExerciseInput(s: s, language: .hebrew, target: lesson.word, draft: Binding(get: { draft }, set: { value in
            draft = value
            rejected = false
            if value == lesson.word { submit(value) }
        }), rejected: rejected || progress.wrong, submit: { submit(draft) }) { height in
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
                    WordSpeaker(word: lesson.word)
                }.accessibilityLabel("האזנה למילה ולאותיות")
            }
            .frame(height: min(94, height))
            .disabled(s.solved)
        }
        .onAppear {
            s.begin(total: 5, question: "הקלידו את המילה", source: lesson.source,
                    narration: [lesson.whole, lesson.spelling], writing: true)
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
