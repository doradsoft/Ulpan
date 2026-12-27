import SwiftUI

struct ClockTime: Hashable {
    let minutes: Int
    init(_ value: Int) { minutes = (value % 720 + 720) % 720 }
    var hour: Int { (minutes / 60 + 11) % 12 + 1 }
    var minute: Int { minutes % 60 }
    var digital: String { String(format: "%d:%02d", hour, minute) }
    var hourAngle: CGFloat { CGFloat(minutes) / 2 }
    var minuteAngle: CGFloat { CGFloat(minute) * 6 }
    var reading: Reading {
        let h = spokenNumber(hour)
        switch minute {
        case 0: return Reading("\(h.spelling) ב|די|וק", "\(h.pronunciation) be|di|jˈuk")
        case 15: return Reading("\(h.spelling) ו|ר|בע", "\(h.pronunciation) va|ʁˈe|va")
        case 30: return Reading("\(h.spelling) ו|ח|צי", "\(h.pronunciation) va|χˈe|tsi")
        case 31...59:
            let next = spokenNumber(hour % 12 + 1)
            let m = spokenNumber(60 - minute)
            let before = minute == 45 ? Reading("ר|בע", "ʁˈe|va")
                : Reading("\(m.spelling) ד|קות", "\(m.pronunciation) da|kˈot")
            let prefix = [1, 7, 11].contains(hour) ? "li" : "le"
            return Reading("\(before.spelling) ל|\(next.spelling)", "\(before.pronunciation) \(prefix)|\(next.pronunciation)")
        default:
            let m = spokenNumber(minute)
            return Reading("\(h.spelling) ו|\(m.spelling) ד|קות", "\(h.pronunciation) ve|\(m.pronunciation) da|kˈot")
        }
    }

    func shift(_ amount: Int) -> Self { Self(minutes + amount) }

    func turn(_ degrees: CGFloat, short: Bool, step: Int) -> Self {
        if short { return shift(Int((degrees / 30).rounded()) * 60) }
        return shift(Int((degrees / (6 * CGFloat(step))).rounded()) * step)
    }

    static func delta(_ a: CGFloat, _ b: CGFloat) -> CGFloat {
        (a - b + 540).truncatingRemainder(dividingBy: 360) - 180
    }

    func acceptsHand(_ short: Bool, at angle: CGFloat, radius: CGFloat) -> Bool {
        if short && radius < 0.69 && abs(Self.delta(angle, hourAngle)) <= 12 { return true }
        return Int((angle / 30).rounded()) % 12 == (short ? hour % 12 : minute / 5)
    }
}

struct ClockLesson {
    enum Mode { case read, set, hours, minutes, hands }
    let mode: Mode
    let step: Int
    let target: ClockTime
    let start: ClockTime
    var choices: [ClockTime] = []
    var pieces: [Int] = []

    var request: String {
        switch mode {
        case .read: return "מה השעה?"
        case .set: return "כוונו את השעון"
        case .hours: return "הניחו את השעות במקומן"
        case .minutes: return "הניחו את הדקות במקומן"
        case .hands: return "הניחו את המחוגים"
        }
    }

    var tip: String {
        switch mode {
        case .read:
            if step == 60 { return "בשעה עגולה המחוג הארוך מצביע על 12" }
            return step == 5 ? "בין כל שתי שנתות עבות יש חמש דקות" : "בין כל שני מספרים סמוכים יש חמש דקות"
        case .set: return step == 60 ? "הזיזו את המחוג הקצר לשעה המבוקשת" : "גררו את המחוגים או כוונו בעזרת הכפתורים"
        case .hours: return "השעה 12 למעלה, והשעות מתקדמות בכיוון השעון"
        case .minutes: return "הדקות מתחילות למעלה ומתקדמות בחמישיות"
        case .hands: return "המחוג הקצר מראה שעות והארוך מראה דקות"
        }
    }

    func showsNumeral(_ mark: Int, hint: Bool = false, placed: Set<Int> = []) -> Bool {
        switch mode {
        case .read, .set, .hands:
            return step > 5 || hint
        case .hours, .minutes:
            return !pieces.contains(mark) || placed.contains(mark) || hint
        }
    }

    func label(_ mark: Int) -> String {
        mode == .minutes ? String(format: "%02d", mark * 5) : String(mark == 0 ? 12 : mark)
    }

    static func deal(_ level: Level) -> [Self] {
        let step = [60, 60, 15, 5][level.rawValue]
        let blanks = [3, 3, 6, 12][level.rawValue]
        let hours = (0..<12).shuffled(), marks = (0..<12).shuffled()
        let quarters = [0, 15, 30, 45]
        let mins: [Int]
        switch step {
        case 60: mins = Array(repeating: 0, count: 8)
        case 15: mins = zip(quarters.shuffled(), quarters.shuffled()).flatMap { [$0.0, $0.1] }
        default:
            let nonQuarter = [5, 10, 20, 25, 35, 40, 50, 55].shuffled()
            let mixedQuarters = Int.random(in: 0...2)
            mins = (Array(nonQuarter.prefix(8 - mixedQuarters)) + Array(quarters.shuffled().prefix(mixedQuarters))).shuffled()
        }
        var spare = Array(hours.suffix(4))
        let handMinutes = step == 60 ? [0, 0] : stride(from: step, to: 60, by: step).shuffled()
        func readDistractors(_ time: ClockTime) -> [ClockTime] {
            let nearby = Bool.random() ? 60 : -60
            let changes: [Int]
            if step == 60 {
                changes = [0, nearby, [-180, -120, 120, 180].randomElement()!]
            } else {
                let patterns = [
                    [0, nearby, step, -step],
                    [0, nearby, step, 2 * step],
                    [0, nearby, -step, -2 * step],
                    [0, nearby, nearby + (Bool.random() ? step : -step), Bool.random() ? step : -step],
                    [0, 60, -60, Bool.random() ? step : -step],
                ]
                changes = patterns.randomElement()!
            }
            return changes.shuffled().map(time.shift)
        }
        var groups: [[Self]] = []
        for g in 0..<4 {
            let t0 = ClockTime(hours[2 * g] * 60 + mins[2 * g])
            let t1 = ClockTime(hours[2 * g + 1] * 60 + mins[2 * g + 1])
            let readLesson = Self(mode: .read, step: step, target: t0, start: t0, choices: readDistractors(t0))
            let startHour = (hours[2 * g + 1] + Int.random(in: 1...11)) % 12
            let startMinute = stride(from: 0, to: 60, by: step).filter { $0 != mins[2 * g + 1] }.randomElement() ?? 0
            let setLesson = Self(mode: .set, step: step, target: t1, start: ClockTime(startHour * 60 + startMinute))
            let checkpoint: Self
            if g == 0 || g == 2 {
                let pieces = g == 0 ? Array(marks.prefix(blanks)) : Array(marks.suffix(blanks))
                checkpoint = Self(mode: g == 0 || step == 60 ? .hours : .minutes, step: step,
                                  target: t1, start: t1, pieces: pieces.shuffled())
            } else {
                let minute = handMinutes[g / 2]
                let index = spare.firstIndex { (minute / 5 - $0 + 12) % 12 >= 2 }!
                let target = ClockTime(spare.remove(at: index) * 60 + minute)
                checkpoint = Self(mode: .hands, step: step, target: target, start: target, pieces: [0, 1].shuffled())
            }
            let pair = (level.rawValue >= 2 && Bool.random()) ? [setLesson, readLesson] : [readLesson, setLesson]
            groups.append(pair + [checkpoint])
        }
        if level.rawValue >= 2 { groups.shuffle() }
        return groups.flatMap { $0 }
    }
}

struct ClockGame: View {
    @ObservedObject var s: GameSession
    @State private var lessons: [ClockLesson] = []

    var body: some View {
        ZStack {
            if lessons.indices.contains(s.stage) {
                ClockBoard(s: s, lesson: lessons[s.stage]).id(s.stage)
            }
        }.onAppear {
            if lessons.isEmpty {
                lessons = DealHistory.dealFresh(key: "CLOCK:\(s.level.rawValue)",
                                                signature: { "\($0[0].mode):\($0[0].target.minutes)" }) {
                    ClockLesson.deal(s.level)
                }
            }
        }
    }
}

private struct ClockBoard: View {
    @ObservedObject var s: GameSession
    let lesson: ClockLesson
    @State private var time = ClockTime(0)
    @State private var placed: Set<Int> = []
    @State private var selected: Int?
    @GestureState private var moving: TrayDrag<Int>? = nil
    @State private var hand: Bool?
    @State private var initial = ClockTime(0)
    @State private var angle: CGFloat = 0
    @State private var rotated: CGFloat = 0

    private var hands: Bool { lesson.mode == .hands }
    private var setting: Bool { lesson.mode == .set }

    var body: some View {
        GeometryReader { g in
            let wide = g.size.width > g.size.height && g.size.width > 470
            let width = g.size.width, height = g.size.height
            let side = max(50, min(460, wide ? width * 0.54 : width, wide ? height : height * 0.61))
            let center = CGPoint(x: wide ? side / 2 : width / 2, y: wide ? height / 2 : side / 2)
            ZStack(alignment: .topLeading) {
                interactiveDial(side).position(center)
                controls(center: center, side: side)
                    .frame(width: max(1, wide ? width - side - 12 : width),
                           height: max(1, wide ? height : height - side - 8))
                    .position(x: wide ? (width + side + 12) / 2 : width / 2,
                              y: wide ? height / 2 : (height + side + 8) / 2)
                if let moving {
                    pieceLabel(moving.id).padding(10).background(.white, in: Capsule())
                        .position(moving.point).allowsHitTesting(false)
                }
            }.frame(width: width, height: height).coordinateSpace(name: "dial")
        }
        .environment(\.layoutDirection, .leftToRight)
        .onAppear {
            time = lesson.start
            let narration = setting || hands ? [lesson.target.reading] : []
            s.onEnter = nil
            s.onNumber = nil
            s.begin(total: 12, question: lesson.request, source: lesson.tip, hint: true, narration: narration)
            if setting { s.onEnter = { if !s.solved { s.answer(time == lesson.target) } } }
            if lesson.mode == .read { s.onNumber = { check($0) } }
        }
        .onRest(time, enabled: setting && !s.solved && time == lesson.target) { if !s.solved { s.answer(true) } }
    }

    private func visibleNumber(_ mark: Int) -> Bool {
        lesson.showsNumeral(mark, hint: false, placed: placed)
    }

    private func readMark(_ mark: Int) {
        if lesson.showsNumeral(mark, hint: s.hint, placed: placed) { s.reader.preview(lesson.label(mark)) }
    }

    @ViewBuilder private func interactiveDial(_ side: CGFloat) -> some View {
        let face = dial(side: side).frame(width: side, height: side).contentShape(Circle())
        if setting {
            face.gesture(dialGesture(side))
        } else {
            let center = CGPoint(x: side / 2, y: side / 2)
            face.modifier(AnswerSurface(allowSlide: true, preview: { point in
                if let hit = sector(point, center: center, side: side) { readMark(hit.mark) }
            }, answer: { point in
                place(point, center: center, side: side)
            }))
        }
    }

    private func dial(side: CGFloat) -> some View {
        let r = side / 2, c = CGPoint(x: side / 2, y: side / 2)
        return ZStack {
            Circle().fill(.white).overlay(Circle().stroke(Color.tealGame, lineWidth: 4))
            let numeralFree = lesson.step == 5 && !s.hint && (setting || lesson.mode == .read || hands)
            Canvas { ctx, _ in
                for i in 0..<60 {
                    let a = CGFloat(i * 6) - 90
                    let major = i % 5 == 0
                    let quarter = i % 15 == 0
                    let inner: CGFloat = (quarter && numeralFree) ? 0.83 : (major ? 0.88 : 0.925)
                    let width: CGFloat = (quarter && numeralFree) ? 3.5 : (major ? 2.5 : 1)
                    var tick = Path()
                    tick.addLines([mathPolar(c, a, r * inner), mathPolar(c, a, r * 0.96)])
                    ctx.stroke(tick, with: .color(major ? .ink : .brown.opacity(0.65)), lineWidth: width)
                }
            }
            let blankSlots = lesson.mode == .hours || lesson.mode == .minutes
            ForEach(0..<12, id: \.self) { i in
                let visible = visibleNumber(i)
                let shown = lesson.showsNumeral(i, hint: s.hint, placed: placed)
                let p = mathPolar(c, CGFloat(i * 30) - 90, r * 0.755)
                Text(shown ? lesson.label(i) : (blankSlots ? "·" : ""))
                    .font(.perek(fixed: r * 0.16, .bold))
                    .foregroundStyle(visible ? (lesson.mode == .minutes ? Color.orange : Color.ink) : Color.tealGame)
                    .opacity(visible || !s.hint ? 1 : 0.65)
                    .frame(width: r * 0.33, height: r * 0.33)
                    .background((blankSlots && !visible) ? Color.teal.opacity(0.14) : Color.clear, in: Circle())
                    .position(p)
                    .accessibilityLabel(shown ? lesson.label(i) : (hands ? "שנתה \(i == 0 ? 12 : i)" : "מקום פנוי"))
                    .accessibilityAddTraits(.isButton)
                    .accessibilityAction { place(p, center: c, side: side) }
                    .modifier(PreviewAction(preview: shown ? { readMark(i) } : nil))
            }
            Canvas { ctx, _ in
                func draw(_ t: ClockTime, _ short: Bool, _ hint: Bool) {
                    let angle = (short ? t.hourAngle : t.minuteAngle) - 90
                    var p = Path()
                    p.addLines([c, mathPolar(c, angle, r * (short ? 0.49 : 0.68))])
                    let color: Color = short ? .tealGame : .orange
                    ctx.stroke(p, with: .color(color.opacity(hint ? 0.45 : 1)),
                               style: StrokeStyle(lineWidth: r * (short ? 0.065 : 0.042),
                                                  lineCap: .round, dash: hint ? [5, 7] : []))
                }
                for i in 0...1 {
                    if s.hint && (setting || (hands && !placed.contains(i))) { draw(lesson.target, i == 0, true) }
                    if setting || lesson.mode == .read || (hands && placed.contains(i)) { draw(time, i == 0, false) }
                }
            }
            if s.hint && lesson.mode == .read {
                Text(time.digital).bold().padding(5).background(Color.paper, in: Capsule()).offset(y: r * 0.3)
            }
            Circle().fill(Color.ink).frame(width: r * 0.09, height: r * 0.09)
        }
    }

    private func dialGesture(_ side: CGFloat) -> some Gesture {
        let center = CGPoint(x: side / 2, y: side / 2)
        func angleAt(_ point: CGPoint) -> CGFloat {
            let deg = atan2(point.y - center.y, point.x - center.x) * 180 / .pi
            return (deg + 450).truncatingRemainder(dividingBy: 360)
        }
        return DragGesture(minimumDistance: 0).onChanged { drag in
            guard setting && !s.solved else { return }
            let a = angleAt(drag.location)
            if hand == nil {
                let h = abs(ClockTime.delta(a, time.hourAngle)), m = abs(ClockTime.delta(a, time.minuteAngle))
                let radius = hypot(drag.location.x - center.x, drag.location.y - center.y) / side
                hand = lesson.step == 60 || (abs(h - m) < 6 ? radius < 0.27 : h < m)
                initial = time
                angle = a
                rotated = 0
                s.hint = false
            }
            rotated += ClockTime.delta(a, angle)
            angle = a
            time = initial.turn(rotated, short: hand == true, step: lesson.step)
        }.onEnded { _ in hand = nil }
    }

    @ViewBuilder private func controls(center: CGPoint, side: CGFloat) -> some View {
        VStack(spacing: 6) {
            if hands || setting {
                Button { s.reader.read(lesson.target.reading) } label: {
                    Label(lesson.target.digital, systemImage: "speaker.wave.2.fill").font(.perek(.title2, .bold))
                        .foregroundStyle(Color.ink).monospacedDigit()
                }
            }
            if lesson.mode == .read {
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())]) {
                    ForEach(lesson.choices.indices, id: \.self) { i in
                        let value = lesson.choices[i]
                        Tile(value.digital, selected: s.solved && value == lesson.target,
                             preview: { s.reader.preview(value.reading) }) { check(i) }
                    }
                }
            } else if setting {
                HStack {
                    adjust("שעות", 60)
                    if lesson.step < 60 { adjust("דקות", lesson.step) }
                }
                Tile("בדיקה") { if !s.solved { s.answer(time == lesson.target) } }
            } else {
                let n = hands ? 2 : min(4, lesson.pieces.count)
                LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: n), spacing: 5) {
                    ForEach(lesson.pieces, id: \.self) { i in
                        piece(i, center: center, side: side)
                    }
                }
            }
        }
    }

    private func piece(_ i: Int, center: CGPoint, side: CGFloat) -> some View {
        let title = hands ? (i == 0 ? "המחוג הקצר" : "המחוג הארוך") : lesson.label(i)
        let select = {
            if selected != i {
                selected = i
                s.reader.preview(title)
            }
        }
        let movement = DragGesture(minimumDistance: 8, coordinateSpace: .named("dial"))
            .updating($moving) { d, drag, _ in
                if drag == nil && selected != i { s.reader.preview(title) }
                drag = (i, d.location)
            }.onEnded { d in
                place(d.location, center: center, side: side, piece: i)
            }
        return Button(action: select) {
            pieceLabel(i).frame(maxWidth: .infinity, minHeight: 34)
                .background((moving?.id ?? selected) == i ? Color.mint.opacity(0.35) : .white,
                            in: RoundedRectangle(cornerRadius: 11))
                .opacity(placed.contains(i) ? 0.2 : 1)
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(title) }))
        .disabled(placed.contains(i) || s.solved)
    }

    @ViewBuilder private func pieceLabel(_ i: Int) -> some View {
        if hands {
            VStack {
                Capsule().fill(i == 0 ? Color.tealGame : .orange).frame(width: i == 0 ? 42 : 70, height: i == 0 ? 9 : 6)
                Text(i == 0 ? "המחוג הקצר" : "המחוג הארוך").font(.perek(.caption, .bold))
            }
        } else { Text(lesson.label(i)).font(.perek(.title3, .bold)).foregroundStyle(Color.ink) }
    }

    private func adjust(_ title: String, _ step: Int) -> some View {
        HStack(spacing: 4) {
            Button("−") { time = time.shift(-step); s.hint = false }
            Text(title).font(.perek(.caption, .bold))
            Button("+") { time = time.shift(step); s.hint = false }
        }.buttonStyle(.bordered).disabled(s.solved)
    }

    private func check(_ index: Int) {
        guard lesson.choices.indices.contains(index), !s.solved else { return }
        s.hint = false
        s.answer(lesson.choices[index] == lesson.target)
    }

    private func sector(_ p: CGPoint, center: CGPoint, side: CGFloat) -> (mark: Int, angle: CGFloat, radius: CGFloat)? {
        let dx = p.x - center.x, dy = p.y - center.y
        let radius = hypot(dx, dy) * 2 / side
        guard (0.18...1.04).contains(radius) else { return nil }
        let a = (atan2(dy, dx) * 180 / .pi + 450).truncatingRemainder(dividingBy: 360)
        return (Int((a / 30).rounded()) % 12, a, radius)
    }

    private func place(_ p: CGPoint, center: CGPoint, side: CGFloat, piece: Int? = nil) {
        guard let selected = piece ?? self.selected, !placed.contains(selected), !s.solved,
              let hit = sector(p, center: center, side: side) else { return }
        let correct = hands
            ? lesson.target.acceptsHand(selected == 0, at: hit.angle, radius: hit.radius)
            : hit.mark == selected
        s.hint = false
        if correct {
            placed.insert(selected)
            self.selected = nil
            if placed.count == lesson.pieces.count { s.answer(true) }
        } else {
            self.selected = selected
            s.answer(false)
        }
    }
}
