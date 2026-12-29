import XCTest
@testable import Ulpan

final class AdventureTests: XCTestCase {
    private let pack = AdventureLibrary.shared.languages.first { $0.id == .english }!
    private let levels = [Level.little, .big, .teen]

    func testAllCardsUseSharedWordsIllustrationsAndOfflineEnglish() throws {
        let words = Dictionary(uniqueKeysWithValues: pack.words.map { ($0.id, $0) })
        let standard = try XCTUnwrap(LanguageLibrary.shared.languages.first { $0.id == pack.id })
        XCTAssertEqual(pack.locale, standard.locale)
        XCTAssertEqual(pack.speaker, standard.speaker)
        XCTAssertFalse(pack.rtl)
        var speech = ["Which item?", "How many?"] + RoomPlace.allCases.map(\.label)
        var art = ["lang_customer", "lang_table", "lang_room_bg"]
        for word in pack.words {
            speech.append(word.text)
            art.append(word.art)
            XCTAssertNotNil(Reading.lookup(word.he), word.he)
            XCTAssertTrue(standard.daily.contains { $0.text == word.text && $0.art == word.art }, word.text)
        }
        for command in pack.room {
            XCTAssertNotNil(words[command.item])
            XCTAssertFalse(command.he.isEmpty)
            speech.append(command.text)
        }
        for line in pack.shop {
            XCTAssertNotNil(words[line.item])
            XCTAssertTrue((1...4).contains(line.count))
            XCTAssertFalse(line.he.isEmpty)
            speech += [line.text, line.which, line.howMany]
        }
        for story in pack.stories {
            XCTAssertEqual(story.scenes.count, 3)
            XCTAssertEqual(Set(story.scenes.map(\.item)).count, 3)
            XCTAssertEqual(story.scenes.filter { $0.item == story.answer }.count, 1)
            XCTAssertEqual(story.text, story.scenes.map(\.text).joined(separator: " "))
            XCTAssertFalse(story.questionHe.isEmpty || story.he.isEmpty)
            speech += [story.title, story.question, story.text] + story.scenes.map(\.text)
            art += story.scenes.map(\.art)
            for scene in story.scenes {
                let spoken = try XCTUnwrap(Reading.lookup(scene.he), scene.he)
                XCTAssertFalse(spoken.ipa.isEmpty)
                XCTAssertEqual(spoken.spans.count, spoken.sounds.count)
            }
        }
        for name in Set(art) { XCTAssertNotNil(Art.load(name), name) }
        struct Voice: Decodable {
            let speaker_id_map: [String: Int]
            let phoneme_id_map: [String: [Int]]
        }
        let url = try XCTUnwrap(Bundle.main.url(forResource: "noa", withExtension: "json"))
        let voice = try JSONDecoder().decode(Voice.self, from: Data(contentsOf: url))
        for line in Set(speech) {
            let reading = try XCTUnwrap(pack.reading(line), line)
            XCTAssertEqual(voice.speaker_id_map[reading.speaker], 1)
            XCTAssertEqual(reading.spans.count, reading.sounds.count, line)
            XCTAssertTrue(NoaInput(reading).text.unicodeScalars.allSatisfy { voice.phoneme_id_map[String($0)]?.first != nil }, line)
            XCTAssertEqual(reading.sounds.last?.upperBound, reading.ipa.unicodeScalars.count)
        }
        XCTAssertNil(pack.reading("missing"))
    }

    func testSyllabicConsonantAdvancesAudioButDoesNotSplitTheEnglishWord() {
        let line = Reading("kitten sleeps", "kˈɪʔn\u{329} slˈiːps", speaker: pack.speaker)
        XCTAssertEqual(line.spans.map { String(line.text[$0]) }, ["kitten", "sleeps"])
        XCTAssertEqual(line.sounds.first, 0..<6)
        XCTAssertEqual(line.sounds.last?.lowerBound, 7)
        XCTAssertEqual(line.sounds.map { NoaInput(line).frameIndex($0.lowerBound) }, [2, 16])
    }

    func testAllRoomTargetsAndBothStepsPreservePlacedItems() throws {
        for command in pack.room {
            var task = RoomTask(steps: [command], places: RoomPlace.allCases, tray: pack.words)
            for place in RoomPlace.allCases where place != command.place {
                XCTAssertEqual(task.place(command.item, at: place)?.correct, false)
            }
            let wrong = try XCTUnwrap(pack.words.first { $0.id != command.item })
            let miss = try XCTUnwrap(task.place(wrong.id, at: command.place))
            XCTAssertFalse(miss.correct)
            XCTAssertEqual(miss.direct, wrong)
            XCTAssertEqual(task.completed, 0)
            XCTAssertEqual(task.select(command.item)?.id, command.item)
            XCTAssertNil(task.select(command.item))
            XCTAssertNil(task.selected)
            XCTAssertEqual(task.select(command.item)?.id, command.item)
            let placement = try XCTUnwrap(task.place(command.item, at: command.place))
            XCTAssertTrue(placement.correct)
            XCTAssertNil(placement.direct, "Tapping before placement already announced the word")
            XCTAssertNil(task.selected)
            XCTAssertTrue(task.finished)
            XCTAssertNil(task.place(command.item, at: command.place))
        }
        for level in levels {
            for _ in 0..<12 {
                let boards = pack.deal(pack.cards.room, level: level)
                XCTAssertEqual(boards.count, level.rawValue + 2)
                var heard = Set<String>()
                for board in boards {
                    guard case .room(var task) = board else { return XCTFail() }
                    XCTAssertEqual(task.completed, 0)
                    XCTAssertEqual(task.steps.count, level == .teen ? 2 : 1)
                    XCTAssertEqual(Set(task.steps.map(\.item)).count, task.steps.count)
                    XCTAssertEqual(Set(task.steps.map(\.place)).count, task.steps.count)
                    XCTAssertEqual(Set(task.tray.map(\.id)).count, level.rawValue + 1)
                    XCTAssertEqual(task.places.contains(.next), level != .little)
                    for command in task.steps {
                        XCTAssertTrue(heard.insert(command.text).inserted)
                        XCTAssertEqual(Adventure.room(task).lines, [command.text])
                        XCTAssertEqual(Adventure.room(task).meaning, command.he)
                        let placement = try XCTUnwrap(task.place(command.item, at: command.place))
                        XCTAssertTrue(placement.correct)
                        XCTAssertEqual(placement.direct?.id, command.item)
                        XCTAssertNil(task.place(command.item, at: command.place))
                        XCTAssertTrue(task.placed.contains(command))
                    }
                    XCTAssertTrue(task.finished)
                    XCTAssertEqual(task.placed.count, task.steps.count)
                }
            }
        }
    }

    func testRoomGeometryMatchesHitTestingAtPhoneAndTabletSizes() throws {
        for size in [CGSize(width: 294, height: 270), CGSize(width: 371, height: 114), CGSize(width: 824, height: 490)] {
            let layout = RoomLayout(size: size, places: RoomPlace.allCases)
            for place in RoomPlace.allCases {
                let box = try XCTUnwrap(layout.zones[place])
                XCTAssertTrue(CGRect(origin: .zero, size: size).contains(box))
                XCTAssertGreaterThanOrEqual(box.width, 44)
                XCTAssertEqual(layout.hit(CGPoint(x: box.midX, y: box.midY)), place)
                XCTAssertFalse(layout.zones.contains { $0.key != place && $0.value.intersects(box) })
            }
            XCTAssertGreaterThan(try XCTUnwrap(layout.zones[.next]).midX, layout.table.maxX)
            XCTAssertLessThan(try XCTUnwrap(layout.zones[.on]).midY, layout.table.midY)
            XCTAssertGreaterThan(try XCTUnwrap(layout.zones[.under]).midY, layout.table.midY)
            XCTAssertNil(layout.hit(CGPoint(x: 0, y: size.height + 30)))
        }
    }

    func testEveryStoryChoiceOrderUndoAndHint() {
        for story in pack.stories {
            var choice = StoryTask(story: story, level: .little)
            for card in choice.choices { XCTAssertEqual(choice.choose(card.item), card.item == story.answer ? .solved : .wrong) }
            XCTAssertFalse(choice.ordering)
            XCTAssertEqual(Adventure.story(choice).lines, story.scenes.map(\.text) + [story.question])
            XCTAssertTrue(Adventure.story(choice).meaning.contains(story.questionHe))
            var order = StoryTask(story: story, level: .big)
            let originals = order.choices
            XCTAssertNotEqual(originals, story.scenes)
            XCTAssertEqual(order.choose(story.answer), .beginOrdering)
            XCTAssertNotEqual(order.choices, originals)
            XCTAssertNotEqual(order.choices, story.scenes)
            XCTAssertEqual(Adventure.story(order).lines, story.scenes.map(\.text))
            for first in 0..<3 {
                for second in 0..<3 where second != first {
                    var trial = order
                    let sequence = [first, second, 3 - first - second]
                    for index in sequence {
                        XCTAssertFalse(trial.canCheck)
                        XCTAssertEqual(trial.choose(story.scenes[index].item), .ordered)
                        XCTAssertEqual(trial.choose(story.scenes[index].item), .ignored)
                    }
                    XCTAssertTrue(trial.canCheck)
                    XCTAssertEqual(trial.correct, sequence == [0, 1, 2])
                    trial.undo()
                    XCTAssertFalse(trial.canCheck)
                }
            }
        }
    }

    func testStoryHasOneStageAndSwitchesPromptOnlyAfterComprehension() throws {
        for level in levels {
            let boards = pack.deal(pack.cards.story, level: level)
            XCTAssertEqual(boards.count, level.rawValue + 1)
            XCTAssertEqual(Set(boards.map(\.opening)).count, level.rawValue + 1)
            for board in boards {
                guard case .story(var task) = board else { return XCTFail() }
                XCTAssertTrue(task.ordered.isEmpty)
                XCTAssertFalse(task.ordering)
                XCTAssertEqual(board.instruction, "בחרו את התמונה המתאימה")
                XCTAssertEqual(board.visibleLines(level, hint: false, solved: false, audioAvailable: true),
                               level == .teen ? [task.story.question] : board.lines)
                XCTAssertEqual(board.visibleLines(level, hint: false, solved: false, audioAvailable: false), board.lines)
                XCTAssertEqual(board.visibleLines(level, hint: true, solved: false, audioAvailable: true), board.lines)
                XCTAssertEqual(board.visibleLines(level, hint: false, solved: true, audioAvailable: true), board.lines)
                let wrong = try XCTUnwrap(task.choices.first { $0.item != task.story.answer })
                XCTAssertEqual(task.choose(wrong.item), .wrong)
                XCTAssertFalse(task.ordering)
                XCTAssertEqual(task.choose(task.story.answer), level == .little ? .solved : .beginOrdering)
                XCTAssertEqual(task.ordering, level != .little)
                if level == .little { continue }
                let order = Adventure.story(task)
                XCTAssertEqual(order.opening, board.opening)
                XCTAssertEqual(order.instruction, "סדרו את התמונות לפי הסיפור")
                XCTAssertEqual(order.meaning, task.story.he)
                XCTAssertEqual(order.lines, Array(board.lines.dropLast()))
                XCTAssertEqual(order.visibleLines(level, hint: false, solved: false, audioAvailable: true),
                               level == .teen ? [] : order.lines)
                XCTAssertEqual(order.visibleLines(level, hint: false, solved: false, audioAvailable: false), order.lines)
                XCTAssertEqual(order.visibleLines(level, hint: true, solved: false, audioAvailable: true), order.lines)
                XCTAssertFalse(task.canCheck)
            }
        }
    }

    func testShopChecksExactCountsInEitherOrderAndRetainsPartialWork() {
        let saleable = Set(pack.shop.map(\.item))
        for request in pack.shop {
            var task = ShopTask(requests: [request], shelf: pack.words)
            for _ in 0..<request.count {
                XCTAssertFalse(task.correct)
                task.add(request.item)
            }
            XCTAssertTrue(task.correct)
            task.add(request.item)
            XCTAssertFalse(task.correct)
            XCTAssertEqual(task.basket.count, request.count + 1)
            task.undo()
            XCTAssertTrue(task.correct)
        }
        for level in levels {
            for _ in 0..<10 {
                let boards = pack.deal(pack.cards.shop, level: level)
                XCTAssertEqual(boards.count, level.rawValue + 2)
                var heard = Set<String>()
                for board in boards {
                    guard case .shop(var task) = board else { return XCTFail() }
                    XCTAssertTrue(task.basket.isEmpty)
                    XCTAssertEqual(task.requests.count, level == .teen ? 2 : 1)
                    XCTAssertEqual(Set(task.requests.map(\.item)).count, task.requests.count)
                    XCTAssertEqual(Set(task.shelf.map(\.id)).count, level.rawValue + 1)
                    XCTAssertTrue(Set(task.shelf.map(\.id)).isSubset(of: saleable))
                    XCTAssertEqual(board.lines, task.requests.map(\.text))
                    task.add("unknown")
                    XCTAssertTrue(task.basket.isEmpty)
                    for line in task.requests.reversed() {
                        XCTAssertTrue(heard.insert(line.text).inserted)
                        XCTAssertLessThanOrEqual(line.count, level.rawValue + 1)
                        XCTAssertFalse(task.correct)
                        for _ in 0..<line.count { task.add(line.item) }
                    }
                    XCTAssertTrue(task.correct)
                    task.clear()
                    XCTAssertFalse(task.correct)
                    XCTAssertTrue(task.basket.isEmpty)
                }
            }
        }
    }
}
