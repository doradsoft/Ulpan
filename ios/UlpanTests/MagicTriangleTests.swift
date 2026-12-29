import XCTest
@testable import Ulpan

final class MagicTriangleTests: XCTestCase {
    private struct Random: RandomNumberGenerator {
        var seed: UInt64 = 160
        mutating func next() -> UInt64 {
            seed = seed &* 6364136223846793005 &+ 1442695040888963407
            return seed
        }
    }

    @MainActor func testLevelsAndSharedPrompt() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "MAGIC_TRIANGLE" })
        XCTAssertEqual(card.levels, [.big, .teen])
        XCTAssertNotNil(Reading.lookup(MagicTriangleRound.question))
    }

    func testDistinctDealsAcceptBothTheWitnessAndDifferentEqualSums() {
        var random = Random()
        for level in [Level.big, .teen] {
            let count = level == .big ? 6 : 9
            let alternate = level == .big ? [4, 2, 6, 1, 5, 3] : [7, 1, 6, 9, 2, 4, 8, 3, 5]
            var trays = Set<[Int]>()
            for _ in 0..<24 {
                let puzzles = MagicTrianglePuzzle.deal(level, using: &random)
                XCTAssertEqual(puzzles.count, 4)
                XCTAssertEqual(Set(puzzles.map(\.signature)).count, 4)
                XCTAssertEqual(puzzles[0].tray.sorted(), Array(1...count))
                trays.insert(puzzles[0].tray)
                for puzzle in puzzles {
                    let numbers = puzzle.tray.sorted()
                    XCTAssertEqual(numbers.count, count)
                    let scale = numbers[1] - numbers[0], shift = numbers[0] - scale
                    XCTAssertTrue((1...3).contains(scale))
                    XCTAssertTrue((0...5).contains(shift))
                    XCTAssertEqual(numbers, (1...count).map { $0 * scale + shift })
                    let alternative = alternate.map { $0 * scale + shift }
                    for (i, arrangement) in [puzzle.witness, alternative].enumerated() {
                        let sum = i == 0 ? (count == 6 ? 9 : 17) : (count == 6 ? 12 : 23)
                        let transformed = sum * scale + (count / 3 + 1) * shift
                        var round = MagicTriangleRound(puzzle)
                        XCTAssertNil(round.check())
                        for (slot, n) in arrangement.enumerated() {
                            XCTAssertFalse(round.equalSides)
                            round.tapNumber(n)
                            round.tapSlot(slot)
                            XCTAssertEqual(round.cells[slot], n)
                        }
                        XCTAssertTrue(round.inTray.isEmpty)
                        XCTAssertTrue(round.equalSides)
                        XCTAssertEqual(round.totals, Array(repeating: transformed, count: 3))
                        XCTAssertNil(round.verdict)
                        XCTAssertNil(round.hint)
                        XCTAssertEqual(round.check(), true)
                        XCTAssertFalse(round.canUndo)
                        round.move(arrangement[0], to: nil)
                        round.undo()
                        round.reset()
                        XCTAssertTrue(round.full)
                        XCTAssertEqual(round.verdict, true)
                    }
                }
            }
            XCTAssertGreaterThan(trays.count, 8)
        }
    }

    func testSharedCornersContributeToTwoTotalsAndInnerNumbersToOne() {
        var random = Random()
        for level in [Level.big, .teen] {
            let puzzle = MagicTrianglePuzzle.deal(level, using: &random)[0]
            let span = puzzle.tray.count / 3
            var round = MagicTriangleRound(puzzle)
            for cell in round.cells.indices {
                round.move(5, to: cell)
                var totals = [0, 0, 0]
                totals[cell / span] = 5
                if cell.isMultiple(of: span) { totals[(cell / span + 2) % 3] = 5 }
                XCTAssertEqual(round.totals, totals)
                XCTAssertEqual(round.inTray.count, puzzle.tray.count - 1)
            }
        }
    }

    func testDragSwapReplacementReturnUndoAndResetConserveEveryNumber() {
        var random = Random()
        let puzzle = MagicTrianglePuzzle.deal(.big, using: &random)[0]
        var round = MagicTriangleRound(puzzle)
        round.move(100, to: 0)
        round.move(1, to: 6)
        round.move(1, to: nil)
        XCTAssertFalse(round.canUndo)
        round.move(1, to: 0)
        round.move(2, to: 1)
        round.tapSlot(0)
        round.tapSlot(1)
        XCTAssertEqual(round.cells[0], 2)
        XCTAssertEqual(round.cells[1], 1)
        round.move(3, to: 0)
        XCTAssertTrue(round.inTray.contains(2))
        XCTAssertFalse(round.inTray.contains(3))
        round.undo()
        XCTAssertEqual(round.cells[0], 2)
        round.tapNumber(2)
        round.tapNumber(2)
        XCTAssertNil(round.cells[0])
        XCTAssertTrue(round.inTray.contains(2))
        round.move(1, to: nil)
        XCTAssertEqual(round.inTray, puzzle.tray)
        round.undo()
        XCTAssertEqual(round.cells[1], 1)
        round.reset()
        XCTAssertFalse(round.canUndo)
        XCTAssertNil(round.selected)
        XCTAssertEqual(round.inTray, puzzle.tray)
    }

    func testConflictingFullBoardCanBeRevisedAndHintRespectsAlternateSolutions() throws {
        var random = Random()
        for level in [Level.big, .teen] {
            let puzzle = MagicTrianglePuzzle.deal(level, using: &random)[0]
            let alternate = level == .big ? [4, 2, 6, 1, 5, 3] : [7, 1, 6, 9, 2, 4, 8, 3, 5]
            var round = MagicTriangleRound(puzzle)
            for (i, n) in alternate.dropLast().enumerated() { round.move(n, to: i) }
            let hint = try XCTUnwrap(round.hint)
            XCTAssertFalse(hint.example)
            XCTAssertEqual(hint.number, alternate[alternate.count - 1])
            XCTAssertEqual(hint.slot, alternate.count - 1)
            round.move(hint.number, to: hint.slot)
            round.move(alternate[0], to: 1)
            XCTAssertFalse(round.equalSides)
            XCTAssertEqual(round.check(), false)
            XCTAssertTrue(round.full)
            let example = try XCTUnwrap(round.hint)
            XCTAssertTrue(example.example)
            XCTAssertEqual(example.number, puzzle.witness[example.slot])
            round.undo()
            XCTAssertNil(round.verdict)
            XCTAssertTrue(round.equalSides)
            XCTAssertEqual(round.check(), true)
        }
    }

    func testHintsCanFillAndCheckEveryLevel() throws {
        var random = Random()
        for level in [Level.big, .teen] {
            for puzzle in MagicTrianglePuzzle.deal(level, using: &random) {
                var round = MagicTriangleRound(puzzle)
                round.tapNumber(puzzle.tray[0])
                XCTAssertEqual(round.hint?.number, puzzle.tray[0])
                for _ in puzzle.tray {
                    let move = try XCTUnwrap(round.hint)
                    XCTAssertFalse(move.example)
                    XCTAssertNil(round.cells[move.slot])
                    XCTAssertTrue(round.inTray.contains(move.number))
                    round.move(move.number, to: move.slot)
                }
                XCTAssertTrue(round.full)
                XCTAssertEqual(round.check(), true)
            }
        }
    }

    func testPhysicalClockwiseLayoutAndDropTargetsFitPhoneAndTablet() {
        for size in [CGSize(width: 296, height: 407), CGSize(width: 364, height: 578),
                     CGSize(width: 670, height: 218), CGSize(width: 1024, height: 691)] {
            let area = CGRect(origin: .zero, size: size).insetBy(dx: -0.01, dy: -0.01)
            for count in [6, 9] {
                let layout = MagicTriangleLayout(size, count: count)
                XCTAssertTrue(area.contains(layout.controls))
                XCTAssertTrue(area.contains(layout.tray))
                XCTAssertTrue(area.contains(layout.board))
                XCTAssertFalse(layout.board.intersects(layout.tray))
                XCTAssertGreaterThan(layout.diameter, 34)
                XCTAssertGreaterThan(layout.piece, 34)
                XCTAssertLessThan(layout.positions[0].y, layout.positions[1].y)
                XCTAssertGreaterThan(layout.positions[count / 3].x, layout.positions[0].x)
                XCTAssertLessThan(layout.positions[2 * count / 3].x, layout.positions[0].x)
                for i in 0..<count {
                    XCTAssertEqual(layout.target(at: layout.positions[i]), i)
                    XCTAssertTrue(layout.tray.contains(layout.sockets[i]))
                    XCTAssertNil(layout.target(at: layout.sockets[i]))
                }
                for i in 0..<3 { XCTAssertTrue(layout.board.contains(layout.totals[i])) }
            }
        }
    }
}
