import SwiftUI

struct TableDrawing: View {
    let setting: VisualLibrary.Setting
    let size: Int
    let vessel, food: Bool

    var body: some View {
        GeometryReader { g in
            let span = min(g.size.width, g.size.height) * CGFloat(size) / 100
            let egg = setting.id == "EGG"
            ZStack {
                Canvas { ctx, _ in
                    ctx.translateBy(x: span / 2, y: span / 2)
                    ctx.scaleBy(x: span / 100, y: span / 100)
                    if vessel { drawContainer(&ctx) }
                    if food { drawFood(&ctx) }
                }
                if food, let image = setting.image {
                    Art(image).frame(width: span * (egg ? 0.56 : 0.82), height: span * (egg ? 0.74 : 0.82))
                }
                if egg && vessel {
                    VStack(spacing: 0) {
                        Spacer()
                        UnevenRoundedRectangle(bottomLeadingRadius: span * 0.32, bottomTrailingRadius: span * 0.32)
                            .fill(Color.tealGame).frame(width: span * 0.64, height: span * 0.3)
                            .overlay(alignment: .top) { Capsule().fill(.orange).frame(height: span * 0.04) }
                        Rectangle().fill(Color.tealGame).frame(width: span * 0.09, height: span * 0.09)
                        Capsule().fill(Color.tealGame).frame(width: span * 0.48, height: span * 0.09)
                    }
                }
            }.frame(width: span, height: span).position(x: g.size.width / 2, y: g.size.height / 2)
        }
    }

    private func disc(_ radius: CGFloat, x: CGFloat = 0, y: CGFloat = 0) -> Path {
        Path(ellipseIn: CGRect(x: x - radius, y: y - radius, width: 2 * radius, height: 2 * radius))
    }

    private func box(_ width: CGFloat, _ height: CGFloat) -> Path {
        Path(roundedRect: CGRect(x: -width / 2, y: -height / 2, width: width, height: height), cornerRadius: 4)
    }

    private func drawContainer(_ ctx: inout GraphicsContext) {
        if setting.id == "CHOCOLATE" {
            ctx.fill(box(74, 92), with: .color(.pink))
            ctx.fill(box(68, 86), with: .color(.orange))
            ctx.fill(box(56, 74), with: .color(.paper))
        } else if setting.id == "EGG" {
            let outline = Path(ellipseIn: CGRect(x: -28, y: -37, width: 56, height: 74))
            ctx.fill(outline, with: .color(.brown.opacity(0.22)))
            ctx.stroke(outline, with: .color(.tealGame), lineWidth: 1.5)
        } else {
            let rims: [String: Color] = ["BREAD": .tealGame, "APPLE": .brown, "ORANGE": .blue,
                                         "CAKE": .gray, "COOKIE": .red]
            let rim = rims[setting.id] ?? .tealGame
            ctx.fill(disc(47), with: .color(rim))
            if setting.id == "BREAD" { ctx.fill(disc(45), with: .color(.white)) }
            for _ in 0..<24 {
                if setting.id == "APPLE" || setting.id == "CAKE" {
                    let oblong = Path(ellipseIn: CGRect(x: -3, y: -46, width: 6, height: 11))
                    ctx.fill(oblong, with: .color(setting.id == "APPLE" ? .orange : .white.opacity(0.6)))
                } else {
                    ctx.fill(disc(1.8, y: -41), with: .color(setting.id == "BREAD" ? rim : .white))
                }
                ctx.rotate(by: .degrees(15))
            }
            let glaze = Gradient(colors: [.paper, .white, rim.opacity(0.38)])
            ctx.fill(disc(36), with: .radialGradient(glaze, center: .zero, startRadius: 1, endRadius: 36))
        }
    }

    private func drawFood(_ ctx: inout GraphicsContext) {
        switch setting.id {
        case "BREAD":
            let crust = Gradient(colors: [.yellow, .orange, .brown])
            ctx.fill(disc(36), with: .radialGradient(crust, center: CGPoint(x: -8, y: -10),
                                                   startRadius: 0, endRadius: 46))
            ctx.rotate(by: .degrees(-28))
            for y: CGFloat in [-15, 0, 15] {
                var line = Path()
                line.move(to: CGPoint(x: -19, y: y))
                line.addQuadCurve(to: CGPoint(x: 19, y: y), control: CGPoint(x: 0, y: y - 10))
                ctx.stroke(line, with: .color(.brown), lineWidth: 5)
                ctx.stroke(line, with: .color(.paper), lineWidth: 2)
            }
        case "CAKE":
            ctx.fill(disc(36), with: .color(.brown))
            ctx.fill(disc(33), with: .color(.pink))
            for _ in 0..<12 {
                ctx.fill(disc(5, y: 26), with: .color(.paper))
                ctx.rotate(by: .degrees(30))
            }
            for _ in 0..<3 {
                ctx.fill(disc(8, y: 8.5), with: .color(.red))
                ctx.fill(disc(3, x: -2, y: 6), with: .color(.white.opacity(0.5)))
                ctx.rotate(by: .degrees(120))
            }
        case "COOKIE":
            ctx.fill(disc(36), with: .color(.brown))
            ctx.fill(disc(33), with: .color(.orange))
            ctx.fill(disc(6), with: .color(.brown))
            for i in 0..<8 {
                ctx.fill(disc(4.5, y: CGFloat(17 + i % 3 * 4)), with: .color(.brown))
                ctx.rotate(by: .degrees(45))
            }
        case "CHOCOLATE":
            ctx.fill(box(56, 74), with: .color(.init(red: 0.28, green: 0.11, blue: 0.04)))
            for i in 0..<12 {
                let r = CGRect(x: -26 + i % 3 * 18, y: -35 + i / 3 * 18, width: 16, height: 16)
                ctx.fill(Path(roundedRect: r, cornerRadius: 2), with: .color(.brown))
                ctx.fill(Path(roundedRect: r.insetBy(dx: 2, dy: 2), cornerRadius: 2),
                         with: .color(.init(red: 0.48, green: 0.19, blue: 0.09)))
            }
        default: break
        }
    }
}
