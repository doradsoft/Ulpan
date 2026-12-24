import XCTest
@testable import Ulpan

final class QuizTests: XCTestCase {
    @MainActor func testQuizDealsAndAutomaticTransition() throws {
        XCTAssertEqual(AdvanceButton.defaultDelay, .milliseconds(1800))
        XCTAssertNotNil(Art.load("world_land"))
        let cards = Catalog.shared.cards.filter { $0.screen == "Quiz" }
        XCTAssertEqual(cards.count, 18)
        for card in cards {
            for level in card.levels {
                var problems = Set<String>()
                for _ in 0..<6 {
                    let boards = Quiz.deal(card.id, level)
                    XCTAssertEqual(boards.count, 5)
                    XCTAssertEqual(Set(boards.map(\.text)).count, 5)
                    XCTAssertEqual(Set(boards.map(\.group)).count, 5)
                    for board in boards {
                        problems.insert(board.text)
                        XCTAssertNotNil(Reading.lookup(board.question), board.question)
                        XCTAssertEqual(Set(board.choices).count, min(4, level.rawValue + 2))
                        XCTAssertEqual(board.choices.indices.filter { board.matches($0) == true }.count, 1)
                        XCTAssertNil(board.matches(board.choices.count))
                        XCTAssertFalse(board.revealed.contains("___"))
                        if card.id == "DOT_PUZZLES" {
                            let n = try XCTUnwrap(Int(board.answer))
                            XCTAssertEqual(board.counters[0], n + board.counters[1])
                        } else {
                            let reading = try XCTUnwrap(board.voice)
                            XCTAssertEqual(reading.spans.count, reading.sounds.count)
                            if card.id == "COMPLETE_SENTENCE" {
                                for (word, sound) in zip(reading.text.split(separator: " "), reading.ipa.split(separator: " ")) {
                                    let phones = sound.trimmingCharacters(in: CharacterSet(charactersIn: "."))
                                    XCTAssertEqual(word.contains("___"), phones == String(repeating: "m", count: 26))
                                }
                            }
                        }
                        if let stem = board.art {
                            XCTAssertNotNil(Art.load(stem), stem)
                        }
                        if card.id == "CAPITALS" {
                            XCTAssertEqual(board.point.count, 2)
                            XCTAssertTrue(board.question.contains(board.text))
                            if board.key == "city" {
                                XCTAssertEqual(board.question, "מהי עיר הבירה של \(board.text)?")
                            }
                            XCTAssertNotNil(Art.load(try XCTUnwrap(board.mapArt)))
                        }
                    }
                }
                XCTAssertGreaterThan(problems.count, 5)
            }
        }
    }
}
