import UIKit
import XCTest
@testable import Ulpan

final class SacredTests: XCTestCase {
    let lessons = SacredLessons.shared

    func testRanksIncludeAllTenAndCampsMoveFromDesertToJerusalem() {
        XCTAssertEqual(lessons.degrees, ["עיירות מוקפות חומה", "ירושלים", "הר הבית", "החיל", "עזרת נשים",
                                         "עזרת ישראל", "עזרת כהנים", "בין האולם ולמזבח", "ההיכל", "קודש הקודשים"])
        for level in [Level.little, .big, .teen] {
            let ranks = lessons.deal("SANCTITY", level)
            XCTAssertEqual(ranks.count, 1)
            let merged = ranks[0]
            XCTAssertEqual(merged.ranks, Array(0..<10))
            XCTAssertEqual(merged.names, lessons.degrees)
            XCTAssertEqual(merged.clue(0).isEmpty, level != .little)

            let camps = lessons.deal("CAMPS", level)
            XCTAssertEqual(Set(camps.map(\.formation)), ["DESERT", "CITY"])
            let desert = camps.first { $0.formation == "DESERT" }!
            let city = camps.first { $0.formation == "CITY" }!
            XCTAssertEqual(city.names, ["מחנה ישראל", "מחנה לויה", "מחנה שכינה"])
            XCTAssertEqual(desert.place(2), "מחצר המשכן פנימה")
            XCTAssertEqual(city.place(2), "משער העזרה פנימה")
        }
    }

    @MainActor func testEachDegreeHasItsModelViewsAndSource() throws {
        XCTAssertEqual(lessons.mount.map(\.id), ["town", "jerusalem", "mount", "chel", "women",
                                                 "israel", "priests", "laver", "hall", "stone"])
        for place in lessons.mount {
            XCTAssertFalse(place.clue.isEmpty || place.source.isEmpty)
            XCTAssertTrue(place.x > 0 && place.x < 1 && place.y > 0 && place.y < 1)
            for stem in [place.scene, place.walk, place.plan] {
                let size = try XCTUnwrap(Art.load(stem), stem).size
                XCTAssertEqual(size.width * 9, size.height * 16, stem)
            }
        }
    }

    func testTourRetryRevisitAndWrapToUnansweredStations() throws {
        for level in [Level.little, .big, .teen] {
            var tour = SanctityVisit(.tour, level: level)
            XCTAssertEqual(lessons.degrees[tour.target], "הר הבית")
            let first = tour.options[tour.position]
            let miss = try XCTUnwrap(first.first { $0 != tour.target })
            XCTAssertEqual(tour.select(miss), false)
            XCTAssertEqual(tour.wrong, miss)
            XCTAssertNil(tour.next)
            XCTAssertTrue(tour.solved.isEmpty)
            tour.jump(to: 4)
            XCTAssertNil(tour.wrong)
            XCTAssertEqual(tour.select(4), true)
            tour.jump(to: 2)
            XCTAssertEqual(tour.options[tour.position], first)
            XCTAssertEqual(tour.select(2), true)
            tour.jump(to: 4)
            XCTAssertNil(tour.select(4))
            XCTAssertEqual(tour.solved.count, 2)
            tour.jump(to: 2)
            for expected in [3, 5, 6, 7, 8, 9, 0, 1] {
                let next = try XCTUnwrap(tour.next)
                tour.jump(to: next)
                XCTAssertEqual(tour.target, expected)
                XCTAssertEqual(Set(tour.options[next]).count, 2 * level.rawValue)
                XCTAssertEqual(tour.select(expected), true)
            }
            XCTAssertNil(tour.next)
            XCTAssertTrue(tour.complete)
        }
    }

    func testMapSamplesAllThreeRegionsAndAdvancesOnlyOnCorrectIdentification() throws {
        for level in [Level.little, .big, .teen] {
            var map = SanctityVisit(.map, level: level)
            let count = level == .little ? 4 : level == .big ? 5 : 6
            XCTAssertEqual(map.stations.count, count)
            XCTAssertEqual(Set(map.stations).count, count)
            for region in [0...2, 3...6, 7...9] {
                XCTAssertTrue(map.stations.contains(where: region.contains))
            }
            for (i, station) in map.stations.enumerated() {
                XCTAssertEqual(Set(map.options[i]).count, 4)
                let other = try XCTUnwrap(map.options[i].first { $0 != station })
                XCTAssertEqual(map.select(other), false)
                XCTAssertNil(map.next)
                XCTAssertEqual(map.target, station)
                XCTAssertEqual(map.select(station), true)
                if let next = map.next { map.jump(to: next) }
            }
            XCTAssertTrue(map.complete)
            XCTAssertNil(map.next)
        }
    }

    func testBannersAndSeparateTravelInterpretations() {
        XCTAssertEqual(lessons.banners.map { $0.joined(separator: " ") },
                       ["יהודה יששכר זבולון", "ראובן שמעון גד", "אפרים מנשה בנימין", "דן אשר נפתלי"])
        for level in [Level.little, .big, .teen] {
            let rounds = lessons.deal("TRIBES", level)
            let n = level.rawValue
            XCTAssertEqual(rounds.count, 3 * n)
            for formation in ["REST", "BOX", "COLUMN"] {
                let group = rounds.filter { $0.formation == formation }
                XCTAssertEqual(group.count, n)
                for j in 0...3 {
                    let labels = Set(group.map { $0.names[j] })
                    XCTAssertEqual(labels.count, n)
                    XCTAssertTrue(labels.isSubset(of: Set(lessons.banners[j])))
                }
            }
            let box = rounds.first { $0.formation == "BOX" }!
            let column = rounds.first { $0.formation == "COLUMN" }!
            XCTAssertEqual(box.place(0), "מזרח")
            XCTAssertEqual(column.place(3), "רביעי")
            XCTAssertTrue(box.text.title.contains("כתיבה"))
            XCTAssertTrue(column.text.title.contains("כקורה"))
        }
    }

    func testNarrowAndWidePositionsStayDistinct() {
        for id in ["SANCTITY", "CAMPS", "TRIBES"] {
            for page in lessons.deal(id, .little) {
                for size in [CGSize(width: 290, height: 270), CGSize(width: 800, height: 280), CGSize(width: 620, height: 700)] {
                    let frames = SacredFrames(page, size)
                    let cells = frames.slots + frames.cards
                    for cell in cells {
                        XCTAssertTrue(CGRect(origin: .zero, size: size).insetBy(dx: -0.01, dy: -0.01).contains(cell))
                        XCTAssertEqual(cells.filter { $0.intersects(cell) }.count, 1)
                    }
                    for (index, slot) in frames.slots.enumerated() {
                        let p = CGPoint(x: slot.midX, y: slot.midY)
                        XCTAssertEqual(frames.hit(p, piece: 0), index)
                    }
                }
            }
        }
    }
}
