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
        incorrect.tap()
        XCTAssertTrue(app.descendants(matching: .any)["retry"].waitForExistence(timeout: 2))
        XCTAssertTrue(app.buttons["mount-stop-2"].isSelected)
        app.buttons["רמז"].tap()
        let hint = answers.matching(NSPredicate(format: "value == %@", "רמז")).firstMatch
        XCTAssertTrue(hint.waitForExistence(timeout: 3))
        XCTAssertEqual(hint.label, "הר הבית")
        hint.tap()
        let next = app.buttons["mount-next"]
        XCTAssertTrue(next.waitForExistence(timeout: 3))
        next.tap()
        XCTAssertTrue(app.buttons["mount-stop-3"].isSelected)
        app.buttons["mount-stop-2"].tap()
        XCTAssertTrue(app.buttons["mount-identified"].label.contains("הר הבית"))
        XCTAssertEqual(answers.count, 0)
        next.tap()
        XCTAssertTrue(app.buttons["mount-stop-3"].isSelected)
    }
}
#endif
