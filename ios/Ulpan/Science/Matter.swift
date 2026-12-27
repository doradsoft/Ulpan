import Foundation

struct Matter: Decodable {
    struct Sample: Decodable, Equatable {
        let image, description: String
        static let conditions = "\u{2066}20°C\u{2069} · אטמוספרה אחת"
        static let all: [String: Sample] = {
            guard let url = Bundle.main.url(forResource: "samples", withExtension: "json"),
                  let data = try? Data(contentsOf: url),
                  let index = try? JSONDecoder().decode([String: Sample].self, from: data)
            else { preconditionFailure("Missing or invalid samples.json") }
            return index
        }()

        // A picture of a specimen could give its state away, including to VoiceOver.
        static func sorting(_ game: String, symbol: String?, placed: Bool) -> Sample? {
            guard let symbol, game == "MAGNETS" || (game == "STATES" && placed) else { return nil }
            return all[symbol]
        }

        func label(_ name: String, symbol: String) -> String {
            "\(name), \(symbol). \(description). דוגמה ב־20 מעלות צלזיוס ובלחץ של אטמוספרה אחת"
        }
    }

    struct Chemical: Decodable {
        let name, ipa, symbol: String
        let melt, boil: Int
        var reading: Reading { Reading(name, ipa) }
        var sample: Sample { Sample.all[symbol]! }
    }

    struct Pigment: Decodable, Hashable {
        let name, ipa, hex: String
        var reading: Reading { Reading(name, ipa) }
    }

    struct Element: Decodable {
        let name, ipa, symbol: String
        let number: Int
        var reading: Reading { Reading(name, ipa) }
        var sample: Sample { Sample.all[symbol]! }
        var label: String {
            sample.label(reading.text, symbol: symbol) + ". מספר אטומי \(number)"
        }
    }

    struct Block: Decodable {
        let group, period, columns: Int
        let elements: [Element]
        var rows: Int { elements.count / columns }
        func column(_ index: Int) -> Int { group + index % columns }
        func row(_ index: Int) -> Int { period + index / columns }
    }

    static let shared: Matter = {
        guard let url = Bundle.main.url(forResource: "matter", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let decoded = try? JSONDecoder().decode(Matter.self, from: data)
        else { preconditionFailure("Missing or invalid matter.json") }
        return decoded
    }()

    let materials: [Chemical]
    let paints: [Pigment]
    let recipes: [[String]]
    let blocks: [Block]

    func temperatureDeal(_ level: Level) -> [ThermalScale] {
        let samples: [Chemical]
        if level == .big {
            let water = materials.first { $0.symbol == "H₂O" }!
            let others = materials.filter { $0.symbol != water.symbol }.shuffled()
            samples = ([water] + Array(others.prefix(2))).shuffled()
        } else {
            samples = Array(materials.shuffled().prefix(5))
        }
        return samples.map(ThermalScale.init)
    }

    func paintDeal(_ level: Level) -> [PaintExercise] {
        let palette = Dictionary(uniqueKeysWithValues: paints.map { ($0.reading.text, $0) })
        precondition(level == .little || level == .big)
        let width = level == .little ? 2 : 4
        var games: [PaintExercise] = []
        let chosenRecipes = Array(recipes.shuffled().prefix(width + 2))
        let hiddenInputs = level == .big ? Set((0..<chosenRecipes.count).shuffled().prefix(chosenRecipes.count / 2)) : Set<Int>()
        for (i, recipe) in chosenRecipes.enumerated() {
            let pigments = recipe.map { palette[$0]! }
            let colors = pigments.prefix(2).shuffled() + [pigments[2]]
            let hole = hiddenInputs.contains(i) ? Int.random(in: 0...1) : 2
            let alternatives = paints.filter { !colors.contains($0) }.shuffled()
            let answers = Array(alternatives.prefix(width - 1)) + [colors[hole]]
            games.append(PaintExercise(colors: colors, hole: hole, options: answers.shuffled()))
        }
        return games
    }
}

struct PaintExercise {
    let colors: [Matter.Pigment]
    let hole: Int
    let options: [Matter.Pigment]
    var target: Matter.Pigment { colors[hole] }
    var prompt: String { hole == 2 ? "איזה צבע נקבל בערבוב?" : "איזה צבע חסר בתערובת?" }
}

struct ThermalScale {
    let chemical: Matter.Chemical
    let low, high: Int
    let startLow, startHigh: Int
    var span: Int { high - low }

    init(_ sample: Matter.Chemical) {
        chemical = sample
        let spread = sample.boil - sample.melt
        let side = Int.random(in: 0...2)
        func margin(_ end: Int) -> Int {
            let ratio = side == end ? Double.random(in: 0.90..<1.05) : Double.random(in: 0.22..<0.34)
            return Int((Double(spread) * ratio).rounded())
        }
        let lo = sample.melt - margin(0)
        let hi = sample.boil + margin(1)
        low = lo
        high = hi
        let s = hi - lo
        let gap = max(1, s / 8)
        let minHigh = sample.melt + gap
        let maxLow = sample.boil - gap
        let tol = max(1, Int((Double(s) * 0.03).rounded()))
        var chosenLow = min(maxLow, lo + s / 3)
        var chosenHigh = max(minHigh, hi - s / 3)
        if chosenLow == sample.melt { chosenLow = max(lo, chosenLow - tol) }
        if chosenHigh == sample.boil { chosenHigh = min(hi, chosenHigh + tol) }
        for _ in 0..<40 {
            let a = lo + Int((Double(s) * Double.random(in: 0.14..<0.42)).rounded())
            let b = hi - Int((Double(s) * Double.random(in: 0.14..<0.42)).rounded())
            if a <= maxLow && b >= minHigh && b - a >= gap && abs(a - sample.melt) > tol && abs(b - sample.boil) > tol {
                chosenLow = a
                chosenHigh = b
                break
            }
        }
        startLow = chosenLow
        startHigh = chosenHigh
    }

    func target(_ upper: Bool) -> Int { upper ? chemical.boil : chemical.melt }
    func start(_ upper: Bool) -> Int { upper ? startHigh : startLow }
    func position(_ value: Int) -> CGFloat { CGFloat(high - value) / CGFloat(span) }
    func value(at position: CGFloat) -> Int {
        Int((CGFloat(high) - min(1, max(0, position)) * CGFloat(span)).rounded())
    }
    func move(_ upper: Bool, to raw: Int, other: Int, snap: Bool) -> Int {
        let gap = max(1, span / 8)
        let answer = target(upper)
        let close = Double(abs(answer - raw)) <= Double(span) * 0.018
        let proposed = snap && close ? answer : raw
        return upper ? min(high, max(other + gap, proposed)) : max(low, min(other - gap, proposed))
    }
}
