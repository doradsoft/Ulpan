import XCTest
@testable import Ulpan

final class ShoppingAndMeasurementTests: XCTestCase {
    func testOverBudgetCartCanBeFixedByReplacingOneOffer() {
        // For three pairs of socks, combine a 1+1 offer with a cheaper single pair.
        let offer = ShopPack(product: .socks, amount: 1, price: 2000, deal: .oneFree)
        let single = ShopPack(product: .socks, amount: 1, price: 1200)
        var trip = ShopTrip(list: [ShopNeed(product: .socks, amount: 3)], packs: [offer, single])
        XCTAssertEqual(trip.budget, 3200)
        XCTAssertEqual(offer.unitText, "₪10 ליחידה")
        XCTAssertNil(trip.add(0))
        XCTAssertNil(trip.add(0))
        XCTAssertEqual(trip.sum, 2000)
        XCTAssertEqual(trip.add(0), false)
        XCTAssertEqual(trip.sum, 4000)
        XCTAssertEqual(trip.extra, 2)
        XCTAssertNil(trip.nextPack)
        XCTAssertNil(trip.remove(2))
        XCTAssertEqual(trip.nextPack, 1)
        XCTAssertEqual(trip.add(1), true)
        XCTAssertEqual(trip.sum, 3200)
    }

    func testMealPlanDistinguishesExpiredFoodFromLeavingNoDayForAnotherFood() {
        let milk = MealFood(product: .milk, last: 0)
        let bread = MealFood(product: .bread, last: 1)
        let grapes = MealFood(product: .grapes, last: 3)
        let apple = MealFood(product: .apple, last: 3)
        var week = MealPlan(foods: [apple, grapes, bread, milk], days: 4)

        XCTAssertNil(week.put(apple, day: 3))
        XCTAssertEqual(week.put(milk, day: 1), false)
        XCTAssertEqual(week.missed, "זה כבר יתקלקל")
        XCTAssertEqual(week.put(grapes, day: 0), false)
        XCTAssertEqual(week.missed, "משהו אחר יתקלקל קודם")
        XCTAssertEqual(week.plan, [nil, nil, nil, apple])
        XCTAssertEqual(week.step?.food, milk)
        XCTAssertNil(week.put(milk, day: 0))
        XCTAssertNil(week.missed)
        XCTAssertNil(week.put(milk, day: 1))
        XCTAssertNil(week.put(bread, day: 1))
        XCTAssertEqual(week.put(grapes, day: 2), true)
        XCTAssertEqual(week.plan, [milk, bread, grapes, apple])
    }

    func testEitherDuplicateReceiptLineCountsOnceAndTheMissedDealStillNeedsFixing() {
        let bread = ShopPack(product: .bread, amount: 1, price: 800)
        let milk = ShopPack(product: .milk, amount: 1, price: 700)
        let soap = ShopPack(product: .soap, amount: 1, price: 1000, deal: .half)
        let lines = [
            ReceiptLine(product: .bread, count: 1, amount: 800, right: 800),
            ReceiptLine(product: .milk, count: 1, amount: 700, right: 700),
            ReceiptLine(product: .bread, count: 1, amount: 800, right: 0, mistake: .twice),
            ReceiptLine(product: .soap, count: 2, amount: 2000, right: 1500, mistake: .deal),
        ]
        for first in [0, 2] {
            var receipt = ReceiptCheck(goods: [(bread, 1), (milk, 1), (soap, 2)], lines: lines)
            XCTAssertEqual(receipt.mark(1), false)
            XCTAssertEqual(receipt.sum, 4300)
            XCTAssertNil(receipt.mark(first))
            XCTAssertNil(receipt.mark(first == 0 ? 2 : 0))
            XCTAssertEqual(receipt.sum, 3500)
            XCTAssertEqual(receipt.next, 3)
            XCTAssertEqual(receipt.mark(3), true)
            XCTAssertEqual(receipt.sum, 3000)
            XCTAssertNil(receipt.next)
        }
    }

    func testExchangeUsesTheCounterSideOfTheDealAndAllowsPassingThroughTheOtherRate() throws {
        let trip = CurrencyTask.deal(level: .teen)
        for (stage, customerBuys) in [(2, true), (4, false)] {
            guard trip.indices.contains(stage), case .exchange(var round) = trip[stage] else {
                return XCTFail("Missing exchange counter at stage \(stage)")
            }
            let rate = try XCTUnwrap(round.rates.first { round.tag.hasPrefix($0.money.symbol) })
            let amount = try XCTUnwrap(Int(round.tag.dropFirst(rate.money.symbol.count)))
            let buysFor = amount * (try XCTUnwrap(rate.buy)) / 100
            let sellsFor = amount * rate.sell / 100
            XCTAssertLessThan(buysFor, sellsFor)
            XCTAssertEqual(round.target, customerBuys ? sellsFor : buysFor)
            XCTAssertEqual(round.trap, customerBuys ? buysFor : sellsFor)
            XCTAssertEqual(round.reason, customerBuys ? "הדלפק מוכר לו" : "הדלפק קונה ממנו")

            if customerBuys {
                // The cheaper column can appear on the way to paying the correct amount.
                var left = buysFor
                for note in round.drawer.reversed() where note > 0 {
                    while left >= note {
                        XCTAssertNil(round.put(note))
                        left -= note
                    }
                }
                XCTAssertTrue(round.trapped)
                XCTAssertEqual(round.put(sellsFor - buysFor), true)
                XCTAssertFalse(round.trapped)
            }
        }
    }

    func testCameraPricesUseTheRateForOneHundredYenAndLockEachCorrectChoice() {
        let yen = WorldShop(money: .yen, price: 1200)
        let dollar = WorldShop(money: .dollar, price: 10)
        let euro = WorldShop(money: .euro, price: 10)
        var shops = WorldShops(rates: [
            ExchangeRate(money: .euro, sell: 410),
            ExchangeRate(money: .yen, sell: 250, per: 100),
            ExchangeRate(money: .dollar, sell: 370),
        ], shops: [euro, dollar, yen])
        XCTAssertEqual(shops.shekels(yen), 30)
        XCTAssertEqual(shops.choose(dollar), false)
        XCTAssertNil(shops.choose(yen))
        XCTAssertNil(shops.choose(yen))
        XCTAssertEqual(shops.choose(euro), false)
        XCTAssertEqual(shops.chosen, [yen])
        XCTAssertNil(shops.choose(dollar))
        XCTAssertEqual(shops.choose(euro), true)
    }

    func testBowlWeightIsNeverCreditedAsAnIngredient() {
        var scale = Weighing(powder: 0, target: 250, bowl: 150, recipe: [Kitchen.grams(250)])
        XCTAssertEqual(scale.add(100), false)
        XCTAssertEqual(scale.shown, 250)
        XCTAssertEqual(scale.inside, 100)
        XCTAssertNil(scale.add(-100))
        scale.reset()
        XCTAssertEqual(scale.shown, 0)
        XCTAssertNil(scale.add(100))
        XCTAssertNil(scale.add(100))
        XCTAssertEqual(scale.add(100), false)
        XCTAssertEqual(scale.add(-50), true)
        XCTAssertEqual(scale.shown, 250)
        XCTAssertEqual(scale.inside, 250)
    }

    func testMeasuredRibbonAllowsOneMillimeterButAnOrderRequiresTheExactCut() {
        var ribbon = Ribbon(.match, [.init(tool: .key, length: 57)], target: 57, step: 1, shift: 20, firstMark: 4)
        ribbon.moveRuler(18)
        XCTAssertEqual(ribbon.rulerAt, 20)
        ribbon.moveCut(61) // Reading only the end mark of the broken ruler.
        XCTAssertNil(ribbon.settle())
        XCTAssertEqual(ribbon.told?.text, "ארוך מדי")
        ribbon.moveCut(56)
        XCTAssertNil(ribbon.told)
        XCTAssertEqual(ribbon.settle(), true)

        var order = Ribbon(.order, target: 57, step: 1)
        order.moveCut(56)
        XCTAssertNil(order.settle())
        XCTAssertEqual(order.told?.text, "56\u{a0}מ״מ")
        order.moveCut(57)
        XCTAssertEqual(order.settle(), true)
    }
}
