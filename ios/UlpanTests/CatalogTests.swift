import SwiftUI
import XCTest
@testable import Ulpan

final class CatalogTests: XCTestCase {
    func testTopicOrderAndLessonArtwork() throws {
        let catalog = Catalog.shared
        let ids = Set(catalog.topics.map(\.id))
        XCTAssertEqual(catalog.cards.count, 174)
        XCTAssertEqual(Set(catalog.cards.map(\.id)).count, catalog.cards.count)
        XCTAssertEqual(catalog.topics.filter { $0.category == "חשבון" }.map(\.name),
                       ["פעולות חשבון", "שברים", "הנדסה", "אלגברה"])
        let history = try XCTUnwrap(catalog.topics.first { $0.id == "YISHUV" })
        XCTAssertEqual(history.category, "הסטוריה")
        XCTAssertEqual(history.name, "היישוב היהודי המתחדש")
        let selected = LibraryFilter(selected: true, topics: [history.id]).games(on: .today())
        XCTAssertEqual(selected.map(\.id), ["FIRST_ZION", "CHIEF_RABBIS"])
        XCTAssertTrue(selected.allSatisfy { $0.topics == [history.id] })
        for card in catalog.cards {
            XCTAssertTrue(!card.levels.isEmpty && !card.topics.isEmpty)
            XCTAssertEqual(Set(card.topics).count, card.topics.count, card.id)
            XCTAssertTrue(Set(card.topics).isSubset(of: ids))
            XCTAssertNotNil(Art.load(card.art), card.art)
            XCTAssertTrue(["Visual", "Hebrew", "Language", "Math", "Sacred", "Science", "Quiz", "Continents"].contains(card.screen))
        }
    }

    @MainActor
    func testEmergencyAppearsInEachServiceRowButOnlyOnceInSearchAndRandomPlay() {
        let day = HebrewDay.today()
        let services = ["IDF", "POLICE", "MDA", "FIRE_RESCUE"]
        func maps(_ topics: [String]) -> [String] { topics.filter { $0 != "IDF" }.map { $0 + "_MAP" } }
        let topics = Catalog.shared.topics.filter { $0.category == "יום-יום" && services.contains($0.id) }
        XCTAssertEqual(topics.map(\.id), services)
        XCTAssertEqual(topics.map(\.name), ["צה״ל", "משטרה", "מד״א", "כיבוי אש"])

        var filter = LibraryFilter(selected: true, age: .little)
        for service in services {
            filter.topics = [service]
            let games = filter.games(on: day)
            XCTAssertEqual(games.map(\.id), ["EMERGENCY"] + maps([service]) + [service + "_DEPOT"], service)
            XCTAssertEqual(Array(filter.gamesByTopic(games).keys), [service])
        }

        filter.topics = Set(services + ["SAFETY"])
        let games = filter.games(on: day)
        let rows = filter.gamesByTopic(games)
        XCTAssertEqual(Set(rows.keys), filter.topics)
        for service in services {
            XCTAssertEqual(filter.rowItems(for: rows[service] ?? []).map(\.id),
                           ["game-EMERGENCY"] + maps([service]).map { "game-" + $0 } + ["game-\(service)_DEPOT"], service)
        }
        XCTAssertEqual(filter.rowItems(for: rows["SAFETY"] ?? []).map(\.id), ["series-DAILY_SAFETY"])
        XCTAssertEqual(LibrarySearch.results(for: "חִירוּם", in: games).map(\.id), ["EMERGENCY"])
        let expected = ["ROAD_SAFETY", "EMERGENCY"] + services.flatMap { maps([$0]) + [$0 + "_DEPOT"] }
        XCTAssertEqual(games.map(\.id), expected)
        DealHistory.clear()
        defer { DealHistory.clear() }
        // Random play remembers the last six games, so seven in a row are different.
        let picks = (0..<7).compactMap { _ in DealHistory.pickGame(games)?.id }
        XCTAssertEqual(Set(picks).count, 7)
        XCTAssertTrue(Set(picks).isSubset(of: expected))

        filter.age = .big
        for service in services {
            filter.topics = [service]
            XCTAssertEqual(filter.games(on: day).map(\.id),
                           ["EMERGENCY", service + "_RANKS"] + (["MDA", "FIRE_RESCUE"].contains(service) ? [] : [service + "_UNITS"])
                               + maps([service]) + [service + "_DEPOT"])
        }

        filter.topics = Set(services + ["SAFETY"])
        filter.age = .baby
        let baby = filter.games(on: day)
        XCTAssertEqual(baby.map(\.id), ["ROAD_SAFETY"])
        XCTAssertEqual(Array(filter.gamesByTopic(baby).keys), ["SAFETY"])
        XCTAssertTrue(LibrarySearch.results(for: "חירום", in: baby).isEmpty)
    }

    func testSearchNormalizesTitlesAndQueriesAndFindsIndividualSeriesMembers() {
        let games = LibraryFilter().games(on: .today())
        XCTAssertEqual(LibrarySearch.key("  מִשְׂחָק\t  ABC \n"), "משחק abc")
        for empty in ["", "  \n ", "\u{05B0}\u{05BC}"] {
            XCTAssertEqual(LibrarySearch.results(for: empty, in: games), games)
        }
        XCTAssertNotNil(Catalog.shared.series(for: "SLICES"))
        for query in ["פרוסות של עוגה", "רוּסוֹת", "  פְּרוּסוֹת   שֶׁל\tעוּגָה  "] {
            XCTAssertEqual(LibrarySearch.results(for: query, in: games).map(\.id), ["SLICES"])
        }
        // Matches are based on the title, never on the instructions in the subtitle.
        XCTAssertTrue(LibrarySearch.results(for: "גררו פרוסות", in: games).isEmpty)
        XCTAssertEqual(LibrarySearch.results(for: "זרם, מתח", in: games).map(\.id), ["ELECTRIC_POWER"])
    }

    func testSearchUsesOnlyTheCurrentEligibleGames() throws {
        let tevet = try XCTUnwrap(HebrewDay(year: 5786, month: 3, day: 10))
        var filter = LibraryFilter(seasonal: true, selected: true, topics: ["JERUSALEM", "GEOGRAPHY"], age: .baby)
        XCTAssertEqual(LibrarySearch.results(for: "שַׁעֲרֵי", in: filter.games(on: tevet)).map(\.id), ["GATES"])
        filter.age = .big
        XCTAssertEqual(LibrarySearch.results(for: "שערי", in: filter.games(on: tevet)).map(\.id), ["GATES", "TOUR", "TEMPLE"])
        filter.topics = ["ANATOMY"]
        XCTAssertTrue(LibrarySearch.results(for: "שערי", in: filter.games(on: tevet)).isEmpty)
        XCTAssertTrue(LibrarySearch.results(for: "מערכת הדם", in: filter.games(on: tevet)).isEmpty)
        filter.seasonal = false
        XCTAssertEqual(LibrarySearch.results(for: "מערכת הדם", in: filter.games(on: tevet)).map(\.id), ["CIRCULATION"])
        filter.selected = false
        filter.languages = LanguageSelection(primary: .french)
        XCTAssertTrue(LibrarySearch.results(for: "אנגלית בבית", in: filter.games(on: tevet)).isEmpty)
    }

    func testFragranceIsItsOwnMishnaCardFromLittleUp() throws {
        let catalog = Catalog.shared
        let lesson = try XCTUnwrap(catalog.cards.first { $0.id == "FRAGRANCE" })
        XCTAssertEqual(lesson.title, "ברכות הריח")
        XCTAssertEqual(lesson.levels, [.little, .big, .teen])
        XCTAssertEqual(lesson.topics, ["MISHNA"])
        XCTAssertNil(catalog.series(for: lesson.id))
        XCTAssertNotEqual(lesson.art, catalog.cards.first { $0.id == "BLESSINGS" }?.art)
    }

    func testOnlyAdaptedGamesAppearInTheYoungerBands() {
        XCTAssertEqual(Level.allCases.map(\.ageRange), ["1½–3½", "3½–6½", "6½–10½", "10½+"])
        let day = HebrewDay.today()
        let baby = Set(LibraryFilter(age: .baby).games(on: day).map(\.id))
        let little = Set(LibraryFilter(age: .little).games(on: day).map(\.id))
        let school = Set(LibraryFilter(age: .big).games(on: day).map(\.id))
        for id in ["TRACE", "ARK", "MIX_COLORS", "WORD_PROBLEMS"] {
            XCTAssertFalse(baby.contains(id))
            XCTAssertTrue(little.contains(id))
        }
        for id in ["HIDDEN_DIGIT", "PICTURE_EQUATIONS", "NUMBER_FIGURES", "COMPLETE_SENTENCE",
                   "NEXT_SENTENCE", "PASSAGES"] {
            XCTAssertFalse(little.contains(id))
            XCTAssertTrue(school.contains(id))
        }
    }

    func testNewSubjectsRespectTopicAndSingleLevelSelection() {
        let day = HebrewDay.today()
        var filter = LibraryFilter(selected: true, topics: ["LOW_VOLTAGE", "DIGITAL_SYSTEMS"])
        XCTAssertEqual(filter.games(on: day).map(\.id), ["CIRCUIT", "LOGIC_GATES", "ELECTRIC_POWER"])
        filter.age = .little
        XCTAssertEqual(filter.games(on: day).map(\.id), ["CIRCUIT"])
        filter.topics = ["ALGEBRA"]
        XCTAssertEqual(filter.games(on: day).map(\.id), ["ARITHMETIC_SERIES", "INEQUALITIES"])
        filter.age = .baby
        XCTAssertTrue(filter.games(on: day).isEmpty)
        filter.topics = ["VISUAL_PERCEPTION"]
        XCTAssertTrue(filter.games(on: day).contains { $0.id == "SYMBOL_SERIES" })
        filter.age = nil
        filter.topics = ["GEOGRAPHY", "JERUSALEM"]
        XCTAssertEqual(filter.games(on: day).map(\.id), ["GATES", "TOUR", "TEMPLE", "REFUGE", "SANCTITY", "JUDEA_SAMARIA_MAP"])
        filter.topics = ["QUANTITY"]
        XCTAssertEqual(filter.games(on: day).map(\.id), ["NUMBERS", "NUMBER_FIGURES", "DOT_PUZZLES"])
    }

    func testArticulationIsOnlyOfferedAtTeenLevel() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 3, day: 6))
        let topic = try XCTUnwrap(Catalog.shared.topics.first { $0.id == "ARTICULATION" })
        XCTAssertEqual(topic.category, "עברית")
        XCTAssertEqual(topic.name, "הגייה")
        var filter = LibraryFilter(seasonal: false, selected: true, topics: [topic.id], age: nil)
        let card = try XCTUnwrap(filter.games(on: day).first)
        XCTAssertEqual(card.id, "ARTICULATION")
        XCTAssertEqual(card.levels, [.teen])
        XCTAssertEqual(filter.level(for: card, preferred: .little), .teen)
        filter.age = .big
        XCTAssertTrue(filter.games(on: day).isEmpty)
        filter.age = .teen
        XCTAssertEqual(filter.games(on: day).map(\.id), ["ARTICULATION"])
        XCTAssertNotNil(Art.load("articulation_profile"))
    }

    func testFiltersIntersectAndCalendarIncludesStudyAndMultipleSpecialDates() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 3, day: 6))
        var filter = LibraryFilter(seasonal: true, selected: true, topics: ["MISHNA"], age: .little)
        XCTAssertEqual(filter.games(on: day).map(\.id), ["SANCTITY"])
        filter.seasonal = false
        filter.selected = false
        filter.age = .teen
        XCTAssertFalse(filter.games(on: day).contains { $0.id == "COLORS" })
        XCTAssertTrue(filter.games(on: day).allSatisfy { filter.level(for: $0, preferred: .baby) == .teen })
    }

    @MainActor func testCompletionCanOccurAwayFromLastTourStop() throws {
        let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "TOUR" })
        let reader = BoardReader()
        reader.soundOn = false
        let s = GameSession(lesson: lesson, level: .big, today: .today(), reader: reader)
        s.begin(total: 8, question: "איזה שער לפנינו?", hint: true)
        s.toggleHint()
        XCTAssertTrue(s.hint)
        s.jump(to: 6, solved: false)
        XCTAssertFalse(s.hint)
        s.nextStage = { nil }
        s.answer(true)
        XCTAssertTrue(s.solved)
        XCTAssertNil(s.next)
        s.leave()
    }

    @MainActor func testDealHistoryAvoidsImmediateRepeatsAndRotatesRandomGames() {
        DealHistory.clear()
        var counter = 0
        let first: Int = DealHistory.dealFresh(key: "TEST_DEAL", attempts: 6, signature: { "\($0)" }) {
            counter += 1
            return counter
        }
        let second: Int = DealHistory.dealFresh(key: "TEST_DEAL", attempts: 6, signature: { "\($0)" }) {
            counter += 1
            return counter
        }
        XCTAssertNotEqual(first, second)
        let cards = Array(Catalog.shared.cards.prefix(4))
        var picked = Set<String>()
        for _ in 0..<4 {
            if let card = DealHistory.pickGame(cards) { picked.insert(card.id) }
        }
        XCTAssertEqual(picked.count, 4)
        DealHistory.clear()
    }

    func testSeriesFilterStatesCoverZeroOneAndMultipleMatches() throws {
        let catalog = Catalog.shared
        XCTAssertEqual(catalog.series.count, 28)
        var seen = Set<String>()
        for series in catalog.series {
            XCTAssertFalse(series.title.isEmpty, series.id)
            XCTAssertFalse(series.subtitle.isEmpty, series.id)
            XCTAssertGreaterThanOrEqual(series.games.count, 2, series.id)
            XCTAssertNotNil(Art.load(series.art), series.art)
            for id in series.games {
                XCTAssertTrue(seen.insert(id).inserted, "Duplicate game \(id)")
            }
        }
        let tevet = try XCTUnwrap(HebrewDay(year: 5786, month: 3, day: 10))

        // 0 matching games: series omitted.
        let baby = LibraryFilter(age: .baby)
        let babyGeo = baby.rowItems(for: baby.games(on: tevet).filter { $0.topics.contains("GEOMETRY") })
        XCTAssertEqual(babyGeo.map(\.id), ["game-SHELF_SHAPES"])

        // Exactly 1 matching game: rendered as a single card.
        let babyArith = baby.rowItems(for: baby.games(on: tevet).filter { $0.topics.contains("ARITHMETIC") })
        XCTAssertEqual(babyArith.map(\.id), ["game-ADDITION", "game-SHELF_NUMBERS"])
        let little = LibraryFilter(age: .little)
        let littleGeo = little.rowItems(for: little.games(on: tevet).filter { $0.topics.contains("GEOMETRY") })
        XCTAssertEqual(littleGeo.map(\.id), ["game-TRIANGLES", "game-ANGLES", "game-SHELF_SHAPES"])
        let purim = try XCTUnwrap(HebrewDay(year: 5786, month: 6, day: 14))
        let seasonal = LibraryFilter(seasonal: true)
        let purimFractions = seasonal.rowItems(for: seasonal.games(on: purim).filter { $0.topics.contains("FRACTIONS") })
        XCTAssertEqual(purimFractions.map(\.id), ["game-BASKET"])

        // 2 or more matching games: rendered as a Series with matching games in recommended order.
        let big = LibraryFilter(age: .big)
        let bigGeo = big.rowItems(for: big.games(on: tevet).filter { $0.topics.contains("GEOMETRY") })
        XCTAssertEqual(bigGeo.map(\.id), ["game-TRIANGLES", "series-ANGLES_SERIES", "game-SHELF_SHAPES"])
        if case .series(let s, let matching) = bigGeo[1] {
            XCTAssertEqual(s.id, "ANGLES_SERIES")
            XCTAssertEqual(matching.map(\.id), ["ANGLES", "MARK_ANGLES"])
        } else {
            XCTFail("Expected ANGLES_SERIES")
        }
        let shavuot = try XCTUnwrap(HebrewDay(year: 5786, month: 9, day: 6))
        let shavuotFractions = seasonal.rowItems(for: seasonal.games(on: shavuot).filter { $0.topics.contains("FRACTIONS") })
        if case .series(let s, let matching) = shavuotFractions.first {
            XCTAssertEqual(s.id, "FRACTIONS_JOURNEY")
            XCTAssertEqual(matching.map(\.id), ["FRACTIONS", "SLICES"])
        } else {
            XCTFail("Expected FRACTIONS_JOURNEY on Shavuot")
        }
    }

    @MainActor
    func testHomeCardsAlignBeforeAndAfterPlayingPartOfASeries() throws {
        let catalog = Catalog.shared
        let game = try XCTUnwrap(catalog.cards.first { $0.id == "TRIANGLES" })
        let series = try XCTUnwrap(catalog.series(for: "ANGLES"))
        let matching = catalog.cards.filter { series.games.contains($0.id) }
        let single = LibraryRowItem.single(game)
        let stack = LibraryRowItem.series(series, matching)

        for width in [CGFloat(141), 156, 210, 270] {
            let layout = LibraryCardLayout(width: width, row: [single, stack])
            let grid = LibraryCardLayout(width: width)
            XCTAssertEqual(grid.headroom, 0)
            XCTAssertEqual(LibraryCardLayout(width: width, row: [single]).artInset, grid.artInset)
            XCTAssertEqual(layout.artSize, grid.artSize)
            XCTAssertGreaterThanOrEqual(layout.headroom, max(layout.backRise, layout.badgeRise))
            XCTAssertGreaterThan(layout.artInset, layout.badgeHeight - layout.badgeRise)

            @MainActor func measure(_ item: LibraryRowItem, played: Set<String> = []) -> CGSize {
                let card = LibraryCard(item: item, layout: layout, played: played)
                    .environment(\.layoutDirection, .rightToLeft)
                let host = UIHostingController(rootView: card)
                return host.sizeThatFits(in: CGSize(width: width, height: 450))
            }
            let size = measure(single)
            XCTAssertEqual(size.width, width, accuracy: 0.5)
            XCTAssertGreaterThan(size.height, layout.artSize + layout.headroom + layout.artInset)
            XCTAssertEqual(measure(stack), size)
            XCTAssertEqual(measure(stack, played: ["ANGLES"]), size)
        }
    }

    func testLanguagesCategoryTopicsAndSelectionModel() {
        let topics = Catalog.shared.topics.filter { $0.category == "לימוד שפות" }
        XCTAssertEqual(topics.map(\.name), ["קריאה", "כתיבה", "אוצר מילים", "דקדוק"])
        let initial = LanguageSelection()
        XCTAssertEqual(initial.nativeLabel, "עברית")
        XCTAssertEqual(initial.activeLanguages, ["עברית", "אנגלית"])
        let three = initial.withSecondary(.french)
        XCTAssertEqual(three.activeLanguages, ["עברית", "אנגלית", "צרפתית"])
        let dedup = three.withPrimary(.french)
        XCTAssertNil(dedup.secondary)
        XCTAssertEqual(dedup.activeLanguages, ["עברית", "צרפתית"])
        XCTAssertNil(dedup.withSecondary(.french).secondary)
    }

    func testBundledPolicyIncludesEducationalDisclaimers() throws {
        let url = try XCTUnwrap(Bundle.main.url(forResource: "index", withExtension: "html"))
        let html = try String(contentsOf: url, encoding: .utf8)
        for heading in ["מטרה חינוכית והסתייגות אחריות", "בטיחות, חירום ובריאות", "כלכלה, צרכנות ותקנות בישראל"] {
            XCTAssertTrue(html.contains("<h2>\(heading)</h2>"), "Missing disclaimer section: \(heading)")
        }
        XCTAssertTrue(html.contains("אינם מהווים ייעוץ"))
    }
}
