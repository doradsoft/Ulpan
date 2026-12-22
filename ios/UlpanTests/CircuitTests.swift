import XCTest
@testable import Ulpan

final class CircuitTests: XCTestCase {
    func testShuffledBoardsHaveReadingsAndAStarterLeadForBeginners() {
        for level in [Level.little, .big, .teen] {
            let boards = Circuit.deal(level)
            XCTAssertEqual(Set(boards).count, 4)
            XCTAssertEqual(boards.filter(\.positiveLeft).count, 2)
            XCTAssertEqual(boards.filter(\.vertical).count, 2)
            for (i, board) in boards.enumerated() {
                XCTAssertEqual(board.parts.filter { $0 == .cell }.count, 1)
                XCTAssertEqual(board.parts.filter { $0 == .bulb }.count, level == .teen ? 2 : 1)
                XCTAssertEqual(board.hasSwitch, level != .little)
                XCTAssertEqual(!board.start.leads.isEmpty, level == .little && i < 2)
                XCTAssertEqual(Set(board.wireColors).count, 4)
                XCTAssertFalse(board.lit(board.start))
                XCTAssertEqual(Set(board.terminals.map(board.name)).count, board.terminals.count)
                XCTAssertNotNil(Reading.lookup(board.question))
                for part in board.parts { XCTAssertNotNil(Reading.lookup(part.rawValue)) }
            }
        }
        for art in ["circuit_cell", "circuit_open", "circuit_closed", "circuit_lamp", "circuit_lit", "logo_circuit"] {
            XCTAssertNotNil(Bundle.main.url(forResource: art, withExtension: "webp"))
        }
    }

    func testSwitchAndUnplugAndIncompleteLoops() throws {
        let board = Circuit.deal(.big)[0]
        let one = try XCTUnwrap(board.connect(board.start, 0, 2))
        XCTAssertNil(board.connect(one, 1, 3))
        XCTAssertNil(board.connect(one, 0, 4))
        XCTAssertNil(board.connect(one, 4, 5))
        XCTAssertEqual(one.unplug(2), board.start)
        let two = try XCTUnwrap(board.connect(one, 1, 5))
        var closed = try XCTUnwrap(board.connect(two, 3, 4))
        XCTAssertFalse(board.lit(closed))
        XCTAssertEqual(closed.unplug(3), two)
        closed.closed = true
        XCTAssertTrue(board.lit(closed))
        XCTAssertNil(board.suggest(closed, selected: nil))
    }

    func testEverySeriesOrderAllowsHintsAndCompletes() throws {
        for level in [Level.little, .big, .teen] {
            let board = Circuit.deal(level)[0]
            func visit(_ state: Wiring) throws -> Int {
                let free = board.terminals.filter { state.at($0) == nil }
                guard let first = free.first else {
                    XCTAssertTrue(board.lit(state))
                    return 1
                }
                XCTAssertFalse(board.lit(state))
                for pin in free {
                    let hint = try XCTUnwrap(board.suggest(state, selected: pin))
                    XCTAssertEqual(hint.a, pin)
                    XCTAssertNotNil(board.connect(state, hint.a, hint.b))
                }
                var count = 0
                for pin in free {
                    if let next = board.connect(state, first, pin) { count += try visit(next) }
                }
                return count
            }
            XCTAssertEqual(try visit(Wiring(closed: true)), [0, 2, 8, 48][level.rawValue])
        }
    }
}
