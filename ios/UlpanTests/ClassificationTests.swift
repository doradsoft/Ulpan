import XCTest
@testable import Ulpan

final class ClassificationTests: XCTestCase {
    func testEveryOrganismHasDistinctArtAndNeverUsesTextInstead() {
        var byName: [String: String] = [:]
        for id in ["DOMAINS", "KINGDOMS", "PHYLA", "CLASSES"] {
            let book = Classification.load(id)
            XCTAssertEqual(book.groups.count, 3)
            for item in book.groups.flatMap(\.items) {
                guard let image = item.image else { return XCTFail(item.name) }
                XCTAssertEqual(byName[item.name, default: image], image)
                byName[item.name] = image
                XCTAssertNotNil(Art.load(image))
            }
            for card in book.deal(.teen).flatMap(\.items) {
                XCTAssertEqual(card.image, byName[card.name])
                XCTAssertNil(card.symbol)
            }
        }
        XCTAssertEqual(byName.count, 49)
        XCTAssertEqual(Set(byName.values).count, 49)
        let reduced = Classification.load("DOMAINS") { $0 != "organism_amoeba" }
        XCTAssertEqual(reduced.groups.flatMap(\.items).count, 11)
        XCTAssertFalse(reduced.groups.flatMap(\.items).contains { $0.name == "אמבה" })
    }

    func testValidDestinationsCoverageAndVariedExamples() {
        for id in ["HORMONES", "STATES", "MAGNETS", "DOMAINS", "KINGDOMS", "PHYLA", "CLASSES"] {
            let lesson = Classification.load(id)
            let expected = Set(lesson.groups.map(\.name))
            for level in [Level.little, .big, .teen] {
                var hands = Set<Set<String>>()
                for _ in 0..<20 {
                    let pages = lesson.deal(level)
                    XCTAssertEqual(pages.count, 3)
                    for page in pages {
                        let names = Set(page.items.map(\.name))
                        hands.insert(names)
                        XCTAssertEqual(page.items.count, names.count)
                        XCTAssertEqual(Set(page.targets), expected)
                        XCTAssertEqual(Set(page.items.map(\.destination)), expected)
                        if id == "MAGNETS" {
                            XCTAssertFalse(names.isDisjoint(with: ["ברזל", "ניקל", "קובלט"]))
                        }
                    }
                }
                XCTAssertGreaterThan(hands.count, 5)
            }
        }
    }
}
