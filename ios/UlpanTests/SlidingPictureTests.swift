import XCTest
@testable import Ulpan

final class SlidingPictureTests: XCTestCase {
    private let levels: [(Level, Int, Int)] = [(.little, 3, 8), (.big, 4, 32), (.teen, 5, 80)]

    @MainActor func testThreeAttributedPaintingsPreferTheCurrentReadingOrSeason() throws {
        let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "SLIDING_PICTURE" })
        XCTAssertEqual(lesson.levels, [.little, .big, .teen])
        XCTAssertNotNil(Reading.lookup(SlidingPictureRound.question))
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        let available = VisualLibrary.shared.scenes
        let matching = available.filter { $0.matches(day) }
        XCTAssertFalse(matching.isEmpty)
        for (level, side, _) in levels {
            let rounds = SlidingPictureRound.deal(level, day: day)
            XCTAssertEqual(rounds.count, 3)
            XCTAssertEqual(Set(rounds.map { $0.scene.image }).count, 3)
            XCTAssertTrue(rounds.prefix(matching.count).allSatisfy { $0.scene.matches(day) })
            for round in rounds {
                let scene = try XCTUnwrap(available.first { $0.image == round.scene.image })
                XCTAssertNotNil(Art.load(scene.image))
                XCTAssertEqual(round.side, side)
                XCTAssertFalse(round.scene.story.isEmpty)
                XCTAssertEqual(round.scene.story, scene.story)
                XCTAssertEqual(round.scene.caption, scene.caption)
                XCTAssertEqual(round.scene.alt, scene.alt)
            }
        }
    }

    func testEveryScrambleCanBePlayedBackToExactCompletion() {
        for (level, side, count) in levels {
            for scene in VisualLibrary.shared.scenes {
                var board = SlidingPictureRound(scene, level: level)
                XCTAssertEqual(board.scramble.count, count)
                XCTAssertFalse(SlidingPictureRound.trivial(board.start, side: side))
                let solved = Array(0..<(side * side))
                var order = solved
                var gap = solved.count - 1
                var back = [Int]()
                for move in board.scramble {
                    XCTAssertTrue(SlidingPictureRound.neighbors(gap, move, side: side))
                    XCTAssertNotEqual(move, back.last)
                    back.append(gap)
                    order.swapAt(gap, move)
                    gap = move
                    XCTAssertNotEqual(order, solved)
                }
                XCTAssertEqual(order, board.start)
                XCTAssertEqual(board.gap, gap)
                for slot in back.reversed() {
                    XCTAssertFalse(board.complete)
                    XCTAssertTrue(board.slide(slot))
                    XCTAssertEqual(board.gap, slot)
                }
                XCTAssertTrue(board.complete)
                XCTAssertEqual(board.tiles, solved)
                XCTAssertEqual(board.gap, board.hidden)
                XCTAssertFalse(board.slide(board.hidden - 1))
            }
        }
    }

    func testOnlyTheFourPhysicalNeighborsCanSlideAndNoTrivialDealIsAllowed() {
        for (_, side, _) in levels {
            var order = Array(0..<(side * side))
            let last = order.count - 1
            XCTAssertTrue(SlidingPictureRound.trivial(order, side: side))
            order.swapAt(last, last - 1)
            XCTAssertTrue(SlidingPictureRound.trivial(order, side: side))
            order.swapAt(last - 1, last - 2)
            XCTAssertFalse(SlidingPictureRound.trivial(order, side: side))
            for slot in order.indices {
                for other in -1...order.count {
                    let upOrDown = abs(slot - other) == side
                    let leftOrRight = abs(slot - other) == 1 && slot / side == other / side
                    let allowed = order.indices.contains(other) && (upOrDown || leftOrRight)
                    XCTAssertEqual(SlidingPictureRound.neighbors(slot, other, side: side), allowed)
                }
            }
        }
    }

    func testTouchMovesOnTheCorrectAxisAndUndoRestartPreserveTheDeal() throws {
        let scene = try XCTUnwrap(VisualLibrary.shared.scenes.first)
        for (level, side, _) in levels {
            var board = SlidingPictureRound(scene, level: level)
            let original = board.tiles
            let gap = board.gap
            let unit: CGFloat = 84
            for slot in original.indices {
                let x = CGFloat(gap % side - slot % side), y = CGFloat(gap / side - slot / side)
                let toward = CGSize(width: x * 38, height: y * 38)
                if board.movable(slot) {
                    XCTAssertTrue(board.accepts(from: slot, translation: toward, unit: unit))
                    XCTAssertEqual(board.travel(from: slot, translation: toward, unit: unit), toward)
                    let beyond = CGSize(width: x * 120, height: y * 120)
                    XCTAssertEqual(board.travel(from: slot, translation: beyond, unit: unit),
                                   CGSize(width: x * unit, height: y * unit))
                    for swipe in [CGSize(width: -x * 38, height: -y * 38),
                                  CGSize(width: y * 38, height: x * 38),
                                  CGSize(width: x * 3, height: y * 3),
                                  CGSize(width: (x + y) * 38, height: (x + y) * 38)] {
                        XCTAssertFalse(board.accepts(from: slot, translation: swipe, unit: unit))
                    }
                    XCTAssertTrue(board.slide(slot))
                    XCTAssertEqual(board.tiles[gap], original[slot])
                    XCTAssertEqual(board.gap, slot)
                    board.undo()
                } else {
                    XCTAssertFalse(board.accepts(from: slot, translation: toward, unit: unit))
                    XCTAssertFalse(board.slide(slot))
                }
                XCTAssertEqual(board.tiles, original)
                XCTAssertTrue(board.moves.isEmpty)
            }
            let first = try XCTUnwrap(original.indices.first { board.movable($0) })
            XCTAssertTrue(board.slide(first))
            let second = try XCTUnwrap(original.indices.first { $0 != gap && board.movable($0) })
            XCTAssertTrue(board.slide(second))
            XCTAssertNotEqual(board.tiles, original)
            board.restart()
            board.undo()
            XCTAssertEqual(board.tiles, original)
            XCTAssertTrue(board.moves.isEmpty)
        }
    }

    func testSquareCropCoversThePhysicalCenterInReadingIndependentOrder() throws {
        let scene = try XCTUnwrap(VisualLibrary.shared.scenes.first)
        for (level, side, _) in levels {
            let board = SlidingPictureRound(scene, level: level)
            for (width, height) in [(800, 450), (750, 500), (450, 800)] {
                let size = CGSize(width: CGFloat(width), height: CGFloat(height))
                let square = min(size.width, size.height)
                let first = board.source(0, in: size), last = board.source(board.hidden, in: size)
                XCTAssertEqual(first.minX, (size.width - square) / 2, accuracy: 0.001)
                XCTAssertEqual(first.minY, (size.height - square) / 2, accuracy: 0.001)
                XCTAssertEqual(last.maxX, size.width - first.minX, accuracy: 0.001)
                XCTAssertEqual(last.maxY, size.height - first.minY, accuracy: 0.001)
                for i in board.tiles.indices {
                    let tile = board.source(i, in: size)
                    XCTAssertEqual(tile.width, square / CGFloat(side), accuracy: 0.001)
                    XCTAssertEqual(tile.width, tile.height)
                    if i % side > 0 {
                        XCTAssertEqual(board.source(i - 1, in: size).maxX, tile.minX, accuracy: 0.001)
                    }
                    if i >= side {
                        XCTAssertEqual(board.source(i - side, in: size).maxY, tile.minY, accuracy: 0.001)
                    }
                }
            }
        }
    }
}
