import SwiftUI

/// Only what the plain text of Genesis 1 names. Keep in sync with Compose.
enum Creation: String, CaseIterable {
    case light, sky, land, tree, wheat, flowers, sun, moon, stars, dolphin, shark, whale, dove, owl, parrot,
         lion, horse, monkey, adam

    var day: Int {
        switch self {
        case .light: 1
        case .sky: 2
        case .land, .tree, .wheat, .flowers: 3
        case .sun, .moon, .stars: 4
        case .dolphin, .shark, .whale, .dove, .owl, .parrot: 5
        case .lion, .horse, .monkey, .adam: 6
        }
    }

    var name: String {
        switch self {
        case .light: "אור"
        case .sky: "רקיע"
        case .land: "יבשה"
        case .tree: "עץ"
        case .wheat: "חיטה"
        case .flowers: "פרחים"
        case .sun: "שמש"
        case .moon: "ירח"
        case .stars: "כוכבים"
        case .dolphin: "דולפין"
        case .shark: "כריש"
        case .whale: "לווייתן"
        case .dove: "יונה"
        case .owl: "ינשוף"
        case .parrot: "תוכי"
        case .lion: "אריה"
        case .horse: "סוס"
        case .monkey: "קוף"
        case .adam: "אדם"
        }
    }

    /// An illustration of the classification games.
    var picture: String? {
        switch self {
        case .light, .sky, .land, .sun, .moon, .stars, .adam: nil
        case .tree: "organism_palm"
        case .flowers: "organism_tulip"
        default: "organism_\(rawValue)"
        }
    }

    /// Creations of a later day that are easy to confuse with this one. BIG always meets one that is not in the world yet.
    static let lookalikes: [Int: Set<Creation>] = [
        1: [.sun], 2: [.land], 3: [.sun], 4: [.dove], 5: [.lion, .horse], 6: [.dove, .owl, .parrot, .dolphin],
    ]
}

/// The rules of one day, kept apart from the view.
struct CreationDay {
    static let questions = [
        "מה התחדש בעולם ביום הראשון?", "מה התחדש בעולם ביום השני?", "מה התחדש בעולם ביום השלישי?",
        "מה התחדש בעולם ביום הרביעי?", "מה התחדש בעולם ביום החמישי?", "מה התחדש בעולם ביום השישי?",
        "ביום השביעי נחים",
    ]
    static let stampQuestion = "כמה פעמים נאמר ״כי טוב״ ביום הזה?"
    static let verses = [
        "״ויהי אור״ · בראשית א׳, ג׳", "״יהי רקיע בתוך המים״ · בראשית א׳, ו׳", "״ותוצא הארץ דשא״ · בראשית א׳, י״ב",
        "״ויעש אלקים את שני המאורות״ · בראשית א׳, ט״ז", "״ועוף יעופף על הארץ״ · בראשית א׳, כ׳",
        "״והנה טוב מאד״ · בראשית א׳, ל״א", "״וישבת ביום השביעי״ · בראשית ב׳, ב׳",
    ]
    /// How many times the Torah says "כי טוב" on each of the six days (Genesis 1:4, 10, 12, 18, 21, 25).
    static let goodCounts = [1, 0, 2, 1, 1, 1]

    let day: Int
    let world, targets, tray: [Creation]
    let stamps: Bool
    private(set) var placed = [Creation]()
    /// The pictures are in place and the player counts how many times "כי טוב" was said.
    private(set) var stamping = false
    private(set) var seals = 0

    init(day: Int, world: [Creation], targets: [Creation], tray: [Creation], stamps: Bool) {
        self.day = day
        self.world = world
        self.targets = targets
        self.tray = tray
        self.stamps = stamps
    }

    /// Returns false for something of another day and true when the day is complete.
    mutating func place(_ item: Creation) -> Bool? {
        guard !stamping, tray.contains(item), !placed.contains(item), placed.count < targets.count else { return nil }
        guard targets.contains(item) else { return false }
        placed.append(item)
        if placed.count < targets.count { return nil }
        if !stamps { return true }
        stamping = true
        return nil
    }

    mutating func stamp() {
        if stamping && seals < 3 { seals += 1 }
    }

    mutating func finishStamps() -> Bool? {
        guard stamping else { return nil }
        guard seals == Self.goodCounts[day - 1] else {
            seals = 0
            return false
        }
        stamping = false
        return true
    }

    /// Seven rounds build one world. Each round starts with everything the earlier days added.
    static func deal(level: Level) -> [CreationDay] {
        let (choices, most) = level == .baby ? (2, 1) : level == .little ? (4, 2) : (6, 3)
        let big = level == .big
        var world = [Creation]()
        var days = [CreationDay]()
        for day in 1...6 {
            let own = Creation.allCases.filter { $0.day == day }
            // The land comes first, because the plants grow on it. The day of Adam always includes him.
            let anchor = own.filter { $0 == .land || $0 == .adam }
            let targets = Array((anchor + own.filter { !anchor.contains($0) }.shuffled()).prefix(most))
            let near = Creation.lookalikes[day]!
            let others = Creation.allCases.filter { $0.day != day && !world.contains($0) }.shuffled()
            let far = others.filter { !near.contains($0) }, like = others.filter { near.contains($0) }
            let decoys = big ? like.prefix(1) + far + like.dropFirst() : far
            let tray = (targets + decoys.prefix(choices - targets.count)).shuffled()
            days.append(CreationDay(day: day, world: world, targets: targets, tray: tray, stamps: big))
            world += targets
        }
        days.append(CreationDay(day: 7, world: world, targets: [], tray: [], stamps: false))
        return days
    }
}

struct CreationGame: View {
    @ObservedObject var s: GameSession
    @State private var days = [CreationDay]()

    var body: some View {
        ZStack {
            if days.indices.contains(s.stage) {
                CreationBoard(s: s, day: days[s.stage], total: days.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if days.isEmpty {
                days = DealHistory.dealFresh(key: "CREATION:\(s.level.rawValue)",
                                             signature: { $0.map { $0.tray.map(\.rawValue).joined() }.joined(separator: ";") }) {
                    CreationDay.deal(level: s.level)
                }
            }
        }
    }
}

private struct CreationBoard: View {
    @ObservedObject var s: GameSession
    @State var day: CreationDay
    let total: Int
    @State private var grownAt = [Creation: Date]()
    @State private var held: Creation?
    @State private var drag = CGSize.zero
    @State private var miss: Creation?
    @State private var shake = 0.0
    @State private var restedSince = Date()

    private let restSeconds = 5.0

    var body: some View {
        VStack(spacing: 8) {
            world
            if !s.solved && day.day < 7 {
                if day.stamping { stamps } else { tray.zIndex(1) }
            }
        }
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: CreationDay.questions[day.day - 1],
                    source: day.day == 7 ? "שבת! העולם שלם" : "גררו אל העולם את מה שהתחדש בו היום",
                    hint: day.day < 7)
            s.onNumber = { index in
                if day.tray.indices.contains(index) { choose(day.tray[index]) }
            }
        }
        .modifier(LoopingSong(name: "shabbat_song", on: day.day == 7, reader: s.reader))
        .task {
            // Nothing is asked of the player on the seventh day. The Shabbat light spreads by itself.
            guard day.day == 7, !s.solved else { return }
            restedSince = Date()
            do { try await Task.sleep(for: .seconds(restSeconds)) } catch { return }
            s.answer(true)
        }
    }

    private var world: some View {
        let shabbat = day.day == 7
        return TimelineView(.animation(minimumInterval: 1 / 30)) { time in
            Canvas { ctx, size in
                let drift = time.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 6) / 6 * 2 * .pi
                let candle = s.solved ? 1 : min(1, max(0, time.date.timeIntervalSince(restedSince) / restSeconds))
                WorldArt(size: size, drift: drift).draw(in: &ctx, grown: { grown($0, time.date) }, candle: shabbat ? candle : nil)
            }
        }
        .overlay(alignment: .top) {
            if day.stamping || day.stamps && s.solved {
                HStack(spacing: 8) {
                    ForEach(0..<(s.solved ? CreationDay.goodCounts[day.day - 1] : day.seals), id: \.self) { _ in
                        GoodSeal(text: "כי טוב", side: 62)
                    }
                    if s.solved && day.day == 6 { GoodSeal(text: "טוב מאד", side: 78) }
                }
                .padding(12)
            }
        }
        .overlay(alignment: .bottom) {
            if s.solved {
                Text(CreationDay.verses[day.day - 1])
                    .font(.custom("FrankRuhlLibre-Bold", size: 17)).foregroundStyle(Color.ink).multilineTextAlignment(.center)
                    .padding(.horizontal, 12).padding(.vertical, 4)
                    .background(Color.paper.opacity(0.92), in: RoundedRectangle(cornerRadius: 12)).padding(8)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .accessibilityIdentifier("creation-world")
    }

    private func grown(_ item: Creation, _ now: Date) -> CGFloat {
        if day.world.contains(item) { return 1 }
        guard day.placed.contains(item) || s.solved && day.targets.contains(item) else { return 0 }
        guard let start = grownAt[item] else { return 1 }
        let t = min(1, max(0, now.timeIntervalSince(start) / 0.9))
        return CGFloat(t * t * (3 - 2 * t))
    }

    private func choose(_ item: Creation) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = day.place(item)
        if day.placed.last == item { grownAt[item] = Date() }
        switch result {
        case true?: s.answer(true, completionName: item.name)
        case false?:
            miss = item
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: item.name)
        case nil:
            guard day.placed.last == item else { return }
            if day.stamping { s.ask(CreationDay.stampQuestion, source: "ספרו בבראשית א׳", after: item.name) } else { s.reader.preview(item.name) }
        }
    }

    private var tray: some View {
        ViewThatFits(in: .horizontal) {
            cards(columns: day.tray.count, side: 104)
            cards(columns: day.tray.count > 4 ? 3 : day.tray.count, side: day.tray.count > 4 ? 100 : 76)
        }
        .frame(maxWidth: .infinity)
    }

    private func cards(columns: Int, side: CGFloat) -> some View {
        VStack(spacing: 8) {
            ForEach(Array(stride(from: 0, to: day.tray.count, by: columns)), id: \.self) { start in
                HStack(spacing: 8) {
                    ForEach(day.tray[start..<min(start + columns, day.tray.count)], id: \.self) { card($0, side: side) }
                }
            }
        }
    }

    private func card(_ item: Creation, side: CGFloat) -> some View {
        let gone = day.placed.contains(item)
        let lit = s.hint && day.targets.contains(item) && !gone
        let shape = RoundedRectangle(cornerRadius: 18)
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .global).onChanged { value in
            held = item
            drag = value.translation
        }.onEnded { value in
            held = nil
            drag = .zero
            // Anything released above its card has been thrown into the world.
            if value.translation.height < -side * 0.45 { choose(item) }
        }
        return Button { choose(item) } label: {
            VStack(spacing: 2) {
                Canvas { ctx, size in
                    WorldArt(size: size, drift: 0).draw(item, at: CGPoint(x: size.width / 2, y: size.height / 2), side: size.width, in: &ctx)
                }
                .frame(width: side * 0.62, height: side * 0.62).carried(held == item, drag)
                Text(item.name).font(.callout.bold()).foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.7)
            }
            .padding(6).frame(width: side)
            .background(LinearGradient(colors: [Color(hex: "25406B"), Color(hex: "16284A")], startPoint: .top, endPoint: .bottom), in: shape)
            .overlay(shape.stroke(lit ? Color(hex: "FFC94A") : Color(hex: "6C8CC4"), lineWidth: lit ? 4 : 1.5))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(item.name) }))
        .teaches("card", !s.solved && item == day.tray.first { !day.placed.contains($0) }, (0.5, 0.4), (0.5, -1.2))
        .modifier(CardShake(amount: miss == item ? shake : 0))
        .zIndex(held == item ? 1 : 0)
        .opacity(gone ? 0 : 1).allowsHitTesting(!gone)
        .environment(\.layoutDirection, .rightToLeft)
        .accessibilityLabel(item.name)
        .accessibilityIdentifier("creation-\(item.rawValue)")
    }

    private var stamps: some View {
        HStack(spacing: 12) {
            Text("החתימו פעם אחת לכל ״כי טוב״, או סיימו בלי חותמת")
                .font(.callout.bold()).foregroundStyle(Color.ink).frame(maxWidth: .infinity, alignment: .leading)
            Button { day.stamp() } label: {
                GoodSeal(text: s.hint ? "\(CreationDay.goodCounts[day.day - 1])" : "כי טוב", side: 72)
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview("כי טוב") })).accessibilityLabel("חותמת כי טוב").accessibilityIdentifier("creation-stamp")
            Button {
                if let result = day.finishStamps() { s.answer(result) }
            } label: {
                Text("סיימתי").font(.headline).foregroundStyle(.white).frame(width: 84, height: 60)
                    .background(Color.tealGame, in: RoundedRectangle(cornerRadius: 16))
            }
            .buttonStyle(.plain).accessibilityIdentifier("creation-done")
        }
        .padding(12)
        .background(Color(hex: "FBEFD0"), in: RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "D9B777"), lineWidth: 2))
    }
}

private struct CardShake: GeometryEffect {
    var amount: Double
    var animatableData: Double {
        get { amount }
        set { amount = newValue }
    }

    func effectValue(size: CGSize) -> ProjectionTransform {
        ProjectionTransform(CGAffineTransform(translationX: CGFloat(sin(amount * 22) * 10 * amount), y: 0))
    }
}

private struct GoodSeal: View {
    let text: String
    let side: CGFloat

    var body: some View {
        Text(text).font(.custom("FrankRuhlLibre-Bold", size: side * 0.25)).foregroundStyle(Color(hex: "5A3A05"))
            .multilineTextAlignment(.center).frame(width: side, height: side)
            .background(RadialGradient(colors: [Color(hex: "FFE28A"), Color(hex: "E2A526")], center: .center,
                                       startRadius: 0, endRadius: side / 2), in: Circle())
            .overlay(Circle().strokeBorder(Color(hex: "B47B12"), lineWidth: 3))
    }
}

/// Draws the growing world and its creations. Positions match Compose.
private struct WorldArt {
    let size: CGSize
    let drift: Double

    private var w: CGFloat { size.width }
    private var h: CGFloat { size.height }
    private var unit: CGFloat { min(size.width, size.height) }

    /// A share of the width and the height, and a size as a share of the shorter side. Farther creations come first.
    private static let homes: [(item: Creation, x: CGFloat, y: CGFloat, size: CGFloat)] = [
        (.sun, 0.84, 0.22, 0.24), (.moon, 0.14, 0.24, 0.17), (.dove, 0.44, 0.3, 0.17), (.parrot, 0.63, 0.4, 0.17),
        (.owl, 0.28, 0.42, 0.16), (.tree, 0.88, 0.56, 0.34), (.wheat, 0.56, 0.66, 0.18), (.adam, 0.78, 0.66, 0.2),
        (.dolphin, 0.12, 0.76, 0.2), (.lion, 0.67, 0.78, 0.21), (.horse, 0.9, 0.82, 0.21), (.monkey, 0.54, 0.86, 0.17),
        (.flowers, 0.78, 0.9, 0.16), (.shark, 0.3, 0.91, 0.2), (.whale, 0.1, 0.93, 0.2),
    ]

    private func spot(_ i: Int, _ salt: Int) -> CGFloat {
        CGFloat(abs(sin(Double(i) * 12.9898 + Double(salt) * 78.233) * 43758.547).truncatingRemainder(dividingBy: 1))
    }

    private func wave(_ value: Double) -> CGFloat { CGFloat(sin(value)) }

    private func circle(_ center: CGPoint, _ radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
    }

    private func glow(_ center: CGPoint, _ radius: CGFloat, _ colors: [Color]) -> GraphicsContext.Shading {
        .radialGradient(Gradient(colors: colors), center: center, startRadius: 0, endRadius: radius)
    }

    private func waves(_ level: CGFloat, _ color: Color, _ salt: Double, down: Bool = true, in ctx: inout GraphicsContext) {
        var path = Path()
        path.move(to: CGPoint(x: 0, y: down ? h : 0))
        for i in 0...24 {
            path.addLine(to: CGPoint(x: w * CGFloat(i) / 24, y: level + wave(Double(i) * 0.8 + drift + salt) * unit * 0.014))
        }
        path.addLine(to: CGPoint(x: w, y: down ? h : 0))
        path.closeSubpath()
        ctx.fill(path, with: .color(color))
    }

    /// `grown` says how much of each creation has appeared, from 0 to 1. A candle turns the scene into a quiet Shabbat.
    func draw(in ctx: inout GraphicsContext, grown: (Creation) -> CGFloat, candle: Double?) {
        let all = Path(CGRect(origin: .zero, size: size))
        let light = grown(.light), sky = grown(.sky)
        ctx.fill(all, with: .linearGradient(Gradient(colors: [Color(hex: "070B1C"), Color(hex: "101B3A")]),
                                            startPoint: .zero, endPoint: CGPoint(x: 0, y: h)))
        // The light spreads from the right. The left stays night.
        if light > 0 {
            var day = ctx
            day.opacity = Double(light)
            let stops: [Gradient.Stop] = [.init(color: Color(hex: "1B2C5E"), location: 0), .init(color: Color(hex: "4C6FB3"), location: 0.3),
                                          .init(color: Color(hex: "A9DBF5"), location: 0.62), .init(color: Color(hex: "FFF0B8"), location: 1)]
            day.fill(all, with: .linearGradient(Gradient(stops: stops), startPoint: .zero, endPoint: CGPoint(x: w, y: 0)))
            if sky == 0 {
                let center = CGPoint(x: w * 0.8, y: h * 0.35)
                day.fill(circle(center, unit * 0.6), with: glow(center, unit * 0.6, [.white.opacity(0.85), .clear]))
            }
        }
        // Before the second day the water fills everything. The sky then parts the upper water from the lower.
        let lower = h * (0.1 + 0.56 * sky)
        waves(lower, Color(hex: "2F78B5").opacity(0.55), 0, in: &ctx)
        waves(lower + h * 0.05, Color(hex: "1F5F9C").opacity(0.55), 2, in: &ctx)
        waves(lower + h * 0.13, Color(hex: "174B80").opacity(0.6), 4, in: &ctx)
        // Until there is light, the deep is dark.
        if light < 1 { ctx.fill(all, with: .color(Color(hex: "050816").opacity(0.72 * Double(1 - light)))) }
        if sky > 0 { drawSky(sky, in: &ctx) }
        let land = grown(.land)
        if land > 0 { drawLand(land, in: &ctx) }
        let stars = grown(.stars)
        if stars > 0 {
            for i in 0..<26 {
                star(CGPoint(x: w * 0.46 * spot(i, 5), y: h * (0.1 + 0.42 * spot(i, 6))), unit * (0.007 + 0.009 * spot(i, 7)) * stars,
                     opacity: 0.6 + 0.4 * sin(drift * 3 + Double(i)), in: &ctx)
            }
        }
        for home in Self.homes {
            let share = grown(home.item)
            guard share > 0 else { continue }
            var at = CGPoint(x: w * home.x, y: h * home.y)
            if home.item.day == 5 && candle == nil {
                at.x += wave(drift + Double(home.x) * 9) * unit * 0.025
                at.y += CGFloat(cos(drift * 2 + Double(home.x) * 9)) * unit * 0.01
            }
            draw(home.item, at: at, side: unit * home.size * share, in: &ctx)
        }
        if let candle {
            ctx.fill(all, with: .color(Color(hex: "2A1A4A").opacity(0.35)))
            for side in [-1.0, 1.0] {
                drawCandle(CGPoint(x: w * 0.5 + CGFloat(side) * unit * 0.13, y: h * 0.62), height: unit * 0.3, light: CGFloat(candle),
                           flicker: drift + side, in: &ctx)
            }
        }
    }

    private func drawSky(_ sky: CGFloat, in ctx: inout GraphicsContext) {
        waves(h * 0.09 * sky, Color(hex: "5FA9DA").opacity(0.75), 1, down: false, in: &ctx)
        waves(h * 0.05 * sky, Color(hex: "3F8AC4").opacity(0.8), 3, down: false, in: &ctx)
        let puffs: [(CGFloat, CGFloat)] = [(-0.05, 0.035), (0, 0.05), (0.05, 0.037)]
        for i in 0..<5 {
            let x = w * (spot(i, 1) + 0.02 * wave(drift + Double(i))), y = h * (0.17 + 0.22 * spot(i, 2))
            for (dx, r) in puffs {
                ctx.fill(circle(CGPoint(x: x + unit * dx, y: y), unit * r), with: .color(.white.opacity(0.5 * Double(sky))))
            }
        }
    }

    private func drawLand(_ land: CGFloat, in ctx: inout GraphicsContext) {
        let rise = h * 0.5 * (1 - land)
        func hill(_ cx: CGFloat, _ cy: CGFloat, _ rx: CGFloat, _ ry: CGFloat, _ color: String) {
            let rect = CGRect(x: w * (cx - rx), y: h * (cy - ry) + rise, width: w * rx * 2, height: h * ry * 2)
            ctx.fill(Path(ellipseIn: rect), with: .color(Color(hex: color)))
        }
        hill(0.78, 1.06, 0.4, 0.47, "E9CD8B")
        hill(0.8, 1.1, 0.38, 0.46, "7DBB5C")
        hill(0.95, 1.12, 0.34, 0.5, "69A94C")
    }

    /// Draws one creation centered at a point inside a square with the given side.
    func draw(_ item: Creation, at: CGPoint, side: CGFloat, in ctx: inout GraphicsContext) {
        let r = side / 2
        func point(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: at.x + r * x, y: at.y + r * y) }
        if let name = item.picture {
            guard let picture = Art.load(name) else { return }
            let scale = side / max(picture.size.width, picture.size.height)
            let width = picture.size.width * scale, height = picture.size.height * scale
            ctx.draw(Image(uiImage: picture), in: CGRect(x: at.x - width / 2, y: at.y - height / 2, width: width, height: height))
            return
        }
        switch item {
        case .light:
            ctx.fill(circle(at, r), with: glow(at, r, [.white, Color(hex: "FFF1B0").opacity(0.67), .clear]))
        case .sky:
            dome(CGPoint(x: at.x, y: at.y), width: side, height: side * 0.6, "9ADCF7", in: &ctx)
            ctx.fill(Path(CGRect(x: at.x - r, y: at.y + r * 0.1, width: side, height: r * 0.55)), with: .color(Color(hex: "2F78B5")))
            for (dx, radius) in [(CGFloat(-0.35), CGFloat(0.2)), (0, 0.28), (0.35, 0.2)] {
                ctx.fill(circle(point(dx, -0.2), r * radius), with: .color(.white))
            }
        case .land:
            ctx.fill(Path(roundedRect: CGRect(x: at.x - r, y: at.y + r * 0.15, width: side, height: r * 0.6), cornerRadius: r * 0.2),
                     with: .color(Color(hex: "2F78B5")))
            dome(point(0, 0.3), width: side * 0.85, height: side * 0.425, "E9CD8B", in: &ctx)
            dome(point(0, 0.05), width: side * 0.6, height: side * 0.3, "7DBB5C", in: &ctx)
        case .sun:
            for i in 0..<12 {
                let a = Double(i) * .pi / 6 + drift / 12
                let x = CGFloat(cos(a)), y = CGFloat(sin(a))
                var ray = Path()
                ray.move(to: point(x * 0.68, y * 0.68))
                ray.addLine(to: point(x * 0.96, y * 0.96))
                ctx.stroke(ray, with: .color(Color(hex: "FFB52E")), style: StrokeStyle(lineWidth: side * 0.06, lineCap: .round))
            }
            ctx.fill(circle(at, r * 0.58), with: glow(at, r * 0.6, [Color(hex: "FFF3A8"), Color(hex: "FFC21F")]))
        case .moon:
            let moon = circle(at, r * 0.85).cgPath.subtracting(circle(point(0.42, -0.15), r * 0.72).cgPath)
            ctx.fill(Path(moon), with: .color(Color(hex: "FFF0C2")))
        case .stars:
            star(point(-0.35, 0.25), r * 0.4, in: &ctx)
            star(point(0.3, -0.3), r * 0.5, in: &ctx)
            star(point(0.45, 0.45), r * 0.28, in: &ctx)
        case .adam:
            // A simple figure in a robe, seen from behind as it looks out at the world.
            for way in [CGFloat(-1), 1] {
                var arm = Path()
                arm.move(to: point(way * 0.24, -0.1))
                arm.addLine(to: point(way * 0.72, -0.45))
                ctx.stroke(arm, with: .color(Color(hex: "E3B083")), style: StrokeStyle(lineWidth: side * 0.08, lineCap: .round))
            }
            var robe = Path()
            robe.move(to: point(-0.2, -0.28))
            robe.addQuadCurve(to: point(-0.46, 1), control: point(-0.5, 0.4))
            robe.addLine(to: point(0.46, 1))
            robe.addQuadCurve(to: point(0.2, -0.28), control: point(0.5, 0.4))
            robe.closeSubpath()
            ctx.fill(robe, with: .color(Color(hex: "F7F1E1")))
            ctx.stroke(robe, with: .color(Color(hex: "CDBB94")), lineWidth: side * 0.02)
            ctx.fill(circle(point(0, -0.56), r * 0.3), with: .color(Color(hex: "5B3A22")))
        default: break
        }
    }

    /// The upper half of an ellipse standing on `base`.
    private func dome(_ base: CGPoint, width: CGFloat, height: CGFloat, _ color: String, in ctx: inout GraphicsContext) {
        var clipped = ctx
        clipped.clip(to: Path(CGRect(x: base.x - width / 2, y: base.y - height, width: width, height: height)))
        clipped.fill(Path(ellipseIn: CGRect(x: base.x - width / 2, y: base.y - height, width: width, height: height * 2)),
                     with: .color(Color(hex: color)))
    }

    private func star(_ at: CGPoint, _ radius: CGFloat, opacity: Double = 1, in ctx: inout GraphicsContext) {
        var path = Path()
        for i in 0..<10 {
            let a = -Double.pi / 2 + Double(i) * .pi / 5
            let far = i.isMultiple(of: 2) ? radius : radius * 0.45
            let p = CGPoint(x: at.x + CGFloat(cos(a)) * far, y: at.y + CGFloat(sin(a)) * far)
            if i == 0 { path.move(to: p) } else { path.addLine(to: p) }
        }
        path.closeSubpath()
        ctx.fill(path, with: .color(Color(hex: "FFE07A").opacity(max(0, min(1, opacity)))))
    }

    private func drawCandle(_ at: CGPoint, height: CGFloat, light: CGFloat, flicker: Double, in ctx: inout GraphicsContext) {
        let width = height * 0.2
        func block(_ x: CGFloat, _ y: CGFloat, _ blockWidth: CGFloat, _ blockHeight: CGFloat, _ color: String) {
            ctx.fill(Path(roundedRect: CGRect(x: at.x + x, y: at.y + y, width: blockWidth, height: blockHeight), cornerRadius: width * 0.2),
                     with: .color(Color(hex: color)))
        }
        block(-width * 0.9, height * 0.5, width * 1.8, height * 0.1, "C9CED8")
        block(-width / 2, -height * 0.2, width, height * 0.7, "FFFBEF")
        let flame = min(1, 0.25 + light)
        let center = CGPoint(x: at.x, y: at.y - height * 0.35), radius = height * (0.35 + 1.3 * light)
        ctx.fill(circle(center, radius), with: glow(center, radius, [Color(hex: "FFE9A0").opacity(0.7 * Double(light)), .clear]))
        let wick = CGPoint(x: at.x, y: at.y - height * 0.2)
        let tip = CGPoint(x: at.x + wave(flicker * 3) * width * 0.08, y: at.y - height * (0.24 + 0.3 * flame))
        var path = Path()
        path.move(to: tip)
        path.addQuadCurve(to: wick, control: CGPoint(x: at.x + width * 0.75 * flame, y: at.y - height * 0.28))
        path.addQuadCurve(to: tip, control: CGPoint(x: at.x - width * 0.75 * flame, y: at.y - height * 0.28))
        path.closeSubpath()
        ctx.fill(path, with: .linearGradient(Gradient(colors: [Color(hex: "FFF6C2"), Color(hex: "FF9A2E")]), startPoint: tip, endPoint: wick))
    }
}
