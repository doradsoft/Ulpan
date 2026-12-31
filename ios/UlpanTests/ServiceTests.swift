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

    func testEveryStageOfTheUnitsHasOneAnswerForEachPlace() throws {
        for topic in tracks.keys {
            let pack = try XCTUnwrap(ServicePack.all[topic])
            XCTAssertEqual(pack.insignia.isEmpty, !["IDF", "POLICE"].contains(topic))
            XCTAssertEqual(pack.uniform == nil, pack.insignia.isEmpty)
        }
        for topic in ["IDF", "POLICE"] {
            let card = try lesson(topic, "UNITS")
            let pack = ServicePack.pack(for: card), uniform = try XCTUnwrap(pack.uniform)
            for level in card.levels {
                let teen = level == .teen
                let stages: [UniformRound.Stage] = topic == "POLICE" ? [.places, .line, .line] : [.places, .dress, .line] + (teen ? [.mixed] : [])
                var worn = Set<String>(), dressed = Set<String>()
                for _ in 0..<600 {
                    let rounds = UniformRound.deal(pack, level: level)
                    XCTAssertEqual(rounds.map(\.stage), stages)
                    for round in rounds {
                        XCTAssertNotNil(uniform.views[round.view])
                        if round.stage == .places {
                            let branch = switch round.items.first(where: { $0.spot == "beret" })?.art {
                            case nil: "police_officers"
                            case "insignia_beret_air_force": "idf_air"
                            case "insignia_beret_navy": "idf_navy"
                            default: "idf_officers"
                            }
                            let rank = try XCTUnwrap(round.items.first { $0.spot == "rank" })
                            XCTAssertTrue(rank.art.hasPrefix("rank_\(branch)_"), rank.art)
                        }
                        XCTAssertEqual(Set(round.items.map(\.art)).count, round.items.count)
                        XCTAssertEqual(Set(round.items.map(\.label)).count, round.items.count)
                        for item in round.items {
                            XCTAssertNotNil(Art.load(item.art), item.art)
                            XCTAssertNotNil(uniform.spots[item.spot])
                        }
                        for figure in round.figures { XCTAssertNotNil(Art.load(figure.art), figure.art) }
                        let spare = round.items.filter { $0.home == nil }.count
                        switch round.stage {
                        case .places: XCTAssertEqual(spare, 0)
                        case .dress:
                            let kit = try XCTUnwrap(uniform.kits.first { $0.question == round.question })
                            XCTAssertEqual(Set(round.items.filter { $0.home == 0 }.map(\.art)), Set(kit.items.map(\.art)))
                            XCTAssertEqual(round.items.count, teen ? 6 : kit.items.count + 2)
                            dressed.insert(kit.name)
                        case .line:
                            XCTAssertEqual(spare, teen ? 2 : 0)
                            for item in round.items {
                                guard let home = item.home else { continue }
                                let name = round.figures[home].name
                                XCTAssertTrue(pack.insignia.contains { $0.units.contains { $0.art == item.art && $0.name == name } })
                                worn.insert(item.art)
                            }
                        case .mixed:
                            XCTAssertEqual(Set(round.items.filter { $0.spot == "beret" }.map(\.art)).count, 3)
                            for item in round.items {
                                let name = round.figures[try XCTUnwrap(item.home)].name
                                let kit = try XCTUnwrap(uniform.kits.first { $0.name == name })
                                XCTAssertTrue(kit.items.contains { $0.art == item.art })
                            }
                        }
                        finish(round)
                    }
                    if topic == "POLICE" { XCTAssertEqual(Set(rounds.dropFirst().flatMap { $0.figures.compactMap(\.name) }).count, 6) }
                }
                XCTAssertEqual(worn, Set(UniformRound.sets(pack, level: level).flatMap { $0.units.map(\.art) }))
                XCTAssertEqual(dressed.count, uniform.kits.count)
            }
        }
    }

    func testEveryUnitIsOnParadeOnceBeforeOneComesBack() throws {
        let pack = ServicePack.pack(for: try lesson("IDF", "UNITS")), kits = try XCTUnwrap(pack.uniform).kits
        let parades = try kits.map { try XCTUnwrap(UniformRound.parade(kits, own: $0)) }
        XCTAssertEqual(Set(parades.map(\.name)), Set(kits.map(\.name)))
        for (kit, parade) in zip(kits, parades) {
            XCTAssertNotEqual(kit.name, parade.name)
            let shown = UniformRound.deal(pack, level: .big, kit: kit)[0].items.map(\.art)
            for piece in parade.items { XCTAssertTrue(shown.contains(piece.art), piece.art) }
        }
    }

    private func finish(_ deal: UniformRound) {
        var round = deal
        for i in round.items.indices where round.items[i].home != 0 { XCTAssertEqual(round.put(i, at: 0), .retry) }
        XCTAssertTrue(round.placed.isEmpty)
        let owned = round.items.indices.filter { round.items[$0].home != nil }
        for i in owned {
            guard let home = round.items[i].home else { continue }
            XCTAssertEqual(round.put(i, at: home), i == owned.last ? .solved : .placed)
            XCTAssertEqual(round.put(i, at: home), .ignore)
        }
    }

    @MainActor
    func testEverySetIsPlayedBeforeOneComesBack() throws {
        let pack = ServicePack.pack(for: try lesson("IDF", "UNITS"))
        let sets = UniformRound.sets(pack, level: .teen)
        XCTAssertGreaterThan(sets.count, 3)
        let played = sets.compactMap { _ in DealHistory.pickSubjects(key: "sets", from: sets, count: 1, id: \.name).first?.name }
        XCTAssertEqual(Set(played), Set(sets.map(\.name)))
        for set in sets { XCTAssertEqual(UniformRound.deal(pack, level: .teen, set: set)[2].question, set.question) }
    }

    private func checkCorrections(_ deal: ServiceRound) {
        var round = deal
        XCTAssertEqual(round.cards.sorted(), Array(round.targets.indices))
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
