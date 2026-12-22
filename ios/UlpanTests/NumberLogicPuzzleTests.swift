import XCTest
@testable import Ulpan

final class NumberLogicPuzzleTests: XCTestCase {
    func testRandomBoardsAndScoring() {
        for id in ["NUMBER_FIGURES", "PICTURE_EQUATIONS", "HIDDEN_DIGIT", "INEQUALITIES"] {
            let levels: [Level] = id == "INEQUALITIES" ? [.little, .big, .teen] : [.big, .teen]
            for level in levels {
                var deals = Set<String>()
                for _ in 0..<30 {
                    let deal = NumberLogicPuzzle.deal(id, level)
                    XCTAssertEqual(deal.count, 5)
                    deals.insert(String(describing: deal.map { $0.diagram?.rows.description ?? $0.lines.description }))
                    for p in deal {
                        XCTAssertNotNil(Reading.lookup(p.prompt.rawValue))
                        XCTAssertEqual(Set(p.choices).count, p.choices.count)
                        XCTAssertEqual(p.choices.indices.filter { p.matches($0) == true }.count, 1)
                        XCTAssertNil(p.matches(-1))
                        XCTAssertNil(p.matches(p.choices.count))
                        XCTAssertFalse(p.clue.isEmpty)
                        if let d = p.diagram {
                            XCTAssertEqual(String(d.rows[d.missingRow][d.missing]), p.answer)
                            check(d, level)
                        } else {
                            check(p)
                        }
                    }
                    if id == "NUMBER_FIGURES" {
                        XCTAssertEqual(Set(deal.compactMap { $0.diagram?.figure }), Set(NumberFigure.allCases))
                    } else if id == "HIDDEN_DIGIT" {
                        XCTAssertEqual(Set(deal.map(\.answer)).count, 5)
                    } else if id == "PICTURE_EQUATIONS" {
                        XCTAssertTrue((1...2).contains(deal.filter { !$0.lines.last!.hasSuffix("?") }.count))
                    } else if level == .little {
                        XCTAssertEqual(deal.map(\.answer).sorted(), ["<", "<", "=", ">", ">"])
                        var pairs = Set<[Int]>()
                        for p in deal {
                            guard let (left, right) = p.quantities else { return XCTFail("Missing dots") }
                            XCTAssertEqual(p.prompt, .sign)
                            XCTAssertEqual(Set(p.choices), Set(["<", "=", ">"]))
                            XCTAssertTrue((1...9).contains(left) && (1...9).contains(right))
                            XCTAssertEqual(p.lines, ["\(left) ? \(right)"])
                            pairs.insert([left, right].sorted())
                        }
                        XCTAssertEqual(pairs.count, 5)
                    } else {
                        XCTAssertTrue(deal.allSatisfy { $0.quantities == nil })
                    }
                }
                XCTAssertGreaterThan(deals.count, 15)
            }
        }
    }

    private func check(_ d: NumberDiagram, _ level: Level) {
        let rows = d.rows
        switch d.figure {
        case .steps, .machine:
            let k = (rows[1][1] - rows[0][1]) / (rows[1][0] - rows[0][0])
            let offset = rows[0][1] - k * rows[0][0]
            XCTAssertGreaterThan(k, 0)
            for row in rows { XCTAssertEqual(row[1], k * row[0] + offset) }
        case .houses:
            for row in rows { XCTAssertEqual(row.last!, row.dropLast().reduce(0, +)) }
        case .pairs, .triangles:
            let offsets = rows.map { row -> Int in
                let product = row[0] * row[1]
                return product - row[2]
            }
            XCTAssertEqual(Set(offsets).count, 1)
            XCTAssertTrue((-4...4).contains(offsets[0]))
            if level != .teen { XCTAssertEqual(offsets[0], 0) }
        }
    }

    private func check(_ puzzle: NumberLogicPuzzle) {
        let candidates: [String]
        switch puzzle.prompt {
        case .digit: candidates = (0...9).map { String($0) }
        case .integer: candidates = (-10...20).map { String($0) }
        default: candidates = puzzle.choices
        }
        var lines = puzzle.lines
        if lines.count > 1 {
            let pairs = puzzle.clue.components(separatedBy: "     ")
            XCTAssertEqual(pairs.count, lines.count - 1)
            for pair in pairs {
                let items = pair.components(separatedBy: " = ")
                lines = lines.map { $0.replacingOccurrences(of: items[0], with: items[1]) }
            }
        }
        let valid = candidates.filter { value in
            lines.allSatisfy { line in
                let equation = line.replacingOccurrences(of: puzzle.blank, with: value)
                if equation.split(separator: " ").contains(where: { $0.count > 1 && $0.first == "0" }) {
                    return false
                }
                let sides = equation.components(separatedBy: CharacterSet(charactersIn: "<=>")).map(evaluate)
                if equation.contains("=") { return sides[0] == sides[1] }
                if equation.contains(">") { return zip(sides, sides.dropFirst()).allSatisfy { $0 > $1 } }
                return zip(sides, sides.dropFirst()).allSatisfy { $0 < $1 }
            }
        }
        XCTAssertEqual(valid, [puzzle.answer], lines.description)
    }

    private func evaluate(_ text: String) -> Int {
        for op in ["+", "−", "×", "÷"] {
            guard let i = text.firstIndex(of: Character(op)) else { continue }
            let a = evaluate(String(text[..<i]))
            let b = evaluate(String(text[text.index(after: i)...]))
            switch op {
            case "+": return a + b
            case "−": return a - b
            case "×": return a * b
            default:
                XCTAssertEqual(a % b, 0)
                return a / b
            }
        }
        return Int(text.trimmingCharacters(in: .whitespaces))!
    }
}
