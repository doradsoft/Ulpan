import XCTest
@testable import Ulpan

final class HandWashingTests: XCTestCase {
    func testLessonIsForToddlersAndEverythingIsSpoken() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "HAND_WASHING" })
        XCTAssertEqual(card.levels, [.baby])
        XCTAssertNotNil(Reading.lookup(Washing.question))
        for hand in WashingHand.allCases { XCTAssertNotNil(Reading.lookup(hand.name), hand.name) }
        XCTAssertNotNil(Art.load("object_natla"))
        for _ in 0..<30 {
            let looks = WashingLook.deal()
            for part in [\WashingLook.skin, \.sleeve, \.wall] { XCTAssertEqual(Set(looks.map { $0[keyPath: part] }).count, 3) }
        }
    }

    func testHandsTakeTurnsFromTheRightThreeTimesEach() {
        var washing = Washing()
        for step in 0..<Washing.pours {
            XCTAssertEqual(washing.next, step % 2 == 0 ? .right : .left)
            XCTAssertEqual(washing.pour(washing.next), true)
            // Another tap while the water runs is not a mistake.
            XCTAssertNil(washing.pour(.right))
            XCTAssertEqual(washing.poured, step + 1)
            XCTAssertEqual(washing.settle(), step == Washing.pours - 1)
        }
        XCTAssertEqual(WashingHand.allCases.map { $0.washed(washing.poured) }, [3, 3])
        XCTAssertNil(washing.pour(.right))
    }

    func testABrokenTurnStartsOverFromEveryStep() {
        for steps in 0..<Washing.pours {
            var washing = Washing()
            for _ in 0..<steps {
                _ = washing.pour(washing.next)
                _ = washing.settle()
            }
            XCTAssertEqual(washing.pour(washing.next == .right ? .left : .right), false)
            XCTAssertEqual(washing.poured, 0)
            XCTAssertEqual(washing.spilled, steps)
            XCTAssertFalse(washing.settle())
            XCTAssertEqual(washing.pour(.right), true)
        }
    }

    func testATremblingCupPoursOnceAndHelpFades() {
        XCTAssertNil(WashingHand.under(200, used: nil))
        XCTAssertEqual(WashingHand.under(250, used: nil), .right)
        XCTAssertNil(WashingHand.under(230, used: nil))
        XCTAssertEqual(WashingHand.under(230, used: .right), .right)
        XCTAssertNil(WashingHand.under(200, used: .right))
        XCTAssertEqual(WashingHand.under(170, used: .left), .left)
        XCTAssertEqual(WashingHand.under(150, used: .right), .left)
        XCTAssertEqual((0..<3).map { Washing.glowDelay(round: $0, poured: 0) }, [0, 0, 0])
        XCTAssertEqual((0..<3).map { Washing.glowDelay(round: $0, poured: 1) }, [0, 2.5, 5])
    }
}
