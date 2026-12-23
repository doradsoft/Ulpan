import SwiftUI

struct FaceZone {
    let cx, cy, rx, ry: CGFloat

    func contains(x: CGFloat, y: CGFloat, pad: CGFloat = 1) -> Bool {
        let dx = (x - cx) / (rx * pad)
        let dy = (y - cy) / (ry * pad)
        return dx * dx + dy * dy <= 1
    }

    func normalizedDistance(x: CGFloat, y: CGFloat) -> CGFloat {
        hypot((x - cx) / rx, (y - cy) / ry)
    }
}

enum FacePart: String, CaseIterable {
    case eyebrows, eyelashes, eyes, ears, nose, cheeks, mouth

    var label: String {
        switch self {
        case .eyebrows: "גבות"
        case .eyelashes: "ריסים"
        case .eyes: "עיניים"
        case .ears: "אוזניים"
        case .nose: "אף"
        case .cheeks: "לחיים"
        case .mouth: "פה"
        }
    }

    var question: String {
        switch self {
        case .eyebrows: "היכן הגבות?"
        case .eyelashes: "היכן הריסים?"
        case .eyes: "היכן העיניים?"
        case .ears: "היכן האוזניים?"
        case .nose: "היכן האף?"
        case .cheeks: "היכן הלחיים?"
        case .mouth: "היכן הפה?"
        }
    }

    var zones: [FaceZone] {
        switch self {
        case .eyebrows: [FaceZone(cx: 136, cy: 134, rx: 44, ry: 18), FaceZone(cx: 264, cy: 134, rx: 44, ry: 18)]
        case .eyelashes: [FaceZone(cx: 136, cy: 166, rx: 38, ry: 16), FaceZone(cx: 264, cy: 166, rx: 38, ry: 16)]
        case .eyes: [FaceZone(cx: 136, cy: 200, rx: 35, ry: 23), FaceZone(cx: 264, cy: 200, rx: 35, ry: 23)]
        case .ears: [FaceZone(cx: 58, cy: 224, rx: 32, ry: 48), FaceZone(cx: 342, cy: 224, rx: 32, ry: 48)]
        case .nose: [FaceZone(cx: 200, cy: 250, rx: 30, ry: 32)]
        case .cheeks: [FaceZone(cx: 112, cy: 278, rx: 40, ry: 28), FaceZone(cx: 288, cy: 278, rx: 40, ry: 28)]
        case .mouth: [FaceZone(cx: 200, cy: 328, rx: 58, ry: 30)]
        }
    }

    func hit(x: CGFloat, y: CGFloat, pad: CGFloat = 1) -> Bool {
        zones.contains { $0.contains(x: x, y: y, pad: pad) }
    }

    static func hitPart(x: CGFloat, y: CGFloat, target: FacePart) -> FacePart? {
        if target.hit(x: x, y: y, pad: 1.18) { return target }
        var best: (FacePart, CGFloat)?
        for part in allCases {
            let d = part.zones.map { $0.normalizedDistance(x: x, y: y) }.min() ?? .greatestFiniteMagnitude
            if d <= 1.08, best == nil || d < best!.1 {
                best = (part, d)
            }
        }
        return best?.0
    }

    static func deal(level: Level) -> [FacePart] {
        let all = allCases.shuffled()
        if level == .baby {
            let core: [FacePart] = [.eyes, .nose, .mouth, .ears]
            let first = core.randomElement() ?? .eyes
            return [first] + all.filter { $0 != first }.prefix(4)
        }
        return all
    }
}

private struct FacePalette {
    let skin, skinEdge, hair, iris, cheek: Color
    static let all: [FacePalette] = [
        FacePalette(skin: Color(hex: "FBD7B8"), skinEdge: Color(hex: "C28458"), hair: Color(hex: "6B4423"), iris: Color(hex: "2D5A5E"), cheek: Color(hex: "F49A9A")),
        FacePalette(skin: Color(hex: "F6C9A2"), skinEdge: Color(hex: "B5774B"), hair: Color(hex: "3E2A1E"), iris: Color(hex: "4F3824"), cheek: Color(hex: "EF8F94")),
        FacePalette(skin: Color(hex: "FDE0C6"), skinEdge: Color(hex: "C88F65"), hair: Color(hex: "9C662C"), iris: Color(hex: "3B6E8C"), cheek: Color(hex: "F5A3A3")),
        FacePalette(skin: Color(hex: "E7B68E"), skinEdge: Color(hex: "A0663C"), hair: Color(hex: "2E2119"), iris: Color(hex: "3A5A40"), cheek: Color(hex: "E58285")),
    ]
}

struct FacePartsGame: View {
    @ObservedObject var s: GameSession
    @State private var targets = [FacePart]()
    @State private var palette = FacePalette.all[0]

    var body: some View {
        ZStack {
            if targets.indices.contains(s.stage) {
                FacePartsBoard(s: s, target: targets[s.stage], total: targets.count, palette: palette)
                    .id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if targets.isEmpty {
                palette = FacePalette.all.randomElement() ?? FacePalette.all[0]
                targets = DealHistory.dealFresh(key: "FACE_PARTS:\(s.level.rawValue)",
                                                signature: { $0.map(\.rawValue).joined(separator: ",") }) {
                    FacePart.deal(level: s.level)
                }
            }
        }
    }
}

private struct FacePartsBoard: View {
    @ObservedObject var s: GameSession
    let target: FacePart
    let total: Int
    let palette: FacePalette
    @State private var wrongPart: FacePart?
    @State private var attempt = 0

    var body: some View {
        VStack(spacing: 8) {
            GeometryReader { geo in
                let ratio: CGFloat = 400.0 / 440.0
                let w = min(geo.size.width, geo.size.height * ratio, 440)
                let h = w / ratio
                ZStack {
                    RoundedRectangle(cornerRadius: 24).fill(.white)
                    RoundedRectangle(cornerRadius: 24).stroke(Color(hex: "C2DBD7"), lineWidth: 1.5)
                    Canvas { ctx, size in
                        drawFace(in: &ctx, size: size, p: palette, target: target,
                                 solved: s.solved, hint: s.hint, wrong: wrongPart)
                    }
                    .contentShape(Rectangle())
                    .gesture(SpatialTapGesture().onEnded { value in
                        guard !s.solved else { return }
                        let x = value.location.x * 400 / w
                        let y = value.location.y * 440 / h
                        guard let hit = FacePart.hitPart(x: x, y: y, target: target) else { return }
                        choose(hit)
                    })
                }
                .frame(width: w, height: h)
                .position(x: geo.size.width / 2, y: geo.size.height / 2)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel("איור פנים לזיהוי \(target.label)")
                .accessibilityIdentifier("face-canvas")
            }
            Text(s.solved ? target.label : (s.hint ? "חפשו את הסימון המוזהב: \(target.label)" : "געו באיבר המבוקש על גבי הפנים"))
                .font(s.solved ? .title2.bold() : .headline)
                .foregroundStyle(Color.tealGame)
                .multilineTextAlignment(.center)
        }
        .onAppear {
            s.begin(total: total, question: target.question, source: "געו באיבר המבוקש על גבי הפנים", hint: true)
            s.onNumber = { idx in
                let all = FacePart.allCases
                if all.indices.contains(idx) { choose(all[idx]) }
            }
        }
        .task(id: attempt) {
            guard wrongPart != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            wrongPart = nil
        }
    }

    private func choose(_ part: FacePart) {
        guard !s.solved else { return }
        let ok = part == target
        wrongPart = ok ? nil : part
        attempt += 1
        s.answer(ok, completionName: ok ? target.label : nil)
    }
}

private func drawFace(
    in ctx: inout GraphicsContext,
    size: CGSize,
    p: FacePalette,
    target: FacePart,
    solved: Bool,
    hint: Bool,
    wrong: FacePart?
) {
    let sx = size.width / 400
    let sy = size.height / 440
    func pt(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x * sx, y: y * sy) }
    func rect(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> CGRect {
        CGRect(x: x * sx, y: y * sy, width: w * sx, height: h * sy)
    }

    // Ears
    let leftEar = Path(ellipseIn: rect(32, 180, 52, 88))
    let rightEar = Path(ellipseIn: rect(316, 180, 52, 88))
    ctx.fill(leftEar, with: .color(p.skin))
    ctx.stroke(leftEar, with: .color(p.skinEdge), lineWidth: 3.2 * sx)
    ctx.fill(rightEar, with: .color(p.skin))
    ctx.stroke(rightEar, with: .color(p.skinEdge), lineWidth: 3.2 * sx)

    // Hair back crown
    ctx.fill(Path(ellipseIn: rect(54, 24, 292, 190)), with: .color(p.hair))

    // Face oval
    let face = Path(ellipseIn: rect(64, 56, 272, 344))
    ctx.fill(face, with: .color(p.skin))
    ctx.stroke(face, with: .color(p.skinEdge), lineWidth: 3.5 * sx)

    // Hair bangs
    var hair = Path()
    hair.move(to: pt(68, 134))
    hair.addCurve(to: pt(200, 34), control1: pt(82, 54), control2: pt(138, 34))
    hair.addCurve(to: pt(332, 134), control1: pt(262, 34), control2: pt(318, 54))
    hair.addCurve(to: pt(200, 94), control1: pt(300, 94), control2: pt(256, 84))
    hair.addCurve(to: pt(68, 134), control1: pt(144, 84), control2: pt(100, 94))
    hair.closeSubpath()
    ctx.fill(hair, with: .color(p.hair))

    // Eyebrows
    var leftBrow = Path()
    leftBrow.move(to: pt(98, 138))
    leftBrow.addQuadCurve(to: pt(174, 138), control: pt(136, 116))
    var rightBrow = Path()
    rightBrow.move(to: pt(226, 138))
    rightBrow.addQuadCurve(to: pt(302, 138), control: pt(264, 116))
    let browStyle = StrokeStyle(lineWidth: 8 * sx, lineCap: .round)
    ctx.stroke(leftBrow, with: .color(p.hair), style: browStyle)
    ctx.stroke(rightBrow, with: .color(p.hair), style: browStyle)

    // Eyelashes
    let lashStyle = StrokeStyle(lineWidth: 3.6 * sx, lineCap: .round)
    for cx in [CGFloat(136), CGFloat(264)] {
        for (dx, dy) in [(CGFloat(-24), CGFloat(-14)), (-12, -18), (0, -20), (12, -18), (24, -14)] {
            var lash = Path()
            lash.move(to: pt(cx + dx * 0.85, 180))
            lash.addLine(to: pt(cx + dx * 1.15, 178 + dy))
            ctx.stroke(lash, with: .color(Color(hex: "232323")), style: lashStyle)
        }
    }

    // Eyes
    for cx in [CGFloat(136), CGFloat(264)] {
        let sclera = Path(ellipseIn: rect(cx - 32, 180, 64, 40))
        ctx.fill(sclera, with: .color(.white))
        ctx.stroke(sclera, with: .color(Color(hex: "26383A")), lineWidth: 3 * sx)
        ctx.fill(Path(ellipseIn: rect(cx - 14, 186, 28, 28)), with: .color(p.iris))
        ctx.fill(Path(ellipseIn: rect(cx - 7, 193, 14, 14)), with: .color(Color(hex: "151C1D")))
        ctx.fill(Path(ellipseIn: rect(cx + 2, 192, 6, 6)), with: .color(.white))
    }

    // Cheeks
    ctx.fill(Path(ellipseIn: rect(78, 256, 68, 44)), with: .color(p.cheek.opacity(0.62)))
    ctx.fill(Path(ellipseIn: rect(254, 256, 68, 44)), with: .color(p.cheek.opacity(0.62)))

    // Nose
    var nose = Path()
    nose.move(to: pt(200, 224))
    nose.addCurve(to: pt(200, 274), control1: pt(216, 244), control2: pt(222, 268))
    nose.addCurve(to: pt(200, 224), control1: pt(178, 268), control2: pt(184, 244))
    nose.closeSubpath()
    ctx.fill(nose, with: .color(Color(hex: "E7AC82")))
    ctx.stroke(nose, with: .color(p.skinEdge), style: StrokeStyle(lineWidth: 3 * sx, lineJoin: .round))

    // Mouth
    var mouth = Path()
    mouth.move(to: pt(150, 314))
    mouth.addQuadCurve(to: pt(250, 314), control: pt(200, 360))
    mouth.addQuadCurve(to: pt(150, 314), control: pt(200, 330))
    mouth.closeSubpath()
    ctx.fill(mouth, with: .color(Color(hex: "D65A4F")))
    ctx.stroke(mouth, with: .color(Color(hex: "99352C")), style: StrokeStyle(lineWidth: 3.2 * sx, lineJoin: .round))

    // Highlight rings
    func ring(_ part: FacePart, color: Color) {
        for z in part.zones {
            let box = Path(roundedRect: rect(z.cx - z.rx, z.cy - z.ry, z.rx * 2, z.ry * 2),
                           cornerRadius: 24 * sx)
            ctx.fill(box, with: .color(color.opacity(0.22)))
            ctx.stroke(box, with: .color(color), lineWidth: 4.5 * sx)
        }
    }
    if solved {
        ring(target, color: Color(hex: "1F9D55"))
    } else {
        if hint { ring(target, color: Color(hex: "D99A1E")) }
        if let wrong { ring(wrong, color: Color(hex: "C03927")) }
    }
}
