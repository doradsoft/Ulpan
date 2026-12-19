import SwiftUI

private struct InterlockingEdge: Shape {
    let cut: PlacementPage.Cut

    func path(in rect: CGRect) -> Path {
        var line = Path()
        var start = rect.origin
        line.move(to: start)
        let tab = min(rect.width, rect.height)
        func edge(_ dx: CGFloat, _ dy: CGFloat, _ sign: Int) {
            let length = hypot(dx, dy)
            guard length > 0 else { return }
            let end = CGPoint(x: start.x + dx, y: start.y + dy)
            func point(_ along: CGFloat, _ height: CGFloat) -> CGPoint {
                let fraction = 0.5 + along * tab / length
                let lift = height * CGFloat(sign) * tab / length
                return CGPoint(x: start.x + dx * fraction + dy * lift,
                               y: start.y + dy * fraction - dx * lift)
            }
            if sign != 0 {
                line.addLine(to: point(-0.19, 0))
                line.addCurve(to: point(-0.128, 0.113), control1: point(0.015, 0), control2: point(-0.128, 0.034))
                line.addCurve(to: point(0.128, 0.113), control1: point(-0.128, 0.278), control2: point(0.128, 0.278))
                line.addCurve(to: point(0.19, 0), control1: point(0.128, 0.034), control2: point(-0.015, 0))
            }
            line.addLine(to: end)
            start = end
        }
        edge(rect.width, 0, cut.top)
        edge(0, rect.height, cut.right)
        edge(-rect.width, 0, cut.bottom)
        edge(0, -rect.height, cut.left)
        line.closeSubpath()
        return line
    }
}

struct PuzzleTile: View {
    let page: PlacementPage
    let i: Int
    let visible: Bool
    let line: Color
    let bold, done: Bool

    var body: some View {
        let shape = InterlockingEdge(cut: page.cuts[i])
        ZStack {
            if visible {
                GeometryReader { g in
                    let w = g.size.width, h = g.size.height
                    Art(page.scene!.image)
                        .frame(width: w * CGFloat(page.cols), height: h * CGFloat(page.rows))
                        .offset(x: -w * CGFloat(i % page.cols), y: -h * CGFloat(i / page.cols))
                }.clipShape(shape)
            }
            if !done {
                shape.stroke(line.opacity(bold ? 1 : 0.65), lineWidth: bold ? 3 : 1)
            }
        }
    }
}

struct CompassDrawing: View {
    let north: Int
    var body: some View {
        Canvas { context, size in
            let r = min(size.width, size.height) / 2
            context.translateBy(x: size.width / 2, y: size.height / 2)
            context.scaleBy(x: r / 100, y: r / 100)
            let rim = Path(ellipseIn: CGRect(x: -83, y: -83, width: 166, height: 166))
            context.fill(rim, with: .color(.white))
            context.stroke(rim, with: .color(.tealGame), lineWidth: 4)
            context.rotate(by: .degrees(45.0 * Double(north)))
            for i in 0..<32 {
                var tick = Path()
                tick.move(to: CGPoint(x: 0, y: -78))
                tick.addLine(to: CGPoint(x: 0, y: i.isMultiple(of: 4) ? -65 : -72))
                context.stroke(tick, with: .color(.tealGame), lineWidth: 1.6)
                context.rotate(by: .degrees(11.25))
            }
            for color in [Color.red, Color.ink] {
                var pointer = Path()
                pointer.move(to: CGPoint(x: 0, y: -58))
                pointer.addLine(to: CGPoint(x: 9, y: 0))
                pointer.addLine(to: CGPoint(x: -9, y: 0))
                pointer.closeSubpath()
                context.fill(pointer, with: .color(color))
                context.rotate(by: .degrees(180))
            }
            context.fill(Path(ellipseIn: CGRect(x: -6, y: -6, width: 12, height: 12)), with: .color(.orange))
        }.accessibilityLabel("החוד האדום \(PlacementPage.positions[north])")
    }
}

struct RefugeDrawing: View {
    var body: some View {
        Canvas { context, size in
            context.scaleBy(x: size.width / 1000, y: size.height / 1200)
            let land = Gradient(colors: [.init(red: 0.66, green: 0.82, blue: 0.54),
                                         .init(red: 0.97, green: 0.88, blue: 0.57),
                                         .init(red: 0.89, green: 0.57, blue: 0.32)])
            context.fill(Path(CGRect(x: 0, y: 0, width: 1000, height: 1200)),
                         with: .linearGradient(land, startPoint: .zero, endPoint: CGPoint(x: 0, y: 1200)))
            func curve(_ x: CGFloat, _ y: CGFloat, _ coords: [CGFloat]) -> Path {
                var path = Path()
                path.move(to: CGPoint(x: x, y: y))
                for n in stride(from: 0, to: coords.count, by: 6) {
                    path.addCurve(to: CGPoint(x: coords[n + 4], y: coords[n + 5]),
                                  control1: CGPoint(x: coords[n], y: coords[n + 1]),
                                  control2: CGPoint(x: coords[n + 2], y: coords[n + 3]))
                }
                return path
            }
            let hills = curve(611, 0, [525,165,437,131,320,400, 269,596,332,715,194,945,
                                       339,1070,471,912,481,694, 520,538,499,419,571,252])
            context.fill(hills, with: .color(.green.opacity(0.2)))
            var sea = curve(468, -30, [386,132,337,220,341,305, 336,340,301,335,286,323,
                                      277,449,235,531,202,659, 163,774,96,924,-30,1089])
            sea.addLine(to: CGPoint(x: -30, y: -30))
            sea.closeSubpath()
            let blue = Color(red: 0.15, green: 0.54, blue: 0.66)
            context.stroke(sea, with: .color(.paper), lineWidth: 22)
            context.fill(sea, with: .color(blue))
            let river = curve(628, 0, [635,38,560,82,602,154, 607,200,572,227,581,287,
                                      581,345,522,459,582,512, 601,551,520,599,561,630,
                                      590,677,501,709,547,751, 580,793,531,806,550,851])
            context.stroke(river, with: .color(.paper), lineWidth: 17)
            context.stroke(river, with: .color(blue), lineWidth: 10)
            let kinneret = curve(582, 403, [557,392,542,344,569,316, 598,300,626,338,610,361])
            let salt = curve(544, 816, [599,824,581,868,566,920, 544,976,537,993,507,1009,
                                        503,1023,537,1005,523,1064, 490,1148,429,1107,456,1023,
                                        502,949,477,848,544,816])
            for lake in [kinneret, salt] {
                context.stroke(lake, with: .color(.paper), lineWidth: 10)
                context.fill(lake, with: .color(blue))
            }
            func label(_ name: String, _ x: CGFloat, _ y: CGFloat, _ color: Color) {
                let text = Text(name).font(.system(size: 39, weight: .bold)).foregroundColor(color)
                context.draw(text, at: CGPoint(x: x, y: y))
            }
            label("↑ צ", 110, 94, .white)
            label("הים הגדול", 140, 260, .white)
            label("כנרת", 481, 347, .ink)
            label("הירדן", 640, 686, .ink)
            label("ים המלח", 661, 1025, .ink)
        }.clipShape(RoundedRectangle(cornerRadius: 16))
    }
}
