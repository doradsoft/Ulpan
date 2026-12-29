import XCTest
@testable import Ulpan

final class LulavTests: XCTestCase {
    private func round(_ custom: LulavCustom, hallel: Bool = false) -> LulavRound { LulavRound(custom: custom, guide: .none, hallel: hallel) }

    func testEachCustomFinishesWithItsOwnOrder() {
        XCTAssertEqual(LulavCustom.ashkenaz.order, [.east, .south, .west, .north, .up, .down])
        XCTAssertEqual(LulavCustom.sepharad.order, [.south, .north, .east, .up, .down, .west])
        for custom in LulavCustom.allCases {
            var run = LulavRun(round(custom))
            for way in custom.order { for _ in 0..<3 { XCTAssertEqual(run.wave(way), true) } }
            XCTAssertTrue(run.finished)
            XCTAssertNil(run.wave(.up))
            var other = LulavRun(round(custom))
            XCTAssertEqual(other.wave(LulavCustom.allCases.first { $0 != custom }!.order[0]), false)
        }
    }

    func testAMistakeKeepsWhatWasDone() {
        var run = LulavRun(round(.ashkenaz))
        _ = run.wave(.east)
        XCTAssertEqual(run.wave(.south), false)
        XCTAssertEqual(run.wave(.south), false)
        XCTAssertEqual([run.step, run.waved, run.mistakes, run.misses], [0, 1, 2, 2])
        _ = run.wave(.east)
        XCTAssertEqual([run.waved, run.misses], [2, 0])
    }

    func testNobodyWavesAtTheName() {
        var run = LulavRun(round(.sepharad, hallel: true))
        for _ in 0..<3 { _ = run.wave(.south) }
        XCTAssertTrue(run.resting)
        XCTAssertNil(run.wave(.north))
        run.rested()
        XCTAssertEqual(run.wave(.north), true)
    }

    func testOneTouchHoldsManyWaves() {
        let out = CGSize(width: 100, height: -58), home = CGSize.zero, past = CGSize(width: -100, height: 58)
        func follow(_ way: [CGSize], _ next: LulavWay?) -> [LulavWay] {
            var swing = LulavSwing()
            return way.compactMap { swing.move($0, next: next) }
        }
        XCTAssertEqual(follow([out, home, out, home, out], .east), [.east, .east])
        XCTAssertEqual(follow([CGSize(width: 50, height: -30), home], .east), [])
        XCTAssertEqual(follow([out, home, past, home], .east), [.east])
        XCTAssertEqual(follow([past, past, home], .east), [.west])
        XCTAssertEqual(follow([out, home], nil), [])
        for way in LulavWay.allCases {
            XCTAssertEqual(LulavWay.nearest(CGSize(width: way.x * 100 + way.y * 40, height: way.y * 100 - way.x * 40)), way)
        }
    }

    func testLevelsPicturesAndWords() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "LULAV" })
        XCTAssertEqual(card.levels, [.little, .big, .teen])
        XCTAssertEqual(LulavRound.deal(level: .little).map(\.guide), [.glow, .glow])
        XCTAssertEqual(LulavRound.deal(level: .big).map(\.guide), [.order, .order, .none, .none])
        XCTAssertEqual(LulavRound.deal(level: .teen).map(\.hallel), [true, true])
        for text in LulavCustom.allCases.map(\.question) + LulavWay.allCases.map(\.name) + LulavRound.hallelWords { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in ["sukkah", "shul", "boy", "bundle"] { XCTAssertNotNil(Art.load("object_lulav_\(name)"), name) }
    }
}
