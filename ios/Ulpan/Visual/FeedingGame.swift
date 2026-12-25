import SwiftUI

/// The tables of the restaurant, from right to left. Keep in sync with Compose.
enum Diet: Int, CaseIterable {
    case plants, meat, all

    var name: String {
        switch self {
        case .plants: "אוכלי צמחים"
        case .meat: "אוכלי בשר"
        case .all: "אוכלי כול"
        }
    }

    var menu: [String] {
        switch self {
        case .plants: ["object_herb", "object_carrot", "organism_wheat"]
        case .meat: ["object_fish", "object_meat", "object_mouse"]
        case .all: ["object_grapes", "object_worm", "object_egg"]
        }
    }
}

/// A guest and what it usually eats in nature. Every species belongs to one table without doubt.
struct Guest: Hashable {
    let id, name: String
    let diet: Diet
    let foods: [String]
    let picture: String
    /// Whether a drawing of its teeth tells the diet. Only land mammals with typical teeth qualify.
    let teeth: Bool

    init(_ id: String, _ name: String, _ diet: Diet, _ foods: [String], picture: String? = nil, teeth: Bool = false) {
        self.id = id
        self.name = name
        self.diet = diet
        self.foods = foods
        self.picture = picture ?? "object_\(id)"
        self.teeth = teeth
    }

    static func == (a: Guest, b: Guest) -> Bool { a.id == b.id }
    func hash(into hasher: inout Hasher) { hasher.combine(id) }

    static let every: [Guest] = [
        Guest("cow", "פרה", .plants, ["object_herb", "object_sprout", "organism_wheat"], teeth: true),
        Guest("sheep", "כבש", .plants, ["object_sprout", "object_herb", "object_flower"], teeth: true),
        Guest("goat", "עז", .plants, ["object_herb", "object_flower", "object_sprout"], teeth: true),
        Guest("horse", "סוס", .plants, ["object_sprout", "object_apple", "organism_wheat"], picture: "organism_horse", teeth: true),
        Guest("camel", "גמל", .plants, ["object_herb", "organism_prickly_pear", "object_sprout"], teeth: true),
        Guest("deer", "אייל", .plants, ["object_herb", "object_sprout", "object_flower"], teeth: true),
        Guest("rabbit", "ארנב", .plants, ["object_sprout", "object_carrot", "object_herb"]),
        Guest("zebra", "זברה", .plants, ["object_sprout", "object_herb", "organism_wheat"]),
        Guest("elephant", "פיל", .plants, ["object_herb", "object_banana", "object_sprout"]),
        Guest("lion", "אריה", .meat, ["object_meat", "object_chicken"], picture: "organism_lion", teeth: true),
        Guest("leopard", "נמר", .meat, ["object_meat", "object_chicken"], teeth: true),
        Guest("tiger", "טיגריס", .meat, ["object_meat", "object_fish", "object_chicken"], teeth: true),
        Guest("eagle", "עיט", .meat, ["object_fish", "object_mouse", "object_snake"]),
        Guest("owl", "ינשוף", .meat, ["object_mouse", "object_lizard"], picture: "organism_owl"),
        Guest("shark", "כריש", .meat, ["object_fish", "organism_squid", "organism_octopus"], picture: "organism_shark"),
        Guest("dolphin", "דולפין", .meat, ["object_fish", "organism_squid", "organism_octopus"], picture: "organism_dolphin"),
        Guest("snake", "נחש", .meat, ["object_mouse", "object_egg", "object_lizard"]),
        Guest("crocodile", "תנין", .meat, ["object_fish", "object_meat", "object_chicken"]),
        Guest("pig", "חזיר", .all, ["object_corn", "object_worm", "object_mushroom"], teeth: true),
        Guest("badger", "גירית", .all, ["object_worm", "object_grapes", "object_corn"], teeth: true),
        Guest("raccoon", "דביבון", .all, ["object_corn", "object_egg", "object_fish"], teeth: true),
        Guest("hedgehog", "קיפוד", .all, ["object_worm", "organism_snail", "object_apple"]),
        Guest("rooster", "תרנגול", .all, ["organism_wheat", "object_worm", "organism_ant"], picture: "organism_rooster"),
        Guest("duck", "ברווז", .all, ["object_sprout", "organism_snail", "organism_wheat"], picture: "organism_duck"),
        Guest("monkey", "קוף", .all, ["object_banana", "organism_ant", "object_herb"], picture: "organism_monkey"),
    ]
}

/// The rules of one sitting, kept apart from the view.
struct Sitting {
    static let seatQuestion = "הושיבו כל חיה ליד השולחן שלה"
    static let teethQuestion = "מה אוכלת החיה? הסתכלו בשיניים"

    let tray: [Guest]
    /// The guests come in disguise and only their teeth show.
    let masked: Bool
    private(set) var seated = [Guest]()
    private(set) var picked: Guest?

    init(tray: [Guest], masked: Bool) {
        self.tray = tray
        self.masked = masked
    }

    var question: String { masked ? Self.teethQuestion : Self.seatQuestion }
    var source: String { masked ? "שיניים שטוחות טוחנות צמחים, וניבים חדים אוכלים בשר" : "מה כל חיה אוכלת בטבע?" }

    mutating func pick(_ guest: Guest) {
        if tray.contains(guest) && !seated.contains(guest) { picked = guest }
    }

    /// Returns false at the wrong table, and true when everybody eats.
    mutating func seat(_ guest: Guest, _ diet: Diet) -> Bool? {
        guard tray.contains(guest), !seated.contains(guest) else { return nil }
        picked = nil
        guard guest.diet == diet else { return false }
        seated.append(guest)
        return seated.count == tray.count ? true : nil
    }

    /// Four sittings. From the third one BIG has only the teeth to go by.
    static func deal(level: Level) -> [Sitting] {
        var used = Set<Guest>()
        return (0..<4).map { index in
            let masked = level == .big && index >= 2
            // Teeth of an animal that was already seen are still a riddle.
            if level == .big && index == 2 { used.removeAll() }
            let size = masked ? 4 : level == .big ? 6 : index < 2 ? 4 : 5
            let pool = Guest.every.filter { !used.contains($0) && ($0.teeth || !masked) }.shuffled()
            // Every table gets a guest. The rest come by chance, so counting does not give the last one away.
            let first = Diet.allCases.map { diet in
                pool.first { $0.diet == diet } ?? Guest.every.filter { $0.diet == diet }.randomElement()!
            }
            let dealt = first + pool.filter { !first.contains($0) }.prefix(size - first.count)
            used.formUnion(dealt)
            return Sitting(tray: dealt.shuffled(), masked: masked)
        }
    }
}

struct FeedingGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [Sitting]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                Restaurant(s: s, sitting: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "ANIMAL_DIET:\(s.level.rawValue)",
                                               signature: { $0.map { $0.tray.map(\.id).joined(separator: ",") }.joined(separator: ";") }) {
                    Sitting.deal(level: s.level)
                }
            }
        }
    }
}

/// Where one table stands. `area` takes the taps, and `top` is the edge of the table.
private struct TablePlace {
    let area: CGRect
    let top, board, zone: CGFloat

    static func all(in size: CGSize) -> [Diet: TablePlace] {
        // On a phone the meat table stands behind the other two, so all of them can be larger.
        let tall = size.height > size.width * 1.15
        let width = size.width / (tall ? 2 : 3), zone = tall ? size.height / 2 : size.height
        let board = min(width * 0.94, size.height * (tall ? 0.36 : 0.62))
        var places = [Diet: TablePlace]()
        for diet in Diet.allCases {
            let behind = tall && diet == .meat
            let center = behind ? size.width / 2 : tall ? width * (diet == .plants ? 1.5 : 0.5) : width * (2.5 - CGFloat(diet.rawValue))
            let ceiling = tall && !behind ? zone : 0
            places[diet] = TablePlace(area: CGRect(x: center - width / 2, y: ceiling, width: width, height: zone),
                                      top: tall ? ceiling + zone * (behind ? 0.58 : 0.46) : size.height * 0.6, board: board, zone: zone)
        }
        return places
    }
}

private struct Restaurant: View {
    @ObservedObject var s: GameSession
    @State var sitting: Sitting
    let total: Int
    @State private var held: Guest?
    @State private var drag = CGSize.zero
    @State private var missed: Guest?
    @State private var shake: CGFloat = 0
    @State private var tables = [Diet: CGRect]()

    private var hinted: Guest? {
        guard s.hint else { return nil }
        return sitting.picked ?? sitting.tray.first { !sitting.seated.contains($0) }
    }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in scene(area.size) }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved { queue.zIndex(1) }
        }
        .coordinateSpace(name: "restaurant").modifier(HasCards { sitting.tray.flatMap { [sitting.seated.contains($0), sitting.picked == $0] } })
        // The tables stand in the same places on both platforms.
        .environment(\.layoutDirection, .leftToRight)
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: sitting.question, source: sitting.source, hint: true)
            s.onNumber = { index in
                if sitting.tray.indices.contains(index) { pick(sitting.tray[index]) }
            }
        }
    }

    private func pick(_ guest: Guest) {
        guard !s.solved else { return }
        sitting.pick(guest)
        // Naming a guest in disguise would give its table away.
        if !sitting.masked { s.reader.preview(guest.name) }
    }

    private func give(_ guest: Guest, _ diet: Diet) {
        guard !s.solved, !sitting.seated.contains(guest) else { return }
        s.dismissHint()
        let before = sitting.seated.count
        var next = sitting
        let result = next.seat(guest, diet)
        withAnimation(.spring(response: 0.4, dampingFraction: 0.55)) { sitting = next }
        switch result {
        case true?: s.answer(true, completionName: guest.name)
        case false?:
            missed = guest
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: sitting.masked ? nil : guest.name)
        case nil: if next.seated.count > before { s.reader.preview(guest.name) }
        }
    }

    private func scene(_ size: CGSize) -> some View {
        let places = TablePlace.all(in: size)
        return ZStack {
            Canvas { ctx, size in FeedingArt.meadow(size, in: &ctx) }.allowsHitTesting(false)
            ForEach(Diet.allCases, id: \.self) { diet in
                let place = places[diet]!
                let here = (s.solved && sitting.seated.count < sitting.tray.count ? sitting.tray : sitting.seated).filter { $0.diet == diet }
                // The guests sit side by side behind their table and squeeze together when there are many.
                let side = min(place.area.width * 0.46, place.zone * 0.34) * (here.count > 2 ? 0.82 : 1)
                let gap = min(side, place.area.width * 0.96 / CGFloat(max(1, here.count)))
                ForEach(Array(here.enumerated()), id: \.element) { index, guest in
                    eater(guest, side: side)
                        .position(x: place.area.midX + gap * (CGFloat(here.count - 1) / 2 - CGFloat(index)), y: place.top - side * 0.42)
                }
                table(diet, foods: here.last?.foods ?? diet.menu, width: place.board)
                    .position(x: place.area.midX, y: place.top - 6 + place.board * 0.31).allowsHitTesting(false)
                Button {
                    if let guest = sitting.picked {
                        give(guest, diet)
                    } else {
                        s.reader.preview(diet.name)
                    }
                } label: {
                    Color.clear.frame(width: place.area.width, height: place.area.height).contentShape(Rectangle())
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(diet.name) })).modifier(Placed(space: "restaurant") { tables[diet] = $0 }).disabled(s.solved)
                .accessibilityLabel(diet.name).accessibilityIdentifier("table-\(diet.rawValue)")
                .position(x: place.area.midX, y: place.area.midY)
            }
        }
        .accessibilityElement(children: .contain).accessibilityIdentifier("restaurant-scene")
    }

    /// A guest at its table. It bobs while it eats.
    private func eater(_ guest: Guest, side: CGFloat) -> some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { time in
            let beat = time.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 0.9) / 0.9 * 2 * .pi
            picture(guest.picture, side * 0.94).offset(y: CGFloat(sin(beat + Double(guest.id.count))) * side * 0.025)
        }
        .frame(width: side, height: side)
        .transition(.scale(scale: 0.6).combined(with: .opacity))
        .allowsHitTesting(false)
        .accessibilityElement(children: .ignore).accessibilityLabel(guest.name).accessibilityIdentifier("eater-\(guest.id)")
    }

    @ViewBuilder private func picture(_ name: String, _ side: CGFloat) -> some View {
        if let image = Art.load(name) {
            Image(uiImage: image).resizable().scaledToFit().frame(width: side, height: side)
        }
    }

    /// A round table with a sign, and on it the dishes in `foods`.
    private func table(_ diet: Diet, foods: [String], width: CGFloat) -> some View {
        let strong = hinted?.diet == diet, lit = sitting.picked != nil && !s.solved || strong
        return ZStack {
            Canvas { ctx, size in FeedingArt.table(diet, size, lit: lit, strong: strong, in: &ctx) }
            HStack(spacing: width * 0.03) {
                ForEach(foods, id: \.self) { picture($0, width * 0.235) }
            }
            .id(foods).transition(.scale(scale: 0.5).combined(with: .opacity))
            .position(x: width / 2, y: width * 0.14)
            Text(diet.name).font(.custom("Assistant-ExtraLight", size: min(24, max(12, width * 0.095))).weight(.bold))
                .foregroundStyle(Color.ink).lineLimit(1).fixedSize()
                .padding(.horizontal, 8).padding(.vertical, 2)
                .background(Color.paper, in: RoundedRectangle(cornerRadius: 10))
                .position(x: width / 2, y: width * 0.46)
        }
        .frame(width: width, height: width * 0.62)
        .accessibilityHidden(true)
    }

    /// The guests wait in line. They are dragged to a table, or tapped and then seated.
    private var queue: some View {
        ViewThatFits(in: .horizontal) {
            lines(columns: sitting.tray.count, side: 100)
            // More than four guests stand in two lines on a phone.
            lines(columns: sitting.tray.count > 4 ? 3 : sitting.tray.count, side: sitting.tray.count > 4 ? 84 : 76)
        }
        .padding(8)
        .frame(maxWidth: .infinity)
        .background(Color(hex: "E8D8BC"), in: RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "C9AE80"), lineWidth: 2).allowsHitTesting(false))
    }

    private func lines(columns: Int, side: CGFloat) -> some View {
        VStack(spacing: 6) {
            ForEach(Array(stride(from: 0, to: sitting.tray.count, by: columns)), id: \.self) { start in
                HStack(spacing: 6) {
                    ForEach(sitting.tray[start..<min(start + columns, sitting.tray.count)], id: \.self) { card($0, side: side) }
                }
                .zIndex(held.map { sitting.tray[start..<min(start + columns, sitting.tray.count)].contains($0) } == true ? 1 : 0)
            }
        }
    }

    /// The nearest table, with its middle.
    private func under(_ point: CGPoint) -> (diet: Diet, middle: CGPoint)? {
        tables.min { hypot($0.value.midX - point.x, $0.value.midY - point.y) < hypot($1.value.midX - point.x, $1.value.midY - point.y) }
            .map { (diet: $0.key, middle: CGPoint(x: $0.value.midX, y: $0.value.midY)) }
    }

    private func card(_ guest: Guest, side: CGFloat) -> some View {
        let gone = sitting.seated.contains(guest), lit = guest == sitting.picked || guest == hinted
        let shape = RoundedRectangle(cornerRadius: 18)
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("restaurant")).onChanged { value in
            if held != guest {
                s.pairs.lift()
                if !sitting.masked { s.reader.preview(guest.name) }
            }
            held = guest
            drag = value.translation
            let at = value.translation.height < -side * 0.4 ? under(value.location) : nil
            s.pairs.over("restaurant", at?.middle ?? .zero)
        }.onEnded { value in
            held = nil
            drag = .zero
            guard value.translation.height < -side * 0.4 else { return }
            if let at = under(value.location) { s.pairs.drop("restaurant", at.middle) { give(guest, at.diet) } }
        }
        return Button {
            s.pairs.tap("restaurant", read: { if !sitting.masked { s.reader.preview(guest.name) } }, drop: { point in if let at = under(point) { give(guest, at.diet) } }, otherwise: { pick(guest) })
        } label: {
            ZStack {
                shape.fill(.white)
                if sitting.masked {
                    Canvas { ctx, size in FeedingArt.mouth(guest.diet, size, in: &ctx) }.carried(held == guest, drag)
                } else {
                    picture(guest.picture, side * 0.78).carried(held == guest, drag)
                }
            }
            .frame(width: side, height: side)
            .overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color(hex: "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { if !sitting.masked { s.reader.preview(guest.name) } }))
        .teaches("card", !s.solved && guest == sitting.tray.first { !sitting.seated.contains($0) }, (0.5, 0.4), (0.5, -1.2))
        .modifier(GuestShake(amount: missed == guest ? shake : 0))
        .zIndex(held == guest ? 1 : 0)
        .opacity(gone ? 0 : 1).allowsHitTesting(!gone)
        .accessibilityLabel(sitting.masked ? "אורח מסתורי \((sitting.tray.firstIndex(of: guest) ?? 0) + 1)" : guest.name)
        .accessibilityIdentifier("guest-\(guest.id)")
    }
}

private struct GuestShake: GeometryEffect {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func effectValue(size: CGSize) -> ProjectionTransform {
        ProjectionTransform(CGAffineTransform(translationX: CGFloat(sin(Double(amount) * 22)) * 10 * amount, y: 0))
    }
}

/// The drawings match Compose.
private enum FeedingArt {
    private static func ellipse(_ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: x, y: y, width: width, height: height))
    }

    private static func circle(_ x: CGFloat, _ y: CGFloat, _ radius: CGFloat) -> Path { ellipse(x - radius, y - radius, radius * 2, radius * 2) }

    /// A clearing with strings of lanterns.
    static func meadow(_ size: CGSize, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(
            Gradient(colors: [Color(hex: "FFE3B3"), Color(hex: "FFF6DE")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h * 0.5)))
        ctx.fill(circle(w * 0.5, h * 0.4, min(w, h) * 0.13), with: .color(Color(hex: "FFC766")))
        ctx.fill(ellipse(-w * 0.2, h * 0.34, w * 0.8, h * 0.5), with: .color(Color(hex: "C9D98C")))
        ctx.fill(ellipse(w * 0.42, h * 0.36, w * 0.85, h * 0.5), with: .color(Color(hex: "B4CC78")))
        ctx.fill(Path(CGRect(x: 0, y: h * 0.5, width: w, height: h * 0.5)), with: .linearGradient(
            Gradient(colors: [Color(hex: "9CC267"), Color(hex: "7BAA50")]), startPoint: CGPoint(x: 0, y: h * 0.5), endPoint: CGPoint(x: 0, y: h)))
        for i in 0..<14 {
            // Tufts of grass.
            let x = w * (CGFloat(i) * 0.273 + 0.05).truncatingRemainder(dividingBy: 1)
            let y = h * (0.56 + 0.4 * (CGFloat(i) * 0.417).truncatingRemainder(dividingBy: 1))
            for lean in -1...1 {
                var blade = Path()
                blade.move(to: CGPoint(x: x, y: y))
                blade.addLine(to: CGPoint(x: x + CGFloat(lean) * h * 0.012, y: y - h * 0.03))
                ctx.stroke(blade, with: .color(Color(hex: "5E8F3C")), lineWidth: h * 0.005)
            }
        }
        var rope = Path()
        rope.move(to: CGPoint(x: 0, y: h * 0.03))
        for i in 1...3 {
            rope.addQuadCurve(to: CGPoint(x: w * CGFloat(i) / 3, y: h * 0.03), control: CGPoint(x: w * (CGFloat(i) - 0.5) / 3, y: h * 0.13))
        }
        ctx.stroke(rope, with: .color(Color(hex: "7A5A38")), lineWidth: h * 0.006)
        let colors = ["E4573D", "F2B233", "3D9A8B"]
        for i in 0..<12 {
            let t = (CGFloat(i % 4) + 0.5) / 4
            let x = w * (CGFloat(i / 4) + t) / 3, y = h * (0.05 + 0.2 * t * (1 - t))
            ctx.fill(circle(x, y, h * 0.032), with: .color(Color(hex: "FFE9A0").opacity(0.33)))
            ctx.fill(circle(x, y, h * 0.016), with: .color(Color(hex: colors[i % 3])))
        }
    }

    static func table(_ diet: Diet, _ size: CGSize, lit: Bool, strong: Bool, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        let cloth = Color(hex: ["6FAE57", "D9604A", "E5A93B"][diet.rawValue])
        ctx.fill(ellipse(w * 0.08, h * 0.78, w * 0.84, h * 0.2), with: .color(Color(hex: "402A10").opacity(0.2)))
        var skirt = Path()
        skirt.move(to: CGPoint(x: w * 0.02, y: h * 0.24))
        skirt.addLine(to: CGPoint(x: w * 0.98, y: h * 0.24))
        skirt.addLine(to: CGPoint(x: w * 0.9, y: h * 0.84))
        // The hem of the cloth hangs in waves.
        for i in 0..<6 {
            skirt.addQuadCurve(to: CGPoint(x: w * (0.9 - 0.8 * CGFloat(i + 1) / 6), y: h * 0.84),
                               control: CGPoint(x: w * (0.9 - 0.8 * (CGFloat(i) + 0.5) / 6), y: h * 0.95))
        }
        skirt.closeSubpath()
        ctx.fill(skirt, with: .color(cloth))
        let top = ellipse(0, h * 0.02, w, h * 0.46)
        ctx.fill(top, with: .color(cloth))
        ctx.fill(ellipse(w * 0.06, h * 0.06, w * 0.88, h * 0.36), with: .color(.white.opacity(0.78)))
        if lit { ctx.stroke(top, with: .color(Color(hex: "FFC94A")), lineWidth: w * (strong ? 0.04 : 0.02)) }
    }

    /// An open mouth from the side, with the front teeth on the left. The teeth are the only clue.
    static func mouth(_ diet: Diet, _ size: CGSize, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        let ivory = Color(hex: "FFFBEF"), edge = Color(hex: "D8C7A2")
        func block(_ y: CGFloat, _ height: CGFloat, _ corner: CGFloat, _ color: String) {
            ctx.fill(Path(roundedRect: CGRect(x: w * 0.08, y: h * y, width: w * 0.84, height: h * height), cornerRadius: w * corner),
                     with: .color(Color(hex: color)))
        }
        block(0.14, 0.72, 0.2, "7A2E3A")
        ctx.fill(ellipse(w * 0.3, h * 0.44, w * 0.56, h * 0.18), with: .color(Color(hex: "E58A8F")))
        block(0.12, 0.16, 0.08, "F2A6A2")
        block(0.72, 0.16, 0.08, "F2A6A2")
        for down in [true, false] {
            let root = h * (down ? 0.26 : 0.74), way: CGFloat = down ? 1 : -1
            func flat(_ x: CGFloat, _ width: CGFloat, _ length: CGFloat) {
                let tooth = Path(roundedRect: CGRect(x: w * x, y: down ? root : root - h * length, width: w * width, height: h * length),
                                 cornerRadius: w * 0.022)
                ctx.fill(tooth, with: .color(ivory))
                ctx.stroke(tooth, with: .color(edge), lineWidth: w * 0.01)
            }
            func pointed(_ x: CGFloat, _ width: CGFloat, _ length: CGFloat) {
                var tooth = Path()
                tooth.move(to: CGPoint(x: w * x, y: root))
                tooth.addQuadCurve(to: CGPoint(x: w * (x + width * 0.62), y: root + way * h * length),
                                   control: CGPoint(x: w * (x + width * 0.1), y: root + way * h * length * 0.7))
                tooth.addQuadCurve(to: CGPoint(x: w * (x + width), y: root),
                                   control: CGPoint(x: w * (x + width), y: root + way * h * length * 0.5))
                tooth.closeSubpath()
                ctx.fill(tooth, with: .color(ivory))
                ctx.stroke(tooth, with: .color(edge), lineWidth: w * 0.01)
            }
            func row(_ count: Int, _ x: CGFloat, _ step: CGFloat, _ draw: (CGFloat) -> Void) {
                for i in 0..<count { draw(x + CGFloat(i) * step) }
            }
            switch diet {
            case .plants:
                // Grazers bite with the lower front teeth and grind with wide flat ones behind a gap.
                if !down { row(3, 0.13, 0.055) { flat($0, 0.05, 0.09) } }
                row(4, 0.44, 0.115) { flat($0, 0.108, 0.12) }
            case .meat:
                row(2, 0.12, 0.055) { pointed($0, 0.05, 0.06) }
                pointed(down ? 0.25 : 0.235, 0.12, 0.27)
                row(3, 0.46, 0.14) { pointed($0, 0.14, 0.13) }
            case .all:
                row(2, 0.12, 0.055) { flat($0, 0.05, 0.07) }
                pointed(down ? 0.25 : 0.235, 0.1, 0.19)
                row(4, 0.44, 0.115) { flat($0, 0.108, 0.1) }
            }
        }
    }
}
