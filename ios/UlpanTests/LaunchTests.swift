import SwiftUI
import UIKit
import XCTest
@testable import Ulpan

final class LaunchTests: XCTestCase {
    func testTheAppBringsEveryWeightOfItsLettering() {
        // A missing file would quietly fall back to the system font.
        for weight in [Font.Weight.regular, .semibold, .bold] {
            XCTAssertNotNil(UIFont(name: Perek.face(weight), size: 17), Perek.face(weight))
        }
        XCTAssertNotNil(UIFont(name: "GveretLevin-Regular", size: 17))
    }

    @MainActor
    func testEveryLessonStartsInTheHostedApp() async throws {
        let lessons = Catalog.shared.cards
        XCTAssertEqual(lessons.count, 174)
        try await withWindow { window, reader, day in
            for lesson in lessons {
                let level = try XCTUnwrap(lesson.levels.first, lesson.id)
                try await show(lesson, level: level, day: day, window: window, reader: reader)
            }
        }
    }

    @MainActor
    func testServiceChartsAcceptCorrectionsThroughTheHostedBoard() async throws {
        // Two of the five insignia of a line belong to nobody, so every place turns them down.
        let dress = try XCTUnwrap(ServicePack.all["POLICE"]?.uniform).question, line = "איזה סמל שייך לכל שוטר?"
        for (id, questions, cards) in [("POLICE_RANKS", [ServiceRound.Task.order.rawValue], 3), ("POLICE_UNITS", [dress, line, line], 5)] {
            try await checkRounds(id, .teen, questions) { s in
                let choose = try XCTUnwrap(s.onNumber)
                var open = Set(0..<(s.question == dress ? 5 : 3))
                for card in 0..<cards where !s.solved {
                    for target in open.sorted() {
                        let before = s.pairs.answers
                        choose(card)
                        choose(target)
                        if s.solved || s.pairs.answers == before {
                            open.remove(target)
                            break
                        }
                        XCTAssertTrue(s.retrying)
                    }
                    XCTAssertGreaterThanOrEqual(open.count, 2 - card)
                    XCTAssertEqual(s.solved, open.isEmpty)
                }
                XCTAssertTrue(s.solved)
                XCTAssertFalse(s.hint)
            }
        }
    }

    @MainActor
    func testDepotKeepsTheShelfPromptAndControlsAcrossMaps() async throws {
        let questions = Array(repeating: WarehousePuzzle.depotQuestion, count: 4)
        try await checkRounds("FIRE_RESCUE_DEPOT", .teen, questions) { s in
            XCTAssertNotNil(s.onLetter)
            XCTAssertTrue(s.source.contains("מדף"))
        }
    }

    @MainActor
    func testSanctityMovesFromTheTourToTheMapAndThenThePlacementBoard() async throws {
        let lessons = SacredLessons.shared
        try await checkRounds("SANCTITY", .little, [
            "איזו דרגת קדושה רואים בתמונה?", "איזו דרגת קדושה מסומנת במפה?", lessons.formations["RANKS"]!.question,
        ]) { s in
            if s.stage == 0 {
                XCTAssertTrue(s.source.contains(lessons.mount[2].source))
                let choose = try XCTUnwrap(s.onNumber)
                let advance = try XCTUnwrap(s.onEnter)
                // LITTLE has two names. Once identified, another key must leave the answer intact.
                choose(0)
                choose(1)
                XCTAssertFalse(s.retrying || s.solved || s.hint || s.hasHint)
                advance()
                XCTAssertTrue(s.source.contains(lessons.mount[3].source))
                XCTAssertTrue(s.hasHint)
            } else if s.stage == 1 {
                XCTAssertNotNil(s.onNumber)
                XCTAssertTrue(lessons.mount.contains { s.source.contains($0.source) })
            } else {
                XCTAssertNil(s.onNumber)
                XCTAssertNil(s.onEnter)
            }
        }
    }

    @MainActor
    func testShoppingMovesFromOffersToExpiryDatesAndAReceiptWithTwoErrors() async throws {
        try await checkRounds("SMART_SHOPPING", .teen, [
            ShopTrip.question, ShopTrip.question, MealPlan.question,
            ShopTrip.question, ReceiptCheck.twoQuestion, ShopTrip.question,
        ]) { s in
            if s.stage == 2 { XCTAssertTrue(s.source.contains("יש יותר אוכל מימים")) }
            if s.stage == 5 {
                // The final shopping list needs two different products. One pack can never finish it.
                let buy = try XCTUnwrap(s.onNumber)
                buy(0)
                XCTAssertFalse(s.hint)
                XCTAssertFalse(s.solved || s.retrying)
            }
        }
    }

    @MainActor
    func testCurrencyCounterSwitchesBetweenWhatTheCustomerPaysAndReceives() async throws {
        try await checkRounds("CURRENCY", .teen, [
            Postcards.question, Exchange.payQuestion, Exchange.payerQuestion,
            WorldShops.question, Exchange.takerQuestion, RateMove.question,
        ]) { s in
            if s.stage == 2 || s.stage == 4 {
                XCTAssertEqual(s.source, "שערי תרגול בלבד, לא השער של היום")
                let pay = try XCTUnwrap(s.onNumber)
                pay(0) // One shekel is a partial payment in either direction.
                XCTAssertFalse(s.hint)
                XCTAssertFalse(s.solved || s.retrying)
            }
        }
    }

    @MainActor
    func testCountingCoinsCompletesPaymentAndTheNextCustomerStartsFresh() async throws {
        let prices = [3, 4, 6, 7, 8, 9]
        let possibleAmounts = [prices, [2, 5, 10], prices, Array(1...7)]
        var paid = [Int]()
        try await checkRounds("SHEKELS", .little, [
            MoneyTask.pay.question, MoneyTask.breakUp.question, MoneyTask.pay.question, MoneyTask.change.question,
        ]) { s in
            let put = try XCTUnwrap(s.onNumber)
            // Paying, breaking a coin and giving change all accept one-shekel coins.
            var count = 0
            while !s.solved && count < 10 {
                put(0)
                count += 1
                XCTAssertFalse(s.retrying)
            }
            XCTAssertTrue(possibleAmounts[s.stage].contains(count))
            paid.append(count)
            XCTAssertTrue(s.solved)
            XCTAssertEqual(s.pairs.answers, 1)
            put(0)
            XCTAssertEqual(s.pairs.answers, 1)
        }
        XCTAssertNotEqual(paid[0], paid[2], "The two purchases should have different prices")
    }

    @MainActor
    func testScaleAcceptsFiftyGramScoopsInEmptyAndPartlyFilledBowls() async throws {
        try await checkRounds("KITCHEN_MEASURE", .big, [
            Kitchen.pourRecipe, Kitchen.weighRecipe, Kitchen.pourRecipe, Kitchen.weighRecipe,
        ]) { s in
            guard s.question == Kitchen.weighRecipe else { return }
            let scoop = try XCTUnwrap(s.onNumber)
            // The empty bowl needs 250–600 g. The last recipe already has some and needs another 150–400 g.
            let needed = s.stage == 1 ? 5...12 : 3...8
            var count = 0
            while !s.solved && count < needed.upperBound {
                scoop(0)
                count += 1
                XCTAssertFalse(s.retrying)
            }
            XCTAssertTrue(needed.contains(count))
            XCTAssertTrue(s.solved)
            XCTAssertEqual(s.pairs.answers, 1)
        }
    }

    @MainActor
    func testBrokenRulerWarningAppearsOnlyOnTheSecondMeasurement() async throws {
        try await checkRounds("LENGTH_MEASURE", .teen, [
            LengthTask.order.question, Sizes.question, LengthTask.match.question,
            LengthTask.match.question, LengthTask.gap.question,
        ]) { s in
            XCTAssertEqual(s.source.contains("הסרגל נשבר"), s.stage == 3)
            if s.stage == 1 {
                let pick = try XCTUnwrap(s.onNumber)
                pick(0)
                XCTAssertFalse(s.hint)
                XCTAssertEqual(s.pairs.answers, 0)
            }
        }
    }

    @MainActor
    func testEnglishBoardsQueueEachSelectionBeforeImmediateFeedback() async throws {
        try await withWindow { window, reader, day in
            for id in ["LANG_DAILY", "LANG_TORAH", "LANG_TALK", "LANG_STORY", "LANG_SHOP"] {
                let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == id })
                let level = try XCTUnwrap(lesson.levels.first)
                try await show(lesson, level: level, day: day, window: window, reader: reader) { session in
                    let choose = try XCTUnwrap(session.onNumber)
                    // Make the selections in one run-loop turn so the speech queue cannot drain between taps.
                    reader.soundOn = true
                    defer { reader.soundOn = false }
                    choose(0)
                    switch id {
                    case "LANG_TALK":
                        choose(0)
                        choose(1)
                        let lines = reader.choiceLines
                        XCTAssertEqual(lines.map(\.speaker), ["ljspeech", "noa", "ljspeech", "noa"])
                        let pack = try XCTUnwrap(LanguageLibrary.shared.pack(for: id))
                        XCTAssertTrue(pack.conversation.contains { phrase in
                            lines.count == 4 && phrase.meanings?[lines[0].text] == lines[1].text &&
                                phrase.meanings?[lines[2].text] == lines[3].text
                        })
                    case "LANG_SHOP":
                        for _ in 0..<10 { choose(0) }
                        let submit = try XCTUnwrap(session.onEnter)
                        submit()
                        XCTAssertTrue(session.retrying)
                        let pack = try XCTUnwrap(AdventureLibrary.shared.pack(for: id))
                        let product = try XCTUnwrap(pack.words.first { $0.text == reader.choiceLines.first?.text })
                        XCTAssertEqual(reader.choiceLines.map(\.text), (0..<10).flatMap { _ in [product.text, product.he] })
                    case "LANG_STORY":
                        let pack = try XCTUnwrap(AdventureLibrary.shared.pack(for: id))
                        let scenes = pack.stories.flatMap(\.scenes)
                        XCTAssertEqual(reader.choiceLines.count, 1)
                        XCTAssertTrue(scenes.contains { $0.he == reader.choiceLines.first?.text })
                    default:
                        let pack = try XCTUnwrap(LanguageLibrary.shared.pack(for: id))
                        let first = try XCTUnwrap(reader.choiceLines.first)
                        XCTAssertTrue(pack.entries(for: id).contains { $0.he == first.text })
                        XCTAssertEqual(reader.choiceLines.count, 1)
                        if !session.solved {
                            XCTAssertTrue(session.retrying)
                            choose(1)
                            XCTAssertTrue(session.solved)
                            XCTAssertEqual(Set(reader.choiceLines.map(\.text)).count, 2)
                        }
                    }
                }
            }
        }
    }

    /// Verify the prompts, progress and controls installed by successive boards, including
    /// transitions where two different boards use exactly the same question.
    @MainActor
    private func checkRounds(_ id: String, _ level: Level, _ questions: [String],
                             exercise: @MainActor (GameSession) throws -> Void) async throws {
        let lesson = try XCTUnwrap(Catalog.shared.cards.first { $0.id == id })
        XCTAssertTrue(lesson.levels.contains(level))
        try await withWindow { window, reader, day in
            try await show(lesson, level: level, day: day, window: window, reader: reader) { s in
                for (stage, question) in questions.enumerated() {
                    if stage > 0 {
                        let before = s.boardID
                        let next = try XCTUnwrap(s.next, id)
                        s.jump(to: next, solved: false)
                        for _ in 0..<80 {
                            try await Task.sleep(for: .milliseconds(25))
                            if s.boardID != before { break }
                        }
                        XCTAssertNotEqual(s.boardID, before, id)
                    }
                    XCTAssertEqual(s.stage, stage, id)
                    XCTAssertEqual(s.total, questions.count, id)
                    XCTAssertEqual(s.question, question, id)
                    XCTAssertFalse(s.solved || s.retrying || s.hint, id)
                    XCTAssertEqual(s.pairs.answers, 0, id)
                    s.toggleHint()
                    XCTAssertTrue(s.hint, id)
                    try exercise(s)
                }
                XCTAssertNil(s.next, id)
            }
        }
    }

    @MainActor
    private func withWindow(_ run: @MainActor (UIWindow, BoardReader, HebrewDay) async throws -> Void) async throws {
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first)
        let previous = scene.windows.first(where: \.isKeyWindow)
        let window = UIWindow(windowScene: scene)
        defer {
            window.isHidden = true
            previous?.makeKey()
        }

        let reader = BoardReader()
        reader.soundOn = false
        let day = try XCTUnwrap(HebrewDay(year: 5786, month: 6, day: 25))
        try await run(window, reader, day)
    }

    @MainActor
    private func show(_ lesson: Lesson, level: Level, day: HebrewDay, window: UIWindow, reader: BoardReader,
                      inspect: @MainActor (GameSession) async throws -> Void = { _ in }) async throws {
        let session = GameSession(lesson: lesson, level: level, today: day, reader: reader)
        let board = GameScreen(s: session, reader: reader, exit: {}, restart: { _ in })
            .environment(\.layoutDirection, .rightToLeft)
            .environment(\.locale, Locale(identifier: "he_IL"))
        let host = UIHostingController(rootView: board)
        defer {
            window.endEditing(true)
            window.rootViewController = nil
            session.leave()
        }
        print("Opening \(lesson.id) at \(level.label)")
        window.rootViewController = host
        if window.isHidden { window.makeKeyAndVisible() }
        host.view.layoutIfNeeded()

        // Several lessons deal asynchronously after onAppear. Let the first populated
        // board update the host before checking it and releasing the view hierarchy.
        for _ in 0..<80 {
            try await Task.sleep(for: .milliseconds(25))
            if !session.question.isEmpty { break }
        }
        host.view.layoutIfNeeded()
        XCTAssertTrue(host.view.window === window, lesson.id)
        XCTAssertFalse(host.view.bounds.isEmpty, lesson.id)
        XCTAssertFalse(session.question.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, lesson.id)
        XCTAssertGreaterThan(session.total, 0, lesson.id)
        if lesson.id == "FRAGRANCE" {
            XCTAssertEqual(session.total, 4)
            XCTAssertEqual(session.question, "חברו כל ריח לברכה שלו")
            XCTAssertEqual(session.source, "ביום חול, מריחים כל פריט בנפרד כדי ליהנות מריחו")
        }
        if let pack = AdventureLibrary.shared.pack(for: lesson.id) {
            XCTAssertTrue(session.hasHint)
            let first = try XCTUnwrap(pack.deal(lesson.id, level: level).first)
            XCTAssertEqual(session.question, first.instruction)
            XCTAssertEqual(session.total, lesson.id == pack.cards.story ? 2 : 3)
        } else if lesson.screen == "Language" {
            let pack = try XCTUnwrap(LanguageLibrary.shared.pack(for: lesson.id))
            let sentence = lesson.id == pack.cards.conversation
            XCTAssertTrue(session.hasHint)
            XCTAssertEqual(session.total, sentence ? 4 : 3)
            XCTAssertEqual(session.question, sentence ? pack.instructions.sentence : pack.instructions.picture)
        }
        try await inspect(session)
        XCTAssertFalse(reader.soundOn, lesson.id)
    }
}
