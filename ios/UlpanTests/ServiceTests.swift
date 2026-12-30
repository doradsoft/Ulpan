import XCTest
@testable import Ulpan

final class ServiceTests: XCTestCase {
    private let tracks = [
        "IDF": ["סגן משנה", "סגן", "סרן"],
        "POLICE": ["מפקח משנה", "מפקח", "פקד"],
        "MDA": ["מתן", "מתן שני", "מתן מתקדם"],
        "FIRE_RESCUE": ["להב משנה", "להב", "רשף"],
    ]

    private func lesson(_ topic: String, _ kind: String) throws -> Lesson {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == topic + "_" + kind })
        XCTAssertEqual(card.topics, [topic])
        XCTAssertEqual(card.levels, kind == "DEPOT" ? [.little, .big, .teen] : [.big, .teen])
        return card
    }

    @MainActor
    func testOfflinePromptAndWordReadingsLoadWithEachService() throws {
        let reader = BoardReader()
        for topic in tracks.keys {
            for kind in ["RANKS", "UNITS", "DEPOT"] where (topic, kind) != ("MDA", "UNITS") {
                let card = try lesson(topic, kind)
                reader.useVocabulary(for: card, level: .big)
                for text in ServicePack.pack(for: card).vocabulary {
                    let reading = try XCTUnwrap(reader.reading(text), text)
                    XCTAssertFalse(reading.ipa.isEmpty, text)
                    XCTAssertEqual(reading.text, text)
                }
            }
        }
    }

    func testBadgesStayWithTheirNamesAndOnlyTeenUsesTheTrackOrder() throws {
        XCTAssertEqual(Set(ServicePack.all.keys), Set(tracks.keys))
        for (topic, names) in tracks {
            let card = try lesson(topic, "RANKS")
            let pack = ServicePack.pack(for: card)
            XCTAssertEqual(pack.ranks.map(\.name), names)
            XCTAssertFalse(pack.track.isEmpty)
            let art = Dictionary(uniqueKeysWithValues: pack.ranks.map { ($0.name, $0.art) })
            for (i, name) in names.enumerated() {
                let file = try XCTUnwrap(art[name])
                XCTAssertEqual(file, "rank_\(topic.lowercased())_\(i + 1)")
                XCTAssertNotNil(Art.load(file), file)
            }
            for level in card.levels {
                let round = ServiceRound(card, level: level)
                XCTAssertEqual(round.heading, pack.track)
                XCTAssertEqual(round.task, level == .teen ? .order : .insignia)
                XCTAssertEqual(Set(round.targets.map(\.name)), Set(names))
                for pair in round.targets {
                    XCTAssertEqual(pair.badge, art[pair.name])
                    XCTAssertFalse(names.contains(pair.clue))
                }
                if level == .teen {
                    XCTAssertEqual(round.targets.map(\.name), names)
                    XCTAssertNotEqual(round.cards, [0, 1, 2])
                }
                checkCorrections(round)
            }
        }
    }

    func testUnitCluesAreDistinctEvenWithSeveralUnitsUnderOneParent() throws {
        for topic in tracks.keys where topic != "MDA" {
            let card = try lesson(topic, "UNITS")
            let pack = ServicePack.pack(for: card)
            let title = try XCTUnwrap(Catalog.shared.topics.first { $0.id == topic })
            XCTAssertEqual(answerReading(title.name)?.text, title.name)
            for level in card.levels {
                for _ in 0..<8 {
                    let round = ServiceRound(card, level: level)
                    XCTAssertEqual(round.heading, title.name)
                    XCTAssertEqual(round.task, level == .teen ? .parent : .role)
                    XCTAssertEqual(Set(round.targets.map(\.clue)).count, 3)
                    XCTAssertEqual(Set(round.targets.map(\.name)).count, 3)
                    for pair in round.targets {
                        let unit = try XCTUnwrap(pack.units.first { $0.name == pair.name })
                        XCTAssertEqual(pair.clue, level == .teen ? unit.parent : unit.role)
                        XCTAssertNil(pair.badge)
                    }
                    checkCorrections(round)
                }
            }
        }
    }

    private func checkCorrections(_ deal: ServiceRound) {
        var round = deal
        XCTAssertEqual(round.cards.sorted(), [0, 1, 2])
        XCTAssertEqual(round.put(2, at: 2), .placed)
        XCTAssertEqual(round.put(0, at: 2), .ignore)
        XCTAssertEqual(round.put(2, at: 0), .ignore)
        XCTAssertEqual(round.put(0, at: 1), .retry)
        XCTAssertEqual(round.placed, [2])
        XCTAssertEqual(round.put(0, at: 0), .placed)
        XCTAssertEqual(round.put(1, at: 1), .solved)
        XCTAssertEqual(round.put(1, at: 1), .ignore)
    }

    func testDepotDealsUseUniqueShelvesAndAllMapsDeliverEveryCrateByPushing() throws {
        let book = WarehouseBook.shared
        for topic in tracks.keys {
            let card = try lesson(topic, "DEPOT")
            let pool = ServicePack.pack(for: card).equipment
            XCTAssertGreaterThanOrEqual(pool.count, 4)
            XCTAssertEqual(Set(pool.map(\.icon)).count, pool.count)
            XCTAssertEqual(Set(pool.map(\.shelf)).count, pool.count)
            for level in card.levels {
                let deal = book.deal(level, equipment: pool)
                XCTAssertEqual(deal.count, 4)
                XCTAssertEqual(Set(deal.map { $0.map.signature }).count, 4)
                XCTAssertEqual(Set(deal.map(\.labels)).count, 4)
                for puzzle in deal {
                    XCTAssertNil(puzzle.verse)
                    XCTAssertEqual(puzzle.labels, puzzle.equipment.map(\.shelf))
                    XCTAssertEqual(Set(puzzle.labels).count, level.rawValue)
                    XCTAssertTrue(Set(puzzle.labels).isSubset(of: Set(pool.map(\.shelf))))
                }
            }
            for map in book.boards {
                let items = Array(pool.prefix(map.boxes.count))
                let puzzle = WarehousePuzzle(map, equipment: items)
                var round = WarehouseRound(puzzle)
                round.useWords(true)
                XCTAssertFalse(round.words)
                for letter in map.path {
                    let direction = try XCTUnwrap(WarehouseDirection(rawValue: letter))
                    XCTAssertTrue(round.step(direction))
                }
                XCTAssertEqual(round.state.boxes, map.targets)
                XCTAssertTrue(round.complete)
                if items.count > 1 {
                    var misplaced = round.state
                    misplaced.boxes.swapAt(0, 1)
                    XCTAssertFalse(puzzle.complete(misplaced, words: false))
                    XCTAssertEqual(puzzle.filling(0, in: misplaced), items[1].shelf)
                }
            }
        }
    }

    func testSolverMovesAMisplacedCrateOffAnotherShelfAndUndoPreservesAssignments() throws {
        let map = try XCTUnwrap(WarehouseBook.shared.boards.first { $0.boxes == [32, 18, 25] })
        let pool = try XCTUnwrap(ServicePack.all["FIRE_RESCUE"]?.equipment)
        let puzzle = WarehousePuzzle(map, equipment: Array(pool.prefix(3)))
        var round = WarehouseRound(puzzle)
        for step in [WarehouseDirection.down, .left, .left] { XCTAssertTrue(round.step(step)) }
        XCTAssertEqual(round.state.boxes[0], map.targets[1])
        XCTAssertFalse(round.complete)
        XCTAssertEqual(puzzle.advise(round.state, words: false), .step(.left))
        XCTAssertTrue(round.step(.left))
        XCTAssertEqual(round.state.boxes[0], map.targets[0])
        round.undo()
        XCTAssertEqual(round.state.boxes[0], map.targets[1])
        round.reset()
        XCTAssertEqual(round.state, puzzle.initial)
        XCTAssertEqual(round.puzzle.labels, pool.prefix(3).map(\.shelf))
    }
}
