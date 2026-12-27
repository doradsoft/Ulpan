import SwiftUI

/// One round of the weather game. Keep in sync with Compose.
enum WeatherTask {
    case dress(Outfit), thermo(Thermo), plan(WeekPlan), iceCream(IceCream)

    var key: String {
        switch self {
        case .dress(let round): "\(round.sky):\(round.tray.map(\.rawValue).sorted())"
        case .thermo(let round): "\(round.question):\(round.target):\(round.start)"
        case .plan(let round): "\(round.plans.map(\.rawValue))"
        case .iceCream(let round): "\(round.degrees)"
        }
    }

    static func deal(level: Level) -> [WeatherTask] {
        func dress(_ sky: WeatherSky, _ needs: Int, _ extra: Int) -> WeatherTask {
            // Nobody goes out to the snow without a coat.
            let fits = sky == .snow ? [.coat] + sky.fits.filter { $0 != .coat }.shuffled() : sky.fits.shuffled()
            return .dress(Outfit(sky: sky, tray: (fits.prefix(needs) + sky.clash.shuffled().prefix(extra)).shuffled()))
        }
        switch level {
        case .baby:
            let skies = [WeatherSky.sun, .rain, .snow].shuffled()
            return [dress(skies[0], 1, 2), dress(skies[1], 1, 2), dress(skies[2], 2, 1), dress(skies[0], 2, 2)]
        case .big:
            let degree = Int.random(in: 3...34)
            return [.thermo(.set(degree % 5 == 0 ? degree + 1 : degree)), .plan(.deal(count: 3, numbers: false)),
                    .thermo(.change(from: Int.random(in: 8...16), by: Int.random(in: 6...12))), .thermo(Bool.random() ? .boil() : .body()),
                    .thermo(.change(from: Int.random(in: 22...30), by: -Int.random(in: 7...12)))]
        case .teen:
            let night = -Int.random(in: 2...7), day = Int.random(in: 2...6)
            return [.thermo(.change(from: night, by: -night + Int.random(in: 3...9))), .thermo(.abroad([0, 10, 20, 30].randomElement()!)),
                    .plan(.deal(count: 5, numbers: true)), .thermo(.change(from: day, by: -day - Int.random(in: 2...7)))]
        default:
            let skies = [dress(.rain, 3, 2), dress(.snow, 3, 2), dress(.wind, 2, 3), dress(.sun, 3, 2)].shuffled()
            let zones = Thermo.zoneRounds().map { WeatherTask.thermo($0) }
            return [skies[0], zones[0], .iceCream(.deal()), skies[1], zones[1]]
        }
    }
}

struct WeatherGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [WeatherTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealRounds(key: "WEATHER:\(s.level.rawValue)", signature: \.key) {
                    WeatherTask.deal(level: s.level)
                }
            }
        }
    }

    @ViewBuilder private func board(_ task: WeatherTask) -> some View {
        switch task {
        case .dress(let round): DressBoard(s: s, round: round, total: rounds.count).environment(\.layoutDirection, .leftToRight)
        case .thermo(let round): ThermoBoard(s: s, round: round, total: rounds.count).environment(\.layoutDirection, .leftToRight)
        case .plan(let round): PlanBoard(s: s, round: round, total: rounds.count).environment(\.layoutDirection, .leftToRight)
        case .iceCream(let round): IceCreamBoard(s: s, round: round, total: rounds.count).environment(\.layoutDirection, .leftToRight)
        }
    }
}

@ViewBuilder private func art(_ name: String, _ width: CGFloat, _ height: CGFloat? = nil) -> some View {
    if let image = Art.load("object_\(name)") {
        Image(uiImage: image).resizable().scaledToFit().frame(width: max(0, width), height: max(0, height ?? width))
    }
}

/// Temperatures in words.
enum Celsius {
    private static let units = ["", "ʔaχˈat", "ʃtˈej", "ʃalˈoʃ", "ʔˈaʁba", "χamˈeʃ", "ʃˈeʃ", "ʃˈeva", "ʃmˈone", "tˈeʃa", "ʔˈeseʁ"]
    private static let teens = ["ʔaχˈat", "ʃtˈejm", "ʃlˈoʃ", "ʔaʁbˈa", "χamˈeʃ", "ʃˈeʃ", "ʃvˈa", "ʃmˈone", "tʃˈa"]

    /// The IPA of 0 to 119 degrees, which are feminine. The words are joined by commas, so that the amount is one unit.
    private static func spoken(_ n: Int) -> String {
        var parts = [String]()
        if n >= 100 { parts.append("meʔˈa") }
        let rest = n % 100, and = parts.isEmpty ? "" : "ve"
        if n == 0 {
            parts.append("ʔˈefes")
        } else if rest > 20 && rest % 10 != 0 {
            parts.append("\(spokenTens[rest / 10]),ve\(rest % 10 == 2 ? "ʃtˈajim" : units[rest % 10])")
        } else if rest >= 20 {
            parts.append(and + spokenTens[rest / 10])
        } else if rest > 10 {
            parts.append("\(and)\(teens[rest - 11]),ʔesʁˈe")
        } else if rest > 0 {
            parts.append(and + (rest == 2 && n > 100 ? "ʃtˈajim" : units[rest]))
        }
        return parts.joined(separator: ",") + ",maʔalˈot"
    }

    static func degrees(_ n: Int) -> Reading {
        if n < 0 { return Reading("מי|נוס", "mˈi|nus") + degrees(-n) }
        if n == 1 { return Reading("מ|ע|לה א|חת", "ma|ʔa|lˈa ʔa|χˈat") }
        return Reading("\(n)\u{a0}מעלות", spoken(n))
    }

    /// A change of temperature, of two degrees or more.
    static func by(_ n: Int) -> Reading { Reading("ב־\(n)\u{a0}מעלות", "be,\(spoken(n))") }

    static func fahrenheit(_ celsius: Int) -> Int { celsius * 9 / 5 + 32 }

    /// The reading of a temperature that was written here.
    static func reading(of text: String) -> Reading? {
        let unit = " צלזיוס"
        if text.hasSuffix(unit) {
            guard let amount = reading(of: String(text.dropLast(unit.count))), let word = Reading.lookup("צלזיוס") else { return nil }
            return amount + word
        }
        if text == "מעלה אחת" || text == "מינוס מעלה אחת" { return degrees(text.hasPrefix("מינוס") ? -1 : 1) }
        let below = text.hasPrefix("מינוס "), rest = below ? String(text.dropFirst(6)) : text
        guard rest.hasSuffix("\u{a0}מעלות"), let n = Int(rest.dropLast(6)), (0...119).contains(n) else { return nil }
        return degrees(below ? -n : n)
    }
}

// MARK: - Dressing

/// What the boy can put on, in the order of drawing: every item is a layer over the one before.
enum Wear: Int, CaseIterable {
    case boots, sandals, sweater, coat, raincoat, scarf, gloves, sunglasses, sunhat, woolHat, bottle, umbrella

    var name: String {
        ["מגפיים", "סנדלים", "סוודר", "מעיל חם", "מעיל גשם", "צעיף", "כפפות", "משקפי שמש", "כובע שמש", "כובע צמר", "בקבוק מים", "מטרייה"][rawValue]
    }

    private var file: String { self == .woolHat ? "wool_hat" : "\(self)" }
    var layer: String { "wear_\(file)" }
    var item: String { "item_\(file)" }
}

enum WeatherSky: Int, CaseIterable {
    case sun, rain, snow, wind

    var name: String { ["חם מאוד בחוץ", "יורד גשם", "יורד שלג", "רוח קרירה"][rawValue] }
    var complaint: String { ["חם לי!", "אני נרטב!", "קר לי!", "קר לי!"][rawValue] }
    var face: String { self == .sun ? "child_hot" : "child_cold" }

    var fits: [Wear] {
        switch self {
        case .sun: [.sunhat, .bottle, .sandals, .sunglasses]
        case .rain: [.umbrella, .boots, .raincoat]
        case .snow: [.coat, .woolHat, .gloves, .scarf, .boots]
        case .wind: [.sweater, .scarf]
        }
    }

    var clash: [Wear] { self == .sun ? [.coat, .woolHat, .scarf, .gloves, .sweater] : [.sandals, .sunhat, .sunglasses] }
}

/// The boy stands at the door, and the player dresses him for the weather outside. Then he goes out.
struct Outfit {
    static let question = "מה לובשים?", done = "אפשר לצאת!"

    let sky: WeatherSky
    let tray: [Wear]
    private(set) var worn = [Wear]()

    init(sky: WeatherSky, tray: [Wear]) {
        self.sky = sky
        self.tray = tray
    }

    var needs: [Wear] { tray.filter { sky.fits.contains($0) } }

    /// Returns false when the boy does not want it in this weather, and true when he is ready to go out.
    mutating func wear(_ item: Wear) -> Bool? {
        guard !worn.contains(item) else { return nil }
        guard sky.fits.contains(item) else { return false }
        worn.append(item)
        return worn.count == needs.count ? true : nil
    }
}

/// The boy with a face and everything that he wears. The picture is 300 by 420.
private struct DressedChild: View {
    let face: String
    let worn: [Wear]
    let height: CGFloat

    var body: some View {
        ZStack {
            art("child", height * 300 / 420, height)
            art(face, height * 300 / 420, height)
            ForEach(worn.sorted { $0.rawValue < $1.rawValue }, id: \.self) { art($0.layer, height * 300 / 420, height) }
        }
    }
}

/// Goes from the door at 0 to the street at 1, with small hops.
private struct GoingOut: ViewModifier, Animatable {
    var way: CGFloat
    let distance: CGFloat

    var animatableData: CGFloat {
        get { way }
        set { way = newValue }
    }

    func body(content: Content) -> some View { content.offset(x: distance * way, y: -abs(sin(way * 12)) * (1 - way) * 14) }
}

private struct DressBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Outfit
    let total: Int
    @State private var began = Date()
    @State private var way: CGFloat = 0
    @State private var shake: CGFloat = 0
    @State private var missed: Wear?
    @State private var held: Wear?
    @State private var drag = CGSize.zero
    @State private var scene = CGRect.zero

    private static let door: CGFloat = 0.29, doorShape: CGFloat = 0.68

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                street(area.size)
                    .onAppear { scene = area.frame(in: .named("weather")) }
                    .onChange(of: area.frame(in: .named("weather"))) { _, frame in scene = frame }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24)).accessibilityElement(children: .contain).accessibilityIdentifier("doorstep")
            if !s.solved { tray.zIndex(1) }
        }
        .coordinateSpace(name: "weather")
        .onAppear {
            began = Date()
            if s.solved { way = 1 }
            s.begin(total: total, question: Outfit.question, source: "הסתכלו החוצה והלבישו את הילד", hint: true,
                    narration: [Reading.lookup(round.sky.name)].compactMap { $0 })
            s.onNumber = { index in if round.tray.indices.contains(index) { give(round.tray[index]) } }
        }
    }

    private func give(_ item: Wear) {
        guard !s.solved else { return }
        s.dismissHint()
        var next = round
        let result = next.wear(item)
        let dressed = next.worn.count > round.worn.count
        round = next
        switch result {
        case true?:
            missed = nil
            s.answer(true, completionName: Outfit.done)
            withAnimation(.easeInOut(duration: 1.5)) { way = 1 }
        case false?:
            missed = item
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
            s.answer(false, completionName: nil, missName: round.sky.complaint)
        case nil:
            if dressed {
                missed = nil
                s.reader.preview(item.name)
            }
        }
    }

    private func street(_ size: CGSize) -> some View {
        let sky = round.sky, solved = s.solved
        let tall = max(1, min(size.height * 0.9 - 62, size.width * 0.68)), wall = wallEnd(size)
        let unhappy = missed != nil && !solved
        return ZStack(alignment: .topLeading) {
            TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                Canvas { ctx, size in
                    let clock = CGFloat(time.date.timeIntervalSince(began))
                    weather(size, clock, in: &ctx)
                    door(size, in: &ctx)
                }
            }
            DressedChild(face: unhappy ? sky.face : solved || !round.worn.isEmpty ? "child_happy" : "child_calm", worn: solved ? round.needs : round.worn, height: tall)
                .modifier(Shake(amount: shake))
                .modifier(GoingOut(way: way, distance: size.width * (0.62 - Self.door)))
                .position(x: size.width * Self.door, y: size.height * 0.95 - tall / 2)
                .allowsHitTesting(false)
            TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                Canvas { ctx, size in
                    let clock = CGFloat(time.date.timeIntervalSince(began))
                    ctx.clip(to: Path(CGRect(x: wall, y: 0, width: max(0, size.width - wall), height: size.height)))
                    if sky == .rain { Outdoors.rain(size, clock, in: &ctx) }
                    if sky == .snow { Outdoors.snow(size, clock, in: &ctx) }
                }
            }
            .allowsHitTesting(false)
            Button { s.reader.preview(sky.name) } label: {
                Text(unhappy ? sky.complaint : sky.name).font(.custom("Assistant-ExtraLight", size: 22).weight(.bold)).foregroundStyle(Color.ink)
                    .padding(.horizontal, 14).padding(.vertical, 4)
                    .background(.white, in: RoundedRectangle(cornerRadius: 18))
                    .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: unhappy ? "D33A44" : "B8D4E3"), lineWidth: 3))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(sky.name) })).padding(10).accessibilityIdentifier("sky")
        }
        .frame(width: size.width, height: size.height)
    }

    private var tray: some View {
        ViewThatFits(in: .horizontal) {
            cards(108)
            cards(82)
            cards(56)
            cards(44)
        }
        .padding(8).frame(maxWidth: .infinity).background(Color(hex: "E8D8BC"), in: RoundedRectangle(cornerRadius: 20))
    }

    private func cards(_ side: CGFloat) -> some View {
        HStack(spacing: 8) {
            ForEach(round.tray, id: \.self) { card($0, side) }
        }
    }

    private func card(_ item: Wear, _ side: CGFloat) -> some View {
        let gone = round.worn.contains(item), shape = RoundedRectangle(cornerRadius: 18)
        let lit = s.hint && item == round.needs.first { !round.worn.contains($0) }
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("weather")).onChanged { value in
            if held != item { s.reader.preview(item.name) }
            held = item
            drag = value.translation
        }.onEnded { value in
            held = nil
            drag = .zero
            if scene.contains(value.location) { give(item) }
        }
        return Button { give(item) } label: {
            ZStack {
                shape.fill(.white)
                art(item.item, side * 0.84).carried(held == item, drag)
            }
            .frame(width: side, height: side).overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(item.name) }))
        .teaches("card", !s.solved && item == round.tray.first { !round.worn.contains($0) }, (0.5, 0.4), (0.5, -1.2))
        .modifier(Shake(amount: missed == item ? shake : 0)).zIndex(held == item ? 1 : 0)
        .opacity(gone ? 0 : 1).allowsHitTesting(!gone)
        .accessibilityHidden(gone).accessibilityLabel(item.name).accessibilityIdentifier("wear-\(item.rawValue)")
    }

    private func doorHeight(_ size: CGSize) -> CGFloat { max(1, min(size.height * 0.95 - 62, size.width * 0.75)) }

    /// Where the wall of the home ends and the street begins.
    private func wallEnd(_ size: CGSize) -> CGFloat { size.width * Self.door + doorHeight(size) * Self.doorShape * 0.66 }

    private func weather(_ size: CGSize, _ clock: CGFloat, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        switch round.sky {
        case .sun: Outdoors.draw(size, warm: 1, grey: 0, snow: 0, clock, in: &ctx)
        case .rain:
            Outdoors.draw(size, warm: 0.3, grey: 1, snow: 0, clock, in: &ctx)
            for x in [CGFloat(0.55), 0.86] {
                ctx.fill(Path(ellipseIn: CGRect(x: w * (x - 0.1), y: h * 0.88, width: w * 0.2, height: h * 0.05)), with: .color(Color(hex: "8FBBD9")))
                let ring = (clock * 0.9 + x).truncatingRemainder(dividingBy: 1)
                ctx.stroke(Path(ellipseIn: CGRect(x: w * (x - 0.05 * ring), y: h * (0.905 - 0.012 * ring), width: w * 0.1 * ring, height: h * 0.024 * ring)),
                           with: .color(.white.opacity(1 - ring)), lineWidth: 2)
            }
        case .snow: Outdoors.draw(size, warm: 0, grey: 0.8, snow: 1, clock, in: &ctx)
        case .wind:
            Outdoors.draw(size, warm: 0.35, grey: 0.45, snow: 0, clock, in: &ctx)
            Outdoors.gusts(size, clock, in: &ctx)
        }
    }

    /// The open door of the home, where the boy stands.
    private func door(_ size: CGSize, in ctx: inout GraphicsContext) {
        let tall = doorHeight(size), wide = tall * Self.doorShape, wall = wallEnd(size), floor = size.height * 0.95
        let left = size.width * Self.door - wide / 2, top = floor - tall
        ctx.fill(Path(CGRect(x: 0, y: 0, width: wall, height: floor)), with: .color(Color(hex: "F1DDBB")))
        ctx.fill(Path(CGRect(x: 0, y: floor, width: wall, height: size.height - floor)), with: .color(Color(hex: "D9C39C")))
        ctx.fill(Path(roundedRect: CGRect(x: left - wide * 0.06, y: top - wide * 0.06, width: wide * 1.12, height: tall + wide * 0.06), cornerRadius: wide * 0.05),
                 with: .color(Color(hex: "8A5A33")))
        ctx.fill(Path(CGRect(x: left, y: top, width: wide, height: tall)), with: .color(Color(hex: held == nil ? "FFE3A6" : "FFF3CF")))
        // The mezuzah on the doorpost.
        ctx.fill(Path(roundedRect: CGRect(x: left + wide * 1.012, y: top + tall * 0.3, width: wide * 0.036, height: tall * 0.1), cornerRadius: wide * 0.02),
                 with: .color(Color(hex: "E7C15A")))
    }
}

/// The sky, the ground and everything that falls or flies.
enum Outdoors {
    typealias Paint = (red: CGFloat, green: CGFloat, blue: CGFloat)

    static func paint(_ hex: Int) -> Paint { (CGFloat(hex >> 16 & 255) / 255, CGFloat(hex >> 8 & 255) / 255, CGFloat(hex & 255) / 255) }

    static func mix(_ a: Paint, _ b: Paint, _ part: CGFloat) -> Paint {
        let t = min(1, max(0, part))
        return (a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t)
    }

    static func color(_ p: Paint) -> Color { Color(red: Double(p.red), green: Double(p.green), blue: Double(p.blue)) }

    /// `warm` goes from 0 in the frost to 1 in the heat, and `grey` is the part of the clouds.
    static func draw(_ size: CGSize, warm: CGFloat, grey: CGFloat, snow: CGFloat, _ clock: CGFloat, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height, blue = paint(0x8FD3F4)
        let clear = warm < 0.5 ? mix(paint(0xA9CDE8), blue, warm * 2) : mix(blue, paint(0xFFD28A), warm * 5 - 4)
        let sky = Gradient(colors: [color(mix(clear, paint(0x8D9BAA), grey)), color(mix(paint(0xF3FAF6), paint(0xCBD3DA), grey))])
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(sky, startPoint: .zero, endPoint: CGPoint(x: 0, y: h * 0.72)))
        let light = 1 - grey * 1.6
        if light > 0 {
            let r = h * (0.05 + 0.05 * warm), sun = CGPoint(x: w * 0.8, y: h * 0.17)
            let glow = color(mix(paint(0xFFE48A), paint(0xFFA31A), warm)).opacity(Double(light))
            for i in 0..<12 {
                let angle = CGFloat(i) * .pi / 6 + clock * 0.244, near = r * 1.35, far = r * (1.55 + 0.5 * warm)
                var ray = Path()
                ray.move(to: CGPoint(x: sun.x + cos(angle) * near, y: sun.y + sin(angle) * near))
                ray.addLine(to: CGPoint(x: sun.x + cos(angle) * far, y: sun.y + sin(angle) * far))
                ctx.stroke(ray, with: .color(glow), style: StrokeStyle(lineWidth: r * 0.16, lineCap: .round))
            }
            ctx.fill(Path(ellipseIn: CGRect(x: sun.x - r, y: sun.y - r, width: r * 2, height: r * 2)), with: .color(glow))
        }
        if grey > 0.02 {
            for i in 0..<3 {
                let x = ((CGFloat(i) * 0.37 + clock * 0.008).truncatingRemainder(dividingBy: 1.3) - 0.15) * w
                for (dx, dy, part) in [(CGFloat(-0.06), CGFloat(0), CGFloat(0.05)), (0, -0.025, 0.065), (0.07, 0, 0.05)] {
                    let r = part * h * min(1, grey * 2), y = h * (0.1 + 0.06 * CGFloat(i % 2) + dy)
                    ctx.fill(Path(ellipseIn: CGRect(x: x + dx * h - r, y: y - r, width: r * 2, height: r * 2)), with: .color(Color(hex: "EDF1F5")))
                }
            }
        }
        let grass = mix(mix(paint(0x7FAE62), paint(0xB9B865), warm * 1.6 - 0.8), paint(0xF4F9FD), snow)
        ctx.fill(Path(ellipseIn: CGRect(x: -w * 0.2, y: h * 0.56, width: w * 0.9, height: h * 0.4)), with: .color(color(mix(grass, paint(0x4C7A4A), 0.16 * (1 - snow)))))
        ctx.fill(Path(CGRect(x: 0, y: h * 0.7, width: w, height: h * 0.3)), with: .color(color(grass)))
    }

    private static func scatter(_ i: Int, _ salt: CGFloat) -> CGFloat {
        abs(sin(CGFloat(i) * 12.9898 + salt) * 43758.547).truncatingRemainder(dividingBy: 1)
    }

    static func rain(_ size: CGSize, _ clock: CGFloat, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        for i in 0..<70 {
            let y = (scatter(i, 1) + clock * (0.9 + scatter(i, 3) * 0.4)).truncatingRemainder(dividingBy: 1)
            let start = CGPoint(x: (scatter(i, 2) * 1.1 - y * 0.06) * w, y: y * h)
            var drop = Path()
            drop.move(to: start)
            drop.addLine(to: CGPoint(x: start.x - h * 0.006, y: start.y + h * 0.045))
            ctx.stroke(drop, with: .color(Color(hex: "5B9BD0").opacity(0.75)), style: StrokeStyle(lineWidth: h * 0.006, lineCap: .round))
        }
    }

    static func snow(_ size: CGSize, _ clock: CGFloat, amount: CGFloat = 1, in ctx: inout GraphicsContext) {
        for i in 0..<Int(70 * amount) {
            let y = (scatter(i, 1) + clock * (0.1 + scatter(i, 3) * 0.08)).truncatingRemainder(dividingBy: 1)
            let r = size.height * (0.006 + 0.006 * scatter(i, 5)), x = (scatter(i, 2) + sin(clock + CGFloat(i)) * 0.015) * size.width
            ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y * size.height - r, width: r * 2, height: r * 2)), with: .color(.white))
        }
    }

    /// Leaves that fly across the street.
    static func gusts(_ size: CGSize, _ clock: CGFloat, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        for i in 0..<14 {
            let x = (scatter(i, 1) + clock * (0.22 + 0.16 * scatter(i, 4))).truncatingRemainder(dividingBy: 1.1)
            let y = 0.12 + 0.66 * scatter(i, 2) + sin(clock * 2.4 + CGFloat(i)) * 0.04
            let turn = CGAffineTransform(translationX: x * w, y: y * h).rotated(by: clock * 3.5 + CGFloat(i))
            let leaf = Path(ellipseIn: CGRect(x: -h * 0.018, y: -h * 0.009, width: h * 0.036, height: h * 0.018)).applying(turn)
            ctx.fill(leaf, with: .color(Color(hex: ["D9822B", "C75B2A", "E5B13A"][i % 3])))
        }
        for i in 0..<4 {
            let x = ((CGFloat(i) * 0.31 + clock * 0.35).truncatingRemainder(dividingBy: 1.4) - 0.3) * w, y = h * (0.2 + 0.13 * CGFloat(i))
            var line = Path()
            line.addLines([CGPoint(x: x, y: y), CGPoint(x: x + w * 0.2, y: y)])
            ctx.stroke(line, with: .color(.white.opacity(0.6)), style: StrokeStyle(lineWidth: h * 0.007, lineCap: .round))
        }
    }
}

// MARK: - The thermometer

/// Where the thermometer hangs. Its liquid changes everything around it.
enum ThermoPlace {
    case street, pot, bed

    var from: Int { self == .street ? -15 : self == .pot ? 0 : 35 }
    var to: Int { self == .street ? 40 : self == .pot ? 100 : 42 }
}

struct Thermo {
    static let setQuestion = "כוונו את המדחום", freezeQuestion = "הקפיאו את השלולית", mildQuestion = "עשו יום נעים", hotQuestion = "עשו יום חם"
    static let boilQuestion = "הרתיחו את המים", bodyQuestion = "הורידו את החום לחום גוף רגיל"
    static let noonQuestion = "כמה מעלות בצהריים?", nightQuestion = "כמה מעלות בלילה?"
    static let morning = "בבוקר:", nightBefore = "בלילה:", noon = "בצהריים:", warmed = "עד הצהריים התחמם", cooled = "עד הלילה התקרר"
    static let grandfather = "אצל סבא באמריקה:", fahrenheitWord = "פרנהייט", celsius = "צלזיוס"
    static let frozen = "המים קפאו", boils = "המים רותחים", feelsCold = "קר", feelsMild = "נעים", feelsHot = "חם", warmer = "חם יותר", colder = "קר יותר"
    /// From here on the weather is pleasant, and from `hot` on it is hot.
    static let mild = 15, hot = 28

    let question: String
    let place: ThermoPlace
    let target: ClosedRange<Int>
    let start: Int
    let done: String
    var card = [Reading]()
    var zones = false, both = false, marked = false
    private(set) var value: Int
    private var adjusted = false
    private(set) var guidance: NumericGuidance?

    init(_ question: String, _ place: ThermoPlace, _ target: ClosedRange<Int>, start: Int, done: String, card: [Reading] = [],
         zones: Bool = false, both: Bool = false, marked: Bool = false) {
        self.question = question
        self.place = place
        self.target = target
        self.start = start
        self.done = done
        self.card = card
        self.zones = zones
        self.both = both
        self.marked = marked
        value = start
    }

    private static func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

    static func zoneRounds() -> [Thermo] {
        Array([
            Thermo(freezeQuestion, .street, -15...0, start: 20, done: frozen, zones: true),
            Thermo(mildQuestion, .street, mild...(hot - 1), start: Bool.random() ? 2 : 36, done: feelsMild, zones: true),
            Thermo(hotQuestion, .street, hot...40, start: 6, done: feelsHot, zones: true),
        ].shuffled().prefix(2))
    }

    static func set(_ degree: Int) -> Thermo {
        let words = Celsius.degrees(degree)
        return Thermo(setQuestion, .street, degree...degree, start: degree > 15 ? 2 : 28, done: words.text, card: [words])
    }

    /// From the morning to noon it warms, and from noon to the night it cools.
    static func change(from: Int, by: Int) -> Thermo {
        let warms = by > 0, end = from + by
        let first = say(!warms ? noon : from < 0 ? nightBefore : morning) + Celsius.degrees(from)
        return Thermo(warms ? noonQuestion : nightQuestion, .street, end...end, start: from, done: Celsius.degrees(end).text,
                      card: [first, say(warms ? warmed : cooled) + Celsius.by(abs(by))], marked: true)
    }

    static func abroad(_ degree: Int) -> Thermo {
        Thermo(setQuestion, .street, degree...degree, start: degree > 15 ? 4 : 26, done: "\(Celsius.degrees(degree).text) \(celsius)",
               card: [say(grandfather), Celsius.degrees(Celsius.fahrenheit(degree)) + say(fahrenheitWord)], both: true)
    }

    static func boil() -> Thermo { Thermo(boilQuestion, .pot, 100...100, start: 20, done: boils) }
    static func body() -> Thermo { Thermo(bodyQuestion, .bed, 37...37, start: 40, done: Celsius.degrees(37).text) }

    var source: String {
        if both { return "אותו חום בשתי שיטות: פרנהייט משמאל וצלזיוס מימין" }
        switch place {
        case .bed: return "חום גוף רגיל הוא בערך 37 מעלות"
        case .pot: return "חממו את הסיר עד שהמים מבעבעים"
        case .street: return marked ? "החץ מראה איפה התחלנו" : "גררו את הנוזל במדחום למעלה או למטה"
        }
    }

    mutating func move(to degree: Int) {
        let next = min(place.to, max(place.from, degree))
        if next != value { adjusted = true }
        value = next
        guidance = nil
    }

    /// Free exploration has no guidance. Check a numeric target only when the player lets go.
    mutating func settle() {
        guard adjusted, !zones, target.lowerBound == target.upperBound else { return }
        guidance = NumericGuidance(value, target: target.lowerBound)
    }

    /// The liquid was let go. The round ends by itself on the right degree, and anywhere else the player only hears where it stands.
    var settled: Bool { target.contains(value) }

    var feeling: String { !zones ? Celsius.degrees(value).text : value < Self.mild ? Self.feelsCold : value < Self.hot ? Self.feelsMild : Self.feelsHot }
}

private struct ThermoBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Thermo
    let total: Int
    @State private var began = Date()

    var body: some View {
        let shown = s.solved && !round.settled ? round.target.lowerBound : round.value
        let guidance = s.solved ? nil : round.guidance
        VStack(spacing: 8) {
            if !round.card.isEmpty { card }
            HStack(spacing: 8) {
                GeometryReader { area in
                    TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                        ThermoScene(place: round.place, temperature: CGFloat(shown), clock: CGFloat(time.date.timeIntervalSince(began)), size: area.size)
                            .animation(.easeOut(duration: 0.25), value: shown)
                    }
                    .frame(width: area.size.width, height: area.size.height)
                }
                .clipShape(RoundedRectangle(cornerRadius: 24))
                .overlay(alignment: .bottom) {
                    if let guidance {
                        Text(guidance.display).font(.headline).foregroundStyle(.white)
                            .lineLimit(1).minimumScaleFactor(0.7)
                            .padding(.horizontal, 12).padding(.vertical, 5)
                            .background(Color(hex: "B43B26"), in: Capsule()).padding(6)
                            .allowsHitTesting(false)
                    }
                }
                .accessibilityHidden(true)
                GeometryReader { area in
                    Color.clear.modifier(ThermoScale(round: round, shown: CGFloat(shown), lit: s.hint && !s.solved))
                        .animation(.easeOut(duration: 0.12), value: shown)
                        .contentShape(Rectangle())
                        .teaches("thermometer", !s.solved, (0.5, 0.65), (0.5, 0.35), (0.5, 0.65))
                        .gesture(DragGesture(minimumDistance: 0).onChanged { value in
                            guard !s.solved else { return }
                            s.dismissHint()
                            round.move(to: ThermoScale.degree(at: value.location.y, area.size.height, round.place))
                        }.onEnded { _ in letGo() })
                }
                .frame(width: round.both ? 150 : 112)
                .accessibilityElement().accessibilityLabel("מדחום")
                .accessibilityValue(Celsius.degrees(shown).text + (guidance.map { ", " + $0.accessibility } ?? ""))
                .accessibilityIdentifier("thermometer")
            }
            if !s.solved { controls }
        }
        .onAppear {
            began = Date()
            s.begin(total: total, question: round.question, source: round.source, hint: true, narration: round.card)
        }
    }

    private func letGo() {
        guard !s.solved else { return }
        round.settle()
        if round.settled { s.answer(true, completionName: round.done) } else { s.reader.preview(round.feeling) }
    }

    private var card: some View {
        let shape = RoundedRectangle(cornerRadius: 18)
        return VStack(spacing: 0) {
            ForEach(round.card.indices, id: \.self) { i in
                Button { s.reader.preview(round.card[i]) } label: {
                    Text(round.card[i].text).font(.custom("Assistant-ExtraLight", size: 23).weight(.bold)).foregroundStyle(Color.ink).multilineTextAlignment(.center)
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.card[i]) })).accessibilityIdentifier("card-\(i)")
            }
        }
        .padding(.horizontal, 18).padding(.vertical, 6)
        .background(Color(hex: "FFF7DC"), in: shape).overlay(shape.stroke(Color(hex: "E7B84E"), lineWidth: 2))
        .environment(\.layoutDirection, .rightToLeft)
    }

    private var controls: some View {
        let step = round.zones || round.place == .pot ? 5 : 1
        return HStack(spacing: 10) {
            control(Thermo.colder, "colder", -step, "2F78C8", s.hint && round.value > round.target.upperBound)
            control(Thermo.warmer, "warmer", step, "D0492F", s.hint && round.value < round.target.lowerBound)
        }
        .frame(height: 58)
    }

    private func control(_ name: String, _ id: String, _ by: Int, _ color: String, _ next: Bool) -> some View {
        Button {
            guard !s.solved else { return }
            s.dismissHint()
            round.move(to: round.value + by)
            letGo()
        } label: {
            Text(name).font(.custom("Assistant-ExtraLight", size: 20).weight(.heavy)).foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.7)
                .frame(maxWidth: 190, maxHeight: .infinity).background(Color(hex: next ? "E79D13" : color), in: RoundedRectangle(cornerRadius: 18))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) })).accessibilityIdentifier(id)
    }
}

/// Glass, liquid, and one or two scales of degrees.
private struct ThermoScale: ViewModifier, Animatable {
    let round: Thermo
    var shown: CGFloat
    let lit: Bool

    var animatableData: CGFloat {
        get { shown }
        set { shown = newValue }
    }

    private static let top: CGFloat = 0.06, bottom: CGFloat = 0.82, bulb: CGFloat = 0.9

    static func degree(at y: CGFloat, _ height: CGFloat, _ place: ThermoPlace) -> Int {
        guard height > 0 else { return place.from }
        let part = (y - height * top) / (height * (bottom - top))
        return Int((CGFloat(place.to) - part * CGFloat(place.to - place.from)).rounded())
    }

    func body(content: Content) -> some View {
        content.overlay(Canvas { ctx, size in draw(size, in: &ctx) })
    }

    private func draw(_ size: CGSize, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height, place = round.place, middle = round.both ? w * 0.5 : w * 0.36
        let tube: CGFloat = 24, bulb: CGFloat = 23, low = CGPoint(x: middle, y: h * Self.bulb)
        func y(_ degree: CGFloat) -> CGFloat { h * (Self.top + (Self.bottom - Self.top) * (CGFloat(place.to) - degree) / CGFloat(place.to - place.from)) }
        func line(_ a: CGPoint, _ b: CGPoint, _ color: Color, _ width: CGFloat, round: Bool = false) {
            var path = Path()
            path.addLines([a, b])
            ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: round ? .round : .butt))
        }
        func disk(_ at: CGPoint, _ r: CGFloat, _ color: Color) {
            ctx.fill(Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)), with: .color(color))
        }
        let board = Path(roundedRect: CGRect(origin: .zero, size: size), cornerRadius: 24), ink = Color.ink, purple = Color(hex: "8A4B9E")
        ctx.fill(board, with: .color(.white))
        if round.zones {
            for (from, to, color) in [(place.from, Thermo.mild, "7FB6EA"), (Thermo.mild, Thermo.hot, "8CCB74"), (Thermo.hot, place.to, "F0806C")] {
                let left = middle + tube * 0.95, high = y(CGFloat(to)) + 1
                let area = CGRect(x: left, y: high, width: max(0, w - left - 10), height: max(0, y(CGFloat(from)) - high - 1))
                ctx.fill(Path(roundedRect: area, cornerRadius: 8), with: .color(Color(hex: color)))
            }
        }
        let head = CGPoint(x: middle, y: h * Self.top - tube * 0.2), glass = Color(hex: "B9C6D3")
        line(head, low, glass, tube + 6, round: true)
        disk(low, bulb + 3, glass)
        line(head, low, Color(hex: "F2F7FB"), tube, round: true)
        let heat = place == .street ? (shown + 2) / 26 : 1
        let liquid = Outdoors.color(Outdoors.mix(Outdoors.paint(0x2F78C8), Outdoors.paint(0xD9342B), heat))
        disk(low, bulb, liquid)
        line(CGPoint(x: middle, y: y(shown)), low, liquid, tube * 0.6)
        disk(CGPoint(x: middle - bulb * 0.4, y: low.y - bulb * 0.35), bulb * 0.2, .white.opacity(0.55))
        if !round.zones {
            let font = Font.custom("Assistant-ExtraLight", size: 15).weight(.bold)
            let small = place == .pot ? 5 : 1, large = place == .bed ? 1 : 10
            for degree in stride(from: place.from, through: place.to, by: small) {
                let long = degree % large == 0, x = middle + tube * 0.8, level = y(CGFloat(degree))
                line(CGPoint(x: x, y: level), CGPoint(x: x + (long ? 12 : degree % 5 == 0 ? 9 : 5), y: level), Color(hex: "4A5666"), long ? 2.5 : 1.2)
                guard long else { continue }
                ctx.draw(Text(verbatim: "\u{200E}\(degree)°").font(font).foregroundStyle(ink), at: CGPoint(x: x + 14, y: level), anchor: .leading)
                if round.both {
                    let left = middle - tube * 0.8
                    line(CGPoint(x: left, y: level), CGPoint(x: left - 12, y: level), purple, 2.5)
                    ctx.draw(Text(verbatim: "\(Celsius.fahrenheit(degree))°").font(font).foregroundStyle(purple), at: CGPoint(x: left - 14, y: level), anchor: .trailing)
                }
            }
            if round.both {
                let big = Font.custom("Assistant-ExtraLight", size: 18).weight(.bold)
                ctx.draw(Text(verbatim: "\u{200E}°F").font(big).foregroundStyle(purple), at: CGPoint(x: w * 0.14, y: low.y))
                ctx.draw(Text(verbatim: "\u{200E}°C").font(big).foregroundStyle(ink), at: CGPoint(x: w * 0.86, y: low.y))
            }
        }
        if round.marked {
            let tip = CGPoint(x: middle - tube * 0.75, y: y(CGFloat(round.start)))
            var arrow = Path()
            arrow.addLines([tip, CGPoint(x: tip.x - 14.4, y: tip.y - 9), CGPoint(x: tip.x - 14.4, y: tip.y + 9)])
            arrow.closeSubpath()
            ctx.fill(arrow, with: .color(Color(hex: "2E8B45")))
        }
        let grip = Color(hex: lit ? "E79D13" : "6B7783")
        ctx.fill(Path(roundedRect: CGRect(x: middle - tube * 0.75, y: y(shown) - 4, width: tube * 1.5, height: 8), cornerRadius: 4), with: .color(grip))
        if lit { ctx.stroke(board, with: .color(grip), lineWidth: 6) }
    }
}

/// What the temperature does: water freezes or boils, the snowman melts, and the boy changes his clothes.
private struct ThermoScene: View, Animatable {
    let place: ThermoPlace
    var temperature: CGFloat
    let clock: CGFloat
    let size: CGSize

    var animatableData: CGFloat {
        get { temperature }
        set { temperature = newValue }
    }

    private func part(_ value: CGFloat) -> CGFloat { min(1, max(0, value)) }

    var body: some View {
        ZStack {
            switch place {
            case .street: street
            case .pot: stove
            case .bed: bed
            }
        }
        .frame(width: size.width, height: size.height)
    }

    private var worn: [Wear] {
        let degree = Int(temperature.rounded())
        if degree <= 5 { return [.coat, .scarf, .woolHat, .gloves, .boots] }
        if degree < Thermo.mild { return [.coat] }
        if degree <= 19 { return [.sweater] }
        return degree < Thermo.hot ? [] : [.sunhat, .bottle, .sandals]
    }

    private var street: some View {
        let w = size.width, h = size.height, snow = part((3 - temperature) / 4), tree = min(h * 0.42, w * 0.5)
        // The snowman melts from the thaw on.
        let left = part(1 - (temperature - 1) / 7), man = min(h * 0.26, w * 0.34), tall = min(h * 0.5, w * 0.72)
        return ZStack {
            Canvas { ctx, size in
                Outdoors.draw(size, warm: part((temperature + 10) / 48), grey: snow * 0.8, snow: snow, clock, in: &ctx)
                puddle(size, in: &ctx)
            }
            art(temperature >= 12 ? "tree_green" : snow > 0.5 ? "tree_snow" : "tree_bare", tree).position(x: w * 0.17, y: h * 0.74 - tree / 2)
            if left > 0.05 {
                art("snowman", man).scaleEffect(x: 0.7 + 0.3 * left, y: left, anchor: .bottom).position(x: w * 0.8, y: h * 0.82 - man / 2)
            }
            if temperature > 14 {
                ForEach([CGFloat(0.72), 0.9], id: \.self) { x in
                    art("flower", h * 0.09).rotationEffect(.degrees(temperature > 34 ? 60 : Double(sin(clock + x * 9)) * 5), anchor: .bottom)
                        .position(x: w * x, y: h * 0.755)
                }
            }
            DressedChild(face: temperature < -8 ? "child_cold" : temperature > 35 ? "child_hot" : "child_happy", worn: worn, height: tall)
                .position(x: w * 0.47, y: h * 0.93 - tall / 2)
            if temperature < 1 {
                Canvas { ctx, size in Outdoors.snow(size, clock, amount: min(1, max(0.25, (1 - temperature) / 8)), in: &ctx) }
            }
        }
    }

    /// Water above zero, and ice from zero down.
    private func puddle(_ size: CGSize, in ctx: inout GraphicsContext) {
        let area = CGRect(x: size.width * 0.62, y: size.height * 0.86, width: size.width * 0.36, height: size.height * 0.1)
        if temperature > 0.5 {
            // It dries in the heat.
            let left = min(1, max(0.35, 1 - (temperature - 24) / 22)), ring = (clock * 0.4).truncatingRemainder(dividingBy: 1)
            func oval(_ part: CGFloat) -> Path {
                Path(ellipseIn: CGRect(x: area.midX - area.width * part / 2, y: area.midY - area.height * part / 2, width: area.width * part, height: area.height * part))
            }
            ctx.fill(oval(left), with: .color(Color(hex: "6FA9D2")))
            ctx.stroke(oval(0.6 * ring * left), with: .color(.white.opacity(Double(1 - ring) * 0.7)), lineWidth: 2)
        } else {
            ctx.fill(Path(ellipseIn: area), with: .color(Color(hex: "D9F0FB")))
            ctx.stroke(Path(ellipseIn: area), with: .color(Color(hex: "9CCBE6")), lineWidth: 3)
            for (x, y, long) in [(CGFloat(0.25), CGFloat(0.35), CGFloat(0.2)), (0.5, 0.6, 0.26), (0.62, 0.25, 0.14)] {
                var shine = Path()
                shine.addLines([CGPoint(x: area.minX + area.width * x, y: area.minY + area.height * y),
                                CGPoint(x: area.minX + area.width * (x + long), y: area.minY + area.height * (y - 0.16))])
                ctx.stroke(shine, with: .color(.white), style: StrokeStyle(lineWidth: 3, lineCap: .round))
            }
        }
    }

    private var stove: some View {
        let side = min(size.width * 0.86, size.height * 0.6), high = side * 260 / 320
        return ZStack {
            Canvas { ctx, size in fire(size, side, in: &ctx) }
            art("pot", side, high).position(x: size.width / 2, y: size.height * 0.76 - high / 2)
            Canvas { ctx, size in water(size, side, high, in: &ctx) }
        }
    }

    private func fire(_ size: CGSize, _ side: CGFloat, in ctx: inout GraphicsContext) {
        let base = size.height * 0.84, strength = 0.35 + 0.65 * temperature / 100
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(hex: "FBEFD9")))
        ctx.fill(Path(CGRect(x: 0, y: base, width: size.width, height: size.height - base)), with: .color(Color(hex: "59636F")))
        for i in -3...3 {
            let x = size.width / 2 + CGFloat(i) * side * 0.11, tall = side * 0.17 * strength * (0.85 + 0.15 * sin(clock * 11 + CGFloat(i) * 2))
            ctx.fill(Path(ellipseIn: CGRect(x: x - side * 0.04, y: base - tall, width: side * 0.08, height: tall)), with: .color(Color(hex: "FF9D2E")))
            ctx.fill(Path(ellipseIn: CGRect(x: x - side * 0.025, y: base - tall * 0.5, width: side * 0.05, height: tall * 0.5)), with: .color(Color(hex: "4FA3F0")))
        }
    }

    /// The water shows through a round window in the pot.
    private func water(_ size: CGSize, _ side: CGFloat, _ high: CGFloat, in ctx: inout GraphicsContext) {
        let r = side * 0.24, foot = size.height * 0.76, middle = CGPoint(x: size.width / 2, y: foot - high * 0.36)
        func disk(_ x: CGFloat, _ y: CGFloat, _ radius: CGFloat, _ color: Color) {
            ctx.fill(Path(ellipseIn: CGRect(x: x - radius, y: y - radius, width: radius * 2, height: radius * 2)), with: .color(color))
        }
        disk(middle.x, middle.y, r * 1.1, Color(hex: "59636F"))
        disk(middle.x, middle.y, r, Color(hex: "7CC4E8"))
        let heat = part((temperature - 40) / 60), steam = part((temperature - 60) / 40)
        for i in 0..<Int(18 * heat) {
            let speed = (0.5 + heat) * (0.7 + 0.05 * CGFloat(i % 7))
            let rise = (clock * speed + CGFloat(i) * 0.37).truncatingRemainder(dividingBy: 1)
            let x = sin(CGFloat(i) * 2.4) * 0.7 * r, y = r * (0.72 - 1.4 * rise)
            if x * x + y * y < r * r * 0.86 { disk(middle.x + x, middle.y + y, r * (0.05 + 0.03 * heat * CGFloat(1 + i % 3)), .white.opacity(0.85)) }
        }
        guard steam > 0 else { return }
        for i in 0..<6 {
            let rise = (clock * 0.45 + CGFloat(i) / 6).truncatingRemainder(dividingBy: 1)
            let x = size.width / 2 + side * (0.09 * CGFloat(i % 5 - 2) + 0.03 * sin(clock * 2 + CGFloat(i)))
            disk(x, foot - high * (0.66 + 0.6 * rise), side * (0.05 + 0.07 * rise), .white.opacity(Double(steam * (1 - rise)) * 0.8))
        }
    }

    /// The boy is ill in bed, and feels better when his temperature goes back to normal.
    private var bed: some View {
        let w = size.width, h = size.height, tall = min(h * 0.95, w * 1.15), degree = Int(temperature.rounded())
        return ZStack {
            LinearGradient(colors: [Color(hex: "DCE8F6"), Color(hex: "F4EFE6")], startPoint: .top, endPoint: .bottom)
            RoundedRectangle(cornerRadius: 26).fill(Color(hex: "9C6B3F")).frame(width: w * 0.88, height: h).position(x: w / 2, y: h * 0.68)
            RoundedRectangle(cornerRadius: 34).fill(.white).frame(width: w * 0.68, height: h * 0.4).position(x: w / 2, y: h * 0.46)
            DressedChild(face: degree >= 38 ? "child_hot" : degree < 36 ? "child_cold" : "child_happy", worn: [], height: tall)
                .position(x: w / 2, y: h * 0.52 + tall * 0.2)
            if let blanket = Art.load("object_blanket") {
                Image(uiImage: blanket).resizable().frame(width: w * 0.96, height: h * 0.4).position(x: w / 2, y: h * 0.8)
            }
        }
    }
}

// MARK: - The week

/// The forecast of one day: degrees, the chance of rain or snow in percent, and wind in kilometers an hour.
struct DayForecast {
    let min, max, rain, wind: Int
}

/// Something to do outside, that needs its own weather.
enum Outing: Int, CaseIterable {
    case kite, snowman, puddles, beach, picnic

    var name: String { ["להעיף עפיפון", "לבנות איש שלג", "לקפוץ בשלוליות", "לנסוע לים", "לערוך פיקניק"][rawValue] }
    var picture: String { ["kite", "snowman", "item_boots", "beach", "basket"][rawValue] }
    var sky: String { ["wind", "snow_cloud", "rain_cloud", "sun", "cloud"][rawValue] }

    func fits(_ day: DayForecast) -> Bool {
        switch self {
        case .kite: day.wind >= 30 && day.rain < 30
        case .snowman: day.max <= 2 && day.rain >= 50
        case .puddles: day.max > 2 && day.rain >= 50
        case .beach: day.max >= 30 && day.wind < 30
        case .picnic: (15...29).contains(day.max) && day.rain < 30 && day.wind < 30
        }
    }

    func forecast() -> DayForecast {
        func pick(_ range: ClosedRange<Int>, by step: Int = 1) -> Int { Int.random(in: range) * step }
        switch self {
        case .kite: return DayForecast(min: pick(10...13), max: pick(18...24), rain: pick(0...2, by: 5), wind: pick(7...9, by: 5))
        case .snowman: return DayForecast(min: -pick(3...6), max: pick(-1...1), rain: pick(16...19, by: 5), wind: pick(1...3, by: 5))
        case .puddles: return DayForecast(min: pick(5...8), max: pick(10...13), rain: pick(16...19, by: 5), wind: pick(2...4, by: 5))
        case .beach: return DayForecast(min: pick(22...25), max: pick(31...35), rain: 0, wind: pick(1...2, by: 5))
        case .picnic: return DayForecast(min: pick(12...15), max: pick(21...25), rain: pick(0...1, by: 5), wind: pick(1...2, by: 5))
        }
    }
}

/// The player reads the forecast of the week and puts every plan on the day that suits it. The plans and the days are in the same order.
struct WeekPlan {
    static let question = "מתי כדאי?"
    static let dayNames = ["יום א׳", "יום ב׳", "יום ג׳", "יום ד׳", "יום ה׳"]

    let plans, tray: [Outing]
    let days: [DayForecast]
    let numbers: Bool
    private(set) var placed = Set<Outing>()
    private(set) var picked: Outing?

    static func deal(count: Int, numbers: Bool) -> WeekPlan {
        let plans = Array(Outing.allCases.shuffled().prefix(count))
        return WeekPlan(plans: plans, tray: plans.shuffled(), days: plans.map { $0.forecast() }, numbers: numbers)
    }

    private init(plans: [Outing], tray: [Outing], days: [DayForecast], numbers: Bool) {
        self.plans = plans
        self.tray = tray
        self.days = days
        self.numbers = numbers
    }

    mutating func pick(_ plan: Outing) {
        if tray.contains(plan) && !placed.contains(plan) { picked = plan }
    }

    /// Returns false when the weather of the day does not suit the plan, and true when the whole week is planned.
    mutating func put(_ plan: Outing, day: Int) -> Bool? {
        guard !placed.contains(plan), !placed.contains(plans[day]) else { return nil }
        picked = nil
        guard plan.fits(days[day]) else { return false }
        placed.insert(plan)
        return placed.count == plans.count ? true : nil
    }
}

private struct DayFrames: PreferenceKey {
    static let defaultValue = [Int: CGRect]()
    static func reduce(value: inout [Int: CGRect], nextValue: () -> [Int: CGRect]) { value.merge(nextValue()) { $1 } }
}

private struct PlanBoard: View {
    @ObservedObject var s: GameSession
    @State var round: WeekPlan
    let total: Int
    @State private var held: Outing?
    @State private var drag = CGSize.zero
    @State private var over: Int?
    @State private var missed: Outing?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var hinted: Outing? {
        guard s.hint else { return nil }
        return round.picked ?? round.tray.first { !round.placed.contains($0) }
    }

    var body: some View {
        VStack(spacing: 8) {
            ForEach(round.days.indices, id: \.self) { day($0) }
            if !s.solved { tray.zIndex(1) }
        }
        .coordinateSpace(name: "week")
        .onPreferenceChange(DayFrames.self) { frames = $0 }
        .onAppear {
            s.begin(total: total, question: WeekPlan.question,
                    source: round.numbers ? "עפיפון: רוח חזקה בלי גשם · פיקניק: יום נעים ויבש · איש שלג: שלג וקרוב לאפס" : "התאימו לכל יום את מה שכדאי לעשות בו", hint: true)
            s.onNumber = { index in if round.tray.indices.contains(index) { pick(round.tray[index]) } }
        }
    }

    private func pick(_ plan: Outing) {
        guard !s.solved else { return }
        round.pick(plan)
        s.reader.preview(plan.name)
    }

    private func give(_ plan: Outing, _ day: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        var next = round
        let result = next.put(plan, day: day)
        let landed = next.placed.count > round.placed.count
        withAnimation(.spring(response: 0.4, dampingFraction: 0.45)) { round = next }
        switch result {
        case true?: s.answer(true, completionName: plan.name)
        case false?:
            missed = plan
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: plan.name)
        case nil: if landed { s.reader.preview(plan.name) }
        }
    }

    private func figure(_ text: String, _ color: Color, _ size: CGFloat) -> some View {
        Text(verbatim: "\u{200E}\(text)").font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).lineLimit(1).minimumScaleFactor(0.7)
    }

    private func measure(_ text: String, _ picture: String, _ unit: String? = nil) -> some View {
        VStack(spacing: 0) {
            art(picture, 20)
            figure(text, .ink, 17)
            if let unit { Text(unit).font(.custom("Assistant-ExtraLight", size: 11)).foregroundStyle(Color(hex: "5C6675")) }
        }
        .frame(maxWidth: .infinity)
    }

    private func day(_ day: Int) -> some View {
        let plan = round.plans[day], full = s.solved || round.placed.contains(plan), name = WeekPlan.dayNames[day], forecast = round.days[day]
        let lit = !full && (over == day || hinted == plan || round.picked != nil), shape = RoundedRectangle(cornerRadius: 18)
        return Button { if let picked = round.picked { give(picked, day) } else { s.reader.preview(name) } } label: {
            HStack(spacing: 8) {
                Text(name).font(.custom("Assistant-ExtraLight", size: 20).weight(.bold)).foregroundStyle(Color.ink).lineLimit(1).frame(maxWidth: .infinity, alignment: .leading)
                if !round.numbers { art(plan.sky, 64) }
                VStack(spacing: 0) {
                    figure("\(forecast.max)°", Color(hex: "C63D2F"), round.numbers ? 24 : 34)
                    if round.numbers { figure("\(forecast.min)°", Color(hex: "2F69A8"), 18) }
                }
                .frame(maxWidth: .infinity)
                if round.numbers {
                    measure("\(forecast.rain)%", "umbrella")
                    measure("\(forecast.wind)", "wind", "קמ״ש")
                }
                ZStack {
                    Circle().fill(.white).overlay(Circle().strokeBorder(Color(hex: lit ? "E79D13" : "B8D4E3"), lineWidth: 2))
                    if full { art(plan.picture, 42).transition(.scale(scale: 0.1)) } else { figure("?", Color(hex: "5C6675"), 26) }
                }
                .frame(width: 56, height: 56)
            }
            .environment(\.layoutDirection, .rightToLeft)
            .padding(.horizontal, 12).frame(maxWidth: 720, maxHeight: .infinity)
            .background(Color(hex: full ? "DDF0DA" : "E9F4FA"), in: shape)
            .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : full ? "7DB874" : "B8D4E3"), lineWidth: lit ? 4 : 2))
            .contentShape(shape)
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) })).disabled(s.solved)
        .background(GeometryReader { area in Color.clear.preference(key: DayFrames.self, value: [day: area.frame(in: .named("week"))]) })
        .accessibilityElement().accessibilityAddTraits(.isButton)
        .accessibilityLabel("\(name), \(forecast.min) עד \(forecast.max) מעלות, סיכוי לגשם \(forecast.rain) אחוז, רוח \(forecast.wind) קמ״ש")
        .accessibilityIdentifier("day-\(day)")
    }

    private var tray: some View {
        ViewThatFits(in: .horizontal) {
            cards(84)
            cards(60)
            cards(46)
        }
        .padding(8).frame(maxWidth: .infinity).background(Color(hex: "E8D8BC"), in: RoundedRectangle(cornerRadius: 20))
    }

    private func cards(_ side: CGFloat) -> some View {
        HStack(spacing: 8) {
            ForEach(round.tray, id: \.self) { card($0, side) }
        }
    }

    private func card(_ plan: Outing, _ side: CGFloat) -> some View {
        let gone = round.placed.contains(plan), lit = plan == round.picked || plan == hinted, shape = RoundedRectangle(cornerRadius: 18)
        func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("week")).onChanged { value in
            if held != plan { s.reader.preview(plan.name) }
            held = plan
            drag = value.translation
            over = under(value.location)
        }.onEnded { value in
            held = nil
            drag = .zero
            over = nil
            if let day = under(value.location) { give(plan, day) }
        }
        return Button { pick(plan) } label: {
            ZStack {
                shape.fill(.white)
                art(plan.picture, side * 0.8).carried(held == plan, drag)
            }
            .frame(width: side, height: side).overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(plan.name) }))
        .teaches("card", !s.solved && plan == round.tray.first { !round.placed.contains($0) }, (0.5, 0.4), (0.5, -1.2))
        .modifier(Shake(amount: missed == plan ? shake : 0)).zIndex(held == plan ? 1 : 0)
        .opacity(gone ? 0 : 1).allowsHitTesting(!gone)
        .accessibilityHidden(gone).accessibilityLabel(plan.name).accessibilityIdentifier("plan-\(plan.rawValue)")
    }
}
