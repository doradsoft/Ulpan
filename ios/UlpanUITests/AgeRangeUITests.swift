import XCTest

final class AgeRangeUITests: XCTestCase {
    @MainActor func testHebrewAgeGuidanceOnHomeAndInGame() {
        continueAfterFailure = false
        let labels = [
            "BABY": "פעוטות, מגיל שנה וחצי עד גיל שלוש וחצי",
            "LITTLE": "קטנים, מגיל שלוש וחצי עד גיל שש וחצי",
            "BIG": "גדולים, מגיל שש וחצי עד גיל עשר וחצי",
            "TEEN": "נוער, מגיל עשר וחצי ומעלה"
        ]
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launch()
        let all = app.buttons["age-ALL"]
        XCTAssertTrue(all.waitForExistence(timeout: 25))
        XCTAssertTrue(all.isSelected)
        XCTAssertEqual(all.label, "כל הגילים")
        for (key, label) in labels {
            XCTAssertEqual(app.buttons["age-\(key)"].label, label)
        }
        app.buttons["age-TEEN"].tap()
        app.buttons["play-random"].firstMatch.tap()
        let picker = app.buttons["age"]
        XCTAssertTrue(picker.waitForExistence(timeout: 25))
        picker.tap()
        let teen = app.buttons["level-TEEN"]
        XCTAssertTrue(teen.waitForExistence(timeout: 5))
        XCTAssertTrue(teen.isSelected)
        for (key, label) in labels {
            XCTAssertEqual(app.buttons["level-\(key)"].label, label)
        }
    }
}
