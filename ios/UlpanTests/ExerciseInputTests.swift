import SwiftUI
import XCTest
@testable import Ulpan

final class ExerciseInputTests: XCTestCase {
    func testEveryKeyHasAnOfflineNameAndSeparatorsStaySilent() {
        let library = LanguageLibrary.shared
        for language in [ExerciseLanguage.hebrew, .english] {
            let keys = language.rows.joined()
            let expected = language == .hebrew ? "אבגדהוזחטיכלמנסעפצקרשתךםןףץ" : "abcdefghijklmnopqrstuvwxyz"
            XCTAssertEqual(keys.sorted(), expected.sorted())
            let readings = library.letters(keys, in: language)
            XCTAssertEqual(readings.count, expected.count)
            XCTAssertEqual(library.letters(keys.uppercased(), in: language), readings)
            XCTAssertTrue(library.letters(" -״", in: language).isEmpty)
            for line in readings {
                XCTAssertEqual(line.speaker, language == .hebrew ? "noa" : "ljspeech")
                XCTAssertEqual(line.spans.count, line.sounds.count)
                XCTAssertFalse(line.ipa.isEmpty)
            }
        }
        XCTAssertEqual(library.letters("ךםןףץ", in: .hebrew).map(\.text),
                       ["כף סופית", "מם סופית", "נון סופית", "פה סופית", "צדי סופית"])
        XCTAssertEqual(ExerciseLanguage.hebrew.separators(in: "בית ספר"), [" "])
        XCTAssertEqual(ExerciseLanguage.english.separators(in: "a-b-c"), ["-"])
        XCTAssertTrue(ExerciseLanguage.english.separators(in: "book").isEmpty)
    }

    func testOnlyActuallyCommittedLettersOfPastesReplacementsAndDeletionsAreSpoken() {
        func edit(_ before: String, _ after: String) -> String {
            ExerciseEdit(from: before, to: after, hebrewWord: nil).inserted
        }
        XCTAssertEqual(edit("bk", "book"), "oo")
        XCTAssertEqual(edit("book", "book"), "")
        XCTAssertEqual(edit("boook", "book"), "")
        XCTAssertEqual(edit("xbook", "book"), "")
        XCTAssertEqual(edit("brak", "book"), "oo")
        XCTAssertEqual(edit("ooo", "oooo"), "o")
        XCTAssertEqual(ExerciseEdit(from: "bat", to: "boat", hebrewWord: nil, replacement: "oa").inserted, "oa")
        let paste = ExerciseEdit(from: "ש", to: "שָׁמַיְמם", hebrewWord: "שמים")
        XCTAssertEqual(paste.value, "שמימ")
        XCTAssertEqual(paste.inserted, "מימ")
        XCTAssertEqual(ExerciseEdit(from: paste.value, to: "שמים", hebrewWord: "שמים").inserted, "")
        XCTAssertEqual(ExerciseEdit(from: paste.value, to: "", hebrewWord: "שמים").value, "שמי")
        XCTAssertEqual(ExerciseEdit(from: "שמי", to: "x", hebrewWord: "שמים").value, "שמי")
        XCTAssertEqual(ExerciseEdit(from: "שמי", to: String(repeating: "ש", count: 49), hebrewWord: "שמים").inserted, "")
        let space = ExerciseEdit(from: "בית", to: "בית ", hebrewWord: "בית ספר")
        XCTAssertEqual(space.value, "בית ")
        XCTAssertEqual(ExerciseEdit(from: space.value, to: "בית ס", hebrewWord: "בית ספר").inserted, "ס")
    }

    @MainActor
    func testWrongHebrewLetterAndLockedPrefixSurviveTurningAndSuccessOnlyScoresOnce() async throws {
        try await host("TYPING") { s in
            TypingBoard(s: s, reader: s.reader, lesson: WritingWord("שמים", source: ""))
        } inspect: { s, view in
            let field = try XCTUnwrap(self.writingField(in: view))
            let editor = try XCTUnwrap(field.delegate as? ExerciseField.Coordinator)
            let keys = editor.owner.connection
            XCTAssertTrue(s.writing)
            XCTAssertNotNil(field.inputView)
            XCTAssertEqual(field.textAlignment, .right)
            s.reader.soundOn = true
            for key in ["ש", "מ", "י", "מ", "ם"] { keys.press(key) }
            XCTAssertEqual(field.text, "שמימ")
            XCTAssertEqual(s.reader.choiceLines.map(\.text), ["שין", "מם", "יוד", "מם"])
            XCTAssertFalse(editor.textFieldShouldReturn(field))
            XCTAssertTrue(s.retrying)
            XCTAssertEqual(s.pairs.answers, 1)
            s.reader.soundOn = false
            XCTAssertTrue(s.reader.choiceLines.isEmpty)
            for size in [CGSize(width: 640, height: 210), CGSize(width: 320, height: 475)] {
                try await self.resize(view, to: size)
                XCTAssertTrue(self.writingField(in: view) === field)
                XCTAssertEqual(field.text, "שמימ")
                XCTAssertNotNil(field.attributedText?.attribute(.underlineStyle, at: 3, effectiveRange: nil))
                let caret = try XCTUnwrap(field.selectedTextRange)
                XCTAssertEqual(field.offset(from: field.beginningOfDocument, to: caret.start), 4)
            }
            s.reader.soundOn = true
            field.selectAll(nil)
            keys.press(nil)
            keys.press(nil)
            XCTAssertEqual(field.text, "שמי")
            XCTAssertTrue(s.reader.choiceLines.isEmpty)
            keys.press("ם")
            XCTAssertTrue(s.solved)
            XCTAssertFalse(editor.textFieldShouldReturn(field))
            XCTAssertEqual(s.reader.choiceLines.map(\.text), ["מם סופית"])
            XCTAssertEqual(s.pairs.answers, 2)
            XCTAssertTrue(s.writing)
            XCTAssertEqual(s.stage, 0)
            s.leave()
            XCTAssertTrue(s.reader.choiceLines.isEmpty)
        }
    }

    @MainActor
    func testEnglishSelectionSurvivesRotationAndCorrectingAMiddleLetterQueuesTranslationLast() async throws {
        let pack = try XCTUnwrap(LanguageLibrary.shared.pack(for: "LANG_DAILY"))
        let item = try XCTUnwrap(pack.daily.first { $0.text == "book" })
        var misses = 0
        try await host("LANG_DAILY") { s in
            LanguageBoard(s: s, reader: s.reader, pack: pack, exercise: LanguageExercise(.spelling, item),
                          total: 4, review: false, onMiss: { misses += 1 })
        } inspect: { s, view in
            let field = try XCTUnwrap(self.writingField(in: view))
            let editor = try XCTUnwrap(field.delegate as? ExerciseField.Coordinator)
            XCTAssertTrue(s.writing)
            XCTAssertNil(s.onNumber)
            XCTAssertEqual(field.textAlignment, .left)
            s.reader.soundOn = true
            field.setMarkedText("b", selectedRange: NSRange(location: 1, length: 0))
            field.sendActions(for: .editingChanged)
            XCTAssertTrue(s.reader.choiceLines.isEmpty)
            field.unmarkText()
            field.sendActions(for: .editingChanged)
            editor.owner.connection.press("xxk")
            XCTAssertEqual(s.reader.choiceLines.map(\.text), ["B", "X", "X", "K"])
            XCTAssertFalse(s.solved)
            XCTAssertFalse(editor.textFieldShouldReturn(field))
            XCTAssertEqual(misses, 1)
            s.reader.soundOn = false
            let from = try XCTUnwrap(field.position(from: field.beginningOfDocument, offset: 1))
            let to = try XCTUnwrap(field.position(from: from, offset: 2))
            field.selectedTextRange = field.textRange(from: from, to: to)
            for size in [CGSize(width: 640, height: 210), CGSize(width: 320, height: 475)] {
                try await self.resize(view, to: size)
                XCTAssertTrue(self.writingField(in: view) === field)
                XCTAssertEqual(field.text, "bxxk")
                XCTAssertEqual(field.text(in: try XCTUnwrap(field.selectedTextRange)), "xx")
            }
            s.reader.soundOn = true
            editor.owner.connection.press("Oo")
            XCTAssertEqual(field.text, "bOok")
            XCTAssertTrue(s.solved)
            XCTAssertEqual(s.reader.choiceLines.map(\.text), ["O", "O", item.he])
            XCTAssertFalse(editor.textFieldShouldReturn(field))
            XCTAssertEqual(misses, 1)
            XCTAssertEqual(s.pairs.answers, 2)
            XCTAssertEqual(s.stage, 0)
        }
    }

    @MainActor
    func testFinalTileAndFinalStorySceneAutomaticallySolveOnlyOnce() async throws {
        let pack = try XCTUnwrap(LanguageLibrary.shared.pack(for: "LANG_TALK"))
        let phrase = try XCTUnwrap(pack.conversation.first)
        let exercise = LanguageExercise(.sentence, phrase)
        try await host("LANG_TALK") { s in
            LanguageBoard(s: s, reader: s.reader, pack: pack, exercise: exercise,
                          total: 4, review: false, onMiss: { XCTFail("Correct sentence counted as a miss") })
        } inspect: { s, _ in
            let pick = try XCTUnwrap(s.onNumber)
            var available = Array(exercise.tiles.indices)
            for word in phrase.text.split(separator: " ") {
                XCTAssertFalse(s.solved)
                let match = try XCTUnwrap(available.firstIndex { exercise.tiles[$0] == String(word) })
                pick(available.remove(at: match))
            }
            XCTAssertTrue(s.solved)
            XCTAssertFalse(s.writing)
            s.onEnter?()
            XCTAssertEqual(s.pairs.answers, 1)
        }

        let stories = try XCTUnwrap(AdventureLibrary.shared.pack(for: "LANG_STORY"))
        let story = try XCTUnwrap(stories.stories.first)
        var task = StoryTask(story: story, level: .big)
        XCTAssertEqual(task.choose(story.answer), .beginOrdering)
        try await host("LANG_STORY") { s in
            AdventureStory(s: s, pack: stories, total: 3, task: task)
        } inspect: { s, _ in
            let pick = try XCTUnwrap(s.onNumber)
            for scene in story.scenes {
                XCTAssertFalse(s.solved)
                pick(try XCTUnwrap(task.choices.firstIndex(of: scene)))
            }
            XCTAssertTrue(s.solved)
            s.onEnter?()
            XCTAssertEqual(s.pairs.answers, 1)
        }
    }

    @MainActor
    private func writingField(in view: UIView) -> WritingField? {
        if let field = view as? WritingField { return field }
        for child in view.subviews {
            if let field = writingField(in: child) { return field }
        }
        return nil
    }

    @MainActor
    private func resize(_ view: UIView, to size: CGSize) async throws {
        view.frame = CGRect(origin: .zero, size: size)
        view.layoutIfNeeded()
        try await Task.sleep(for: .milliseconds(40))
        view.layoutIfNeeded()
    }

    @MainActor
    private func host<Content: View>(_ id: String, board: (GameSession) -> Content,
                                    inspect: @MainActor (GameSession, UIView) async throws -> Void) async throws {
        let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == id })
        let s = GameSession(lesson: lesson, level: .big, today: .today(), reader: BoardReader())
        s.reader.soundOn = false
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first)
        let previous = scene.windows.first(where: \.isKeyWindow)
        let window = UIWindow(windowScene: scene)
        let container = UIViewController()
        let host = UIHostingController(rootView: board(s).environment(\.layoutDirection, .rightToLeft))
        window.rootViewController = container
        window.makeKeyAndVisible()
        defer {
            window.endEditing(true)
            s.leave()
            window.isHidden = true
            previous?.makeKey()
        }
        container.addChild(host)
        container.view.addSubview(host.view)
        host.didMove(toParent: container)
        try await resize(host.view, to: CGSize(width: 320, height: 475))
        try await inspect(s, host.view)
    }
}
