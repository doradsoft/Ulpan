import XCTest
@testable import Ulpan

/// Check the task a player must solve independently of the existing solvability tests.
final class DifficultyProgressionTests: XCTestCase {
    func testClocksAddFiveMinuteStepsThenConversionAndMoreDarkDigits() {
        for (level, dark) in [(Level.little, 2), (.big, 3), (.teen, 4)] {
            for _ in 0..<8 {
                var settings = [ClockSetting]()
                var repairs = [Int]()
                for step in DigitalStep.deal(level: level) {
                    switch step {
                    case .setting(let round): settings.append(round)
                    case .fixing(let round): repairs.append(round.dead.count)
                    }
                }
                XCTAssertEqual(Set(settings.map(\.step)), [level == .little ? 30 : 5])
                XCTAssertEqual(settings.filter { $0.sign }.count, level == .teen ? 1 : 0)
                XCTAssertEqual(settings.contains { $0.target.full }, level == .teen)
                XCTAssertTrue(settings.allSatisfy { $0.target.minutes % $0.step == 0 })
                XCTAssertEqual(repairs.max(), dark)
            }
        }
    }

    func testBothDurationGamesAddReverseProblemsThenTwoLegs() {
        for (level, step) in [(Level.little, 30), (.big, 15), (.teen, 5)] {
            for _ in 0..<8 {
                let trips = Journey.deal(level: level)
                let dials = Journey.dealDial(level: level)
                for rounds in [trips, dials] {
                    XCTAssertEqual(Set(rounds.map(\.step)), [step])
                    XCTAssertEqual(rounds.contains { $0.missing == .start }, level != .little)
                    XCTAssertEqual(rounds.contains { $0.lengths.count == 2 }, level == .teen)
                }
                XCTAssertEqual(trips.contains { $0.start < 1440 && $0.end >= 1440 }, level == .teen)
                if level == .teen {
                    XCTAssertTrue(dials.contains { $0.missing == .length && $0.total > 60 })
                }
            }
        }
    }

    func testBoardGamesChangeTheTacticalGoalAndTheBoard() {
        for level in [Level.little, .big, .teen] {
            let chess = BoardPlay.chess(level: level).map(\.aim)
            let checkers = BoardPlay.checkers(level: level)
            let puzzles = checkers.filter { $0.aim == .feast }
            let captures = puzzles.map { $0.now.cells.filter { piece in piece < 0 }.count }.sorted()
            let sizes = SudokuTask.deal(level: level).map(\.grid.size)
            switch level {
            case .little:
                XCTAssertEqual(chess, [.stars, .stars, .race])
                XCTAssertEqual(captures, [1, 2])
                XCTAssertEqual(sizes, [4, 4, 4])
            case .big:
                XCTAssertEqual(chess, [.mateInOne, .mateInOne, .game])
                XCTAssertEqual(captures, [2, 3])
                XCTAssertEqual(sizes, [4, 6])
            case .teen:
                XCTAssertEqual(chess, [.mateInTwo, .mateInTwo, .game])
                XCTAssertEqual(captures, [4, 5])
                XCTAssertEqual(sizes, [6, 9])
            default: XCTFail("Unexpected level")
            }
            XCTAssertEqual(checkers.filter { $0.aim == .game }.map(\.now.side), [level == .little ? 6 : 8])
        }
    }

    func testMagicSquaresRequireInferringTheSumThenUsingSignedAndTypedNumbers() {
        for _ in 0..<8 {
            let little = SquareBoard.deal(level: .little)
            let big = SquareBoard.deal(level: .big)
            let advanced = SquareBoard.deal(level: .teen)
            XCTAssertTrue(little.allSatisfy { $0.told && (2...3).contains($0.blanks.count) })
            XCTAssertTrue(big.allSatisfy { !$0.told && (4...5).contains($0.blanks.count) })
            XCTAssertTrue(advanced.contains { $0.size == 4 })
            XCTAssertTrue(advanced.contains { $0.magic == 0 && $0.solution.contains { n in n < 0 } })
            XCTAssertTrue(advanced.contains { $0.tray.isEmpty })
        }
    }

    func testShoppingAddsSurplusFoodAndTwoIndependentReceiptErrors() {
        for level in [Level.big, .teen] {
            for _ in 0..<8 {
                var surplus = [Int]()
                var errors = [Int]()
                for task in ShoppingTask.deal(level: level) {
                    switch task {
                    case .meals(let meals): surplus.append(meals.foods.count - meals.plan.count)
                    case .receipt(let receipt): errors.append(receipt.mistakes)
                    case .shop: break
                    }
                }
                XCTAssertEqual(surplus, [level == .teen ? 1 : 0])
                XCTAssertEqual(errors, [level == .teen ? 2 : 1])
            }
        }
    }
}
