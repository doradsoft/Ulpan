import AVFoundation
import XCTest
@testable import Ulpan

final class InteractiveGamesTests: XCTestCase {
    func testFacePartsDealsHitZonesAndSpokenReadings() {
        XCTAssertEqual(Set(FacePart.allCases.map(\.label)),
                       Set(["אף", "אוזניים", "עיניים", "פה", "ריסים", "גבות", "לחיים"]))
        XCTAssertEqual(Set(FacePart.deal()).count, 5)
        for part in FacePart.allCases {
            XCTAssertNotNil(Reading.lookup(part.question), part.question)
            XCTAssertNotNil(Reading.lookup(part.label), part.label)
            for zone in part.zones {
                XCTAssertEqual(FacePart.hitPart(x: zone.cx, y: zone.cy, target: part), part)
            }
        }
        XCTAssertNil(FacePart.hitPart(x: 5, y: 5, target: .nose))
    }

    func testDirectionOddFlocksHaveOneStrayAndFlyOnceItIsBack() {
        XCTAssertNotNil(Reading.lookup("מי פונה לכיוון שונה?"))
        for flyer in Flyer.allCases { XCTAssertNotNil(Art.load(flyer.picture), flyer.picture) }
        for level in [Level.baby, .little] {
            let missions = FlockMission.deal(level: level)
            XCTAssertEqual(Set(missions.map(\.flyer)).count, 4)
            XCTAssertEqual(missions.map(\.plan.steering), [false, false, level == .little, level == .little])
            for var mission in missions {
                let plan = mission.plan
                XCTAssertEqual(mission.waves.count, plan.waves)
                for index in 0..<plan.waves {
                    XCTAssertEqual(mission.index, index)
                    let stray = mission.wave.stray
                    if plan.steering { XCTAssertNotEqual(mission.wave.heading % 180, 90) }
                    let others = Set((0..<plan.size).filter { $0 != stray }.map { mission.angle($0) % 360 })
                    XCTAssertEqual(others.count, 1)
                    XCTAssertFalse(others.contains((mission.angle(stray) + 360) % 360))
                    XCTAssertEqual(mission.pick((stray + 1) % plan.size), false)
                    let last = index == plan.waves - 1
                    if plan.steering {
                        let turn = mission.wave.turn
                        XCTAssertNil(mission.pick(stray))
                        XCTAssertTrue(mission.steering)
                        for _ in 1..<(abs(turn) / FlockPlan.steerStep) { XCTAssertNil(mission.steer(-turn.signum())) }
                        XCTAssertEqual(mission.steer(-turn.signum()), last ? true : nil)
                    } else {
                        XCTAssertEqual(mission.pick(stray), last ? true : nil)
                    }
                }
                XCTAssertTrue(mission.done)
            }
        }
        var drag = FlockMission.deal(level: .little)[3]
        XCTAssertNil(drag.pick(drag.wave.stray))
        drag.aim(Double(drag.wave.heading) + 4)
        XCTAssertEqual(drag.offset % 360, 0)
        XCTAssertTrue(drag.steering, "The animal rejoins when the finger lets go")
        XCTAssertNil(drag.rejoin())
        XCTAssertEqual(drag.index, 1)
    }

    func testEveryJourneyCanBeFinished() {
        let texts = Story.every.flatMap { [$0.start.name, $0.end.name] + $0.lengths + Array($0.asks.values) } + TimeLength.words.values + Array(Journey.signs.values)
        for text in texts { XCTAssertNotNil(Reading.lookup(text), text) }
        for story in Story.every {
            for name in [story.picture, story.start.back, story.start.front, story.end.back, story.end.front] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        }
        let trip = Journey(.end, .train, 8 * 60 + 45, [30], step: 15)
        XCTAssertEqual(trip.narration.map(\.text), ["הרכבת יוצאת ברבע לתשע", "נוסעת חצי שעה"])
        // ב takes a hirik before a silent syllable.
        XCTAssertTrue(Journey(.end, .train, 8 * 60, [30], step: 15).narration[0].ipa.contains(" biʃmˈone"))
        for minutes in [25, 80, 135] { XCTAssertEqual(TimeLength.reading(of: TimeLength.reading(minutes).text), TimeLength.reading(minutes)) }
        XCTAssertEqual(Journey(.end, .train, 23 * 60 + 40, [35], step: 5, full: true).answer.text, "שתים עשרה ורבע בלילה")
        for level in [Level.little, .big, .teen] {
            for _ in 0..<60 {
                for var round in Journey.deal(level: level) {
                    XCTAssertTrue(round.from <= round.start && round.end <= round.to)
                    var done: Bool?
                    if round.missing == .length {
                        // The arrows of the hint lead to the length.
                        while done == nil { done = round.turn(hours: round.way(hours: true) != 0, round.way(hours: true) != 0 ? round.way(hours: true) : round.way(hours: false)) }
                    } else {
                        XCTAssertNil(round.drop())
                        round.hold(CGFloat(round.goal + 1))
                        done = round.drop()
                    }
                    XCTAssertEqual(done, true)
                }
            }
        }
    }

    func testWeatherCanBeDressedForMeasuredAndPlanned() {
        let words = [Outfit.question, Outfit.done, WeekPlan.question, Thermo.setQuestion, Thermo.freezeQuestion, Thermo.mildQuestion, Thermo.hotQuestion,
                     Thermo.boilQuestion, Thermo.bodyQuestion, Thermo.noonQuestion, Thermo.nightQuestion, Thermo.morning, Thermo.nightBefore, Thermo.noon,
                     Thermo.warmed, Thermo.cooled, Thermo.grandfather, Thermo.fahrenheitWord, Thermo.celsius, Thermo.frozen, Thermo.boils, Thermo.feelsCold,
                     Thermo.feelsMild, Thermo.feelsHot, Thermo.warmer, Thermo.colder] + WeekPlan.dayNames + Outing.allCases.map(\.name)
            + Wear.allCases.map(\.name) + WeatherSky.allCases.flatMap { [$0.name, $0.complaint] } + [IceCream.question, IceCream.name, IceCream.melted]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        let pictures = Wear.allCases.flatMap { [$0.layer, $0.item] } + Outing.allCases.flatMap { [$0.picture, $0.sky] }
            + ["child", "child_happy", "child_calm", "child_cold", "child_hot", "tree_green", "tree_bare", "tree_snow", "snowman", "flower", "pot", "blanket", "umbrella", "icecream"]
        for name in pictures { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for degree in -15...110 {
            XCTAssertEqual(Celsius.reading(of: Celsius.degrees(degree).text), Celsius.degrees(degree))
            XCTAssertNotNil(Celsius.reading(of: "\(Celsius.degrees(degree).text) \(Thermo.celsius)"))
        }
        XCTAssertEqual([0, 10, 20, 30].map(Celsius.fahrenheit), [32, 50, 68, 86])
        for level in Level.allCases {
            for _ in 0..<40 {
                let tasks = WeatherTask.deal(level: level)
                XCTAssertEqual(tasks.count, level == .baby || level == .teen ? 4 : 5)
                for task in tasks {
                    switch task {
                    case .dress(var round):
                        for item in round.tray where !round.needs.contains(item) { XCTAssertEqual(round.wear(item), false) }
                        XCTAssertEqual(round.needs.map { round.wear($0) }.last, true)
                    case .thermo(var round):
                        XCTAssertFalse(round.settled)
                        round.move(to: round.target.lowerBound)
                        XCTAssertTrue(round.settled)
                    case .plan(var round):
                        for (day, forecast) in round.days.enumerated() {
                            XCTAssertEqual(round.plans.filter { $0.fits(forecast) }, [round.plans[day]])
                        }
                        XCTAssertEqual(round.put(round.plans[0], day: 1), false)
                        XCTAssertEqual(round.plans.enumerated().map { round.put($1, day: $0) }.last, true)
                    case .iceCream(let round):
                        XCTAssertGreaterThanOrEqual(round.degrees[1 - round.target] - round.degrees[round.target], 9)
                    }
                }
            }
        }
    }

    func testTheKosherKitchenCanBeFinished() {
        var words = KosherZone.allCases.map(\.rawValue) + KosherWare.allCases.flatMap { [$0.name, $0.reason] } + KosherMeal.allCases.map(\.rawValue)
        words += WaitCustom.allCases.map(\.rawValue) + MouthBite.allCases.map(\.rawValue)
        words += [KosherMeal.mixed, KosherMeal.remaNo, KosherSort.sortQuestion, KosherSort.kasherQuestion, KosherSort.tidy, KosherGather.serveQuestion, KosherGather.toolQuestion]
        words += [KosherGather.served, MilkWait.question, MilkWait.ate, MilkWait.notYet, MilkWait.sooner, MilkWait.open, MouthRinse.question, MouthRinse.first]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        var pictures = KosherWare.allCases.map(\.picture) + KosherWare.allCases.compactMap(\.badge) + KosherMeal.allCases.map(\.picture)
        pictures += KosherZone.allCases.compactMap(\.picture) + MouthBite.allCases.map(\.picture) + ["milk_boy", "clean_boy"]
        for name in pictures { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.baby, .little, .big, .teen] {
            for _ in 0..<30 {
                for task in KosherTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .sort(var round):
                        for ware in round.wares {
                            XCTAssertEqual(round.put(ware, in: round.zones.first { $0 != ware.zone }!), false)
                            last = round.put(ware, in: ware.zone)
                        }
                    case .gather(var round):
                        XCTAssertFalse(round.wares.contains(.fish))
                        XCTAssertGreaterThanOrEqual(round.needed.count, 3)
                        for ware in round.wares where !round.needed.contains(ware) { XCTAssertEqual(round.put(ware), false) }
                        for ware in round.needed { last = round.put(ware) }
                    case .wait(var round):
                        round.turn(to: round.goal + round.step)
                        XCTAssertFalse(round.ready)
                        round.turn(to: round.goal + 4)
                        last = round.ready
                    case .rinse(var round):
                        XCTAssertEqual(round.give(.chicken), false)
                        XCTAssertNil(round.give(.water))
                        XCTAssertNil(round.give(.bread))
                        last = round.give(.chicken)
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testTheSabbathTableCanBeFinished() {
        var words = SabbathThing.allCases.map(\.rawValue) + SabbathAct.allCases.flatMap { [$0.name, $0.words] } + SabbathEvening.allCases.map(\.title)
        words += SabbathMeal.allCases.map(\.rawValue) + SabbathSpice.allCases.map(\.rawValue) + SabbathSpice.blessings
        words += [SabbathEvening.noSpices, SabbathEvening.noNeed, SabbathTable.question, SabbathTable.notHere, SabbathTable.peace, SabbathTable.goodWeek, SabbathTable.goodHoliday]
        words += [SabbathActs.question, SabbathActs.wordsQuestion, SabbathLoaves.question, SabbathLoaves.done, SabbathLoaves.whole, SabbathLoaves.broken, SabbathLoaves.needWhole]
        words += SabbathServed.allCases.map(\.rawValue) + [SabbathPlace.question, SabbathPlace.done, SabbathPlace.noMeal, SabbathPlace.cup]
        words += [SabbathSmells.question, SabbathSmells.done, SabbathSmells.sepharad, SabbathSmells.ofAshkenaz]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        var pictures = SabbathThing.allCases.map(\.picture) + SabbathAct.allCases.map(\.picture) + SabbathSpot.allCases.map(\.done) + SabbathSpot.allCases.compactMap(\.idle)
        pictures += SabbathMeal.allCases.map(\.picture) + SabbathSpice.allCases.map(\.picture) + ["challah_cut"] + SabbathServed.allCases.compactMap(\.picture)
        for name in pictures { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.baby, .little, .big, .teen] {
            for _ in 0..<30 {
                for task in SabbathTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .table(var round):
                        if round.things.contains(.cover) { XCTAssertEqual(round.put(.cover, on: .challot), false) }
                        for thing in SabbathThing.allCases where round.things.contains(thing) { last = round.put(thing, on: thing.spot) }
                    case .acts(var round):
                        for act in round.evening.acts {
                            if let extra = round.evening.extra { XCTAssertEqual(round.act(extra), false) }
                            last = round.act(act)
                        }
                    case .loaves(var round):
                        for loaf in round.loaves.indices {
                            let result = round.serve(loaf, round.next)
                            if round.loaves[loaf] { last = result } else { XCTAssertEqual(result, false) }
                        }
                    case .smells(var round):
                        for spice in round.cards {
                            XCTAssertEqual(round.put(spice, on: (round.shelf(spice) + 1) % 3), false)
                            last = round.put(spice, on: round.shelf(spice))
                        }
                    case .place(var round):
                        for table in round.tables { if table.meal { last = round.put(table) } else { XCTAssertEqual(round.put(table), false) } }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testTheHintCompletesEveryMirror() {
        for text in MirrorTwin.allCases.map(\.name) + MirrorPaint.allCases.map(\.name) + [MirrorHalf.question, MirrorHalf.miss, MirrorMosaic.miss, MirrorMosaic.done, MirrorMosaic.turns, MirrorFold.foldIt, MirrorFold.noMore, MirrorFold.matches, MirrorFold.miss, MirrorFold.foundAll] {
            XCTAssertNotNil(Reading.lookup(text), text)
        }
        for level in Level.allCases {
            for _ in 0..<8 {
                for task in MirrorTask.deal(level: level) {
                    switch task {
                    case .half(let round):
                        XCTAssertEqual(round.pieces.filter { $0 == MirrorPiece(twin: round.twin) }.count, 1)
                        XCTAssertEqual(Set(round.pieces).count, round.pieces.count)
                    case .paint(var mosaic):
                        XCTAssertNotNil(Reading.lookup(mosaic.question), mosaic.question)
                        XCTAssertTrue(mosaic.cells.indices.allSatisfy { mosaic.want[mosaic.twins[$0]] == mosaic.want[$0] })
                        var last: Bool?
                        while last == nil, let cell = mosaic.next, let paint = mosaic.want[cell] {
                            mosaic.brush = paint
                            mosaic.begin(cell)
                            mosaic.touch(cell)
                            last = mosaic.finish()
                        }
                        XCTAssertEqual(last, true, mosaic.question)
                    case .fold(var round):
                        XCTAssertNotNil(Reading.lookup(round.question), round.question)
                        while let axis = round.next {
                            round.angle = axis
                            XCTAssertNotEqual(round.fold(), false)
                        }
                        XCTAssertTrue(round.finished)
                        XCTAssertTrue(round.all || round.found.count == 1)
                    }
                }
            }
        }
    }

    func testTheHintSolvesEveryStickPuzzle() {
        let words = [StickTask.miss, StickTask.fix, StickTask.turn, StickTask.removeTwo, StickTask.trueNow, StickTask.exactly, StickTask.swims] + StickTask.orders + Array(StickTask.squareGoals.values) + Array(StickTask.triangleGoals.values)
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for level in [Level.little, .big, .teen] {
            for _ in 0..<5 {
                for var task in StickTask.deal(level: level) {
                    XCTAssertFalse(task.field.right(task.start))
                    XCTAssertFalse(task.question.isEmpty)
                    var last: Bool?
                    for _ in 0..<task.moves where last != true {
                        let next = task.next
                        guard let stick = next.stick, task.lift(stick) else { break }
                        last = task.lay(task.removes ? StickTask.away : next.place ?? 0)
                    }
                    XCTAssertEqual(last, true, "\(task.question) \(task.start) \(task.goal)")
                }
            }
        }
    }

    func testTheHintFillsEverySquare() {
        for text in [SquareBoard.question, SquareBoard.done, SquareBoard.miss, SquareBoard.magicSum, SquareBoard.erase] { XCTAssertNotNil(Reading.lookup(text), text) }
        for level in [Level.little, .big, .teen] {
            for _ in 0..<20 {
                for var board in SquareBoard.deal(level: level) {
                    var last: Bool?
                    for _ in board.blanks {
                        guard let cell = board.next else { break }
                        let number = board.solution[cell]
                        if let stone = board.tray.firstIndex(of: number) { last = board.place(stone, on: cell) } else {
                            board.chosen = cell
                            for digit in "\(number)" { last = board.type(digit.wholeNumberValue) }
                        }
                    }
                    XCTAssertEqual(last, true, "\(board.solution) \(board.blanks)")
                    XCTAssertTrue(board.lines.allSatisfy { board.right($0) })
                }
            }
        }
    }

    func testTheHintBuildsEveryTower() {
        for text in HanoiRing.allCases.map(\.name) + [HanoiToy.done, HanoiToy.largeOnSmall, HanoiToy.onlyNeighbor, HanoiToy.onFlag, HanoiToy.byNeighbors] { XCTAssertNotNil(Reading.lookup(text), text) }
        XCTAssertNotNil(Art.load("object_flag"))
        XCTAssertEqual(HanoiTowers([0, 0, 0, 0, 0], goal: 2).best, 31)
        XCTAssertEqual(HanoiTowers([0, 0, 0], goal: 2, neighbors: true).best, 26)
        for level in [Level.baby, .little, .big, .teen] {
            for _ in 0..<10 {
                for var toy in HanoiToy.deal(level: level) {
                    var last: Bool?
                    while last == nil, let step = toy.next { last = toy.move(step.ring, to: step.after[step.ring]) }
                    XCTAssertEqual(last, true)
                    XCTAssertEqual(toy.made, toy.towers.best)
                }
            }
        }
    }

    func testTheHintBringsEveryoneOver() {
        for text in RiverKind.allCases.map(\.name) + RiverRule.allCases.flatMap({ [$0.question, $0.miss] }) + [RiverTrip.done, "שוט!", "לאי!", "לגדה!", "קדימה!", "צעד אחורה", "מהתחלה", "מי משיט?"] { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in RiverKind.allCases.map(\.picture) + ["flashlight", "boat"] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        XCTAssertEqual(RiverDeal.wolves(3, seats: 2).best, 11)
        XCTAssertEqual(RiverDeal.wolves(4, seats: 3).best, 9)
        XCTAssertFalse(RiverDeal.wolves(4, seats: 2).solvable)
        XCTAssertEqual(RiverDeal.lantern([1, 2, 5, 10]).limit, 17)
        XCTAssertFalse(RiverDeal.meal(RiverDeal.islands[0], seats: 2).solvable)
        for level in [Level.little, .big, .teen] {
            for _ in 0..<6 {
                for var trip in RiverDeal.deal(level: level) {
                    var last: Bool?, cost = 0
                    while last != true, let step = trip.next {
                        for i in step.crew where !trip.aboard.contains(i) { XCTAssertTrue(trip.board(i)) }
                        cost += trip.crossing.cost(step.crew)
                        last = trip.sail(step.to)
                        XCTAssertNotEqual(last, false)
                        if last == false { break }
                    }
                    XCTAssertEqual(last, true)
                    XCTAssertEqual(cost, trip.crossing.best)
                }
            }
        }
    }

    func testEveryAnimalComesHome() {
        let animals = HomeAnimal.young + HomeAnimal.farm + HomeAnimal.wild + HomeAnimal.builders, things = HomeLand.lands.flatMap { [$0.0] + $0.1 }
        XCTAssertEqual(Set(animals.map(\.home)), Set(HomeDwelling.allCases))
        for text in animals.map(\.name) + HomeDwelling.allCases.map(\.name) + things.map(\.name) + [HomeLand.question, HomeLand.sorting.question, HomeLand.done, HomeLand.miss] { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in animals.flatMap({ [$0.picture, $0.inside] }) + HomeDwelling.allCases.map(\.picture) + things.compactMap(\.picture) { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.baby, .little, .big] {
            for _ in 0..<30 {
                for task in HomeTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .land(var round):
                        XCTAssertEqual(round.enter(round.guests[0], round.homes.first { $0 != round.guests[0].home }!), false)
                        for guest in round.guests { last = round.enter(guest, guest.home) }
                    case .sort(var round):
                        for (i, card) in round.cards.enumerated() { last = round.put(i, in: card.place) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryMoonComesToItsPlace() {
        let wishes = [MoonWish.shapes, MoonWish.thin, MoonWish.full, MoonWish.quarters, MoonWish.dates, MoonWish.eclipses].flatMap { $0 } + [MoonWish.lap, MoonWish.kiddush], growing = MoonTask.growing
        let words = wishes.map(\.name) + MoonOrder.month.map(MoonOrder.name) + [MoonSky.lovely, MoonOrder.question, MoonOrder.otherDay, MoonOrder.done, growing.question, growing.done, growing.miss, "מתמלא", "מתמעט"]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in MoonOrder.month.map(MoonOrder.picture) + ["earth", "sun", "house"] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.baby, .little, .big, .teen] {
            for _ in 0..<30 {
                for task in MoonTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .sky(var round):
                        repeat {
                            XCTAssertNil(round.rest(), round.wish.name)
                            round.move(round.way)
                            last = round.rest()
                            XCTAssertTrue(round.there, round.wish.name)
                        } while round.next()
                    case .order(var round):
                        XCTAssertEqual(round.put(round.days[0], on: round.days[1]), false)
                        for day in round.days { last = round.put(day, on: day) }
                    case .sort(var round):
                        for (i, card) in round.cards.enumerated() { last = round.put(i, in: card.place) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryRootGrowsItsTree() {
        let roots = RootFamily.all
        var words = roots.flatMap { $0.openings.map(\.word) + $0.family + $0.strays } + RootBinyan.allCases.flatMap { [$0.rawValue] + $0.verbs } + Array(RootFamily.names.values)
        words += [RootTree.findRoot, RootTree.findFamily, RootTree.notInRoot, RootTree.otherRoot, RootTree.blooms, RootStreet.question, RootStreet.otherBuilding, RootStreet.everyoneHome]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for root in roots {
            XCTAssertEqual(root.names.count, root.letters.count)
            for opening in root.openings { XCTAssertEqual(opening.word.count, opening.pattern.count, opening.word) }
        }
        for level in [Level.big, .teen] {
            for _ in 0..<30 {
                for task in RootTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .tree(var round):
                        for _ in round.root.openings {
                            for i in round.opening.letters.indices where !round.grown {
                                if round.opening.place(i) == nil { XCTAssertEqual(round.tap(i), false) }
                            }
                            let opened = round.opened
                            for i in round.opening.letters.indices where round.opened == opened && !round.grown && round.opening.place(i) != nil { XCTAssertNil(round.tap(i)) }
                        }
                        XCTAssertTrue(round.grown)
                        for (i, card) in round.cards.enumerated() {
                            if round.root.family.contains(card) { last = round.hang(i) } else { XCTAssertEqual(round.hang(i), false) }
                        }
                    case .street(var round):
                        for (i, verb) in round.verbs.enumerated() { last = round.enter(i, verb.binyan) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryPluralCanBeMade() {
        var words = PluralSpell.all.flatMap(\.parts).flatMap { [$0.one, $0.many] } + PluralThings.all.flatMap { [$0.one, $0.many] } + PluralEnding.allCases.map(\.rawValue) + [PluralBubbles.done]
        words += [PluralMagic.question, PluralMagic.otherEnding, PluralMagic.onlyTwo, PluralMagic.moreThanTwo, PluralMagic.two, PluralMagic.many, PluralMagic.done]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in PluralSpell.all.map(\.picture) + PluralThings.all.map(\.picture) { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.baby, .little, .big] {
            for _ in 0..<30 {
                for task in PluralTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .magic(var round):
                        repeat {
                            for (i, part) in round.spell.parts.enumerated() {
                                for ending in PluralEnding.allCases where ending != part.ending { XCTAssertEqual(round.put(ending, on: i), false) }
                                last = round.put(part.ending, on: i)
                            }
                        } while round.next()
                    case .bubbles(var round):
                        while round.popped < round.calls.count { last = round.pop(round.call) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryNumberCanBePrinted() {
        let things = (GenderTask.simple + GenderTask.tricky).flatMap { $0 } + GenderTask.places, orders = ReelOrder.all, sorting = GenderTask.sorting
        var words = things.flatMap { [$0.name, $0.said].compactMap { $0 } } + orders.flatMap(\.parts) + Array(ReelOrder.male.values) + Array(ReelOrder.female.values)
        words += [ReelMachine.question, ReelMachine.countAgain, ReelMachine.otherNumber, ReelMachine.inMale, ReelMachine.inFemale, sorting.question, sorting.done, sorting.miss]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for order in orders { XCTAssertEqual(order.said?.text, order.text) }
        for name in things.compactMap(\.picture) + orders.map(\.picture) { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                for task in GenderTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .sort(var round):
                        for (i, card) in round.cards.enumerated() { last = round.put(i, in: card.place) }
                    case .reel(var round):
                        while round.done < round.orders.count {
                            while round.reel[round.shown] != round.order.answer {
                                XCTAssertEqual(round.stamp(), false)
                                _ = round.turn(1)
                            }
                            last = round.stamp()
                        }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryBridgeOfWordsCanBeCrossed() {
        let twins = SynonymTwins.daily + SynonymTwins.rich + SynonymTwins.high, bits = SynonymStory.allCases.flatMap(\.bits), tale = SynonymStory.tale
        var words = twins.flatMap { [$0.word, $0.twin] } + bits.flatMap { [$0.text, $0.from, $0.to] } + SynonymStrength.allCases.flatMap { [$0.question] + $0.words }
        words += [tale.question, tale.done, tale.miss, SynonymPath.bridge, SynonymPath.across, SynonymPath.ontoTop, SynonymPath.notThere]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                for task in SynonymTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .path(var round):
                        for (i, step) in round.steps.enumerated() {
                            if let other = round.cards.indices.first(where: { !round.used($0) && round.cards[$0] != step.card }) { XCTAssertEqual(round.put(other, on: i), false) }
                            last = round.cards.firstIndex(of: step.card).flatMap { round.put($0, on: i) }
                            XCTAssertEqual(round.walked, i + 1)
                        }
                    case .story(var round):
                        for (i, bit) in round.bits.enumerated() { last = round.words.firstIndex(of: bit.to).flatMap { round.put($0, on: i) } }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryOppositeCanBeTurned() {
        let pairs = OppositeView.allCases.map(\.pair) + OppositePair.traits + OppositePair.ideas, bits = OppositeStory.allCases.flatMap(\.bits)
        let words = pairs.flatMap { [$0.a, $0.b] } + bits.flatMap { [$0.text, $0.from, $0.to] } + [OppositeTurn.question, OppositeMirror.question, OppositeMirror.done, OppositeMirror.miss, OppositeTelling.opposites.question, OppositeTelling.opposites.done]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in Set(OppositeView.allCases.flatMap { $0.scene.layers.map(\.picture) } + ["hand"]) { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.baby, .little, .big, .teen] {
            for _ in 0..<30 {
                for task in OppositeTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .turn(var round):
                        XCTAssertFalse(round.turn(0.5))
                        last = round.turn(0.5)
                    case .mirror(var round):
                        for pair in round.pairs.indices {
                            let cards = round.cards.indices.filter { round.cards[$0].pair == pair }
                            if let other = round.cards.indices.first(where: { round.cards[$0].pair > pair }) { XCTAssertEqual(round.put(cards[0], onto: other), false) }
                            last = round.put(cards[0], onto: cards[1])
                        }
                    case .story(var round):
                        for (i, bit) in round.bits.enumerated() { last = round.words.firstIndex(of: bit.to).flatMap { round.put($0, on: i) } }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryKosherSignCanBeFound() {
        let sorts = [GlassSort.oneSign(), GlassSort.birds(), GlassSort.products()], things = sorts.flatMap { $0.places + $0.cards.map(\.thing) }
        var words = things.map(\.name) + sorts.flatMap { [$0.sorting.question, $0.sorting.done, $0.sorting.miss] } + GlassSign.allCases.flatMap { [$0.name, $0.said(true), $0.said(false)] }
        words += GlassCreature.allCases.flatMap { [$0.rawValue, GlassInspect($0).question, GlassInspect($0).done] } + GlassEgg.allCases.compactMap(\.fault)
        words += [GlassInspect.more, GlassInspect.allHere, GlassInspect.kosher, GlassInspect.notKosher, GlassInspect.eaten, GlassInspect.notEaten, GlassEggs.question, GlassEggs.done]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        let pictures = things.compactMap(\.picture) + GlassCreature.allCases.flatMap { [$0.picture] + $0.marks.map(\.closeup) } + GlassEgg.allCases.flatMap { [$0.picture, "\($0.picture)_in"] } + ["scroll_rolled"]
        for name in Set(pictures) { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        XCTAssertEqual(Set(GlassCreature.allCases.filter(\.good)), [.cow, .sheep, .goat, .deer, .carp, .salmon, .tilapia, .slice, .rooster])
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                for task in GlassTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .inspect(var round):
                        XCTAssertEqual(round.press(round.creature.good), GlassInspect.more)
                        for mark in round.creature.marks { round.find(mark.sign) }
                        XCTAssertNotNil(round.press(!round.creature.good))
                        last = round.press(round.creature.good) == nil
                    case .eggs(var round):
                        for (i, egg) in round.eggs.enumerated() { if egg == .good { last = round.take(i) } else { XCTAssertEqual(round.take(i), false) } }
                    case .sort(var round):
                        for (i, card) in round.cards.enumerated() { last = round.put(i, in: card.place) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryFriendsRoundCanBeFinished() {
        let sorts = (0..<20).flatMap { _ in [FriendsSort.lost(), FriendsSort.duty(), FriendsSort.honor(), FriendsSort.speech(), FriendsSort.waste(), FriendsSort.telling(), FriendsSort.keepers()] }, things = sorts.flatMap { $0.places + $0.cards.map(\.thing) }
        var words = things.map(\.name) + sorts.flatMap { [$0.sorting.question, $0.sorting.done, $0.sorting.miss] } + FriendsTalk.harm.flatMap { $0 } + FriendsTalk.kind + FriendsLadder.steps + Pairs.placeNames
        words += [FriendsStory.done, FriendsTalk.question, FriendsTalk.done, FriendsTalk.kindWords, FriendsLadder.question, FriendsLadder.done, FriendsLadder.other]
        words += FriendsStory.all.flatMap { [$0.question, $0.miss] + $0.movers.map(\.name) } + Array(FriendsActor.names.values)
        for target in FriendsStory.all.flatMap(\.targets) { XCTAssertNotNil(FriendsActor.names[target.picture], target.picture) }
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        var pictures = things.compactMap(\.picture) + FriendsStory.all.map(\.thought) + ["kid_boy", "kid_boy_wave", "kid_friend"]
        for story in FriendsStory.all { pictures += (story.before + story.still + story.targets + story.after + story.end + story.movers.map(\.actor)).map(\.picture) }
        for name in Set(pictures) { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.baby, .little, .big, .teen] {
            for _ in 0..<30 {
                for task in FriendsTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .story(let story): last = !story.movers.isEmpty && !story.targets.isEmpty
                    case .talk(var round):
                        for i in round.sayings.indices { if round.good(i) { XCTAssertEqual(round.burst(i), false) } else { last = round.burst(i) } }
                    case .ladder(var round):
                        for step in round.missing {
                            XCTAssertEqual(round.put(step, at: (step + 1) % 8), false)
                            last = round.put(step, at: step)
                        }
                        XCTAssertEqual(round.climbed, 8)
                    case .sort(var round):
                        for (i, card) in round.cards.enumerated() { last = round.put(i, in: card.place) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryMelachotRoundCanBeFinished() {
        var words = MelachotDeed.allCases.map(\.rawValue) + [MelachotSorting.names, .moving, .kinds, .vessels, .families].flatMap { [$0.question, $0.done, $0.miss] } + MelachotSort.allFamilies.flatMap { $0 } + MelachotSort.allNames.map { $0.1 }
        words += [MelachotEve.question, MelachotEve.done, MelachotEve.waits, MelachotBorer.done, MelachotBorer.beforeMeal, MelachotBorer.forLater, MelachotBorer.byHand, MelachotBorer.bySieve, MelachotBorer.strawberry, MelachotBorer.leaf]
        words += MelachotBorer.questions + MelachotBorer.misses
        var things = MelachotSort.movable + MelachotSort.still + MelachotSort.allNames.map { $0.0 } + MelachotSort.allKinds.flatMap { $0 }
        for sort in [MelachotSort.moving(), .kinds(), .vessels(), .families()] { things += sort.places + sort.cards.map(\.thing) }
        words += things.map(\.name)
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in MelachotDeed.allCases.map(\.picture) + things.compactMap(\.picture) + ["strawberry", "leaves", "hand", "sieve", "challah", "moon", "plate_dairy"] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        XCTAssertEqual(MelachotSort.allFamilies.map(\.count), [11, 13, 9, 6])
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                for task in MelachotTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .eve(var round):
                        XCTAssertTrue(round.deeds.contains { !$0.early })
                        for deed in round.deeds { if deed.early { last = round.finish(deed) } else { XCTAssertEqual(round.finish(deed), false) } }
                    case .sort(var round):
                        for (i, card) in round.cards.enumerated() { last = round.put(i, in: card.place) }
                    case .borer(var round):
                        XCTAssertEqual(round.choose(false), false)
                        for _ in 0..<2 { XCTAssertNil(round.choose(true)) }
                        for (i, food) in round.bowl.enumerated() { if food { last = round.take(i) } else { XCTAssertEqual(round.take(i), false) } }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryTefillinCanBePutOn() {
        var words = TefillinPiece.allCases.flatMap { [$0.rawValue, $0.before] } + TefillinDay.allCases.map(\.rawValue) + TefillinSet.allCases.flatMap { [$0.question, $0.done, $0.title ?? $0.done] + $0.cards }
        words += [TefillinDress.question, TefillinDress.done, TefillinDress.weakHand, TefillinDress.higher, TefillinDress.head, TefillinDress.arm, TefillinDress.body, TefillinDress.noTalk, TefillinDress.whatsUp]
            + [TefillinDress.windQuestion, TefillinDress.handQuestion, TefillinDress.inOrder] + TefillinSpot.allCases.map(\.name)
        words += [TefillinUndress.question, TefillinUndress.done, TefillinMatch.notHere, TefillinMatch.rightSide, TefillinMatch.leftSide]
        words += [TefillinHead.question, TefillinHead.done, TefillinHead.backward, TefillinHead.forward, TefillinHead.higher, TefillinHead.lower, TefillinHead.house, TefillinHead.knot, TefillinDays.question, TefillinDays.done, TefillinDays.sign]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in TefillinPiece.allCases.flatMap({ [$0.picture, "tefillin_\($0)_worn"] }) + ["tefillin_boy", "tefillin_profile", "tefillin_bag", "shin_3", "shin_4", "clean_boy", "pencil"] {
            XCTAssertNotNil(Art.load("object_\(name)"), name)
        }
        for level in [Level.big, .teen] {
            for _ in 0..<30 {
                for task in TefillinTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .dress(var round):
                        for piece in round.pieces {
                            XCTAssertNotNil(round.put(piece, on: piece == .rosh ? .brow : .strongHand))
                            XCTAssertNil(round.put(piece, on: piece == .rosh ? .hair : piece == .yad ? .weakArm : .chest))
                            guard piece == .yad else { continue }
                            // The head waits for the seven turns.
                            XCTAssertNil(round.put(.rosh, on: .hair))
                            XCTAssertFalse(round.worn.contains(.rosh))
                            XCTAssertFalse(round.wind(0.9))
                            for i in 0..<TefillinDress.allTurns { XCTAssertTrue(round.wind((CGFloat(i) + 0.5) / CGFloat(TefillinDress.allTurns))) }
                            XCTAssertTrue(round.disturbed)
                        }
                        XCTAssertFalse(round.done)
                        while round.handing { XCTAssertTrue(round.wind(nil)) }
                        last = round.done
                    case .undress(var round):
                        XCTAssertEqual(round.take(.yad), false)
                        for piece in round.pieces.reversed() { last = round.take(piece) }
                    case .head(var round):
                        for knot in [true, false] {
                            XCTAssertNotNil(round.rest(knot: knot))
                            round.slide(knot: knot, to: knot ? 0.4 : 0.5)
                            XCTAssertNil(round.rest(knot: knot))
                        }
                        last = round.solved
                    case .match(var round):
                        for (card, slots) in round.set.right.enumerated() { if let slot = slots.first(where: { round.placed[$0] == nil }) { last = round.put(card, in: slot) } }
                    case .days(var round):
                        for day in round.days where day.worn { last = round.stamp(day) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryTzitzitCanBeMade() {
        var words = TzitzitGarment.allCases.flatMap { [$0.rawValue, $0.reason] } + TzitzitWinding.allCases.map(\.rawValue) + TzitzitPart.allCases.map(\.rawValue) + TzitzitWrap.allCases.map(\.rawValue)
        words += [TzitzitLine.question, TzitzitLine.done, TzitzitLine.tzitzit, TzitzitThreads.question, TzitzitThreads.done, TzitzitThreads.thread, TzitzitThreads.tooMany, TzitzitThreads.missing, TzitzitThreads.knot]
        words += [TzitzitTying.question, TzitzitTying.done, TzitzitTying.missing, TzitzitSum.question, TzitzitSum.done, TzitzitSum.notCounted]
        words += [TzitzitDawn.question, TzitzitDawn.whichWords, TzitzitDawn.done, TzitzitDawn.bless, TzitzitDawn.dark, TzitzitCheck.question, TzitzitCheck.fit, TzitzitCheck.done]
        words += [TzitzitThird.question, TzitzitThird.done, TzitzitThird.shorter, TzitzitThird.longer] + TekheletWay.allCases.map(\.rawValue)
        words += [Tekhelet.whose, Tekhelet.question, Tekhelet.nowWhite, Tekhelet.nowBlue, Tekhelet.white, Tekhelet.blue, Tekhelet.done]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for garment in TzitzitGarment.allCases { XCTAssertNotNil(Art.load("object_\(garment.picture)"), garment.picture) }
        XCTAssertEqual(TzitzitWinding.allCases.map { $0.turns.reduce(0, +) }, [39, 26])
        XCTAssertEqual(TekheletWay.allCases.map(\.turns.count), [21, 28, 21, 39])
        XCTAssertEqual(TekheletWay.allCases.map(\.ends), [1, 2, 4, 2])
        for way in TekheletWay.allCases {
            XCTAssertEqual([way.turns.first, way.turns.last], [false, false])
            for teen in [false, true] {
                var round = Tekhelet(teen: teen), last: Bool?
                XCTAssertNil(round.next)
                round.choose(way)
                while let next = round.next {
                    XCTAssertEqual(round.wind(tinted: !next), false)
                    last = round.wind(tinted: next)
                }
                XCTAssertEqual(last, true)
                XCTAssertEqual(teen, round.count == way.turns.count)
            }
        }
        XCTAssertEqual(TzitzitPart.allCases.filter(\.counts).reduce(0) { $0 + $1.number }, 613)
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                for task in TzitzitTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .line(var round):
                        for garment in round.garments where !garment.needs { XCTAssertEqual(round.hang(TzitzitCorner(garment: garment, index: 0)), false) }
                        for garment in round.garments where garment.needs { for i in 0..<4 { last = round.hang(TzitzitCorner(garment: garment, index: i)) } }
                    case .threads(var round):
                        XCTAssertFalse(round.tie())
                        for _ in 0..<4 { XCTAssertNil(round.put()) }
                        XCTAssertEqual(round.put(), false)
                        last = round.tie()
                    case .tying(var round):
                        XCTAssertEqual(round.tie(), false)
                        while last == nil {
                            for _ in 0..<round.need { XCTAssertNil(round.wind()) }
                            last = round.tie()
                        }
                    case .sum(var round):
                        XCTAssertEqual(round.add(.corners), false)
                        for part in TzitzitPart.allCases where part.counts { last = round.add(part) }
                    case .dawn(var round):
                        XCTAssertEqual(round.bless(), false)
                        round.rise(0.6)
                        XCTAssertNil(round.bless())
                        XCTAssertEqual(round.give(.katan, to: .gadol), false)
                        for wrap in TzitzitWrap.allCases { last = round.give(wrap, to: wrap) }
                    case .check(var round):
                        XCTAssertTrue(round.corners.contains(.short))
                        for (i, state) in round.corners.enumerated() where !state.fit { last = round.pick(i) }
                    case .third(var round):
                        XCTAssertFalse(round.rest())
                        round.pull(to: 0.33)
                        last = round.rest()
                    case .tekhelet(var round):
                        round.choose(.rambam)
                        while let next = round.next { last = round.wind(tinted: next) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    /// They are put in on one side in any order, and are lit from the new one on (או״ח תרע״ו ה׳, and the ט״ז there from the other side).
    func testBothCustomsOfTheHanukkiahAreKept() {
        for (cups, lights) in [([1, 0, 2], [2, 1, 0]), ([6, 7, 5], [5, 6, 7])] {
            var round = HanukkahLighting(night: 3)
            XCTAssertEqual(round.place(3), false)
            XCTAssertNil(round.place(cups[0]))
            // The other side does not go with the side that was chosen.
            XCTAssertEqual(round.place(7 - cups[0]), false)
            for cup in cups.dropFirst() { XCTAssertNil(round.place(cup)) }
            XCTAssertNil(round.take())
            XCTAssertEqual(round.light(lights[2]), false)
            XCTAssertNil(round.light(lights[0]))
            XCTAssertNil(round.light(lights[1]))
            XCTAssertEqual(round.light(lights[2]), true)
        }
        // On the eighth night both sides are full, and the lighting begins at either end.
        for lights in [Array(0..<8), Array((0..<8).reversed())] {
            var round = HanukkahLighting(night: 8)
            for cup in [3, 0, 7, 1, 6, 2, 5, 4] { XCTAssertNil(round.place(cup)) }
            XCTAssertNil(round.take())
            for cup in lights.dropLast() { XCTAssertNil(round.light(cup)) }
            XCTAssertEqual(round.light(lights[7]), true)
        }
    }

    func testEveryHanukkiahCanBeLit() {
        var words = HanukkahLighting.nights + HanukkahBlessing.allCases.map(\.rawValue) + HanukkahFlame.allCases.map(\.rawValue) + HanukkahEvening.allCases.map(\.rawValue)
        words += [HanukkahLighting.question, HanukkahLighting.tooMany, HanukkahLighting.missing, HanukkahLighting.fromSide, HanukkahLighting.fromNew, HanukkahLighting.withShamash]
        words += [HanukkahLighting.shamash, HanukkahLighting.candle, HanukkahLighting.done, HanukkahLighting.whichWords, HanukkahLighting.firstNight]
        words += [HanukkahForge.question, HanukkahForge.done, HanukkahDoor.question, HanukkahDoor.done, HanukkahDoor.opposite, HanukkahDoor.higher, HanukkahDoor.lower]
        words += [HanukkahMeeting.question, HanukkahMeeting.match, HanukkahOil.question, HanukkahOil.done, HanukkahOil.spilled, HanukkahOil.olive, HanukkahOil.friday, HanukkahOil.weekday]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in HanukkahFlame.allCases.map(\.picture) + ["match", "family", "mezuzah"] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in Level.allCases {
            for _ in 0..<30 {
                for task in HanukkahTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .light(var round):
                        XCTAssertEqual(round.take(), false)
                        for i in 0..<round.night { XCTAssertNil(round.place(i)) }
                        XCTAssertEqual(round.place(round.night), false)
                        XCTAssertNil(round.take())
                        while round.blessing { XCTAssertNil(round.say(HanukkahBlessing.allCases[round.said])) }
                        for i in (0..<round.night).reversed() { last = round.light(i) }
                    case .forge(var round):
                        XCTAssertNil(round.rest())
                        for slot in 0..<9 { round.move(slot, to: slot == 4 ? 3 : 2) }
                        last = round.rest()
                    case .door: last = HanukkahDoor.goal == HanukkahSpot(right: false, height: .low)
                    case .meeting(var round):
                        XCTAssertEqual(round.act(round.evening.order[1]), false)
                        for thing in round.evening.order { last = round.act(thing) }
                    case .oil(var round):
                        for cup in round.levels.indices { while round.levels[cup] < round.need, last == nil { last = round.pour(cup, 0.05) } }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryMezuzahCanBeFixed() {
        var words = MezuzahRoom.allCases.map(\.rawValue) + MezuzahPassage.allCases.map(\.rawValue) + MezuzahTilt.allCases.flatMap { [$0.rawValue, $0.miss] }
        words += [MezuzahFixing.question, MezuzahFixing.done, MezuzahFixing.rightSide, MezuzahFixing.fromLintel, MezuzahFixing.higher, MezuzahFixing.upperThird]
        words += [MezuzahHouse.question, MezuzahHouse.noNeed, MezuzahHouse.ready, MezuzahHinges.question, MezuzahHinges.miss]
        words += [MezuzahScroll.question, MezuzahScroll.inTefillin, MezuzahScroll.rollIt, MezuzahScroll.done]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in MezuzahRoom.allCases.map(\.picture) + ["mezuzah", "scroll_rolled", "boy_back_0"] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        // From inside, the right of whoever enters is on the left.
        var door = MezuzahFixing(inside: true, look: 0)
        XCTAssertEqual(door.put(MezuzahPlace(right: true, height: .third)), false)
        XCTAssertEqual(door.put(MezuzahPlace(right: false, height: .edge)), false)
        XCTAssertEqual(door.put(MezuzahPlace(right: false, height: .third)), true)
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                for task in MezuzahTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .fix(var round):
                        last = round.put(round.goal)
                        while last == nil { last = round.turn(-15) }
                    case .house(var round):
                        for room in round.rooms where !room.needs { XCTAssertEqual(round.fix(room), false) }
                        for room in round.needs { last = round.fix(room) }
                    case .scroll(var round):
                        XCTAssertEqual(round.write(.vehaya), false)
                        XCTAssertNil(round.write(.shema))
                        XCTAssertEqual(round.write(.kadesh), false)
                        XCTAssertNil(round.write(.vehaya))
                        XCTAssertNil(round.roll(to: 0.5))
                        last = round.roll(to: 1)
                    case .hinges(var round):
                        for door in round.doors {
                            XCTAssertEqual(round.fix(right: !door.opensUp), false)
                            last = round.fix(right: door.opensUp)
                        }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryHarvestCanBeSeparated() {
        var words = HarvestTaker.allCases.map(\.rawValue) + HarvestGift.allCases.map(\.rawValue) + HarvestKind.allCases.map(\.rawValue) + HarvestYear.allCases.map(\.rawValue)
        words += HarvestShare.eyes.flatMap { [$0.name, $0.part] } + [HarvestShare.first(10).part] + KitchenDeed.allCases.map(\.rawValue) + KitchenBasket.allCases.flatMap { [$0.rawValue, $0.reason] }
        words += HarvestDuty.allCases.map(\.rawValue) + Produce.allCases.flatMap { [$0.rawValue, $0.reason] }
        words += [HarvestGiving.question, HarvestGiving.notTheirs, HarvestGiving.done, HarvestWheel.question, HarvestWheel.otherYear, HarvestWheel.done, HarvestCount.question, HarvestCount.tooMany]
        words += [KitchenSeparation.question, KitchenSeparation.ready, ProduceField.question]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        var pictures = HarvestTaker.allCases.map(\.picture) + HarvestKind.allCases.map(\.picture) + KitchenDeed.allCases.map(\.picture)
        pictures += Produce.allCases.map(\.picture)
        for name in pictures { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        XCTAssertEqual(HarvestShare.eyes.map { $0.total / $0.need }, [40, 50, 60])
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                for task in HarvestTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .give(var round):
                        if round.ordered { XCTAssertEqual(round.give(.first, to: .levi), false) }
                        for gift in round.gifts { last = round.give(gift, to: gift.taker) }
                    case .wheel(var round):
                        for year in HarvestYear.allCases {
                            XCTAssertEqual(round.paint(year, round.cards.first { $0 != year.kind }!), false)
                            last = round.paint(year, year.kind)
                        }
                    case .count(var round):
                        for share in round.shares {
                            for i in 0...share.need { round.mark(i) }
                            XCTAssertEqual(round.rest(), false)
                            for i in 0..<share.need { round.mark(i) }
                            last = round.rest()
                        }
                    case .kitchen(var round):
                        XCTAssertEqual(round.act(round.basket.extra), false)
                        for deed in round.basket.deeds { last = round.act(deed) }
                    case .field(var round):
                        for one in round.produce {
                            XCTAssertEqual(round.put(one, HarvestDuty.allCases.first { $0 != one.duty }!), false)
                            last = round.put(one, one.duty)
                        }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testTheDayAndTheSiddurCanBeFinished() {
        var words = DayPart.allCases.map(\.rawValue) + Deed.allCases.map(\.rawValue) + PrayerExtra.allCases.map(\.rawValue) + SpecialDay.allCases.map(\.rawValue)
        words += AmidahSlip.allCases.map(\.rawValue) + AmidahDay.allCases.map(\.rawValue) + AmidahPages.blessings
        words += PrayerOrder.shacharit.flatMap { [$0.name, $0.words].compactMap { $0 } }
        words += [SkyTimes.question, SkyTimes.done, PrayerOrder.question, PrayerOrder.whatFirst, PrayerOrder.done, SiddurPack.question, SiddurPack.notToday, SiddurPack.done]
        words += [AmidahPages.whereQuestion, AmidahPages.whatQuestion, AmidahPages.done]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in Deed.allCases.map(\.picture) + SpecialDay.allCases.map(\.picture) + ["house"] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        XCTAssertEqual(AmidahPages.blessings.count, 19)
        for level in [Level.baby, .little, .big, .teen] {
            for _ in 0..<30 {
                for task in PrayerTask.deal(level: level) {
                    var last: Bool?
                    switch task {
                    case .sky(var round):
                        for deed in round.deeds {
                            XCTAssertEqual(round.choose(round.times.first { $0 != deed.time }!), false)
                            round.move(to: deed.time.at + 0.05)
                            last = round.choose(round.nearest)
                        }
                    case .order(var round):
                        XCTAssertEqual(round.put(1, at: 0), false)
                        for step in round.steps.indices { last = round.put(step, at: step) }
                    case .pack(var round):
                        for extra in round.cards where !round.day.extras.contains(extra) { XCTAssertEqual(round.pack(extra), false) }
                        for extra in round.day.extras { last = round.pack(extra) }
                    case .amidah(var round):
                        for slip in round.slips where !round.needed.contains(slip) { XCTAssertEqual(round.put(slip, on: slip.blessings[0]), false) }
                        for slip in round.needed { last = round.put(slip, on: slip.blessings[0]) }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryMealHasItsLastBlessing() {
        let words = TableCard.allCases.map(\.rawValue) + TableFood.allCases.flatMap { [$0.rawValue, $0.reason] }
            + [TablePart.lessSolid, TablePart.lessLiquid, TablePart.tooSlow, TableMeal.question, TableMeal.last, TableMeal.done, TableMeal.enough, TableMeal.mealCovers,
               TableMeal.treeCovers, TableMeal.vineCovers, TableMeasures.question, TableMeasures.done, TableMeasures.isFood, TableMeasures.isDrink]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for food in TableFood.allCases { XCTAssertNotNil(TableMeal.reading(of: "\(food.rawValue) \(food.reason)")) }
        for name in ["kid_boy"] + TableFood.allCases.filter({ $0.liquid == nil }).map(\.picture) + TableCard.allCases.flatMap(\.pictures) { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        func right(_ foods: TableFood...) -> [TableCard] { TableMeal(.teen, foods.map { TablePart(food: $0) }, []).right }
        XCTAssertEqual(right(.dates, .apple), [.etz])
        XCTAssertEqual(right(.dates, .egg), [.etz, .nefashot])
        XCTAssertEqual(right(.rice), [.nefashot])
        XCTAssertEqual(right(.juice, .water), [.gefen])
        XCTAssertEqual(right(.bread, .juice, .egg), [.hamazon])
        XCTAssertEqual(TableMeal(.teen, [TablePart(food: .apple, slow: true)], []).right, [.nothing])
        XCTAssertEqual(TableMeal(.teen, [TablePart(food: .cake), TablePart(food: .water, little: true)], []).right, [.michya])
        XCTAssertEqual(TableMeal(.little, [TablePart(food: .grapes), TablePart(food: .cake)], []).right, [.meein])
        var meal = TableMeal(.big, [TablePart(food: .cake), TablePart(food: .water, little: true)], [])
        for _ in 0..<5 { meal.bite() }
        XCTAssertEqual(meal.eaten, [3, 1])
        for level in [Level.little, .big, .teen] {
            for _ in 0..<40 {
                for task in TableTask.deal(level) {
                    var last: Bool?
                    switch task {
                    case .meal(var round):
                        XCTAssertTrue(Set(round.right).isSubset(of: round.cards))
                        for card in round.cards where !round.right.contains(card) {
                            XCTAssertEqual(round.put(card), false)
                            let why = round.reason(card)
                            XCTAssertNotNil(Reading.lookup(why) ?? TableMeal.reading(of: why), why)
                        }
                        for card in round.right.shuffled() { last = round.put(card) }
                    case .measures(var round):
                        for (i, food) in round.foods.enumerated() {
                            let right = food.measures(level)
                            if let wrong = round.cards.first(where: { !right.contains($0) }) { XCTAssertEqual(round.put(wrong, on: i), false) }
                            for card in right { last = round.put(card, on: i) }
                        }
                    }
                    XCTAssertEqual(last, true)
                }
            }
        }
    }

    func testEveryCurrencyRoundCanBeFinished() {
        let words = WorldMoney.allCases.flatMap { [$0.name, $0.country] }
            + [Postcards.question, Postcards.allMatched, Exchange.payQuestion, Exchange.changeQuestion, Exchange.payerQuestion, Exchange.takerQuestion,
               Exchange.itemCosts, Exchange.weHave, Exchange.customerBuys, Exchange.customerSells, Exchange.sellRate, Exchange.buyRate, WorldShops.question,
               WorldShops.cheaper, WorldShops.inOrder, RateMove.question, RateMove.shouldCost, RateMove.stronger, RateMove.weaker]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in WorldMoney.allCases.map(\.picture) + ["camera", "suitcase"] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        XCTAssertNotNil(WorldMoney.reading(of: "¥1200"))
        for level in [Level.big, .teen] {
            for _ in 0..<40 {
                for task in CurrencyTask.deal(level: level) {
                    switch task {
                    case .postcards(var round):
                        var last: Bool?
                        for money in round.notes { last = round.put(money, on: money) }
                        XCTAssertEqual(last, true)
                    case .exchange(var round):
                        var last: Bool?
                        while let value = round.next { last = round.put(value) }
                        XCTAssertEqual(last, true)
                        XCTAssertEqual(round.sum, round.target)
                        XCTAssertNotEqual(round.trap, round.target)
                    case .shops(var round):
                        XCTAssertEqual(round.choose(round.order[2]), false)
                        XCTAssertEqual(round.order.map { round.choose($0) }.last ?? nil, true)
                    case .rate(var round):
                        XCTAssertFalse(round.settled)
                        round.move(to: round.target)
                        XCTAssertTrue(round.settled)
                    }
                }
            }
        }
    }

    func testEveryShoppingRoundCanBeFinished() {
        let words = ShopProduct.allCases.map(\.rawValue) + ReceiptMistake.allCases.map(\.rawValue) + MealPlan.dayNames
            + [ShopDeal.halfPrice, ShopTrip.question, ShopTrip.budgetWord, ShopTrip.payLess, ShopTrip.inBudget, MealPlan.until, MealPlan.question, MealPlan.spoiled,
               MealPlan.eatFirst, MealPlan.nothingWasted, ReceiptCheck.oneQuestion, ReceiptCheck.twoQuestion, ReceiptCheck.altogether, ReceiptCheck.lineRight,
               ReceiptCheck.fixed]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for name in ShopProduct.allCases.map(\.picture) + ["yogurt_four"] { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.big, .teen] {
            for _ in 0..<40 {
                for task in ShoppingTask.deal(level: level) {
                    switch task {
                    case .shop(var trip):
                        for pack in trip.packs { XCTAssertEqual(pack.unitPrice % 10, 0) }
                        var last: Bool?
                        while let pack = trip.nextPack { last = trip.add(pack) }
                        XCTAssertEqual(last, true)
                        XCTAssertEqual(trip.sum, trip.budget)
                    case .meals(var plan):
                        var last: Bool?
                        while let step = plan.step { last = plan.put(step.food, day: step.day) }
                        XCTAssertEqual(last, true)
                    case .receipt(var check):
                        let bought = check.goods.reduce(0) { $0 + $1.pack.cost($1.count) }
                        XCTAssertNotEqual(check.sum, bought)
                        var last: Bool?
                        while let line = check.next { last = check.mark(line) }
                        XCTAssertEqual(last, true)
                        XCTAssertEqual(check.sum, bought)
                    }
                }
            }
        }
    }

    func testEveryEmergencyHasOneSafeWay() {
        let words = [EmergencyCall.callQuestion, EmergencyCall.chooseQuestion, EmergencyCall.tellQuestion, EmergencyCall.helpComes, EmergencyCall.adultHelps,
                     EmergencyCall.noNumber, EmergencyCall.realEmergency, EmergencyCall.noEmergency, EmergencyCall.stayOnLine, EmergencyCall.notNow,
                     EmergencyCall.askAdult, EmergencyCall.dial, EmergencyCall.erase, ShelterSearch.whereQuestion, ShelterSearch.doorQuestion,
                     ShelterSearch.closeDoor, ShelterSearch.openDoor, ShelterSearch.mustClose, ShelterSearch.mustOpen]
            + HelpLine.allCases.map(\.name) + Mishap.allCases.map(\.story) + CallWords.allCases.filter { $0 != .story }.map(\.rawValue)
            + ShelterRoom.allCases.map(\.name)
            + ShelterScene.allCases.flatMap { scene in ShelterSearch(scene: scene, rooms: scene.rooms).story + scene.rooms.map(scene.why)
                + [ShelterSearch(scene: scene, rooms: scene.rooms).done] }
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        let pictures = HelpLine.allCases.map(\.vehicle) + Mishap.allCases.map(\.picture) + ShelterRoom.allCases.map { "room_\($0.rawValue)" } + ["room_mamad_closed", "family"]
        for name in pictures { XCTAssertNotNil(Art.load("object_\(name)"), name) }
        for level in [Level.little, .big, .teen] {
            for _ in 0..<40 {
                for task in EmergencyTask.deal(level: level) {
                    switch task {
                    case .call(var round):
                        guard let line = round.mishap.lines.first else {
                            "100".forEach { round.press($0) }
                            XCTAssertEqual(round.call(), false)
                            XCTAssertTrue(round.ask())
                            continue
                        }
                        while let key = round.next, key != "#" { round.press(key) }
                        XCTAssertEqual(round.digits, line.rawValue)
                        XCTAssertEqual(round.call(), round.talk ? nil : true)
                        if round.talk {
                            XCTAssertEqual(round.tell(.bye), false)
                            XCTAssertNil(round.tell(.place))
                            XCTAssertEqual(round.tell(.story), true)
                        }
                    case .shelter(var round):
                        for room in round.rooms where room != round.safest { XCTAssertEqual(round.go(room), false) }
                        XCTAssertEqual(round.go(round.safest), round.safest == .mamad ? nil : true)
                        if round.atDoor {
                            XCTAssertFalse(round.door(close: round.scene.shakes))
                            XCTAssertTrue(round.door(close: !round.scene.shakes))
                        }
                    }
                }
            }
        }
    }

    func testEveryRoadCanBeUsedSafely() {
        let words = [Crossing.question, Crossing.done, Crossing.hiddenRule, Crossing.redRule, Crossing.carsRule, Crossing.lookRule, Crossing.bikeRule, Crossing.left,
                     Crossing.right, Crossing.go, Crossing.down, SignStreets.question, Junction.question]
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for spot in RoadSpot.allCases { XCTAssertNotNil(Reading.lookup(spot.name), spot.name) }
        for sign in RoadSign.allCases {
            XCTAssertNotNil(Reading.lookup(sign.name), sign.name)
            XCTAssertNotNil(Art.load("object_\(sign.picture)"), sign.picture)
            XCTAssertNotNil(Art.load("object_\(sign.place)"), sign.place)
        }
        for shape in SignShape.allCases {
            XCTAssertNotNil(Reading.lookup(shape.name), shape.name)
            XCTAssertNotNil(Art.load("object_\(shape.picture)"), shape.picture)
        }
        for symbol in SignSymbol.allCases { XCTAssertNotNil(Art.load("object_\(symbol.picture)"), symbol.picture) }
        for order in SignOrder.allCases {
            XCTAssertNotNil(Reading.lookup(order.text), order.text)
            XCTAssertNotNil(Art.load("object_\(order.picture)"), order.picture)
        }
        for user in RoadUser.allCases {
            XCTAssertNotNil(Reading.lookup(user.name), user.name)
            XCTAssertNotNil(Art.load("object_\(user.picture)"), user.picture)
        }
        for name in ["boy_back_0", "boy_back_1", "pair_back_0", "pair_back_1", "bus_side", "house", "car", "taxi", "bicycle"] {
            XCTAssertNotNil(Art.load("object_\(name)"), name)
        }
        for var junction in Junction.every {
            for before in junction.order {
                XCTAssertNotNil(Reading.lookup(before.rule), before.rule)
                XCTAssertEqual(junction.send(before.second), false)
                XCTAssertEqual(junction.told, junction.order.first { $0.second == before.second }?.rule)
            }
            var done: Bool?
            while let next = junction.next { done = junction.send(next) }
            XCTAssertEqual(done, true)
        }
        for level in Level.allCases {
            for _ in 0..<30 {
                let tasks = RoadTask.deal(level: level)
                XCTAssertEqual(tasks.count, level == .baby ? 4 : 5)
                for task in tasks {
                    switch task {
                    case .cross(var round):
                        if round.at == nil { XCTAssertNil(round.walk(round.safeSpot)) }
                        if round.bike {
                            XCTAssertFalse(round.go(at: 6))
                            XCTAssertEqual(round.told, Crossing.bikeRule)
                            round.getDown()
                        }
                        if !round.light {
                            XCTAssertFalse(round.go(at: 6))
                            XCTAssertEqual(round.told, Crossing.lookRule)
                            for left in [true, false, true] { round.look(left: left) }
                        }
                        XCTAssertFalse(round.go(at: 11))
                        XCTAssertTrue(round.go(at: 15))
                        for (_, place) in round.cars(15) { XCTAssertFalse(round.light && abs(place - 0.5) < 0.1 && round.spots.count == 1) }
                    case .signs(var round):
                        XCTAssertEqual(round.put(round.signs[0], on: round.signs[1]), false)
                        XCTAssertEqual(round.signs.map { round.put($0, on: $0) }.last, true)
                    case .press(var round):
                        XCTAssertTrue(round.symbols.contains(round.order.symbol))
                        XCTAssertNil(round.choose(round.order.shape))
                        XCTAssertEqual(round.choose(round.symbols.first { $0 != round.order.symbol }!), false)
                        XCTAssertEqual(round.choose(round.order.symbol), true)
                    case .priority: break
                    }
                }
            }
        }
    }

    func testEveryYardCanBeCleaned() {
        let all = Waste.every + Waste.every.flatMap(\.parts)
        for text in [Yard.question, Yard.done, Yard.takeApartFirst, Yard.takenApart] { XCTAssertNotNil(Reading.lookup(text), text) }
        for thing in all {
            XCTAssertNotNil(Reading.lookup(thing.name), thing.name)
            XCTAssertNotNil(Art.load(thing.picture), thing.picture)
        }
        for place in WastePlace.allCases {
            XCTAssertNotNil(Reading.lookup(place.name), place.name)
            XCTAssertNotNil(Reading.lookup(place.rule), place.rule)
            XCTAssertNotNil(Art.load(place.picture), place.picture)
            if let cover = place.cover { XCTAssertNotNil(Art.load(cover), cover) }
        }
        for name in ["object_truck", "object_scissors"] { XCTAssertNotNil(Art.load(name), name) }
        for level in Level.allCases {
            for _ in 0..<40 {
                for var yard in Yard.deal(level: level) {
                    var done: Bool?
                    for whole in yard.dealt where !whole.parts.isEmpty {
                        XCTAssertEqual(yard.bring(whole, .green), false)
                        XCTAssertEqual(yard.told, Yard.takeApartFirst)
                        XCTAssertNil(yard.bring(whole, .helper))
                    }
                    let waiting = yard.tray.compactMap { $0 }
                    XCTAssertEqual(waiting.count, yard.tray.count)
                    for thing in waiting {
                        XCTAssertNil(done)
                        guard let place = thing.place, let wrong = yard.places.first(where: { $0 != place }) else { return XCTFail(thing.id) }
                        XCTAssertTrue(yard.places.contains(place), thing.id)
                        XCTAssertEqual(yard.bring(thing, wrong), false)
                        XCTAssertEqual(yard.told, wrong.rule)
                        done = yard.bring(thing, place)
                    }
                    XCTAssertEqual(done, true)
                }
            }
        }
    }

    func testEveryDialCanBeTurned() {
        for level in [Level.little, .big, .teen] {
            for _ in 0..<60 {
                for var round in Journey.dealDial(level: level) {
                    XCTAssertTrue(round.from < round.goal && round.goal < round.to)
                    XCTAssertEqual(round.dialNarration.isEmpty, round.missing == .length)
                    XCTAssertNotNil(Reading.lookup(round.question), round.question)
                    let way = round.missing == .start ? -1 : 1
                    XCTAssertNil(round.letGo())
                    round.hold(CGFloat(round.goal + way * round.step))
                    XCTAssertEqual(round.letGo(), false)
                    round.hold(CGFloat(round.goal))
                    XCTAssertEqual(round.letGo(), true)
                }
            }
        }
    }

    func testStationSignSpeaksThePrintedHourWithoutGivingAwayTheConversion() {
        func station(_ minutes: Int) -> ClockSetting {
            ClockSetting(DayTime(minutes: minutes, full: false), step: 5, kid: 0, sign: true)
        }
        let round = station(16 * 60 + 30)
        XCTAssertEqual(round.board.text, "16:30")
        XCTAssertEqual(round.cardReading.text, "שש עשרה ושלושים דקות")
        XCTAssertEqual(round.target.reading.text, "ארבע וחצי")
        XCTAssertEqual(station(11 * 60).cardReading.text, "עשרים ושלוש בדיוק")
    }

    func testEveryDigitalClockCanBeSetAndRepaired() {
        for text in [DigitalStep.set, DigitalStep.fix, DigitalStep.convert, "בבוקר", "בצהריים", "אחר הצהריים", "בערב", "בלילה"] {
            XCTAssertNotNil(Reading.lookup(text), text)
        }
        XCTAssertEqual(DayTime(minutes: 990, full: true).text, "16:30")
        XCTAssertEqual(DayTime(minutes: 990, full: false).text, "4:30")
        XCTAssertEqual(DayTime(minutes: 990, full: true).reading.text, "ארבע וחצי אחר הצהריים")
        XCTAssertEqual(DayTime.reading(of: "ארבע וחצי אחר הצהריים"), DayTime(minutes: 990, full: true).reading)
        for level in [Level.little, .big, .teen] {
            for _ in 0..<60 {
                for step in DigitalStep.deal(level: level) {
                    var done = false, turns = 0
                    switch step {
                    case .setting(var round):
                        XCTAssertNotEqual(round.time, round.target)
                        while !done && turns < 60 {
                            let hours = round.way(hours: true)
                            done = round.turn(hours: hours != 0, hours != 0 ? hours : round.way(hours: false))
                            turns += 1
                        }
                    case .fixing(var round):
                        for slot in round.dead {
                            for segment in round.target.digits[slot].map(Segments.of) ?? [] where !done { done = round.tap(slot, segment) }
                        }
                    }
                    XCTAssertTrue(done)
                }
            }
        }
    }

    @MainActor func testMondayUsesTheOrdinalWithoutChangingTheCountingForm() throws {
        let reader = BoardReader()
        let week = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "WEEKDAYS" })
        reader.useVocabulary(for: week, level: .little)
        XCTAssertEqual(reader.reading("שני")?.ipa, "ʃenˈi")
        XCTAssertEqual(MealFood(product: .apple, last: 1).reading.ipa.split(separator: " ").last, "ʃenˈi")
        let numbers = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "GENDER_NUMBERS" })
        reader.useVocabulary(for: numbers, level: .little)
        XCTAssertEqual(reader.reading("שני")?.ipa, "ʃnˈej")
    }

    func testEveryWeekCanBeBuiltAndRidden() {
        for text in WeekDay.allCases.map(\.label) + [WeekBuild.question] { XCTAssertNotNil(Reading.lookup(text), text) }
        for day in WeekDay.allCases {
            XCTAssertNotNil(Art.load(day.picture), day.picture)
            for jump in WeekRide.prefixes.keys {
                let question = WeekRide(today: day, jump: jump, kid: 0).question
                XCTAssertEqual(WeekStep.reading(of: question)?.text, question)
            }
        }
        XCTAssertEqual(WeekDay.friday.plus(2), .sunday)
        XCTAssertEqual(WeekDay.sunday.plus(-1), .shabbat)
        for level in [Level.baby, .little] {
            for _ in 0..<60 {
                var over = 0
                for step in WeekStep.deal(level: level) {
                    switch step {
                    case .build(var week):
                        XCTAssertEqual(week.hang(.shabbat), false)
                        XCTAssertEqual(WeekDay.allCases.map { week.hang($0) }, Array(repeating: nil, count: 6) + [true])
                    case .ride(let ride):
                        if !(0..<7).contains(ride.today.rawValue + ride.jump) { over += 1 }
                    }
                }
                XCTAssertEqual(over, level == .baby ? 1 : 2)
            }
        }
    }

    func testEveryFaceCanBeShapedAndEveryFriendHelped() {
        let texts = Emotion.every.flatMap { [$0.label, $0.request, $0.story] } + Trouble.every.map(\.story) + Trouble.names.values + [Trouble.question, Stance.question]
        for text in texts { XCTAssertNotNil(Reading.lookup(text), text) }
        for picture in Emotion.every.map(\.picture) + Trouble.names.keys { XCTAssertNotNil(Art.load("object_\(picture)"), picture) }
        for level in [Level.baby, .little, .big] {
            for _ in 0..<60 {
                for step in EmotionStep.deal(level: level) {
                    switch step {
                    case .face(var task):
                        XCTAssertFalse(task.emotion.wrong(task.face).isEmpty)
                        XCTAssertFalse(task.right)
                        var done = false, turns = 0
                        while !done, turns < 20, let part = task.emotion.wrong(task.face).first {
                            done = task.turn(part)
                            turns += 1
                        }
                        XCTAssertTrue(done)
                    case .help(let task):
                        XCTAssertEqual(Set(task.tray).count, level == .little ? 3 : 5)
                        XCTAssertTrue(task.tray.contains(task.trouble.help))
                        XCTAssertFalse(task.tray.contains(task.trouble.alsoHelps))
                    }
                }
            }
        }
    }

    func testEveryRecipeCanBeMeasured() {
        let texts = [Kitchen.fillToTop, Kitchen.pourToLine, Kitchen.emptyCup, Kitchen.pourRecipe, Kitchen.weighRecipe, Kitchen.tooMuch,
                     Kitchen.bowlToo, Kitchen.already, Kitchen.forTwo, Kitchen.makeFour, Kitchen.makeOne, Spoons.question, Spoons.back] + Spoons.names
        for text in texts + Kitchen.quarters + Kitchen.liters.values + Kitchen.kilos.values + Kitchen.liquids.map(\.label) + Kitchen.powders.map(\.label) {
            XCTAssertNotNil(Reading.lookup(text), text)
        }
        for level in Level.allCases {
            for _ in 0..<60 {
                for step in Kitchen.deal(level: level) {
                    var done: Bool?
                    switch step {
                    case .cup(var cup):
                        while done == nil {
                            let way = cup.mark > cup.target ? -1 : 1
                            _ = cup.pour(CGFloat(way) / CGFloat(cup.marks))
                            done = cup.settle(pouring: way > 0)
                        }
                    case .weigh(var scale):
                        XCTAssertLessThanOrEqual(scale.bowl + scale.target, Kitchen.scale)
                        scale.reset()
                        while done == nil { done = scale.add(scale.target - scale.inside >= 100 ? 100 : 50) }
                    case .spoons(var spoons):
                        XCTAssertNil(spoons.add(-1))
                        for _ in 0..<spoons.target {
                            XCTAssertFalse(spoons.ready)
                            XCTAssertNil(spoons.add(1))
                        }
                        done = spoons.ready
                        XCTAssertEqual(spoons.add(1), false)
                    }
                    XCTAssertEqual(done, true)
                }
            }
        }
        XCTAssertEqual(Kitchen.reading(of: Kitchen.grams(350).text), Kitchen.grams(350))
        XCTAssertEqual(Kitchen.reading(of: Kitchen.milliliters(1000).text)?.ipa, "ʔˈelef,milalˈiteʁ")
    }

    func testRibbonsAndPlanksHaveOneRightLength() {
        for text in [LengthTask.match, .order, .gap].map(\.question) + [Bridge.question, Length.tooShort, Length.tooLong] {
            XCTAssertNotNil(Reading.lookup(text), text)
        }
        for friend in Bridge.friends { XCTAssertNotNil(Art.load(friend), friend) }
        for bridge in Bridge.deal() {
            XCTAssertEqual(bridge.planks.filter { $0 > 1 }.count, 1)
            XCTAssertGreaterThan(bridge.planks[bridge.target], 1)
        }
        for level in [Level.little, .big, .teen] {
            for _ in 0..<60 {
                for var ribbon in Ribbon.deal(level: level) {
                    for thing in ribbon.things { XCTAssertLessThanOrEqual(ribbon.shift + thing.length, Length.ruler) }
                    ribbon.moveCut(ribbon.target + 3 * ribbon.step)
                    XCTAssertNil(ribbon.settle())
                    XCTAssertNotNil(ribbon.told)
                    XCTAssertNotNil(ribbon.wrong)
                    ribbon.moveCut(ribbon.target)
                    XCTAssertEqual(ribbon.settle(), true)
                }
            }
        }
        for text in Sized.allCases.map(\.name) + [Sizes.question, Sizes.giant, Sizes.tiny] { XCTAssertNotNil(Reading.lookup(text), text) }
        for thing in Sized.allCases {
            XCTAssertNotNil(Art.load(thing.picture), thing.picture)
            XCTAssertEqual(Length.reading(of: thing.tag.text), thing.tag)
        }
        for _ in 0..<30 {
            var sizes = Sizes()
            XCTAssertEqual(sizes.put(sizes.things[0], on: sizes.things[1]), false)
            XCTAssertEqual(sizes.things.map { sizes.put($0, on: $0) }, [nil, nil, nil, true])
        }
        for (mm, small) in [(60, false), (45, false), (73, false), (73, true), (110, false)] {
            XCTAssertEqual(Length.reading(of: Length.text(mm, small: small)), Length.reading(mm, small: small))
        }
    }

    func testEverySaleCanBePaidFromItsDrawer() {
        for task in MoneyTask.allCases { XCTAssertNotNil(Reading.lookup(task.question), task.question) }
        for toy in Sale.toys { XCTAssertNotNil(Art.load("object_\(toy)"), toy) }
        for level in Level.allCases {
            for _ in 0..<60 {
                for var sale in Sale.deal(level: level) {
                    XCTAssertGreaterThan(sale.target, 0)
                    for item in sale.goods { XCTAssertNotNil(Art.load(item.picture), item.picture) }
                    if sale.task == .machine {
                        for coin in sale.drawer where coin != sale.target { XCTAssertEqual(sale.put(coin), false) }
                        XCTAssertEqual(sale.put(sale.target), true)
                        continue
                    }
                    var done: Bool?
                    while done == nil, let piece = sale.nextPiece { done = sale.put(piece) }
                    XCTAssertEqual(done, true)
                    XCTAssertLessThanOrEqual(sale.tray.count, 9)
                }
            }
        }
        XCTAssertNotNil(Reading.lookup(Balance.question))
        for _ in 0..<60 {
            let balance = Balance.deal()
            XCTAssertGreaterThanOrEqual(balance.sums[balance.target] - balance.sums[1 - balance.target], 100)
        }
        XCTAssertEqual(MoneyStep.deal(level: .big).count, 5)
        var least = Sale(.fewest, [Goods(id: "coat", price: 7300)], drawer: Money.cash)
        for piece in [5000, 1000, 1000, 200] { XCTAssertNil(least.put(piece)) }
        XCTAssertEqual(least.put(100), false)
        for _ in 0..<2 { XCTAssertNil(least.takeBack(1)) }
        XCTAssertEqual(least.put(2000), true)
        XCTAssertNotNil(Reading.lookup(Sale.fewerPieces))
        XCTAssertEqual(Money.reading(7300).ipa, "ʃivʔˈim,veʃloʃˈa,ʃkalˈim")
        for value in [10, 50, 370, 650, 13_600] { XCTAssertEqual(Money.reading(of: Money.text(value)), Money.reading(value)) }
    }

    func testGuestsSitOnlyAtTheirOwnTable() {
        for text in Guest.every.map(\.name) + Diet.allCases.map(\.name) + [Sitting.seatQuestion, Sitting.teethQuestion] {
            XCTAssertNotNil(Reading.lookup(text), text)
        }
        for name in Set(Guest.every.flatMap { $0.foods + [$0.picture] } + Diet.allCases.flatMap(\.menu)) {
            XCTAssertNotNil(Art.load(name), name)
        }
        for level in [Level.little, .big] {
            for _ in 0..<60 {
                let sittings = Sitting.deal(level: level)
                XCTAssertEqual(sittings.map(\.tray.count), level == .big ? [6, 6, 4, 4] : [4, 4, 5, 5])
                for var sitting in sittings {
                    XCTAssertEqual(Set(sitting.tray.map(\.diet)), Set(Diet.allCases))
                    XCTAssertEqual(Set(sitting.tray).count, sitting.tray.count)
                    XCTAssertTrue(!sitting.masked || sitting.tray.allSatisfy(\.teeth))
                    for (place, guest) in sitting.tray.enumerated() {
                        for diet in Diet.allCases where diet != guest.diet { XCTAssertEqual(sitting.seat(guest, diet), false) }
                        XCTAssertEqual(sitting.seat(guest, guest.diet), place == sitting.tray.count - 1 ? true : nil)
                    }
                }
            }
        }
    }

    func testCreationBuildsOneWorldAndRestsOnTheSeventhDay() throws {
        let song = try AVAudioPlayer(contentsOf: XCTUnwrap(LoopingSong.url("shabbat_song")))
        XCTAssertGreaterThan(song.duration, 40)
        for question in CreationDay.questions + [CreationDay.stampQuestion] { XCTAssertNotNil(Reading.lookup(question), question) }
        for item in Creation.allCases {
            XCTAssertNotNil(Reading.lookup(item.name), item.name)
            if let picture = item.picture { XCTAssertNotNil(Art.load(picture), picture) }
        }
        XCTAssertEqual(CreationDay.goodCounts, [1, 0, 2, 1, 1, 1])
        for (level, choices) in [(Level.baby, 2), (.little, 4), (.big, 6)] {
            var world = [Creation]()
            let days = CreationDay.deal(level: level)
            XCTAssertEqual(days.map(\.day), Array(1...7))
            for var day in days.dropLast() {
                XCTAssertEqual(day.world, world)
                XCTAssertEqual(day.tray.count, choices)
                XCTAssertTrue(day.targets.allSatisfy { $0.day == day.day })
                XCTAssertEqual(day.place(day.tray.first { !day.targets.contains($0) }!), false)
                for (index, item) in day.targets.enumerated() {
                    let last = index == day.targets.count - 1
                    XCTAssertEqual(day.place(item), last && level != .big ? true : nil)
                }
                if level == .big {
                    for _ in 0..<CreationDay.goodCounts[day.day - 1] { day.stamp() }
                    if day.day == 6 {
                        XCTAssertNil(day.finishStamps())
                    } else {
                        XCTAssertEqual(day.finishStamps(), true)
                    }
                }
                XCTAssertEqual(day.twilight, level == .big && day.day == 6)
                world += day.targets
            }
            XCTAssertEqual(days.last?.world, world)
            XCTAssertEqual(days.last?.tray, [])
            XCTAssertEqual(days.last?.twilight, false)
        }
    }

    func testCreationTwilightUnlocksTenDistinctLightsBeforeShabbat() throws {
        let lesson = HebrewLessons.shared.twilight
        XCTAssertEqual(lesson.gifts.count, 10)
        XCTAssertEqual(Set(lesson.gifts.map(\.art)).count, 10)
        XCTAssertEqual(Set(lesson.gifts.map(\.name)),
                       ["פי הארץ", "פי הבאר", "פי האתון", "הקשת", "המן", "המטה", "השמיר", "הכתב", "המכתב", "הלוחות"])
        XCTAssertEqual(lesson.additions.count, 2)
        XCTAssertTrue(lesson.additions.allSatisfy { $0.hasPrefix("ויש אומרים") })
        for line in [lesson.question] + lesson.additions { XCTAssertNotNil(Reading.lookup(line), line) }
        for gift in lesson.gifts {
            XCTAssertNotNil(Art.load(gift.art), gift.art)
            XCTAssertNotNil(Reading.lookup(gift.name), gift.name)
            XCTAssertNotNil(Reading.lookup(gift.detail), gift.detail)
        }
        var day = CreationDay.deal(level: .big)[5]
        for item in day.targets { XCTAssertNil(day.place(item)) }
        XCTAssertEqual(day.finishStamps(), false)
        XCTAssertFalse(day.twilight)
        XCTAssertFalse(day.readyForShabbat)
        XCTAssertNil(day.discover(0))
        day.stamp()
        XCTAssertNil(day.finishStamps())
        XCTAssertFalse(day.stamping)
        XCTAssertEqual(Set(day.lights.map(\.art)), Set(lesson.gifts.map(\.art)))
        XCTAssertNil(day.discover(10))
        for count in 1...10 {
            XCTAssertFalse(day.readyForShabbat)
            let next = try XCTUnwrap(day.nextLight)
            XCTAssertFalse(day.opened.contains(next))
            XCTAssertEqual(day.discover(next), day.lights[next])
            XCTAssertEqual(day.discover(next), day.lights[next])
            XCTAssertEqual(day.opened.count, count)
            XCTAssertEqual(day.selectedLight, next)
        }
        XCTAssertNil(day.nextLight)
        XCTAssertTrue(day.readyForShabbat)
        XCTAssertEqual(day.discover(0), day.lights[0])
        XCTAssertEqual(day.selectedLight, 0)
        XCTAssertTrue(day.readyForShabbat)
    }

    func testRhymesHavePicturesAndThreadIntoStrings() {
        for question in [RhymeBoard.pairQuestion, RhymeBoard.threeQuestion] { XCTAssertNotNil(Reading.lookup(question), question) }
        for (level, rounds, families, length) in [(Level.baby, 4, 2, 2), (.little, 3, 4, 2), (.big, 4, 3, 3)] {
            for family in RhymeFamily.all(level) {
                for word in family.words {
                    XCTAssertNotNil(Reading.lookup(word.name), word.name)
                    XCTAssertNotNil(Art.load(word.picture), word.picture)
                    XCTAssertTrue(word.name.hasSuffix(family.ending), word.name)
                }
            }
            let dealt = RhymeBoard.deal(level: level)
            XCTAssertEqual(dealt.count, rounds)
            for var board in dealt {
                XCTAssertEqual(board.length, length)
                XCTAssertEqual(Set(board.beads.map(\.name)).count, families * length)
                let first = board.family(0)
                XCTAssertNil(board.thread(0))
                XCTAssertEqual(board.thread(board.beads.indices.last { board.family($0) != first }!), false)
                XCTAssertEqual(board.strung, [])
                for family in 0..<families {
                    let group = board.beads.indices.filter { board.family($0) == family }
                    for bead in group.dropLast() { XCTAssertNil(board.thread(bead)) }
                    XCTAssertEqual(board.thread(group.last!), family == families - 1 ? true : nil)
                }
                XCTAssertEqual(board.found.count, families)
            }
        }
    }

    func testSoundTrainsHaveOneAnswerForEveryWagon() {
        for word in PictureWord.all.values {
            XCTAssertNotNil(Reading.lookup(word.name), word.name)
            XCTAssertNotNil(Art.load(word.picture), word.picture)
        }
        XCTAssertEqual(PictureWord.all["turtle"]?.opening, "ts")
        XCTAssertEqual(PictureWord.all["house"]?.closing, "t")
        XCTAssertNil(PictureWord.all["egg"]?.closing)
        let rules: [(Level, [TrainRule])] = [
            (.baby, [.sameStart, .sameStart, .sameStart, .sameEnd]), (.little, [.firstLetter, .firstLetter, .lastLetter, .lastLetter]),
            (.big, [.syllable, .syllable, .chain, .chain]),
        ]
        for (level, expected) in rules {
            for _ in 0..<20 {
                let trains = SoundTrain.deal(level: level)
                XCTAssertEqual(trains.map(\.rule), expected)
                for var train in trains {
                    XCTAssertNotNil(Reading.lookup(train.rule.question), train.rule.question)
                    XCTAssertEqual(train.load(train.tray.first { !train.fits($0, 0) }!, 0), false)
                    for wagon in train.order.indices {
                        let fitting = train.tray.filter { !train.gone($0) && train.fits($0, wagon) }
                        if train.rule.sampled {
                            XCTAssertEqual(fitting.count, train.order.count - wagon)
                        } else {
                            XCTAssertEqual(fitting, [train.order[wagon]])
                        }
                        XCTAssertEqual(train.load(train.order[wagon], wagon), wagon == train.order.count - 1 ? true : nil)
                    }
                }
            }
        }
    }

    func testCipherWheelAndCodeOpenOnlyWhenTheMessageIsRight() {
        XCTAssertNotNil(Reading.lookup("מה כתוב במכתב הסודי?"))
        XCTAssertEqual(Set(CipherCode.animals.map(\.picture)).count, 22)
        for animal in CipherCode.animals { XCTAssertNotNil(Art.load("organism_\(animal.picture)"), animal.picture) }
        for saying in CipherSaying.wheel + CipherSaying.code {
            let spelled = String(saying.letters.enumerated().map { saying.shown($0.element, $0.offset) })
            XCTAssertEqual(spelled, saying.text.replacingOccurrences(of: " ", with: ""))
        }

        let wheels = WheelPuzzle.deal()
        XCTAssertEqual(wheels.map(\.keys.count), [1, 1, 2, 2])
        for var wheel in wheels {
            for index in wheel.parts.indices {
                XCTAssertNotEqual(wheel.turn, wheel.keys[index])
                XCTAssertEqual(wheel.open(), false)
                wheel.rotate(wheel.keys[index] - wheel.turn)
                for slot in wheel.parts[index] { XCTAssertEqual(wheel.letter(slot), wheel.saying.letters[slot]) }
                XCTAssertEqual(wheel.open(), index == wheel.parts.count - 1 ? true : nil)
            }
            XCTAssertTrue(wheel.done)
        }

        let codes = CodePuzzle.deal()
        XCTAssertEqual(codes.map(\.given.count), [4, 3, 3, 2])
        for var code in codes {
            let missing = code.order.filter { !code.given.contains($0) }
            func slot(_ letter: Int) -> Int { code.saying.letters.firstIndex(of: letter)! }
            let slots = missing.map(slot)
            // Swap the first two letters, fill in the rest and then repair the swap.
            let reads = [missing[1], missing[0]] + missing.dropFirst(2)
            var results = [Bool?]()
            for (slot, read) in zip(slots, reads) {
                code.select(slot)
                results.append(code.guess(read))
            }
            XCTAssertTrue(results.dropLast().allSatisfy { $0 == nil })
            XCTAssertEqual(results.last, false)
            code.select(slots[0])
            XCTAssertNil(code.guess(missing[0]))
            XCTAssertEqual(code.selected, missing[1])
            XCTAssertEqual(code.guess(missing[1]), true)
        }
    }

    func testCursiveMatchAndMazesHaveValidPoolsPathsAndReadings() {
        XCTAssertEqual(CursiveLetter.all.count, 27)
        XCTAssertNotNil(Reading.lookup("חברו כל אות בדפוס לכתב יד"))
        XCTAssertNotNil(Reading.lookup("מצאו את הדרך אל היציאה"))
        XCTAssertNotNil(Reading.lookup("הטו את המבוך וגלגלו את הכדור ליעד"))
        XCTAssertEqual(CursiveLetter.pool.count, 20)
        XCTAssertEqual(Set(CursiveLetter.deal().map(\.letter)).count, 12)
        var outlines: Set<CGPath> = []
        for item in CursiveLetter.all {
            guard let outline = item.outline else {
                XCTFail("The handwriting font has no \(item.letter)")
                continue
            }
            outlines.insert(outline)
            let ink = outline.boundingBoxOfPath
            XCTAssertLessThanOrEqual(ink.width, CursiveFrame.width, String(item.letter))
            XCTAssertLessThanOrEqual(ink.maxY, -CursiveFrame.top, String(item.letter))
            XCTAssertGreaterThanOrEqual(ink.minY, -CursiveFrame.bottom, String(item.letter))
        }
        XCTAssertEqual(outlines.count, 27)
        for gyro in [false, true] {
            for grid in MazeGrid.deal(gyro: gyro, level: .little) {
                let path = grid.shortestPath(from: grid.start)
                XCTAssertEqual(path.first, grid.start)
                XCTAssertEqual(path.last, grid.goal)
                XCTAssertGreaterThanOrEqual(path.count, grid.cols)
            }
        }
    }

    func testChessHasExactlyTheLegalMoves() {
        func count(_ position: any BoardPosition, _ depth: Int) -> Int { depth == 0 ? 1 : position.moves.reduce(0) { $0 + count(position.after($1), depth - 1) } }
        XCTAssertEqual(count(ChessPosition(ChessPosition.start, rights: 15), 2), 400)
        XCTAssertEqual(count(ChessPosition("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R", rights: 15), 2), 2039)
        XCTAssertEqual(count(ChessPosition("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8"), 3), 2812)
        XCTAssertEqual(count(ChessPosition("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1", rights: 12), 2), 264)
    }

    func testTheHintFinishesEveryBoardPuzzle() {
        let words = [BoardPlay.playChess, BoardPlay.playCheckers, BoardPlay.gatherStars, BoardPlay.racePawns, BoardPlay.mateInOne, BoardPlay.mateInTwo, BoardPlay.eatAll, BoardPlay.allStars, BoardPlay.youWon,
                     BoardPlay.nobodyWon, BoardPlay.mate, BoardPlay.ateAll, BoardPlay.computerWon, BoardPlay.notYet, BoardPlay.checked, BoardPlay.checkersMan, BoardPlay.checkersQueen] + ChessMan.allCases.map(\.name)
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for man in ChessMan.allCases { for color in ["white", "black"] { XCTAssertNotNil(Art.load("object_chess_\(color)_\(man.picture)")) } }
        for level in [Level.little, .big, .teen] {
            for _ in 0..<3 {
                for var play in BoardPlay.chess(level: level) + BoardPlay.checkers(level: level) where !play.against {
                    var last: Bool?
                    for _ in 0..<60 where last == nil {
                        guard let move = play.now.player ? play.advice() : play.reply(seconds: 0.3) else { break }
                        last = play.make(move)
                    }
                    XCTAssertEqual(last, true, play.signature)
                }
            }
        }
        var game = BoardPlay(.game, ChessPosition(ChessPosition.start, rights: 15), depth: 1)
        XCTAssertNil(game.make(game.now.moves[0]))
        XCTAssertNotNil(game.reply())
        game.undo(all: false)
        XCTAssertEqual(game.made, 0)
    }

    func testTheHintFillsEverySudoku() {
        let words = [SudokuTask.numbers, SudokuTask.animals, SudokuTask.miss, SudokuTask.done, SudokuTask.erase, SudokuTask.pencil] + SudokuTask.friends.map(\.name)
        for text in words { XCTAssertNotNil(Reading.lookup(text), text) }
        for level in [Level.little, .big, .teen] {
            for var task in SudokuTask.deal(level: level) {
                XCTAssertEqual(task.grid.ways(task.clues), 1)
                XCTAssertTrue(task.clashing.isEmpty)
                var last: Bool?
                for _ in task.grid.cells where last == nil {
                    task.chosen = task.next
                    last = task.write(task.full[task.chosen])
                }
                XCTAssertEqual(last, true)
            }
        }
    }

    func testPegSolitaireCanAlwaysBeSolved() {
        XCTAssertNotNil(Reading.lookup("קפצו מעל גולות עד שתישאר אחת"))
        for level in [Level.little, .big, .teen] {
            let (pegs, jumps) = PegBoard.generate(targetPegs: level == .teen ? 10 : (level == .big ? 7 : 4))
            var cur = pegs
            for j in jumps {
                cur.remove(j.from); cur.remove(j.over); cur.insert(j.to)
            }
            XCTAssertEqual(cur.count, 1)
        }
    }

    func testFlipBookAndHebrewCalendarAccuracy() {
        XCTAssertNotNil(Reading.lookup("מצאו וסמנו בלוח השנה"))
        let model = FlipBookModel(pageCount: 12, currentPage: 0, rtl: true)
        XCTAssertFalse(model.canGoPrev)
        XCTAssertTrue(model.canGoNext)
        XCTAssertEqual(model.next().currentPage, 1)
        XCTAssertEqual(model.turnAngle(progress: 0.5, forward: true), 90, accuracy: 0.01)

        let y5786 = HebrewCalendarEngine.yearPages(5786)
        XCTAssertEqual(y5786.count, 12)
        XCTAssertEqual(y5786[0].firstWeekday, 2)
        let g5786 = y5786[0].gregorian(of: 1)
        XCTAssertEqual(g5786.0, 2025); XCTAssertEqual(g5786.1, 9); XCTAssertEqual(g5786.2, 23)

        let y5787 = HebrewCalendarEngine.yearPages(5787)
        XCTAssertEqual(y5787.count, 13)
        let g5787 = y5787[0].gregorian(of: 1)
        XCTAssertEqual(g5787.0, 2026); XCTAssertEqual(g5787.1, 9); XCTAssertEqual(g5787.2, 12)

        for level in [Level.little, .big, .teen] {
            let tasks = HebrewCalendarEngine.deal(level: level)
            XCTAssertEqual(tasks.count, 4)
            XCTAssertTrue(tasks.allSatisfy { $0.canFlip == (level != .little) && !$0.targets.isEmpty })
        }
    }
}
