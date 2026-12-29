import XCTest
@testable import Ulpan

final class WarehouseTests: XCTestCase {
    private let book = WarehouseBook.shared

    func testFourDifferentBoardsAndReadingsAtEveryLevel() throws {
        let game = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "WAREHOUSE" })
        XCTAssertEqual(game.levels, [.little, .big, .teen])
        XCTAssertNotNil(Reading.lookup(WarehousePuzzle.question))
        XCTAssertEqual(book.boards.count, 24)
        XCTAssertEqual(Set(book.boards.map(\.signature)).count, 24)
        for level in game.levels {
            XCTAssertEqual(book.boards.filter { $0.boxes.count == level.rawValue }.count, 8)
            for _ in 0..<8 {
                let deal = book.deal(level)
                XCTAssertEqual(deal.count, 4)
                XCTAssertEqual(Set(deal.map { $0.map.signature }).count, 4)
                XCTAssertEqual(Set(deal.compactMap { $0.verse?.words }).count, 4)
                XCTAssertTrue(deal.allSatisfy { $0.map.boxes.count == level.rawValue })
            }
        }
    }

    func testAllUnpointedSourcesAndPrioritizedHoles() throws {
        let excerpts: [(String, String, [Int])] = [
            ("בראשית א׳, ג׳", "יהי אור ויהי אור", [1, 3, 0]),
            ("בראשית א׳, ה׳", "ויהי ערב ויהי בקר יום אחד", [1, 3, 5]),
            ("בראשית א׳, ח׳", "ויהי ערב ויהי בקר יום שני", [5, 1, 3]),
            ("אבות א׳, ט״ו", "אמור מעט ועשה הרבה", [1, 3, 2]),
            ("אבות א׳, ו׳", "עשה לך רב וקנה לך חבר", [2, 5, 3]),
            ("אבות א׳, ו׳", "והוי דן את כל האדם לכף זכות", [6, 1, 4]),
            ("אבות א׳, י״ד", "אם אין אני לי מי לי", [2, 4, 1]),
            ("אבות א׳, י״ד", "ואם לא עכשיו אימתי", [3, 2, 1]),
        ]
        XCTAssertEqual(book.verses.count, excerpts.count)
        for (source, text, holes) in excerpts {
            let verse = try XCTUnwrap(book.verses.first { $0.words.joined(separator: " ") == text })
            XCTAssertEqual(verse.source, source)
            XCTAssertEqual(verse.holes, holes)
            for count in 1...3 {
                let map = try XCTUnwrap(book.boards.first { $0.boxes.count == count })
                let puzzle = WarehousePuzzle(map, verse)
                let expected = holes.prefix(count).sorted()
                XCTAssertEqual(puzzle.holes, expected)
                XCTAssertEqual(puzzle.labels, expected.map { verse.words[$0] })
            }
        }
    }

    func testReplayEveryWitnessWithEveryPassageAndWithoutWords() throws {
        for board in book.boards {
            for verse in book.verses {
                let puzzle = WarehousePuzzle(board, verse)
                for words in [true, false] {
                    var game = WarehouseRound(puzzle, words: words)
                    XCTAssertFalse(game.complete)
                    for letter in board.path {
                        let direction = try XCTUnwrap(WarehouseDirection(rawValue: letter))
                        let previous = game.state
                        let destination = try XCTUnwrap(puzzle.neighbor(previous.player, direction))
                        XCTAssertEqual(puzzle.direction(from: previous.player, to: destination), direction)
                        XCTAssertTrue(game.step(direction))
                        XCTAssertEqual(game.state.player, destination)
                        XCTAssertTrue(puzzle.floor.contains(destination))
                        XCTAssertFalse(game.state.boxes.contains(destination))
                        XCTAssertEqual(Set(game.state.boxes).count, board.boxes.count)
                        for (i, old) in previous.boxes.enumerated() {
                            let new = game.state.boxes[i]
                            XCTAssertTrue(puzzle.floor.contains(new))
                            if old == destination {
                                XCTAssertEqual(new, puzzle.neighbor(old, direction))
                            } else {
                                XCTAssertEqual(new, old)
                            }
                        }
                    }
                    XCTAssertTrue(game.complete)
                    XCTAssertEqual(game.state.boxes, board.targets)
                    for target in board.targets.indices {
                        XCTAssertEqual(puzzle.filling(target, in: game.state), puzzle.labels[target])
                    }
                    XCTAssertFalse(game.step(.down))
                    for _ in board.path { game.undo() }
                    XCTAssertEqual(game.state, puzzle.initial)
                    XCTAssertTrue(game.history.isEmpty)
                }
            }
        }
    }

    func testWordIdentityAllowsDuplicateExchangeAndShowsTheWrongFilling() throws {
        let board = try XCTUnwrap(book.boards.first { $0.boxes.count == 2 })
        let swapped = WarehousePosition(player: board.player, boxes: Array(board.targets.reversed()))
        let light = try XCTUnwrap(book.verses.first { $0.words.first == "יהי" })
        let duplicate = WarehousePuzzle(board, light)
        XCTAssertEqual(duplicate.labels, ["אור", "אור"])
        XCTAssertTrue(duplicate.complete(swapped, words: true))
        XCTAssertNil(duplicate.advise(swapped, words: true))

        let evening = try XCTUnwrap(book.verses.first { $0.words.last == "אחד" })
        let distinct = WarehousePuzzle(board, evening)
        XCTAssertEqual(distinct.labels, ["ערב", "בקר"])
        XCTAssertEqual(distinct.filling(0, in: swapped), "בקר")
        XCTAssertEqual(distinct.filling(1, in: swapped), "ערב")
        XCTAssertFalse(distinct.matches(1, at: 0, words: true))
        XCTAssertFalse(distinct.complete(swapped, words: true))
        XCTAssertTrue(distinct.complete(swapped, words: false))
    }

    func testNoPullsNoChainPushesAndDeadEndRecovery() throws {
        let map = try XCTUnwrap(book.boards.first { $0.boxes == [21] && $0.targets == [9] && $0.player == 27 })
        let verse = try XCTUnwrap(book.verses.first)
        let puzzle = WarehousePuzzle(map, verse)
        var round = WarehouseRound(puzzle)
        XCTAssertFalse(round.words)
        XCTAssertEqual(puzzle.advise(round.state, words: false), .step(.up))
        XCTAssertFalse(round.step(.down))
        XCTAssertTrue(round.history.isEmpty)
        XCTAssertTrue(round.step(.up))
        XCTAssertTrue(round.step(.down))
        XCTAssertEqual(round.state.player, map.player)
        XCTAssertEqual(round.state.boxes, [15])
        round.useWords(true)
        XCTAssertTrue(round.words)
        XCTAssertEqual(round.state, puzzle.initial)
        XCTAssertEqual(round.puzzle.verse?.words, verse.words)
        XCTAssertTrue(round.history.isEmpty)
        for step in [WarehouseDirection.left, .up, .right] { XCTAssertTrue(round.step(step)) }
        XCTAssertEqual(round.state.boxes, [22])
        XCTAssertFalse(round.step(.right))
        XCTAssertEqual(puzzle.advise(round.state, words: true), .undo)
        round.undo()
        XCTAssertEqual(round.state.boxes, [21])
        let next = try XCTUnwrap(puzzle.advise(round.state, words: true))
        guard case .step(let step) = next else { return XCTFail("Undo must recover a reachable state") }
        XCTAssertTrue(round.step(step))
        round.reset()
        XCTAssertEqual(round.state, puzzle.initial)
        XCTAssertTrue(round.words)
        round.useWords(false)
        XCTAssertFalse(round.words)

        let pair = WarehousePosition(player: 20, boxes: [21, 22])
        XCTAssertNil(puzzle.step(pair, .right))
        XCTAssertNil(puzzle.direction(from: 20, to: 27))
        XCTAssertNil(puzzle.direction(from: 20, to: 22))
        XCTAssertNil(puzzle.neighbor(5, .right))
        XCTAssertNil(puzzle.neighbor(6, .left))
    }

    func testSwipesChooseOnePhysicalDirection() {
        XCTAssertEqual(WarehouseDirection.swipe(CGSize(width: 34, height: 4)), .right)
        XCTAssertEqual(WarehouseDirection.swipe(CGSize(width: -12, height: 3)), .left)
        XCTAssertEqual(WarehouseDirection.swipe(CGSize(width: 4, height: -17)), .up)
        XCTAssertEqual(WarehouseDirection.swipe(CGSize(width: 4, height: 27)), .down)
        XCTAssertNil(WarehouseDirection.swipe(CGSize(width: 20, height: -20)))
        XCTAssertNil(WarehouseDirection.swipe(CGSize(width: -5, height: 2)))
    }
}
