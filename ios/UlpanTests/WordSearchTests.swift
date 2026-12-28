import XCTest
@testable import Ulpan

final class WordSearchTests: XCTestCase {
    private let book = WordSearchBook.shared
    private let levels: [(Level, Int, Int)] = [(.little, 5, 3), (.big, 7, 4), (.teen, 9, 5)]

    private struct Random: RandomNumberGenerator {
        var seed: UInt64 = 157
        mutating func next() -> UInt64 {
            seed = seed &* 6364136223846793005 &+ 1442695040888963407
            return seed
        }
    }

    @MainActor func testIllustrationsAndSyllableReadingsForEveryTopic() throws {
        let game = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "WORD_SEARCH" })
        XCTAssertEqual(game.levels, [.little, .big, .teen])
        XCTAssertNotNil(Reading.lookup(WordSearchRound.question))
        XCTAssertEqual(Set(book.themes.map(\.theme)).count, 12)
        for topic in book.themes {
            XCTAssertEqual(Set(topic.words.map(\.word)).count, topic.words.count)
            for entry in topic.words {
                XCTAssertNotNil(Art.load(entry.art), entry.word)
                let reading = entry.reading
                XCTAssertEqual(reading.text, entry.word)
                XCTAssertEqual(reading.spelling, entry.spelling)
                XCTAssertEqual(reading.pronunciation, entry.ipa)
                XCTAssertEqual(reading.spans.count, reading.sounds.count)
                XCTAssertFalse(reading.sounds.isEmpty)
            }
        }
    }

    func testEveryTopicAndLevelRandomizesRealLayoutsAndPlaysToCompletion() {
        var random = Random()
        for (level, side, count) in levels {
            XCTAssertEqual(Set(book.deal(level).map(\.theme)).count, 3)
            for topic in book.themes {
                var grids = Set<String>()
                var paths = Set<[[Int]]>()
                for _ in 0..<6 {
                    let puzzle = WordSearchPuzzle.make(topic, level: level, using: &random)
                    let grid = puzzle.grid
                    grids.insert(String(puzzle.letters))
                    paths.insert(puzzle.examples)
                    XCTAssertEqual(grid.side, side)
                    XCTAssertEqual(puzzle.letters.count, side * side)
                    XCTAssertEqual(Set(puzzle.words.map(\.word)).count, count)
                    XCTAssertTrue(puzzle.words.allSatisfy { topic.words.contains($0) })
                    XCTAssertEqual(puzzle.examples.count, count)
                    XCTAssertFalse(puzzle.letters.contains(" "))
                    var round = WordSearchRound(puzzle: puzzle)
                    var diagonal = false
                    for (i, path) in puzzle.examples.enumerated() {
                        XCTAssertEqual(round.clue, i)
                        XCTAssertFalse(round.complete)
                        XCTAssertEqual(puzzle.text(path), puzzle.words[i].word)
                        let start = path.first!, end = path.last!
                        XCTAssertEqual(grid.run(from: start, to: end), path)
                        XCTAssertNil(grid.run(from: end, to: start))
                        for (a, b) in zip(path, path.dropFirst()) {
                            let dx = b % side - a % side, dy = b / side - a / side
                            if dx == -1 && dy == 1 { diagonal = true }
                            else { XCTAssertTrue((dx == -1 && dy == 0) || (dx == 0 && dy == 1)) }
                        }
                        if i.isMultiple(of: 2) {
                            XCTAssertEqual(round.tap(start), .pending)
                            XCTAssertEqual(round.first, start)
                            XCTAssertEqual(round.tap(end), .found(i))
                        } else {
                            XCTAssertEqual(round.submit(from: start, to: end), .found(i))
                        }
                        XCTAssertEqual(round.marks[i], path)
                        XCTAssertNil(round.first)
                    }
                    XCTAssertEqual(diagonal, level == .teen)
                    XCTAssertTrue(round.complete)
                    XCTAssertNil(round.clue)
                }
                XCTAssertGreaterThan(grids.count, 1)
                XCTAssertGreaterThan(paths.count, 1)
            }
        }
    }

    func testBothWordsKeepTheirSharedLetterAndAnAccidentalRunScoresOnlyOnce() throws {
        let entries = book.themes.flatMap(\.words)
        let words = try ["תפוח", "סוס", "אגס"].map { word in
            try XCTUnwrap(entries.first { $0.word == word })
        }
        let grid = WordSearchGrid(side: 5)
        let paths = [[14, 13, 12, 11], [7, 12, 17], [24, 23, 22]]
        let extra = [4, 3, 2, 1]
        var letters = Array(repeating: Character("י"), count: 25)
        for (i, path) in paths.enumerated() {
            for (cell, value) in zip(path, words[i].word) { letters[cell] = value }
        }
        for (cell, value) in zip(extra, words[0].word) { letters[cell] = value }
        let puzzle = WordSearchPuzzle(theme: "", grid: grid, words: words, letters: letters, examples: paths)
        var round = WordSearchRound(puzzle: puzzle)
        XCTAssertEqual(round.submit(from: 14, to: 11), .found(0))
        XCTAssertEqual(round.submit(from: 7, to: 17), .found(1))
        XCTAssertEqual(round.owners(12), [0, 1])
        XCTAssertFalse(round.complete)
        XCTAssertEqual(round.submit(from: 4, to: 1), .known)
        XCTAssertEqual(round.marks[0], paths[0])
        XCTAssertEqual(round.submit(from: 24, to: 22), .found(2))
        XCTAssertTrue(round.complete)
        var alternate = WordSearchRound(puzzle: puzzle)
        XCTAssertEqual(alternate.tap(4), .pending)
        XCTAssertEqual(alternate.tap(1), .found(0))
        XCTAssertEqual(alternate.marks[0], extra)
        XCTAssertEqual(alternate.submit(from: 14, to: 11), .known)
        XCTAssertEqual(alternate.marks.count, 1)
    }

    func testFinalLettersRemainDistinctAndInvalidSelectionsDoNotScore() throws {
        let lemon = try XCTUnwrap(book.themes.flatMap(\.words).first { $0.word == "לימון" })
        var letters = Array(repeating: Character("י"), count: 25)
        for (i, value) in lemon.word.enumerated() {
            letters[4 - i] = value
            letters[9 - i] = value
        }
        letters[5] = "נ"
        let puzzle = WordSearchPuzzle(theme: "", grid: WordSearchGrid(side: 5), words: [lemon],
                                      letters: letters, examples: [[4, 3, 2, 1, 0]])
        var round = WordSearchRound(puzzle: puzzle)
        XCTAssertEqual(round.tap(4), .pending)
        XCTAssertEqual(round.tap(4), .pending)
        XCTAssertNil(round.first)
        XCTAssertEqual(round.submit(from: 9, to: 5), .wrong)
        XCTAssertEqual(round.submit(from: 0, to: 4), .wrong)
        XCTAssertEqual(round.submit(from: 0, to: -1), .wrong)
        XCTAssertTrue(round.marks.isEmpty)
        XCTAssertEqual(round.submit(from: 4, to: 0), .found(0))
        XCTAssertTrue(round.complete)
    }

    func testPhysicalCoordinatesDoNotWrapOrReverseOnCompactScreens() {
        for (_, side, count) in levels {
            let grid = WordSearchGrid(side: side)
            XCTAssertNil(grid.run(from: side, to: side - 1))
            XCTAssertNil(grid.run(from: side + 1, to: 1))
            XCTAssertNil(grid.run(from: 0, to: 1))
            XCTAssertNil(grid.run(from: 0, to: side + 1))
            XCTAssertEqual(grid.run(from: 1, to: side) != nil, side == 9)
            XCTAssertNil(grid.run(from: 0, to: side * side))
            for (w, h) in [(300, 320), (362, 550), (640, 145), (820, 500), (830, 820)] {
                let size = CGSize(width: CGFloat(w), height: CGFloat(h))
                let layout = WordSearchLayout(size, count: count)
                let unit = layout.edge / CGFloat(side)
                let listW = layout.card.width * CGFloat(layout.columns) + 6 * CGFloat(layout.columns - 1)
                let listH = layout.card.height * CGFloat(layout.rows) + 6 * CGFloat(layout.rows - 1)
                let requiredW = layout.wide ? listW + layout.edge + 20 : max(listW, layout.edge + 10)
                let requiredH = layout.wide ? max(listH, layout.edge + 10) : listH + layout.edge + 20
                XCTAssertLessThanOrEqual(requiredW, size.width + 0.01)
                XCTAssertLessThanOrEqual(requiredH, size.height + 0.01)
                XCTAssertGreaterThan(unit, 12)
                XCTAssertLessThan(grid.center(0, unit: unit).x, grid.center(1, unit: unit).x)
                XCTAssertLessThan(grid.center(0, unit: unit).y, grid.center(side, unit: unit).y)
                for cell in grid.slots {
                    XCTAssertEqual(grid.hit(grid.center(cell, unit: unit), unit: unit), cell)
                }
            }
        }
    }
}
