import XCTest
@testable import Ulpan

final class CatalogTests: XCTestCase {
    func testTopicOrderAndLessonArtwork() throws {
        let catalog = Catalog.shared
        let ids = Set(catalog.topics.map(\.id))
        XCTAssertEqual(catalog.cards.count, 41)
        XCTAssertEqual(Set(catalog.cards.map(\.id)).count, catalog.cards.count)
        XCTAssertEqual(catalog.topics.filter { $0.category == "חשבון" }.map(\.name),
                       ["פעולות חשבון", "שברים", "הנדסה", "אלגברה"])
        for card in catalog.cards {
            XCTAssertTrue(!card.levels.isEmpty && !card.topics.isEmpty)
            XCTAssertTrue(Set(card.topics).isSubset(of: ids))
            XCTAssertNotNil(Art.load(card.art), card.art)
            XCTAssertTrue(["Visual", "Hebrew", "Math", "Sacred"].contains(card.screen))
        }
    }

    func testFiltersIntersectAndCalendarIncludesStudyAndMultipleSpecialDates() throws {
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 3, day: 6))
        var filter = LibraryFilter(seasonal: true, selected: true, topics: ["MISHNA"], ages: [.little])
        XCTAssertEqual(filter.games(on: day).map(\.id), ["SANCTITY"])
        filter.seasonal = false
        filter.selected = false
        filter.ages = [.teen]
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
}
