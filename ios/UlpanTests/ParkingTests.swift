import XCTest
@testable import Ulpan

final class ParkingTests: XCTestCase {
    private let book = ParkingBook.shared

    func testOfflineCatalogAndIncreasingDifficulty() throws {
        let game = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "PARKING" })
        XCTAssertEqual(game.levels, [.little, .big, .teen])
        XCTAssertNotNil(Reading.lookup(ParkingRound.question))
        XCTAssertEqual(book.boards.count, 30)
        XCTAssertEqual(Set(book.boards.map(\.signature)).count, 30)
        let bands: [(Level, ClosedRange<Int>)] = [(.little, 2...3), (.big, 4...6), (.teen, 7...11)]
        for (level, band) in bands {
            let lots = book.pool(level)
            XCTAssertEqual(lots.count, 10)
            XCTAssertEqual(Set(lots.map { $0.moves.count }), Set(band))
            for _ in 0..<12 {
                let game = book.deal(level)
                XCTAssertEqual(game.count, 4)
                XCTAssertEqual(Set(game.map(\.signature)).count, 4)
                let lengths = game.map { $0.moves.count }
                XCTAssertEqual(lengths, lengths.sorted())
                XCTAssertTrue(lengths.allSatisfy(band.contains))
            }
        }
    }

    /// Check the physical rectangles independently of the bit masks used by the solver.
    private func checkLayout(_ round: ParkingRound) {
        let lot = round.lot
        var occupied = Set<Int>()
        for (i, car) in lot.cars.enumerated() {
            XCTAssertTrue([2, 3].contains(car.length))
            let rect = round.rect(i, unit: 1)
            XCTAssertTrue(CGRect(x: 0, y: 0, width: 6, height: 6).contains(rect))
            if car.vertical {
                XCTAssertEqual(rect.minX, CGFloat(car.x))
                XCTAssertEqual(rect.size, CGSize(width: 1, height: CGFloat(car.length)))
            } else {
                XCTAssertEqual(rect.minY, CGFloat(car.y))
                XCTAssertEqual(rect.size, CGSize(width: CGFloat(car.length), height: 1))
            }
            for d in 0..<car.length {
                let x = Int(rect.minX) + (car.vertical ? 0 : d)
                let y = Int(rect.minY) + (car.vertical ? d : 0)
                XCTAssertTrue(occupied.insert(x + y * 6).inserted)
            }
        }
    }

    func testAllThirtyWitnessesAndLiveShortestPaths() throws {
        for lot in book.boards {
            let red = try XCTUnwrap(lot.cars.first)
            XCTAssertFalse(red.vertical)
            XCTAssertEqual(red.y, 2)
            XCTAssertEqual(red.length, 2)
            let route = try XCTUnwrap(lot.shortest(from: lot.start))
            XCTAssertEqual(route.count, lot.moves.count, lot.signature)
            for path in [lot.moves, route] {
                var round = ParkingRound(lot)
                checkLayout(round)
                for (i, move) in path.enumerated() {
                    XCTAssertFalse(round.complete)
                    let prior = round.position(move.car)
                    XCTAssertTrue(round.slide(move))
                    XCTAssertEqual(round.position(move.car), prior + move.steps)
                    XCTAssertEqual(round.history.count, i + 1)
                    checkLayout(round)
                }
                XCTAssertTrue(round.complete)
                XCTAssertEqual(round.rect(0, unit: 1).maxX, 6)
                XCTAssertEqual(lot.shortest(from: round.state), [])
                XCTAssertFalse(round.slide(ParkingMove(0, -1)))
                for _ in path { round.undo() }
                XCTAssertEqual(round.state, lot.start)
                XCTAssertTrue(round.history.isEmpty)
            }
        }
    }

    func testClearingTheLaneAloneDoesNotWinAndOneCellTapsCanFinish() throws {
        let lot = try XCTUnwrap(book.boards.first)
        var round = ParkingRound(lot)
        let last = try XCTUnwrap(lot.moves.last)
        XCTAssertEqual(last.car, 0)
        for step in lot.moves.dropLast() { XCTAssertTrue(round.slide(step)) }
        XCTAssertFalse(round.complete)
        XCTAssertEqual(lot.shortest(from: round.state), [last])
        round.select(0)
        for i in 1...last.steps {
            let move = ParkingMove(round.selected, 1)
            XCTAssertTrue(round.slide(move))
            XCTAssertEqual(round.complete, i == last.steps)
        }
    }

    func testDragIsClampedAtTheFirstBlockerEvenWithAnEmptyDestinationBeyond() throws {
        let lot = try XCTUnwrap(book.boards.first { lot in
            let exit = lot.cars[0].masks.last!
            let free = lot.cars.dropFirst().allSatisfy { ($0.masks[$0.start] & exit) == 0 }
            return free && lot.limits(0, in: lot.start).upperBound < 4 - lot.cars[0].x
        })
        var round = ParkingRound(lot)
        XCTAssertFalse(round.slide(ParkingMove(0, 4 - lot.cars[0].x)))
        XCTAssertFalse(round.slide(ParkingMove(0, 0)))
        XCTAssertFalse(round.slide(ParkingMove(-1, 1)))
        XCTAssertFalse(round.slide(ParkingMove(lot.cars.count, 1)))
        XCTAssertEqual(round.state, lot.start)
        XCTAssertTrue(round.history.isEmpty)
        for board in book.boards {
            let puzzle = ParkingRound(board)
            for (index, car) in board.cars.enumerated() {
                let range = board.limits(index, in: puzzle.state)
                let sideways = car.vertical ? CGSize(width: 180, height: 0) : CGSize(width: 0, height: 180)
                XCTAssertEqual(puzzle.travel(index, translation: sideways, unit: 50), 0)
                for sign in [-1, 1] {
                    let distance = CGFloat(sign * 1000)
                    let drag = car.vertical ? CGSize(width: 3, height: distance) : CGSize(width: distance, height: 3)
                    let delta = puzzle.travel(index, translation: drag, unit: 50)
                    XCTAssertEqual(delta, CGFloat(sign < 0 ? range.lowerBound : range.upperBound))
                    let rect = puzzle.rect(index, unit: 50, offset: delta)
                    XCTAssertTrue(CGRect(x: 0, y: 0, width: 300, height: 300).contains(rect))
                    for other in board.cars.indices where other != index {
                        let interior = rect.insetBy(dx: 1, dy: 1)
                        XCTAssertFalse(interior.intersects(puzzle.rect(other, unit: 50)))
                    }
                }
            }
        }
    }

    func testHintAfterADetourAvoidsTheNewObstacleAndResetRestoresTheSameLot() throws {
        let lot = try XCTUnwrap(book.boards.first { $0.signature == "0,2,2,false/5,2,2,true/1,1,2,false" })
        var round = ParkingRound(lot)
        // Put a car above the vertical one, blocking its original upward move.
        XCTAssertTrue(round.slide(ParkingMove(2, 3)))
        let detour = round.state
        let original = try XCTUnwrap(lot.moves.first)
        XCTAssertFalse(round.slide(original))
        XCTAssertEqual(round.state, detour)
        let advice = try XCTUnwrap(lot.shortest(from: detour))
        XCTAssertEqual(advice, [ParkingMove(1, 1), ParkingMove(0, 4)])
        for step in advice { XCTAssertTrue(round.slide(step)) }
        XCTAssertTrue(round.complete)
        round.undo()
        round.undo()
        XCTAssertEqual(round.state, detour)
        round.reset()
        XCTAssertEqual(round.state, lot.start)
        XCTAssertEqual(round.selected, 0)
        XCTAssertTrue(round.history.isEmpty)
    }
}
