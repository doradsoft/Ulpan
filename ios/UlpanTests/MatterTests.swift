import XCTest
@testable import Ulpan

final class MatterTests: XCTestCase {
    func testEachElementAndSubstanceHasAnAccessibleBundledSample() throws {
        let elements = Matter.shared.blocks.flatMap(\.elements)
        let chemicals = Matter.shared.materials
        let classifications = ["MAGNETS", "STATES"].flatMap { Classification.load($0).groups.flatMap(\.items) }
        let symbols = Set(elements.map(\.symbol) + chemicals.map(\.symbol) + classifications.compactMap(\.symbol))
        let samples = Matter.Sample.all
        XCTAssertEqual(Set(samples.keys), symbols)
        for symbol in symbols {
            let sample = try XCTUnwrap(samples[symbol], symbol)
            XCTAssertTrue(sample.image.hasPrefix("samples/") && sample.image.hasSuffix(".png"), symbol)
            XCTAssertFalse(sample.description.isEmpty, symbol)
            XCTAssertNotNil(Art.load(sample.image), sample.image)
        }
        for element in elements {
            XCTAssertTrue(element.label.contains(element.reading.text))
            XCTAssertTrue(element.label.contains(element.symbol))
            XCTAssertTrue(element.label.contains("מספר אטומי \(element.number)"))
            XCTAssertTrue(element.label.contains(element.sample.description))
        }
        for chemical in chemicals {
            let label = chemical.sample.label(chemical.reading.text, symbol: chemical.symbol)
            XCTAssertTrue(label.contains("20 מעלות צלזיוס"))
            XCTAssertTrue(label.contains(chemical.sample.description))
        }
        XCTAssertNotNil(samples["O"])
        XCTAssertNotNil(samples["O₂"])
        XCTAssertNil(samples["O2"])
        XCTAssertTrue(try XCTUnwrap(samples["He"]).description.contains("חסר צבע"))
    }

    func testStatesAndMagnetsShowSamplesAsSoonAsCardsAreDealt() throws {
        for id in ["MAGNETS", "STATES"] {
            let lesson = Classification.load(id)
            for level in [Level.little, .big, .teen] where id == "STATES" || level != .little {
                for card in lesson.deal(level).flatMap(\.items) {
                    let symbol = try XCTUnwrap(card.symbol)
                    let sample = try XCTUnwrap(Matter.Sample.sorting(id, symbol: symbol))
                    XCTAssertEqual(sample, Matter.Sample.all[symbol])
                    XCTAssertTrue(sample.label(card.name, symbol: symbol).contains(sample.description))
                }
            }
        }
        XCTAssertNil(Matter.Sample.sorting("HORMONES", symbol: "Fe"))
    }

    func testNumericGuidancePreservesUnknownsAndPointsTowardTheTarget() {
        for target in [-196, -20, 0, 100] {
            XCTAssertNil(NumericGuidance(nil, target: target))
            XCTAssertNil(NumericGuidance(target, target: target))
            let low = NumericGuidance(target - 1, target: target)
            let high = NumericGuidance(target + 1, target: target)
            XCTAssertEqual(low?.display, "נמוך מדי ↑")
            XCTAssertEqual(high?.display, "גבוה מדי ↓")
            XCTAssertEqual(low?.accessibility, "נמוך מדי, הזיזו למעלה")
            XCTAssertEqual(high?.accessibility, "גבוה מדי, הזיזו למטה")
        }
    }

    func testWeatherGuidesOnlyChangedNumericTargetsAndResetsEachRound() {
        var round = Thermo.change(from: 4, by: -7)
        XCTAssertNil(round.guidance)
        round.move(to: round.start)
        round.settle()
        XCTAssertNil(round.guidance)
        round.move(to: -2)
        XCTAssertNil(round.guidance)
        round.settle()
        XCTAssertEqual(round.guidance, .tooHigh)
        round.move(to: -4)
        XCTAssertNil(round.guidance)
        round.settle()
        XCTAssertEqual(round.guidance, .tooLow)
        round.move(to: -3)
        round.settle()
        XCTAssertNil(round.guidance)
        XCTAssertTrue(round.settled)
        XCTAssertNil(Thermo.set(10).guidance)
        for var zone in Thermo.zoneRounds() {
            zone.move(to: -10)
            zone.settle()
            XCTAssertNil(zone.guidance)
            zone.move(to: 30)
            zone.settle()
            XCTAssertNil(zone.guidance)
        }
    }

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
                XCTAssertEqual(page.subject, "table:\(block.group):\(block.period)")
                let placed = try XCTUnwrap(page.slots.first)
                XCTAssertTrue(page.canPlace(at: placed, found: []))
                XCTAssertFalse(page.canPlace(at: placed, found: [placed]))
                let fixed = try XCTUnwrap(block.elements.indices.first { !page.slots.contains($0) })
                XCTAssertFalse(page.canPlace(at: fixed, found: [placed]))
                XCTAssertNotNil(Reading.lookup(page.question))
                XCTAssertEqual(page.kind, .elements)
                XCTAssertEqual(page.slots.count, level == .big ? 3 : 5)
                XCTAssertEqual(Set(page.slots), Set(page.tray))
                XCTAssertEqual(block.columns * block.rows, block.elements.count)
                for size in sizes {
                    let frames = PlacementFrames(page, size: size)
                    for i in page.slots {
                        XCTAssertEqual(page.name(i), block.elements[i].reading.text)
                        XCTAssertEqual(page.cardLabel(i), block.elements[i].label)
                        XCTAssertFalse(page.placeName(i).contains(block.elements[i].sample.description))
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
