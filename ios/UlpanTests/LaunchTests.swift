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
        XCTAssertEqual(lessons.count, 143)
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
        for lesson in lessons {
            try await show(lesson, day: day, window: window, reader: reader)
        }
    }

    @MainActor
    private func show(_ lesson: Lesson, day: HebrewDay, window: UIWindow, reader: BoardReader) async throws {
        let level = try XCTUnwrap(lesson.levels.first, lesson.id)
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
        XCTAssertFalse(reader.soundOn, lesson.id)
    }
}
