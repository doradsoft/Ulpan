import XCTest
@testable import Ulpan

final class MathTests: XCTestCase {
    let levels: [Level] = [.baby, .little, .big, .teen]

    func testMatchingBothDirectionsMissLockAndLayout() {
        typealias End = MatchingRound.Endpoint
        let a = End(first: true, slot: 0), b = End(first: false, slot: 1)
        var game = MatchingRound(order: [2, 0, 1])
        XCTAssertNil(game.pick(End(first: false, slot: 8)))
        XCTAssertNil(game.pick(b))
        XCTAssertEqual(game.pick(End(first: true, slot: 1)), false)
        XCTAssertNil(game.selected)
        XCTAssertNil(game.pick(b))
        XCTAssertEqual(game.pick(a), true)
        XCTAssertEqual(game.matched, [0])
        XCTAssertNil(game.pick(b))
        XCTAssertNil(game.selected)
        XCTAssertNil(game.pick(End(first: true, slot: 1)))
        XCTAssertEqual(game.pick(End(first: false, slot: 2)), true)
        for count in 3...6 {
            var previous: [Int] = []
            for _ in 0..<40 {
                let next = MatchingRound.permutation(count, previous: previous)
                XCTAssertNotEqual(next, previous)
                XCTAssertNotEqual(next, Array(0..<count))
                XCTAssertEqual(next.sorted(), Array(0..<count))
                previous = next
            }
        }
    }

    func testCountBankAndPalette() {
        let library = MathLibrary.shared
        XCTAssertEqual(library.counts.count, 33)
        XCTAssertEqual(library.counts.first { $0.id == "SIDE_BRANCHES" }?.amount, 6)
        XCTAssertEqual(library.counts.first { $0.id == "LAMPS" }?.amount, 7)
        XCTAssertEqual(library.counts.first { $0.id == "THREADS" }?.amount, 8)
        XCTAssertEqual(library.counts.first { $0.id == "HANUKKAH" }?.amount, 8)
        XCTAssertTrue(library.counts.allSatisfy { !$0.source.isEmpty && !$0.label.isEmpty })
        for level in levels {
            var sessions = Set<Set<String>>()
            for _ in 0..<40 {
                let session = library.countingBoards(level)
                XCTAssertEqual(session.count, [4, 2, 2, 3][level.rawValue])
                let ids = session.flatMap { $0.map(\.id) }
                XCTAssertEqual(ids.count, Set(ids).count)
                sessions.insert(Set(ids))
                for page in session {
                    XCTAssertEqual(page.count, [2, 3, 4, 4][level.rawValue])
                    XCTAssertEqual(page.count, Set(page.map(\.amount)).count)
                    if level == .teen { XCTAssertEqual(page.filter { $0.amount >= 10 }.count, 1) }
                    if level.rawValue < 2 { XCTAssertTrue(page.allSatisfy { $0.amount <= 8 }) }
                }
            }
            XCTAssertGreaterThan(sessions.count, 10)
            if level == .teen { continue }
            let groups = library.colorGroups(level)
            XCTAssertEqual(groups.count, 2)
            XCTAssertEqual(Set(groups.flatMap { $0 }).count, 4 + level.rawValue * 2)
            XCTAssertEqual(Set(groups[0].map(\.image)).count, level.rawValue + 2)
        }
        let hanukkah = HebrewDay(year: 5786, month: 2, day: 25)!
        for level in levels {
            for _ in 0..<10 {
                let first = library.countingBoards(level, today: hanukkah)[0]
                XCTAssertTrue(first.contains { $0.matches(hanukkah) })
                XCTAssertEqual(first.count, Set(first.map(\.amount)).count)
            }
        }
        for _ in 0..<10 {
            XCTAssertTrue(library.colorGroups(.baby, today: hanukkah)[0].contains { $0.id == "BLUE" })
        }
    }

    func testArithmeticAndExactFractionScoring() {
        let library = MathLibrary.shared
        for level in levels {
            for items in [true, false] {
                let exercises = AdditionExercise.deal(level, items: items)
                XCTAssertEqual(exercises.count, 5)
                for e in exercises {
                    XCTAssertEqual(Set(e.choices).count, [2, 3, 4, 4][level.rawValue])
                    XCTAssertEqual(e.choices.filter { $0 == e.left + e.right }.count, 1)
                    if items { XCTAssertLessThanOrEqual(max(e.left, e.right), 15) }
                }
            }
            if level == .baby { continue }
            XCTAssertEqual(library.parts(level).count, (level.rawValue + 1) * 2)
            let gifts = library.gifts(level)
            XCTAssertEqual(gifts.count, 5)
            for (n, part) in gifts { XCTAssertEqual(n * part.n % part.d, 0) }
            let hands = (0..<24).map { _ in
                Set(library.comparisons(level).map { [$0.0.key, $0.1.key].sorted().joined(separator: ":") })
            }
            XCTAssertGreaterThan(Set(hands).count, 5)
            let comparisons = library.comparisons(level)
            let signs = comparisons.map { $0.0.difference($0.1).signum() }
            XCTAssertEqual(signs.count, 5)
            XCTAssertTrue(signs.contains(-1) && signs.contains(1))
            if level == .little {
                XCTAssertEqual(signs.sorted(), [-1, -1, 0, 1, 1])
            } else {
                XCTAssertTrue((1...2).contains(signs.filter { $0 == 0 }.count))
            }
            if level == .teen {
                for (a, b) in comparisons where a.difference(b) != 0 {
                    XCTAssertNotEqual(a.d, b.d)
                    XCTAssertLessThanOrEqual(abs(a.difference(b)) * 6, a.d * b.d)
                }
            }
        }
    }

    @MainActor func testTrianglePromptsAndCornerMarksByLevel() throws {
        for level in levels.dropFirst() {
            let board = GeometryLesson.deal(triangles: true, level: level)[1]
            let suffix = level == .little ? " לפי הזווית המסומנת" : ""
            XCTAssertEqual(board.prompts.instruction, "חברו את המשולש לסוג שלו" + suffix)
            let spoken = try XCTUnwrap(Reading.lookup(board.prompts.instruction))
            let extra = level == .little ? " lefˈi hazavˈit hamesumˈenet" : ""
            XCTAssertEqual(spoken.ipa, "χabeʁˈu ʔet hameʃulˈaʃ lasˈuɡ ʃelˈo" + extra)
            XCTAssertEqual(spoken.spans.count, spoken.sounds.count)

            let corner = GeometryLesson.deal(triangles: false, level: level)[1]
            XCTAssertEqual(corner.prompts.instruction, "חברו לפי הזווית המסומנת")
            for degrees in [72, 90, 106] {
                let cue = GeometryLesson.LessonKind.largest.mark(level, degrees: degrees)
                if level == .teen {
                    XCTAssertEqual(cue, degrees == 90 ? .rightSquare : .none)
                } else {
                    XCTAssertEqual(cue, .highlight)
                }
                XCTAssertEqual(GeometryLesson.LessonKind.corner.mark(level, degrees: degrees), .highlight)
                XCTAssertEqual(GeometryLesson.LessonKind.ray.mark(level, degrees: degrees), .highlight)
            }
        }
    }

    func testRotatedCrossingsAndAnswerMapping() {
        let masks = [6, 4, 2, 7]
        for level in [Level.big, .teen] {
            for relation in 0..<4 {
                for _ in 0..<12 {
                    let lines = Crossings(level, relation: relation)
                    XCTAssertEqual(lines.answer, lines.reference ^ masks[relation])
                    for i in 0..<8 {
                        XCTAssertEqual(lines.hit(lines.badge(i)), i)
                        XCTAssertNil(lines.hit(lines.center(i)))
                    }
                }
            }
        }
    }

    func testClockModesMinuteCarryAndPlacement() {
        XCTAssertEqual(ClockTime(715).turn(30, short: false, step: 5).minutes, 0)
        XCTAssertEqual(ClockTime(0).turn(-30, short: false, step: 5).digital, "11:55")
        XCTAssertTrue(ClockTime(355).acceptsHand(true, at: 177.5, radius: 0.44))
        XCTAssertTrue(ClockTime(355).acceptsHand(true, at: 150, radius: 0.85))
        XCTAssertFalse(ClockTime(355).acceptsHand(true, at: 177.5, radius: 0.85))
        for level in levels.dropFirst() {
            let rounds = ClockLesson.deal(level)
            XCTAssertEqual(rounds.count, 12)
            let pairs = rounds.filter { $0.mode == .read || $0.mode == .set }
            XCTAssertEqual(Set(pairs.map { $0.target.hour }).count, 8)
            if level == .teen {
                let mins = Set(pairs.map { $0.target.minute })
                XCTAssertEqual(mins.count, 8)
                XCTAssertTrue(mins.allSatisfy { $0.isMultiple(of: 5) })
                XCTAssertGreaterThanOrEqual(mins.filter { !$0.isMultiple(of: 15) }.count, 6)
            }
            for round in rounds {
                switch round.mode {
                case .read:
                    XCTAssertTrue(round.choices.contains(round.target))
                    XCTAssertEqual(Set(round.choices).count, level == .little ? 3 : 4)
                    XCTAssertEqual(round.showsNumeral(0, hint: false), level != .teen)
                    XCTAssertTrue(round.showsNumeral(0, hint: true))
                case .set:
                    XCTAssertNotEqual(round.target, round.start)
                    XCTAssertEqual(round.showsNumeral(0, hint: false), level != .teen)
                    XCTAssertTrue(round.showsNumeral(0, hint: true))
                case .hours, .minutes: XCTAssertEqual(Set(round.pieces).count, [0, 3, 6, 12][level.rawValue])
                case .hands:
                    XCTAssertNotEqual(round.target.minute / 5, round.target.hour % 12)
                    XCTAssertEqual(round.showsNumeral(0, hint: false), level != .teen)
                    XCTAssertTrue(round.showsNumeral(0, hint: true))
                }
            }
        }
    }

    func testShelfPhasesAndPackaging() {
        let ids = ["SHELF_NUMBERS", "SHELF_COLORS", "SHELF_SHAPES", "SHELF_ADD", "SHELF_SUBTRACT", "SHELF_MULTIPLY", "SHELF_POWER"]
        let starts = [0, 0, 0, 1, 2, 2, 3]
        for (i, id) in ids.enumerated() {
            for level in levels.dropFirst(starts[i]) where id != "SHELF_COLORS" || level != .teen {
                for _ in 0..<10 {
                    let rounds = ShelfLesson.deal(id, level: level)
                    XCTAssertEqual(rounds.count, 12)
                    for (step, round) in rounds.enumerated() {
                        XCTAssertEqual(round.targets.count, id == "SHELF_COLORS" ? 2 : 2 + step / 4)
                        let half = round.objects.count / 2
                        XCTAssertTrue(round.targets.contains { $0 < half })
                        XCTAssertTrue(round.targets.contains { $0 >= half })
                        XCTAssertFalse(round.objects.contains(.food("shelf_egg", 12)))
                        if step > 0 { XCTAssertNotEqual(round.prompt, rounds[step - 1].prompt) }
                        let values = round.targets.map { round.objects[$0].value }
                        XCTAssertEqual(Set(values).count, 1)
                        if case let .biscuit(shape, _, _) = round.correct, shape == 6 || shape == 7 {
                            for object in round.objects {
                                if case let .biscuit(other, _, _) = object { XCTAssertNotEqual(other, 2) }
                            }
                        }
                    }
                }
            }
        }
    }
}
