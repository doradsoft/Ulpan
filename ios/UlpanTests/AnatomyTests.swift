import XCTest
@testable import Ulpan

final class AnatomyTests: XCTestCase {
    func testShuffledOrgansCoverAllStructuresAndShareThePlacementBoard() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        let diagrams = VisualLibrary.shared.anatomy
        XCTAssertEqual(Set(diagrams.keys), ["CIRCULATION", "DIGESTION", "NERVES", "RESPIRATION"])
        let sizes = [CGSize(width: 300, height: 380), CGSize(width: 420, height: 630),
                     CGSize(width: 735, height: 230), CGSize(width: 870, height: 800)]
        for (id, diagram) in diagrams {
            XCTAssertEqual(Set(diagram.organs.map(\.art)).count, 5)
            XCTAssertEqual(Set(diagram.organs.map(\.name)).count, 5)
            XCTAssertEqual(Set(diagram.organs.map(\.position)).count, 5)
            for name in [diagram.base] + diagram.organs.map(\.art) {
                XCTAssertNotNil(Bundle.main.url(forResource: name, withExtension: "webp"))
            }
            for level in [Level.little, .big, .teen] {
                let pages = PlacementPage.deal(id, level: level, day: day)
                XCTAssertEqual(pages.count, 3)
                XCTAssertEqual(Set(pages.map { Set($0.slots) }).count, 3)
                XCTAssertEqual(Set(pages.flatMap(\.slots)), Set(diagram.organs.indices))
                for page in pages {
                    XCTAssertEqual(page.kind, .anatomy)
                    XCTAssertEqual(page.slots.count, level.rawValue + 1)
                    XCTAssertEqual(Set(page.slots), Set(page.tray))
                    XCTAssertNotNil(Reading.lookup(page.question))
                    for size in sizes {
                        let frames = PlacementFrames(page, size: size)
                        let screen = CGRect(origin: .zero, size: size)
                        let slots = diagram.organs.map { $0.frame(in: frames.field) }
                        for (index, rect) in slots.enumerated() {
                            XCTAssertTrue(screen.contains(rect))
                            XCTAssertFalse(slots.dropFirst(index + 1).contains { rect.intersects($0) })
                        }
                        for i in page.tray {
                            XCTAssertEqual(page.name(i), diagram.organs[i].name)
                            XCTAssertNotNil(Reading.lookup(page.name(i)))
                            XCTAssertEqual(page.placeName(i), diagram.organs[i].position)
                            let pocket = try XCTUnwrap(frames.tray[i])
                            XCTAssertTrue(screen.contains(pocket))
                            XCTAssertFalse(frames.field.intersects(pocket))
                            let box = try XCTUnwrap(frames.destinations[i])
                            XCTAssertEqual(box, slots[i])
                            for dragged in page.tray {
                                XCTAssertEqual(frames.hit(CGPoint(x: box.midX, y: box.midY), for: dragged, on: page), i)
                            }
                        }
                    }
                }
            }
        }
    }
}
