import SwiftUI
import XCTest
@testable import Ulpan

final class ContinentTests: XCTestCase {
    func testBundledNamesSpeechAndRegionalMaps() {
        let all = CountryCard.all
        XCTAssertEqual(all.count, 39)
        XCTAssertEqual(Set(all.map(\.name)).count, all.count)
        XCTAssertEqual(Set(all.map(\.map)).count, all.count)
        XCTAssertEqual(Set(all.map(\.region)).count, 6)
        XCTAssertNotNil(Reading.lookup(ContinentRound.question))
        for card in all {
            XCTAssertNotNil(Reading.lookup(card.name), card.name)
            XCTAssertNotNil(Reading.lookup(card.region), card.region)
            XCTAssertNotNil(Bundle.main.url(forResource: card.map, withExtension: "webp"), card.map)
        }
    }

    func testThreeFreshRoundsUseEveryOfferedRegionWithoutRepeatingCountries() {
        for (level, count, targets) in [(Level.little, 6, 3), (.big, 8, 4), (.teen, 10, 6)] {
            var starts = Set<[String]>()
            for _ in 0..<40 {
                let rounds = ContinentRound.deal(level)
                XCTAssertEqual(rounds.count, 3)
                starts.insert(rounds[0].deck.map(\.name))
                let names = rounds.flatMap { $0.deck.map(\.name) }
                XCTAssertEqual(Set(names).count, count * 3)
                for round in rounds {
                    XCTAssertEqual(round.deck.count, count)
                    XCTAssertEqual(round.slots.compactMap { $0 }, Array(round.deck.prefix(3)))
                    XCTAssertEqual(Set(round.regions).count, targets)
                    XCTAssertEqual(Set(round.regions), Set(round.deck.map(\.region)))
                    XCTAssertNil(round.selection)
                    XCTAssertEqual(round.completed, 0)
                }
            }
            XCTAssertGreaterThan(starts.count, 10)
        }
    }

    func testHintAndWrongTargetLeaveTheDealUntouchedAndSuccessReplacesJustOneCard() throws {
        for level in [Level.little, .big, .teen] {
            for initial in ContinentRound.deal(level) {
                var round = initial
                XCTAssertNil(round.pair(with: 0))
                XCTAssertNil(round.select(-1))
                XCTAssertNil(round.select(3))
                XCTAssertNotNil(round.hint())
                XCTAssertEqual(round.selection, 0)
                XCTAssertNotNil(round.select(0, toggle: true))
                XCTAssertNil(round.selection)
                for step in 0..<round.deck.count {
                    let slots = round.slots
                    let active = slots.indices.filter { slots[$0] != nil }
                    XCTAssertEqual(active.count, min(3, round.deck.count - step))
                    let slot = active[step % active.count]
                    let card = try XCTUnwrap(round.select(slot))
                    let target = try XCTUnwrap(round.hint())
                    XCTAssertEqual(round.regions[target], card.region)
                    XCTAssertEqual(round.selection, slot)
                    XCTAssertNil(round.pair(with: -1))
                    XCTAssertNil(round.pair(with: round.regions.count))
                    XCTAssertEqual(round.pair(with: (target + 1) % round.regions.count), false)
                    XCTAssertEqual(round.selection, slot)
                    XCTAssertEqual(round.slots, slots)
                    XCTAssertEqual(round.completed, step)
                    XCTAssertEqual(round.pair(with: target), true)
                    XCTAssertEqual(round.placed.last, card)
                    XCTAssertNil(round.selection)
                    XCTAssertEqual(round.completed, step + 1)
                    XCTAssertEqual(round.regions, initial.regions)
                    for i in slots.indices where i != slot { XCTAssertEqual(round.slots[i], slots[i]) }
                    if step + 3 < round.deck.count {
                        XCTAssertEqual(round.slots[slot], initial.deck[step + 3])
                    } else {
                        XCTAssertNil(round.slots[slot])
                        XCTAssertNil(round.select(slot))
                    }
                }
                XCTAssertTrue(round.finished)
                XCTAssertNil(round.hint())
                XCTAssertNil(round.pair(with: 0))
                XCTAssertEqual(Set(round.placed.map(\.name)), Set(round.deck.map(\.name)))
            }
        }
    }

    func testDropPositionsInPortraitAndLandscape() {
        for size in [CGSize(width: 295, height: 445), CGSize(width: 640, height: 178),
                     CGSize(width: 390, height: 580), CGSize(width: 920, height: 600)] {
            for count in [3, 4, 6] {
                let board = ContinentLayout(size, count: count)
                let boxes = board.cards + board.targets
                let screen = CGRect(origin: .zero, size: size)
                for (i, box) in boxes.enumerated() {
                    XCTAssertTrue(screen.contains(box))
                    XCTAssertGreaterThanOrEqual(box.height, 44)
                    XCTAssertFalse(boxes.dropFirst(i + 1).contains { $0.intersects(box) })
                }
                for (i, box) in board.targets.enumerated() {
                    XCTAssertEqual(board.hit(CGPoint(x: box.midX, y: box.midY)), i)
                }
                XCTAssertGreaterThan(board.cards[0].midX, board.cards[2].midX)
                XCTAssertNil(board.hit(CGPoint(x: size.width / 2, y: board.progressY)))
            }
        }
    }
}
