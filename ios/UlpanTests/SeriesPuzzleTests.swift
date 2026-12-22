import XCTest
@testable import Ulpan

final class SeriesPuzzleTests: XCTestCase {
    func testPatternsHaveVisibleEvidenceForTheNextSymbolAndAllArtIsBundled() {
        for (image, name) in SeriesPuzzle.pieces {
            XCTAssertNotNil(Art.load(image), image)
            XCTAssertNotNil(Reading.lookup(name), name)
        }
        for level in Level.allCases {
            var endings = Set<Int>()
            for _ in 0..<40 {
                let puzzles = SeriesPuzzle.deal("SYMBOL_SERIES", level)
                XCTAssertEqual(Set(puzzles.map(\.terms)).count, 5)
                for p in puzzles {
                    check(p, level)
                    let visible = p.terms.dropLast()
                    XCTAssertEqual(p.period, level.rawValue + 2)
                    XCTAssertGreaterThanOrEqual(visible.count, 2 * p.period)
                    let shortest = (1...p.period).first { size in
                        visible.indices.allSatisfy { visible[$0] == visible[$0 % size] }
                    }
                    XCTAssertEqual(shortest, p.period)
                    endings.insert(visible.count % p.period)
                    XCTAssertEqual(visible[visible.count % p.period], p.answer)
                    let highlighted = p.terms.indices.filter { p.clue(at: $0) }
                    XCTAssertEqual(highlighted, [visible.count - 2 * p.period, visible.count - p.period])
                    XCTAssertTrue(highlighted.allSatisfy { visible[$0] == p.answer })
                }
            }
            XCTAssertEqual(endings.count, level.rawValue + 2)
        }
    }

    func testProgressionsMaintainConstantDifferenceAndBothDirectionsAtHigherLevels() {
        for level in [Level.little, .big, .teen] {
            for _ in 0..<40 {
                let puzzles = SeriesPuzzle.deal("ARITHMETIC_SERIES", level)
                if level == .little {
                    XCTAssertEqual(Set(puzzles.map(\.difference)), Set([1, 2]))
                    XCTAssertEqual(Set(puzzles.map(\.answer)).count, 5)
                } else {
                    XCTAssertEqual(Set(puzzles.map { abs($0.difference) }).count, 5)
                    XCTAssertTrue((2...3).contains(puzzles.filter { $0.difference < 0 }.count))
                }
                for p in puzzles {
                    check(p, level)
                    XCTAssertTrue((level == .little ? 5...5 : 5...6).contains(p.terms.count))
                    XCTAssertNotEqual(p.difference, 0)
                    for (x, y) in zip(p.terms, p.terms.dropFirst()) {
                        XCTAssertEqual(y - x, p.difference)
                    }
                    let shown = p.terms.enumerated().filter { $0.offset != p.hole }.map(\.element)
                    XCTAssertTrue(Set(p.choices).isDisjoint(with: shown))
                    switch level {
                    case .little:
                        XCTAssertTrue((1...2).contains(p.difference))
                        XCTAssertTrue((p.terms + p.choices).allSatisfy { (1...10).contains($0) })
                    case .big:
                        XCTAssertTrue((2...10).contains(abs(p.difference)))
                        XCTAssertTrue(p.terms.allSatisfy { (1...99).contains($0) })
                    case .teen:
                        XCTAssertTrue((4...18).contains(abs(p.difference)))
                        XCTAssertTrue(p.terms.allSatisfy { (-99...99).contains($0) })
                        XCTAssertTrue(p.terms.contains { $0 < 0 })
                    case .baby:
                        XCTFail("Arithmetic series start at LITTLE")
                    }
                }
            }
        }
    }

    private func check(_ p: SeriesPuzzle, _ level: Level) {
        XCTAssertNotNil(Reading.lookup(p.question))
        XCTAssertEqual(p.choices.count, min(4, level.rawValue + 2))
        XCTAssertEqual(Set(p.choices).count, p.choices.count)
        XCTAssertEqual(p.choices.indices.filter { p.matches($0) == true }.count, 1)
        XCTAssertEqual(p.answer, p.terms[p.hole])
        XCTAssertNil(p.matches(-1))
        XCTAssertNil(p.matches(p.choices.count))
        for value in p.terms + p.choices {
            let reading = p.reading(value)
            XCTAssertTrue(reading.ipa.contains("ˈ"))
            XCTAssertEqual(reading.spans.count, reading.sounds.count)
            XCTAssertEqual(reading.text.hasPrefix("מינוס "), value < 0)
        }
    }
}
