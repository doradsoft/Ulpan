import XCTest
@testable import Ulpan

final class ArrowCrosswordTests: XCTestCase {
    private let book = ArrowCrosswordBook.shared

    @MainActor func testLevelsAndCluesAreAvailableOffline() throws {
        let game = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "ARROW_CROSSWORD" })
        XCTAssertEqual(game.levels, [.big, .teen])
        XCTAssertNotNil(Reading.lookup(ArrowCrosswordRound.question))
        XCTAssertEqual(Set(ArrowCrosswordRound.keys), Set("אבגדהוזחטיכלמנסעפצקרשתךםןףץ"))
        XCTAssertEqual(ArrowCrosswordRound.keys.count, 27)
        for level in [Level.big, .teen] {
            let boards = book.deal(level)
            XCTAssertEqual(Set(boards.map(\.signature)).count, 3)
            XCTAssertTrue(boards.allSatisfy { $0.size == (level == .big ? 6 : 7) })
        }
        for board in book.boards where board.size == 6 {
            for entry in board.entries { XCTAssertNotNil(Art.load(entry.art), entry.clue) }
        }
    }

    func testEveryGridFillsFromTheClueOutwardAndScoresOnlyAfterAllCrossingsAreCorrect() {
        XCTAssertEqual(book.boards.count, 30)
        for board in book.boards {
            let n = board.size
            XCTAssertEqual(board.entries.count, n == 6 ? 4 : 6)
            XCTAssertEqual(board.clues.count, board.entries.count)
            XCTAssertTrue(board.owners.values.contains { $0.count == 2 })
            var round = ArrowCrosswordRound(board)
            for (i, entry) in board.entries.enumerated() {
                let path = board.paths[i]
                XCTAssertEqual(path.count, entry.word.count)
                for (k, letter) in entry.word.enumerated() {
                    let slot = path[k]
                    XCTAssertEqual(slot % n, entry.at % n - (entry.down ? 0 : k + 1))
                    XCTAssertEqual(slot / n, entry.at / n + (entry.down ? k + 1 : 0))
                    XCTAssertTrue((0..<(n * n)).contains(slot))
                    XCTAssertNil(board.clues[slot])
                    XCTAssertEqual(board.letters[slot], letter)
                    XCTAssertTrue(ArrowCrosswordRound.keys.contains(letter))
                }
                round.selectCell(entry.at)
                XCTAssertEqual(round.selected, i)
                for slot in path where !round.correct(slot) {
                    XCTAssertFalse(round.complete)
                    XCTAssertEqual(round.cursor, slot)
                    XCTAssertEqual(round.hint, slot)
                    let before = round.ink
                    round.insert(String(board.letters[slot]!))
                    XCTAssertEqual(round.ink.count, before.count + 1)
                    for (crossing, letter) in before { XCTAssertEqual(round.ink[crossing], letter) }
                }
                XCTAssertTrue(round.solved(i))
            }
            XCTAssertTrue(round.complete)
            XCTAssertNil(round.hint)
            round.erase()
            XCTAssertTrue(round.complete)
        }
    }

    func testRepeatedTapChangesDirectionAndCorrectionsPropagate() throws {
        for board in book.boards {
            let crossing = try XCTUnwrap(board.owners.first { $0.value.count == 2 })
            let cell = crossing.key
            let owners = crossing.value
            var round = ArrowCrosswordRound(board)
            round.selectClue(owners[0])
            if round.cursor != cell { round.selectCell(cell) }
            XCTAssertEqual(round.selected, owners[0])
            round.selectCell(cell)
            XCTAssertEqual(round.selected, owners[1])
            XCTAssertEqual(round.cursor, cell)
            round.insert(round.entry.word)
            XCTAssertTrue(round.solved(owners[1]))
            round.selectClue(owners[0])
            round.insert(round.entry.word)
            XCTAssertTrue(round.solved(owners[0]))
            round.selectCell(cell)
            round.erase()
            XCTAssertFalse(round.solved(owners[0]))
            XCTAssertFalse(round.solved(owners[1]))
            XCTAssertEqual(round.hint, cell)
            round.insert(String(board.letters[cell]!))
            XCTAssertTrue(round.solved(owners[0]))
            XCTAssertTrue(round.solved(owners[1]))
        }
    }

    func testNativeInputIgnoresMarksAndOnlyCompletesAValidFinalLetter() throws {
        let board = try XCTUnwrap(book.boards.first { $0.entries.first?.word == "ארון" })
        var round = ArrowCrosswordRound(board)
        XCTAssertEqual(round.insert("123 ABC"), "")
        XCTAssertTrue(round.ink.isEmpty)
        XCTAssertEqual(round.insert("אָ"), "א")
        XCTAssertEqual(round.offset, 1)
        round.erase()
        XCTAssertEqual(round.offset, 0)
        XCTAssertTrue(round.ink.isEmpty)
        XCTAssertEqual(round.insert("אֲרוֹמ"), "ארומ")
        XCTAssertEqual(round.insert("אֲרוֹמ"), "")
        XCTAssertEqual(round.offset, 3)
        XCTAssertEqual(round.ink[round.cursor], "מ")
        XCTAssertFalse(round.solved(0))
        round.selectClue(0)
        XCTAssertEqual(round.offset, 3)
        XCTAssertEqual(round.insert("נ"), "ן")
        XCTAssertEqual(round.ink[round.cursor], "ן")
        XCTAssertTrue(round.solved(0))
        XCTAssertFalse(round.complete)
        XCTAssertFalse(round.path.contains(try XCTUnwrap(round.hint)))
    }

    func testClueConflictsAndOutOfBoundsAnswersAreRejected() throws {
        let puzzle = try XCTUnwrap(book.boards.first { $0.entries.first?.word == "ארון" && $0.size == 6 })
        let entries: [[String: Any]] = puzzle.entries.map {
            ["at": $0.at, "down": $0.down, "word": $0.word, "clue": $0.clue, "art": $0.art]
        }
        for invalid in [puzzle.entries[1].at, 0, -1, 36, 100] {
            var broken = entries
            broken[0]["at"] = invalid
            let data = try JSONSerialization.data(withJSONObject: ["size": 6, "entries": broken])
            XCTAssertThrowsError(try JSONDecoder().decode(ArrowCrossword.self, from: data))
        }
        var broken = entries
        let shared = try XCTUnwrap(puzzle.paths[0].firstIndex { puzzle.owners[$0]?.count == 2 })
        var letters = Array(puzzle.entries[0].word)
        letters[shared] = letters[shared] == "א" ? "ב" : "א"
        broken[0]["word"] = String(letters)
        let data = try JSONSerialization.data(withJSONObject: ["size": 6, "entries": broken])
        XCTAssertThrowsError(try JSONDecoder().decode(ArrowCrossword.self, from: data))
    }

    func testPhoneAndLandscapeLeaveSpaceForKeysAndUseScrollingForVeryShortWindows() {
        for size in [CGSize(width: 296, height: 405), CGSize(width: 366, height: 570),
                     CGSize(width: 690, height: 236), CGSize(width: 1024, height: 650)] {
            let layout = ArrowCrosswordLayout(size, native: false)
            XCTAssertGreaterThanOrEqual(layout.edge / 7, 30)
            XCTAssertGreaterThanOrEqual(layout.keyWidth, 35)
            XCTAssertGreaterThanOrEqual(layout.keyHeight, 35)
            let keys = layout.keyWidth * 7 + 24
            XCTAssertLessThanOrEqual(layout.wide ? keys + 10 + layout.edge : max(layout.edge, keys), size.width + 0.01)
            if size.height > 450 {
                XCTAssertLessThanOrEqual(layout.contentHeight + layout.heading + 6, size.height + 0.01)
            }
            let native = ArrowCrosswordLayout(CGSize(width: size.width, height: 175), native: true)
            XCTAssertFalse(native.wide)
            XCTAssertEqual(native.keyHeight, 0)
            XCTAssertGreaterThanOrEqual(native.edge, 216)
        }
    }
}
