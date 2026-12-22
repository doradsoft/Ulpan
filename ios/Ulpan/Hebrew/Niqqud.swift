import Foundation

enum Niqqud: String, CaseIterable {
    case patah = "PATAH", qamats = "QAMATS", hiriq = "HIRIQ", tsere = "TSERE", segol = "SEGOL", holam = "HOLAM"
    case sheva = "SHEVA", qubuts = "QUBUTS", shuruk = "SHURUK"
    case hatafPatah = "HATAF_PATAH", hatafSegol = "HATAF_SEGOL", hatafQamats = "HATAF_QAMATS"

    private var row: [String] { HebrewLessons.shared.signs[rawValue]! }
    var code: Unicode.Scalar { row[0].unicodeScalars.first! }
    var label: Reading { Reading(row[1], row[2]) }

    static func pool(_ level: Level) -> [Niqqud] {
        Array(allCases.prefix((level.rawValue + 1) * 3))
    }

    var model: [PenStroke] {
        func dot(_ x: CGFloat, _ y: CGFloat) -> PenStroke { [CGPoint(x: x, y: y)] }
        func bar(_ left: CGFloat, _ right: CGFloat, _ y: CGFloat) -> PenStroke {
            [CGPoint(x: left, y: y), CGPoint(x: right, y: y)]
        }
        func stem(_ x: CGFloat) -> PenStroke { [CGPoint(x: x, y: 69), CGPoint(x: x, y: 85)] }
        func pair(_ x: CGFloat) -> [PenStroke] { [dot(x, 69), dot(x, 85)] }
        func triangle(_ x: CGFloat) -> [PenStroke] { [dot(x - 10, 69), dot(x + 10, 69), dot(x, 85)] }
        switch self {
        case .patah: return [bar(33, 67, 73)]
        case .qamats: return [bar(33, 67, 69), stem(50)]
        case .hiriq: return [dot(50, 73)]
        case .tsere: return [dot(40, 73), dot(60, 73)]
        case .segol: return triangle(50)
        case .holam: return [dot(32, 10)]
        case .sheva: return pair(50)
        case .qubuts: return [dot(36, 64), dot(50, 76), dot(64, 88)]
        case .shuruk: return [dot(41, 38)]
        case .hatafPatah: return [bar(22, 54, 73)] + pair(70)
        case .hatafSegol: return triangle(36) + pair(70)
        case .hatafQamats: return [bar(22, 54, 69), stem(38)] + pair(70)
        }
    }

    func accepts(_ ink: [PenStroke]) -> Bool {
        guard (1...5).contains(ink.count), !ink.contains(where: { $0.isEmpty }) else { return false }
        let p = ink.map(NiqqudPart.init).sorted { $0.x < $1.x }
        let single = p.count == 1
        let a = p[0]
        if self == .holam { return single && a.dot && (12...49).contains(a.x) && (0...21).contains(a.y) }
        if self == .shuruk { return single && a.dot && (24...54).contains(a.x) && (22...54).contains(a.y) }
        guard p.allSatisfy({ $0.top >= 54 && $0.bottom <= 100 && $0.left >= 5 && $0.right <= 95 }) else {
            return false
        }
        let center = (p.map(\.left).min()! + p.map(\.right).max()!) / 2
        guard abs(center - 50) <= 19 else { return false }
        switch self {
        case .patah: return single && a.bar
        case .qamats: return NiqqudPart.qamats(p)
        case .hiriq: return single && a.dot
        case .tsere: return p.count == 2 && a.horizontal(to: p[1])
        case .segol: return NiqqudPart.segol(p)
        case .sheva: return p.count == 2 && a.vertical(to: p[1])
        case .qubuts:
            guard p.count == 3 && p.allSatisfy(\.dot) else { return false }
            for (first, second) in zip(p, p.dropFirst()) {
                let dx = second.x - first.x, dy = second.y - first.y
                if dx < 6 || dy < 5 || !(0.36...2.1).contains(dy / dx) { return false }
            }
            return true
        case .hatafPatah, .hatafSegol, .hatafQamats:
            guard p.count >= 3, p[p.count - 2].vertical(to: p[p.count - 1]) else { return false }
            let vowel = Array(p.dropLast(2))
            guard vowel.map(\.right).max()! + 6 <= p[p.count - 2].x else { return false }
            if self == .hatafPatah { return vowel.count == 1 && a.bar }
            return self == .hatafSegol ? NiqqudPart.segol(vowel) : NiqqudPart.qamats(vowel)
        default: return false
        }
    }
}

private struct NiqqudPart {
    let points: PenStroke
    let left, right, top, bottom, length: CGFloat
    var x: CGFloat { (left + right) / 2 }
    var y: CGFloat { (top + bottom) / 2 }
    var w: CGFloat { right - left }
    var h: CGFloat { bottom - top }
    var dot: Bool { w <= 9 && h <= 9 && length <= 32 }
    var bar: Bool { (16...58).contains(w) && h <= 8 && length <= w * 1.55 }

    init(_ points: PenStroke) {
        self.points = points
        left = points.map(\.x).min()!
        right = points.map(\.x).max()!
        top = points.map(\.y).min()!
        bottom = points.map(\.y).max()!
        length = points.penLength
    }

    func vertical(to b: Self) -> Bool {
        dot && b.dot && abs(y - b.y) >= 9 && abs(x - b.x) <= min(8, abs(y - b.y) * 0.55)
    }

    func horizontal(to b: Self) -> Bool {
        dot && b.dot && abs(x - b.x) >= 10 && abs(y - b.y) <= min(8, abs(x - b.x) * 0.55)
    }

    static func segol(_ parts: [Self]) -> Bool {
        guard parts.count == 3 && parts.allSatisfy(\.dot) else { return false }
        let a = parts[0], b = parts[1], c = parts[2]
        return a.horizontal(to: c) && b.y >= max(a.y, c.y) + 7 &&
            b.x - a.x >= 4 && c.x - b.x >= 4 && abs((a.x + c.x) / 2 - b.x) < (c.x - a.x) * 0.3
    }

    static func qamats(_ parts: [Self]) -> Bool {
        if parts.count == 2 {
            guard let line = parts.first(where: \.bar), let foot = parts.first(where: { !$0.bar }) else {
                return false
            }
            return abs(foot.x - line.x) <= line.w * 0.3 && foot.w <= 10 &&
                foot.top >= line.y - 5 && foot.top <= line.y + 19 &&
                (9...30).contains(foot.bottom - line.y) && foot.length <= 40
        }
        let t = parts[0]
        guard parts.count == 1, (16...58).contains(t.w), (10...32).contains(t.h),
              t.length <= (t.w + t.h) * 2.1 else { return false }
        func fits(_ x: CGFloat, _ y: CGFloat) -> Bool { y <= t.top + 6 || abs(x - t.x) <= t.w * 0.26 }
        for (a, b) in zip(t.points, t.points.dropFirst()) {
            for n in 1...4 {
                let f = CGFloat(n) / 5
                if !fits(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f) { return false }
            }
        }
        return t.points.contains { $0.x == t.left && $0.y <= t.top + 5 } &&
            t.points.contains { $0.x == t.right && $0.y <= t.top + 5 } &&
            t.points.allSatisfy { fits($0.x, $0.y) } &&
            t.points.contains { $0.y <= t.top + 5 && abs($0.x - t.x) < t.w * 0.25 }
    }
}

struct PointedWord {
    let verse: String
    let reading: Reading
    let letters: [String]
    let holes: [Int: Niqqud]
    let cards: [Niqqud]

    static func sign(_ letter: String) -> Niqqud? {
        Niqqud.allCases.first { mark in
            letter.unicodeScalars.contains(mark.code) && (mark != .shuruk || letter.unicodeScalars.first == "ו")
        }
    }

    func incomplete(_ i: Int) -> String {
        guard let sign = holes[i] else { return letters[i] }
        return String(letters[i].unicodeScalars.filter { $0 != sign.code })
    }

    private static let confusable: [Niqqud: [Niqqud]] = [
        .patah: [.qamats, .hatafPatah],
        .qamats: [.patah, .hatafQamats],
        .hiriq: [.tsere, .segol, .sheva],
        .tsere: [.segol, .hiriq, .sheva],
        .segol: [.tsere, .hatafSegol, .qubuts],
        .holam: [.shuruk, .hiriq],
        .sheva: [.tsere, .hatafPatah, .hatafSegol, .hatafQamats],
        .qubuts: [.segol, .shuruk],
        .shuruk: [.holam, .qubuts],
        .hatafPatah: [.patah, .hatafQamats, .sheva],
        .hatafSegol: [.segol, .hatafPatah, .sheva],
        .hatafQamats: [.qamats, .hatafPatah, .sheva],
    ]

    static func deal(_ level: Level) -> [PointedWord] {
        let pool = Niqqud.pool(level)
        let count = level.rawValue
        var boards = [PointedWord]()
        for row in HebrewLessons.shared.examples.shuffled() where row[1].contains(" ") == (level == .teen) {
            let reading = Reading(row[1], row[2])
            let letters = reading.text.map(String.init)
            var holes = [Int: Niqqud]()
            for i in letters.indices.shuffled() {
                if let mark = sign(letters[i]), pool.contains(mark) { holes[i] = mark }
                if holes.count == count { break }
            }
            guard holes.count == count else { continue }
            var cards = Array(Set(holes.values))
            let near = holes.values.flatMap { confusable[$0] ?? [] }.filter { pool.contains($0) }.shuffled()
            for sign in near + pool.shuffled() where !cards.contains(sign) {
                cards.append(sign)
                if cards.count == count + 1 { break }
            }
            boards.append(PointedWord(verse: row[0], reading: reading, letters: letters,
                                      holes: holes, cards: cards.shuffled()))
            if boards.count == 5 { break }
        }
        return boards
    }
}
