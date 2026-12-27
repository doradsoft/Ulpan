import XCTest
@testable import Ulpan

final class HebrewTests: XCTestCase {
    func testArticulationGroupsSpellTheAlphabetOnceWithoutNamingFinalForms() throws {
        let places = ArticulationGroup.all
        XCTAssertEqual(places.map(\.id), [1, 2, 3, 4, 5])
        XCTAssertEqual(places.map(\.name), ["גרון", "חיך", "לשון", "שיניים", "פה (שפתיים)"])
        XCTAssertEqual(places.map(\.mnemonic), ["אהח״ע", "גיכ״ק", "דטלנ״ת", "זשרס״ץ", "בומ״ף"])
        XCTAssertEqual(places.map(\.letters).joined().sorted(), "אבגדהוזחטיכלמנסעפצקרשת".sorted())
        XCTAssertEqual(places[3].names.last?.text, "צדי")
        XCTAssertEqual(places[4].names.last?.text, "פה")
        XCTAssertEqual(places[4].explanation, "אותיות בומ״ף יוצאות מן השפתיים")
        for group in places {
            let spoken = group.spelling
            XCTAssertEqual(spoken.text, group.mnemonic)
            XCTAssertEqual(spoken.spans.count, group.letters.count)
            XCTAssertEqual(spoken.sounds.count, spoken.spans.count)
            XCTAssertEqual(spoken.spans.map { String(spoken.text[$0]) }.joined(), group.mnemonic)
            XCTAssertEqual(spoken.ipa, group.names.map(\.ipa).joined(separator: ","))
        }
        let question = try XCTUnwrap(Reading.lookup(ArticulationGroup.question))
        XCTAssertEqual(question.ipa, "meheχˈan hoɡˈim ʔet haʔotijˈot")
    }

    func testArticulationPinsKeepTheirPhysicalPositionsWithLetterboxing() throws {
        let art = try XCTUnwrap(Art.load("articulation_profile"))
        XCTAssertEqual(art.size.width / art.size.height, 4.0 / 3, accuracy: 0.001)
        let tall = ArticulationGroup.profile(in: CGSize(width: 400, height: 600))
        XCTAssertEqual(tall, CGRect(x: 0, y: 150, width: 400, height: 300))
        let wide = ArticulationGroup.profile(in: CGSize(width: 600, height: 300))
        XCTAssertEqual(wide, CGRect(x: 100, y: 0, width: 400, height: 300))
        let expected = [CGPoint(x: 96, y: 210), CGPoint(x: 198, y: 96), CGPoint(x: 214, y: 198),
                        CGPoint(x: 294, y: 133.2), CGPoint(x: 360.8, y: 166.8)]
        for (group, point) in zip(ArticulationGroup.all, expected) {
            for rect in [tall, wide] {
                let pin = group.pin(in: rect)
                XCTAssertEqual(pin.x, rect.minX + point.x, accuracy: 0.001)
                XCTAssertEqual(pin.y, rect.minY + point.y, accuracy: 0.001)
            }
        }
    }

    @MainActor func testArticulationNumberKeysHintsMistakesAndFiveStageCompletion() throws {
        let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "ARTICULATION" })
        XCTAssertEqual(lesson.levels, [.teen])
        XCTAssertEqual(LibraryFilter().level(for: lesson, preferred: .big), .teen)
        let reader = BoardReader()
        reader.soundOn = false
        let s = GameSession(lesson: lesson, level: .teen, today: .today(), reader: reader)
        defer { s.leave() }
        for (index, target) in ArticulationGroup.all.reversed().enumerated() {
            target.begin(s)
            XCTAssertEqual(s.stage, index)
            XCTAssertEqual(s.question, ArticulationGroup.question)
            XCTAssertEqual(s.total, 5)
            XCTAssertFalse(s.solved)
            XCTAssertFalse(s.retrying)
            let press = try XCTUnwrap(s.onNumber)
            press(-1)
            press(5)
            XCTAssertFalse(s.retrying)
            press(target.id % 5)
            XCTAssertTrue(s.retrying)
            XCTAssertFalse(s.solved)
            s.toggleHint()
            XCTAssertTrue(s.hint)
            press(target.id - 1)
            XCTAssertTrue(s.solved)
            XCTAssertFalse(s.hint)
            XCTAssertFalse(s.retrying)
            press(target.id % 5)
            s.toggleHint()
            XCTAssertFalse(s.retrying || s.hint)
            if index < 4 {
                let next = try XCTUnwrap(s.next)
                XCTAssertEqual(next, index + 1)
                s.jump(to: next, solved: false)
                press(target.id - 1)
                XCTAssertFalse(s.solved)
            } else {
                XCTAssertNil(s.next)
            }
        }
    }

    func testSentenceHumsAreBoostedIndependentlyWithoutChangingWordsOrTiming() {
        let reading = Reading("חסר ___ ועוד ___.", "χasˈer mmm veʔˈod mmm")
        let frames = [0..<500, 500..<1000, 1000..<1500, 1500..<2000]
        var pcm = Array(repeating: Int16(2000), count: 2000)
        pcm[1750] = -20_000
        reading.boostHums(in: &pcm, frames: frames)
        XCTAssertEqual(pcm.count, 2000)
        XCTAssertTrue(pcm[0...500].allSatisfy { $0 == 2000 })
        XCTAssertTrue(pcm[999...1500].allSatisfy { $0 == 2000 })
        XCTAssertEqual(pcm[610], 3550)
        XCTAssertEqual(pcm[720], 5100)
        XCTAssertEqual(pcm[889], 3550)
        XCTAssertEqual(pcm[1750], -29_500)
        XCTAssertEqual(pcm[1999], 2000)
    }

    func testOnlyNoaSeesTheInitialWordBoundary() {
        let mark = Niqqud.qamats.label
        let input = NoaInput(mark)
        XCTAssertEqual(mark.text, "קמץ")
        XCTAssertEqual(mark.ipa, "kamˈats")
        XCTAssertEqual(input.text, " kamˈats.")
        XCTAssertEqual(mark.sounds.map { input.frameIndex($0.lowerBound) }, [2, 6])
        XCTAssertEqual(input.frameIndex(mark.ipa.count), 16)
        XCTAssertEqual(NoaInput(Niqqud.hatafQamats.label).text, " χatˈaf kamˈats.")
        XCTAssertEqual(NoaInput(Niqqud.hiriq.label).text, " χiʁˈik.")
        XCTAssertEqual(NoaInput(Reading("פ|תח?", "pa|tˈaχ")).text, " patˈaχ?")
    }

    @MainActor func testIdenticalSpellingsUseTheCurrentLessonsPronunciation() throws {
        let reader = BoardReader()
        func open(_ id: String) throws {
            let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == id })
            _ = GameSession(lesson: lesson, level: .big, today: .today(), reader: reader)
        }
        for name in ["NIQQUD_NAMES", "NIQQUD_DRAW", "NIQQUD_WORDS"] {
            try open(name)
            XCTAssertEqual(reader.reading("פתח")?.ipa, "patˈaχ")
            XCTAssertEqual(reader.reading("חטף פתח")?.ipa, "χatˈaf patˈaχ")
            XCTAssertEqual(reader.reading("סגול")?.ipa, "seɡˈol")
        }
        try open("COLORS")
        XCTAssertEqual(reader.reading("סגול")?.ipa, "saɡˈol")
        try open("HIDDEN")
        XCTAssertEqual(reader.reading("פתח")?.ipa, "pˈetaχ")
        XCTAssertEqual(reader.reading("תורן")?.ipa, "tˈoʁen")
        XCTAssertEqual(reader.reading("שכם")?.ipa, "ʃχˈem")
        XCTAssertEqual(reader.reading("אתון")?.ipa, "ʔatˈon")
        XCTAssertEqual(reader.reading("גפן")?.ipa, "ɡˈefen")
        XCTAssertEqual(reader.reading("תפילה")?.ipa, "tefilˈa")
        XCTAssertEqual(reader.reading("תפוחים")?.ipa, "tapuχˈim")
        XCTAssertEqual(reader.reading("הרכיבו חצי מהעוגה")?.ipa, "haʁkˈivu χˈetsi mehaʔuɡˈa")
        XCTAssertEqual(reader.reading("אחד עשר גביעי יוגורט")?.ipa, "ʔaχˈad ʔasˈaʁ ɡviʔˈej jˈoɡuʁt")
        for prompt in ["הניחו את השעות במקומן", "הניחו את הדקות במקומן", "מיינו את החיות לתבת נח"] {
            XCTAssertNotNil(reader.reading(prompt), prompt)
        }
    }

    func testIsraeliReadingsAndCalendarBoundaries() throws {
        let doubles = [(6, 25, ["VAYAKHEL", "PEKUDEI"]), (8, 1, ["TAZRIA", "METZORA"]),
                       (8, 8, ["ACHAREI_MOT", "KEDOSHIM"]), (8, 22, ["BEHAR", "BECHUKOTAI"]),
                       (10, 26, ["MATOT", "MASEI"]), (12, 23, ["NITZAVIM", "VAYELECH"])]
        for (month, day, names) in doubles {
            XCTAssertEqual(HebrewDay(year: 5786, month: month, day: day)?.parashot, names)
        }
        XCTAssertNil(HebrewDay(year: 5786, month: 5, day: 1))
        XCTAssertEqual(HebrewDay(year: 5787, month: 5, day: 27)?.parashot, ["VAYAKHEL"])
        XCTAssertEqual(HebrewDay(year: 5786, month: 12, day: 29)?.parashot, [])
        XCTAssertEqual(HebrewDay(year: 5785, month: 0, day: 22)?.parashot, ["VEZOT_HABERACHA"])
        XCTAssertEqual(HebrewDay(year: 5786, month: 7, day: 17)?.parashot, [])
        XCTAssertEqual(HebrewDay(year: 5786, month: 7, day: 24)?.parashot, ["SHEMINI"])
        let tevet = try XCTUnwrap(HebrewDay(year: 5784, month: 3, day: 3))
        XCTAssertTrue(tevet.occasions.isSuperset(of: ["TEVET", "HANUKKAH"]))
        let adar = try XCTUnwrap(HebrewDay(year: 5786, month: 6, day: 25))
        XCTAssertEqual(adar.weeklyLabel, "פרשת ויקהל־פקודי")
        XCTAssertEqual(studyTopics(adar).map(\.source), ["פורים", "פרשת ויקהל", "פרשת פקודי"])
        for level in [Level.baby, .little, .big, .teen] {
            let words = WritingWord.deal(level: level, today: adar)
            XCTAssertEqual(Set(words.map(\.word)).count, 5)
            XCTAssertEqual(Set(words.map(\.source)).count, 3)
            XCTAssertTrue(words.allSatisfy { $0.letters.count == $0.spelling.sounds.count })
        }
    }

    func testReadingBoundariesIncludePointedGraphemes() throws {
        let lessons = HebrewLessons.shared
        XCTAssertEqual(lessons.portions.count, 54)
        XCTAssertEqual(lessons.letters.count, 27)
        for key in lessons.readings.keys.sorted() {
            let row = try XCTUnwrap(lessons.readings[key])
            guard row.count == 2 else { return XCTFail("Expected spelling and IPA for " + key) }
            let reading = Reading(row[0], row[1])
            XCTAssertEqual(reading.text, key)
            XCTAssertEqual(reading.spans.count, reading.sounds.count, row[0])
            XCTAssertEqual(reading.spans.map { String(reading.text[$0]) }.joined(),
                           key.replacingOccurrences(of: " ", with: ""), row[0])
        }
    }

    func testLookupIncludesGatesFoodsAndNiqqud() {
        for key in ["שער יפו", "(שער הנשים)", "התאימו כל לחם לצלחת לפי הגודל", "ציירו את סימן הניקוד"] {
            XCTAssertNotNil(Reading.lookup(key), key)
        }
    }

    func testOriginalSoundsAreBundled() throws {
        XCTAssertNotNil(SpeechClip.recording("uh_oh"))
        XCTAssertGreaterThan(try XCTUnwrap(SpeechClip.recording("applause")).pcm.count, 22050 * 760 / 1000 * 2)
    }

    func testBriefApplauseFadesToZeroWithoutChangingOriginal() throws {
        let original = try XCTUnwrap(SpeechClip.recording("applause")).pcm
        let brief = try XCTUnwrap(SpeechClip.recording("applause", brief: true))
        XCTAssertEqual(brief.pcm.count, 22050 * 760 / 1000 * 2)
        XCTAssertEqual(Array(brief.pcm.suffix(2)), [0, 0])
        XCTAssertEqual(original, try XCTUnwrap(SpeechClip.recording("applause")).pcm)
    }

    func testWaveHeaderAndPayload() throws {
        let sound = try XCTUnwrap(SpeechClip.recording("uh_oh"))
        let wav = sound.wav
        XCTAssertEqual(wav.count, sound.pcm.count + 44)
        XCTAssertEqual(wav.prefix(4), Data("RIFF".utf8))
        XCTAssertEqual(wav.dropFirst(44), sound.pcm)
    }

    func testTypingCannotOverwriteLockedLettersOrTypePastAnError() {
        let progress = TypingProgress(word: "שמיים", input: "שמ")
        XCTAssertEqual(progress.edit("ש"), "שמ")
        XCTAssertEqual(progress.edit("שמקי"), "שמק")
        XCTAssertEqual(progress.edit("שמים"), "שמים")
        let error = TypingProgress(word: "שמיים", input: "שמק")
        XCTAssertTrue(error.wrong)
        XCTAssertEqual(error.edit("שמיים"), "שמק")
        XCTAssertEqual(error.edit(""), "שמ")
        XCTAssertEqual(TypingProgress.plain(" \u{200F}שָׁמַיִם "), "שמים")
        XCTAssertEqual(TypingProgress(word: "בית", input: "בית").edit("בי"), "בית")
    }

    func testHandwritingUsesTheOrderedPathAndUndoCrossesLetters() {
        var word = TraceLesson("שש")
        for path in word.models {
            XCTAssertTrue(path.acceptsStroke(path))
            XCTAssertFalse(path.acceptsStroke(Array(path.reversed())))
            XCTAssertFalse(path.acceptsStroke([path[0]]))
        }
        word.ink = Array(word.models.prefix(word.boundaries[1]))
        XCTAssertEqual(word.focus, 1)
        word.ink.removeLast()
        XCTAssertEqual(word.focus, 0)
    }

    func testNiqqudTracingRespectsTheLevelHintAndCompletion() {
        let cases: [(Level, NiqqudDisplay)] = [(.little, .trace), (.big, .faint), (.teen, .blank)]
        for (level, guide) in cases {
            XCTAssertEqual(NiqqudDisplay.drawing(level, hint: false, solved: false), guide)
            XCTAssertEqual(NiqqudDisplay.drawing(level, hint: true, solved: false), .hint)
            XCTAssertEqual(NiqqudDisplay.drawing(level, hint: true, solved: true), .blank)
            XCTAssertEqual(NiqqudDisplay.drawing(level, hint: false, solved: true), .blank)
        }
        XCTAssertEqual(Niqqud.holam.model, [[CGPoint(x: 32, y: 10)]])
        XCTAssertEqual(Niqqud.shuruk.model, [[CGPoint(x: 41, y: 38)]])
    }

    func testNiqqudShapesAndPointedText() {
        for expected in Niqqud.allCases {
            for drawn in Niqqud.allCases {
                let rotatedOrder = drawn.model.reversed().map { Array($0.reversed()) }
                XCTAssertEqual(expected.accepts(rotatedOrder), drawn == expected)
            }
        }
        XCTAssertEqual(PointedWord.sign("וּ"), .shuruk)
        XCTAssertEqual(PointedWord.sign("שֶׁ"), .segol)
        XCTAssertEqual(PointedWord.sign("בָּ"), .qamats)
        XCTAssertNil(PointedWord.sign("בּ"))
        for level in [Level.little, .big, .teen] {
            let boards = PointedWord.deal(level)
            XCTAssertEqual(Set(boards.map(\.reading.text)).count, 5)
            for board in boards {
                XCTAssertEqual(board.holes.count, level.rawValue)
                XCTAssertEqual(board.cards.count, level.rawValue + 1)
                XCTAssertEqual(board.reading.text.contains(" "), level == .teen)
                for (i, mark) in board.holes {
                    XCTAssertTrue(board.cards.contains(mark))
                    XCTAssertNil(PointedWord.sign(board.incomplete(i)))
                }
            }
        }
    }

    func testNoaReturnsAFrameRangePerSyllable() async throws {
        let speech = HebrewSpeech()
        let gate = try XCTUnwrap(Reading.lookup("שער יפו"))
        for sample in [gate, Niqqud.qamats.label, Niqqud.patah.label] {
            let result = await speech.clip(sample)
            let clip = try XCTUnwrap(result)
            XCTAssertEqual(clip.frames.count, sample.spans.count)
            XCTAssertTrue(clip.frames.allSatisfy { !$0.isEmpty && $0.upperBound <= clip.pcm.count / 2 })
        }
    }

    func testBundledVoiceRendersEnglishWithoutSystemSpeechAndCachesBySpeaker() async throws {
        let engine = HebrewSpeech()
        let pack = try XCTUnwrap(LanguageLibrary.shared.languages.first { $0.id == .english })
        let phrase = try XCTUnwrap(pack.conversation.first?.text)
        let english = try XCTUnwrap(pack.reading(phrase))
        let result = await engine.clip(english)
        let clip = try XCTUnwrap(result)
        XCTAssertFalse(clip.pcm.isEmpty)
        XCTAssertEqual(clip.frames.count, phrase.split(separator: " ").count)
        XCTAssertTrue(clip.frames.allSatisfy { !$0.isEmpty && $0.upperBound <= clip.pcm.count / 2 })
        let unknown = Reading(english.text, english.ipa, speaker: "missing-voice")
        let missing = await engine.clip(unknown)
        XCTAssertNil(missing)
        let replay = await engine.clip(english)
        XCTAssertEqual(replay?.pcm, clip.pcm)
        let kitten = Reading("kitten sleeps", "kˈɪʔn\u{329} slˈiːps", speaker: english.speaker)
        let combined = await engine.clip(kitten)
        let secondClip = try XCTUnwrap(combined)
        XCTAssertEqual(secondClip.frames.count, 2)
        XCTAssertTrue(secondClip.frames.allSatisfy { !$0.isEmpty && $0.upperBound <= secondClip.pcm.count / 2 })
    }
}
