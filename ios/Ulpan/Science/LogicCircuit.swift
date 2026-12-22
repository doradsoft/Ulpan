enum LogicGate: String, CaseIterable {
    case NOT, AND, OR, XOR, NAND, NOR

    var art: String { "logic_" + rawValue.lowercased() }

    var rule: String {
        switch self {
        case .NOT: "הנורה דולקת רק כשהקלט כבוי"
        case .AND: "הנורה דולקת רק כששני הקלטים דולקים"
        case .OR: "הנורה דולקת אם לפחות קלט אחד דולק"
        case .XOR: "הנורה דולקת רק כשהקלטים שונים"
        case .NAND: "הנורה כבויה רק כששני הקלטים דולקים"
        case .NOR: "הנורה דולקת רק כששני הקלטים כבויים"
        }
    }

    func output(_ a: Bool, _ b: Bool) -> Bool {
        switch self {
        case .NOT: !a
        case .AND: a && b
        case .OR: a || b
        case .XOR: a != b
        case .NAND: !(a && b)
        case .NOR: !(a || b)
        }
    }
}

struct LogicCircuit {
    let first: LogicGate
    let second: LogicGate?
    var gates: [LogicGate] { [first, second].compactMap { $0 } }
    var switches: Int { second != nil ? 3 : first == .NOT ? 1 : 2 }
    var states: Range<Int> { 0..<(1 << switches) }

    // A, B and C occupy the low bits, in that order.
    func lamps(_ bits: Int) -> [Bool] {
        let middle = first.output(bits & 1 != 0, bits & 2 != 0)
        guard let second else { return [middle] }
        return [middle, second.output(middle, bits & 4 != 0)]
    }

    func exercises() -> [LogicExercise] {
        var puzzles: [LogicExercise] = []
        for target in Set(states.map(lamps)) {
            if let second, second.output(target[0], false) == second.output(target[0], true) { continue }
            for start in states {
                let puzzle = LogicExercise(circuit: self, start: start, target: target)
                if puzzle.distance(start) >= gates.count { puzzles.append(puzzle) }
            }
        }
        return puzzles
    }
}

struct LogicExercise {
    let circuit: LogicCircuit
    let start: Int
    let target: [Bool]

    var prompt: String {
        if target.count == 2 { return "כוונו את הנורות לפי היעדים" }
        return target[0] ? "איך מדליקים את הנורה?" : "איך מכבים את הנורה?"
    }

    func solved(_ bits: Int) -> Bool { circuit.lamps(bits) == target }

    func distance(_ bits: Int) -> Int {
        circuit.states.filter(solved).map { (bits ^ $0).nonzeroBitCount }.min()!
    }

    func hint(_ bits: Int) -> Int? {
        let remaining = distance(bits)
        return (0..<circuit.switches).first { distance(bits ^ (1 << $0)) < remaining }
    }

    static func deal(_ level: Level) -> [LogicExercise] {
        precondition(level == .big || level == .teen)
        let cascade = level == .teen
        let gates = LogicGate.allCases.filter { !cascade || $0 != .NOT }.shuffled()
        var partners = gates
        if cascade {
            repeat { partners.shuffle() } while zip(gates, partners).contains { $0 == $1 }
        }
        return gates.enumerated().map { i, first in
            let second = cascade ? partners[i] : nil
            let byTarget = Dictionary(grouping: LogicCircuit(first: first, second: second).exercises(), by: \.target)
            let chosenTarget = byTarget.keys.randomElement()!
            return byTarget[chosenTarget]!.randomElement()!
        }
    }
}
