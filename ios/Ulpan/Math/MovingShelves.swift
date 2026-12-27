import SwiftUI

struct MovingShelves: View {
    @ObservedObject var s: GameSession
    @State private var lessons: [ShelfLesson] = []
    @State private var paused = false

    var body: some View {
        ZStack {
            if lessons.indices.contains(s.stage) {
                ShelfBoard(s: s, lesson: lessons[s.stage], paused: $paused).id(s.stage)
            }
        }
        .onAppear {
            if lessons.isEmpty {
                lessons = DealHistory.dealFresh(key: "SHELF:\(s.id):\(s.level.rawValue)",
                                                signature: { $0.prefix(2).map(\.prompt).joined(separator: "|") }) {
                    ShelfLesson.deal(s.id, level: s.level)
                }
            }
        }
    }
}

private struct ShelfBoard: View {
    @ObservedObject var s: GameSession
    let lesson: ShelfLesson
    @Binding var paused: Bool
    @State private var found: Set<Int> = []
    @State private var wrong: Int?
    @State private var origin = Date()
    @State private var offsets: [CGFloat] = [0, 0]
    @State private var holding = false
    @State private var wideSlots = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    private var half: Int { lesson.objects.count / 2 }
    private var columns: Int { wideSlots && half >= 5 ? 3 : 2 }

    var body: some View {
        GeometryReader { geo in
            let wide = geo.size.width > 1.15 * geo.size.height
            let layout = wide ? AnyLayout(HStackLayout(spacing: 8)) : AnyLayout(VStackLayout(spacing: 8))
            layout {
                guide(wide)
                    .frame(width: wide ? geo.size.width * 0.28 : nil, height: wide ? nil : geo.size.height * 0.26)
                VStack(spacing: 7) {
                    lane(0)
                    lane(1)
                }
                .padding(7)
                .background(Color(red: 0.82, green: 0.91, blue: 0.95), in: RoundedRectangle(cornerRadius: 22))
                .overlay(RoundedRectangle(cornerRadius: 22).stroke(Color.ink.opacity(0.52), lineWidth: 3))
            }
        }
        .onAppear {
            if reduceMotion { paused = true }
            origin = Date()
            s.begin(total: 12, question: lesson.question, source: "לחצו על החצים כדי להזיז את המדפים",
                    narration: [Reading.lookup(lesson.speech) ?? Reading(lesson.speech, "")])
            s.onNumber = { key($0) }
            s.onLetter = { key($0 + 9) }
        }
    }

    private func guide(_ wide: Bool) -> some View {
        let layout = wide ? AnyLayout(VStackLayout(spacing: 4)) : AnyLayout(HStackLayout(spacing: 4))
        return layout {
            Art("shelf_guide").frame(maxWidth: wide ? 140 : 86, maxHeight: 130)
            Button { s.say(lesson.speech) } label: {
                VStack(spacing: 3) {
                    if s.level == .baby {
                        switch lesson.correct {
                        case let .fruit(i, _):
                            PaintSplash(ink: MathLibrary.shared.colors[ShelfObject.colors[i]].ink)
                                .frame(maxWidth: 52, maxHeight: 52)
                        case let .biscuit(i, _, variant):
                            Biscuit(kind: i, rotation: 0, variant: variant).frame(maxWidth: 52, maxHeight: 52)
                        default: EmptyView()
                        }
                    }
                    Text(lesson.prompt).font(.perek(fixed: 30, .heavy))
                        .lineLimit(1).minimumScaleFactor(0.43).monospacedDigit()
                        .environment(\.layoutDirection, s.id == "SHELF_COLORS" || s.id == "SHELF_SHAPES" ? .rightToLeft : .leftToRight)
                }.foregroundStyle(Color.ink).padding(9).frame(maxWidth: .infinity)
                    .background(.white, in: RoundedRectangle(cornerRadius: 18))
                    .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color.tealGame, lineWidth: 2))
            }.buttonStyle(.plain)
            VStack(spacing: 5) {
                Text("שלב \(s.stage / 4 + 1) · \(s.stage % 4 + 1) מתוך 4")
                    .font(.perek(.caption, .bold)).lineLimit(1).minimumScaleFactor(0.65)
                Text("נמצאו \(found.count) מתוך \(lesson.targets.count)")
                    .font(.perek(.subheadline, .bold)).lineLimit(1).minimumScaleFactor(0.7)
                Button {
                    freeze(align: true)
                    paused.toggle()
                } label: {
                    Image(systemName: paused ? "play.circle.fill" : "pause.circle.fill")
                        .font(.perek(.title)).foregroundStyle(Color.tealGame)
                }.accessibilityLabel(paused ? "המשך תנועה" : "עצירה")
            }.foregroundStyle(Color.ink)
        }
    }

    private func position(_ row: Int, now: Date) -> CGFloat {
        if paused || holding || s.solved { return offsets[row] }
        let seconds = CGFloat(now.timeIntervalSince(origin))
        let sign: CGFloat = (row == 0) != lesson.flipLanes ? -1 : 1
        return offsets[row] + sign * seconds / (row == 0 ? 2.6 : 3)
    }

    private func slot(_ index: Int, now: Date) -> CGFloat {
        let value = CGFloat(index % half) + position(index / half, now: now)
        let count = CGFloat(half)
        let mod = (value + 1).truncatingRemainder(dividingBy: count)
        return (mod < 0 ? count + mod : mod) - 1
    }

    private func freeze(align: Bool) {
        let now = Date()
        offsets = [0, 1].map { i in
            let p = position(i, now: now)
            return align ? p.rounded() : p
        }
        origin = now
    }

    private func step(_ row: Int, _ amount: CGFloat) {
        freeze(align: false)
        offsets[row] = offsets[row].rounded() + amount
    }

    private func lane(_ row: Int) -> some View {
        HStack(spacing: 3) {
            arrow(row, -1)
            GeometryReader { geo in
                let span = geo.size.width / CGFloat(columns)
                TimelineView(.animation(minimumInterval: 1 / 30.0, paused: paused || holding || s.solved)) { timeline in
                    ZStack {
                        ForEach((row * half)..<((row + 1) * half), id: \.self) { i in
                            let x = slot(i, now: timeline.date)
                            let clip = max(0, -x, x - CGFloat(columns - 1))
                            if clip < 1 {
                                tile(i)
                                    .frame(width: span * 0.94, height: geo.size.height * 0.91)
                                    .opacity(1 - Double(clip)).disabled(clip > 0.08)
                                    .position(x: (x + 0.5) * span, y: geo.size.height / 2)
                            }
                        }
                    }.frame(width: geo.size.width, height: geo.size.height)
                }.clipped()
                    .onAppear { wideSlots = geo.size.width >= 510 }
                    .onChange(of: geo.size.width) { _, width in wideSlots = width >= 510 }
            }
            arrow(row, 1)
        }
        .environment(\.layoutDirection, .leftToRight)
        .background(Color.white.opacity(0.77), in: RoundedRectangle(cornerRadius: 15))
        .overlay(alignment: .bottom) { Capsule().fill(Color.tealGame.opacity(0.45)).frame(height: 5) }
    }

    private func arrow(_ row: Int, _ amount: CGFloat) -> some View {
        Button { step(row, amount) } label: {
            Image(systemName: amount < 0 ? "chevron.left" : "chevron.right")
                .font(.perek(.title3, .bold)).foregroundStyle(Color.tealGame)
                .frame(width: 30, height: 46).contentShape(Rectangle())
        }.accessibilityLabel(amount < 0 ? "הזיזו שמאלה" : "הזיזו ימינה")
    }

    private func tile(_ index: Int) -> some View {
        let item = lesson.objects[index]
        let done = found.contains(index)
        let badge = index < 9 ? String(index + 1) : ["A", "B", "C"][index - 9]
        let color = done ? Color.tealGame : wrong == index ? Color.red : Color.clear
        return Button { choose(index) } label: {
            ShelfDrawing(object: item)
                .padding(8).padding(.top, 9).frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(color.opacity(0.12), in: RoundedRectangle(cornerRadius: 10))
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(color, lineWidth: 2))
                .overlay(alignment: .topLeading) {
                    Text(done ? "✓" : badge).font(.perek(.caption, .bold)).foregroundStyle(Color.ink)
                        .padding(4).background(Color.paper, in: Circle())
                }.contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle())
        .accessibilityLabel(item.spoken)
        .accessibilityValue(done ? "נמצא" : "")
        .simultaneousGesture(DragGesture(minimumDistance: 0).onChanged { _ in
            if !holding { freeze(align: false); holding = true }
        }.onEnded { _ in origin = Date(); holding = false })
    }

    private func key(_ i: Int) {
        guard lesson.objects.indices.contains(i) else { return }
        let position = slot(i, now: Date())
        guard position >= -0.08 && position <= CGFloat(columns - 1) + 0.08 else { return }
        choose(i)
    }

    private func choose(_ i: Int) {
        if found.contains(i) || s.solved { s.say(lesson.objects[i].spoken); return }
        guard lesson.targets.contains(i) else { wrong = i; s.answer(false); return }
        wrong = nil
        found.insert(i)
        if found == lesson.targets {
            freeze(align: false)
            s.answer(true)
        } else { s.say(lesson.objects[i].spoken) }
    }
}

private struct ShelfDrawing: View {
    let object: ShelfObject

    @ViewBuilder var body: some View {
        switch object {
        case let .fruit(i, second):
            let first = i == 5 ? "food_pink" : MathLibrary.shared.colors[ShelfObject.colors[i]].image
            Art(second ? ShelfObject.fruitArt[i] : first)
        case let .biscuit(kind, angle, variant): Biscuit(kind: kind, rotation: angle, variant: variant)
        case let .food(pack, amount, variant):
            if pack == "shelf_egg" { carton(amount, variant: variant) }
            else { bunch(pack, amount) }
        }
    }

    private static let cartonOrders: [[Int]] = [
        [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11],
        [5, 4, 3, 2, 1, 0, 11, 10, 9, 8, 7, 6],
        [6, 7, 8, 9, 10, 11, 0, 1, 2, 3, 4, 5],
        [0, 6, 1, 7, 2, 8, 3, 9, 4, 10, 5, 11],
        [5, 11, 4, 10, 3, 9, 2, 8, 1, 7, 0, 6],
        [2, 3, 8, 9, 1, 4, 7, 10, 0, 5, 6, 11],
    ]

    private func carton(_ count: Int, variant: Int) -> some View {
        let filled = Set(Self.cartonOrders[abs(variant) % Self.cartonOrders.count].prefix(count))
        return GeometryReader { g in
            let unit = min(g.size.width / 6.3, g.size.height / 2.52)
            ZStack {
                RoundedRectangle(cornerRadius: unit * 0.22).fill(Color(red: 0.91, green: 0.78, blue: 0.62))
                ForEach(0..<12, id: \.self) { i in
                    ZStack {
                        Circle().fill(Color.brown).frame(width: unit * 0.88, height: unit * 0.88)
                        if filled.contains(i) { Art("shelf_egg").frame(width: unit, height: unit).offset(y: -unit * 0.08) }
                    }
                    .position(x: (CGFloat(i % 6) + 0.63) * unit, y: (CGFloat(i / 6) + 0.6) * unit)
                }
            }.frame(width: 6.26 * unit, height: 2.16 * unit)
                .position(x: g.size.width / 2, y: g.size.height / 2)
        }
    }

    private func bunch(_ pack: String, _ count: Int) -> some View {
        GeometryReader { g in
            let bananas = pack == "shelf_banana"
            let rows = count > (bananas ? 6 : 4) ? 2 : 1
            let cols = (count + rows - 1) / rows
            let pitch: CGFloat = bananas ? 0.46 : 0.95
            let h = min(g.size.height / (CGFloat(rows) * 1.09), g.size.width / (CGFloat(cols) * pitch + 0.13))
            let step = h * pitch
            ForEach(0..<rows, id: \.self) { row in
                let n = min(cols, count - row * cols)
                let y = g.size.height / 2 + (CGFloat(row) - CGFloat(rows - 1) / 2) * h * 1.09
                let center = g.size.width / 2
                Capsule().fill(bananas ? Color.brown : Color.red)
                    .frame(width: step * CGFloat(n - 1), height: h * 0.08)
                    .position(x: center, y: y - (bananas ? 0.43 : 0.34) * h)
                ForEach(0..<n, id: \.self) { i in
                    let x = center + (CGFloat(i) - CGFloat(n - 1) / 2) * step
                    Art(pack).frame(width: h, height: h)
                        .rotationEffect(.degrees(bananas ? Double(n - 1 - 2 * i) * 1.85 : 0))
                        .position(x: x, y: y)
                }
            }
        }
    }
}

private struct Biscuit: View {
    static let palettes: [(edge: Color, light: Color, dark: Color, chip: Color)] = [
        (.brown, .yellow.opacity(0.42), .orange, .brown),
        (Color(hex: "5E3824"), Color(hex: "B37A4C"), Color(hex: "7D4C2D"), Color(hex: "3D2214")),
        (Color(hex: "9D6B3B"), Color(hex: "FBE3A1"), Color(hex: "DEAE62"), Color(hex: "7A4E27")),
    ]
    let kind, rotation: Int
    var variant: Int = 0

    var body: some View {
        let palette = Self.palettes[abs(variant) % Self.palettes.count]
        Canvas { ctx, size in
            let angle = CGFloat(rotation) * .pi / 180
            let p = path.applying(CGAffineTransform(rotationAngle: angle))
            let box = p.boundingRect
            let unit = min(size.width / (box.width + 10), size.height / (box.height + 12))
            ctx.translateBy(x: size.width / 2, y: size.height / 2)
            ctx.scaleBy(x: unit, y: unit)
            ctx.translateBy(x: -box.midX, y: -box.midY)
            ctx.stroke(p, with: .color(palette.edge), style: StrokeStyle(lineWidth: 5, lineJoin: .round))
            ctx.fill(p, with: .radialGradient(Gradient(colors: [palette.light, palette.dark]),
                                              center: .zero, startRadius: 0, endRadius: 65))
            ctx.clip(to: p)
            for i in 0..<8 {
                let spot = mathPolar(.zero, CGFloat(i * 45), i % 2 == 0 ? 24 : 13)
                ctx.fill(Path(ellipseIn: CGRect(x: spot.x, y: spot.y, width: 5, height: 5)), with: .color(palette.chip))
            }
        }
    }

    private var path: Path {
        var p = Path()
        switch kind {
        case 0: p.addEllipse(in: CGRect(x: -46, y: -46, width: 92, height: 92))
        case 2: p.addRect(CGRect(x: -41, y: -41, width: 82, height: 82))
        case 4:
            p.move(to: CGPoint(x: 0, y: 45))
            p.addCurve(to: CGPoint(x: 0, y: -28), control1: CGPoint(x: -94, y: -17), control2: CGPoint(x: -28, y: -67))
            p.addCurve(to: CGPoint(x: 0, y: 45), control1: CGPoint(x: 28, y: -67), control2: CGPoint(x: 94, y: -17))
        case 5: p.addEllipse(in: CGRect(x: -61, y: -35, width: 122, height: 70))
        case 6: p.addRect(CGRect(x: -66, y: -32, width: 132, height: 64))
        case 7: p.addLines([CGPoint(x: 0, y: -48), CGPoint(x: 32, y: 0), CGPoint(x: 0, y: 48), CGPoint(x: -32, y: 0)])
        default:
            let n = kind == 1 ? 3 : kind == 3 ? 10 : kind == 8 ? 5 : 6
            p.addLines((0..<n).map { i in
                let radius: CGFloat = kind == 3 && i % 2 == 1 ? 26 : 49
                return mathPolar(.zero, CGFloat(i * 360) / CGFloat(n) - 90, radius)
            })
        }
        p.closeSubpath()
        return p
    }
}
