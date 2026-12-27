import SwiftUI

struct VisitMap: View {
    let model: GateRoute
    let fraction: CGFloat
    let photo, labels: Bool
    let select: (Int) -> Void
    static let walls = ["NORTH": "צפון", "SOUTH": "דרום", "EAST": "מזרח", "WEST": "מערב"]

    var body: some View {
        GeometryReader { proxy in
            let size = proxy.size
            let map = GateProjection(size: size, temple: model.temple, labels: labels)
            ZStack(alignment: .topLeading) {
                if model.temple {
                    CourtDrawing().frame(width: map.frame.width, height: map.frame.height)
                        .position(x: map.frame.midX, y: map.frame.midY)
                } else {
                    cityBackground(map)
                    if labels { cityLabels(map) }
                    else { pathOverlay(map).allowsHitTesting(false) }
                }
                ForEach(model.order.indices, id: \.self) { index in
                    let gate = model.order[index]
                    if model.temple || fraction == 1 || index != model.step {
                        marker(gate, index, map)
                    }
                }
                if !model.temple {
                    let pose = map.pose(model, fraction)
                    PointedMarker(angle: pose.1, done: model.currentSolved)
                        .frame(width: map.dot * 1.75, height: map.dot * 1.75)
                        .position(pose.0).allowsHitTesting(false)
                }
            }
            .frame(width: size.width, height: size.height, alignment: .topLeading)
            .clipShape(RoundedRectangle(cornerRadius: 14))
        }.environment(\.layoutDirection, .leftToRight)
    }

    private func cityBackground(_ map: GateProjection) -> some View {
        ZStack {
            if photo {
                Art("jerusalem_walls").frame(width: map.frame.width, height: map.frame.height)
                    .position(x: map.frame.midX, y: map.frame.midY)
            } else {
                Canvas { ctx, _ in
                    var walls = Path()
                    let points = VisualLibrary.shared.tour.flatMap(\.path).map(map.project)
                    walls.addLines(points)
                    walls.closeSubpath()
                    ctx.fill(walls, with: .color(.orange.opacity(0.24)))
                    ctx.stroke(walls, with: .color(.brown), lineWidth: 8)
                }
            }
        }
        .background(Color.brown.opacity(0.1))
        .mask(Rectangle().frame(height: max(1, map.size.height - map.band * 2)))
    }

    private func pathOverlay(_ map: GateProjection) -> some View {
        Canvas { ctx, _ in
            for pos in 0..<(model.order.count - 1) {
                var path = Path()
                path.addLines(model.leg(pos).map(map.project))
                let traversed = model.walked.contains(pos)
                let incoming = pos + 1 == model.step && fraction < 1
                ctx.stroke(path, with: .color(.black.opacity(0.65)), lineWidth: 5)
                ctx.stroke(path, with: .color(.paper),
                           style: StrokeStyle(lineWidth: 2.5, lineCap: .round, dash: [2, 5]))
                if traversed {
                    ctx.stroke(path.trimmedPath(from: 0, to: incoming ? fraction : 1), with: .color(.mint),
                               style: StrokeStyle(lineWidth: 3, lineCap: .round))
                }
            }
        }
    }

    @ViewBuilder private func cityLabels(_ map: GateProjection) -> some View {
        let ordered = [1, 2, 3, 4, 0, 7, 6, 5]
        ForEach(ordered.indices, id: \.self) { i in
            let id = ordered[i]
            let point = map.point(id)
            let label = CGPoint(x: map.size.width * (CGFloat(i % 4) + 0.5) / 4,
                                y: i < 4 ? map.band / 2 : map.size.height - map.band / 2)
            let leader = Path { path in path.move(to: point); path.addLine(to: label) }
            leader.stroke(Color.white, lineWidth: 4).allowsHitTesting(false)
            leader.stroke(Color.tealGame, lineWidth: 2).allowsHitTesting(false)
            Button { select(id) } label: {
                Text(model.label(id)).font(.perek(.subheadline, .bold)).lineLimit(model.label(id).wordLines).minimumScaleFactor(0.6)
                    .multilineTextAlignment(.center)
                    .frame(width: max(1, map.size.width / 4 - 4), height: max(1, map.band - 4))
                    .background(model.answer == id ? Color.yellow : .white, in: RoundedRectangle(cornerRadius: 8))
            }.buttonStyle(.plain).position(label)
        }
    }

    private func marker(_ gate: Int, _ index: Int, _ map: GateProjection) -> some View {
        let focused = model.answer == gate
        let done = model.solved.contains(gate)
        let diameter = map.dot * (focused ? 1 : 0.85)
        let title = model.temple && labels ? "\(gate + 1)" : done ? "✓" : model.temple ? "\(index + 1)" : ""
        let foreground = done && !focused ? Color.white : .ink
        let wall = model.temple ? Self.walls[VisualLibrary.shared.temple[gate].wall]! : ""
        let spoken = labels ? model.label(gate) : "שער \(index + 1) \(wall)" + (done ? " הושלם" : "")
        return Button { select(gate) } label: {
            Text(title).font(.perek(fixed: diameter * 0.56, .bold)).foregroundStyle(foreground)
                .frame(width: diameter, height: diameter)
                .background(focused ? Color.yellow : done ? .tealGame : .orange, in: Circle())
                .overlay(Circle().stroke(focused ? Color.red : .white, lineWidth: 1.8))
                .opacity(focused && !model.temple ? 0 : 1)
                .frame(width: max(25, diameter), height: max(25, diameter))
                .contentShape(Circle())
        }.buttonStyle(.plain).accessibilityLabel(spoken).position(map.point(gate))
    }
}

struct GateProjection {
    let size: CGSize
    let temple: Bool
    let frame: CGRect
    let band, dot: CGFloat

    init(size: CGSize, temple: Bool, labels: Bool) {
        self.size = size
        self.temple = temple
        let bandHeight = labels && !temple ? min(58, size.height * 0.21) : 0
        band = bandHeight
        if temple {
            let k = min(size.width / 720, size.height / 450)
            frame = CGRect(x: size.width / 2 - 360 * k, y: size.height / 2 - 225 * k,
                           width: 720 * k, height: 450 * k)
            dot = max(13, min(44, k * 65))
        } else {
            let k = min(size.width / 898, (size.height - 2 * bandHeight) / 348)
            frame = CGRect(x: size.width / 2 - 483 * k, y: size.height / 2 - 381 * k,
                           width: 1180 * k, height: 724 * k)
            dot = max(11, min(38, 43 * k))
        }
    }

    func project(_ normalized: CGPoint) -> CGPoint {
        CGPoint(x: frame.minX + frame.width * normalized.x, y: frame.minY + frame.height * normalized.y)
    }

    func point(_ id: Int) -> CGPoint {
        if !temple { return project(VisualLibrary.shared.tour[id].path[0]) }
        let arches = VisualLibrary.shared.temple
        let wall = arches[id].wall
        let span = arches.indices.filter { arches[$0].wall == wall }
        let f = (CGFloat(span.firstIndex(of: id)!) + 0.5) / CGFloat(span.count)
        let x: CGFloat = wall == "EAST" ? 614 : wall == "WEST" ? 106 : 106 + 508 * f
        let y: CGFloat = wall == "NORTH" ? 72 : wall == "SOUTH" ? 378 : 72 + 306 * f
        return project(CGPoint(x: x / 720, y: y / 450))
    }

    func pose(_ model: GateRoute, _ fraction: CGFloat) -> (CGPoint, Double) {
        let target = VisualLibrary.shared.tour[model.answer].angle
        if fraction >= 1 || model.step == 0 { return (point(model.answer), target) }
        let path = model.leg(model.step - 1).map(project)
        let distances = zip(path, path.dropFirst()).map { a, b in hypot(b.x - a.x, b.y - a.y) }
        var remaining = fraction * distances.reduce(0, +)
        for i in distances.indices {
            if remaining <= distances[i] {
                let a = path[i], b = path[i + 1]
                let t = remaining / max(0.001, distances[i])
                let p = CGPoint(x: a.x + t * (b.x - a.x), y: a.y + t * (b.y - a.y))
                let heading = Double(atan2(b.y - a.y, b.x - a.x)) * 180 / .pi + (model.clockwise ? 7 : -7)
                let turn = (target - heading + 540).truncatingRemainder(dividingBy: 360) - 180
                return (p, heading + turn * max(0, Double(fraction) - 0.54) / 0.46)
            }
            remaining -= distances[i]
        }
        return (point(model.answer), target)
    }
}

private struct PointedMarker: View {
    let angle: Double
    let done: Bool

    var body: some View {
        Canvas { ctx, size in
            let radius = size.width / 3.5
            let pt = CGPoint(x: size.width / 2, y: size.height / 2)
            var marker = Path()
            marker.addArc(center: pt, radius: radius, startAngle: .degrees(38), endAngle: .degrees(322), clockwise: false)
            marker.addLine(to: CGPoint(x: pt.x + radius * 1.68, y: pt.y))
            marker.closeSubpath()
            ctx.stroke(marker, with: .color(.white), lineWidth: 4)
            ctx.fill(marker, with: .color(.red))
        }.rotationEffect(.degrees(angle))
            .overlay { if done { Text("✓").font(.perek(.caption, .bold)).foregroundStyle(.white) } }
    }
}

struct CourtDrawing: View {
    var body: some View {
        Canvas { ctx, size in
            ctx.scaleBy(x: size.width / 720, y: size.height / 450)
            func block(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ fill: Color) {
                let path = Path(CGRect(x: x, y: y, width: w, height: h))
                ctx.fill(path, with: .color(fill))
                ctx.stroke(path, with: .color(.brown), lineWidth: 3)
            }
            block(106, 72, 508, 306, .paper)
            for i in 0..<17 {
                for y: CGFloat in [60, 366] { block(95 + 31 * CGFloat(i), y, 30, 24, .orange.opacity(0.52)) }
            }
            for i in 0..<11 {
                for x: CGFloat in [94, 602] { block(x, 59 + 30 * CGFloat(i), 24, 29, .orange.opacity(0.52)) }
            }
            block(169, 148, 182, 154, .yellow.opacity(0.26))
            block(185, 165, 149, 120, .white)
            block(313, 121, 60, 208, .white)
            block(355, 190, 26, 70, .orange)
            block(466, 255, 35, 76, .paper)
            block(444, 185, 80, 80, .paper)
            block(452, 193, 64, 64, .orange.opacity(0.37))
            ctx.draw(Image(systemName: "flame.fill"), in: CGRect(x: 467, y: 201, width: 34, height: 42))
            for (name, x, y) in [("צפון", 360, 24), ("דרום", 360, 426), ("מזרח", 678, 225), ("מערב", 42, 225)] {
                ctx.draw(Text(name).font(.perek(fixed: 26, .bold)), at: CGPoint(x: x, y: y))
            }
        }.background(Color.orange.opacity(0.13))
    }
}

struct CityApproach: View {
    let clockwise: Bool
    let progress: CGFloat

    var body: some View {
        Canvas { context, size in
            var canvas = context
            if !clockwise {
                canvas.translateBy(x: size.width, y: 0)
                canvas.scaleBy(x: -1, y: 1)
            }
            streets(&canvas, size)
        }
        .background(LinearGradient(colors: [Color(hex: "87C3D4"), Color(hex: "FFE6B8")],
                                   startPoint: .top, endPoint: .center))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func streets(_ ctx: inout GraphicsContext, _ size: CGSize) {
        let w = size.width, h = size.height
        let travel = 4.5 * progress
        let eye = 1.63 + 0.024 * cos(8.5 * travel)
        let sway = 0.034 * sin(4.25 * travel)
        let horizon = h * (0.465 + 0.0025 * cos(8.5 * travel))
        let focal = h * 0.88
        let center = w * 0.5 - focal * tan(CGFloat.pi * 7 / 180)
        // Project each near and far corner in metres with the same head motion as the walking camera.
        func at(_ x: CGFloat, _ y: CGFloat, _ z: CGFloat) -> CGPoint {
            let k = focal / max(1, z - travel)
            return CGPoint(x: center + (x - sway) * k, y: horizon + (eye - y) * k)
        }
        func face(_ points: [CGPoint], _ color: Color, seams: Bool = false) {
            var path = Path()
            path.addLines(points)
            path.closeSubpath()
            ctx.fill(path, with: .color(color))
            if seams { ctx.stroke(path, with: .color(.brown.opacity(0.55)), lineWidth: max(0.6, h * 0.0017)) }
        }
        func wall(_ x: CGFloat, _ a: CGFloat, _ b: CGFloat, _ z: CGFloat, _ end: CGFloat, _ color: Color) {
            face([at(x,a,z), at(x,b,z), at(x,b,end), at(x,a,end)], color, seams: true)
        }
        let sun = CGRect(x: 0.215 * w, y: 0.218 * h, width: 0.086 * h, height: 0.086 * h)
        ctx.fill(Path(ellipseIn: sun), with: .color(.paper))
        for i in 0...18 {
            let x = CGFloat(i) * w * 0.022
            let roof = horizon - h * (0.044 + 0.008 * CGFloat(i * 3 % 5))
            let house = CGRect(x: x, y: roof, width: 0.024 * w, height: horizon - roof)
            ctx.fill(Path(house), with: .color(Color(hex: "F6DFBA")))
            ctx.stroke(Path(house), with: .color(.brown.opacity(0.45)), lineWidth: 1)
        }
        let ground = Path(CGRect(x: 0, y: horizon, width: w, height: h - horizon))
        ctx.fill(ground, with: .color(Color(hex: "A8A667")))
        let limestone = ["E9C18C", "F0CD99", "E1B780", "F6D7AA", "E6BD8F"].map { Color(hex: $0) }
        let paving = ["DDC4A5", "E6CFAD", "EED9BC", "DDC6AA", "E8D0B6"].map { Color(hex: $0) }
        for row in (0...35).reversed() {
            let z = CGFloat(row) * 0.82, end = z + 0.82
            if end <= travel + 1 { break }
            for col in -1...5 {
                let edge = -1.95 + (CGFloat(col) + CGFloat(row % 2) / 2) * 0.825
                let a = max(-1.95, edge), b = min(3, edge + 0.825)
                if a < b {
                    face([at(a,0,z), at(b,0,z), at(b,0,end), at(a,0,end)],
                         paving[(row * 3 + col + 1) % 5], seams: true)
                }
            }
            face([at(-2.16,0.08,z), at(-1.95,0.08,z), at(-1.95,0.08,end), at(-2.16,0.08,end)], .paper, seams: true)
        }
        for i in (0...12).reversed() {
            let z = 3 + CGFloat(i) * 2.65
            if z <= travel + 1 { break }
            let x = -2.78 - CGFloat(i % 3) * 0.3
            let top = at(x, 3.45 + CGFloat(i * 3 % 5) * 0.38, z)
            let base = at(x, 0.28, z)
            let radius = 0.44 * focal / (z - travel)
            let trunk = CGRect(x: base.x - radius / 6, y: base.y, width: radius / 3, height: at(x,0,z).y - base.y)
            ctx.fill(Path(trunk), with: .color(.brown))
            for side: CGFloat in [-1, 1] {
                var path = Path()
                let edge = base.x + side * radius
                path.move(to: top)
                path.addCurve(to: base, control1: CGPoint(x: edge, y: top.y + 2 * radius),
                              control2: CGPoint(x: edge, y: base.y))
                path.closeSubpath()
                ctx.fill(path, with: .color(Color(hex: side < 0 ? "477656" : "234F43")))
            }
        }
        wall(3, 0, 4, travel + 1, 500, limestone[0])
        for row in 0...9 {
            let y = CGFloat(row) * 0.4
            for i in 0...37 {
                let z = (CGFloat(i) + CGFloat(row % 2) * 0.5) * 1.05
                if z + 1.05 <= travel + 1 || at(3, y, z + 1.05).x > w { continue }
                let tone = ((i * 73 + row * 53) ^ (i * row * 7)) % 5
                wall(3, y, y + 0.4, z, z + 1.05, limestone[tone])
            }
        }
        wall(2.93, 3.9, 4.03, travel + 1, 500, .paper)
        for i in (0...28).reversed() {
            let z = CGFloat(i) * 1.84
            if z <= travel + 1 { break }
            face([at(3,4,z), at(3.38,4,z), at(3.38,4.72,z), at(3,4.72,z)], .brown)
            wall(3, 4, 4.72, z, z + 0.98, limestone[1])
            wall(2.98, 4.64, 4.74, z, z + 0.98, .paper)
        }
    }
}
