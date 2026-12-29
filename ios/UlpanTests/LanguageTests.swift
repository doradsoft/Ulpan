import XCTest
@testable import Ulpan

final class LanguageTests: XCTestCase {
    private let pack = LanguageLibrary.shared.languages.first { $0.id == .english }!

    func testLanguageSelectionFiltersExactlyTheEnglishCards() {
        let day = HebrewDay.today()
        let lessons: Set<String> = ["LANG_DAILY", "LANG_TALK", "LANG_TORAH", "LANG_ROOM", "LANG_SHOP", "LANG_STORY"]
        var filter = LibraryFilter()
        let all = Set(filter.games(on: day).map(\.id))
        XCTAssertTrue(lessons.isSubset(of: all))
        filter.languages = LanguageSelection(primary: .french, secondary: .spanish)
        XCTAssertEqual(Set(filter.games(on: day).map(\.id)), all.subtracting(lessons))
        filter.languages = filter.languages.withSecondary(.english)
        XCTAssertEqual(Set(filter.games(on: day).map(\.id)), all)
        filter.selected = true
        filter.topics = ["LANG_READING", "LANG_WRITING"]
        XCTAssertEqual(Set(filter.games(on: day).map(\.id)), ["LANG_DAILY", "LANG_TALK", "LANG_TORAH", "LANG_STORY"])
        filter.age = .little
        XCTAssertEqual(Set(filter.games(on: day).map(\.id)), ["LANG_DAILY", "LANG_TORAH", "LANG_STORY"])
        filter.topics = ["LANG_VOCABULARY"]
        XCTAssertEqual(Set(filter.games(on: day).map(\.id)), lessons.subtracting(["LANG_TALK"]))
        filter.age = .baby
        XCTAssertTrue(filter.games(on: day).isEmpty)
        filter.age = .teen
        filter.topics = ["LANG_GRAMMAR"]
        XCTAssertEqual(Set(filter.games(on: day).map(\.id)), ["LANG_TALK", "LANG_ROOM", "LANG_SHOP"])
        filter.seasonal = true
        XCTAssertTrue(filter.games(on: day).isEmpty)
    }

    func testBundledLanguageAndArtwork() {
        let ids = LanguageLibrary.shared.languages.flatMap(\.cards.ids) + AdventureLibrary.shared.languages.flatMap(\.cards.ids)
        XCTAssertEqual(Set(ids), Set(Catalog.shared.cards.filter { $0.screen == "Language" }.map(\.id)))
        XCTAssertEqual(Set(ids).count, ids.count)
        XCTAssertEqual(pack.label, "אנגלית")
        XCTAssertEqual(pack.locale, "en-US")
        XCTAssertFalse(pack.rtl)
        for deck in [pack.daily, pack.conversation, pack.parasha] {
            XCTAssertGreaterThanOrEqual(Set(deck.map(\.text)).count, 5)
            for item in deck {
                XCTAssertNotNil(Art.load(item.art), item.art)
                XCTAssertFalse(item.he.isEmpty || item.text.isEmpty)
            }
        }
        for item in pack.daily + pack.parasha {
            XCTAssertNotNil(Reading.lookup(item.he), item.he)
        }
        for scene in pack.parasha {
            XCTAssertTrue(HebrewLessons.shared.portions.contains(scene.portion ?? ""))
            XCTAssertFalse(scene.source?.isEmpty ?? true)
        }
    }

    func testOfflineEnglishCoversEveryTargetAndSentenceTile() throws {
        struct VoiceConfig: Decodable {
            let speaker_id_map: [String: Int]
            let phoneme_id_map: [String: [Int]]
        }
        let url = try XCTUnwrap(Bundle.main.url(forResource: "noa", withExtension: "json"))
        let config = try JSONDecoder().decode(VoiceConfig.self, from: Data(contentsOf: url))
        XCTAssertEqual(config.speaker_id_map[Reading.hebrewSpeaker], 0)
        XCTAssertEqual(pack.speaker, "ljspeech")
        XCTAssertEqual(config.speaker_id_map[try XCTUnwrap(pack.speaker)], 1)
        let targets = (pack.daily + pack.parasha + pack.conversation).map(\.text)
        let tiles = pack.conversation.flatMap { $0.text.split(separator: " ").map(String.init) }
        for text in Set(targets + tiles) {
            let reading = try XCTUnwrap(pack.reading(text), text)
            XCTAssertEqual(reading.speaker, "ljspeech")
            XCTAssertEqual(reading.spans.count, reading.sounds.count, text)
            let input = NoaInput(reading)
            XCTAssertTrue(input.text.unicodeScalars.allSatisfy { config.phoneme_id_map[String($0)]?.first != nil }, text)
            XCTAssertTrue(input.text.hasSuffix(text.hasSuffix("?") ? "?" : "."), text)
            XCTAssertEqual(input.text.dropLast().hasSuffix(" "), !reading.ipa.contains(" "))
            XCTAssertEqual(input.scales, [0.45, 1.22, 0.35])
            let hebrew = Reading(text, reading.ipa)
            XCTAssertEqual(Set([reading, hebrew]).count, 2)
            XCTAssertEqual(NoaInput(hebrew).scales, [0.45, 1.5, 0.35])
        }
        XCTAssertNil(pack.reading("unlisted"))
    }

    func testEveryEnglishTileHasTheMeaningInItsOwnSentence() throws {
        for phrase in pack.conversation {
            let meanings = try XCTUnwrap(phrase.meanings, phrase.text)
            let shuffled = LanguageExercise(.sentence, phrase)
            XCTAssertEqual(Set(meanings.keys), Set(shuffled.tiles))
            for tile in shuffled.tiles {
                let he = try XCTUnwrap(meanings[tile], tile)
                let spoken = try XCTUnwrap(Reading.lookup(he), he)
                XCTAssertFalse(spoken.ipa.isEmpty)
                XCTAssertEqual(spoken.spans.count, spoken.sounds.count)
            }
        }
        let request = try XCTUnwrap(pack.conversation.first { $0.text == "May I have some milk?" })
        let statement = try XCTUnwrap(pack.conversation.first { $0.text == "I have a book." })
        XCTAssertEqual(request.meanings?["have"], "לקבל")
        XCTAssertEqual(statement.meanings?["have"], "יש לי")
        XCTAssertEqual(request.meanings?["milk?"], "חלב")
    }

    func testSpellingUsesTheActualTypedEntryAndKeepsUnknownDraftsSilent() {
        for term in pack.daily + pack.parasha {
            XCTAssertEqual(pack.spellingMeaning(" \n\(term.text.uppercased())\t"), term.he)
        }
        XCTAssertNil(pack.spellingMeaning("cupp"))
        XCTAssertNil(pack.spellingMeaning(""))
        XCTAssertNil(pack.spellingMeaning("my name is ..."))
    }

    @MainActor
    func testRapidChoicesSurviveFeedbackAndNewInstructionsUntilMuteOrExit() throws {
        let reader = BoardReader()
        defer { reader.stop() }
        let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == pack.cards.daily })
        let session = GameSession(lesson: lesson, level: .little, today: .today(), reader: reader)
        let cup = try XCTUnwrap(pack.reading("cup"))
        let book = try XCTUnwrap(pack.reading("book"))
        reader.choose("ספל", after: cup)
        session.answer(false)
        XCTAssertEqual(reader.choiceLines.map(\.text), ["cup", "ספל"])
        session.speakInstructions([book])
        reader.choose("ספר", after: book)
        reader.choose("ספר", after: book)
        session.answer(true)
        XCTAssertEqual(reader.choiceLines.map(\.text), ["cup", "ספל", "book", "ספר", "book", "ספר"])
        XCTAssertEqual(reader.choiceLines.map(\.speaker), ["ljspeech", "noa", "ljspeech", "noa", "ljspeech", "noa"])
        reader.soundOn = false
        XCTAssertTrue(reader.choiceLines.isEmpty)
        reader.choose("ספר", after: book)
        XCTAssertTrue(reader.choiceLines.isEmpty)
        reader.soundOn = true
        reader.choose("ספל", after: cup)
        session.leave()
        XCTAssertTrue(reader.choiceLines.isEmpty)
    }

    func testAdditionalPackUsesItsOwnCardsInstructionsAndDirection() throws {
        // A pack with different IDs must work without a new switch over lesson names.
        let other = LanguagePack(id: .arabic, label: "ערבית", locale: "ar", rtl: true,
                                 speaker: nil, pronunciations: nil,
                                 cards: .init(daily: "HOME_AR", conversation: "CHAT_AR", parasha: "TORAH_AR"),
                                 instructions: .init(picture: "בחרו תמונה", spell: "כתבו בערבית", sentence: "הרכיבו משפט"),
                                 daily: pack.daily, conversation: pack.conversation, parasha: pack.parasha)
        let library = LanguageLibrary(languages: [pack, other])
        XCTAssertEqual(library.available(to: .init(primary: .arabic)).map(\.id), [.arabic])
        XCTAssertEqual(library.available(to: .init(primary: .french, secondary: .arabic)).map(\.id), [.arabic])
        XCTAssertEqual(library.available(to: .init(primary: .arabic, secondary: .english)).count, 2)
        XCTAssertTrue(library.available(to: .init(primary: .spanish)).isEmpty)
        XCTAssertNil(library.pack(for: "UNMAPPED"))
        let active = try XCTUnwrap(library.pack(for: "CHAT_AR"))
        XCTAssertTrue(active.rtl)
        XCTAssertEqual(active.locale, "ar")
        XCTAssertNil(active.reading("apple"))
        XCTAssertEqual(active.entries(for: "HOME_AR"), other.daily)
        XCTAssertEqual(active.entries(for: "TORAH_AR"), other.parasha)
        let course = LanguageCourse(id: "CHAT_AR", level: .big, today: .today(), pack: active)
        XCTAssertEqual(course.mainCount, 4)
        XCTAssertTrue(course.exercises.allSatisfy { active.instructions[$0.kind] == "הרכיבו משפט" })
        let words = LanguageCourse(id: "HOME_AR", level: .big, today: .today(), pack: active)
        XCTAssertEqual(words.exercises.map { active.instructions[$0.kind] },
                       Array(repeating: "בחרו תמונה", count: 4) + Array(repeating: "כתבו בערבית", count: 4))
    }

    func testPicturesThenShuffledSpellingOfTheSameWords() throws {
        let festival = try XCTUnwrap(HebrewDay(year: 5786, month: 7, day: 17))
        XCTAssertTrue(festival.parashot.isEmpty)
        for id in ["LANG_DAILY", "LANG_TORAH"] {
            for level in [Level.little, .big, .teen] {
                let count = level.rawValue + 2
                let course = LanguageCourse(id: id, level: level, today: festival, pack: pack)
                let pictures = course.exercises.prefix(count)
                XCTAssertEqual(Set(pictures.map(\.target.text)).count, count)
                for item in pictures {
                    XCTAssertEqual(item.kind, .picture)
                    XCTAssertEqual(item.choices.count, count - 1)
                    XCTAssertEqual(Set(item.choices.map(\.art)).count, count - 1)
                    XCTAssertEqual(Set(item.choices.map(\.he)).count, count - 1)
                    XCTAssertEqual(item.choices.filter { $0 == item.target }.count, 1)
                    for (index, picture) in item.choices.enumerated() {
                        let selection = try XCTUnwrap(item.pictureChoice(index))
                        XCTAssertEqual(selection.correct, picture == item.target)
                        XCTAssertEqual(selection.meaning, picture.he)
                        if !selection.correct { XCTAssertNotEqual(selection.meaning, item.target.he) }
                    }
                    XCTAssertNil(item.pictureChoice(item.choices.count))
                }
                let writing = course.exercises.dropFirst(count)
                if level == .little {
                    XCTAssertTrue(writing.isEmpty)
                    continue
                }
                XCTAssertEqual(writing.count, count)
                XCTAssertEqual(Set(writing.map(\.target.text)), Set(pictures.map(\.target.text)))
                XCTAssertNotEqual(writing.map(\.target.text), pictures.map(\.target.text))
                for item in writing {
                    XCTAssertEqual(item.kind, .spelling)
                    XCTAssertTrue(item.accepts("  " + item.target.text.uppercased() + "\n"))
                    XCTAssertFalse(item.accepts(item.target.text + "x"))
                }
            }
        }
    }

    func testTorahPicturesFavorTheCurrentPortion() throws {
        let portion = try XCTUnwrap(pack.parasha.first?.portion)
        let days = (0...12).flatMap { month in
            (1...29).compactMap { HebrewDay(year: 5786, month: month, day: $0) }
        }
        let today = try XCTUnwrap(days.first { $0.parashot.contains(portion) })
        let course = LanguageCourse(id: "LANG_TORAH", level: .little, today: today, pack: pack)
        let first = try XCTUnwrap(course.exercises.first)
        XCTAssertTrue(today.parashot.contains(first.target.portion ?? ""))
    }

    func testSentenceTilesKeepPunctuationAndAcceptEitherRepeatedTile() throws {
        for level in [Level.big, .teen] {
            let course = LanguageCourse(id: "LANG_TALK", level: level, today: .today(), pack: pack)
            XCTAssertEqual(Set(course.exercises.map(\.target.text)).count, level == .big ? 4 : 5)
            for item in course.exercises {
                XCTAssertEqual(item.kind, .sentence)
                let expected = item.target.text.split(separator: " ").map(String.init)
                XCTAssertEqual(item.tiles.sorted(), expected.sorted())
                XCTAssertNotEqual(item.tiles, expected)
                XCTAssertFalse(item.accepts(positions: Array(item.tiles.indices)))
            }
        }
        let phrase = LanguageTerm(he: "לאט לאט", text: "Step by step by step!", art: "test", source: nil, portion: nil,
                                  meanings: ["Step": "צעד", "step": "צעד", "step!": "צעד", "by": "אחר"])
        let exercise = LanguageExercise(.sentence, phrase)
        let by = exercise.tiles.indices.filter { exercise.tiles[$0] == "by" }
        let first = try XCTUnwrap(exercise.tiles.firstIndex(of: "Step"))
        let middle = try XCTUnwrap(exercise.tiles.firstIndex(of: "step"))
        let last = try XCTUnwrap(exercise.tiles.firstIndex(of: "step!"))
        XCTAssertTrue(exercise.accepts(positions: [first, by[0], middle, by[1], last]))
        XCTAssertTrue(exercise.accepts(positions: [first, by[1], middle, by[0], last]))
        XCTAssertFalse(exercise.accepts(positions: [first, by[0], middle, by[0], last]))
        XCTAssertFalse(exercise.accepts(positions: [first, by[1], middle, by[0]]))
    }

    func testMissingAnExerciseAddsOnlyOneReviewAndNeverRecurses() {
        var course = LanguageCourse(id: "LANG_DAILY", level: .teen, today: .today(), pack: pack)
        let original = course.exercises
        let missed = [0, 2, 5, 9]
        for index in missed {
            XCTAssertTrue(course.missedOnce(index))
            XCTAssertFalse(course.missedOnce(index))
        }
        let review = course.exercises.dropFirst(course.mainCount)
        XCTAssertEqual(review.count, missed.count)
        func key(_ item: LanguageExercise) -> String { item.kind.rawValue + item.target.text }
        let expected = missed.map { key(original[$0]) }
        XCTAssertEqual(Set(review.map(key)), Set(expected))
        XCTAssertNotEqual(review.map(key), expected)
        for index in review.indices { XCTAssertFalse(course.missedOnce(index)) }
        XCTAssertEqual(course.exercises.count, original.count + missed.count)
        XCTAssertEqual(review.map(key), course.exercises.dropFirst(course.mainCount).map(key))
    }
}
