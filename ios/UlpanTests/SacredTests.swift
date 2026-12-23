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

            let expectedCount = level == .little ? 4 : level == .big ? 5 : 6
            let map = SanctityMapModel.deal(level)
            XCTAssertEqual(map.stations.count, expectedCount)
            XCTAssertEqual(Set(map.stations).count, expectedCount)
            for (i, station) in map.stations.enumerated() {
                XCTAssertEqual(Set(map.optionsByStation[i]).count, 4)
                XCTAssertTrue(map.optionsByStation[i].contains(station))
            }
            let tour = SanctityTourModel.deal(level)
            XCTAssertEqual(tour.steps.count, expectedCount)
            if level == .little {
                XCTAssertTrue(tour.steps.allSatisfy(\.inward))
            } else {
                XCTAssertTrue(tour.steps.contains { $0.inward } && tour.steps.contains { !$0.inward })
            }
            for (i, step) in tour.steps.enumerated() {
                XCTAssertTrue((0..<10).contains(step.answer))
                XCTAssertEqual(Set(tour.optionsByStep[i]).count, 4)
                XCTAssertTrue(tour.optionsByStep[i].contains(step.answer))
                XCTAssertFalse(tour.optionsByStep[i].contains(step.from))
            }
            let camps = lessons.deal("CAMPS", level)
            XCTAssertEqual(Set(camps.map(\.formation)), ["DESERT", "CITY"])
            let desert = camps.first { $0.formation == "DESERT" }!
            let city = camps.first { $0.formation == "CITY" }!
            XCTAssertEqual(city.names, ["מחנה ישראל", "מחנה לויה", "מחנה שכינה"])
            XCTAssertEqual(desert.place(2), "מחצר המשכן פנימה")
            XCTAssertEqual(city.place(2), "משער העזרה פנימה")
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
