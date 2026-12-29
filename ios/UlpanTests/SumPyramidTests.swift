import XCTest
@testable import Ulpan

final class SumPyramidTests: XCTestCase {
    private struct Random: RandomNumberGenerator {
        var seed: UInt64 = 159
        mutating func next() -> UInt64 {
            seed = seed &* 6364136223846793005 &+ 1442695040888963407
            return seed
        }
    }

    @MainActor func testPromptAndLevels() throws {
        let game = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "SUM_PYRAMID" })
        XCTAssertEqual(game.levels, [.little, .big, .teen])
        XCTAssertNotNil(Reading.lookup(SumPyramidRound.question))
    }

    func testEachTriangleRequiresExactlyTwoKnownBricks() {
        let triple = SumPyramid.Triangle(top: 0, left: 1, right: 2)
        XCTAssertNil(triple.deduction([]))
        XCTAssertNil(triple.deduction([0]))
        XCTAssertNil(triple.deduction([0, 1, 2]))
        XCTAssertEqual(triple.deduction([1, 2]), SumPyramid.Step(target: 0, a: 1, b: 2, subtract: false))
        XCTAssertEqual(triple.deduction([0, 1]), SumPyramid.Step(target: 2, a: 0, b: 1, subtract: true))
        XCTAssertEqual(triple.deduction([2, 0]), SumPyramid.Step(target: 1, a: 0, b: 2, subtract: true))
    }

    func testEveryMissingValueIsUniquelyRecoverableWithoutGuessing() throws {
        var random = Random()
        for (level, rows, maximum) in [(Level.little, 3, 4), (.big, 4, 9), (.teen, 5, 15)] {
            let base = rows * (rows - 1) / 2, count = base + rows
            var layouts = Set<Set<Int>>()
            var starts = Set<String>()
            for _ in 0..<36 {
                let boards = SumPyramid.deal(level, using: &random)
                XCTAssertEqual(boards.count, 4)
                XCTAssertEqual(Set(boards.map(\.signature)).count, 4)
                starts.insert(boards[0].signature)
                for puzzle in boards {
                    layouts.insert(puzzle.given)
                    XCTAssertEqual(puzzle.rows, rows)
                    XCTAssertEqual(puzzle.given.count, rows)
                    XCTAssertEqual(puzzle.values.count, count)
                    XCTAssertTrue(puzzle.values.suffix(rows).allSatisfy { (1...maximum).contains($0) })
                    for row in 0..<(rows - 1) {
                        for col in 0...row {
                            let cell = row * (row + 1) / 2 + col
                            let left = cell + row + 1
                            XCTAssertEqual(puzzle.values[cell], puzzle.values[left] + puzzle.values[left + 1])
                        }
                    }
                    if level == .little {
                        XCTAssertEqual(puzzle.given, Set(base..<count))
                    } else {
                        XCTAssertTrue((base..<count).contains { !puzzle.given.contains($0) })
                        XCTAssertTrue((1..<base).contains { !puzzle.given.contains($0) })
                    }
                    // Reconstruct the board using only the values visible to the player.
                    var visible = Dictionary(uniqueKeysWithValues: puzzle.given.map { ($0, puzzle.values[$0]) })
                    var round = SumPyramidRound(puzzle)
                    var subtracted = false
                    for index in rows..<count {
                        let move = try XCTUnwrap(round.hint)
                        XCTAssertFalse(round.complete)
                        XCTAssertEqual(round.selected, move.target)
                        XCTAssertNil(visible[move.target])
                        let a = try XCTUnwrap(visible[move.a])
                        let b = try XCTUnwrap(visible[move.b])
                        let value = move.subtract ? a - b : a + b
                        if move.subtract { subtracted = true }
                        XCTAssertEqual(puzzle.values[move.target], value)
                        visible[move.target] = value
                        XCTAssertFalse(round.entryCorrect)
                        type(value, into: &round)
                        XCTAssertTrue(round.entryCorrect)
                        XCTAssertFalse(round.known.contains(move.target))
                        XCTAssertEqual(round.check(), index == count - 1 ? .finished : .correct)
                        XCTAssertTrue(round.known.contains(move.target))
                    }
                    XCTAssertEqual(subtracted, level != .little)
                    XCTAssertTrue(round.complete)
                    XCTAssertNil(round.selected)
                    XCTAssertNil(round.hint)
                    XCTAssertEqual(visible.count, puzzle.values.count)
                }
            }
            XCTAssertGreaterThan(starts.count, 5)
            if level != .little { XCTAssertGreaterThan(layouts.count, 5) }
        }
    }

    func testDraftCorrectionLockingAndPreferredHint() {
        var random = Random()
        let puzzle = SumPyramid.deal(.little, using: &random)[0]
        var round = SumPyramidRound(puzzle)
        XCTAssertEqual(round.check(), .empty)
        round.select(0)
        XCTAssertEqual(round.selected, 0)
        XCTAssertNotEqual(round.hint?.target, 0)
        round.type(9)
        round.select(2)
        XCTAssertEqual(round.hint?.target, 2)
        XCTAssertEqual(round.hint?.a, 4)
        XCTAssertEqual(round.hint?.b, 5)
        round.type(9)
        round.type(9)
        round.type(9)
        round.type(9)
        XCTAssertEqual(round.display(2), "999")
        round.erase()
        XCTAssertEqual(round.display(2), "99")
        XCTAssertFalse(round.entryCorrect)
        XCTAssertEqual(round.check(), .wrong)
        XCTAssertTrue(round.errors.contains(2))
        XCTAssertFalse(round.known.contains(2))
        XCTAssertEqual(round.selected, 2)
        round.type(0)
        XCTAssertEqual(round.display(2), "0")
        XCTAssertFalse(round.errors.contains(2))
        type(puzzle.values[2], into: &round)
        XCTAssertTrue(round.entryCorrect)
        XCTAssertFalse(round.known.contains(2))
        XCTAssertEqual(round.check(), .correct)
        XCTAssertTrue(round.known.contains(2))
        round.select(2)
        round.select(4)
        round.select(-1)
        XCTAssertEqual(round.selected, 1)
        XCTAssertEqual(round.display(0), "9")
        type(puzzle.values[1], into: &round)
        XCTAssertEqual(round.check(), .correct)
        XCTAssertEqual(round.selected, 0)
        round.erase()
        type(puzzle.values[0], into: &round)
        XCTAssertEqual(round.check(), .finished)
        round.select(0)
        round.erase()
        round.type(5)
        XCTAssertEqual(round.check(), .empty)
        XCTAssertEqual(round.display(0), String(puzzle.values[0]))
    }

    func testPhoneAndLandscapeAllowRoomForThreeDigitNumbers() {
        for size in [CGSize(width: 296, height: 410), CGSize(width: 366, height: 579),
                     CGSize(width: 655, height: 213), CGSize(width: 1080, height: 700)] {
            for rows in 3...5 {
                let layout = SumPyramidLayout(size, rows: rows)
                XCTAssertGreaterThanOrEqual(layout.brick.width, 50)
                XCTAssertGreaterThanOrEqual(layout.brick.height, 33)
                XCTAssertGreaterThanOrEqual(layout.key.height, 35)
                let tower = layout.brick.width * CGFloat(rows) + 4 * CGFloat(rows - 1)
                let pad = layout.key.width * 3 + 12
                let width = layout.wide ? tower + pad + 12 : max(tower, pad)
                XCTAssertLessThanOrEqual(width, size.width + 0.01)
            }
        }
    }

    private func type(_ n: Int, into round: inout SumPyramidRound) {
        for digit in String(n) { round.type(digit.wholeNumberValue!) }
    }
}
