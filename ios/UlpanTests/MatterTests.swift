import XCTest
@testable import Ulpan

final class MatterTests: XCTestCase {
    func testThermometerAllowsEitherDividerFirstWithNegativeOrPositiveDegrees() throws {
        let library = Matter.shared
        let water = try XCTUnwrap(library.materials.first { $0.symbol == "H₂O" })
        XCTAssertEqual(water.melt, 0)
        XCTAssertEqual(water.boil, 100)
        let scale = ThermalScale(water)
        XCTAssertEqual(scale.move(false, to: -1, other: 100, snap: true), 0)
        XCTAssertEqual(scale.move(true, to: 99, other: 0, snap: true), 100)
        XCTAssertEqual(scale.move(true, to: 99, other: 0, snap: false), 99)
        XCTAssertNotNil(Reading.lookup("כוונו את נקודות ההתכה והרתיחה"))
        for level in [Level.big, .teen] {
            for _ in 1...20 {
                let deal = library.temperatureDeal(level)
                let symbols = Set(deal.map(\.chemical.symbol))
                XCTAssertEqual(symbols.count, level == .big ? 3 : 5)
                if level == .big { XCTAssertTrue(symbols.contains(water.symbol)) }
                for item in deal {
                    for upper in [false, true] {
                        let target = item.target(upper), other = item.start(!upper)
                        XCTAssertNotEqual(target, item.start(upper))
                        XCTAssertEqual(target, item.value(at: item.position(target)))
                        XCTAssertEqual(item.move(upper, to: target, other: other, snap: true), target)
                        XCTAssertEqual(item.move(upper, to: target, other: item.target(!upper), snap: false), target)
                        let forced = item.move(upper, to: upper ? item.low : item.high, other: other, snap: true)
                        XCTAssertTrue(upper ? forced > other : forced < other)
                    }
                }
            }
        }
    }

    func testPaintQuestionsHaveDistinctChoicesAndNeverNarrateHiddenColor() {
        let library = Matter.shared
        XCTAssertTrue(library.recipes.contains(["כחול", "צהוב", "ירוק"]))
        XCTAssertTrue(library.recipes.contains(["אדום", "ירוק", "חום"]))
        XCTAssertTrue(library.recipes.contains(["שחור", "לבן", "אפור"]))
        for level in [Level.little, .big] {
            let deal = library.paintDeal(level)
            XCTAssertEqual(Set(deal.map { $0.colors[2] }).count, level == .little ? 4 : 6)
            if level == .big {
                XCTAssertEqual(deal.filter { $0.hole == 2 }.count, 3)
                XCTAssertEqual(deal.filter { $0.hole < 2 }.count, 3)
            } else {
                XCTAssertTrue(deal.allSatisfy { $0.hole == 2 })
            }
            for mix in deal {
                XCTAssertEqual(Set(mix.options).count, level == .little ? 2 : 4)
                XCTAssertEqual(mix.options.filter { mix.colors.contains($0) }, [mix.target])
                XCTAssertEqual(mix.colors.filter { $0 != mix.target }.count, 2)
                XCTAssertNotNil(Reading.lookup(mix.prompt))
            }
        }
    }

    func testPeriodicTableRetainsRealGroupsAndPeriodsInPortraitAndLandscape() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        let metals = try XCTUnwrap(Matter.shared.blocks.first { $0.group == 8 })
        XCTAssertEqual(metals.column(7), 11)
        XCTAssertEqual(metals.row(7), 5)
        XCTAssertEqual(metals.elements[7].symbol, "Ag")
        XCTAssertEqual(metals.elements[7].number, 47)
        let sizes = [CGSize(width: 320, height: 400), CGSize(width: 820, height: 270)]
        for level in [Level.big, .teen] {
            let pages = PlacementPage.deal("ELEMENTS", level: level, day: day)
            XCTAssertEqual(pages.count, 4)
            XCTAssertEqual(Set(pages.compactMap { $0.block.map { "\($0.group)-\($0.period)" } }).count, 4)
            for page in pages {
                let block = try XCTUnwrap(page.block)
                XCTAssertNotNil(Reading.lookup(page.question))
                XCTAssertEqual(page.kind, .elements)
                XCTAssertEqual(page.slots.count, level == .big ? 3 : 5)
                XCTAssertEqual(Set(page.slots), Set(page.tray))
                XCTAssertEqual(block.columns * block.rows, block.elements.count)
                for size in sizes {
                    let frames = PlacementFrames(page, size: size)
                    for i in page.slots {
                        XCTAssertEqual(page.name(i), block.elements[i].reading.text)
                        let dst = try XCTUnwrap(frames.destinations[i])
                        let src = try XCTUnwrap(frames.tray[i])
                        XCTAssertFalse(frames.field.intersects(src))
                        let center = CGPoint(x: dst.midX, y: dst.midY)
                        XCTAssertTrue(frames.field.contains(center))
                        for j in page.tray {
                            XCTAssertEqual(frames.hit(center, for: j, on: page), i)
                        }
                    }
                }
            }
        }
    }
}
