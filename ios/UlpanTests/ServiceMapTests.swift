import XCTest
@testable import Ulpan

final class ServiceMapTests: XCTestCase {
    private func lesson(_ topic: String) throws -> Lesson {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == topic + "_MAP" })
        XCTAssertEqual(card.topics, [topic == "JUDEA_SAMARIA" ? "GEOGRAPHY" : topic])
        XCTAssertNotNil(ServiceMap.map(for: card))
        XCTAssertEqual(card.levels, [.little, .big, .teen])
        return card
    }

    @MainActor
    func testEveryNameOnTheMapsHasAReadingAndEveryRegionHoldsItsLabel() throws {
        XCTAssertEqual(Set(ServiceMap.all.keys), ["POLICE", "MDA", "FIRE_RESCUE", "JUDEA_SAMARIA"])
        let reader = BoardReader()
        for (topic, map) in ServiceMap.all {
            reader.useVocabulary(for: try lesson(topic), level: .big)
            for text in map.vocabulary {
                XCTAssertFalse(try XCTUnwrap(reader.reading(text), text).ipa.isEmpty, text)
            }
            for board in map.boards {
                XCTAssertEqual(board.lens != nil, topic != "JUDEA_SAMARIA" && board.puzzle == map.country.puzzle)
                for (i, piece) in board.pieces.enumerated() {
                    XCTAssertTrue(piece.path.contains(piece.center), piece.name)
                    XCTAssertFalse(piece.stations.contains { $0.name == piece.name }, piece.name)
                    // A point under the lens belongs to the enlarged map.
                    if board.zoom(at: piece.center) == 1 { XCTAssertEqual(board.region(at: piece.center), i, piece.name) }
                }
            }
        }
    }

    func testTheRegionsBesideGazaCoverIt() throws {
        // The city of Gaza, Khan Yunis and Rafah, on the map of the country and on the board of the southern district.
        let country = [CGPoint(x: 200.4, y: 234.4), CGPoint(x: 184.3, y: 254), CGPoint(x: 178.5, y: 260.2)]
        func names(_ board: ServiceMap.Board, _ points: [CGPoint]) -> [String] {
            points.map { point in board.region(at: point).map { board.pieces[$0].name } ?? "" }
        }
        func map(_ id: String) throws -> ServiceMap { try XCTUnwrap(ServiceMap.all[id]) }
        func south(_ id: String) throws -> ServiceMap.Board {
            try XCTUnwrap(try map(id).districts.first { $0.puzzle.hasSuffix("דרום") })
        }
        XCTAssertEqual(names(try map("POLICE").country, country), ["דרום", "דרום", "דרום"])
        XCTAssertEqual(names(try map("MDA").country, country), ["לכיש", "נגב", "נגב"])
        XCTAssertEqual(names(try map("FIRE_RESCUE").country, country), ["דרום", "דרום", "דרום"])
        XCTAssertEqual(names(try south("POLICE"), [CGPoint(x: 112.5, y: 82.7), CGPoint(x: 86.7, y: 114.4), CGPoint(x: 77.2, y: 124.3)]),
                       ["נגב מערבי", "נגב מערבי", "נגב מערבי"])
        XCTAssertEqual(names(try south("FIRE_RESCUE"), [CGPoint(x: 111.5, y: 80.2), CGPoint(x: 85.5, y: 112.1), CGPoint(x: 76, y: 122)]),
                       ["אשקלון", "באר שבע", "באר שבע"])
        // The coast is seen on the board of the district as well.
        for id in ["POLICE", "FIRE_RESCUE"] {
            let sea = ServiceMap.path(try XCTUnwrap(try south(id).sea))
            XCTAssertTrue(sea.contains(CGPoint(x: 60, y: 60)))
            XCTAssertFalse(sea.contains(CGPoint(x: 111.5, y: 82)))
        }
    }

    @MainActor
    func testCountriesGoOnTheWorldAndThenBuildTheirContinent() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "CONTINENTS" })
        let map = try XCTUnwrap(ServiceMap.map(for: card))
        let reader = BoardReader()
        reader.useVocabulary(for: card, level: .big)
        for text in map.vocabulary { XCTAssertFalse(try XCTUnwrap(reader.reading(text), text).ipa.isEmpty, text) }
        XCTAssertEqual(map.country.pieces.count, 6)
        XCTAssertEqual(map.districts.count, 4)
        let cards = map.country.pieces.flatMap(\.stations)
        XCTAssertGreaterThanOrEqual(cards.count, 50)
        XCTAssertEqual(Set(cards.map(\.name)).count, cards.count)
        XCTAssertTrue(cards.allSatisfy { $0.shape != nil })
        for board in map.boards {
            XCTAssertFalse(board.inland)
            for (i, piece) in board.pieces.enumerated() {
                // The name of a fixed piece stands beside it.
                if !piece.isFixed { XCTAssertEqual(board.region(at: piece.center), i, piece.name) }
                for station in piece.stations { XCTAssertEqual(board.region(at: station.point), i, station.name) }
            }
        }
        XCTAssertEqual(map.deal(.little).map(\.cards.count), [6, 4])
        XCTAssertEqual(map.deal(.big).map(\.cards.count), [6, 6, 8])
        XCTAssertEqual(map.deal(.teen).map(\.cards.count), [6, 8, 12, 12])
    }

    func testANewCardTakesTheSlotOfThePlacedOne() throws {
        var round = ServiceMap.world.deal(.teen)[1]
        XCTAssertEqual(round.slots, [0, 1, 2, 3])
        for card in [1, 4, 0] { XCTAssertEqual(round.put(card, on: round.cards[card].region), .placed) }
        XCTAssertEqual(round.slots, [6, 5, 2, 3])
        for card in [5, 6, 7, 3] { XCTAssertEqual(round.put(card, on: round.cards[card].region), .placed) }
        XCTAssertEqual(round.slots, [nil, nil, 2, nil])
    }

    @MainActor
    func testADistrictComesBackOnlyAfterTheOthersWerePlayed() throws {
        DealHistory.clear()
        defer { DealHistory.clear() }
        let districts = try XCTUnwrap(ServiceMap.all["POLICE"]).districts
        func pick(_ count: Int) -> [String] {
            DealHistory.pickSubjects(key: "test", from: districts, count: count, id: \.puzzle).map(\.puzzle)
        }
        var last = [String]()
        for count in [1, 2, 1] {
            var seen = [String]()
            while seen.count < districts.count {
                let next = pick(min(count, districts.count - seen.count))
                XCTAssertTrue(Set(next).isDisjoint(with: last))
                seen += next
                last = next
            }
            XCTAssertEqual(Set(seen).count, districts.count)
        }
        XCTAssertTrue(DealHistory.pickSubjects(key: "none", from: [ServiceMap.Board](), count: 2, id: \.puzzle).isEmpty)
    }

    func testOutpostsFollowTheSettlementsOnTheSameMap() throws {
        for (topic, map) in ServiceMap.all { XCTAssertEqual((map.more ?? []).count, topic == "JUDEA_SAMARIA" ? 1 : 0) }
        let map = try XCTUnwrap(ServiceMap.all["JUDEA_SAMARIA"])
        let outposts = try XCTUnwrap(map.more?.first)
        XCTAssertEqual(outposts.pieces.map(\.name), map.country.pieces.map(\.name))
        XCTAssertEqual(outposts.pieces.map(\.points), map.country.pieces.map(\.points))
        let towns = Set(map.country.pieces.flatMap(\.stations).map(\.name))
        for piece in outposts.pieces {
            XCTAssertGreaterThanOrEqual(piece.stations.count, 2, piece.name)
            XCTAssertTrue(towns.isDisjoint(with: piece.stations.map(\.name)), piece.name)
        }
        XCTAssertEqual(map.deal(.big).last?.question, outposts.stations)
    }

    func testLevelsGoFromTheCountryToItsDivisions() throws {
        for map in ServiceMap.all.values {
            for level in [Level.little, .big, .teen] {
                let rounds = map.deal(level)
                let parts = map.districts.isEmpty ? 0 : level == .little ? 0 : level == .big ? 1 : 2
                let more = level == .little ? 0 : (map.more ?? []).count
                XCTAssertEqual(rounds.count, (parts == 0 ? 2 : 1 + 2 * parts) + more)
                XCTAssertEqual(rounds[0].question, map.country.puzzle)
                XCTAssertEqual(rounds[0].cards.count + rounds[0].ready.count, map.country.pieces.count)
                for round in rounds {
                    XCTAssertEqual(round.outlined, !round.isPuzzle || level != .teen)
                    XCTAssertEqual(Set(round.cards.map(\.name)).count, round.cards.count)
                    for card in round.cards {
                        let home = round.board.pieces[card.region]
                        if round.isPuzzle { XCTAssertEqual(card.name, home.name) } else {
                            XCTAssertTrue(home.stations.contains { $0.name == card.name }, card.name)
                        }
                    }
                }
            }
        }
    }

    func testPiecesSnapThroughTheLensAndOnlyAnEmptyPlaceIsAMistake() throws {
        let map = try XCTUnwrap(ServiceMap.all["POLICE"])
        var round = try XCTUnwrap(map.deal(.teen).first)
        // Only the cards beside the map can be placed, so deal until both of the tested ones wait there.
        while !Set(["צפון", "דרום"]).isSubset(of: round.hand.map { round.cards[$0].name }) {
            round = try XCTUnwrap(map.deal(.teen).first)
        }
        let lens = try XCTUnwrap(map.country.lens)
        func card(_ name: String) -> Int { round.cards.firstIndex { $0.name == name }! }
        func center(_ name: String) -> CGPoint { map.country.pieces.first { $0.name == name }!.center }
        let city = center("תל אביב")
        let enlarged = CGPoint(x: city.x * lens.zoom + lens.dx, y: city.y * lens.zoom + lens.dy)
        for point in [city, enlarged] {
            XCTAssertEqual(round.landing(card("תל אביב"), at: point), round.cards[card("תל אביב")].region)
        }
        let south = center("דרום"), north = card("צפון"), region = round.cards[card("דרום")].region
        XCTAssertEqual(round.landing(north, at: south), region)
        XCTAssertEqual(round.put(north, on: region), .retry)
        XCTAssertEqual(round.put(card("דרום"), on: region), .placed)
        XCTAssertNil(round.landing(north, at: south))
        XCTAssertNil(round.landing(north, at: CGPoint(x: 20, y: 470)))
        XCTAssertEqual(round.placed, [card("דרום")])
        while let next = round.hand.first {
            let last = round.placed.count == round.cards.count - 1
            XCTAssertEqual(round.put(next, on: round.cards[next].region), last ? .solved : .placed)
        }
        XCTAssertTrue(round.hand.isEmpty)
    }

    @MainActor
    func testAFoundationCanBeSkippedOnlyAfterItWasCompletedInThisVisit() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "JUDEA_SAMARIA_MAP" })
        let reader = BoardReader()
        reader.soundOn = false
        let first = GameSession(lesson: card, level: .big, today: .today(), reader: reader)
        first.begin(total: 3, question: "", foundation: true)
        XCTAssertFalse(first.canSkip)
        first.answer(true)
        first.jump(to: 1, solved: false)
        first.begin(total: 3, question: "")
        XCTAssertFalse(first.canSkip)
        for next in [first.restarted(at: nil), first.restarted(at: .little)] {
            next.begin(total: 3, question: "", foundation: true)
            XCTAssertTrue(next.canSkip)
            next.answer(true)
            XCTAssertFalse(next.canSkip)
        }
        let opened = GameSession(lesson: card, level: .big, today: .today(), reader: reader)
        opened.begin(total: 3, question: "", foundation: true)
        XCTAssertFalse(opened.canSkip)
    }
}
