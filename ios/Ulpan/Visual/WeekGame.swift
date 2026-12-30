import SwiftUI

/// The seven cabins of the wheel. Each one carries what was created on its day. Keep in sync with Compose.
enum WeekDay: Int, CaseIterable {
    case sunday, monday, tuesday, wednesday, thursday, friday, shabbat

    var label: String { ["ראשון", "שני", "שלישי", "רביעי", "חמישי", "שישי", "שבת"][rawValue] }
    // The ordinal שני (Monday) and the construct number שני share their spelling.
    var reading: Reading {
        self == .monday ? Reading("ש|ני", "ʃe|nˈi") : Reading.lookup(label) ?? Reading(label, "")
    }
    var asked: String { self == .shabbat ? "שבת?" : "יום \(label)?" }
    var picture: String {
        ["object_sparkles", "object_cloud", "organism_tulip", "object_sun", "object_fish", "organism_lion", "object_candle"][rawValue]
    }
    var color: String { ["F28C7D", "F2B263", "9BCB77", "66C2B5", "6FAEE8", "AC8FE0", "FFD75E"][rawValue] }

    /// The day after so many days, or before when `jump` is negative.
    func plus(_ jump: Int) -> WeekDay { WeekDay(rawValue: ((rawValue + jump) % 7 + 7) % 7)! }
}

/// The player hangs the seven cabins in their order.
struct WeekBuild {
    static let question = "הרכיבו את השבוע"
    let tray: [WeekDay]
    /// The days from Sunday that hang already.
    private(set) var hung = 0

    init(tray: [WeekDay]) { self.tray = tray }

    /// Returns true once the week is whole, and false for a day that is not next.
    mutating func hang(_ day: WeekDay) -> Bool? {
        if day.rawValue < hung { return nil }
        if day.rawValue != hung { return false }
        hung += 1
        return hung == 7 ? true : nil
    }
}

/// A boy waits for the cabin that comes `jump` days after today. With `masked` only today and tomorrow have a name.
struct WeekRide {
    static let prefixes = [
        1: "איזה יום בא אחרי", -1: "איזה יום בא לפני", 2: "איזה יום בא יומיים אחרי", -2: "איזה יום בא יומיים לפני",
        3: "איזה יום בא שלושה ימים אחרי", -3: "איזה יום בא שלושה ימים לפני", 4: "איזה יום בא ארבעה ימים אחרי",
    ]
    let today: WeekDay
    let jump, kid: Int
    var masked = false

    var target: WeekDay { today.plus(jump) }
    var question: String { "\(Self.prefixes[jump]!) \(today.asked)" }
}

enum WeekStep {
    case build(WeekBuild)
    case ride(WeekRide)

    var signature: String {
        switch self {
        case .build(let week): week.tray.map { "\($0.rawValue)" }.joined()
        case .ride(let ride): "\(ride.today.rawValue):\(ride.jump)"
        }
    }

    static func deal(level: Level) -> [WeekStep] {
        let build = WeekStep.build(WeekBuild(tray: WeekDay.allCases.shuffled()))
        func ride(_ day: WeekDay, _ jump: Int, masked: Bool = false) -> WeekStep {
            .ride(WeekRide(today: day, jump: jump, kid: Child.all.indices.randomElement()!, masked: masked))
        }
        if level == .baby {
            // The week always starts over once.
            let days = WeekDay.allCases.filter { $0 != .shabbat }.shuffled()
            return [build] + [days[0], days[1], .shabbat, days[2]].map { ride($0, 1) }
        }
        let asked = [[1, -1].randomElement()!] + [2, -2].shuffled() + [3, -3, 4].shuffled().prefix(2)
        return [build] + asked.enumerated().map { i, jump in
            // Two of the rides pass from one week to the next.
            let over = i == 1 || i == 3
            let day = WeekDay.allCases.filter { (0..<7).contains($0.rawValue + jump) != over }.randomElement()!
            return ride(day, jump, masked: i >= 3)
        }
    }

    /// The reading of a question that is put together here.
    static func reading(of text: String) -> Reading? {
        guard text.hasPrefix("איזה יום בא"), let day = WeekDay.allCases.first(where: { text.hasSuffix(" " + $0.asked) }),
              let start = Reading.lookup(String(text.dropLast(day.asked.count + 1))), let end = Reading.lookup(day.asked) else { return nil }
        return start + end
    }
}

struct WeekGame: View {
    @ObservedObject var s: GameSession
    @State private var steps = [WeekStep]()

    var body: some View {
        ZStack {
            if steps.indices.contains(s.stage) {
                switch steps[s.stage] {
                case .build(let week): BuildBoard(s: s, week: week, total: steps.count).id(s.stage)
                case .ride(let ride): RideBoard(s: s, ride: ride, total: steps.count).id(s.stage)
                }
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        // The next day follows on the left on both platforms.
        .environment(\.layoutDirection, .leftToRight)
        .onAppear {
            if steps.isEmpty {
                steps = DealHistory.dealFresh(key: "WEEKDAYS:\(s.level.rawValue)", signature: { $0.map(\.signature).joined(separator: ";") }) {
                    WeekStep.deal(level: s.level)
                }
            }
        }
    }
}

/// Where the wheel stands inside its scene.
private struct Wheel {
    static let step = 2 * CGFloat.pi / 7
    let r, x, y: CGFloat
    var cabin: CGFloat { r * 0.64 }

    init(_ size: CGSize) {
        r = min(size.height / 3, size.width / 2.7)
        x = size.width / 2
        y = min(size.height - r * 1.78, size.height * 0.44)
    }

    /// The hook of a day while `front` is the day at the bottom.
    func hook(_ day: Int, _ front: CGFloat) -> CGPoint {
        let angle = CGFloat.pi / 2 + (CGFloat(day) - front) * Self.step
        return CGPoint(x: x + r * cos(angle), y: y + r * sin(angle))
    }
}

/// The wheel with its cabins. `front` moves smoothly, and the sky turns dark and bright again while a day passes.
private struct WheelScene<Cabins: View>: View, Animatable {
    var front: CGFloat
    @ViewBuilder let cabins: (Wheel, CGFloat) -> Cabins

    var animatableData: CGFloat {
        get { front }
        set { front = newValue }
    }

    var body: some View {
        GeometryReader { area in
            let wheel = Wheel(area.size)
            ZStack(alignment: .topLeading) {
                Canvas { ctx, size in draw(wheel, size, in: &ctx) }.accessibilityHidden(true)
                cabins(wheel, front)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 26))
    }

    private func draw(_ wheel: Wheel, _ size: CGSize, in ctx: inout GraphicsContext) {
        let r = wheel.r, center = CGPoint(x: wheel.x, y: wheel.y), night = Double(pow(sin(.pi * front), 2))
        let all = Path(CGRect(origin: .zero, size: size))
        func disc(_ at: CGPoint, _ radius: CGFloat) -> Path { Path(ellipseIn: CGRect(x: at.x - radius, y: at.y - radius, width: radius * 2, height: radius * 2)) }
        func line(_ to: CGPoint, _ color: String, _ width: CGFloat) {
            var path = Path()
            path.move(to: center)
            path.addLine(to: to)
            ctx.stroke(path, with: .color(Color(hex: color)), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
        ctx.fill(all, with: .color(Color(hex: "CDEBFA")))
        ctx.fill(all, with: .color(Color(hex: "2B3566").opacity(night)))
        for i in 0..<14 {
            let at = CGPoint(x: size.width * (CGFloat(i) * 0.377 + 0.06).truncatingRemainder(dividingBy: 1),
                             y: size.height * (CGFloat(i) * 0.213 + 0.05).truncatingRemainder(dividingBy: 0.62))
            ctx.fill(disc(at, r * (0.012 + 0.006 * CGFloat(i % 3))), with: .color(.white.opacity(night * 0.9)))
        }
        let light = CGPoint(x: size.width * 0.1, y: r * 0.24)
        ctx.fill(disc(light, r * 0.15), with: .color(Color(hex: "FFD95C").opacity(1 - night)))
        ctx.fill(disc(light, r * 0.12), with: .color(Color(hex: "F4F1DC").opacity(night)))
        let ground = wheel.y + r * 1.62
        let grass = Path(CGRect(x: 0, y: ground, width: size.width, height: max(0, size.height - ground)))
        ctx.fill(grass, with: .color(Color(hex: "A9D67E")))
        ctx.fill(grass, with: .color(Color(hex: "47683F").opacity(night)))
        for side: CGFloat in [-1, 1] { line(CGPoint(x: center.x + side * r * 0.6, y: ground + r * 0.06), "9A6A3C", r * 0.07) }
        for i in 0..<7 { line(wheel.hook(i, front), "F3E7D2", r * 0.03) }
        ctx.stroke(disc(center, r), with: .color(Color(hex: "D9694F")), lineWidth: r * 0.055)
        ctx.stroke(disc(center, r * 0.9), with: .color(Color(hex: "FFF3DC")), lineWidth: r * 0.025)
        ctx.fill(disc(center, r * 0.13), with: .color(Color(hex: "D9694F")))
        ctx.fill(disc(center, r * 0.07), with: .color(Color(hex: "FFE08A")))
        ctx.fill(Path(roundedRect: CGRect(x: center.x - r * 0.42, y: ground, width: r * 0.84, height: r * 0.1), cornerRadius: r * 0.04),
                 with: .color(Color(hex: "C9925A")))
    }
}

/// One cabin. A `masked` cabin shows no name, and `kid` rides in it.
private struct Cabin: View {
    let day: WeekDay
    let side: CGFloat
    var lit = false, masked = false, today = false
    var kid: Int?

    var body: some View {
        let shape = UnevenRoundedRectangle(topLeadingRadius: side * 0.36, bottomLeadingRadius: side * 0.2, bottomTrailingRadius: side * 0.2, topTrailingRadius: side * 0.36)
        let edge = lit ? Color(hex: "E79D13") : today ? Color.ink : day == .shabbat && !masked ? Color(hex: "C28F12") : .white
        VStack(spacing: 0) {
            if masked {
                Text("?").font(.perek(side * 0.55, .heavy)).foregroundStyle(.white)
            } else {
                Group {
                    if let kid {
                        Boy(kid: kid, pose: Emotion.happy.face.pose, r: side * 0.25)
                    } else if let image = Art.load(day.picture) {
                        // Two candles for Shabbat.
                        HStack(spacing: 0) {
                            ForEach(0..<(day == .shabbat ? 2 : 1), id: \.self) { _ in Image(uiImage: image).resizable().scaledToFit() }
                        }
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity).clipped()
                Text(day.label).font(.perek(side * 0.25, .heavy)).foregroundStyle(Color.ink)
                    .lineLimit(1).minimumScaleFactor(0.6).frame(height: side * 0.3)
            }
        }
        .padding(.top, side * 0.08).padding(.bottom, side * 0.05).frame(width: side, height: side)
        .background(Color(hex: masked ? "B9C2CC" : day.color), in: shape)
        .overlay(shape.strokeBorder(edge, lineWidth: side * (lit ? 0.07 : 0.045)))
        .contentShape(shape)
    }
}

private struct BuildBoard: View {
    @ObservedObject var s: GameSession
    @State var week: WeekBuild
    let total: Int
    @State private var held: WeekDay?
    @State private var drag = CGSize.zero
    @State private var missed: WeekDay?
    @State private var shake: CGFloat = 0

    private var count: Int { s.solved ? 7 : week.hung }

    var body: some View {
        GeometryReader { area in
            let wide = area.size.width > 560
            let side = min(((wide ? area.size.height : area.size.width) - 34) / 4, 92)
            let layout = wide ? AnyLayout(HStackLayout(spacing: 10)) : AnyLayout(VStackLayout(spacing: 10))
            layout {
                scene
                if !s.solved {
                    let line = wide ? 2 : 4
                    VStack(spacing: 8) {
                        ForEach(Array(stride(from: 0, to: week.tray.count, by: line)), id: \.self) { start in
                            HStack(spacing: 8) {
                                ForEach(week.tray[start..<min(start + line, week.tray.count)], id: \.self) { tile($0, side) }
                            }
                        }
                    }
                    .zIndex(1)
                }
            }
            .frame(width: area.size.width, height: area.size.height)
        }
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: WeekBuild.question, source: "תלו את הימים לפי הסדר, מיום ראשון ועד שבת", hint: true, foundation: true)
            s.onNumber = { index in
                if week.tray.indices.contains(index) { hang(week.tray[index]) }
            }
        }
    }

    private var scene: some View {
        WheelScene(front: count == 7 ? 13 : CGFloat(count)) { wheel, front in
            ForEach(WeekDay.allCases.prefix(count), id: \.self) { day in
                let at = wheel.hook(day.rawValue, front)
                Button { s.reader.preview(day.label) } label: { Cabin(day: day, side: wheel.cabin) }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(day.label) }))
                    .position(x: at.x, y: at.y + wheel.cabin * 0.44).accessibilityIdentifier("hung-\(day)")
            }
        }
        .animation(.easeInOut(duration: count == 7 ? 3.6 : 0.65), value: count)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func hang(_ day: WeekDay) {
        guard !s.solved else { return }
        s.dismissHint()
        switch week.hang(day) {
        case true?: s.answer(true, completionName: day.label)
        case false?:
            missed = day
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: day.label)
        case nil: s.reader.preview(day.label)
        }
    }

    @ViewBuilder private func tile(_ day: WeekDay, _ side: CGFloat) -> some View {
        if day.rawValue < count {
            RoundedRectangle(cornerRadius: side * 0.2).fill(.black.opacity(0.08)).frame(width: side, height: side)
        } else {
            let movement = DragGesture(minimumDistance: 6).onChanged { value in
                held = day
                drag = value.translation
            }.onEnded { value in
                held = nil
                drag = .zero
                if hypot(value.translation.width, value.translation.height) > side * 0.8 { hang(day) }
            }
            Button { hang(day) } label: { Cabin(day: day, side: side, lit: s.hint && day.rawValue == week.hung) }
                .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(day.label) }))
                .teaches("card", !s.solved, (0.5, 0.5), (0.5, -1.2))
                .modifier(Shake(amount: missed == day ? shake : 0))
                .offset(held == day ? drag : .zero).zIndex(held == day ? 1 : 0)
                .accessibilityLabel(day.label).accessibilityIdentifier("day-\(day)")
        }
    }
}

private struct RideBoard: View {
    @ObservedObject var s: GameSession
    let ride: WeekRide
    let total: Int
    @State private var missed: WeekDay?
    @State private var shake: CGFloat = 0
    /// Tomorrow shows which way the week goes. A wrong cabin tells its name too.
    @State private var shown = Set<WeekDay>()

    var body: some View {
        let end = CGFloat(ride.today.rawValue + (s.solved ? ride.jump : 0))
        WheelScene(front: end) { wheel, front in
            let arrived = s.solved && abs(front - end) < 0.02
            if !arrived { passenger(wheel) }
            ForEach(WeekDay.allCases, id: \.self) { day in
                let at = wheel.hook(day.rawValue, front)
                let cover = ride.masked && !s.solved && !shown.contains(day) && day != ride.today && day != ride.today.plus(1)
                Button { pick(day) } label: {
                    Cabin(day: day, side: wheel.cabin, lit: !s.solved && s.hint && day == ride.target, masked: cover,
                          today: !s.solved && day == ride.today, kid: arrived && day == ride.target ? ride.kid : nil)
                }
                .buttonStyle(AnswerStyle(preview: { if !cover { s.reader.preview(day.label) } }))
                .modifier(Shake(amount: missed == day ? shake : 0))
                .position(x: at.x, y: at.y + wheel.cabin * 0.44)
                .accessibilityLabel(cover ? "קרון" : day.label).accessibilityIdentifier("cabin-\(day)")
            }
            // The hint counts the days on the way.
            if s.hint && !s.solved {
                ForEach(1...abs(ride.jump), id: \.self) { step in
                    let at = wheel.hook(ride.today.plus(ride.jump > 0 ? step : -step).rawValue, front)
                    Text("\(step)").font(.perek(wheel.cabin * 0.24, .heavy)).foregroundStyle(.white)
                        .frame(width: wheel.cabin * 0.38, height: wheel.cabin * 0.38).background(Color(hex: "E79D13"), in: Circle())
                        .position(x: at.x, y: at.y - wheel.cabin * 0.17).allowsHitTesting(false)
                }
            }
        }
        .animation(.linear(duration: 0.9 * Double(abs(ride.jump))), value: s.solved)
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: ride.question,
                    source: ride.masked ? "ספרו את הקרונות מהיום שלמטה" : "השבוע מסתובב: אחרי שבת בא יום ראשון", hint: true)
            // The digits are the days of the week.
            s.onNumber = { index in
                if let day = WeekDay(rawValue: index) { pick(day) }
            }
        }
    }

    private func pick(_ day: WeekDay) {
        guard !s.solved, day != ride.today else {
            s.reader.preview(day.label)
            return
        }
        s.dismissHint()
        shown.insert(day)
        if day == ride.target {
            s.answer(true, completionName: day.label)
        } else {
            missed = day
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: day.label)
        }
    }

    /// He waits behind a little gate.
    private func passenger(_ wheel: Wheel) -> some View {
        let side = wheel.r * 0.54
        return ZStack(alignment: .top) {
            Boy(kid: ride.kid, pose: (s.solved ? Emotion.happy : .calm).face.pose, r: side * 0.33).offset(y: -side * 0.08)
            RoundedRectangle(cornerRadius: side * 0.06).fill(Color(hex: "9A6A3C")).frame(height: side * 0.4).offset(y: side * 0.76)
            Rectangle().fill(Color(hex: "C9925A")).frame(height: side * 0.07).offset(y: side * 0.84)
        }
        .frame(width: side, height: side).clipped()
        .position(x: wheel.x + wheel.r * 0.52 + side / 2, y: wheel.y + wheel.r * 1.25 + side / 2)
        .accessibilityHidden(true)
    }
}
