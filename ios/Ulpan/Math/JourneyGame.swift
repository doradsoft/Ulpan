import SwiftUI

/// A journey through time has a start, a length and an end, and the player finds the missing one. Keep in sync with Compose.
enum Missing: Int {
    case end, start, length

    var question: String { ["מתי מסיימים?", "מתי מתחילים?", "כמה זמן זה לוקח?"][rawValue] }
    var source: String {
        ["גררו את התמונה על קו הזמן אל שעת הסיום", "גררו את התמונה אחורה על קו הזמן אל שעת ההתחלה", "כוונו את הטיימר לזמן שעובר משעת ההתחלה עד שעת הסיום"][rawValue]
    }
}

struct Story {
    let id, start: String
    let lengths: [String]
    let end, picture: String

    static let train = Story(id: "train", start: "הרכבת יוצאת:", lengths: ["הנסיעה:"], end: "הרכבת מגיעה:", picture: "train")
    static let bread = Story(id: "bread", start: "הלחם נכנס לתנור:", lengths: ["האפייה:"], end: "הלחם מוכן:", picture: "bread")
    static let ride = Story(id: "ride", start: "יוצאים לרכוב:", lengths: ["הרכיבה:"], end: "חוזרים הביתה:", picture: "bicycle")
    static let match = Story(id: "match", start: "המשחק מתחיל:", lengths: ["המשחק נמשך:"], end: "המשחק נגמר:", picture: "ball")
    static let book = Story(id: "book", start: "מתחילים לקרוא:", lengths: ["הקריאה:"], end: "מסיימים לקרוא:", picture: "book")
    static let candles = Story(id: "candles", start: "מתחילים להתכונן:", lengths: ["ההכנות:"], end: "מדליקים נרות:", picture: "candle")
    static let wait = Story(id: "wait", start: "מגיעים לתחנה:", lengths: ["מחכים:"], end: "הרכבת יוצאת:", picture: "train")
    static let errand = Story(id: "errand", start: "יוצאים מהבית:", lengths: ["הנסיעה:", "בחנות:"], end: "מסיימים:", picture: "car")
    static let daily = [train, bread, ride, match, book]
    static let every = daily + [candles, wait, errand]
}

/// A length of time in words.
enum TimeLength {
    static let words = [15: "רבע שעה", 30: "חצי שעה", 45: "שלושת רבעי שעה", 60: "שעה", 75: "שעה ורבע", 90: "שעה וחצי",
                        120: "שעתיים", 150: "שעתיים וחצי", 180: "שלוש שעות"]
    /// The colors of the time that passes. A story with two lengths uses both.
    static let colors = [Color(hex: "F2B33D"), Color(hex: "63B7A4")]

    static func reading(_ minutes: Int) -> Reading {
        if let text = words[minutes], let reading = Reading.lookup(text) { return reading }
        let n = spokenNumber(minutes % 60)
        if minutes < 60 { return Reading("\(n.spelling) ד|קות", "\(n.pronunciation) da|kˈot") }
        if minutes < 120 { return Reading("ש|עה ו|\(n.spelling) ד|קות", "ʃa|ʔˈa ve|\(n.pronunciation) da|kˈot") }
        return Reading("ש|ע|תיים ו|\(n.spelling) ד|קות", "ʃe|ʔa|tˈajim ve|\(n.pronunciation) da|kˈot")
    }

    private static let spoken: [String: Reading] = Dictionary(stride(from: 5, through: 175, by: 5).map { minutes in
        let reading = reading(minutes)
        return (reading.text, reading)
    }, uniquingKeysWith: { first, _ in first })

    /// The reading of a length that was put into words here.
    static func reading(of text: String) -> Reading? { spoken[text] }
}

struct Journey {
    let missing: Missing
    let story: Story
    let start: Int
    let lengths: [Int]
    let step: Int
    let full: Bool
    /// The stretch of time on the board, in whole hours.
    let from, to: Int
    /// Where the picture stands on the line of time, in minutes.
    private(set) var at: Int
    /// The length on the timer, in minutes.
    private(set) var timer = 0

    /// Trains of the older players leave from a real station, with its sign.
    static let signs = ["wait": "רכבת לחיפה", "train": "רכבת לאשדוד"]
    private static let timerHours = 4

    init(_ missing: Missing, _ story: Story, _ start: Int, _ lengths: [Int], step: Int, full: Bool = false, lead: Int = 0) {
        self.missing = missing
        self.story = story
        self.start = start
        self.lengths = lengths
        self.step = step
        self.full = full
        let end = start + lengths.reduce(0, +)
        from = ((start - 1) / 60 - lead) * 60
        to = max(end / 60 + 1, from / 60 + 2) * 60
        at = missing == .start ? end : start
    }

    var total: Int { lengths.reduce(0, +) }
    var end: Int { start + total }
    var anchor: Int { missing == .start ? end : start }
    var goal: Int { missing == .start ? start : end }
    var sign: String? { full ? Self.signs[story.id] : nil }
    func clock(_ minutes: Int) -> DayTime { DayTime(minutes: (minutes % 1440 + 1440) % 1440, full: full) }
    var answer: Reading { missing == .length ? TimeLength.reading(total) : clock(goal).reading }

    /// The clocks and the pictures tell the rest, and a tap on a line reads it.
    var narration: [Reading] { missing == .length ? [] : lengths.map(TimeLength.reading) }

    struct Line {
        let label: Reading
        /// Nil for the missing thing.
        let value: Reading?
        let shown: String
        var reading: Reading { value.map { label + $0 } ?? label }
    }

    var lines: [Line] {
        func label(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }
        func moment(_ text: String, _ minutes: Int, _ open: Bool) -> Line {
            Line(label: label(text), value: open ? nil : clock(minutes).reading, shown: clock(minutes).text)
        }
        let middle = zip(story.lengths, lengths).map { text, length in
            Line(label: label(text), value: missing == .length ? nil : TimeLength.reading(length), shown: TimeLength.reading(length).text)
        }
        return [moment(story.start, start, missing == .start)] + middle + [moment(story.end, end, missing == .end)]
    }

    /// The picture is held over a time, which is rounded to a mark of the line.
    mutating func hold(_ minutes: CGFloat) {
        at = min(max(Int((minutes / CGFloat(step)).rounded()) * step, from), to)
    }

    /// The picture was let go. Leaving it where it began is not an answer.
    func drop() -> Bool? { at == anchor ? nil : at == goal }

    /// Turns the hours or the minutes of the timer. It is done by itself at the right length.
    mutating func turn(hours: Bool, _ by: Int) -> Bool? {
        let wide = Self.timerHours
        timer = hours ? ((timer / 60 + by) % wide + wide) % wide * 60 + timer % 60 : timer / 60 * 60 + ((timer % 60 + by * step) % 60 + 60) % 60
        return timer == total ? true : nil
    }

    /// Which arrow is the short way: 1, -1, or 0 when this part is right.
    func way(hours: Bool) -> Int {
        let span = hours ? Self.timerHours : 60 / step
        let gap = hours ? total / 60 - timer / 60 : (total % 60 - timer % 60) / step
        let up = (gap % span + span) % span
        return up == 0 ? 0 : up <= span / 2 ? 1 : -1
    }

    static func deal(level: Level) -> [Journey] {
        let stories = Story.daily.shuffled()
        func hour(_ range: ClosedRange<Int>) -> Int { Int.random(in: range) * 60 }
        func five(_ from: Int, _ to: Int) -> Int { Int.random(in: from / 5...to / 5) * 5 }
        func one(_ missing: Missing, _ story: Story, _ start: Int, _ lengths: [Int], _ step: Int) -> Journey {
            Journey(missing, story, start, lengths, step: step, full: step == 5, lead: step == 5 ? 0 : Int.random(in: 0...1))
        }
        switch level {
        case .big:
            let candles = hour(16...18) + [15, 30, 45].randomElement()!, getReady = [45, 75, 90].randomElement()!
            return [one(.end, stories[0], hour(8...11) + 45, [30], 15), one(.length, stories[1], hour(14...16) + 15, [[45, 75].randomElement()!], 15),
                    one(.start, .candles, candles - getReady, [getReady], 15),
                    one(.length, stories[2], hour(9...11) + 45, [[30, 90].randomElement()!], 15),
                    one(.end, stories[3], hour(14...16) + 30, [[45, 75].randomElement()!], 15)]
        case .teen:
            return [one(.length, .wait, hour(14...18) + five(40, 55), [five(20, 35)], 5),
                    one(.end, .train, 23 * 60 + five(35, 50), [five(30, 50)], 5),
                    one(.start, .candles, hour(16...17) + five(5, 25), [five(35, 55)], 5),
                    one(.end, .errand, hour(14...17) + five(5, 25), [five(15, 25), five(30, 40)], 5),
                    one(.length, stories.last { $0.id != "train" }!, hour(12...16) + five(25, 50), [five(65, 85)], 5)]
        default:
            let lengths = [30, 90, 120].shuffled()
            return [one(.end, stories[0], hour(8...11), [60], 30), one(.length, stories[1], hour(14...16), [lengths[0]], 30),
                    one(.end, stories[2], hour(8...10) + 30, [lengths[1]], 30), one(.length, stories[3], hour(14...15) + 30, [lengths[2]], 30),
                    one(.end, stories[4], hour(15...16), [30], 30)]
        }
    }
}

struct JourneyGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [Journey]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                JourneyBoard(s: s, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "DIGITAL_DURATION:\(s.level.rawValue)",
                                               signature: { $0.map { "\($0.story.id)\($0.start):\($0.total)" }.joined(separator: ";") }) {
                    Journey.deal(level: s.level)
                }
            }
        }
    }
}

private struct JourneyBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Journey
    let total: Int
    @State private var shake: CGFloat = 0
    @State private var moved = 0

    private var now: Int { s.solved ? round.goal : round.at }
    private var timed: Bool { round.missing == .length && !s.solved }

    var body: some View {
        GeometryReader { area in
            // A wide screen has too little height for the story, the road and the timer.
            if round.missing == .length && area.size.width > 560 {
                HStack(spacing: 14) {
                    VStack(spacing: 14) {
                        StoryCard(s: s, round: round)
                        if timed { timer }
                    }
                    .frame(width: area.size.width * 0.44)
                    road
                }
                .frame(width: area.size.width, height: area.size.height)
            } else {
                VStack(spacing: 8) {
                    StoryCard(s: s, round: round)
                    road
                    if timed { timer }
                }
                .frame(width: area.size.width, height: area.size.height)
            }
        }
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: round.missing.question, source: round.missing.source, hint: true,
                    narration: round.narration)
        }
    }

    private var road: some View {
        GeometryReader { area in
            // The picture waits for the timer, and then travels the whole way.
            Road(round: round, place: CGFloat(now), solved: s.solved, hint: s.hint, shake: shake)
                .animation(.easeInOut(duration: round.missing == .length ? 1.2 : 0.09), value: now)
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 0).onChanged { value in
                    guard !s.solved, round.missing != .length else { return }
                    s.dismissHint()
                    round.hold(Road.time(at: value.location.x, width: area.size.width, round))
                }.onEnded { _ in
                    if !s.solved && round.missing != .length { act(round.drop()) }
                })
        }
        .clipShape(RoundedRectangle(cornerRadius: 26))
        // Digital clocks and the line of time run from left to right.
        .environment(\.layoutDirection, .leftToRight)
        .accessibilityElement(children: .contain).accessibilityValue(round.clock(now).text).accessibilityIdentifier("road")
        // A screen reader moves the picture by one mark, and an answer is given at the right time only.
        .accessibilityAdjustableAction { way in
            guard !s.solved, round.missing != .length else { return }
            round.hold(CGFloat(round.at + (way == .increment ? round.step : -round.step)))
            if round.at == round.goal { act(true) }
        }
    }

    private func act(_ result: Bool?) {
        guard !s.solved, let result else { return }
        if !result {
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
        }
        s.answer(result, completionName: round.answer.text)
    }

    private func turn(_ hours: Bool, _ by: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        act(round.turn(hours: hours, by))
    }

    /// A kitchen timer for the length, with arrows above and below its hours and its minutes.
    private var timer: some View {
        VStack(spacing: 4) {
            arrows(1)
            HStack(spacing: 0) {
                ForEach([true, false], id: \.self) { hours in
                    let shown = hours ? [round.timer / 60] : [round.timer % 60 / 10, round.timer % 60 % 10]
                    VStack(spacing: 2) {
                        HStack(spacing: 6) {
                            ForEach(shown.indices, id: \.self) { i in
                                Canvas { ctx, size in
                                    Segments.draw(Segments.of(shown[i]), color: Color(hex: hours ? "FFB84D" : "6FE3F2"), size: size, in: &ctx)
                                }
                                .frame(width: 24, height: 40)
                            }
                        }
                        Text(hours ? "שעות" : "דקות").font(.custom("Assistant-ExtraLight", size: 15).weight(.bold)).foregroundStyle(.white)
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity).contentShape(Rectangle())
                    // Every stretch of a drag turns by one.
                    .gesture(DragGesture(minimumDistance: 8).onChanged { value in
                        let now = Int((-value.translation.height / 26).rounded(.towardZero))
                        if now != moved {
                            turn(hours, now > moved ? 1 : -1)
                            moved = now
                        }
                    }.onEnded { _ in moved = 0 })
                }
            }
            .frame(height: 70).background(Color(hex: "12161F"), in: RoundedRectangle(cornerRadius: 13))
            .padding(6).background(Color(hex: "3E4756"), in: RoundedRectangle(cornerRadius: 18))
            .accessibilityElement().accessibilityLabel("טיימר").accessibilityValue(String(format: "%d:%02d", round.timer / 60, round.timer % 60))
            .accessibilityIdentifier("timer")
            arrows(-1)
        }
        .frame(width: 300)
        .environment(\.layoutDirection, .leftToRight)
    }

    private func arrows(_ way: Int) -> some View {
        HStack(spacing: 8) {
            ForEach([true, false], id: \.self) { hours in
                TimeArrow(hours: hours, way: way, lit: s.hint && round.way(hours: hours) == way) { turn(hours, way) }.frame(height: 44)
            }
        }
    }
}

/// The story in order, with a question mark for the missing line. A tap or a hold reads a line. With `words` no digits show.
struct StoryCard: View {
    @ObservedObject var s: GameSession
    let round: Journey
    var words = false

    var body: some View {
        let lines = round.lines, shape = RoundedRectangle(cornerRadius: round.sign == nil ? 18 : 8)
        return VStack(spacing: 2) {
            // The sign of a station: the train on a colored strip, and the times in lights.
            if let sign = round.sign, let reading = Reading.lookup(sign) {
                Button { s.reader.preview(reading) } label: {
                    Text(sign).font(.custom("Assistant-ExtraLight", size: 21).weight(.heavy)).foregroundStyle(.white).frame(maxWidth: .infinity)
                        .background(Color(hex: "2F62B0"), in: RoundedRectangle(cornerRadius: 4))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(reading) })).accessibilityIdentifier("sign")
            }
            ForEach(lines.indices, id: \.self) { i in
                let line = lines[i], open = line.value == nil
                Button { s.reader.preview(line.reading) } label: {
                    HStack {
                        Text(line.label.text)
                        Spacer()
                        Text(open && !s.solved ? "?" : words ? (line.value ?? round.answer).text : line.shown)
                    }
                    .font(.custom("Assistant-ExtraLight", size: words ? 19 : 21).weight(open ? .heavy : .bold)).lineLimit(1).minimumScaleFactor(0.7)
                    .foregroundStyle(round.sign != nil ? Color(hex: open ? "FFFFFF" : "FFC24A") : open ? Color(hex: "B53A24") : Color.ink)
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(line.reading) })).accessibilityIdentifier("line-\(i)")
            }
        }
        .padding(.horizontal, 14).padding(.vertical, 6).frame(maxWidth: 460)
        .background(round.sign == nil ? Color.paper : Color(hex: "16233A"), in: shape)
        .overlay(shape.stroke(Color(hex: round.sign == nil ? "E79D13" : "7D8DA8"), lineWidth: round.sign == nil ? 2 : 4))
    }
}

/// The line of time as a road. `place` moves smoothly, and the sky and the clock go with it.
private struct Road: View, Animatable {
    let round: Journey
    var place: CGFloat
    let solved, hint: Bool
    var shake: CGFloat

    private static let margin: CGFloat = 34

    var animatableData: AnimatablePair<CGFloat, CGFloat> {
        get { AnimatablePair(place, shake) }
        set {
            place = newValue.first
            shake = newValue.second
        }
    }

    static func time(at x: CGFloat, width: CGFloat, _ round: Journey) -> CGFloat {
        CGFloat(round.from) + (x - margin) / (width - margin * 2) * CGFloat(round.to - round.from)
    }

    var body: some View {
        GeometryReader { area in
            let size = area.size, y = size.height * 0.72
            let side = min(size.height * 0.3, 96), wide = min(size.width * 0.29, 132)
            let known = round.missing == .length ? round.end : round.anchor
            let moving = round.missing == .length || abs(place - CGFloat(round.anchor)) > 0.5
            ZStack(alignment: .topLeading) {
                Canvas { ctx, size in draw(size, y, in: &ctx) }
                ForEach(Array(stride(from: round.from, through: round.to, by: 60)), id: \.self) { minutes in
                    Text(round.clock(minutes).text).font(.custom("Assistant-ExtraLight", size: 16).weight(.heavy)).foregroundStyle(.white)
                        .position(x: x(CGFloat(minutes), size.width), y: y + 43)
                }
                SmallClock(time: round.clock(known), width: wide)
                    .position(x: inside(x(CGFloat(known), size.width), wide, size.width), y: y - side - wide * 0.7)
                if moving {
                    SmallClock(time: round.clock(Int(place.rounded())), width: wide)
                        .position(x: inside(x(place, size.width), wide, size.width), y: y - side - wide * 0.22)
                }
                if let image = Art.load("object_\(round.story.picture)") {
                    // The pictures of the trips look to the left, so they turn to where the time goes.
                    Image(uiImage: image).resizable().scaledToFit()
                        .scaleEffect(x: ["train", "bicycle", "car"].contains(round.story.picture) ? -1 : 1)
                        .frame(width: side, height: side, alignment: .bottom)
                        .modifier(Shake(amount: shake))
                        .position(x: inside(x(place, size.width), side, size.width), y: y - side / 2).allowsHitTesting(false)
                }
            }
        }
    }

    private func x(_ minutes: CGFloat, _ width: CGFloat) -> CGFloat {
        Self.margin + (width - Self.margin * 2) * (minutes - CGFloat(round.from)) / CGFloat(round.to - round.from)
    }

    private func inside(_ center: CGFloat, _ width: CGFloat, _ whole: CGFloat) -> CGFloat {
        min(max(center, width / 2 + 4), whole - width / 2 - 4)
    }

    private func draw(_ size: CGSize, _ y: CGFloat, in ctx: inout GraphicsContext) {
        let day = (place.truncatingRemainder(dividingBy: 1440) + 1440).truncatingRemainder(dividingBy: 1440)
        Sky.draw(day, size, in: &ctx)
        ctx.fill(Path(CGRect(x: 0, y: y, width: size.width, height: size.height - y)), with: .color(Color(hex: (360...1140).contains(day) ? "7DB95B" : "3B5A41")))
        ctx.fill(Path(CGRect(x: 0, y: y, width: size.width, height: 30)), with: .color(Color(hex: "5B6472")))
        func band(_ a: CGFloat, _ b: CGFloat) -> Path {
            let left = x(min(a, b), size.width), right = x(max(a, b), size.width)
            return Path(roundedRect: CGRect(x: left, y: y + 4, width: right - left, height: 22), cornerRadius: 5)
        }
        // The time that passes is a band on the road.
        if round.lengths.count > 1 && solved {
            var walked = round.start
            for (length, color) in zip(round.lengths, TimeLength.colors) {
                ctx.fill(band(CGFloat(walked), CGFloat(walked + length)), with: .color(color))
                walked += length
            }
        } else if round.missing == .length && !solved {
            // The youngest players see how far the length on the timer goes.
            if round.step == 30 { ctx.fill(band(CGFloat(round.start), CGFloat(min(round.start + round.timer, round.to))), with: .color(TimeLength.colors[0])) }
        } else {
            ctx.fill(band(CGFloat(round.anchor), place), with: .color(TimeLength.colors[0]))
        }
        if hint {
            ctx.stroke(band(CGFloat(round.start), CGFloat(round.end)), with: .color(Color(hex: "FFE08A")), lineWidth: 4)
        }
        for minutes in stride(from: round.from, through: round.to, by: round.step) {
            let whole = minutes % 60 == 0, long: CGFloat = whole ? 14 : minutes % 30 == 0 ? 10 : 6
            let width: CGFloat = whole ? 3 : 2
            ctx.fill(Path(CGRect(x: x(CGFloat(minutes), size.width) - width / 2, y: y + 30 - long, width: width, height: long)), with: .color(.white))
        }
        // A flag at the end of a journey.
        if round.missing == .length {
            let end = x(CGFloat(round.end), size.width)
            ctx.fill(Path(CGRect(x: end - 1.5, y: y - 46, width: 3, height: 46)), with: .color(Color(hex: "7A4B26")))
            ctx.fill(Path(CGRect(x: end + 1.5, y: y - 46, width: 23, height: 18)), with: .color(Color(hex: "E0562C")))
        }
    }
}

/// A small clock with the same digits as the alarm clock.
private struct SmallClock: View {
    let time: DayTime
    let width: CGFloat

    var body: some View {
        Canvas { ctx, size in
            let inset = size.height * 0.08
            ctx.fill(Path(roundedRect: CGRect(origin: .zero, size: size), cornerRadius: size.height * 0.2), with: .color(Color(hex: "3E4756")))
            ctx.fill(Path(roundedRect: CGRect(x: inset, y: inset, width: size.width - 2 * inset, height: size.height - 2 * inset),
                          cornerRadius: size.height * 0.15), with: .color(Color(hex: "12161F")))
            for slot in 0..<4 {
                var place = ctx
                place.translateBy(x: size.width * (0.1 + 0.2 * CGFloat(slot) + (slot > 1 ? 0.045 : 0)), y: size.height * 0.2)
                Segments.draw(time.digits[slot].map(Segments.of) ?? [], color: Color(hex: slot < 2 ? "FFB84D" : "6FE3F2"),
                              size: CGSize(width: size.width * 0.155, height: size.height * 0.6), in: &place)
            }
            for y in [0.38, 0.62] {
                let dot = size.height * 0.07
                ctx.fill(Path(ellipseIn: CGRect(x: (size.width - dot) / 2, y: size.height * y - dot / 2, width: dot, height: dot)), with: .color(.white))
            }
        }
        .frame(width: width, height: width * 0.4).allowsHitTesting(false).accessibilityHidden(true)
    }
}
