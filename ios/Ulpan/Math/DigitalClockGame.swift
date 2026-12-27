import SwiftUI

/// The seven segments of a digit: top, right side, bottom, left side and middle. Keep in sync with Compose.
enum Segments {
    private static let digits = ["abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg", "abcdfg"].map { Set($0) }
    /// Other clocks write these without a tail, or seven with one.
    private static let variants: [Int: Set<Character>] = [6: Set("cdefg"), 9: Set("abcfg"), 7: Set("abcf")]
    static let all = Array("abcdefg")

    static func of(_ digit: Int) -> Set<Character> { digits[digit] }
    static func shows(_ lit: Set<Character>, _ digit: Int) -> Bool { lit == digits[digit] || lit == variants[digit] }
    static func flat(_ segment: Character) -> Bool { "adg".contains(segment) }

    /// Where a segment lies in a digit of width 1 and height 1.
    static func place(_ segment: Character) -> CGRect {
        switch segment {
        case "a": CGRect(x: 0.12, y: 0, width: 0.76, height: 0.12)
        case "b": CGRect(x: 0.8, y: 0.05, width: 0.2, height: 0.44)
        case "c": CGRect(x: 0.8, y: 0.51, width: 0.2, height: 0.44)
        case "d": CGRect(x: 0.12, y: 0.88, width: 0.76, height: 0.12)
        case "e": CGRect(x: 0, y: 0.51, width: 0.2, height: 0.44)
        case "f": CGRect(x: 0, y: 0.05, width: 0.2, height: 0.44)
        default: CGRect(x: 0.12, y: 0.44, width: 0.76, height: 0.12)
        }
    }

    static func draw(_ lit: Set<Character>, color: Color, marked: Set<Character> = [], dim: Double = 0.07, size: CGSize, in ctx: inout GraphicsContext) {
        for segment in all {
            let at = place(segment), thick = size.width * 0.19, cut = thick / 2
            let middle = CGPoint(x: at.midX * size.width, y: at.midY * size.height)
            var path = Path()
            if flat(segment) {
                let left = at.minX * size.width, right = at.maxX * size.width
                path.addLines([CGPoint(x: left, y: middle.y), CGPoint(x: left + cut, y: middle.y - cut), CGPoint(x: right - cut, y: middle.y - cut),
                               CGPoint(x: right, y: middle.y), CGPoint(x: right - cut, y: middle.y + cut), CGPoint(x: left + cut, y: middle.y + cut)])
            } else {
                let top = at.minY * size.height, bottom = at.maxY * size.height
                path.addLines([CGPoint(x: middle.x, y: top), CGPoint(x: middle.x + cut, y: top + cut), CGPoint(x: middle.x + cut, y: bottom - cut),
                               CGPoint(x: middle.x, y: bottom), CGPoint(x: middle.x - cut, y: bottom - cut), CGPoint(x: middle.x - cut, y: top + cut)])
            }
            path.closeSubpath()
            let ink = lit.contains(segment) ? color : marked.contains(segment) ? Color(hex: "E79D13").opacity(0.75) : Color.white.opacity(dim)
            ctx.fill(path, with: .color(ink))
        }
    }
}

/// A minute of the day. A clock of twelve hours runs through the day, from six in the morning.
struct DayTime: Hashable {
    var minutes: Int
    let full: Bool

    var hour: Int { minutes / 60 }
    var minute: Int { minutes % 60 }
    var shownHour: Int { full ? hour : (hour + 11) % 12 + 1 }
    /// The four digits. A clock of twelve hours leaves the first one dark before ten.
    var digits: [Int?] { [full || shownHour >= 10 ? shownHour / 10 : nil, shownHour % 10, minute / 10, minute % 10] }
    var text: String { String(format: full ? "%02d:%02d" : "%d:%02d", shownHour, minute) }

    func turnHour(_ by: Int) -> DayTime {
        let cycle = full ? 1440 : 720, base = full ? 0 : 360
        return DayTime(minutes: base + ((minutes - base + by * 60) % cycle + cycle) % cycle, full: full)
    }

    func turnMinute(_ by: Int) -> DayTime { DayTime(minutes: hour * 60 + ((minute + by) % 60 + 60) % 60, full: full) }

    /// Twelve-hour words, with the part of the day on a clock of 24 hours.
    var reading: Reading {
        let words = ClockTime(minutes).reading
        guard full else { return words }
        let part = switch hour {
        case 5...11: "בבוקר"
        case 12...13: "בצהריים"
        case 14...17: "אחר הצהריים"
        case 18...21: "בערב"
        default: "בלילה"
        }
        return words + (Reading.lookup(part) ?? Reading(part, ""))
    }

    /// The words after "in", as in ברבע לתשע.
    var moment: Reading { reading.after("ב", minute <= 30 && [2, 8, 12].contains((hour + 11) % 12 + 1) ? "bi" : "be") }

    private static let spoken: [String: Reading] = {
        var all = [String: Reading]()
        for minutes in stride(from: 0, to: 1440, by: 5) {
            for full in [true, false] {
                let reading = DayTime(minutes: minutes, full: full).reading
                all[reading.text] = reading
            }
        }
        return all
    }()

    /// The reading of a time that was put into words here.
    static func reading(of text: String) -> Reading? { spoken[text] }
}

/// The player turns the hours and the minutes. The clock rings by itself at the right time.
struct ClockSetting {
    let target: DayTime
    let step, kid: Int
    /// The time is given by the board of a station, with 24 hours.
    let sign: Bool
    private(set) var time: DayTime

    init(_ target: DayTime, step: Int, kid: Int, sign: Bool = false) {
        self.target = target
        self.step = step
        self.kid = kid
        self.sign = sign
        time = target.turnHour([-3, -2, 2, 3].randomElement()!).turnMinute(step == 30 ? 30 : [-4, -3, 3, 4].randomElement()! * step)
    }

    var board: DayTime {
        let later = DayTime(minutes: (target.minutes + 720) % 1440, full: true)
        return (13...23).contains(later.hour) ? later : DayTime(minutes: target.minutes, full: true)
    }

    /// Read the station sign in 24-hour time. The child still has to convert it.
    var cardReading: Reading {
        guard sign else { return target.reading }
        let hour = spokenNumber(board.hour)
        if board.minute == 0 { return hour + Reading("ב|די|וק", "be|di|jˈuk") }
        return hour + spokenNumber(board.minute).after("ו", "ve") + Reading("ד|קות", "da|kˈot")
    }

    mutating func turn(hours: Bool, _ by: Int) -> Bool {
        time = hours ? time.turnHour(by) : time.turnMinute(by * step)
        return time == target
    }

    /// Which arrow is the short way: 1, -1, or 0 when this part is right.
    func way(hours: Bool) -> Int {
        let span = hours ? (target.full ? 24 : 12) : 60 / step
        let gap = hours ? target.hour - time.hour : (target.minute - time.minute) / step
        let up = (gap % span + span) % span
        return up == 0 ? 0 : up <= span / 2 ? 1 : -1
    }
}

/// Some digits of the clock went dark. The player lights their segments until the clock shows the time on the card.
struct ClockFixing {
    let target: DayTime
    let dead: [Int]
    let kid: Int
    private(set) var lit: [Int: Set<Character>]

    init(_ target: DayTime, dead: [Int], kid: Int) {
        self.target = target
        self.dead = dead
        self.kid = kid
        lit = Dictionary(uniqueKeysWithValues: dead.map { ($0, []) })
    }

    func right(_ slot: Int) -> Bool {
        let now = lit[slot] ?? []
        guard let digit = target.digits[slot] else { return now.isEmpty }
        return Segments.shows(now, digit)
    }

    /// Lights a segment, or turns it off again. Returns true once every digit is right.
    mutating func tap(_ slot: Int, _ segment: Character) -> Bool {
        lit[slot, default: []].formSymmetricDifference([segment])
        return dead.allSatisfy(right)
    }
}

enum DigitalStep {
    static let set = "כוונו את השעון", fix = "תקנו את השעון", convert = "כוונו שעון של שתים עשרה שעות"
    case setting(ClockSetting)
    case fixing(ClockFixing)

    var signature: String {
        switch self {
        case .setting(let round): "set\(round.target.minutes)"
        case .fixing(let round): "fix\(round.target.minutes)"
        }
    }

    static func deal(level: Level) -> [DigitalStep] {
        let kids = Child.all.indices.shuffled(), hours = Array(6...17).shuffled()
        func time(_ i: Int, _ minute: Int) -> DayTime { DayTime(minutes: hours[i] * 60 + minute, full: false) }
        switch level {
        case .big:
            let late = [35, 40, 45, 50, 55].shuffled(), early = [5, 10, 20, 25].shuffled()
            return [.setting(ClockSetting(time(0, 15), step: 5, kid: kids[0])), .fixing(ClockFixing(time(1, early[0]), dead: [1, 2], kid: kids[1])),
                    .setting(ClockSetting(time(2, late[0]), step: 5, kid: kids[2])), .fixing(ClockFixing(time(3, late[1]), dead: [1, 2, 3], kid: kids[3])),
                    .setting(ClockSetting(time(4, early[1]), step: 5, kid: kids[0]))]
        case .teen:
            let minutes = Array(stride(from: 0, to: 60, by: 5)).shuffled()
            func at(_ range: ClosedRange<Int>, _ i: Int) -> DayTime { DayTime(minutes: Int.random(in: range) * 60 + minutes[i], full: true) }
            // From one o'clock to half past eleven, as a clock of twelve hours tells it.
            let sign = at(13...23, 2).minutes
            return [.setting(ClockSetting(at(14...17, 0), step: 5, kid: kids[0])), .fixing(ClockFixing(at(18...23, 1), dead: [0, 1, 2], kid: kids[1])),
                    .setting(ClockSetting(DayTime(minutes: 360 + (sign - 360) % 720, full: false), step: 5, kid: kids[2], sign: true)),
                    .setting(ClockSetting(at(0...0, 3), step: 5, kid: kids[3])), .fixing(ClockFixing(at(19...23, 4), dead: [0, 1, 2, 3], kid: kids[0]))]
        default:
            return [.setting(ClockSetting(time(0, 0), step: 30, kid: kids[0])), .fixing(ClockFixing(time(1, 0), dead: [1], kid: kids[1])),
                    .setting(ClockSetting(time(2, 30), step: 30, kid: kids[2])), .fixing(ClockFixing(time(3, 30), dead: [1], kid: kids[3])),
                    .fixing(ClockFixing(time(4, [0, 30].randomElement()!), dead: [1, 2], kid: kids[0]))]
        }
    }
}

struct DigitalClockGame: View {
    @ObservedObject var s: GameSession
    @State private var steps = [DigitalStep]()

    var body: some View {
        ZStack {
            if steps.indices.contains(s.stage) {
                switch steps[s.stage] {
                case .setting(let round): SettingBoard(s: s, round: round, total: steps.count).id(s.stage)
                case .fixing(let round): FixingBoard(s: s, round: round, total: steps.count).id(s.stage)
                }
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        // The digits of a clock run from left to right.
        .environment(\.layoutDirection, .leftToRight)
        .onAppear {
            if steps.isEmpty {
                steps = DealHistory.dealRounds(key: "DIGITAL_CLOCK:\(s.level.rawValue)", signature: \.signature) {
                    DigitalStep.deal(level: s.level)
                }
            }
        }
    }
}

/// The bedroom: a card with the time, a window that shows the hour, a boy who sleeps until the clock is right, and the clock.
private struct Bedroom<Clock: View>: View {
    @ObservedObject var s: GameSession
    let minutes, kid: Int
    let card: String
    let reading: Reading
    let sign: Bool
    @ViewBuilder let clock: (CGFloat) -> Clock
    @State private var ring: CGFloat = 0

    var body: some View {
        GeometryReader { area in
            if area.size.width > 560 {
                let left = (area.size.width - 12) * 0.58
                HStack(spacing: 12) {
                    clock(min(left, 520)).modifier(Ring(amount: ring)).frame(width: left)
                    VStack(spacing: 8) {
                        label
                        window
                    }
                }
                .frame(width: area.size.width, height: area.size.height)
            } else {
                VStack(spacing: 8) {
                    label
                    window
                    clock(area.size.width).modifier(Ring(amount: ring))
                }
                .frame(width: area.size.width, height: area.size.height)
            }
        }
        .padding(.vertical, 4)
        .onChange(of: s.solved) {
            if s.solved { withAnimation(.linear(duration: 1.4)) { ring = 1 } }
        }
    }

    private var label: some View {
        let shape = RoundedRectangle(cornerRadius: 20)
        return Button { s.reader.preview(reading) } label: {
            Text(card).font(.perek(sign ? 34 : 25, .bold))
                .foregroundStyle(sign ? Color(hex: "FFD98A") : Color.ink).multilineTextAlignment(.center)
                .padding(.horizontal, 18).padding(.vertical, 8)
                .background(Color(hex: sign ? "24324A" : "FFF7DC"), in: shape)
                .overlay(shape.stroke(Color(hex: sign ? "7D8DA8" : "E7B84E"), lineWidth: 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(reading) })).accessibilityIdentifier("time-card")
    }

    private var window: some View {
        GeometryReader { area in
            let r = min(area.size.height * 0.3, area.size.width * 0.14)
            let at = CGPoint(x: area.size.width * 0.76, y: area.size.height - r * 0.95)
            ZStack {
                Canvas { ctx, size in Sky.draw(CGFloat(minutes), size, in: &ctx) }
                Color(hex: "F1E3CE").frame(width: 8)
                // He sleeps with his head on a pillow, and wakes up when the clock rings.
                RoundedRectangle(cornerRadius: r * 0.5).fill(.white).frame(width: r * 3.5, height: r * 1.8).position(x: at.x, y: at.y + r * 0.45)
                Boy(kid: kid, pose: face, r: r).frame(width: r * 4, height: r * 6).position(at)
                RoundedRectangle(cornerRadius: r * 0.3).fill(Color(hex: "6C8FD8")).frame(width: r * 3.8, height: r * 2)
                    .position(x: at.x, y: at.y + r * (s.solved ? 2.4 : 1.78))
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 18)).padding(10)
        .background(Color(hex: "F1E3CE"), in: RoundedRectangle(cornerRadius: 26))
        .accessibilityHidden(true)
    }

    private var face: Pose {
        if s.solved { return Emotion.happy.face.pose }
        var pose = Emotion.calm.face.pose
        pose.open = 0.05
        pose.bend = 0
        pose.curve = 0.2
        return pose
    }
}

enum Sky {
    /// The sky of this minute, with the sun on its way over the hills or the moon.
    static func draw(_ minutes: CGFloat, _ size: CGSize, in ctx: inout GraphicsContext) {
        let hour = minutes / 60, small = min(size.width, size.height)
        let day: CGFloat = hour < 4.5 || hour >= 20 ? 0 : hour < 7 ? (hour - 4.5) / 2.5 : hour < 17 ? 1 : (20 - hour) / 3
        let all = Path(CGRect(origin: .zero, size: size))
        // The sky passes through orange between night and day.
        ctx.fill(all, with: .color(Color(hex: day < 0.5 ? "1E2750" : "F9B27C")))
        ctx.fill(all, with: .color(Color(hex: day < 0.5 ? "F9B27C" : "A9DEF7").opacity(Double(day < 0.5 ? day * 2 : day * 2 - 1))))
        func ball(_ at: CGPoint, _ radius: CGFloat, _ color: Color) {
            ctx.fill(Path(ellipseIn: CGRect(x: at.x - radius, y: at.y - radius, width: radius * 2, height: radius * 2)), with: .color(color))
        }
        // The stars wait until the sun is down.
        for i in 0..<12 {
            ball(CGPoint(x: size.width * (CGFloat(i) * 0.377 + 0.06).truncatingRemainder(dividingBy: 1),
                         y: size.height * (CGFloat(i) * 0.213 + 0.05).truncatingRemainder(dividingBy: 0.55)),
                 small * (0.006 + 0.003 * CGFloat(i % 3)), .white.opacity(Double(max(0, 1 - day * 3)) * 0.9))
        }
        func along(_ way: CGFloat) -> CGPoint {
            CGPoint(x: size.width * (0.5 + 0.42 * cos(.pi * way)), y: size.height * (0.86 - 0.66 * sin(.pi * way)))
        }
        if hour >= 5 && hour <= 19 { ball(along((hour - 5) / 14), small * 0.1, Color(hex: "FFD95C")) }
        if hour >= 19 || hour < 5 { ball(along((hour < 5 ? hour + 5 : hour - 19) / 10), small * 0.075, Color(hex: "F4F1DC")) }
        func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: size.width * x, y: size.height * y) }
        var hills = Path()
        hills.move(to: p(0, 0.86))
        hills.addQuadCurve(to: p(0.52, 0.84), control: p(0.25, 0.62))
        hills.addQuadCurve(to: p(1, 0.82), control: p(0.78, 0.66))
        hills.addLine(to: p(1, 1))
        hills.addLine(to: p(0, 1))
        hills.closeSubpath()
        ctx.fill(hills, with: .color(Color(hex: "2F4B3C")))
        ctx.fill(hills, with: .color(Color(hex: "8FC96B").opacity(Double(day))))
    }
}

private struct Ring: ViewModifier, Animatable {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func body(content: Content) -> some View { content.rotationEffect(.degrees(sin(amount * 60) * 2.2 * (1 - amount))) }
}

/// The case of the clock, `side` wide. `digit` draws one of its four places.
private struct ClockCase<Digit: View>: View {
    let side: CGFloat
    let state: String
    @ViewBuilder let digit: (Int) -> Digit
    @State private var dim = false

    var body: some View {
        HStack(spacing: 0) {
            ForEach(0..<4, id: \.self) { slot in
                if slot == 2 {
                    VStack(spacing: side * 0.07) {
                        ForEach(0..<2, id: \.self) { _ in Circle().fill(.white).frame(width: side * 0.024, height: side * 0.024) }
                    }
                    .opacity(dim ? 0.25 : 1).animation(.easeInOut(duration: 0.9).repeatForever(), value: dim).frame(width: side * 0.07)
                }
                digit(slot).frame(width: side * 0.165, height: side * 0.29).padding(.horizontal, side * 0.018)
            }
        }
        .frame(width: side * 0.944, height: side * 0.364)
        .background(Color(hex: "12161F"), in: RoundedRectangle(cornerRadius: side * 0.05))
        .frame(width: side, height: side * 0.42)
        .background(Color(hex: "3E4756"), in: RoundedRectangle(cornerRadius: side * 0.07))
        .accessibilityElement(children: .contain).accessibilityValue(state).accessibilityIdentifier("digital-clock")
        .onAppear { dim = true }
    }
}

/// An arrow that adds hours or minutes, or takes them away.
struct TimeArrow: View {
    let hours: Bool
    let way: Int
    let lit: Bool
    let press: () -> Void

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 18)
        Button(action: press) {
            Image(systemName: way > 0 ? "arrowtriangle.up.fill" : "arrowtriangle.down.fill").font(.system(size: 24))
                .foregroundStyle(Color(hex: hours ? "B06E0A" : "1C7787")).frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color(hex: lit ? "FFE4A1" : hours ? "FFE9C7" : "D3F3F8"), in: shape)
                .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : hours ? "D28A1C" : "2B98AA"), lineWidth: lit ? 4 : 2))
        }
        .buttonStyle(.plain)
        .accessibilityLabel((way > 0 ? "הוספת " : "הפחתת ") + (hours ? "שעות" : "דקות"))
        .accessibilityIdentifier("\(hours ? "hour" : "minute")-\(way > 0 ? "up" : "down")")
    }
}

private struct SettingBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ClockSetting
    let total: Int
    @State private var moved = 0

    var body: some View {
        let shown = s.solved ? round.target : round.time, words = round.cardReading
        Bedroom(s: s, minutes: round.sign ? round.board.minutes : shown.minutes, kid: round.kid, card: round.sign ? round.board.text : words.text,
                reading: words, sign: round.sign) { side in
            VStack(spacing: 6) {
                if !s.solved { keys(side, 1) }
                ClockCase(side: side, state: shown.text) { slot in
                    let lit = shown.digits[slot].map(Segments.of) ?? []
                    Canvas { ctx, size in Segments.draw(lit, color: Color(hex: slot < 2 ? "FFB84D" : "6FE3F2"), size: size, in: &ctx) }
                        .contentShape(Rectangle())
                        // Every stretch of a drag turns by one.
                        .gesture(DragGesture(minimumDistance: 8).onChanged { value in
                            let now = Int((-value.translation.height / 26).rounded(.towardZero))
                            if now != moved {
                                move(slot < 2, now > moved ? 1 : -1)
                                moved = now
                            }
                        }.onEnded { _ in moved = 0 })
                        .accessibilityHidden(true)
                }
                if !s.solved { keys(side, -1) }
            }
        }
        .onAppear {
            let source = round.sign ? "אחרי הצהריים מחסירים 12 מהשעה"
                : round.target.full ? "בשעון של 24 שעות ממשיכים לספור אחרי 12" : "השעות משמאל והדקות מימין"
            s.begin(total: total, question: round.sign ? DigitalStep.convert : DigitalStep.set, source: source, hint: true,
                    narration: [words])
        }
    }

    private func move(_ hours: Bool, _ by: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        if round.turn(hours: hours, by) { s.answer(true, completionName: round.target.reading.text) }
    }

    /// The arrows above or below the hours and the minutes.
    private func keys(_ side: CGFloat, _ way: Int) -> some View {
        HStack(spacing: side * 0.09) {
            ForEach([true, false], id: \.self) { hours in
                let lit = s.hint && round.way(hours: hours) == way
                TimeArrow(hours: hours, way: way, lit: lit) { move(hours, way) }.frame(width: side * 0.36, height: 54)
            }
        }
    }
}

private struct FixingBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ClockFixing
    let total: Int

    var body: some View {
        let words = round.target.reading
        Bedroom(s: s, minutes: round.target.minutes, kid: round.kid, card: words.text, reading: words, sign: false) { side in
            ClockCase(side: side, state: s.solved ? round.target.text : "תקוע") { slot in
                let color = Color(hex: slot < 2 ? "FFB84D" : "6FE3F2"), real = round.target.digits[slot].map(Segments.of) ?? []
                if s.solved || !round.dead.contains(slot) {
                    Canvas { ctx, size in Segments.draw(real, color: color, size: size, in: &ctx) }
                } else {
                    broken(slot, real: real, color: color)
                }
            }
        }
        .onAppear {
            s.begin(total: total, question: DigitalStep.fix, source: "הקישו על הפסים הכבויים כדי להדליק אותם", hint: true, narration: [words])
        }
    }

    private func broken(_ slot: Int, real: Set<Character>, color: Color) -> some View {
        let now = round.lit[slot] ?? []
        let help = s.hint && slot == round.dead.first { !round.right($0) }
        return GeometryReader { area in
            ZStack(alignment: .topLeading) {
                Canvas { ctx, size in Segments.draw(now, color: color, marked: help ? real.subtracting(now) : [], dim: 0.26, size: size, in: &ctx) }
                ForEach(Segments.all, id: \.self) { segment in
                    // The touch area is wider than the segment.
                    let at = Segments.place(segment).insetBy(dx: 0, dy: Segments.flat(segment) ? -0.07 : 0)
                    Button { tap(slot, segment) } label: {
                        Color.clear.contentShape(Rectangle()).frame(width: at.width * area.size.width, height: at.height * area.size.height)
                    }
                    .buttonStyle(.plain)
                    .position(x: at.midX * area.size.width, y: at.midY * area.size.height)
                    .accessibilityLabel("פס").accessibilityValue(now.contains(segment) ? "דולק" : "כבוי")
                    .accessibilityIdentifier("segment-\(slot)-\(segment)")
                }
            }
        }
    }

    private func tap(_ slot: Int, _ segment: Character) {
        guard !s.solved else { return }
        s.dismissHint()
        if round.tap(slot, segment) { s.answer(true, completionName: round.target.reading.text) }
    }
}
