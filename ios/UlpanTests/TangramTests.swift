import XCTest
@testable import Ulpan

final class TangramTests: XCTestCase {
    private let pack = TangramPack.shared

    func testSharedLessonsAndDifficulty() throws {
        let game = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "TANGRAM" })
        XCTAssertEqual(game.levels, [.big, .teen])
        XCTAssertNotNil(Reading.lookup(TangramRound.question))
        XCTAssertEqual(pack.shapes.count, 7)
        XCTAssertEqual(Set(pack.targets.map(\.name)).count, 7)
        for (level, count) in [(Level.big, 3), (.teen, 4)] {
            let targets = pack.deal(level)
            XCTAssertEqual(targets.count, count)
            XCTAssertEqual(Set(targets.map(\.name)).count, count)
        }
        for target in pack.targets {
            XCTAssertEqual(target.reading.text, target.name)
            XCTAssertFalse(target.reading.ipa.isEmpty)
            let big = TangramRound(target, level: .big)
            let teen = TangramRound(target, level: .teen)
            XCTAssertEqual(big.state.angles, target.solution.map(\.k))
            XCTAssertNotEqual(teen.state.angles[0], target.solution[0].k)
            XCTAssertNotEqual(teen.state.angles[6] & 4, target.solution[6].k & 4)
            XCTAssertEqual(teen.tray.sorted(), Array(0..<7))
        }
        for i in 0..<7 { XCTAssertFalse(TangramRound.reading(i).ipa.isEmpty) }
    }

    func testExactQuarterRegionsOnBothDiagonals() {
        let a = TangramPoint(0, 0), b = TangramPoint(1, 0), c = TangramPoint(1, 1), d = TangramPoint(0, 1)
        let top = TangramPoint(2, 1), right = TangramPoint(3, 2)
        let bottom = TangramPoint(2, 3), left = TangramPoint(1, 2)
        XCTAssertEqual([a, b, d].quarterRegions, [top, left])
        XCTAssertEqual([b, c, d].quarterRegions, [right, bottom])
        XCTAssertEqual([a, b, c].quarterRegions, [top, right])
        XCTAssertEqual([a, c, d].quarterRegions, [bottom, left])
        XCTAssertEqual([a, b, c, d].quarterRegions, [top, right, bottom, left])
        for (index, size) in [32, 32, 16, 8, 8, 16, 16].enumerated() {
            for k in 0..<8 {
                XCTAssertEqual(TangramRound.region(index, TangramPose(-1, 3, k)).count, size)
            }
        }
    }

    func testEverySilhouetteHasAnExactSolutionByTapAndDragInAnyOrder() {
        for target in pack.targets {
            for level in [Level.big, .teen] {
                var round = TangramRound(target, level: level)
                XCTAssertEqual(round.goal.count, 128)
                XCTAssertEqual(target.solution.count, 7)
                var covered = Set<TangramPoint>()
                for (step, index) in round.tray.enumerated() {
                    let pose = target.solution[index]
                    round.select(index)
                    if pose.k / 4 != round.state.angles[index] / 4 { round.flip() }
                    for _ in 0..<3 where round.state.angles[index] != pose.k { round.turn() }
                    XCTAssertEqual(round.state.angles[index], pose.k)
                    let area = TangramRound.region(index, pose)
                    XCTAssertTrue(covered.isDisjoint(with: area))
                    covered.formUnion(area)
                    let point = TangramRound.polygon(index, pose).center
                    XCTAssertEqual(round.snap(index, to: point), pose, target.name)
                    let handle = CGPoint(x: CGFloat(round.shape(index)[0].x), y: CGFloat(round.shape(index)[0].y))
                    let finger = CGPoint(x: CGFloat(pose.x) + handle.x + 0.17, y: CGFloat(pose.y) + handle.y - 0.12)
                    XCTAssertEqual(round.snap(index, to: finger, handle: handle), pose)
                    XCTAssertTrue(round.place(index, pose), target.name)
                    XCTAssertEqual(round.hit(point), index)
                    XCTAssertEqual(round.complete, step == 6)
                }
                XCTAssertEqual(covered, round.goal)
            }
        }
    }

    func testAlsoAcceptsADifferentPartitionOfTheBoat() throws {
        let boat = try XCTUnwrap(pack.targets.first { $0.name == "סירה" })
        var round = TangramRound(boat, level: .big)
        // The square moves up into the sail and a large triangle now crosses the hull seam.
        let alternate = [
            TangramPose(0, 0, 2), TangramPose(2, 2, 2), TangramPose(0, 4, 0),
            TangramPose(6, 0, 2), TangramPose(6, 4, 0), TangramPose(6, 2, 0), TangramPose(6, 4, 4),
        ]
        XCTAssertNotEqual(alternate[5], boat.solution[5])
        for (index, pose) in alternate.enumerated() { XCTAssertTrue(round.place(index, pose)) }
        XCTAssertTrue(round.complete)
    }

    func testRejectsOverlapAndExcursionsAndMovesAtomically() throws {
        let boat = try XCTUnwrap(pack.targets.first { $0.name == "סירה" })
        var round = TangramRound(boat, level: .big)
        let initial = round.state
        let left = boat.solution[0], right = boat.solution[1]
        XCTAssertTrue(round.place(0, left))
        XCTAssertFalse(round.place(1, left))
        XCTAssertEqual(round.count, 1)
        XCTAssertFalse(round.place(0, TangramPose(-1, left.y, left.k)))
        XCTAssertEqual(round.state.placements[0], left)
        XCTAssertFalse(round.fits(0, TangramPose(0, 0, 3)))
        XCTAssertTrue(round.place(0, right))
        XCTAssertEqual(round.count, 1)
        XCTAssertEqual(round.state.placements[0], right)
        round.undo()
        XCTAssertEqual(round.state.placements[0], left)
        round.select(0)
        round.flip()
        XCTAssertEqual(round.count, 1)
        round.select(0)
        XCTAssertEqual(round.count, 0)
        round.undo()
        XCTAssertEqual(round.state.placements[0], left)
        round.select(0)
        round.turn()
        XCTAssertEqual(round.count, 0)
        round.undo()
        XCTAssertEqual(round.state.placements[0], left)
        round.reset()
        XCTAssertEqual(round.state, initial)
        XCTAssertFalse(round.canUndo)
    }

    func testLayoutAndDropCoordinatesForCompactAndWideScreens() {
        for target in pack.targets {
            let round = TangramRound(target, level: .big)
            for (w, h) in [(320, 340), (360, 580), (640, 175), (830, 840), (1080, 540)] {
                let bounds = CGRect(x: 0, y: 0, width: CGFloat(w), height: CGFloat(h))
                let layout = TangramLayout(bounds.size, round: round)
                let rects = layout.slots + [layout.board]
                for (i, rect) in rects.enumerated() {
                    XCTAssertTrue(bounds.contains(rect))
                    XCTAssertFalse(rects.prefix(i).contains { $0.intersects(rect) })
                }
                for (slot, index) in round.tray.enumerated() {
                    let pose = target.solution[index]
                    let shape = round.shape(index)
                    let (origin, scale) = layout.tile(slot, shape: shape)
                    let finger = CGPoint(x: origin.x + shape.center.x * scale, y: origin.y + shape.center.y * scale)
                    let handle = layout.handle(slot, shape: shape, from: finger)
                    let center = TangramRound.polygon(index, pose).center
                    let drop = CGPoint(x: layout.board.minX + center.x * layout.unit,
                                       y: layout.board.minY + center.y * layout.unit)
                    XCTAssertEqual(round.snap(index, to: layout.lattice(drop), handle: handle), pose)
                }
            }
        }
    }
}
