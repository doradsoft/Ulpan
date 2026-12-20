import XCTest
@testable import Ulpan

final class AppointmentTests: XCTestCase {
    @MainActor func testNamesYearsAndDocumentedPortraits() {
        let early = Appointment.roster("FIRST_ZION")
        let paired = Appointment.roster("CHIEF_RABBIS")
        XCTAssertEqual(early.count, 21)
        XCTAssertEqual(paired.count, 11)
        XCTAssertTrue(early.allSatisfy { $0.year < 1921 && $0.names.count == 1 })
        XCTAssertTrue(paired.allSatisfy { $0.year >= 1921 && $0.names.count == 2 })
        XCTAssertEqual(paired.first?.names, ["הרב יעקב מאיר", "הרב אברהם יצחק הכהן קוק"])
        XCTAssertEqual(paired.last?.names, ["הרב דוד יוסף", "הרב קלמן מאיר בר"])
        XCTAssertEqual(Appointment.portraits.count, 22)
        XCTAssertEqual(early.filter { Appointment.portraits[$0.spoken] != nil }.count, 4)
        XCTAssertTrue(Set(paired.flatMap(\.names)).isSubset(of: Set(Appointment.portraits.keys)))
        for image in Appointment.portraits.values { XCTAssertNotNil(Art.load(image), image) }
        for term in early + paired { XCTAssertNotNil(Reading.lookup(term.spoken), term.spoken) }
    }

    func testChronologicalTargetsStaySeparateFromShuffledCards() {
        for game in ["FIRST_ZION", "CHIEF_RABBIS"] {
            for level in [Level.little, .big, .teen] {
                let rounds = SacredLessons.shared.deal(game, level)
                XCTAssertEqual(rounds.count, 3)
                XCTAssertEqual(Set(rounds.flatMap(\.appointments).map(\.year)).count, 9)
                for round in rounds {
                    let years = round.appointments.map(\.year)
                    XCTAssertEqual(years, years.sorted())
                    XCTAssertNotEqual(round.tray, [0, 1, 2])
                    XCTAssertEqual(round.names, round.appointments.map(\.spoken))
                    XCTAssertEqual((0..<3).map(round.place), round.appointments.map(\.date))
                    for size in [CGSize(width: 320, height: 420), CGSize(width: 940, height: 350)] {
                        let layout = SacredFrames(round, size)
                        for i in 0..<3 {
                            XCTAssertLessThan(layout.slots[i].maxX, layout.cards[i].minX)
                            if i > 0 { XCTAssertLessThan(layout.slots[i-1].maxY, layout.slots[i].minY) }
                        }
                    }
                }
            }
        }
    }
}
