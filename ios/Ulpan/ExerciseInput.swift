import SwiftUI

enum ExerciseLanguage: String {
    case hebrew = "HEBREW", english = "ENGLISH"

    var rows: [String] {
        switch self {
        case .hebrew: ["אבגדהוזחט", "יכלמנסעפצ", "קרשתךםןףץ"]
        case .english: ["qwertyuiop", "asdfghjkl", "zxcvbnm"]
        }
    }

    func separators(in word: String) -> [String] {
        Set(word.filter { !$0.isLetter }).sorted().map(String.init)
    }
}

/// A committed change, after enforcing the Hebrew prefix. IMEs can commit without
/// giving us a replacement range, so also handle a whole new value.
struct ExerciseEdit {
    let value: String
    let inserted: String

    init(from old: String, to proposed: String, hebrewWord: String?, replacement: String? = nil) {
        if let hebrewWord {
            let before = TypingProgress(word: hebrewWord, input: old)
            value = before.edit(proposed)
            let after = TypingProgress(word: hebrewWord, input: value)
            inserted = String(after.typed.dropFirst(before.typed.count))
        } else {
            value = proposed
            if old == proposed { inserted = "" }
            else if let replacement { inserted = replacement }
            else {
                let start = old.commonPrefix(with: proposed).count
                let end = zip(old.dropFirst(start).reversed(), proposed.dropFirst(start).reversed())
                    .prefix { $0.0 == $0.1 }.count
                inserted = String(proposed.dropFirst(start).dropLast(end))
            }
        }
    }
}

/// The same field receives taps on the exercise keyboard, physical keys, paste and dictation.
/// Keep it mounted when changing keyboards or rearranging the board for rotation.
struct ExerciseInput<Cue: View>: View {
    @ObservedObject var s: GameSession
    let language: ExerciseLanguage
    let target: String
    @Binding var draft: String
    let rejected: Bool
    let submit: () -> Void
    @ViewBuilder let cue: (CGFloat) -> Cue
    @State private var connection = ExerciseConnection()
    @State private var native = false
    @State private var upper = false

    private var hebrew: Bool { language == .hebrew }
    private var ready: Bool { !draft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }

    var body: some View {
        GeometryReader { area in
            let wide = area.size.width >= 530 && area.size.width > area.size.height * 1.15
            let layout = wide ? AnyLayout(HStackLayout(spacing: 14)) : AnyLayout(VStackLayout(spacing: 10))
            let keyHeight = min(57, max(35, (area.size.height - (wide ? 22 : 175)) / 4))
            let cueHeight = max(54, min(245, area.size.height - (wide || native ? 78 : 104 + keyHeight * 4)))
            ScrollView {
                layout {
                    VStack(spacing: 6) {
                        cue(cueHeight)
                        ExerciseField(s: s, language: language, target: target, text: $draft,
                                      native: native, connection: connection, submit: submit)
                            .frame(height: 46)
                            .padding(.horizontal, 12)
                            .background(.white, in: RoundedRectangle(cornerRadius: 12))
                            .overlay(RoundedRectangle(cornerRadius: 12)
                                .stroke(rejected ? Color.red : .tealGame, lineWidth: 2))
                        if rejected && hebrew {
                            Text("המילה שונה מהדוגמה").foregroundStyle(.red)
                                .accessibilityAddTraits(.updatesFrequently)
                        }
                    }
                    .frame(maxWidth: wide && !native && !s.solved ? area.size.width * 0.39 : 600)
                    if !s.solved {
                        keyboard(height: keyHeight)
                    }
                }
                .padding(4)
                .frame(maxWidth: .infinity, minHeight: max(1, area.size.height))
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .foregroundStyle(Color.ink)
        .frame(maxWidth: 1020)
    }

    private func keyboard(height: CGFloat) -> some View {
        VStack(spacing: 5) {
            if !native {
                ForEach(language.rows, id: \.self) { row in
                    HStack(spacing: 4) {
                        ForEach(Array(upper ? row.uppercased() : row), id: \.self) { letter in
                            key(String(letter), height: height)
                        }
                    }
                }
            }
            HStack(spacing: 5) {
                Button { native.toggle() } label: {
                    Image(systemName: native ? "keyboard.chevron.compact.down" : "keyboard")
                        .frame(minWidth: 44, minHeight: 44)
                }
                .accessibilityLabel(native ? "מקלדת התרגיל" : "מקלדת המכשיר")
                .accessibilityIdentifier("exercise-native")
                if !native {
                    if !hebrew {
                        Button { upper.toggle() } label: {
                            Image(systemName: upper ? "shift.fill" : "shift")
                                .frame(minWidth: 44, minHeight: 44)
                        }
                        .accessibilityLabel(upper ? "אותיות קטנות" : "אותיות גדולות")
                        .accessibilityIdentifier("exercise-shift")
                    }
                    ForEach(language.separators(in: target), id: \.self) { separator in
                        key(separator, height: 42)
                    }
                    Button { connection.press(nil) } label: {
                        Image(systemName: "delete.backward")
                            .frame(maxWidth: .infinity, minHeight: 44)
                            .background(Color.tealGame.opacity(0.12), in: RoundedRectangle(cornerRadius: 10))
                    }
                    .accessibilityLabel("מחיקה")
                    .accessibilityIdentifier("exercise-delete")
                }
                Tile("בדיקה", selected: true, action: submit)
                    .disabled(!ready).opacity(ready ? 1 : 0.45)
                    .accessibilityIdentifier(hebrew ? "typing-check" : "language-check")
            }
            .font(.title2)
            .buttonStyle(.plain)
        }
        .frame(maxWidth: 600)
        .environment(\.layoutDirection, hebrew ? .rightToLeft : .leftToRight)
    }

    private func key(_ text: String, height: CGFloat) -> some View {
        let label = text == " " ? "רווח" : text
        return Button { connection.press(text) } label: {
            Text(verbatim: label)
                .font(.perek(fixed: min(32, height * 0.65), hebrew ? .semibold : .bold))
                .lineLimit(1).minimumScaleFactor(0.7)
                .frame(maxWidth: .infinity)
                .frame(height: height)
                .background(.white, in: RoundedRectangle(cornerRadius: 9))
                .overlay(RoundedRectangle(cornerRadius: 9).strokeBorder(Color(hex: "B7CFC6")))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("exercise-key-\(text)")
    }
}

@MainActor
final class ExerciseConnection {
    weak var field: UITextField?
    var selection: NSRange?

    func press(_ text: String?) {
        guard let field, field.isEnabled else { return }
        if !field.isFirstResponder { field.becomeFirstResponder() }
        if let text { field.insertText(text) } else { field.deleteBackward() }
        // Programmatic edits can omit editingChanged. Repeated notifications are ignored.
        field.sendActions(for: .editingChanged)
    }
}

final class WritingField: UITextField {
    var requestedLanguage: String?

    override var textInputContextIdentifier: String? { "com.doradsoft.ulpan.writing" }
    override var textInputMode: UITextInputMode? {
        if let requestedLanguage,
           let match = UITextInputMode.activeInputModes.first(where: { $0.primaryLanguage?.hasPrefix(requestedLanguage) == true }) {
            return match
        }
        return super.textInputMode
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        DispatchQueue.main.async { [weak self] in
            guard let self, self.window != nil, self.isEnabled else { return }
            self.becomeFirstResponder()
        }
    }

    override func unmarkText() {
        super.unmarkText()
        sendActions(for: .editingChanged)
    }
}

struct ExerciseField: UIViewRepresentable {
    let s: GameSession
    let language: ExerciseLanguage
    let target: String
    @Binding var text: String
    let native: Bool
    let connection: ExerciseConnection
    let submit: () -> Void

    private var hebrew: Bool { language == .hebrew }

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIView(context: Context) -> WritingField {
        let field = WritingField()
        connection.field = field
        field.autocorrectionType = .no
        field.autocapitalizationType = .none
        field.spellCheckingType = .no
        field.smartQuotesType = .no
        field.smartDashesType = .no
        field.inlinePredictionType = .no
        field.returnKeyType = .done
        field.textAlignment = hebrew ? .right : .left
        field.semanticContentAttribute = hebrew ? .forceRightToLeft : .forceLeftToRight
        field.adjustsFontSizeToFitWidth = true
        field.minimumFontSize = 18
        field.font = UIFont(name: Perek.face(hebrew ? .semibold : .bold), size: 29) ?? .systemFont(ofSize: 29)
        field.textColor = UIColor(Color.tealGame)
        field.accessibilityLabel = hebrew ? "הקלידו את המילה" : "המילה באנגלית"
        field.accessibilityIdentifier = hebrew ? "typing-input" : "language-spelling"
        field.setContentCompressionResistancePriority(.defaultLow, for: .horizontal)
        field.delegate = context.coordinator
        field.addTarget(context.coordinator, action: #selector(Coordinator.changed(_:)), for: .editingChanged)
        return field
    }

    func updateUIView(_ field: WritingField, context: Context) {
        let coordinator = context.coordinator
        coordinator.owner = self
        if field.markedTextRange == nil, field.text != text {
            coordinator.show(text, on: field, selection: connection.selection)
        }
        if s.solved { field.resignFirstResponder() }
        field.isEnabled = !s.solved
        if native != (field.inputView == nil) {
            field.requestedLanguage = native ? (hebrew ? "he" : "en") : nil
            field.inputView = native ? nil : UIView(frame: .zero)
            field.reloadInputViews()
            if native {
                field.becomeFirstResponder()
                // The system globe can change languages after our initial request.
                field.requestedLanguage = nil
            }
        }
    }

    @MainActor
    final class Coordinator: NSObject, UITextFieldDelegate {
        var owner: ExerciseField
        // Several events can arrive before SwiftUI refreshes the binding.
        private var committed: String
        private var replacement: (proposal: String, inserted: String)?
        private var restoring = false

        init(_ owner: ExerciseField) {
            self.owner = owner
            committed = owner.text
        }

        func show(_ value: String, on field: UITextField, selection: NSRange?) {
            restoring = true
            defer { restoring = false }
            let styled = NSMutableAttributedString(string: value, attributes: [
                .font: field.font ?? UIFont.systemFont(ofSize: 29),
                .foregroundColor: UIColor(Color.tealGame)
            ])
            if owner.hebrew {
                let progress = TypingProgress(word: owner.target, input: value)
                if progress.wrong {
                    let start = progress.prefix.utf16.count
                    styled.addAttributes([.underlineStyle: NSUnderlineStyle.single.rawValue,
                                          .foregroundColor: UIColor.systemRed],
                                         range: NSRange(location: start, length: styled.length - start))
                }
            }
            field.attributedText = styled
            if !owner.hebrew, let selection,
               let start = field.position(from: field.beginningOfDocument, offset: selection.location),
               let end = field.position(from: start, offset: selection.length) {
                field.selectedTextRange = field.textRange(from: start, to: end)
            } else {
                field.selectedTextRange = field.textRange(from: field.endOfDocument, to: field.endOfDocument)
            }
        }

        func textFieldDidChangeSelection(_ field: UITextField) {
            guard !restoring, field.markedTextRange == nil, field.text == committed,
                  let range = field.selectedTextRange else { return }
            if owner.hebrew, range.isEmpty, field.compare(range.end, to: field.endOfDocument) != .orderedSame {
                field.selectedTextRange = field.textRange(from: field.endOfDocument, to: field.endOfDocument)
            } else {
                owner.connection.selection = NSRange(location: field.offset(from: field.beginningOfDocument, to: range.start),
                                                     length: field.offset(from: range.start, to: range.end))
            }
        }

        func textField(_ field: UITextField, shouldChangeCharactersIn range: NSRange,
                       replacementString string: String) -> Bool {
            guard !owner.s.solved else { return false }
            replacement = nil
            let current = field.text ?? ""
            if current == committed, let change = Range(range, in: current) {
                let proposed = current.replacingCharacters(in: change, with: string)
                if owner.hebrew && proposed.utf16.count > 48 { return false }
                replacement = (proposed, string)
            }
            return true
        }

        @objc func changed(_ field: UITextField) {
            defer { replacement = nil }
            guard !restoring, field.markedTextRange == nil else { return }
            let proposed = field.text ?? ""
            guard proposed != committed else { return }
            if owner.s.solved { return show(committed, on: field, selection: nil) }
            let edit = ExerciseEdit(from: committed, to: proposed, hebrewWord: owner.hebrew ? owner.target : nil,
                                    replacement: replacement?.proposal == proposed ? replacement?.inserted : nil)
            if owner.hebrew { show(edit.value, on: field, selection: nil) }
            guard edit.value != committed else { return }
            committed = edit.value
            owner.s.reader.spell(edit.inserted, in: owner.language)
            owner.text = edit.value
            textFieldDidChangeSelection(field)
        }

        func textFieldShouldReturn(_ field: UITextField) -> Bool {
            if !owner.s.solved && field.markedTextRange == nil { owner.submit() }
            return false
        }
    }
}
