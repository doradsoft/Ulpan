import XCTest

#if targetEnvironment(simulator)
final class AnswerPreviewUITests: XCTestCase {
    @MainActor private func start(_ lesson: String) -> XCUIApplication {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launchEnvironment["ULPAN_CAPTURE"] = lesson
        app.launch()
        return app
    }

    @MainActor func testReadingAChoiceDoesNotAnswerOnReleaseEvenWhenMuted() {
        let app = start("COMPLETE_SENTENCE")
        let answer = app.buttons["quiz-choice-0"]
        XCTAssertTrue(answer.waitForExistence(timeout: 25))
        let label = answer.label
        let retry = app.descendants(matching: .any)["retry"].firstMatch
        for muted in [false, true] {
            if muted { app.buttons["sound"].tap() }
            answer.press(forDuration: 0.85)
            XCTAssertFalse(retry.exists)
            XCTAssertTrue(answer.isEnabled)
            XCTAssertEqual(answer.label, label)
        }
        // The quiz is shuffled. A regular tap must either solve it or ask for a retry.
        answer.tap()
        XCTAssertTrue(retry.exists || !answer.isEnabled)
    }

    @MainActor func testPreviewPreservesFirstEndpointAndDraggingStillWorks() {
        let app = start("GATES")
        let first = app.buttons["match-first-0"]
        let second = app.buttons["match-second-0"]
        XCTAssertTrue(first.waitForExistence(timeout: 25))
        func waitForValue(_ element: XCUIElement, _ expected: String, timeout: TimeInterval = 5) -> Bool {
            let predicate = NSPredicate(format: "value == %@", expected)
            return XCTWaiter.wait(for: [XCTNSPredicateExpectation(predicate: predicate, object: element)],
                                  timeout: timeout) == .completed
        }
        first.tap()
        if !waitForValue(first, "נבחר", timeout: 3) {
            first.tap()
        }
        XCTAssertTrue(waitForValue(first, "נבחר"))
        second.press(forDuration: 0.85)
        XCTAssertEqual(first.value as? String, "נבחר")
        second.tap()
        if first.value as? String == "נבחר" {
            second.tap()
        }
        XCTAssertNotEqual(first.value as? String, "נבחר")

        let photo = app.buttons["match-first-1"]
        let names = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH 'match-second-' AND label == %@", photo.label))
        let destination = names.firstMatch
        XCTAssertTrue(destination.exists)
        photo.press(forDuration: 0.1, thenDragTo: destination)
        XCTAssertTrue(waitForValue(photo, "נכון"))
    }
}
#endif
