import XCTest
@testable import Ulpan

final class PatternPuzzleTests: XCTestCase {
    private struct Seeded: RandomNumberGenerator {
        var seed: UInt64
        mutating func next() -> UInt64 {
            seed = seed &* 6364136223846793005 &+ 1442695040888963407
            return seed
        }
    }

    func testAllDealsHaveDifferentLayoutsUniqueAnswersAndBundledTiles() throws {
        let ids = ["ODD_ONE", "MOTION_PATTERNS", "VISUAL_MATRIX", "SHAPE_ANALOGY", "PATTERN_PATCH", "PAPER_FOLDING"]
        for id in ids {
            let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == id })
            var tiles = Set<Int>()
            for level in lesson.levels {
                let deck = PatternDeck(id, level)
                XCTAssertNotNil(Reading.lookup(deck.question), deck.question)
                var starts = Set<[Int]>()
                var positions = Set<Int>()
                let count = level == .little && id != "ODD_ONE" ? 3 : 4
                for seed in 0..<32 {
                    var random = Seeded(seed: UInt64(seed))
                    var repeatRandom = random
                    let deal = deck.deal(using: &random)
                    XCTAssertEqual(deal, deck.deal(using: &repeatRandom))
                    XCTAssertEqual(deal.count, 5)
                    XCTAssertEqual(Set(deal.map(\.layout)).count, 5)
                    if id == "ODD_ONE" { XCTAssertEqual(Set(deal.map(\.family)).count, 5) }
                    starts.insert(deal[0].layout)
                    for p in deal {
                        XCTAssertEqual(p.choices.count, count)
                        XCTAssertEqual(Set(p.choices).count, count)
                        XCTAssertNil(p.matches(-1))
                        XCTAssertNil(p.matches(count))
                        let winners = p.choices.indices.filter { p.matches($0) == true }
                        XCTAssertEqual(winners.count, 1)
                        positions.formUnion(winners)
                        XCTAssertFalse(p.source.isEmpty || p.clue.isEmpty)
                        if p.odd { XCTAssertEqual(id, "ODD_ONE") }
                        else { XCTAssertEqual(p.cells.count, p.rows * p.columns) }
                        if id == "PAPER_FOLDING" {
                            XCTAssertEqual(p.columns, level.rawValue + 2)
                            XCTAssertEqual(p.hole, p.cells.count - 1)
                        }
                        tiles.formUnion(p.cells + p.choices)
                    }
                }
                XCTAssertGreaterThanOrEqual(starts.count, 6)
                XCTAssertEqual(positions.count, count)
            }
            for (page, cells) in Dictionary(grouping: tiles, by: { $0 / 64 }) {
                let name = "pattern_" + id.lowercased() + "_\(page)"
                let image = try XCTUnwrap(Art.load(name)?.cgImage, name)
                let unit = image.width / 8
                for tile in cells {
                    XCTAssertLessThanOrEqual((tile % 64 / 8 + 1) * unit, image.height)
                }
            }
        }
    }
}
