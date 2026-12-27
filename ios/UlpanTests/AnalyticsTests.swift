import XCTest
@testable import Ulpan

@MainActor
final class AnalyticsTests: XCTestCase {
    private final class Log {
        var sent = [[String: Any]]()
        var time: TimeInterval = 0
        var entries: [[String: Any]] { sent.compactMap { ($0["events"] as? [[String: Any]])?.first } }
        var names: [String] { entries.compactMap { $0["name"] as? String } }
        func params(_ index: Int) -> [String: Any] { entries[index]["params"] as? [String: Any] ?? [:] }
        var last: [String: Any] { params(sent.count - 1) }
    }

    private func visit(_ log: Log) -> Visit {
        Visit(version: "1.2", clock: { log.time }, send: { log.sent.append($0) })
    }

    func testAGameReportsItsStartBoardsAndTotals() {
        let log = Log()
        let visit = visit(log)
        visit.library(series: nil)
        visit.start("GATES", level: .little, from: "home")
        log.time += 3
        visit.mistake()
        visit.hint()
        visit.board(last: false)
        log.time += 4
        visit.board(last: true)
        visit.library(series: nil)
        XCTAssertEqual(log.names, ["page_view", "page_view", "game_start", "hint_use", "board_finish",
                                   "game_finish", "page_view"])
        let finish = log.params(5)
        XCTAssertEqual(finish["game"] as? String, "GATES")
        XCTAssertEqual(finish["level"] as? String, "LITTLE")
        XCTAssertEqual(["boards", "mistakes", "hints", "seconds", "engagement_time_msec"].map { finish[$0] as? Int },
                       [2, 1, 1, 7, 4000])
        XCTAssertEqual(finish["page_location"] as? String, "https://ulpan.games/game/gates/")
        XCTAssertEqual(log.params(2)["opened_from"] as? String, "home")
    }

    func testLeavingAnUnfinishedGameIsReportedOnce() {
        let log = Log()
        let visit = visit(log)
        visit.start("GATES", level: .big, from: "random")
        visit.library(series: nil)
        visit.library(series: nil)
        XCTAssertEqual(log.names, ["page_view", "game_start", "game_leave", "page_view"])
    }

    func testAnotherRoundStartsWithTheNextAction() {
        let log = Log()
        let visit = visit(log)
        visit.start("GATES", level: .big, from: "home")
        visit.board(last: true)
        XCTAssertEqual(log.names.last, "game_finish")
        visit.board(last: false)
        XCTAssertEqual(log.names.suffix(2), ["game_start", "board_finish"])
        XCTAssertEqual(log.params(log.sent.count - 2)["opened_from"] as? String, "replay")
    }

    func testANewLevelStartsTheTotalsAgain() {
        let log = Log()
        let visit = visit(log)
        visit.start("GATES", level: .big, from: "home")
        visit.mistake()
        visit.level(.big)
        visit.level(.teen)
        visit.board(last: true)
        XCTAssertEqual(log.names.suffix(2), ["level_change", "game_finish"])
        XCTAssertEqual(log.last["level"] as? String, "TEEN")
        XCTAssertEqual(log.last["mistakes"] as? Int, 0)
    }

    func testTimeInTheBackgroundIsNotCounted() {
        let log = Log()
        let visit = visit(log)
        visit.start("GATES", level: .big, from: "home")
        log.time += 2
        visit.pause()
        log.time += 60
        visit.resume()
        visit.board(last: true)
        XCTAssertEqual(log.last["seconds"] as? Int, 2)
    }

    func testAnEventHoldsNothingThatIdentifiesAPlayerOrDevice() throws {
        let log = Log()
        let visit = visit(log)
        visit.start("GATES", level: .big, from: "home")
        visit.board(last: true)
        let body = try XCTUnwrap(log.sent.last)
        XCTAssertEqual(Set(body.keys), ["client_id", "consent", "events"])
        XCTAssertEqual(body["consent"] as? [String: String],
                       ["ad_user_data": "DENIED", "ad_personalization": "DENIED"])
        XCTAssertEqual(Set(log.last.keys), ["session_id", "engagement_time_msec", "source_platform", "app_version",
                                            "page_title", "page_location", "game", "level", "boards", "mistakes",
                                            "hints", "seconds"])
        XCTAssertTrue(JSONSerialization.isValidJSONObject(body))
    }

    func testEachVisitHasItsOwnNumber() {
        let log = Log()
        let first = visit(log)
        first.library(series: nil)
        first.start("GATES", level: .big, from: "home")
        XCTAssertEqual(Set(log.sent.compactMap { $0["client_id"] as? String }).count, 1)
        visit(log).library(series: nil)
        XCTAssertEqual(Set(log.sent.compactMap { $0["client_id"] as? String }).count, 2)
    }

    func testTestBuildsSendNothing() {
        XCTAssertFalse(Analytics.released)
        XCTAssertNil(Analytics.setting("UlpanAnalyticsID"))
        XCTAssertNil(Analytics.setting("UlpanAnalyticsSecret"))
    }
}
