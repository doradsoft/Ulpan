import XCTest
@testable import Ulpan

final class SacredTests: XCTestCase {
    let lessons = SacredLessons.shared

    func testRanksIncludeAllTenAndCampsMoveFromDesertToJerusalem() {
        XCTAssertEqual(lessons.degrees, ["עיירות מוקפות חומה", "ירושלים", "הר הבית", "החיל", "עזרת נשים",
                                         "עזרת ישראל", "עזרת כהנים", "בין האולם ולמזבח", "ההיכל", "קודש הקודשים"])
        for level in [Level.little, .big, .teen] {
            let ranks = lessons.deal("SANCTITY", level)
            XCTAssertEqual(ranks.count, 4)
            XCTAssertEqual(Set(ranks.flatMap(\.names)), Set(lessons.degrees))
            for r in ranks {
                XCTAssertEqual(r.names, Array(lessons.degrees[r.start..<(r.start + 3)]))
                XCTAssertEqual(r.clue(0).isEmpty, level != .little)
            }
            let camps = lessons.deal("CAMPS", level)
            XCTAssertEqual(camps.map(\.formation), ["DESERT", "CITY"])
            XCTAssertEqual(camps[1].names, ["מחנה ישראל", "מחנה לויה", "מחנה שכינה"])
            XCTAssertEqual(camps[0].place(2), "מחצר המשכן פנימה")
            XCTAssertEqual(camps[1].place(2), "משער העזרה פנימה")
        }
    }

    func testBannersAndSeparateTravelInterpretations() {
        XCTAssertEqual(lessons.banners.map { $0.joined(separator: " ") },
                       ["יהודה יששכר זבולון", "ראובן שמעון גד", "אפרים מנשה בנימין", "דן אשר נפתלי"])
        for level in [Level.little, .big, .teen] {
            let rounds = lessons.deal("TRIBES", level)
            let n = level.rawValue
            XCTAssertEqual(rounds.count, 3 * n)
            for (i, formation) in ["REST", "BOX", "COLUMN"].enumerated() {
                let group = rounds.dropFirst(i * n).prefix(n)
                XCTAssertTrue(group.allSatisfy { $0.formation == formation })
                for j in 0...3 {
                    let labels = Set(group.map { $0.names[j] })
                    XCTAssertEqual(labels.count, n)
                    XCTAssertTrue(labels.isSubset(of: Set(lessons.banners[j])))
                }
            }
            XCTAssertEqual(rounds[n].place(0), "מזרח")
            XCTAssertEqual(rounds[2 * n].place(3), "רביעי")
            XCTAssertTrue(rounds[n].text.title.contains("כתיבה"))
            XCTAssertTrue(rounds[2 * n].text.title.contains("כקורה"))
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
