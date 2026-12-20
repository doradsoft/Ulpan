import XCTest
@testable import Ulpan

final class AnatomyTests: XCTestCase {
    func testShuffledOrgansCoverAllStructuresAndShareThePlacementBoard() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        let cards = VisualLibrary.shared.anatomy
        XCTAssertEqual(cards.mapValues { $0.count }, [
            "CIRCULATION": 4, "DIGESTION": 2, "NERVES": 2, "RESPIRATION": 3, "SKELETON": 3
        ])
        let sizes = [CGSize(width: 300, height: 380), CGSize(width: 420, height: 630),
                     CGSize(width: 735, height: 230), CGSize(width: 870, height: 800)]
        for diagram in cards.values.flatMap({ $0 }) {
            XCTAssertEqual(Set(diagram.organs.map(\.art)).count, 5)
            XCTAssertEqual(Set(diagram.organs.map(\.name)).count, 5)
            XCTAssertEqual(Set(diagram.organs.map(\.position)).count, 5)
            for name in [diagram.base] + diagram.organs.map(\.art) {
                XCTAssertNotNil(Bundle.main.url(forResource: name, withExtension: "webp"))
            }
            for organ in diagram.organs { XCTAssertNotNil(Reading.lookup(organ.name), organ.name) }
        }
        for (id, diagrams) in cards {
            for level in [Level.little, .big, .teen] {
                let pages = PlacementPage.deal(id, level: level, day: day)
                XCTAssertEqual(pages.count, diagrams.count)
                XCTAssertEqual(Set(pages.compactMap { $0.anatomy?.base }).count, pages.count)
                XCTAssertEqual(Set(pages.compactMap { $0.anatomy?.base }), Set(diagrams.map(\.base)))
                for page in pages {
                    let diagram = try XCTUnwrap(page.anatomy)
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

    func testCircuitsAndAbdominalOrgans() throws {
        let diagrams = try XCTUnwrap(VisualLibrary.shared.anatomy["CIRCULATION"])
        let labels = Dictionary(uniqueKeysWithValues: diagrams.map { ($0.base, Set($0.organs.map(\.name))) })
        XCTAssertEqual(labels["anatomy_systemic"],
                       ["נימי הראש", "הווריד הנבוב העליון", "אבי העורקים", "הווריד הנבוב התחתון", "עורקי הרגליים"])
        XCTAssertEqual(labels["anatomy_pulmonary"],
                       ["נימי הריאה", "עורקי הריאה", "ורידי הריאה", "חדר ימני", "עלייה שמאלית"])
        XCTAssertEqual(labels["anatomy_abdominal_flow"],
                       ["לב", "כבד", "אבי העורקים הבטני", "כליה ימנית", "כליה שמאלית"])
    }
}
