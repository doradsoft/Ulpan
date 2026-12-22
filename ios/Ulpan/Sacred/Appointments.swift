import SwiftUI

struct Appointment {
    let year: Int
    let date: String
    let names: [String]
    var spoken: String { names.joined(separator: " ") }

    private static func rows(_ name: String) -> [[String]] {
        guard let url = Bundle.main.url(forResource: name, withExtension: "tsv"),
              let source = try? String(contentsOf: url, encoding: .utf8) else {
            preconditionFailure("Missing " + name)
        }
        return source.split(whereSeparator: \.isNewline).map { $0.components(separatedBy: "\t") }
    }

    static let portraits = Dictionary(uniqueKeysWithValues: rows("rabbi_portraits").map { ($0[0], $0[1]) })

    static func roster(_ id: String) -> [Self] {
        rows(id.lowercased()).map { row in
            let names = stride(from: 2, to: row.count, by: 2).map { row[$0].replacingOccurrences(of: "|", with: "") }
            return Self(year: Int(row[0])!, date: row[1], names: names)
        }
    }

    static func deal(_ id: String, _ level: Level) -> [SacredRound] {
        var pool = roster(id)
        if level == .teen && pool.count > 11 {
            let span = min(pool.count, 11)
            let start = Int.random(in: 0...(pool.count - span))
            pool = Array(pool[start..<(start + span)])
        }
        var sample = Array(pool.shuffled().prefix(9))
        if level == .teen {
            sample.sort { $0.year < $1.year }
            if Bool.random() { sample.swapAt(2, 3) }
            if Bool.random() { sample.swapAt(5, 6) }
        }
        let formation = id == "FIRST_ZION" ? "INDIVIDUAL" : "JOINT"
        return stride(from: 0, to: sample.count, by: 3).map { start in
            let terms = sample[start..<(start + 3)].sorted { $0.year < $1.year }
            return SacredRound(formation, terms.map(\.spoken), level, appointments: terms)
        }.shuffled()
    }
}

struct AppointmentPlate: View {
    let term: Appointment
    var people = true
    var year = true
    var active = false
    var filled = false
    var wrong = false

    var body: some View {
        let edge = wrong ? Color(hex: "BA4634") : active ? Color(hex: "DE9418") : filled ? Color.tealGame : Color(hex: "CDB68D")
        let face = wrong ? Color(hex: "FFDED5") : filled ? Color(hex: "D9F6E9") : active ? Color(hex: "FFE5AC") : .white
        let shape = RoundedRectangle(cornerRadius: 14)
        GeometryReader { g in
            let height = year && people ? min(22, g.size.height * (term.names.count == 2 ? 0.21 : 0.29)) : 0
            let row = max(1, g.size.height - height) / CGFloat(term.names.count)
            VStack(spacing: 0) {
                if year {
                    Text(term.date).font(.system(size: people ? 19 : 28, weight: .bold))
                        .foregroundStyle(Color.tealGame).lineLimit(1).minimumScaleFactor(0.4)
                        .frame(height: people ? height : g.size.height)
                }
                if people {
                    ForEach(term.names, id: \.self) { name in
                        HStack(spacing: 2) {
                            if let stem = Appointment.portraits[name] {
                                Art(stem).frame(width: g.size.width * 0.28, height: min(98, row))
                            }
                            Text(name).font(.system(size: 22, weight: .bold)).lineLimit(3)
                                .minimumScaleFactor(0.4).multilineTextAlignment(.center)
                                .foregroundStyle(Color.ink).frame(maxWidth: .infinity)
                        }.frame(height: row)
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .padding(4)
        .background(face, in: shape)
        .overlay(shape.strokeBorder(edge, lineWidth: 2))
        .contentShape(shape)
        .environment(\.layoutDirection, .rightToLeft)
    }
}

struct AppointmentSpine: View {
    var body: some View {
        Canvas { c, size in
            let x = min(29, size.width * 0.06) / 2
            var axis = Path()
            axis.move(to: CGPoint(x: x, y: size.height / 6))
            axis.addLine(to: CGPoint(x: x, y: size.height * 5 / 6))
            c.stroke(axis, with: .color(.tealGame), lineWidth: 2)
            for i in 0..<3 {
                let y = (CGFloat(i) + 0.5) * size.height / 3
                let r = x * 0.56
                let circle = CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)
                c.fill(Path(ellipseIn: circle), with: .color(.tealGame))
                c.fill(Path(ellipseIn: circle.insetBy(dx: r * 0.38, dy: r * 0.38)), with: .color(Color(hex: "FFCA56")))
            }
        }.background(Color(hex: "F7EBD7"), in: RoundedRectangle(cornerRadius: 18))
    }
}
