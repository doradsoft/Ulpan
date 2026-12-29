import UIKit
import XCTest

final class UlpanUITests: XCTestCase {
    @MainActor private func closeSearch(_ app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) {
        let clear = app.buttons["search-clear"]
        let frame = clear.frame
        XCTAssertEqual(frame.width, 44, accuracy: 1, file: file, line: line)
        XCTAssertEqual(frame.height, 44, accuracy: 1, file: file, line: line)
        XCTAssertLessThanOrEqual(frame.maxY, app.scrollViews["search-results"].frame.minY, file: file, line: line)
        clear.tap()
        assertSearchClosed(app, file: file, line: line)
    }

    @MainActor private func assertSearchClosed(_ app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) {
        let gone = XCTNSPredicateExpectation(predicate: NSPredicate(format: "exists == false"),
                                             object: app.textFields["game-search"])
        XCTAssertEqual(XCTWaiter.wait(for: [gone], timeout: 5), .completed, app.debugDescription, file: file, line: line)
        let search = app.buttons["open-search"]
        XCTAssertTrue(search.waitForExistence(timeout: 5) && search.isEnabled && search.isHittable,
                      app.debugDescription, file: file, line: line)
    }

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
        assertSearchClosed(app)
        XCTAssertTrue(little.isSelected)
        XCTAssertEqual(search.frame.minY, position, accuracy: 1)

        search.tap()
        let clear = app.buttons["search-clear"]
        XCTAssertTrue(clear.waitForExistence(timeout: 5))
        closeSearch(app)
        search.tap()
        let member = app.scrollViews["search-results"].buttons["game-FRACTIONS"]
        XCTAssertTrue(member.waitForExistence(timeout: 5))
        member.tap()
        XCTAssertTrue(app.buttons["sound"].waitForExistence(timeout: 25))
        app.buttons["home"].firstMatch.tap()
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        XCTAssertTrue(member.isHittable)
        XCTAssertFalse(app.keyboards.firstMatch.exists)
        closeSearch(app)
        XCTAssertTrue(little.isSelected)
        XCTAssertEqual(search.frame.minY, position, accuracy: 1)
    }

    @MainActor func testSearchReturnsToTheSameResultsUntilExplicitlyClosed() throws {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launch()
        let search = app.buttons["open-search"]
        XCTAssertTrue(search.waitForExistence(timeout: 25))
        search.tap()
        let field = app.textFields["game-search"]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        let results = app.scrollViews["search-results"]
        let clear = app.buttons["search-clear"]
        XCTAssertTrue(results.waitForExistence(timeout: 5))
        // LazyVGrid only exposes the cards it has laid out for this device.
        let original = try XCTUnwrap(results.buttons.allElementsBoundByIndex.first {
            $0.identifier.hasPrefix("game-") && $0.isHittable && !$0.label.contains("?")
        })
        let unfiltered = results.buttons[original.identifier]
        let emptyValue = field.value as? String
        field.tap()
        // A punctuation query matches several titles without requiring a Hebrew keyboard.
        field.typeText("?")
        for id in ["CLOCK", "SHELF_NUMBERS"] {
            let result = results.buttons["game-" + id]
            XCTAssertTrue(result.waitForExistence(timeout: 5))
            XCTAssertFalse(unfiltered.exists)
            result.tap()
            let home = app.buttons["home"].firstMatch
            XCTAssertTrue(home.waitForExistence(timeout: 25))
            home.tap()
            XCTAssertTrue(field.waitForExistence(timeout: 5))
            XCTAssertTrue(field.isEnabled && clear.isHittable, app.debugDescription)
            XCTAssertEqual(field.value as? String, "?")
            XCTAssertTrue(result.isHittable)
            XCTAssertFalse(app.keyboards.firstMatch.exists)
        }
        closeSearch(app)
        search.tap()
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        XCTAssertEqual(field.value as? String, emptyValue)
        XCTAssertEqual(clear.label, "סגירת החיפוש")
        XCTAssertTrue(unfiltered.waitForExistence(timeout: 5), results.debugDescription)
        XCTAssertTrue(unfiltered.isHittable)
    }

    @MainActor func testSearchKeepsScrollAndRevealsTheChosenCardAfterRotation() throws {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launch()
        let search = app.buttons["open-search"]
        XCTAssertTrue(search.waitForExistence(timeout: 25))
        search.tap()
        let field = app.textFields["game-search"]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        field.tap()
        field.typeText("\n")
        let results = app.scrollViews["search-results"]
        XCTAssertTrue(results.waitForExistence(timeout: 5))
        results.swipeUp()
        let viewport = results.frame
        let card = try XCTUnwrap(results.buttons.allElementsBoundByIndex.first {
            $0.identifier.hasPrefix("game-") && $0.identifier != "game-TYPING" &&
                $0.isHittable && viewport.contains($0.frame)
        })
        let selected = results.buttons[card.identifier]
        let position = card.frame.minY
        let home = app.buttons["home"].firstMatch
        selected.tap()
        XCTAssertTrue(home.waitForExistence(timeout: 25))
        home.tap()
        XCTAssertTrue(selected.waitForExistence(timeout: 5))
        XCTAssertTrue(selected.isHittable)
        XCTAssertEqual(selected.frame.minY, position, accuracy: 2)

        selected.tap()
        XCTAssertTrue(home.waitForExistence(timeout: 25))
        let device = XCUIDevice.shared
        let orientation = device.orientation
        defer { device.orientation = orientation }
        device.orientation = orientation.isLandscape ? .portrait : .landscapeLeft
        home.tap()
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        XCTAssertTrue(selected.waitForExistence(timeout: 5))
        XCTAssertTrue(selected.isHittable)
        XCTAssertFalse(app.keyboards.firstMatch.exists)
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
