import Foundation

enum CircuitPart: String {
    case cell = "סוללה"
    case bulb = "נורה"
    case lever = "מתג"
}

struct CircuitLead: Hashable {
    let a, b: Int
    func other(_ pin: Int) -> Int? { pin == a ? b : pin == b ? a : nil }
}

struct Wiring: Hashable {
    var leads: [CircuitLead] = []
    var closed = false
    func at(_ pin: Int) -> CircuitLead? { leads.first { $0.other(pin) != nil } }
    func unplug(_ pin: Int) -> Self { Self(leads: leads.filter { $0.other(pin) == nil }, closed: closed) }
}

struct Circuit: Hashable {
    let parts: [CircuitPart]
    let positiveLeft: Bool
    var start = Wiring()
    var terminals: Range<Int> { 0..<(parts.count * 2) }
    var hasSwitch: Bool { parts.contains(.lever) }
    var question: String {
        switch parts.count {
        case 2: "חברו את הסוללה לנורה"
        case 3: "חברו את המעגל וסגרו את המתג"
        default: "חברו שתי נורות בטור וסגרו את המתג"
        }
    }

    func lit(_ state: Wiring) -> Bool { state.leads.count == parts.count && (!hasSwitch || state.closed) }

    func name(_ pin: Int) -> String {
        let part = parts[pin / 2]
        let side = pin.isMultiple(of: 2) ? "שמאל" : "ימין"
        switch part {
        case .cell: return pin.isMultiple(of: 2) == positiveLeft ? "סוללה, פלוס" : "סוללה, מינוס"
        case .lever: return "מתג, \(side)"
        case .bulb:
            let ordinal = parts.prefix(pin / 2 + 1).filter { $0 == .bulb }.count
            return "נורה \(ordinal), \(side)"
        }
    }

    func connect(_ state: Wiring, _ a: Int, _ b: Int) -> Wiring? {
        guard terminals.contains(a), terminals.contains(b), a / 2 != b / 2,
              state.at(a) == nil, state.at(b) == nil else { return nil }
        // Follow the path from a through the opposite pin of each component. A
        // connection back to its free end may only complete the full series loop.
        var end = a ^ 1
        while let next = state.at(end)?.other(end) { end = next ^ 1 }
        if end == b && state.leads.count + 1 != parts.count { return nil }
        var next = state
        next.leads.append(CircuitLead(a: a, b: b))
        return next
    }

    func suggest(_ state: Wiring, selected: Int?) -> CircuitLead? {
        guard let a = selected ?? terminals.first(where: { state.at($0) == nil }),
              let b = terminals.first(where: { connect(state, a, $0) != nil }) else { return nil }
        return CircuitLead(a: a, b: b)
    }

    static func deal(_ level: Level) -> [Circuit] {
        let count = level.rawValue + 1
        precondition((2...4).contains(count))
        var options: [Circuit] = []
        for cell in 0..<count {
            let switches = count == 2 ? [-1] : (0..<count).filter { $0 != cell }
            for lever in switches {
                var parts = Array(repeating: CircuitPart.bulb, count: count)
                parts[cell] = .cell
                if lever >= 0 { parts[lever] = .lever }
                options.append(Circuit(parts: parts, positiveLeft: true))
                options.append(Circuit(parts: parts, positiveLeft: false))
            }
        }
        var deal = Array(options.shuffled().prefix(4))
        if count == 2 {
            for i in 0..<2 {
                let pin = Int.random(in: 0...1)
                deal[i].start.leads = [CircuitLead(a: pin, b: pin + 2)]
            }
        }
        return deal
    }
}
