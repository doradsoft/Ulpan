import XCTest
@testable import Ulpan

final class ServiceTests: XCTestCase {
    /// The full ranks of every track, from the lowest to the highest.
    private let tracks: [String: [String: [String]]] = [
        "IDF": [
            "דרגות החוגרים בצה״ל": ["רב טוראי", "סמל", "סמל ראשון"],
            "דרגות הנגדים בצה״ל": ["רב סמל", "רב סמל ראשון", "רב סמל מתקדם", "רב סמל בכיר", "רב נגד משנה", "רב נגד"],
            "מסלול הקצונה בצה״ל": ["סגן משנה", "סגן", "סרן", "רב סרן", "סגן אלוף", "אלוף משנה", "תת אלוף", "אלוף", "רב אלוף"],
        ],
        "POLICE": [
            "דרגות השוטרים במשטרה": ["רב שוטר", "סמל שני", "סמל ראשון", "רב סמל"],
            "דרגות הנגדים במשטרה": ["רב סמל ראשון", "רב סמל מתקדם", "רב סמל בכיר", "רב נגד"],
            "מסלול הקצונה במשטרה": ["מפקח משנה", "מפקח", "פקד", "רב פקד", "סגן ניצב", "ניצב משנה", "תת ניצב", "ניצב", "רב ניצב"],
        ],
        "MDA": [
            "מסלול מתן במד״א": ["מתן", "מתן שני", "מתן מתקדם", "מתן בכיר", "מתן בכיר מתקדם", "רב מתן", "רב מתן בכיר"],
            "מסלול מזר במד״א": ["מזר", "מזר שני", "מזר מתקדם", "מזר בכיר", "מזר בכיר מתקדם", "רב מזר"],
            "מסלול מגן במד״א": ["מגן ראשון", "סגן מגן", "מגן משנה", "תת מגן", "מגן", "רב מגן"],
        ],
        "FIRE_RESCUE": [
            "דרגות לוחמי האש": ["כבאי ראשון", "רב כבאי", "סמל"],
            "דרגות הנגדים בכבאות והצלה": ["רב סמל", "רב סמל ראשון", "רב סמל מתקדם"],
            "מסלול הקצונה בכבאות והצלה": ["להב משנה", "להב", "רשף", "רב רשף", "סגן טפסר", "טפסר משנה", "תת טפסר", "טפסר", "רב טפסר"],
        ],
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
            for kind in ["RANKS", "UNITS", "DEPOT"] where kind != "UNITS" || ["IDF", "POLICE"].contains(topic) {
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
        for (topic, expected) in tracks {
            let card = try lesson(topic, "RANKS")
            let pack = ServicePack.pack(for: card)
            XCTAssertEqual(Dictionary(uniqueKeysWithValues: pack.tracks.map { ($0.name, $0.ranks.map(\.name)) }), expected)
            let badges = pack.tracks.flatMap { $0.ranks.map(\.art) }
            XCTAssertEqual(Set(badges).count, badges.count)
            for badge in badges { XCTAssertNotNil(Art.load(badge), badge) }
            for level in card.levels {
                var shown = Set<String>()
                for _ in 0..<400 {
                    let round = ServiceRound(card, level: level)
                    let track = try XCTUnwrap(pack.tracks.first { $0.name == round.heading })
                    XCTAssertEqual(round.ordering, level == .teen)
                    XCTAssertEqual(Set(round.targets.map(\.name)).count, 3)
                    let places = try round.targets.map { pair in
                        let place = try XCTUnwrap(track.ranks.firstIndex { $0.name == pair.name })
                        XCTAssertEqual(pair.badge, track.ranks[place].art)
                        XCTAssertFalse(track.ranks.map(\.name).contains(pair.clue))
                        shown.insert(track.ranks[place].art)
                        return place
                    }
                    if level == .teen {
                        XCTAssertEqual(places, places.sorted())
                        XCTAssertNotEqual(round.cards, [0, 1, 2])
                    }
                    checkCorrections(round)
                }
                XCTAssertEqual(shown, Set(badges))
            }
        }
    }

    func testEveryInsigniaIsDescribedAndWornByItsOwnUnit() throws {
        for topic in tracks.keys {
            let sets = try XCTUnwrap(ServicePack.all[topic]).insignia
            XCTAssertEqual(sets.isEmpty, !["IDF", "POLICE"].contains(topic))
            for set in sets {
                XCTAssertNotNil(Art.load(set.wear.figure), set.wear.figure)
                XCTAssertEqual(Set(set.units.map(\.look)).count, set.units.count)
                for unit in set.units { XCTAssertNotNil(Art.load(unit.art), unit.art) }
            }
        }
        for topic in ["IDF", "POLICE"] {
            let card = try lesson(topic, "UNITS")
            let sets = ServicePack.pack(for: card).insignia
            for level in card.levels {
                var shown = Set<String>()
                for _ in 0..<1000 {
                    let round = ServiceRound(card, level: level)
                    let set = try XCTUnwrap(sets.first { $0.name == round.heading })
                    XCTAssertTrue(set.levels.contains(level.rawValue))
                    XCTAssertEqual(round.question, set.question)
                    XCTAssertEqual(round.wear?.figure, set.wear.figure)
                    XCTAssertEqual(round.targets.count, 3)
                    // Two insignia of the older players have no place.
                    XCTAssertEqual(Set(round.pieces.map(\.badge)).count, level == .teen ? 5 : 3)
                    for piece in round.pieces {
                        let unit = try XCTUnwrap(set.units.first { $0.art == piece.badge })
                        XCTAssertEqual([piece.name, piece.clue], [unit.name, unit.look])
                    }
                    shown.formUnion(round.targets.map(\.badge))
                    checkCorrections(round)
                }
                XCTAssertEqual(shown, Set(sets.filter { $0.levels.contains(level.rawValue) }.flatMap { $0.units.map(\.art) }))
            }
        }
    }

    @MainActor
    func testEverySetIsPlayedBeforeOneComesBack() throws {
        let card = try lesson("IDF", "UNITS")
        let groups = ServiceRound.groups(card, level: .teen)
        XCTAssertGreaterThan(groups.count, 3)
        let played = groups.map { _ in
            DealHistory.pickSubjects(key: "sets", from: groups, count: 1, id: { $0 })[0]
        }
        XCTAssertEqual(Set(played), Set(groups))
        for group in groups { XCTAssertEqual(ServiceRound(card, level: .teen, group: group).heading, group) }
    }

    private func checkCorrections(_ deal: ServiceRound) {
        var round = deal
        XCTAssertEqual(round.cards.sorted(), Array(round.pieces.indices))
        if round.pieces.count > 3 { XCTAssertEqual(round.put(3, at: 0), .retry) }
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
