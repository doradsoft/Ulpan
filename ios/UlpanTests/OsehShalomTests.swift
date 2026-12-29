import XCTest
@testable import Ulpan

final class OsehShalomTests: XCTestCase {
    private func walked(_ sides: OsehSide..., from start: OsehWalk = OsehWalk()) -> OsehWalk {
        var walk = start
        for side in sides { _ = walk.step(side) }
        return walk
    }

    private func bowed() -> OsehWalk {
        var walk = walked(.right, .left, .right, .left)
        for bow in OsehBow.allCases { XCTAssertNil(walk.bow(bow)) }
        return walk
    }

    /// The custom of the מגן אברהם puts a tiny step of the right foot first, and the שולחן ערוך starts with the left.
    func testBothOpeningsEndWithTheFeetSideBySide() {
        let tiny = walked(.right)
        XCTAssertEqual(tiny.right, 0.25)
        XCTAssertEqual(tiny.left, 0)
        let back = walked(.right, .left, .right, .left)
        XCTAssertEqual(back, walked(.left, .right, .left))
        XCTAssertEqual(back.phase, .bow)
        XCTAssertEqual([back.left, back.right], [2, 2])
    }

    func testAMistakeInTheOrderReturnsToTheStart() {
        var forward = bowed()
        XCTAssertEqual(forward.phase, .wait)
        XCTAssertEqual(walked(.right, from: forward), forward)
        forward.waited()
        var early = walked(.left, .right, .left)
        XCTAssertEqual(early.bow(.right), false)
        for walk in [walked(.right, .right), walked(.left, .left), walked(.left, .right, .left, .right), walked(.right, .right, from: forward), early] {
            XCTAssertEqual(walk.phase, .back)
            XCTAssertEqual(walk.count, 0)
            XCTAssertEqual([walk.left, walk.right], [0, 0])
            XCTAssertEqual(walk.mistakes, 1)
        }
        for first in OsehSide.allCases {
            let walk = walked(first, first.other, first, from: forward)
            XCTAssertEqual(walk.phase, .done)
            XCTAssertEqual([walk.left, walk.right], [0, 0])
        }
    }

    func testTheGuideFinishesTheRound() {
        var walk = OsehWalk(), last: Bool?
        for _ in 0..<12 where last == nil {
            if let foot = walk.nextFoot { last = walk.step(foot) } else if let bow = walk.nextBow { last = walk.bow(bow) } else { walk.waited() }
        }
        XCTAssertEqual(last, true)
        XCTAssertEqual(walk.mistakes, 0)
    }

    func testLevelsPicturesAndWords() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "OSEH_SHALOM" })
        XCTAssertEqual(card.levels, [.little, .big])
        XCTAssertEqual(OsehRound.deal(level: .little).map(\.front), [false, false, false])
        let big = OsehRound.deal(level: .big)
        XCTAssertEqual(big.map(\.front), [false, false, true])
        XCTAssertEqual(big[2].at(.left), .right)
        XCTAssertGreaterThan(big[2].x(.left), big[2].x(.right))
        for text in [OsehWalk.question] + OsehBow.allCases.map(\.words) + OsehSide.allCases.map(\.name) { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in ["hall", "rear", "front", "front_bow", "back", "back_bow", "shoe_front", "shoe_back", "print", "print_next"] {
            XCTAssertNotNil(Art.load("object_oseh_\(name)"), name)
        }
    }
}
