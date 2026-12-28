import XCTest
@testable import Ulpan

final class ColorPathsTests: XCTestCase {
    private let book = ColorPathBook.shared

    private func replay(_ paths: [[Int]], on puzzle: ColorPathPuzzle, byTap: Bool) -> ColorPathDrawing {
        var drawing = ColorPathDrawing(puzzle)
        for path in paths {
            if byTap {
                for cell in path { XCTAssertTrue(drawing.tap(cell)) }
            } else {
                XCTAssertTrue(drawing.begin(path[0]))
                for cell in path.dropFirst() { XCTAssertTrue(drawing.trace(to: cell)) }
                drawing.release()
            }
            XCTAssertNil(drawing.active)
        }
        return drawing
    }

    func testCatalogDealAndColorIndependentMarkers() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "COLOR_PATHS" })
        XCTAssertEqual(card.levels, [.little, .big, .teen])
        XCTAssertNotNil(Reading.lookup(ColorPathRound.question))
        XCTAssertEqual(book.boards.count, 36)
        for level in card.levels {
            let n = level.rawValue + 3
            XCTAssertEqual(book.boards.filter { $0.size == n }.count, 12)
            let rounds = book.deal(level)
            XCTAssertEqual(rounds.count, 4)
            XCTAssertEqual(Set(rounds.map { $0.state.puzzle.signature }).count, 4)
            for round in rounds {
                XCTAssertEqual(round.state.puzzle.size, n)
                XCTAssertEqual(round.inks.count, n - 1)
                XCTAssertEqual(Set(round.inks.map(\.hex)).count, n - 1)
                XCTAssertEqual(Set(round.inks.map(\.symbol)).count, n - 1)
                XCTAssertTrue(round.state.lines.allSatisfy(\.isEmpty))
                XCTAssertEqual(round.state.puzzle.slots.compactMap { round.state.owner($0) }.count, 2 * (n - 1))
            }
        }
    }

    func testAllThirtySixPartitionsByTapAndReverseDrag() {
        for puzzle in book.boards {
            XCTAssertEqual(puzzle.paths.count, puzzle.size - 1)
            XCTAssertEqual(puzzle.paths.flatMap { $0 }.sorted(), Array(puzzle.slots))
            XCTAssertTrue(puzzle.accepts(puzzle.paths))
            let forward = replay(puzzle.paths, on: puzzle, byTap: true)
            let backward = replay(puzzle.paths.map { Array($0.reversed()) }, on: puzzle, byTap: false)
            for drawing in [forward, backward] {
                XCTAssertTrue(drawing.complete)
                XCTAssertTrue(drawing.gaps.isEmpty)
                XCTAssertEqual(drawing.connected, puzzle.paths.count)
                XCTAssertNil(drawing.hintPair)
            }
        }
    }

    func testAlternatePartitionWithDifferentLengthsEarnsFullCredit() throws {
        let puzzle = try XCTUnwrap(book.boards.first { $0.paths.first == [22, 21, 20, 15, 10] })
        let alternate = [
            [22, 17, 16, 21, 20, 15, 10], [5, 0, 1, 6, 11, 12],
            [7, 2, 3, 8, 13, 18, 23], [24, 19, 14, 9, 4],
        ]
        XCTAssertNotEqual(alternate.map(\.count), puzzle.paths.map(\.count))
        XCTAssertTrue(puzzle.accepts(alternate))
        XCTAssertTrue(replay(alternate, on: puzzle, byTap: true).complete)
        XCTAssertTrue(replay(alternate.reversed().map { Array($0.reversed()) }, on: puzzle, byTap: false).complete)
        var repeated = alternate
        repeated[0].insert(contentsOf: [16, 17], at: 2)
        XCTAssertFalse(puzzle.accepts(repeated))
        var crossed = alternate
        crossed[0] = [22, 17, 12, 11, 10]
        XCTAssertFalse(puzzle.accepts(crossed))
        var gap = alternate
        gap[0].remove(at: 1)
        XCTAssertFalse(puzzle.accepts(gap))
    }

    func testAllPairsJoinedStillAllowsEditingWhenHolesRemain() throws {
        let puzzle = try XCTUnwrap(book.boards.first { $0.paths.first == [18, 13, 12, 11, 10, 15, 20, 21] })
        let partial = [[18, 17, 22, 21], [16, 11, 12, 13, 14], [9, 4, 3, 2, 1], [0, 5, 6, 7, 8]]
        var draft = replay(partial, on: puzzle, byTap: true)
        XCTAssertFalse(draft.complete)
        XCTAssertEqual(draft.connected, 4)
        XCTAssertEqual(draft.gaps, [10, 15, 19, 20, 23, 24])
        XCTAssertEqual(draft.hintPair, 0)
        XCTAssertTrue(draft.tap(12))
        XCTAssertEqual(draft.lines[1], [16, 11, 12])
        XCTAssertEqual(draft.hintPair, 1)
        XCTAssertTrue(draft.gaps.isEmpty)
        XCTAssertTrue(draft.tap(14))
        XCTAssertEqual(draft.lines[1], [14])
    }

    func testFastStraightDragStopsAtDotAndBacktracksBeforeRelease() throws {
        let puzzle = try XCTUnwrap(book.boards.first { $0.paths.first == [0, 1, 2, 3, 7, 11] })
        var round = ColorPathRound(puzzle)
        var draft = round.state
        XCTAssertFalse(draft.begin(5))
        XCTAssertTrue(draft.begin(0))
        XCTAssertFalse(draft.tap(2))
        XCTAssertFalse(draft.trace(to: 5))
        XCTAssertTrue(draft.trace(to: 3))
        XCTAssertEqual(draft.lines[0], [0, 1, 2, 3])
        XCTAssertTrue(draft.trace(to: 15))
        XCTAssertEqual(draft.lines[0], [0, 1, 2, 3, 7, 11])
        XCTAssertTrue(draft.trace(to: 3))
        XCTAssertEqual(draft.lines[0], [0, 1, 2, 3])
        XCTAssertTrue(draft.trace(to: 11))
        round.commit(draft)
        XCTAssertNil(round.state.active)
        XCTAssertEqual(round.history.count, 1)

        var edit = round.state
        XCTAssertTrue(edit.begin(2))
        XCTAssertEqual(edit.lines[0], [0, 1, 2])
        XCTAssertTrue(edit.trace(to: 1))
        round.commit(edit)
        XCTAssertEqual(round.history.count, 2)
        round.undo()
        XCTAssertEqual(round.state.lines[0], puzzle.paths[0])
        round.reset()
        XCTAssertTrue(round.state.lines.allSatisfy(\.isEmpty))
        XCTAssertTrue(round.history.isEmpty)
    }

    func testNeverCrossesAnotherPipeItselfOrTheSideOfTheBoard() throws {
        let puzzle = try XCTUnwrap(book.boards.first { $0.paths.first == [0, 1, 2, 3, 7, 11] })
        var drawing = ColorPathDrawing(puzzle)
        XCTAssertFalse(puzzle.adjacent(3, 4))
        XCTAssertFalse(puzzle.adjacent(1, 6))
        XCTAssertTrue(drawing.begin(0))
        XCTAssertFalse(drawing.trace(to: -1))
        XCTAssertTrue(drawing.trace(to: 2))
        XCTAssertTrue(drawing.trace(to: 6))
        XCTAssertTrue(drawing.trace(to: 5))
        XCTAssertFalse(drawing.trace(to: 1))
        XCTAssertFalse(drawing.trace(to: 9))
        XCTAssertEqual(drawing.lines[0], [0, 1, 2, 6, 5])
        XCTAssertTrue(drawing.begin(8))
        XCTAssertTrue(drawing.trace(to: 0))
        XCTAssertEqual(drawing.lines[1], [8, 4])
        XCTAssertFalse(drawing.trace(to: 7))
        XCTAssertFalse(drawing.trace(to: 16))
        XCTAssertEqual(drawing.lines[1], [8, 4])
    }

    func testPhysicalFingerCoordinatesRoundTripOnEveryBoardSize() {
        for n in 4...6 {
            for edge in [CGFloat(146), 312, 519.5] {
                let grid = ColorPathGrid(size: n, edge: edge)
                for i in 0..<(n * n) {
                    XCTAssertEqual(grid.hit(grid.center(i)), i)
                }
                XCTAssertEqual(grid.hit(.zero), 0)
                XCTAssertEqual(grid.hit(CGPoint(x: edge - 0.1, y: 0)), n - 1)
                XCTAssertNil(grid.hit(CGPoint(x: edge, y: 0)))
                XCTAssertNil(grid.hit(CGPoint(x: -0.1, y: 0)))
            }
        }
    }
}
