import SwiftUI
import XCTest
@testable import Ulpan

final class ToddlerAnswersTests: XCTestCase {
    @MainActor func testNameSideKeepsTheSameSpokenGateWithOrWithoutAPhoto() {
        let reader = BoardReader()
        let gates = VisualLibrary.shared.tour
        XCTAssertEqual(gates.count, 8)
        for gate in gates {
            XCTAssertNotNil(Art.load(gate.image))
            XCTAssertNotNil(reader.reading(gate.name))
            for level in [Level.baby, .little, .big] {
                let face = gate.nameFace(level: level, reader: reader)
                XCTAssertEqual(face.reading, gate.name)
                XCTAssertEqual(face.plain, level != .baby)
            }
        }
    }

    @MainActor func testEveryToddlerAnswerAndDistractorFitsTheCountableGrid() {
        for n in 1...8 {
            let rows = CountableNumber.rows(n)
            XCTAssertEqual(rows.reduce(0, +), n)
            XCTAssertLessThanOrEqual(rows.count, 2)
            XCTAssertTrue(rows.allSatisfy { (1...4).contains($0) })
            XCTAssertFalse(mathNumber(n).isEmpty)
        }
        for _ in 0..<20 {
            let numbers = MathLibrary.shared.countingBoards(.baby).flatMap { $0.map(\.amount) }
            XCTAssertTrue(numbers.allSatisfy { (1...8).contains($0) })
            for items in [true, false] {
                let choices = AdditionExercise.deal(.baby, items: items).flatMap(\.choices)
                XCTAssertTrue(choices.allSatisfy { (1...5).contains($0) })
            }
        }
    }
}
