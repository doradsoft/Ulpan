import XCTest

#if targetEnvironment(simulator)
final class LessonBookUITests: XCTestCase {
    @MainActor private func start(_ id: String, level: String? = nil) -> XCUIApplication {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(he)", "-AppleLocale", "he_IL"]
        app.launchEnvironment["ULPAN_CAPTURE"] = id
        app.launch()
        XCTAssertTrue(app.buttons["age"].waitForExistence(timeout: 25))
        if let level {
            app.buttons["age"].tap()
            app.buttons["level-" + level].tap()
        }
        return app
    }

    /// A loaded simulator can take several seconds to read the screen once, so allow the turn as long as FlipBook's own tests do.
    @MainActor private func reaches(_ app: XCUIApplication, _ page: Int, timeout: TimeInterval = 30) -> Bool {
        let changed = NSPredicate(format: "value == %@", String(page))
        let wait = XCTNSPredicateExpectation(predicate: changed, object: app.staticTexts["flip-page-label"])
        return XCTWaiter.wait(for: [wait], timeout: timeout) == .completed
    }

    @MainActor private func reading(_ app: XCUIApplication) -> String {
        let label = app.staticTexts["flip-page-label"]
        return label.exists ? "\(label.label) (\(String(describing: label.value)))" : "no reader label"
    }

    @MainActor private func assertPage(_ app: XCUIApplication, _ page: Int, file: StaticString = #filePath, line: UInt = #line) {
        if !reaches(app, page) {
            XCTFail("Expected page \(page), found \(reading(app))", file: file, line: line)
        }
    }

    /// Swipe to the next or previous month. A failure tells a sheet that sprang back from one that turned without
    /// updating the title.
    @MainActor private func turnMonth(_ app: XCUIApplication, from page: Int, forward: Bool,
                                      file: StaticString = #filePath, line: UInt = #line) {
        let target = forward ? page + 1 : page - 1
        swipeMonth(app, index: page - 1, forward: forward)
        if reaches(app, target) { return }
        func sheet(_ page: Int) -> String {
            let day = app.buttons["cal-day-\(page - 1)-15"]
            return "\(page): " + (day.exists ? "\(day.frame)" : "absent")
        }
        let reader = app.descendants(matching: .any).matching(identifier: "flip-book").firstMatch
        let seen = "\(reading(app)); reader \(reader.frame); day 15 on sheet \(sheet(page)), on sheet \(sheet(target))"
        XCTFail("Expected page \(target), found \(seen)", file: file, line: line)
    }

    /// A used slip can leave a node with an empty frame. Only a single snapshot is read: the slip can go between two reads,
    /// and asking whether an empty frame is hittable fails the test.
    @MainActor private func assertGone(_ card: XCUIElement, file: StaticString = #filePath, line: UInt = #line) {
        for _ in 0..<40 {
            guard card.exists, let slip = try? card.snapshot(), !slip.frame.isEmpty else { return }
            Thread.sleep(forTimeInterval: 0.25)
        }
        XCTFail("The used slip is still on the board: \(card.debugDescription)", file: file, line: line)
    }

    @MainActor private func swipe(_ app: XCUIApplication, forward: Bool) {
        let reader = app.descendants(matching: .any).matching(identifier: "flip-book").firstMatch
        XCTAssertTrue(reader.waitForExistence(timeout: 5))
        // Cross the halfway mark even on a tablet, then release without a fling.
        let from = reader.coordinate(withNormalizedOffset: CGVector(dx: 0.03, dy: 0.44))
        let to = reader.coordinate(withNormalizedOffset: CGVector(dx: 0.97, dy: 0.44))
        (forward ? from : to).press(forDuration: 0.08, thenDragTo: forward ? to : from,
                                   withVelocity: .fast, thenHoldForDuration: 0.15)
    }

    @MainActor private func swipeMonth(_ app: XCUIApplication, index: Int, forward: Bool) {
        // These dates are four rows apart in the same column in every month.
        // Anchor both ends inside the grid even when the question wraps.
        let first = app.buttons["cal-day-\(index)-1"]
        let lastWeek = app.buttons["cal-day-\(index)-29"]
        XCTAssertTrue(first.isHittable && lastWeek.isHittable)
        let top = first.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.2))
        let bottom = lastWeek.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.8))
        (forward ? bottom : top).press(forDuration: 0.08, thenDragTo: forward ? top : bottom,
                                      withVelocity: .fast, thenHoldForDuration: 0.15)
    }

    @MainActor func testVerticalMonthTurnsKeepTheGridUprightAndNeverAnswer() throws {
        let app = start("HEBREW_CALENDAR")
        let title = app.staticTexts["flip-page-label"]
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        let start = try XCTUnwrap(Int(try XCTUnwrap(title.value as? String)))
        let question = app.staticTexts["cal-question"].label
        // All BIG opening tasks have an adjacent month on either side.
        let reader = app.descendants(matching: .any).matching(identifier: "flip-book").firstMatch
        let from = reader.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.97))
        let to = reader.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.87))
        from.press(forDuration: 0.05, thenDragTo: to, withVelocity: .slow, thenHoldForDuration: 0.4)
        assertPage(app, start)
        swipe(app, forward: true)
        assertPage(app, start)
        XCTAssertFalse(app.descendants(matching: .any)["retry"].exists)
        turnMonth(app, from: start, forward: true)
        app.buttons["flip-prev"].tap()
        assertPage(app, start)
        turnMonth(app, from: start, forward: false)
        app.buttons["flip-next"].tap()
        assertPage(app, start)
        XCTAssertEqual(app.staticTexts["cal-question"].label, question)
        XCTAssertFalse(app.descendants(matching: .any)["retry"].exists)

        // A week is one row below, even on a vertically bound sheet.
        let day = app.buttons["cal-day-\(start - 1)-12"]
        let weekLater = app.buttons["cal-day-\(start - 1)-19"]
        XCTAssertTrue(day.isHittable && weekLater.isHittable)
        XCTAssertEqual(day.frame.midX, weekLater.frame.midX, accuracy: 2)
        XCTAssertLessThan(day.frame.midY, weekLater.frame.midY)
        // Tapping the bottom edge must answer the date, not turn the page.
        // All BIG tasks have their answer before the last day of the month.
        let last = app.buttons["cal-day-\(start - 1)-30"]
        let edge = last.exists ? last : app.buttons["cal-day-\(start - 1)-29"]
        edge.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.85)).tap()
        XCTAssertTrue(app.descendants(matching: .any)["retry"].waitForExistence(timeout: 3))
        assertPage(app, start)
    }

    @MainActor func testSingleMonthLocksBothDirectionsButDaysRemainInteractive() {
        let app = start("HEBREW_CALENDAR", level: "LITTLE")
        let month = app.staticTexts["cal-month-title"].firstMatch
        let day = app.buttons["cal-day-0-10"]
        XCTAssertTrue(day.waitForExistence(timeout: 5))
        XCTAssertFalse(app.buttons["flip-next"].exists)
        XCTAssertFalse(app.buttons["flip-prev"].exists)
        XCTAssertFalse(app.descendants(matching: .any)["flip-book"].exists)
        let original = month.label
        let question = app.staticTexts["cal-question"]
        let prompt = question.label
        day.swipeUp()
        day.swipeDown()
        XCTAssertFalse(day.isSelected)
        XCTAssertFalse(app.descendants(matching: .any)["retry"].exists)
        XCTAssertEqual(month.label, original)
        XCTAssertEqual(question.label, prompt)
        app.buttons["רמז"].tap()
        let highlighted = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH 'cal-day-0-' AND value == 'רמז'")).firstMatch
        XCTAssertTrue(highlighted.waitForExistence(timeout: 3), app.debugDescription)
        let id = highlighted.identifier
        highlighted.tap()
        // A selected date stays marked, or completes a single-answer task.
        XCTAssertTrue(app.buttons[id].isSelected || app.descendants(matching: .any)["advance"].exists)
        XCTAssertFalse(app.descendants(matching: .any)["retry"].exists)
    }

    @MainActor func testWeekdaySiddurTurnsChangesRiteAndRemembersItAfterRelaunch() throws {
        let app = start("PRAYER_ORDER")
        let open = app.buttons["siddur-open"], close = app.buttons["siddur-close"]
        let prompt = app.buttons["prompt"].label
        open.tap()
        let service = app.buttons["siddur-service"], rite = app.buttons["siddur-rite"]
        XCTAssertTrue(service.waitForExistence(timeout: 10))
        XCTAssertEqual(service.value as? String, "שחרית")
        assertPage(app, 1)
        swipe(app, forward: true)
        assertPage(app, 2)
        app.buttons["flip-prev"].tap()
        assertPage(app, 1)
        service.tap()
        app.buttons["מנחה"].tap()
        app.buttons["siddur-section"].tap()
        app.buttons["עמידה · אבות"].tap()
        let title = app.staticTexts.matching(NSPredicate(
            format: "identifier == 'siddur-title' AND label == 'עמידה · אבות'"
        )).firstMatch
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        let saved = try XCTUnwrap(rite.value as? String)
        let changeTo = saved == "אשכנז" ? "ספרד" : "אשכנז"
        rite.tap()
        app.buttons[changeTo].tap()
        XCTAssertEqual(rite.value as? String, changeTo)
        XCTAssertEqual(service.value as? String, "מנחה")
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        close.tap()
        XCTAssertEqual(app.buttons["prompt"].label, prompt)
        app.terminate()
        app.launch()
        XCTAssertTrue(open.waitForExistence(timeout: 25))
        open.tap()
        XCTAssertTrue(rite.waitForExistence(timeout: 10))
        XCTAssertEqual(rite.value as? String, changeTo)
        XCTAssertEqual(service.value as? String, "שחרית")
        close.tap()
        app.buttons["age"].tap()
        app.buttons["level-LITTLE"].tap()
        XCTAssertFalse(open.exists)
    }

    @MainActor func testAmidahTurnsStopAtEdgesAndSlipsSurviveTapsAndDrags() throws {
        let app = start("PRAYER_ORDER", level: "TEEN")
        let first = app.buttons["blessing-1"].firstMatch
        XCTAssertTrue(first.waitForExistence(timeout: 5))
        let next = app.buttons["flip-next"], previous = app.buttons["flip-prev"]
        let layout = app.buttons["amidah-layout"]
        let compact = app.frame.width < 600
        if compact {
            XCTAssertFalse(layout.exists)
        } else {
            XCTAssertFalse(next.exists)
            XCTAssertFalse(previous.exists)
            XCTAssertGreaterThan(first.frame.midX, app.buttons["blessing-11"].frame.midX)
            XCTAssertTrue(layout.isHittable)
            layout.tap()
        }
        assertPage(app, 1)
        XCTAssertFalse(previous.isEnabled)
        swipe(app, forward: false)
        assertPage(app, 1)
        swipe(app, forward: true)
        assertPage(app, 2)
        XCTAssertFalse(next.isEnabled)
        swipe(app, forward: true)
        assertPage(app, 2)
        swipe(app, forward: false)
        assertPage(app, 1)

        // The opening task has three shuffled slips. Its answers span either page.
        let answers = ["משיב הרוח ומוריד הגשם": 2, "ותן טל ומטר": 9, "אתה חוננתנו": 4,
                       "יעלה ויבוא": 17, "על הניסים": 18, "עננו: יחיד במנחה": 16, "עננו: שליח ציבור": 7]
        let cards = app.buttons.matching(NSPredicate(format: "identifier BEGINSWITH 'card-'"))
        // A consumed slip may still have an accessibility node with an empty frame.
        let ids = cards.allElementsBoundByIndex.filter { $0.isHittable }.map(\.identifier)
        XCTAssertEqual(Set(ids).count, 3)
        for (i, id) in ids.prefix(2).enumerated() {
            let card = app.buttons[id]
            XCTAssertTrue(card.isHittable)
            let text = card.label
            let blessing = try XCTUnwrap(answers[text])
            let page = blessing <= 10 ? 1 : 2
            let target = app.buttons["blessing-\(blessing)"].firstMatch
            if i == 0 {
                card.tap()
                if page == 1 { next.tap() }
                assertPage(app, 3 - page)
                app.buttons["רמז"].tap()
                assertPage(app, page)
                // The native curl's tap zones must not steal a blessing.
                target.coordinate(withNormalizedOffset: CGVector(dx: 0.05, dy: 0.5)).tap()
            } else {
                if compact {
                    if page == 1 && previous.isEnabled { previous.tap() }
                    if page == 2 && next.isEnabled { next.tap() }
                    assertPage(app, page)
                }
                XCTAssertTrue(target.isHittable)
                XCTAssertTrue((target.value as? String ?? "").isEmpty)
                card.press(forDuration: 0.08, thenDragTo: target)
            }
            XCTAssertEqual(target.value as? String, text)
            assertGone(card)
            if i == 0 {
                app.buttons["siddur-open"].tap()
                let heading = app.staticTexts["siddur-title"].firstMatch
                XCTAssertTrue(heading.waitForExistence(timeout: 10))
                XCTAssertEqual(heading.label, "עמידה · אבות")
                app.buttons["siddur-close"].tap()
                assertPage(app, page)
                XCTAssertEqual(target.value as? String, text)
            }
            if compact || i == 0 {
                (page == 1 ? next : previous).tap()
                assertPage(app, 3 - page)
                (page == 1 ? previous : next).tap()
                assertPage(app, page)
                XCTAssertEqual(target.value as? String, text)
            }
            if !compact && i == 0 {
                layout.tap()
                XCTAssertFalse(next.exists)
                XCTAssertEqual(target.value as? String, text)
                layout.tap()
                assertPage(app, page)
                XCTAssertEqual(target.value as? String, text)
                // Keep exercising the spread's drag destinations on wide devices.
                layout.tap()
            }
        }
        XCTAssertFalse(app.descendants(matching: .any)["retry"].exists)
    }
}
#endif
