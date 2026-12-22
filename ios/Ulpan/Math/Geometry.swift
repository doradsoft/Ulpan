import SwiftUI

func mathPolar(_ origin: CGPoint, _ degrees: CGFloat, _ radius: CGFloat) -> CGPoint {
    let a = degrees * .pi / 180
    return CGPoint(x: origin.x + radius * cos(a), y: origin.y + radius * sin(a))
}

private func wedge(_ p: CGPoint, from: CGFloat, degrees: CGFloat, radius: CGFloat) -> Path {
    var path = Path()
    path.move(to: p)
    if abs(degrees - 90) < 0.01 {
        let next = mathPolar(p, from, radius * 0.76)
        path.addLine(to: next)
        path.addLine(to: mathPolar(next, from + 90, radius * 0.76))
        path.addLine(to: mathPolar(p, from + 90, radius * 0.76))
    } else {
        path.addArc(center: p, radius: radius, startAngle: .degrees(Double(from)),
                    endAngle: .degrees(Double(from + degrees)), clockwise: false)
    }
    path.closeSubpath()
    return path
}

@MainActor
struct GeometryLesson {
    static let labels = ["חדה", "ישרה", "קהה"]
    static let triangles = ["חד זווית", "ישר זווית", "קהה זווית"]
    static let clues = ["פחות מתשעים מעלות", "תשעים מעלות", "יותר מתשעים מעלות"]

    static func degrees(_ value: Int) -> Reading {
        let n = spokenNumber(value)
        return Reading("\(n.spelling) מ|ע|לות", "\(n.pronunciation) ma|ʔa|lˈot")
    }

    static func deal(triangles: Bool, level: Level) -> [MathLesson] {
        if triangles { return [sides(level), angles(level, mode: .largest)] }
        var pages = [angles(level, mode: .ray), angles(level, mode: .corner)]
        if level == .little { return pages }
        let measures = [30, 60, 90, 120, 150].shuffled().prefix(level == .big ? 3 : 4)
        let measured = measures.map { d in
            LinePair(id: "degrees-\(d)", first: LineFace("ספרו את המרווחים") {
                Diagram(angle: CGFloat(d), graduated: true)
            }, second: LineFace(degrees(d), text: "\(d)°"))
        }
        pages.append(page("חברו כל זווית למספר המעלות", "כל מרווח בין שני סימנים על הקשת הוא 30°", measured))
        let pairs = (0..<4).map { i in
            let crossing = Crossings(level, relation: i)
            return LinePair(id: "pair-\(i)", first: LineFace(Crossings.clues[i]) {
                CrossingArt(crossing: crossing, target: .orange)
            }, second: LineFace(Crossings.labels[i]))
        }
        pages.append(page("חברו כל זוג זוויות לשמו", "בכל שרטוט ישר חותך שני ישרים מקבילים", pairs))
        return pages
    }

    private static func page(_ question: String, _ tip: String, _ pairs: [LinePair]) -> MathLesson {
        let prompts = LinePrompts(question, chooseFirst: "בחרו את השרטוט המתאים",
                                  chooseSecond: "בחרו את התיאור המתאים", tip: tip)
        return MathLesson(pairs: pairs, prompts: prompts)
    }

    private static func turn(_ level: Level) -> CGFloat {
        level == .little ? 0 : level == .big ? .random(in: -30...30) : .random(in: 0...359)
    }

    private static func sides(_ level: Level) -> MathLesson {
        let equal = 50 * CGFloat(3).squareRoot()
        let tall = Bool.random()
        let iso: CGFloat = level == .teen
            ? (tall ? .random(in: 102...120) : .random(in: 61...75))
            : (tall ? .random(in: 112...134) : .random(in: 34...54))
        let offset = CGFloat.random(in: 14...27) * (Bool.random() ? -1 : 1)
        let tips = [CGPoint(x: 0, y: -equal), CGPoint(x: 0, y: -iso), CGPoint(x: offset, y: -.random(in: 38...56))]
        let names = ["שווה צלעות", "שווה שוקיים", "שונה צלעות"]
        let labels = ["שלוש צלעות שוות", "רק שתי צלעות שוות", "כל הצלעות שונות"]
        let pairs = tips.indices.map { i in
            let art = Diagram(angle: 0, turn: turn(level), corner: tips[i], ticks: [3, 2, 0][i])
            let name = LineFace(names[i], labelled: true) {
                VStack(spacing: 2) {
                    Text(names[i]).lineLimit(1).minimumScaleFactor(0.46)
                    if i == 1 {
                        Text("כאן רק שתיים שוות").font(.caption).foregroundStyle(Color.tealGame)
                            .lineLimit(1).minimumScaleFactor(0.58)
                    }
                }
            }
            return LinePair(id: "side-\(i)", first: LineFace(labels[i]) { art }, second: name)
        }
        return page("חברו כל משולש לפי הצלעות", "סימנים זהים מציינים צלעות שוות באורכן", pairs)
    }

    enum AngleMark { case none, highlight, rightSquare }

    enum LessonKind {
        case largest, ray, corner

        func mark(_ level: Level, degrees: Int) -> AngleMark {
            guard self == .largest && level == .teen else { return .highlight }
            return degrees == 90 ? .rightSquare : .none
        }
    }

    private static func angles(_ level: Level, mode: LessonKind) -> MathLesson {
        let acute = level == .teen ? 74...83 : mode == .largest ? 68...77 : 36...66
        let obtuse = level == .teen ? 98...109 : 112...136
        let degree = [Int.random(in: acute), 90, Int.random(in: obtuse)]
        let pairs = degree.indices.map { i in
            let length: CGFloat = mode == .largest ? .random(in: 72...98) : mode == .corner ? .random(in: 60...86) : 0
            let art = Diagram(angle: CGFloat(degree[i]), turn: turn(level), length: length,
                              mirror: mode != .ray && Bool.random(),
                              mark: mode.mark(level, degrees: degree[i]))
            let name = mode == .largest ? triangles[i] : labels[i]
            return LinePair(id: "angle-\(i)", first: LineFace(clues[i]) { art }, second: LineFace(name))
        }
        switch mode {
        case .largest:
            let question = level == .little ? "חברו את המשולש לסוג שלו לפי הזווית המסומנת" : "חברו את המשולש לסוג שלו"
            return page(question, "במשולש חד זווית כל שלוש הזוויות קטנות מ־90°", pairs)
        case .ray: return page("חברו כל זווית לשמה", "זווית ישרה היא בת 90°", pairs)
        case .corner: return page("חברו לפי הזווית המסומנת", "התבוננו רק בזווית הכתומה שבמשולש", pairs)
        }
    }
}

private struct Diagram: View {
    let angle: CGFloat
    var turn: CGFloat = 0
    var length: CGFloat = 0
    var mirror: Bool = false
    var corner: CGPoint?
    var ticks = 0
    var graduated = false
    var mark: GeometryLesson.AngleMark = .highlight

    var body: some View {
        Canvas { ctx, size in
            let triangle = corner != nil || length > 0
            let start = (length > 0 ? 90 - angle / 2 : -angle) + turn
            let points: [CGPoint]
            if let corner {
                let rotation = CGAffineTransform(rotationAngle: turn * .pi / 180)
                points = [corner, CGPoint(x: -50, y: 0), CGPoint(x: 50, y: 0)].map { $0.applying(rotation) }
            } else {
                let secondLength = length > 0 ? length : 100
                let raw = [.zero, mathPolar(.zero, start, mirror ? secondLength : 100),
                           mathPolar(.zero, start + angle, mirror ? 100 : secondLength)]
                points = raw
            }
            let ruler = graduated ? [CGPoint(x: 107, y: 0), CGPoint(x: -107, y: -107)] : []
            let all = points + ruler
            let xs = all.map(\.x), ys = all.map(\.y)
            let w = max(xs.max()! - xs.min()!, 1), h = max(ys.max()! - ys.min()!, 1)
            let u = 0.9 * min(size.width / w, size.height / h)
            guard u > 0 else { return }
            ctx.translateBy(x: (size.width - w * u) / 2 - xs.min()! * u,
                            y: (size.height - h * u) / 2 - ys.min()! * u)
            ctx.scaleBy(x: u, y: u)
            let a = points[0], b = points[1], c = points[2]
            var outline = Path()
            outline.addLines([b, a, c])
            if triangle {
                outline.closeSubpath()
                ctx.fill(outline, with: .color(.tealGame.opacity(0.12)))
            }
            if graduated {
                var ruler = Path()
                ruler.addArc(center: a, radius: 91, startAngle: .degrees(0), endAngle: .degrees(-180), clockwise: true)
                for i in 0...6 {
                    ruler.move(to: mathPolar(a, CGFloat(i) * -30, 81))
                    ruler.addLine(to: mathPolar(a, CGFloat(i) * -30, 103))
                }
                ctx.stroke(ruler, with: .color(.brown), lineWidth: 2.5)
            }
            if corner == nil && mark != .none {
                let path = wedge(a, from: start, degrees: angle, radius: triangle ? 24 : 34)
                if mark == .rightSquare {
                    ctx.stroke(path, with: .color(.tealGame), lineWidth: 1.5)
                } else {
                    ctx.fill(path, with: .color(.orange))
                    ctx.stroke(path, with: .color(.brown), lineWidth: 2)
                }
            }
            ctx.stroke(outline, with: .color(.tealGame), style: StrokeStyle(lineWidth: 4, lineCap: .round, lineJoin: .round))
            for (p, q) in [(a, b), (a, c), (b, c)].prefix(ticks) {
                let middle = CGPoint(x: (p.x + q.x) / 2, y: (p.y + q.y) / 2)
                let normal = atan2(q.y - p.y, q.x - p.x) * 180 / .pi + 90
                var mark = Path()
                mark.addLines([mathPolar(middle, normal, -8), mathPolar(middle, normal, 8)])
                ctx.stroke(mark, with: .color(.orange), lineWidth: 4)
            }
        }
    }
}

struct Crossings {
    static let labels = ["מתחלפות", "מתאימות", "קודקודיות", "חד צדדיות"]
    static let clues = ["בין הישרים, מצדדים שונים", "באותו מקום בכל חיתוך", "זו מול זו באותו חיתוך", "בין הישרים, באותו צד"]
    static let questions = ["סמנו זווית מתחלפת עם הכתומה", "סמנו זווית מתאימה לכתומה",
                            "סמנו זווית קודקודית לכתומה", "סמנו זווית חד צדדית עם הכתומה"]
    let reference, relation: Int
    let turn, slant: CGFloat
    let badges: [Int]
    var answer: Int { reference ^ [6, 4, 2, 7][relation] }

    init(_ level: Level, relation: Int) {
        let refs = (relation == 1 || relation == 2) ? Array(0..<8) : [0, 1, 6, 7]
        reference = refs.randomElement()!
        self.relation = relation
        turn = level == .teen
            ? CGFloat([-90, -74, -16, 16, 74, 90].randomElement()!)
            : level == .big ? CGFloat([-22, -14, 0, 14, 22].randomElement()!) : 0
        slant = CGFloat([62, 72, 108, 118].randomElement()!)
        badges = (1...8).shuffled()
    }

    func center(_ i: Int) -> CGPoint {
        mathPolar(.zero, turn + slant, (i < 4 ? -64 : 64) / sin(slant * .pi / 180))
    }
    func start(_ i: Int) -> CGFloat { turn + CGFloat((i % 4) / 2) * 180 + (i % 2 == 0 ? 0 : slant) }
    func sweep(_ i: Int) -> CGFloat { i % 2 == 0 ? slant : 180 - slant }
    func badge(_ i: Int) -> CGPoint { mathPolar(center(i), start(i) + sweep(i) / 2, 46) }
    func hit(_ p: CGPoint) -> Int? {
        (0..<8).first { i in
            let x = p.x - center(i).x, y = p.y - center(i).y
            let angle = (atan2(y, x) * 180 / .pi - start(i) + 720).truncatingRemainder(dividingBy: 360)
            return (4...63).contains(hypot(x, y)) && angle < sweep(i)
        }
    }
}

private struct CrossingArt: View {
    let crossing: Crossings
    let target: Color
    var miss: Int?
    var numbered = false

    var body: some View {
        Canvas { ctx, size in
            let unit = min(size.width, size.height) / 320
            ctx.translateBy(x: size.width / 2, y: size.height / 2)
            ctx.scaleBy(x: unit, y: unit)
            for i in 0..<8 {
                let color: Color = i == crossing.reference ? .orange : i == crossing.answer ? target :
                    i == miss ? .red : .clear
                let sector = wedge(crossing.center(i), from: crossing.start(i),
                                   degrees: crossing.sweep(i), radius: numbered ? 60 : 40)
                ctx.fill(sector, with: .color(color))
                if numbered {
                    let p = crossing.badge(i)
                    ctx.draw(Text("\(crossing.badges[i])").font(.system(size: 19, weight: .bold)).foregroundColor(.ink), at: p)
                }
            }
            var lines = Path()
            for i in [0, 4] {
                lines.move(to: mathPolar(crossing.center(i), crossing.turn, -104))
                lines.addLine(to: mathPolar(crossing.center(i), crossing.turn, 104))
            }
            let angle = crossing.turn + crossing.slant
            lines.move(to: mathPolar(.zero, angle, -147))
            lines.addLine(to: mathPolar(.zero, angle, 147))
            ctx.stroke(lines, with: .color(.ink), lineWidth: numbered ? 3 : 7)
        }
    }
}

struct MarkAngles: View {
    @ObservedObject var s: GameSession
    @State private var rounds: [Crossings] = []
    @State private var miss: Int?
    @State private var attempt = 0

    var body: some View {
        GeometryReader { geo in
            if rounds.indices.contains(s.stage) {
                let crossing = rounds[s.stage]
                let unit = min(geo.size.width, geo.size.height) / 320
                let tint = s.solved ? Color.mint : s.hint ? Color.yellow : Color.clear
                let angleAt: (CGPoint) -> Int? = { p in
                    crossing.hit(CGPoint(x: (p.x - geo.size.width / 2) / unit, y: (p.y - geo.size.height / 2) / unit))
                }
                CrossingArt(crossing: crossing, target: tint, miss: miss, numbered: true)
                    .contentShape(Rectangle())
                    .modifier(AnswerSurface(preview: { point in
                        if let i = angleAt(point) { s.reader.preview(spokenNumber(crossing.badges[i])) }
                    }, answer: { point in
                        if let i = angleAt(point) { choose(i) }
                    }))
                    .accessibilityRepresentation {
                        ForEach(0..<8, id: \.self) { i in
                            Button("זווית \(crossing.badges[i])") { choose(i) }
                                .modifier(PreviewAction { s.reader.preview(spokenNumber(crossing.badges[i])) })
                                .disabled(i == crossing.reference)
                        }
                    }
            }
        }.environment(\.layoutDirection, .leftToRight)
            .onAppear {
                if rounds.isEmpty {
                    rounds = DealHistory.dealFresh(key: "MARK_ANGLES:\(s.level.rawValue)",
                                                   signature: { "\($0[0].relation):\($0[0].reference)" }) {
                        (0..<4).shuffled().map { Crossings(s.level, relation: $0) }
                    }
                }
                start()
            }
            .onChange(of: s.stage) { _, _ in start() }
            .task(id: attempt) {
                guard miss != nil else { return }
                do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
                miss = nil
            }
            .task(id: s.hint) {
                guard s.hint else { return }
                do { try await Task.sleep(for: .milliseconds(2200)) } catch { return }
                s.hint = false
            }
    }

    private func start() {
        miss = nil
        let i = rounds[s.stage].relation
        s.begin(total: rounds.count, question: Crossings.questions[i], source: Crossings.clues[i], hint: true)
        s.onNumber = { key in
            if let sector = rounds[s.stage].badges.firstIndex(of: key + 1) { choose(sector) }
        }
    }

    private func choose(_ i: Int) {
        let round = rounds[s.stage]
        guard !s.solved, (0..<8).contains(i), i != round.reference else { return }
        s.hint = false
        miss = i == round.answer ? nil : i
        attempt += 1
        s.answer(i == round.answer)
    }
}
