import XCTest
@testable import Ulpan

final class VisualTests: XCTestCase {
    private let book = VisualLibrary.shared
    private let levels = [Level.baby, .little, .big, .teen]

    func testGateOrderChoosesOnlyUnansweredStopsAndTracksSightlines() {
        XCTAssertEqual(book.tour.map(\.angle), [12, 78, 35, 38, 175, -176, 60, -110])
        for level in [Level.little, .big, .teen] {
            for temple in [false, true] where !temple || level != .little {
                var plan = GateRoute(temple: temple, level: level)
                let n = temple ? 13 : 8
                XCTAssertEqual(Set(plan.order), Set(0..<n))
                if !temple {
                    let map = GateProjection(size: CGSize(width: 640, height: 320), temple: false, labels: false)
                    for i in 0..<(n - 1) {
                        let from = plan.order[i], to = plan.order[i + 1]
                        XCTAssertEqual((to + n - from) % n, plan.clockwise ? 1 : n - 1)
                        XCTAssertEqual(plan.leg(i).first, book.tour[from].path.first)
                        XCTAssertEqual(plan.leg(i).last, book.tour[to].path.first)
                        plan.step = i + 1
                        XCTAssertEqual(map.pose(plan, 1).1, book.tour[to].angle)
                        XCTAssertEqual(map.pose(plan, 1).0, map.point(to))
                    }
                }
                plan.step = n - 1
                var expectedCount = level.rawValue * 2
                for solved in 1...n {
                    let id = plan.answer
                    let options = plan.choices[plan.step]
                    XCTAssertEqual(options.count, expectedCount)
                    XCTAssertEqual(Set(options).count, expectedCount)
                    XCTAssertTrue(options.contains(id))
                    XCTAssertNil(plan.select(-1))
                    XCTAssertEqual(plan.select(options.first { $0 != id }!), false)
                    XCTAssertEqual(plan.select(id), true)
                    XCTAssertNil(plan.select(id))
                    XCTAssertEqual(plan.solved.count, solved)
                    if solved == 1 {
                        let originalOrder = plan.order
                        plan.deal(.teen)
                        expectedCount = 6
                        XCTAssertEqual(plan.order, originalOrder)
                        XCTAssertEqual(plan.solved, [id])
                        XCTAssertTrue(plan.currentSolved)
                    }
                    if let next = plan.next {
                        XCTAssertFalse(plan.solved.contains(plan.order[next]))
                        plan.step = next
                    }
                }
                XCTAssertTrue(plan.complete)
                XCTAssertNil(plan.next)
                XCTAssertEqual(plan.step, n - 2)
            }
        }
    }

    func testCourtCountsAliasesAndUnmirroredMap() {
        XCTAssertEqual(book.temple.count, 13)
        XCTAssertEqual(book.temple.filter { $0.name.hasPrefix("(") }.count, 6)
        XCTAssertEqual(book.temple.compactMap(\.alias), ["שער יכניה", "שער השיר"])
        let map = GateProjection(size: CGSize(width: 720, height: 450), temple: true, labels: true)
        XCTAssertLessThan(map.point(0).x, map.point(1).x)
        XCTAssertLessThan(map.point(8).y, map.point(9).y)
        XCTAssertLessThan(map.point(11).x, map.point(8).x)
        for name in book.temple.map(\.name) + book.tour.map(\.name) {
            XCTAssertNotNil(Reading.lookup(name), name)
        }
    }

    func testCellsUseCorrectFoodAssetsAndNeverRepeatBlessingsWithinAPage() {
        let tree = Set(["תפוח", "ענבים", "רימון", "תפוז", "אגס", "משמש", "שזיף"])
        XCTAssertEqual(Set(book.foods.filter { $0.group == "TREE" }.map(\.name)), tree)
        XCTAssertEqual(book.foods.first { $0.name == "תות שדה" }?.blessing, "בורא פרי האדמה")
        for level in levels {
            let boards = book.blessingBoards(level)
            XCTAssertEqual(boards.count, 4)
            for group in ["TREE", "GROUND"] {
                let used = boards.flatMap { $0 }.filter { $0.group == group }.map(\.name)
                XCTAssertEqual(Set(used).count, 4)
                XCTAssertGreaterThan(book.foods.filter { $0.group == group }.count, used.count)
            }
            for page in boards {
                XCTAssertEqual(page.count, [2, 2, 4, 6][level.rawValue])
                XCTAssertEqual(Set(page.map(\.blessing)).count, page.count)
            }
        }
    }

    func testFragranceBoardsUseTheSpecificBlessingAndExhaustEachPool() {
        let groups = ["TREE", "HERB", "FRUIT", "MIXED"]
        let blessings = ["בורא עצי בשמים", "בורא עשבי בשמים", "הנותן ריח טוב בפירות", "בורא מיני בשמים"]
        XCTAssertTrue(book.fragranceBoards(.baby).isEmpty)
        XCTAssertEqual(Set(book.fragrances.map(\.group)), Set(groups))
        for (name, group) in [("הדס", "TREE"), ("סיגל ריחני", "HERB"), ("אתרוג", "FRUIT")] {
            XCTAssertEqual(book.fragrances.first { $0.name == name }?.group, group)
        }
        XCTAssertTrue(book.fragrances.filter { $0.group == "MIXED" }.allSatisfy { $0.name.contains("טחונים יחד") })
        for (group, blessing) in zip(groups, blessings) {
            let pool = book.fragrances.filter { $0.group == group }
            XCTAssertGreaterThan(Set(pool.map(\.name)).count, 1)
            XCTAssertTrue(pool.allSatisfy { $0.blessing == blessing }, group)
        }
        for (level, count) in [(Level.little, 2), (.big, 3), (.teen, 4)] {
            var openings = Set<[String]>()
            for _ in 0..<16 {
                let pages = book.fragranceBoards(level)
                XCTAssertEqual(pages.count, 4)
                openings.insert(pages[0].map(\.name).sorted())
                for page in pages {
                    XCTAssertEqual(page.count, count)
                    XCTAssertEqual(Set(page.map(\.image)).count, count)
                    XCTAssertEqual(Set(page.map(\.blessing)), Set(blessings.prefix(count)))
                    for item in page {
                        let clue = item.group == "TREE" ? "עץ" : "עשב"
                        XCTAssertEqual(item.fragranceClue(level: level), level == .little ? clue : nil)
                    }
                }
                for group in groups.prefix(count) {
                    let size = book.fragrances.filter { $0.group == group }.count
                    let names = pages.flatMap { $0 }.filter { $0.group == group }.map(\.name)
                    XCTAssertEqual(Set(names.prefix(size)).count, min(size, 4))
                    for (a, b) in zip(names, names.dropFirst()) { XCTAssertNotEqual(a, b) }
                }
            }
            XCTAssertGreaterThan(openings.count, 1)
        }
    }

    func testSceneDetailsAndPatchGeometry() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        XCTAssertTrue(book.paintings(day).prefix(3).allSatisfy { $0.matches(day) })
        XCTAssertEqual(Set(book.scenes.filter { $0.dates.contains("SHAVUOT") }.map(\.image)),
                       ["scene_camp", "scene_harvest", "shemot_19", "shemot_20"])
        XCTAssertEqual(book.scenes.filter { !$0.caption.isEmpty }.count, 32)
        let exodus = book.scenes.filter { $0.image.hasPrefix("shemot_") }
        XCTAssertEqual(Set(exodus.map(\.image)), Set((1...20).map { "shemot_\($0)" }))
        XCTAssertTrue(exodus.allSatisfy { !$0.caption.isEmpty && $0.width == 800 && $0.height == 450 })
        let eagle = try XCTUnwrap(exodus.first { $0.image == "shemot_19" })
        XCTAssertEqual(Set(eagle.portions), ["BESHALACH", "YITRO"])
        XCTAssertTrue(book.scenes.first { $0.image == "bereshit_49" }!.caption.contains("רמב\"ן"))
        for scene in book.scenes {
            for level in levels {
                for compare in [true, false] {
                    let page = SearchPage(scene: scene, level: level, comparing: compare)
                    XCTAssertEqual(page.targets.count, 2 + level.rawValue)
                    for (i, detail) in page.targets.enumerated() {
                        if compare { XCTAssertNotNil(detail.edit) }
                        let point = CGPoint(x: detail.x / scene.width, y: detail.y / scene.height)
                        XCTAssertEqual(page.hit(point, width: 280), i)
                    }
                }
            }
            let pictures = SearchPage(scene: scene, level: .baby, comparing: true).patches()
            XCTAssertEqual(pictures.count, 2)
            XCTAssertTrue(pictures.allSatisfy { $0.size.width > 0 && $0.size.height > 0 })
        }
    }

    func testMemoryUsesDistinctNamedAndNarratedObjectsPerPainting() throws {
        XCTAssertEqual(Set(book.scenes.map(\.memory.name)).count, book.scenes.count)
        for scene in book.scenes {
            XCTAssertGreaterThanOrEqual(scene.memorySubjects().count, 2, scene.id)
            XCTAssertEqual(Set(scene.memorySubjects().map(\.name)), Set(scene.details.map(\.name)))
            for crop in scene.memorySubjects() {
                XCTAssertNotNil(Reading.lookup(crop.name), crop.name)
                XCTAssertGreaterThanOrEqual(crop.x - crop.rx, 0)
                XCTAssertGreaterThanOrEqual(crop.y - crop.ry, 0)
                XCTAssertLessThanOrEqual(crop.x + crop.rx, scene.width)
                XCTAssertLessThanOrEqual(crop.y + crop.ry, scene.height)
            }
            let object = scene.memory
            let clue = try XCTUnwrap(scene.details.first { $0.name == object.name })
            XCTAssertLessThan(abs(clue.x - object.x), object.rx)
            XCTAssertLessThan(abs(clue.y - object.y), object.ry)
            XCTAssertLessThan(4 * object.rx * object.ry, scene.width * scene.height / 5)
            let reading = try XCTUnwrap(Reading.lookup(object.name))
            XCTAssertFalse(reading.ipa.isEmpty)
            let image = try XCTUnwrap(scene.memoryImage())
            XCTAssertGreaterThan(image.size.width, 0)
            XCTAssertGreaterThan(image.size.height, 0)
        }
    }

    func testPesachMemoryMixesSubjectsAndRotatesThirtyPaintings() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 7, day: 15))
        for _ in 0..<20 {
            let boards = LocalMemoryMatch.boards(.teen, today: day)
            XCTAssertEqual(boards[0].filter { $0.scene.matches(day) }.count, 18)
            XCTAssertEqual(Set(boards.flatMap { $0.map(\.scene.id) }).count, 30)
            for board in boards {
                XCTAssertEqual(Set(board.map(\.crop.name)).count, 10)
            }
        }
    }

    func testMemoryBoardIdentityTurnGuardsPairsAndTies() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        let pages = LocalMemoryMatch.boards(.baby, today: day)
        XCTAssertEqual(Set(pages.map { Set($0.map(\.scene.id)) }).count, 3)
        XCTAssertEqual(pages[0].filter { $0.scene.matches(day) }.count, 2)
        XCTAssertEqual(Set(pages.flatMap { $0.map(\.scene.id) }).count, 6)
        let a = MemorySubject(scene: book.scenes[0], crop: book.scenes[0].memory)
        let b = MemorySubject(scene: book.scenes[1], crop: book.scenes[1].memory)
        var game = LocalMemoryMatch(deck: [a, b, a, b], scores: [0, 2], stage: 0)
        let old = game.request(0)
        XCTAssertTrue(game.flip(old))
        XCTAssertFalse(game.flip(old))
        XCTAssertFalse(game.flip(game.request(0)))
        XCTAssertTrue(game.flip(game.request(2)))
        XCTAssertEqual(game.scores, [1, 2])
        XCTAssertEqual(game.turn, 0)
        XCTAssertTrue(game.flip(game.request(1)))
        XCTAssertTrue(game.flip(game.request(3)))
        XCTAssertTrue(game.complete)
        XCTAssertEqual(game.winners, [0, 1])
        var next = LocalMemoryMatch(deck: [a, b, a, b], scores: game.scores, stage: 1)
        XCTAssertEqual(next.turn, 1)
        XCTAssertFalse(next.flip(old))
        XCTAssertTrue(next.flip(next.request(0)))
        XCTAssertTrue(next.flip(next.request(1)))
        XCTAssertFalse(next.flip(next.request(2)))
        let id = next.id, revision = next.revision
        next.conceal(boardID: id, revision: revision - 1)
        XCTAssertNotNil(next.second)
        next.conceal(boardID: id, revision: revision)
        XCTAssertNil(next.first)
        XCTAssertEqual(next.turn, 0)
        XCTAssertEqual(next.moves, 1)
    }

    func testMemoryLeaderStartsNextBoardAndRotationBreaksOnlyHighScoreTies() {
        let subject = MemorySubject(scene: book.scenes[0], crop: book.scenes[0].memory)
        let deck = [subject, subject]
        var game = LocalMemoryMatch(deck: deck, scores: [0, 0, 0], stage: 0)
        XCTAssertEqual(game.turn, 0)
        XCTAssertTrue(game.flip(game.request(0)))
        XCTAssertTrue(game.flip(game.request(1)))
        let next = LocalMemoryMatch(deck: deck, scores: game.scores, stage: 1)
        XCTAssertEqual(next.turn, 0)
        XCTAssertEqual(next.scores, [1, 0, 0])
        XCTAssertEqual(LocalMemoryMatch(deck: deck, scores: [2, 6, 3], stage: 2).turn, 1)
        XCTAssertEqual(LocalMemoryMatch(deck: deck, scores: [4, 1, 4], stage: 1).turn, 2)
        XCTAssertEqual(LocalMemoryMatch(deck: deck, scores: [4, 4, 2], stage: 2).turn, 0)
    }

    @MainActor func testLocalNamesBelongToSeatsUntilLeavingTheGame() throws {
        let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "MEMORY" })
        let reader = BoardReader()
        let game = GameSession(lesson: lesson, level: .big, today: .today(), reader: reader)
        game.players.resize(to: 2)
        XCTAssertEqual(game.players.name(1), "שחקן 2")
        var draft = game.players.edit(1)
        draft.text = "  דוד\nלוי  "
        game.players.save(draft)
        XCTAssertEqual(game.players.name(1), "דוד לוי")
        draft.text = "שם אחר"
        // Discarding an unsaved draft must restore the last saved value on the next edit.
        draft = game.players.edit(1)
        XCTAssertEqual(draft.text, "דוד לוי")
        game.players.resize(to: 4)
        game.jump(to: 1, solved: false)
        let changed = game.restarted(at: .little)
        let replay = changed.restarted(at: nil)
        XCTAssertEqual(replay.stage, 0)
        XCTAssertEqual(replay.players.count, 4)
        XCTAssertEqual(replay.players.name(1), "דוד לוי")
        XCTAssertEqual(replay.players.name(3), "שחקן 4")
        draft.text = "12345678901בּג"
        replay.players.save(draft)
        XCTAssertEqual(replay.players.name(1), "12345678901בּ")
        draft.text = "   "
        replay.players.save(draft)
        XCTAssertEqual(replay.players.name(1), "שחקן 2")
        let fresh = GameSession(lesson: lesson, level: .big, today: .today(), reader: reader)
        XCTAssertEqual(fresh.players.count, 1)
        fresh.players.resize(to: 2)
        XCTAssertEqual(fresh.players.name(1), "שחקן 2")
    }

    func testPlacementRoutesAndComplementaryCuts() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        for level in levels {
            let boards = PlacementPage.deal("JIGSAW", level: level, day: day)
            XCTAssertEqual(boards.count, 3)
            for page in boards {
                XCTAssertNotEqual(page.tray, page.slots)
                XCTAssertEqual(page.slots.count, [4, 6, 12, 20][level.rawValue])
                for (i, cut) in page.cuts.enumerated() {
                    XCTAssertEqual(cut.left, i % page.cols == 0 ? 0 : -page.cuts[i - 1].right)
                    XCTAssertEqual(cut.top, i < page.cols ? 0 : -page.cuts[i - page.cols].bottom)
                }
            }
            if level != .baby {
                let cities = PlacementPage.deal("REFUGE", level: level, day: day)
                XCTAssertEqual(cities.count, level == .little ? 4 : 1)
                XCTAssertEqual(Set(cities.flatMap(\.slots)).count, 6)
                let compass = PlacementPage.deal("COMPASS", level: level, day: day)
                XCTAssertEqual(compass.count, 4)
                if level == .teen { XCTAssertEqual(Set(compass.map(\.north)).count, 4) }
                for page in cities + compass + boards {
                    for size in [CGSize(width: 350, height: 550), CGSize(width: 800, height: 330)] {
                        let frames = PlacementFrames(page, size: size)
                        for i in page.slots {
                            let frame = try XCTUnwrap(frames.destinations[i])
                            let p = CGPoint(x: frame.midX, y: frame.midY)
                            XCTAssertEqual(frames.hit(p, for: i, on: page), i)
                        }
                    }
                }
            }
            if level != .teen {
                let masks = PlacementPage.deal("ANIMAL_SILHOUETTES", level: level, day: day)
                XCTAssertEqual(masks.count, 5)
                XCTAssertTrue(masks.allSatisfy { Set($0.slots).count == (level.rawValue + 1) * 2 })
            }
        }
    }

    func testDropBoardRatiosAndRoleConditions() {
        for level in levels {
            let plates = SortingPage.deal("PLATES", level)
            XCTAssertEqual(Set(plates.compactMap { $0.setting?.id }).count, 5)
            XCTAssertTrue(plates.contains { $0.setting?.id == "BREAD" })
            for page in plates {
                XCTAssertEqual(page.items.count, [2, 3, 4, 4][level.rawValue])
                XCTAssertEqual(Set(page.targets), Set(page.items.map(\.destination)))
                XCTAssertEqual(Set(page.items.compactMap(\.size)).count, page.items.count)
                XCTAssertNotNil(Reading.lookup(page.question), page.question)
            }
            let groups = SortingPage.deal("ARK", level)
            XCTAssertEqual(Set(groups.map { Set($0.items.map(\.image)) }).count, 5)
            for page in groups {
                XCTAssertEqual(page.items.count, 2 * (level.rawValue + 1))
                for goal in page.targets {
                    let count = page.items.filter { $0.destination == goal }.count
                    if level.rawValue <= 1 {
                        XCTAssertEqual(count, level.rawValue + 1)
                    } else {
                        XCTAssertTrue((level.rawValue...(level.rawValue + 2)).contains(count))
                    }
                }
            }
            let heights = AnimalComparison.deal(level)
            XCTAssertEqual(heights.count, 5)
            for item in heights {
                XCTAssertEqual(item.animals.count, level == .teen ? 3 : 2)
                XCTAssertEqual(item.animals.filter { $0.cm == item.height }.count, 1)
                XCTAssertEqual(item.question.contains("הכי"), level == .teen)
            }
            if level != .baby {
                let roles = SortingPage.deal("ROLES", level)
                for page in roles {
                    XCTAssertEqual(page.items.count, [0, 3, 4, 6][level.rawValue])
                    if page.items.contains(where: { $0.role?.emphasis == "האב" }) {
                        XCTAssertTrue(page.source.contains("בת ישראל"))
                    }
                    XCTAssertEqual(Set(page.items.map(\.destination)), ["כהן", "לוי", "ישראל"])
                }
            }
        }
        let highHolidays = HebrewDay(year: 5786, month: 0, day: 1)!
        let pesach = HebrewDay(year: 5786, month: 7, day: 15)!
        for _ in 0..<10 {
            let blessings = book.blessingBoards(.big, today: highHolidays)
            XCTAssertTrue(blessings[0].contains { $0.matches(highHolidays) })
            let ark = SortingPage.deal("ARK", .little, today: pesach)
            let arkNames = Set(ark[0].items.map(\.name))
            XCTAssertTrue(arkNames.contains("כבש") && arkNames.contains("עז"))
            let heights = AnimalComparison.deal(.big, today: pesach)
            XCTAssertTrue(heights[0].animals.contains { $0.matches(pesach) })
            let plates = SortingPage.deal("PLATES", .big, today: pesach)
            XCTAssertEqual(plates[0].setting?.id, "EGG")
            XCTAssertTrue(plates.contains { $0.setting?.id == "BREAD" })
            let masks = PlacementPage.deal("ANIMAL_SILHOUETTES", level: .baby, day: pesach)
            XCTAssertTrue(masks[0].slots.contains { book.animals[$0].matches(pesach) })
            let roles = SortingPage.deal("ROLES", .little, today: pesach)
            XCTAssertTrue(roles[0].items.contains { $0.role?.matches(pesach) == true })
        }
    }
}
