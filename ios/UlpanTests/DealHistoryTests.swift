import XCTest
@testable import Ulpan

final class DealHistoryTests: XCTestCase {
    @MainActor func testNewFirstExerciseBeatsChangedTailAndLayout() {
        DealHistory.clear()
        defer { DealHistory.clear() }
        var draws = [["A1", "B1"], ["A2", "C1"], ["D1", "C1"]]
        func next() -> [String] {
            DealHistory.dealRounds(key: "ELEMENTS:2", signature: { String($0.prefix(1)) }, detail: { $0 }) {
                draws.removeFirst()
            }
        }
        XCTAssertEqual(next(), ["A1", "B1"])
        XCTAssertEqual(next(), ["D1", "C1"])
        XCTAssertTrue(draws.isEmpty)
    }

    @MainActor func testForcedOpeningStillPrefersAnotherDealWithinTheBudget() {
        DealHistory.clear()
        defer { DealHistory.clear() }
        var draws = [["A", "B"], ["A", "B"], ["A", "C"], ["A", "B"]]
        func next() -> [String] {
            DealHistory.dealRounds(key: "TYPING:1", attempts: 3, signature: { $0 }) { draws.removeFirst() }
        }
        XCTAssertEqual(next(), ["A", "B"])
        XCTAssertEqual(next(), ["A", "C"])
        XCTAssertTrue(draws.isEmpty)
    }

    @MainActor func testOneItemAndLevelSpecificHistoryAreBounded() {
        DealHistory.clear()
        defer { DealHistory.clear() }
        var calls = 0
        func draw(_ key: String, attempts: Int) -> [String] {
            DealHistory.dealRounds(key: key, attempts: attempts, signature: { $0 }) {
                calls += 1
                return ["A"]
            }
        }
        XCTAssertEqual(draw("TYPING:1", attempts: 3), ["A"])
        XCTAssertEqual(draw("TYPING:2", attempts: 3), ["A"])
        XCTAssertEqual(draw("TRACE:1", attempts: 3), ["A"])
        XCTAssertEqual(calls, 3)
        XCTAssertEqual(draw("TYPING:1", attempts: 3), ["A"])
        XCTAssertEqual(calls, 6)
        XCTAssertEqual(draw("TYPING:1", attempts: 0), ["A"])
        XCTAssertEqual(calls, 7)
    }
}
