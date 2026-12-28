import XCTest

final class UlpanUITests: XCTestCase {
    @MainActor func testSearchClearsOnLastDeletionAndLaunchesASeriesMemberDirectly() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launch()
        let search = app.buttons["open-search"]
        let little = app.buttons["age-LITTLE"]
        XCTAssertTrue(little.waitForExistence(timeout: 25))
        little.tap()
        let position = search.frame.minY
        search.tap()
        let field = app.textFields["game-search"]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        field.tap()
        field.typeText("7")
        XCTAssertTrue(app.staticTexts["search-empty"].waitForExistence(timeout: 5))
        field.typeText(XCUIKeyboardKey.delete.rawValue)
        XCTAssertTrue(search.waitForExistence(timeout: 5))
        XCTAssertTrue(little.isSelected)
        XCTAssertEqual(search.frame.minY, position, accuracy: 1)

        search.tap()
        let clear = app.buttons["search-clear"]
        XCTAssertTrue(clear.waitForExistence(timeout: 5))
        clear.tap()
        XCTAssertTrue(search.waitForExistence(timeout: 5))
        search.tap()
        let member = app.buttons["game-FRACTIONS"]
        XCTAssertTrue(member.waitForExistence(timeout: 5))
        member.tap()
        XCTAssertTrue(app.buttons["sound"].waitForExistence(timeout: 25))
        app.buttons["home"].firstMatch.tap()
        XCTAssertTrue(search.waitForExistence(timeout: 5))
        XCTAssertTrue(little.isSelected)
        XCTAssertEqual(search.frame.minY, position, accuracy: 1)
    }

    @MainActor func testHomeToGameAndBack() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launch()
        let play = app.buttons["play-random"].firstMatch
        XCTAssertTrue(play.waitForExistence(timeout: 25))
        let calendar = app.buttons["filter-calendar"]
        calendar.tap()
        XCTAssertTrue(app.staticTexts["calendar-summary"].waitForExistence(timeout: 5))
        calendar.tap()
        XCTAssertFalse(calendar.isSelected)
        let all = app.buttons["age-ALL"]
        let little = app.buttons["age-LITTLE"]
        let age = app.buttons["age-TEEN"]
        XCTAssertTrue(all.isSelected)
        little.tap()
        XCTAssertTrue(little.isSelected)
        XCTAssertFalse(all.isSelected)
        age.tap()
        XCTAssertFalse(little.isSelected)
        XCTAssertTrue(age.isSelected)
        XCTAssertTrue(play.isEnabled)
        XCTAssertTrue(play.isHittable)
        play.tap()
        let home = app.buttons["home"].firstMatch
        guard home.waitForExistence(timeout: 25) else {
            add(XCTAttachment(screenshot: app.screenshot()))
            XCTFail("One tap did not expose the in-game home button. \(app.debugDescription)")
            return
        }
        let sound = app.buttons["sound"]
        let label = sound.label
        sound.tap()
        XCTAssertNotEqual(label, sound.label)
        home.tap()
        XCTAssertTrue(play.waitForExistence(timeout: 5))
        XCTAssertTrue(age.isSelected)
        all.tap()
        XCTAssertTrue(all.isSelected)
        XCTAssertFalse(age.isSelected)
    }
}
