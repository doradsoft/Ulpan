import XCTest
@testable import Ulpan

final class ProblemBookTests: XCTestCase {
    private func numbers(_ row: Reading) -> [Int] {
        row.text.split(whereSeparator: { !$0.isNumber }).compactMap { Int(String($0)) }
    }

    func testFreshBoardsUniqueChoicesAndOfflinePronunciation() {
        XCTAssertNotNil(Reading.lookup("פתרו את הבעיה"))
        for id in ["WORD_PROBLEMS", "TRAVEL", "ELECTRIC_POWER"] {
            XCTAssertNotNil(Art.load("logo_" + id.lowercased()))
            let levels: [Level] = id == "WORD_PROBLEMS" ? [.little, .big, .teen] : [.big, .teen]
            for level in levels {
                var first = Set<[String]>()
                for _ in 0..<20 {
                    let deal = ProblemBook.deal(id, level)
                    XCTAssertEqual(deal.count, 5)
                    let stories = deal.map { $0.lines.map(\.text) }
                    XCTAssertEqual(Set(stories).count, 5)
                    first.insert(stories[0])
                    for p in deal {
                        XCTAssertEqual(p.choices.count, 4)
                        XCTAssertEqual(Set(p.choices).count, 4)
                        XCTAssertEqual(p.choices.indices.filter { p.matches($0) == true }.count, 1)
                        XCTAssertNil(p.matches(4))
                        XCTAssertNil(p.matches(-1))
                        for row in p.lines {
                            XCTAssertFalse(row.text.contains("@") || row.ipa.contains("@"))
                            XCTAssertEqual(row.spans.count, row.sounds.count)
                            XCTAssertTrue(row.ipa.contains("ˈ"))
                        }
                        if id == "WORD_PROBLEMS" { XCTAssertNil(p.table) }
                        else {
                            XCTAssertEqual(p.table?.rows.count, 2)
                            XCTAssertEqual(p.table?.headers.count, 3)
                            XCTAssertTrue(p.table!.headers.allSatisfy { $0.contains("\n") })
                        }
                    }
                }
                XCTAssertGreaterThan(first.count, 10)
            }
        }
    }

    func testStoriesCanBeSolvedInOrderWithNoRemainder() {
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                for p in ProblemBook.deal("WORD_PROBLEMS", level) {
                    var result = numbers(p.lines[0]).reduce(1, *)
                    for row in p.lines.dropFirst().dropLast() {
                        let n = numbers(row)[0]
                        if row.text.hasPrefix("הוסיפו") { result += n }
                        else if row.text.hasPrefix("לקחו") { result -= n }
                        else {
                            XCTAssertEqual(level, .teen)
                            XCTAssertEqual(result % n, 0)
                            result /= n
                        }
                        XCTAssertGreaterThan(result, 0)
                    }
                    XCTAssertEqual(p.answer, String(result))
                }
            }
        }
    }

    func testCyclistAndLeadAccountForBothDepartures() {
        for level in [Level.big, .teen] {
            for _ in 0..<30 {
                for p in ProblemBook.deal("TRAVEL", level) {
                    let minutes = numbers(p.lines[0]).first ?? 0
                    let delay = p.lines[0].text.hasPrefix(p.table!.rows[0]) ? -minutes : minutes
                    XCTAssertEqual(level == .teen, delay != 0)
                    let times = p.lines[1...2].map { row in
                        let n = numbers(row)
                        XCTAssertEqual(n[0] * 60 % n[1], 0)
                        return n[0] * 60 / n[1]
                    }
                    let delta = times[0] - times[1] - delay
                    XCTAssertNotEqual(delta, 0)
                    let name = p.table!.rows[delta < 0 ? 0 : 1]
                    XCTAssertEqual(p.answer, "\(name) · \(abs(delta)) דק׳")
                }
            }
        }
    }

    func testSteadyDirectCurrentSolveFromDisplayedValues() {
        for level in [Level.big, .teen] {
            for _ in 0..<30 {
                for p in ProblemBook.deal("ELECTRIC_POWER", level) {
                    let readings = p.lines.prefix(2).map { row in
                        let n = numbers(row)
                        if row.text.contains("ואט") {
                            XCTAssertEqual(n[0] % n[1], 0)
                            return n[0] / n[1]
                        }
                        return n[0] * n[1]
                    }
                    let total = p.lines.last!.text.contains("הכולל")
                    let result = total ? readings[0] + readings[1] : abs(readings[0] - readings[1])
                    XCTAssertGreaterThan(result, 0)
                    XCTAssertEqual(p.answer, String(result))
                }
            }
        }
    }
}
