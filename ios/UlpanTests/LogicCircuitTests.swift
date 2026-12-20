import XCTest
@testable import Ulpan

final class LogicCircuitTests: XCTestCase {
    func testTruthTablesAndNarration() {
        let tables: [LogicGate: String] = [
            .NOT: "10", .AND: "0001", .OR: "0111", .XOR: "0110", .NAND: "1110", .NOR: "1000"
        ]
        XCTAssertEqual(Set(tables.keys), Set(LogicGate.allCases))
        for (gate, expected) in tables {
            let circuit = LogicCircuit(first: gate, second: nil)
            XCTAssertEqual(circuit.states.map { circuit.lamps($0)[0] ? "1" : "0" }.joined(), expected)
            XCTAssertNotNil(Reading.lookup(gate.rule))
            XCTAssertNotNil(Bundle.main.url(forResource: gate.art, withExtension: "webp"))
        }
    }

    func testEveryCircuitHasReachableGoalsAndHintsThatLeadToThem() throws {
        let binary = LogicGate.allCases.filter { $0 != .NOT }
        let simple = LogicGate.allCases.map { LogicCircuit(first: $0, second: nil) }
        let cascades = binary.flatMap { first in
            binary.filter { $0 != first }.map { LogicCircuit(first: first, second: $0) }
        }
        for circuit in simple + cascades {
            let puzzles = circuit.exercises()
            XCTAssertGreaterThan(puzzles.count, 1)
            for puzzle in puzzles {
                XCTAssertNotNil(Reading.lookup(puzzle.prompt))
                XCTAssertGreaterThanOrEqual(puzzle.distance(puzzle.start), circuit.gates.count)
                if let second = circuit.second {
                    XCTAssertNotEqual(second.output(puzzle.target[0], false), second.output(puzzle.target[0], true))
                }
                for bits in circuit.states {
                    let lamps = circuit.lamps(bits)
                    if let second = circuit.second {
                        XCTAssertEqual(lamps[1], second.output(lamps[0], bits & 4 != 0))
                    }
                    if lamps == puzzle.target {
                        XCTAssertTrue(puzzle.solved(bits))
                        XCTAssertNil(puzzle.hint(bits))
                    } else {
                        XCTAssertFalse(puzzle.solved(bits))
                        let toggle = try XCTUnwrap(puzzle.hint(bits))
                        XCTAssertTrue((0..<circuit.switches).contains(toggle))
                        XCTAssertEqual(puzzle.distance(bits ^ (1 << toggle)), puzzle.distance(bits) - 1)
                    }
                }
            }
        }
    }

    func testEveryGateAppearsExactlyOnceInEachPosition() {
        let simple = LogicExercise.deal(.big)
        XCTAssertEqual(simple.count, 6)
        XCTAssertEqual(Set(simple.map(\.circuit.first)), Set(LogicGate.allCases))
        XCTAssertTrue(simple.allSatisfy { $0.circuit.second == nil })
        let binary = Set(LogicGate.allCases.filter { $0 != .NOT })
        let cascade = LogicExercise.deal(.teen)
        XCTAssertEqual(cascade.count, 5)
        XCTAssertEqual(Set(cascade.map(\.circuit.first)), binary)
        XCTAssertEqual(Set(cascade.compactMap(\.circuit.second)), binary)
        XCTAssertTrue(cascade.allSatisfy { $0.circuit.first != $0.circuit.second })
    }
}
