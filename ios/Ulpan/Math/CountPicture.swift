import SwiftUI

/// Draw in the same 156 by 96 coordinate space as the Android cards.
struct CountPicture: View {
    let item: MathLibrary.Count

    var body: some View {
        Canvas { context, size in
            let unit = min(size.width / 156, size.height / 96)
            context.translateBy(x: size.width / 2 - 78 * unit, y: size.height / 2 - 48 * unit)
            context.scaleBy(x: unit, y: unit)
            Draw(context: context).card(item)
        }
        .accessibilityLabel(item.label)
    }

    private struct Draw {
        let context: GraphicsContext
        let gold = Color(red: 0.94, green: 0.61, blue: 0.15)
        let edge = Color(red: 0.64, green: 0.35, blue: 0.07)
        let light = Color(red: 1, green: 0.86, blue: 0.46)
        let blue = Color(red: 0.28, green: 0.43, blue: 0.66)

        func box(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ color: Color, _ radius: CGFloat = 3) {
            context.fill(Path(roundedRect: CGRect(x: x, y: y, width: w, height: h), cornerRadius: radius), with: .color(color))
        }

        func dot(_ x: CGFloat, _ y: CGFloat, _ radius: CGFloat, _ color: Color) {
            context.fill(Path(ellipseIn: CGRect(x: x - radius, y: y - radius,
                                                width: 2 * radius, height: 2 * radius)), with: .color(color))
        }

        func line(_ x: CGFloat, _ y: CGFloat, _ u: CGFloat, _ v: CGFloat, _ color: Color, _ width: CGFloat = 4) {
            var p = Path()
            p.move(to: CGPoint(x: x, y: y))
            p.addLine(to: CGPoint(x: u, y: v))
            context.stroke(p, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }

        func lamps(_ id: String) {
            let festival = id == "SHAMASH" || id == "HANUKKAH"
            let pairs = festival ? 4 : 3
            line(78, 24, 78, 87, .tealGame, 7)
            box(52, 84, 52, 8, .ink)
            for i in -pairs...pairs {
                let x = 78 + CGFloat(i) * (festival ? 17 : 21)
                let y: CGFloat = festival && i != 0 ? 37 : 22
                if i != 0 {
                    let base = y + 9 + 8 * CGFloat(abs(i))
                    var p = Path()
                    p.move(to: CGPoint(x: x, y: y))
                    p.addQuadCurve(to: CGPoint(x: 78, y: base), control: CGPoint(x: x, y: base))
                    context.stroke(p, with: .color(id == "SIDE_BRANCHES" ? gold : .tealGame), lineWidth: 5.5)
                }
                let lit = id == "LAMPS" || (id == "SHAMASH" && i == 0) || (id == "HANUKKAH" && i != 0)
                box(x - 7, y - 1, 14, 7, lit ? gold : .ink)
                if lit {
                    box(x - 5, y - 18, 10, 15, gold, 5)
                    dot(x, y - 8, 3, light)
                }
            }
        }

        func card(_ item: MathLibrary.Count) {
            let name = item.id
            let total = item.amount
            switch name {
            case "CORNERS":
                box(24, 12, 108, 70, blue)
                box(27, 15, 102, 64, .white)
                for x in [35, 43, 113, 121] { line(CGFloat(x), 16, CGFloat(x), 78, blue, 3) }
                for x in [24, 132] { for y in [12, 82] {
                    dot(CGFloat(x), CGFloat(y), 9, edge)
                    dot(CGFloat(x), CGFloat(y), 6, light)
                } }
            case "THREADS":
                box(46, 2, 64, 21, blue)
                for i in 0..<3 { box(64, 23 + CGFloat(i) * 6, 28, 5, .tealGame) }
                for i in 0..<total {
                    let x = 15 + 18 * CGFloat(i)
                    line(67.5 + CGFloat(i) * 3, 42, x, 82, edge, 5)
                    line(67.5 + CGFloat(i) * 3, 42, x, 82, gold, 3)
                    dot(x, 86, 5, gold)
                }
            case "SIDE_BRANCHES", "LAMPS", "HANUKKAH", "SHAMASH": lamps(name)
            case "STONES", "ROWS", "ROW_STONES":
                let row = name == "ROW_STONES"
                box(34, row ? 34 : 2, 88, row ? 28 : 92, gold, 7)
                let gems: [Color] = [.red, .tealGame, .blue, .purple, .white, .orange, .indigo, .yellow,
                                     .pink, .ink, .mint, .brown]
                for i in 0..<(row ? 3 : 12) {
                    let x = 39 + CGFloat(i % 3) * 27
                    let y: CGFloat = row ? 39 : 7 + CGFloat(i / 3) * 21
                    box(x, y, 24, 18, gems[i], 5)
                    line(x + 4, y + 5, x + 10, y + 5, .white.opacity(0.7), 2)
                    if name == "ROWS" && i % 3 == 0 {
                        line(22, y + 9, 32, y + 9, edge, 3)
                        dot(18, y + 9, 6, .tealGame)
                    }
                }
            case "ETROG":
                line(78, 5, 78, 91, edge, 6)
                box(61, 10, 34, 52, .yellow, 15)
                box(45, 32, 66, 54, .yellow, 25)
                for i in 0..<5 { dot(57 + CGFloat(i) * 9, 58 + CGFloat(i % 2) * 9, 2, gold) }
            case "LULAV":
                var path = Path()
                path.move(to: CGPoint(x: 78, y: 3))
                path.addQuadCurve(to: CGPoint(x: 78, y: 83), control: CGPoint(x: 52, y: 78))
                path.addQuadCurve(to: CGPoint(x: 78, y: 3), control: CGPoint(x: 104, y: 78))
                context.fill(path, with: .color(.tealGame))
                line(78, 14, 78, 90, .green)
                for i in 0..<3 { box(66, 44 + CGFloat(i) * 14, 24, 4, light) }
            case "HORNS":
                box(36, 6, 84, 84, edge)
                box(45, 15, 66, 66, .brown)
                for x in [32, 101] { for y in [2, 71] {
                    box(CGFloat(x), CGFloat(y), 23, 23, gold)
                    box(CGFloat(x + 2), CGFloat(y + 2), 19, 15, light)
                } }
            case "BARS":
                for y in [9, 69] { for x in [6, 82] { box(CGFloat(x), CGFloat(y), 68, 17, gold) } }
                box(6, 39, 144, 17, gold)
            default:
                for index in 0..<total { part(name, index, total) }
            }
        }

        func part(_ name: String, _ index: Int, _ total: Int) {
            let i = CGFloat(index)
            let centered = i - CGFloat(total - 1) / 2
            switch name {
            case "TABLETS":
                let x = 25 + 55 * i
                box(x, 6, 51, 84, edge, 8)
                box(x + 3, 9, 45, 78, light, 6)
                for j in 0..<5 { box(x + 10, 22 + 12 * CGFloat(j), 31, 4, edge) }
            case "BOOKS":
                let x = 14 + i * 26
                box(x, 12, 22, 72, index % 2 == 0 ? .tealGame : blue)
                for y in [19, 24, 70] { box(x + 2, CGFloat(y), 18, 3, light) }
                dot(x + 11, 43, 5, gold)
            case "CUPS":
                let x = 21 + 38 * i
                line(x, 45, x, 78, edge)
                box(x - 13, 76, 26, 6, gold)
                box(x - 16, 14, 32, 43, gold, 12)
                box(x - 13, 14, 26, 6, .red)
            case "HADAS", "WILLOWS":
                let x = 78 + centered * 44
                line(x, 12, x, 89, edge, 3)
                for leaf in 0..<5 {
                    let y = 67 - CGFloat(leaf) * 13
                    let sides = name == "HADAS" ? [-1, 1, 0] : [leaf % 2 == 0 ? 1 : -1]
                    for side in sides {
                        let tip = x + CGFloat(side) * 18
                        line(x, y, tip, y - 15, name == "HADAS" ? .tealGame : .green, 7)
                    }
                }
            case "TRUMPETS":
                let y = 25 + i * 46
                box(12, y - 6, 106, 12, .gray)
                box(14, y - 3, 100, 6, .white)
                var bell = Path()
                bell.addLines([CGPoint(x: 95, y: y - 5), CGPoint(x: 136, y: y - 19),
                               CGPoint(x: 136, y: y + 19), CGPoint(x: 95, y: y + 5)])
                context.fill(bell, with: .color(.gray))
                box(8, y - 10, 8, 20, blue)
                box(129, y - 19, 14, 38, blue, 7)
            case "SHAVUOT":
                let x = 9 + i * 73
                box(x, 24, 63, 48, edge, 9)
                box(x + 2, 18, 59, 44, gold, 9)
                for j in 0..<3 { line(x + 18 + CGFloat(j) * 13, 28, x + 12 + CGFloat(j) * 13, 39, light) }
            case "EPHOD":
                let x = 16 + i * 72
                box(x, 12, 52, 72, gold, 26)
                box(x + 5, 17, 42, 62, .ink, 21)
                for j in 0..<6 { line(x + 16, 30 + CGFloat(j) * 7, x + 36, 30 + CGFloat(j) * 7, light, 2.5) }
            case "MATZOT":
                let x = 28 + 50 * i
                dot(x, 48, 23, edge)
                dot(x, 48, 21, light)
                for u in -1...1 { for v in -1...1 { dot(x + CGFloat(u) * 10, 48 + CGFloat(v) * 10, 1.8, edge) } }
            case "RINGS":
                let center = CGPoint(x: 49 + CGFloat(index % 2) * 58, y: 24 + CGFloat(index / 2) * 48)
                dot(center.x, center.y, 21, edge)
                dot(center.x, center.y, 19, gold)
                dot(center.x, center.y, 12, .white)
            case "PILLARS", "BOARDS":
                let pillar = name == "PILLARS"
                let x = 78 + centered * (pillar ? 29 : 19)
                box(x - 7, 6, 14, 77, gold)
                box(x - 6, 8, 4, 72, light)
                if pillar {
                    box(x - 10, 80, 20, 12, edge)
                    box(x - 9, 5, 18, 9, edge)
                } else {
                    box(x - 8, 80, 7, 12, .gray)
                    box(x + 1, 80, 7, 12, .gray)
                }
            case "WAGONS":
                let x = 27 + CGFloat(index % 3) * 51
                let y = 24 + CGFloat(index / 3) * 48
                box(x - 19, y - 20, 38, 27, blue, 11)
                box(x - 22, y - 2, 44, 14, gold)
                for d in [-12, 12] {
                    dot(x + CGFloat(d), y + 13, 8, edge)
                    dot(x + CGFloat(d), y + 13, 3, light)
                }
            case "STACK", "SHOWBREAD_LOAVES":
                let x: CGFloat = name == "STACK" ? 49 : 11 + CGFloat(index / 6) * 76
                let y = 4 + CGFloat(index % 6) * 15
                box(x, y, 58, 12, edge, 4)
                box(x + 1, y, 56, 8, light, 4)
            case "OMER":
                let y = 4 + i * 13
                box(9, y, 138, 10, index % 2 == 0 ? .tealGame : blue)
                for day in 0..<7 { dot(21 + CGFloat(day) * 19, y + 5, 3, light) }
            case "SHOFARS":
                let x: CGFloat = (index < 4 ? 5 : 24) + CGFloat(index % 4) * 38
                let y: CGFloat = index < 4 ? 4 : 51
                var horn = Path()
                horn.move(to: CGPoint(x: x, y: y + 26))
                horn.addQuadCurve(to: CGPoint(x: x + 14, y: y + 5), control: CGPoint(x: x + 20, y: y + 30))
                horn.addLine(to: CGPoint(x: x + 31, y: y + 5))
                horn.addQuadCurve(to: CGPoint(x: x, y: y + 31), control: CGPoint(x: x + 35, y: y + 50))
                horn.closeSubpath()
                context.fill(horn, with: .color(light))
                context.stroke(horn, with: .color(edge), lineWidth: 2.5)
                box(x + 13, y + 1, 19, 8, edge)
            case "CURTAINS", "GOAT_CURTAINS":
                let x = 78 + centered * 13 + (index < 5 ? -3 : 3)
                let ink = name == "GOAT_CURTAINS" ? Color.brown : [blue, .purple, .tealGame][index % 3]
                box(x - 5, 10, 10, 76, ink)
                box(x - 4, 12, 3, 72, .white.opacity(0.3))
            case "GILGAL":
                let x = 6 + CGFloat(index % 4) * 37
                let y = 6 + CGFloat(index / 4) * 30
                box(x, y, 33, 24, .brown, 9)
                box(x + 1, y, 30, 18, .orange.opacity(0.6), 8)
            default: assertionFailure("Unknown count illustration \(name)")
            }
        }
    }
}
