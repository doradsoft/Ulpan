import XCTest
@testable import Ulpan

final class BlockModelsTests: XCTestCase {
    private let levels: [(Level, Int, Int)] = [(.little, 3, 3), (.big, 4, 5), (.teen, 5, 7)]

    private func connected(_ cells: Set<BlockCell>) -> Bool {
        guard let start = cells.first else { return false }
        var remaining = cells
        var frontier = [start]
        while let point = frontier.popLast() {
            guard remaining.remove(point) != nil else { continue }
            frontier += [point.translated(0, 1), point.translated(1, 0), point.translated(0, -1), point.translated(-1, 0)]
        }
        return remaining.isEmpty
    }

    func testEveryOrientationIsATilingWithConnectedPiecesAndNoHoles() throws {
        let game = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "BLOCK_MODELS" })
        XCTAssertEqual(game.levels, [.little, .big, .teen])
        XCTAssertNotNil(Reading.lookup(BlockBuild.question))
        for piece in BlockBuild.deal(.teen)[0].pieces {
            XCTAssertEqual(piece.reading.text, BlockBuild.palette[piece.color].0)
            XCTAssertFalse(piece.reading.ipa.isEmpty)
        }
        for (level, side, count) in levels {
            let board = Set((0..<(side * side)).map { BlockCell($0 % side, $0 / side) })
            // Flood the complement from outside the board to detect enclosed holes.
            let padded = Set((-1...side).flatMap { x in (-1...side).map { y in BlockCell(x, y) } })
            for pattern in BlockBuild.patterns(level) {
                for reflection in [false, true] {
                    for turns in 0..<4 {
                        let build = BlockBuild(pattern, turns: turns, mirror: reflection)
                        XCTAssertEqual(build.side, side)
                        XCTAssertEqual(build.pieces.count, count)
                        XCTAssertEqual(Set(build.pieces.map(\.color)).count, count)
                        XCTAssertEqual(Set(build.model.keys), board)
                        XCTAssertEqual(build.pieces.reduce(0) { $0 + $1.target.count }, board.count)
                        for piece in build.pieces {
                            XCTAssertTrue(connected(piece.target), pattern)
                            XCTAssertTrue(connected(padded.subtracting(piece.target)), pattern)
                            XCTAssertTrue(piece.target.allSatisfy { build.model[$0] == piece.color })
                            XCTAssertEqual(piece.shape, piece.shape.quarterTurn().quarterTurn().quarterTurn().quarterTurn())
                        }
                        if level == .little {
                            XCTAssertTrue(build.pieces.allSatisfy(\.oriented))
                        } else {
                            XCTAssertTrue(build.pieces.contains { piece in
                                let home = piece.target.relativeCells()
                                return home.quarterTurn().quarterTurn() != home && piece.shape.quarterTurn() == home
                            }, pattern)
                        }
                    }
                }
            }
        }
    }

    func testAnyOrderAndEveryHandleCanCompleteEachBuild() throws {
        for (level, _, _) in levels {
            let builds = BlockBuild.deal(level)
            XCTAssertEqual(builds.count, 4)
            XCTAssertEqual(Set(builds.map(\.pattern)).count, 4)
            for var build in builds {
                for index in build.pieces.indices.reversed() {
                    build.select(index)
                    XCTAssertEqual(build.guide, index)
                    let target = build.pieces[index].target
                    let point = try XCTUnwrap(target.first)
                    if !build.pieces[index].oriented {
                        XCTAssertEqual(build.place(index, at: point), false)
                        XCTAssertTrue(build.available(index))
                        XCTAssertEqual(build.selected, index)
                        for _ in 0..<3 where !build.pieces[index].oriented { build.turn() }
                    }
                    let piece = build.pieces[index]
                    XCTAssertTrue(piece.oriented)
                    for cell in target {
                        for handle in piece.shape {
                            let preview = build.footprint(index, at: cell, handle: handle)
                            XCTAssertEqual(preview, target)
                            XCTAssertTrue(build.fits(index, cells: preview))
                        }
                    }
                    let handle = try XCTUnwrap(piece.shape.first)
                    let result = build.place(index, at: point, handle: handle)
                    if index == 0 { XCTAssertEqual(result, true) } else { XCTAssertNil(result) }
                    XCTAssertNil(build.selected)
                    XCTAssertFalse(build.available(index))
                    XCTAssertNil(build.place(index, at: point))
                    XCTAssertFalse(build.fits(index, cells: target))
                }
                XCTAssertTrue(build.complete)
                XCTAssertNil(build.guide)
            }
        }
    }

    func testAParallelBarOfAnotherColorCannotScoreAndTheWrongPreviewKeepsTheGrabbedCell() throws {
        var build = BlockBuild("AAA/BBB/CCC", turns: 0, mirror: false)
        let a = build.pieces[0], b = build.pieces[1]
        XCTAssertEqual(a.shape, b.shape)
        XCTAssertNotEqual(a.color, b.color)
        let other = try XCTUnwrap(b.target.first { $0.x == 1 })
        let handle = BlockCell(1, 0)
        let preview = build.footprint(0, at: other, handle: handle)
        XCTAssertEqual(preview, b.target)
        XCTAssertFalse(build.fits(0, cells: preview))
        XCTAssertFalse(build.fits(0, cells: Set(a.target.dropLast())))
        XCTAssertEqual(build.place(0, at: other, handle: handle), false)
        XCTAssertEqual(build.guide, 0)
        build.turn()
        XCTAssertEqual(build.pieces[0].shape, a.shape)
        XCTAssertNil(build.place(0, at: BlockCell(-1, 0)))
        XCTAssertTrue(build.placed.isEmpty)
        XCTAssertNil(build.place(0, at: try XCTUnwrap(a.target.first)))
        XCTAssertTrue(build.placed.contains(0))
    }

    func testPhysicalCellsAndTrayStayInBoundsOnPhoneTabletAndLandscape() {
        for (width, height) in [(320, 330), (375, 580), (800, 820), (680, 168), (1080, 540)] {
            let bounds = CGRect(x: 0, y: 0, width: CGFloat(width), height: CGFloat(height))
            for (_, side, count) in levels {
                let frames = BlockFrames(size: bounds.size, side: side, count: count)
                let all = frames.slots + [frames.board, frames.model]
                for (index, rect) in all.enumerated() {
                    XCTAssertTrue(bounds.contains(rect))
                    XCTAssertFalse(all.prefix(index).contains { $0.intersects(rect) })
                }
                XCTAssertNil(frames.cell(at: frames.model.origin))
                for x in 0..<side {
                    for y in 0..<side {
                        let point = CGPoint(x: frames.board.minX + (CGFloat(x) + 0.5) * frames.unit,
                                            y: frames.board.minY + (CGFloat(y) + 0.5) * frames.unit)
                        XCTAssertEqual(frames.cell(at: point), BlockCell(x, y))
                    }
                }
            }
        }
    }
}
