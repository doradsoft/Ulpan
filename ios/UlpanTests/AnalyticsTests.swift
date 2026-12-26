import XCTest
@testable import Ulpan

final class AnalyticsTests: XCTestCase {
    func testAnEventHoldsOnlyTheGameLevelAndRandomVisit() throws {
        let body = Visit().body("game_start", game: "GATES", level: .little)
        XCTAssertEqual(Set(body.keys), ["client_id", "consent", "events"])
        XCTAssertEqual(body["consent"] as? [String: String],
                       ["ad_user_data": "DENIED", "ad_personalization": "DENIED"])
        let events = try XCTUnwrap(body["events"] as? [[String: Any]])
        XCTAssertEqual(events.count, 1)
        XCTAssertEqual(events[0]["name"] as? String, "game_start")
        let params = try XCTUnwrap(events[0]["params"] as? [String: Any])
        XCTAssertEqual(Set(params.keys), ["session_id", "engagement_time_msec", "app", "game", "level"])
        XCTAssertEqual(params["game"] as? String, "GATES")
        XCTAssertEqual(params["level"] as? String, "LITTLE")
    }

    func testAVisitKeepsItsNumberAndTheNextOneChangesIt() {
        func client(_ visit: Visit) -> String? {
            visit.body("game_finish", game: "GATES", level: .big)["client_id"] as? String
        }
        let visit = Visit()
        XCTAssertEqual(client(visit), client(visit))
        XCTAssertNotEqual(client(visit), client(Visit()))
    }

    @MainActor func testTestBuildsHaveNoKey() {
        XCTAssertNil(Analytics.setting("UlpanAnalyticsID"))
        XCTAssertNil(Analytics.setting("UlpanAnalyticsSecret"))
    }
}
