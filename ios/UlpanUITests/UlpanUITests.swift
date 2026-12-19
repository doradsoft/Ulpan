import XCTest

final class UlpanUITests: XCTestCase {
    @MainActor func testHomeToGameAndBack() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launch()
        let play = app.buttons["play-random"]
        XCTAssertTrue(play.waitForExistence(timeout: 25))
        let calendar = app.buttons["filter-calendar"]
        calendar.tap()
        XCTAssertTrue(app.staticTexts["calendar-summary"].waitForExistence(timeout: 5))
        calendar.tap()
        let age = app.buttons["age-TEEN"]
        age.tap()
        XCTAssertTrue(age.isSelected)
        play.tap()
        let home = app.buttons["home"]
        XCTAssertTrue(home.waitForExistence(timeout: 12))
        let sound = app.buttons["sound"]
        let label = sound.label
        sound.tap()
        XCTAssertNotEqual(label, sound.label)
        home.tap()
        XCTAssertTrue(play.waitForExistence(timeout: 5))
        XCTAssertTrue(age.isSelected)
    }
}
