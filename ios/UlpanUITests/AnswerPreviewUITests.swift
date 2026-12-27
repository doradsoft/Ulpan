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

    @MainActor func testComparisonSurvivesPreviewStudyAndAnIncorrectSign() throws {
        let app = start("INEQUALITIES")
        let age = app.buttons["age"]
        XCTAssertTrue(age.waitForExistence(timeout: 25))
        age.tap()
        app.buttons["level-LITTLE"].tap()
        let left = app.buttons["comparison-side-0"]
        let right = app.buttons["comparison-side-1"]
        XCTAssertTrue(left.waitForExistence(timeout: 5))
        XCTAssertLessThan(left.frame.maxX, right.frame.minX)
        let names = ["אחת", "שתיים", "שלוש", "ארבע", "חמש", "שש", "שבע", "שמונה", "תשע"]
        let a = try XCTUnwrap(names.firstIndex(of: left.label))
        let b = try XCTUnwrap(names.firstIndex(of: right.label))
        let expected = a < b ? "<" : a > b ? ">" : "="
        let choices = (0..<3).map { app.buttons["number-logic-choice-\($0)"] }
        XCTAssertEqual(Set(choices.map { $0.label }), ["<", "=", ">"])
        let correct = try XCTUnwrap(choices.first { $0.label == expected })
        let wrong = try XCTUnwrap(choices.first { $0.label != expected })
        let retry = app.descendants(matching: .any)["retry"].firstMatch
        correct.press(forDuration: 0.85)
        XCTAssertTrue(correct.isEnabled)
        XCTAssertFalse(retry.exists)
        wrong.tap()
        XCTAssertTrue(retry.waitForExistence(timeout: 2))
        app.buttons["study"].tap()
        let studyTitle = app.staticTexts["השוואה ואי־שוויונות"]
        XCTAssertTrue(studyTitle.waitForExistence(timeout: 5))
        XCTAssertTrue(app.staticTexts["שלושת הסימנים"].exists)
        XCTAssertTrue(app.staticTexts["הצד הפתוח של הסימן פונה אל המספר הגדול, והחוד פונה אל הקטן."].exists)
        app.buttons["study-close"].tap()
        XCTAssertFalse(studyTitle.exists)
        XCTAssertTrue(correct.isHittable)
        XCTAssertEqual(left.label, names[a])
        XCTAssertEqual(right.label, names[b])
        XCTAssertEqual(correct.label, expected)
        correct.tap()
        XCTAssertTrue(app.buttons["advance"].waitForExistence(timeout: 3))
    }

    @MainActor func testDragAnimalDirectlyToItsShadow() {
        let app = start("ANIMAL_SILHOUETTES")
        let first = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH 'placement-piece-'")).firstMatch
        XCTAssertTrue(first.waitForExistence(timeout: 25))
        // Pin the shuffled identity before the tray changes.
        let id = first.identifier
        let animal = app.buttons[id]
        let shadow = app.buttons[id.replacingOccurrences(of: "placement-piece-", with: "placement-place-")]
        XCTAssertTrue(shadow.exists)
        animal.press(forDuration: 0.1, thenDragTo: app.buttons["age"])
        XCTAssertTrue(animal.exists)
        XCTAssertTrue(app.staticTexts["גררו חלק או בחרו אותו ואת מקומו"].exists)
        animal.press(forDuration: 0.1, thenDragTo: shadow)
        let gone = XCTNSPredicateExpectation(predicate: NSPredicate(format: "exists == false"), object: animal)
        XCTAssertEqual(XCTWaiter.wait(for: [gone], timeout: 5), .completed)
        XCTAssertTrue(shadow.exists)
    }

    @MainActor func testWordsOfAnEnglishPromptCanBeTappedWithoutAnswering() {
        let app = start("LANG_ROOM")
        let first = app.buttons["spoken-word-0"]
        XCTAssertTrue(first.waitForExistence(timeout: 25))
        XCTAssertEqual(first.label, "Put")
        let second = app.buttons["spoken-word-1"]
        XCTAssertLessThan(first.frame.maxX, second.frame.minX + 1)
        for word in [first, second] {
            XCTAssertTrue(word.isHittable)
            XCTAssertTrue(app.frame.contains(word.frame))
            word.tap()
        }
        app.buttons["language-replay"].tap()
        XCTAssertFalse(app.buttons["advance"].exists)
        app.buttons["sound"].tap()
        XCTAssertFalse(first.isEnabled)
        XCTAssertEqual(first.label, "Put")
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
