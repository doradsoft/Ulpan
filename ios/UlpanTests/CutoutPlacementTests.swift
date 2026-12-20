import XCTest
@testable import Ulpan

final class CutoutPlacementTests: XCTestCase {
    func testMovingArtworkUsesDestinationSizeAndDoesNotMoveTheTray() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        for id in ["RESPIRATION", "DIGESTION", "NERVES", "CIRCULATION", "SKELETON", "ANIMAL_SILHOUETTES", "COMPASS"] {
            for page in PlacementPage.deal(id, level: .big, day: day) {
                XCTAssertEqual(page.hasCutouts, id != "COMPASS")
                guard page.hasCutouts else { continue }
                for size in [CGSize(width: 300, height: 510), CGSize(width: 790, height: 350)] {
                    let layout = PlacementFrames(page, size: size)
                    for i in page.tray {
                        let tray = try XCTUnwrap(layout.tray[i])
                        let target = try XCTUnwrap(layout.destinations[i])
                        let pointer = CGPoint(x: 90, y: 140)
                        let moving = layout.cutoutFrame(i, at: pointer)
                        XCTAssertEqual(moving.size, target.size)
                        XCTAssertEqual(moving.midX, pointer.x, accuracy: 0.001)
                        XCTAssertEqual(moving.midY, pointer.y, accuracy: 0.001)
                        XCTAssertEqual(tray, layout.tray[i])
                    }
                }
            }
        }
    }
}
