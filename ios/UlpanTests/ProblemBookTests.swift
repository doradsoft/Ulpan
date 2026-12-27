import XCTest
@testable import Ulpan

final class ProblemBookTests: XCTestCase {
    private func numbers(_ row: Reading) -> [Int] {
        row.text.replacingOccurrences(of: "אחת", with: "1")
            .split(whereSeparator: { !$0.isNumber }).compactMap { Int(String($0)) }
    }

    func testFreshBoardsUniqueChoicesAndOfflinePronunciation() {
        XCTAssertNotNil(Reading.lookup("פתרו את הבעיה"))
        for id in ["WORD_PROBLEMS", "TRAVEL", "ELECTRIC_POWER"] {
            XCTAssertNotNil(Art.load("logo_" + id.lowercased()))
            let levels: [Level] = id == "WORD_PROBLEMS" ? [.little, .big, .teen] : [.big, .teen]
            for level in levels {
                let count = level == .little ? 3 : 4
                var first = Set<[String]>()
                for _ in 0..<20 {
                    let deal = ProblemBook.deal(id, level)
                    XCTAssertEqual(deal.count, 5)
                    let stories = deal.map { $0.lines.map(\.text) }
                    XCTAssertEqual(Set(stories).count, 5)
                    first.insert(stories[0])
                    for p in deal {
                        XCTAssertTrue((1...2).contains(p.pictures.count), p.lines.map(\.text).joined())
                        if id == "ELECTRIC_POWER" { XCTAssertEqual(p.pictures.count, 2) }
                        if id == "TRAVEL" {
                            // Only the simultaneous departure explicitly names time (זמן).
                            let expected = level == .big
                                ? ["object_bicycle", "object_vocab_stopwatch"]
                                : ["object_bicycle"]
                            XCTAssertEqual(p.pictures, expected)
                        }
                        if level == .little {
                            XCTAssertNotNil(p.counterArt)
                            XCTAssertEqual(p.counterArt, p.pictures.first)
                        } else { XCTAssertNil(p.counterArt) }
                        XCTAssertEqual(p.choices.count, count)
                        XCTAssertEqual(Set(p.choices).count, count)
                        XCTAssertEqual(p.choices.indices.filter { p.matches($0) == true }.count, 1)
                        XCTAssertNil(p.matches(count))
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

    func testLittleUsesOneOperationWithinTenAndFeminineNumbers() {
        for _ in 0..<60 {
            let deal = ProblemBook.deal("WORD_PROBLEMS", .little)
            XCTAssertEqual(Set(deal.map { $0.lines.last!.text }).count, 5)
            XCTAssertEqual(Set(deal.map(\.answer)).count, 5)
            let adds = deal.filter { $0.lines[1].text.hasPrefix("הוסיפו") }.count
            XCTAssertTrue((2...3).contains(adds))
            for p in deal {
                XCTAssertEqual(p.lines.count, 3)
                XCTAssertEqual(numbers(p.lines[0]).first, p.startingCount)
                XCTAssertTrue(p.choices.allSatisfy { (1...10).contains(Int($0) ?? 0) })
                let add = p.lines[1].text.hasPrefix("הוסיפו")
                XCTAssertTrue(p.hint.contains(add ? "הוסיפו" : "נמחקו"))
                for (i, line) in p.lines.prefix(2).enumerated() {
                    let quantities = numbers(line)
                    XCTAssertEqual(quantities.count, 1)
                    let n = quantities.first ?? 0
                    XCTAssertTrue((1...10).contains(n))
                    if i == 0 { XCTAssertEqual(n == 1, line.text.contains("הייתה")) }
                    if n == 1 {
                        XCTAssertTrue(line.text.hasSuffix(" אחת."))
                        XCTAssertTrue(line.ipa.hasSuffix("ʔaχˈat"))
                    }
                    if n == 2 { XCTAssertTrue(line.ipa.contains("ʃtˈej ")) }
                    if n == 10 { XCTAssertTrue(line.ipa.contains("ʔˈeseʁ ")) }
                }
            }
        }
    }

    func testStoriesCanBeSolvedInOrderWithNoRemainder() {
        var sawWeight = 0
        var sawDeposit = 0
        for level in [Level.little, .big, .teen] {
            for _ in 0..<30 {
                let deal = ProblemBook.deal("WORD_PROBLEMS", level)
                if level != .little {
                    XCTAssertEqual(deal.filter { $0.source.contains("ברוטו") }.count, 1)
                    XCTAssertEqual(deal.filter { $0.source.contains("חוק הפיקדון") }.count, 1)
                }
                for p in deal {
                    let joined = p.lines.map(\.text).joined(separator: " ")
                    if p.source.contains("ברוטו") {
                        sawWeight += 1
                        let all = p.lines.flatMap { numbers($0) }
                        let expected: Int
                        if joined.contains("ארגזים זהים") && joined.contains("המשקל ברוטו הכולל") {
                            expected = all[0] * (all[1] + all[2])
                        } else if joined.contains("ארגזים זהים") && joined.contains("משקל הנטו הכולל") {
                            expected = all[0] * (all[1] - all[2])
                        } else if joined.contains("ק״ג ברוטו") {
                            expected = all[0] * 1000 - all[1]
                        } else if joined.contains("המשקל ברוטו") {
                            expected = all[0] + all[1]
                        } else {
                            expected = all[0] - all[1]
                        }
                        XCTAssertGreaterThan(expected, 0)
                        XCTAssertEqual(p.answer, String(expected))
                    } else if p.source.contains("חוק הפיקדון") {
                        sawDeposit += 1
                        let first = numbers(p.lines[0])[0]
                        let expected: Int
                        if joined.contains("כמה בקבוקים החזרנו") {
                            expected = first * 100 / 30
                        } else if joined.contains("כמה שקלים נקבל") {
                            let glass = numbers(p.lines[1])[0]
                            expected = (first * 30 + glass * 120) / 100
                        } else {
                            let totalShekels = numbers(p.lines[1]).last!
                            expected = (totalShekels * 100 - first * 30) / 120
                        }
                        XCTAssertGreaterThan(expected, 0)
                        XCTAssertEqual(p.answer, String(expected))
                    } else {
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
        XCTAssertGreaterThanOrEqual(sawWeight, 60)
        XCTAssertGreaterThanOrEqual(sawDeposit, 60)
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
