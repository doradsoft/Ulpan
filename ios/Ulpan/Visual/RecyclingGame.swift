import SwiftUI

/// The places of the yard, with the rule that is read after something wrong was brought there. Keep in sync with Compose.
enum WastePlace: Int, CaseIterable {
    case green, orange, blue, purple, prune, deposit, carton, electric
    /// Worn holy books are not waste, so their cabinet stands apart from the yard.
    case geniza
    /// A boy at a workbench, who takes things apart all the time.
    case helper

    static let main: [WastePlace] = [.orange, .blue, .green, .purple]

    var name: String {
        switch self {
        case .green: "הפח הירוק"
        case .orange: "הפח הכתום"
        case .blue: "הפח הכחול"
        case .purple: "הפח הסגול"
        case .prune: "ערמת הגזם"
        case .deposit: "פיקדון"
        case .carton: "קרטונייה"
        case .electric: "סוללות וחשמל"
        case .geniza: "הגניזה"
        case .helper: "תנו לי לפרק"
        }
    }

    var rule: String {
        switch self {
        case .green: "בירוק: מה שלא ממחזרים"
        case .orange: "בכתום: אריזות ריקות"
        case .blue: "בכחול: נייר נקי"
        case .purple: "בסגול: בקבוקים וצנצנות מזכוכית"
        case .prune: "בגזם: ענפים ועלים"
        case .deposit: "בפיקדון: מכלי שתייה עם תו"
        case .carton: "בקרטונייה: קרטונים גדולים"
        case .electric: "כאן: סוללות ומכשירי חשמל"
        case .geniza: "בגניזה: ספרי קודש ודברי תורה"
        case .helper: "זה לא צריך פירוק"
        }
    }

    var picture: String {
        switch self {
        case .green: "object_bin_green"
        case .orange: "object_bin_orange"
        case .blue: "object_bin_blue"
        case .purple: "object_bin_purple"
        case .prune: "object_bin_prune"
        case .deposit: "object_bin_deposit"
        case .carton: "object_bin_carton"
        case .electric: "object_bin_electric"
        case .geniza: "object_geniza"
        case .helper: "object_package"
        }
    }

    var cover: String? {
        switch self {
        case .green: "object_cover_green"
        case .orange: "object_cover_orange"
        case .blue: "object_cover_blue"
        case .purple: "object_cover_purple"
        default: nil
        }
    }

    var color: String {
        ["3E9A4B", "F08A24", "2F78C8", "8A5CB8", "5E8F3C", "2B8F6B", "4E5866", "5C6675", "8A5A30", "E79D13"][rawValue]
    }
}

/// Something to sort. A thing with parts has to be taken apart first, and then has no place of its own.
struct Waste: Hashable {
    let id, name: String
    /// Nil for a thing with parts, which goes to the boy.
    let place: WastePlace?
    let parts: [Waste]
    let picture: String

    init(_ id: String, _ name: String, _ place: WastePlace?, parts: [Waste] = [], picture: String? = nil) {
        self.id = id
        self.name = name
        self.place = place
        self.parts = parts
        self.picture = "object_\(picture ?? id)"
    }

    static func == (a: Waste, b: Waste) -> Bool { a.id == b.id }
    func hash(into hasher: inout Hasher) { hasher.combine(id) }

    private static let jarOpen = Waste("jar_open", "צנצנת בלי מכסה", .purple)
    private static let cereal = Waste("cereal", "קופסת דגנים", .blue)

    /// By the rules of the municipalities and of the recycling corporations in Israel.
    static let every: [Waste] = [
        Waste("peel", "קליפת בננה", .green),
        Waste("bone", "עצם", .green),
        Waste("diaper", "חיתול", .green),
        Waste("wipe", "מגבון משומש", .green),
        Waste("shards", "כוס שבורה", .green),
        Waste("mirror", "מראה", .green),
        Waste("newspaper", "עיתון", .blue),
        Waste("notebook", "מחברת ישנה", .blue),
        Waste("egg_carton", "תבנית ביצים", .blue),
        cereal,
        Waste("yogurt", "גביע יוגורט", .orange),
        Waste("snack", "שקית חטיף", .orange),
        Waste("tin", "קופסת שימורים", .orange),
        Waste("milk_carton", "קרטון חלב", .orange),
        Waste("juice", "קרטון מיץ", .orange),
        Waste("soap", "בקבוק סבון", .orange),
        Waste("oil", "בקבוק שמן זית", .purple),
        jarOpen,
        Waste("branches", "ענפים", .prune),
        Waste("leaves", "עלים יבשים", .prune),
        Waste("soda_bottle", "בקבוק שתייה", .deposit),
        Waste("soda_can", "פחית שתייה", .deposit),
        Waste("siddur", "סידור קרוע", .geniza),
        Waste("chumash", "חומש ישן", .geniza),
        Waste("sheet", "דף פרשת השבוע", .geniza),
        Waste("battery", "סוללה", .electric),
        Waste("phone", "טלפון ישן", .electric),
        Waste("radio", "רדיו מקולקל", .electric),
        Waste("bulb", "נורה", .electric),
        Waste("jar", "צנצנת", nil, parts: [jarOpen, Waste("jar_lid", "מכסה מתכת", .orange)]),
        Waste("pizza_box", "קופסת פיצה", nil, parts: [
            Waste("pizza_base", "תחתית שמנונית", .green), Waste("pizza_lid", "מכסה קרטון נקי", .blue),
        ]),
        Waste("cereal_bag", "קופסה עם שקית", nil, parts: [cereal, Waste("inner_bag", "שקית ריקה", .orange)], picture: "cereal"),
        Waste("package", "קרטון משלוח", nil, parts: [Waste("flat_carton", "קרטון גדול", .carton), Waste("foam", "קלקר", .orange)]),
    ]
    static let baby: Set<String> = ["peel", "bone", "diaper", "newspaper", "notebook", "cereal", "yogurt", "snack", "tin", "branches", "leaves"]
    static let teen: Set<String> = ["shards", "mirror"]
}

/// The rules of one yard, kept apart from the view.
struct Yard {
    static let question = "מיינו כל דבר למקום שלו"
    static let done = "הכול במקום"
    static let takeApartFirst = "קודם מפרקים"
    static let takenApart = "פרקנו"

    let places: [WastePlace]
    let dealt: [Waste]
    /// The things that wait, each in its own spot. The empty spots at the end are for the parts of what is taken apart.
    private(set) var tray: [Waste?]
    private(set) var picked: Waste?
    /// What was brought to each place.
    private(set) var brought = [WastePlace]()
    /// What the boy took apart last.
    private(set) var apart: Waste?
    /// The rule of the place where the last miss went, or the call to take a thing apart.
    private(set) var told: String?

    init(places: [WastePlace], dealt: [Waste]) {
        self.places = places
        self.dealt = dealt
        let total = dealt.reduce(0) { $0 + max(1, $1.parts.count) }
        tray = dealt.map { Optional($0) } + Array(repeating: nil, count: total - dealt.count)
    }

    var source: String {
        dealt.contains { !$0.parts.isEmpty } ? "מה שיש עליו מספריים נותנים לילד, והוא מפרק" : "גררו כל דבר אל הפח שלו"
    }

    mutating func pick(_ thing: Waste) {
        guard tray.contains(thing) else { return }
        told = nil
        picked = thing
    }

    /// The boy puts the parts back on the tray.
    private mutating func split(_ thing: Waste, at spot: Int) {
        tray[spot] = thing.parts[0]
        for part in thing.parts.dropFirst() {
            if let free = tray.firstIndex(where: { $0 == nil }) { tray[free] = part }
        }
        apart = thing
    }

    /// Returns false at the wrong place, and true when nothing is left.
    mutating func bring(_ thing: Waste, _ place: WastePlace) -> Bool? {
        guard let spot = tray.firstIndex(of: thing) else { return nil }
        picked = nil
        guard (thing.place ?? .helper) == place else {
            told = thing.place == nil ? Self.takeApartFirst : place.rule
            return false
        }
        told = nil
        brought.append(place)
        if place == .helper {
            split(thing, at: spot)
            return nil
        }
        tray[spot] = nil
        return tray.allSatisfy { $0 == nil } ? true : nil
    }

    /// Four yards to clean.
    static func deal(level: Level) -> [Yard] {
        var used = Set<String>()
        func yard(_ places: [WastePlace], _ count: Int, _ whole: [String] = []) -> Yard {
            var dealt = whole.compactMap { id in Waste.every.first { $0.id == id } }
            func add(_ from: [WastePlace]) {
                let pool = Waste.every.filter { thing in
                    guard let place = thing.place, from.contains(place), !dealt.contains(thing) else { return false }
                    if level == .baby && !Waste.baby.contains(thing.id) || level != .teen && Waste.teen.contains(thing.id) { return false }
                    return !dealt.contains { $0.parts.contains(thing) }
                }
                let fresh = pool.filter { !used.contains($0.id) }
                guard let thing = (fresh.isEmpty ? pool : fresh).randomElement() else { return }
                dealt.append(thing)
                used.insert(thing.id)
            }
            // At least three places are needed, and the rest comes by chance, so counting does not give the last one away.
            let covered = dealt.flatMap(\.parts).compactMap(\.place)
            let open = places.filter { !covered.contains($0) }
            let special = open.filter { !WastePlace.main.contains($0) }, plain = open.filter { WastePlace.main.contains($0) }
            for place in (special + plain).prefix(level == .baby ? 2 : 3) { add([place]) }
            while dealt.count < count { add(places) }
            return Yard(places: whole.isEmpty ? places : places + [.helper], dealt: dealt.shuffled())
        }
        let main = WastePlace.main
        switch level {
        case .baby:
            let pairs: [[WastePlace]] = [[.blue, .green], [.orange, .green], [.orange, .blue], [.orange, .prune]]
            return pairs.map { yard($0, 3) }
        case .big:
            let whole = ["jar", "pizza_box", "cereal_bag"].shuffled()
            return (0..<4).map { yard(main + [.deposit, .prune] + ($0 == 0 ? [] : [.geniza]), 5, [whole[$0 % 3]]) }
        case .teen:
            let paper = ["pizza_box", "cereal_bag"].shuffled()
            let street = main + [.prune, .carton, .electric], garden = main + [.deposit, .prune, .geniza]
            return [yard(street, 6, ["package", "jar"]), yard(garden, 6, [paper[0]]),
                    yard(street, 6, ["package", paper[1]]), yard(garden, 6, ["jar"])]
        default:
            return (0..<4).map { yard(main + [.prune], $0 < 2 ? 4 : 5) }
        }
    }
}

struct RecyclingGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [Yard]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                YardBoard(s: s, yard: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "RECYCLING:\(s.level.rawValue)",
                                               signature: { $0.map { $0.dealt.map(\.id).joined(separator: ",") }.joined(separator: ";") }) {
                    Yard.deal(level: s.level)
                }
            }
        }
    }
}

private struct YardBoard: View {
    @ObservedObject var s: GameSession
    @State var yard: Yard
    let total: Int
    @State private var held: Waste?
    @State private var drag = CGSize.zero
    @State private var over: WastePlace?
    @State private var missed: Waste?
    @State private var shake: CGFloat = 0
    @State private var frames = [WastePlace: CGRect]()
    @State private var truck = false

    private var hinted: Waste? {
        guard s.hint else { return nil }
        return yard.picked ?? yard.tray.lazy.compactMap { $0 }.first
    }

    var body: some View {
        GeometryReader { whole in
            let wide = whole.size.width > 700, helps = yard.places.contains(.helper), geniza = yard.places.contains(.geniza)
            VStack(spacing: 10) {
                GeometryReader { area in scene(area.size) }
                    .clipShape(RoundedRectangle(cornerRadius: 24))
                if !s.solved {
                    // A narrow screen has the boy and the cabinet above the tray.
                    if !wide && helps {
                        HStack(spacing: 8) {
                            if geniza { spot(.geniza, CGSize(width: 96, height: 112)) }
                            helper.frame(height: 112)
                        }
                    }
                    HStack(spacing: 8) {
                        if wide && geniza { spot(.geniza, CGSize(width: 96, height: 124)) }
                        tray.zIndex(1)
                        if wide && helps { helper.frame(width: 270, height: 124) }
                    }
                    .zIndex(1)
                }
            }
        }
        .coordinateSpace(name: "yard")
        // The places stand in the same order on both platforms, from the right.
        .environment(\.layoutDirection, .leftToRight)
        .padding(.vertical, 4)
        .onPreferenceChange(PlaceFrames.self) { frames = $0 }
        .onAppear {
            s.begin(total: total, question: Yard.question, source: yard.source, hint: true)
            s.onNumber = { index in
                let waiting = yard.tray.compactMap { $0 }
                if waiting.indices.contains(index) { pick(waiting[index]) }
            }
        }
    }

    private func pick(_ thing: Waste) {
        guard !s.solved else { return }
        yard.pick(thing)
        s.reader.preview(thing.name)
    }

    /// The boy cuts boxes all day, and opens what he gets at once.
    private var helper: some View {
        let asked = hinted.map { $0.place == nil } == true || yard.picked.map { $0.place == nil } == true
        let lit = asked || over == .helper || yard.told == Yard.takeApartFirst, shape = RoundedRectangle(cornerRadius: 20)
        return Button {
            if let thing = yard.picked { give(thing, .helper) } else { s.reader.preview(WastePlace.helper.name) }
        } label: {
            Workbench(apart: yard.apart).clipShape(shape)
                .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "9CC3D3"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(WastePlace.helper.name) }))
        .background(GeometryReader { area in Color.clear.preference(key: PlaceFrames.self, value: [.helper: area.frame(in: .named("yard"))]) })
        .accessibilityLabel(WastePlace.helper.name).accessibilityIdentifier("bin-\(WastePlace.helper.rawValue)")
    }

    private func give(_ thing: Waste, _ place: WastePlace) {
        guard !s.solved, yard.tray.contains(thing) else { return }
        s.dismissHint()
        var next = yard
        let result = next.bring(thing, place)
        withAnimation(.spring(response: 0.4, dampingFraction: 0.45)) { yard = next }
        switch result {
        case true?: s.answer(true, completionName: Yard.done)
        case false?:
            missed = thing
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: next.told)
        case nil: s.reader.preview(place == .helper ? Yard.takenApart : thing.name)
        }
    }

    private func scene(_ size: CGSize) -> some View {
        let places = yard.places.filter { $0 != .geniza && $0 != .helper }
        let columns = size.width > size.height * 1.3 || places.count < 3 ? places.count : places.count == 4 ? 2 : places.count < 7 ? 3 : 4
        let rows = stride(from: 0, to: places.count, by: columns).map { Array(places[$0..<min($0 + columns, places.count)]) }
        let cell = CGSize(width: max(1, (size.width - 12) / CGFloat(columns)), height: max(1, (size.height - 8) / CGFloat(rows.count)))
        let side = min(size.height * 0.5, size.width * 0.42)
        return ZStack {
            Canvas { ctx, size in ground(size, rows: rows.count, in: &ctx) }.allowsHitTesting(false)
            VStack(spacing: 0) {
                ForEach(rows.indices, id: \.self) { row in
                    HStack(spacing: 0) {
                        ForEach(rows[row].reversed(), id: \.self) { spot($0, cell) }
                    }
                }
            }
            if let told = yard.told, !s.solved {
                let color = yard.places.first { $0.rule == told }?.color ?? "E79D13", shape = RoundedRectangle(cornerRadius: 14)
                Text(told).font(.custom("Assistant-ExtraLight", size: 20).weight(.bold)).foregroundStyle(Color.ink)
                    .padding(.horizontal, 12).padding(.vertical, 5)
                    .background(.white, in: shape).overlay(shape.stroke(Color(hex: color), lineWidth: 3))
                    .frame(maxHeight: .infinity, alignment: .top).padding(.top, 8)
                    .allowsHitTesting(false).accessibilityIdentifier("rule")
            }
            if s.solved {
                // The truck comes for the bins when the yard is clean.
                picture("object_truck", side)
                    .position(x: truck ? -side : size.width + side / 2, y: size.height - side / 2)
                    .onAppear { withAnimation(.linear(duration: 1.7)) { truck = true } }
                    .allowsHitTesting(false).accessibilityHidden(true)
            }
        }
        .frame(width: size.width, height: size.height)
        .accessibilityElement(children: .contain).accessibilityIdentifier("yard-scene")
    }

    /// A fence at the back, and the pavement in front of it.
    private func ground(_ size: CGSize, rows: Int, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height, line = h * (rows > 1 ? 0.3 : 0.52), board = w / 16
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(
            Gradient(colors: [Color(hex: "BFE6F5"), Color(hex: "EFF9F4")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h)))
        for i in 0..<16 {
            let rect = CGRect(x: CGFloat(i) * board + 1, y: line * 0.42, width: max(1, board - 2), height: line)
            ctx.fill(Path(roundedRect: rect, cornerRadius: board * 0.25), with: .color(Color(hex: i % 2 == 0 ? "D9B98A" : "CFAC7A")))
        }
        ctx.fill(Path(CGRect(x: 0, y: line * 0.94, width: w, height: h)), with: .color(Color(hex: "8DBB62")))
        ctx.fill(Path(CGRect(x: 0, y: line * 1.06, width: w, height: h)), with: .color(Color(hex: "D5D2C8")))
        for i in 1...3 {
            let y = line * 1.06 + (h - line) * CGFloat(i) / 4
            var seam = Path()
            seam.addLines([CGPoint(x: 0, y: y), CGPoint(x: w, y: y)])
            ctx.stroke(seam, with: .color(Color(hex: "BDB9AD")), lineWidth: 1.5)
        }
    }

    @ViewBuilder private func picture(_ name: String, _ side: CGFloat) -> some View {
        if let image = Art.load(name) {
            Image(uiImage: image).resizable().scaledToFit().frame(width: side, height: side)
        }
    }

    /// A place with its name. The cover opens when something is held above it.
    private func spot(_ place: WastePlace, _ cell: CGSize) -> some View {
        let strong = hinted?.place == place && hinted != nil, open = over == place || strong
        let tall = max(1, min((cell.height - 26) * 0.84, cell.width * 1.12)), wide = tall * 200 / 236
        let full = yard.brought.filter { $0 == place }.count
        return Button {
            if let thing = yard.picked { give(thing, place) } else { s.reader.preview(place.name) }
        } label: {
            VStack(spacing: 6) {
                Spacer(minLength: 0)
                ZStack(alignment: .top) {
                    if let body = Art.load(place.picture) { Image(uiImage: body).resizable().frame(width: wide, height: tall) }
                    // The cover turns on a hinge at the back.
                    if let name = place.cover, let cover = Art.load(name) {
                        Image(uiImage: cover).resizable().frame(width: wide, height: wide * 0.3)
                            .rotationEffect(.degrees(open ? 62 : 0), anchor: UnitPoint(x: 0.97, y: 0.88))
                            .offset(y: -tall * 0.07)
                    }
                }
                .scaleEffect(open && place.cover == nil ? 1.07 : 1, anchor: .bottom)
                .animation(.spring(response: 0.35, dampingFraction: 0.6), value: open)
                .modifier(Landing(count: full))
                Text(place.name).font(.custom("Assistant-ExtraLight", size: 15).weight(.bold)).foregroundStyle(Color.ink)
                    .lineLimit(1).minimumScaleFactor(0.7).padding(.horizontal, 7).padding(.vertical, 1)
                    .background(strong || yard.picked != nil && !s.solved ? Color(hex: "FFE08A") : Color.paper, in: RoundedRectangle(cornerRadius: 9))
            }
            .frame(width: cell.width, height: cell.height).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(place.name) })).disabled(s.solved)
        .background(GeometryReader { area in Color.clear.preference(key: PlaceFrames.self, value: [place: area.frame(in: .named("yard"))]) })
        .accessibilityLabel(place.name).accessibilityIdentifier("bin-\(place.rawValue)")
    }

    /// The things that wait. They are dragged to a place, or tapped and then brought there.
    private var tray: some View {
        ViewThatFits(in: .horizontal) {
            lines(columns: yard.tray.count, side: 92)
            lines(columns: yard.tray.count > 3 ? (yard.tray.count + 1) / 2 : yard.tray.count, side: 74)
            lines(columns: yard.tray.count > 3 ? (yard.tray.count + 1) / 2 : yard.tray.count, side: 54)
        }
        .padding(8)
        .frame(maxWidth: .infinity)
        .background(Color(hex: "E8D8BC"), in: RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "C9AE80"), lineWidth: 2).allowsHitTesting(false))
    }

    private func lines(columns: Int, side: CGFloat) -> some View {
        VStack(spacing: 6) {
            ForEach(Array(stride(from: 0, to: yard.tray.count, by: columns)), id: \.self) { start in
                let line = Array(yard.tray[start..<min(start + columns, yard.tray.count)])
                HStack(spacing: 6) {
                    // The first thing is on the right.
                    ForEach(Array(line.enumerated()).reversed(), id: \.offset) { _, thing in
                        if let thing { card(thing, side: side) } else { Color.clear.frame(width: side, height: side) }
                    }
                }
                .zIndex(held.map { line.contains($0) } == true ? 1 : 0)
            }
        }
    }

    private func card(_ thing: Waste, side: CGFloat) -> some View {
        let lit = thing == yard.picked || thing == hinted, shape = RoundedRectangle(cornerRadius: 18)
        func under(_ point: CGPoint) -> WastePlace? { frames.first { $0.value.contains(point) }?.key }
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("yard")).onChanged { value in
            if held != thing { s.reader.preview(thing.name) }
            held = thing
            drag = value.translation
            over = under(value.location)
        }.onEnded { value in
            held = nil
            drag = .zero
            over = nil
            if let place = under(value.location) { give(thing, place) }
        }
        return Button { pick(thing) } label: {
            ZStack(alignment: .bottomLeading) {
                shape.fill(.white)
                picture(thing.picture, side * 0.8).frame(width: side, height: side)
                if !thing.parts.isEmpty {
                    picture("object_scissors", side * 0.24).padding(3)
                        .background(Color(hex: "FFE08A"), in: RoundedRectangle(cornerRadius: 10)).padding(3)
                }
            }
            .frame(width: side, height: side)
            .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(thing.name) }))
        .scaleEffect(held == thing ? 1.12 : 1)
        .modifier(Shake(amount: missed == thing ? shake : 0))
        .offset(held == thing ? drag : .zero)
        .zIndex(held == thing ? 1 : 0)
        .id(thing.id).transition(.scale(scale: 0.7))
        .accessibilityLabel(thing.name).accessibilityIdentifier("thing-\(thing.id)")
    }
}

/// The blades go down through the middle of a thing, and its halves fall apart.
private struct Workbench: View {
    let apart: Waste?
    @State private var began = Date.now

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { moment in
            GeometryReader { area in
                let w = area.size.width, h = area.size.height, time = CGFloat(max(0, moment.date.timeIntervalSince(began)))
                let turn = Int(time / 2.4), way = time / 2.4 - CGFloat(turn), fresh = turn == 0 && apart != nil
                let jar = fresh && apart?.picture == "object_jar"
                let name = jar ? "object_jar_open" : fresh ? apart?.picture ?? "object_package" : turn % 2 == 0 ? "object_package" : "object_pizza_box"
                let top = h * 0.74, r = h * 0.27, side = h * 0.56, middle = w - h * 1.28
                let gap = min(1, max(0, (way - 0.55) / 0.2)) * h * 0.17, shown = min(1, max(0, (1 - way) / 0.12))
                let blade = h * 0.36, cut = min(1, way / 0.55), snip = 0.75 + 0.25 * sin(time * 16)
                ZStack(alignment: .topLeading) {
                    Color(hex: "DDEFF6")
                    Boy(kid: 2, pose: (fresh ? Emotion.happy : Emotion.proud).face.pose, r: r).frame(width: r * 4, height: r * 6)
                        .position(x: w - h * 0.52, y: h * 0.4 + sin(time * 5) * h * 0.012)
                    Color(hex: "B98452").frame(width: w, height: h - top).offset(y: top)
                    Color(hex: "D8A873").frame(width: w, height: h * 0.05).offset(y: top)
                    if let image = Art.load(name) {
                        let broad = side * min(1, image.size.width / image.size.height), tall = broad * image.size.height / image.size.width
                        ForEach(0..<2, id: \.self) { half in
                            Image(uiImage: image).resizable().frame(width: broad, height: tall)
                                .mask(alignment: half == 0 ? .leading : .trailing) { Rectangle().frame(width: broad / 2) }
                                .position(x: middle + (jar ? 0 : half == 0 ? -gap : gap), y: top + h * 0.03 - tall / 2)
                        }
                        .opacity(shown)
                    }
                    // The lid of a jar is turned until it comes off.
                    if jar, let lid = Art.load("object_jar_lid") {
                        let tall = side * 0.6 * lid.size.height / lid.size.width, off = min(1, max(0, (way - 0.4) / 0.35))
                        let wide = side * 0.6 * (off == 0 ? 0.93 + 0.07 * cos(way * 40) : 1), up = side * (1.2 + 0.14 * sin(off * .pi) - 0.8 * off * off)
                        Image(uiImage: lid).resizable().frame(width: wide, height: tall)
                            .position(x: middle - off * side * 0.62, y: top + h * 0.03 - up + tall / 2).opacity(shown)
                    }
                    if way < 0.62, !jar, let image = Art.load("object_scissors") {
                        Image(uiImage: image).resizable().frame(width: blade * snip, height: blade)
                            .position(x: middle, y: top - side + cut * side * 0.75)
                    }
                    Text(WastePlace.helper.name + "!").font(.custom("Assistant-ExtraLight", size: 17).weight(.heavy)).foregroundStyle(.white)
                        .position(x: w / 2, y: h * 0.89)
                }
            }
        }
        .environment(\.layoutDirection, .leftToRight)
        // A new thing on the bench starts a new cut.
        .onChange(of: apart) { began = .now }
    }
}

/// Where each place stands on the board.
private struct PlaceFrames: PreferenceKey {
    static let defaultValue = [WastePlace: CGRect]()
    static func reduce(value: inout [WastePlace: CGRect], nextValue: () -> [WastePlace: CGRect]) {
        value.merge(nextValue()) { $1 }
    }
}

/// A bin is pressed down for a moment when something falls into it.
private struct Landing: ViewModifier {
    let count: Int
    @State private var pressed = false

    func body(content: Content) -> some View {
        content.scaleEffect(x: pressed ? 1.12 : 1, y: pressed ? 0.88 : 1, anchor: .bottom)
            .onChange(of: count) {
                pressed = true
                withAnimation(.spring(response: 0.4, dampingFraction: 0.35)) { pressed = false }
            }
    }
}
