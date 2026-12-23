import XCTest
@testable import Ulpan

final class InteractiveGamesTests: XCTestCase {
    func testFacePartsDealsHitZonesAndSpokenReadings() {
        XCTAssertEqual(Set(FacePart.allCases.map(\.label)),
                       Set(["אף", "אוזניים", "עיניים", "פה", "ריסים", "גבות", "לחיים"]))
        XCTAssertEqual(FacePart.deal(level: .baby).count, 5)
        XCTAssertEqual(Set(FacePart.deal(level: .little)).count, 7)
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

    func testCipherDealsConsistentBijectionAndWordSpaces() {
        XCTAssertNotNil(Reading.lookup("גלו את המשפט בכתב הסתרים"))
        for level in [Level.little, .big, .teen] {
            let puzzles = CipherPuzzle.deal(level: level)
            XCTAssertEqual(puzzles.count, 5)
            XCTAssertEqual(Set(puzzles.map(\.sentence)).count, 5)
            for p in puzzles {
                XCTAssertGreaterThanOrEqual(p.words.count, 2)
                XCTAssertEqual(p.mapping.count, Set(p.mapping.values).count)
                XCTAssertEqual(p.mapping.count, p.legend.count)
                XCTAssertFalse(p.letterIndices.isEmpty)
            }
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

    func testBoardGamesHaveValidMovesCapturesPegSolutionsAndSudokuUniqueness() {
        for q in ["בצעו את המהלך המתאים בשחמט", "בצעו את ההכאה בדמקה",
                  "קפצו מעל גולות עד שתישאר אחת", "השלימו את הסודוקו בלי חזרות"] {
            XCTAssertNotNil(Reading.lookup(q), q)
        }
        for level in [Level.little, .big, .teen] {
            for p in ChessPuzzle.deal(level: level) {
                XCTAssertTrue(p.legalMoves(from: p.solutionFrom).contains(p.solutionTo))
            }
            for p in CheckersPuzzle.deal(level: level) {
                let white = p.initial.first { $0.white }!.at
                XCTAssertFalse(CheckersPuzzle.captures(in: p.initial, from: white).isEmpty)
            }
            let (pegs, jumps) = PegBoard.generate(targetPegs: level == .teen ? 10 : (level == .big ? 7 : 4))
            var cur = pegs
            for j in jumps {
                cur.remove(j.from); cur.remove(j.over); cur.insert(j.to)
            }
            XCTAssertEqual(cur.count, 1)
            let s = SudokuPuzzle.generate(level: level)
            let full = Set(1...s.size)
            for r in 0..<s.size {
                XCTAssertEqual(Set((0..<s.size).map { s.solution[r * s.size + $0] }), full)
            }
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
