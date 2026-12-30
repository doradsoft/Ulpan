import XCTest

#if targetEnvironment(simulator)
final class SanctityUITests: XCTestCase {
    @MainActor func testExploringThePlanRetryingAndReturningToASolvedStop() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launchEnvironment["ULPAN_CAPTURE"] = "SANCTITY"
        app.launch()
        let toggle = app.buttons["mount-toggle"]
        XCTAssertTrue(toggle.waitForExistence(timeout: 25))
        XCTAssertEqual(toggle.label, "מפה")
        toggle.tap()
        XCTAssertEqual(toggle.label, "תמונה")
        app.buttons["mount-expand"].tap()
        let close = app.buttons["mount-close"]
        XCTAssertTrue(close.waitForExistence(timeout: 5))
        app.buttons["mount-plus"].tap()
        close.tap()
        XCTAssertTrue(toggle.waitForExistence(timeout: 5))
        XCTAssertEqual(toggle.label, "תמונה")
        toggle.tap()

        let answers = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH 'mount-answer-'"))
        let incorrect = answers.matching(NSPredicate(format: "label != %@", "הר הבית")).firstMatch
        let choiceID = incorrect.identifier
        app.buttons[choiceID].tap()
        // The footer lasts two seconds. The chosen answer keeps its retry feedback
        // even when the simulator takes longer to deliver an accessibility snapshot.
        let marked = answers.matching(NSPredicate(format: "identifier == %@ AND value == %@", choiceID, "נסו שוב")).firstMatch
        XCTAssertTrue(marked.waitForExistence(timeout: 5))
        XCTAssertTrue(app.buttons["mount-stop-2"].isSelected)
        app.buttons["רמז"].tap()
        let hint = answers.matching(NSPredicate(format: "label == %@ AND value == %@", "הר הבית", "רמז")).firstMatch
        XCTAssertTrue(hint.waitForExistence(timeout: 3))
        // The timed hint can disappear between accessibility snapshots.
        answers["mount-answer-2"].tap()
        let next = app.buttons["mount-next"]
        XCTAssertTrue(next.waitForExistence(timeout: 3))
        next.tap()
        XCTAssertTrue(app.buttons["mount-stop-3"].isSelected)
        // Switch back during the approach. Its frame sheet must not cover navigation.
        app.buttons["mount-stop-2"].tap()
        let identified = app.buttons["mount-identified"]
        XCTAssertTrue(identified.waitForExistence(timeout: 5))
        XCTAssertTrue(identified.label.contains("הר הבית"))
        XCTAssertFalse(close.exists)
        XCTAssertTrue(app.buttons["mount-stop-2"].isSelected)
        XCTAssertFalse(app.buttons["mount-stop-3"].isSelected)
        XCTAssertEqual(answers.count, 0)
        next.tap()
        XCTAssertTrue(app.buttons["mount-stop-3"].isSelected)
    }
}
#endif
