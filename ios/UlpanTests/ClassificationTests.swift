import XCTest
@testable import Ulpan

final class ClassificationTests: XCTestCase {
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
