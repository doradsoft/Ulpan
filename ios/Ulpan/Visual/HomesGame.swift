import SwiftUI

/// A home with an opening. Its guest shows behind the picture, with its middle at (`x`, `y`) and as large as `size`; `dark` is the room
/// behind the opening. All are parts of the picture. Keep everything here in sync with Compose.
enum HomeDwelling: String, CaseIterable {
    case nest, hive, kennel, shell, sea, web, barn, coop, pen, stable, dovecote, burrow, den, snail, anthill, dam, mound, cave, cliff, hermit

    private var facts: (name: String, picture: String, x: CGFloat, y: CGFloat, size: CGFloat, dark: CGRect?) {
        switch self {
        case .nest: ("קן", "home_nest", 0.5, 0.47, 0.42, nil)
        case .hive: ("כוורת", "home_hive", 0.5, 0.725, 0.3, CGRect(x: 0.37, y: 0.6, width: 0.26, height: 0.25))
        case .kennel: ("מלונה", "home_kennel", 0.5, 0.74, 0.42, CGRect(x: 0.32, y: 0.48, width: 0.36, height: 0.43))
        case .shell: ("שריון", "home_shell_turtle", 0.5, 0.5, 1, nil)
        case .sea: ("ים", "home_sea", 0.5, 0.62, 0.42, nil)
        case .web: ("קורים", "home_web", 0.5, 0.5, 0.36, nil)
        case .barn: ("רפת", "home_barn", 0.5, 0.72, 0.48, CGRect(x: 0.28, y: 0.5, width: 0.44, height: 0.42))
        case .coop: ("לול", "home_coop", 0.5, 0.65, 0.42, CGRect(x: 0.29, y: 0.49, width: 0.42, height: 0.29))
        case .pen: ("דיר", "home_pen", 0.5, 0.62, 0.56, nil)
        case .stable: ("אורווה", "home_stable", 0.5, 0.56, 0.5, CGRect(x: 0.26, y: 0.385, width: 0.48, height: 0.32))
        case .dovecote: ("שובך", "home_dovecote", 0.5, 0.56, 0.32, CGRect(x: 0.375, y: 0.38, width: 0.25, height: 0.3))
        case .burrow: ("מחילה", "home_burrow", 0.5, 0.77, 0.36, CGRect(x: 0.28, y: 0.61, width: 0.44, height: 0.32))
        case .den: ("מאורה", "home_den", 0.5, 0.76, 0.46, CGRect(x: 0.27, y: 0.515, width: 0.46, height: 0.435))
        case .snail: ("קונכייה", "home_shell_snail", 0.5, 0.5, 1, nil)
        case .anthill: ("קן נמלים", "home_anthill", 0.5, 0.735, 0.27, CGRect(x: 0.365, y: 0.62, width: 0.27, height: 0.22))
        case .dam: ("סכר", "home_dam", 0.5, 0.67, 0.26, CGRect(x: 0.37, y: 0.54, width: 0.26, height: 0.26))
        case .mound: ("תל טרמיטים", "home_termites", 0.5, 0.8, 0.27, CGRect(x: 0.38, y: 0.655, width: 0.24, height: 0.32))
        case .cave: ("מערה", "home_cave", 0.5, 0.68, 0.42, CGRect(x: 0.14, y: 0.4, width: 0.74, height: 0.6))
        case .cliff: ("קן על צוק", "home_cliff", 0.73, 0.46, 0.38, nil)
        case .hermit: ("קונכייה ריקה", "home_shell_empty", 0.3, 0.62, 0.42, nil)
        }
    }

    var name: String { facts.name }
    var picture: String { facts.picture }
    var x: CGFloat { facts.x }
    var y: CGFloat { facts.y }
    var size: CGFloat { facts.size }
    var dark: CGRect? { facts.dark }
}

struct HomeAnimal: Hashable {
    /// `inside` is how it looks inside its home: the shells carry only the body that comes out of them.
    let name: String, picture: String, home: HomeDwelling, inside: String

    init(_ name: String, _ picture: String, _ home: HomeDwelling, inside: String? = nil) {
        self.name = name
        self.picture = picture
        self.home = home
        self.inside = inside ?? picture
    }

    static let bird = HomeAnimal("ציפור", "bird", .nest)
    static let bee = HomeAnimal("דבורה", "bee", .hive)
    static let dog = HomeAnimal("כלב", "face_dog", .kennel)
    static let turtle = HomeAnimal("צב", "turtle", .shell, inside: "home_turtle_head")
    static let fish = HomeAnimal("דג", "fish", .sea)
    static let spider = HomeAnimal("עכביש", "spider", .web)
    static let cow = HomeAnimal("פרה", "face_cow", .barn)
    static let hen = HomeAnimal("תרנגולת", "hen", .coop)
    static let sheep = HomeAnimal("כבשה", "ewe", .pen)
    static let goat = HomeAnimal("עז", "goat", .pen)
    static let horse = HomeAnimal("סוס", "face_horse", .stable)
    static let pigeon = HomeAnimal("יונה", "pigeon", .dovecote)
    static let rabbit = HomeAnimal("ארנבון", "face_rabbit", .burrow)
    static let mouse = HomeAnimal("עכבר", "face_mouse", .burrow)
    static let lion = HomeAnimal("אריה", "face_lion", .den)
    static let fox = HomeAnimal("שועל", "face_fox", .den)
    static let bear = HomeAnimal("דוב", "face_bear", .den)
    static let snail = HomeAnimal("חילזון", "snail", .snail, inside: "home_snail_body")
    static let ant = HomeAnimal("נמלה", "ant", .anthill)
    static let beaver = HomeAnimal("בונה", "beaver", .dam)
    static let termite = HomeAnimal("טרמיט", "termite", .mound)
    static let bat = HomeAnimal("עטלף", "bat", .cave)
    static let eagle = HomeAnimal("עיט", "eagle", .cliff)
    static let crab = HomeAnimal("סרטן נזיר", "crab", .hermit)

    static let young: [HomeAnimal] = [.bird, .bee, .dog, .turtle, .fish, .spider, .cow]
    static let farm: [HomeAnimal] = [.cow, .sheep, .goat, .horse, .hen, .pigeon]
    static let wild: [HomeAnimal] = [.rabbit, .mouse, .lion, .fox, .bear, .snail, .ant, .turtle, .bee]
    static let builders: [HomeAnimal] = [.beaver, .termite, .bat, .eagle, .crab]
}

/// Homes in a green land, and the animals that go into them.
struct HomeLand {
    static let question = "איפה הבית?", done = "כולם בבית!", miss = "זה לא הבית שלי"
    static let sorting = MelachotSorting(question: "מי גר כאן?", source: "בעלי חיים ובתי הגידול שלהם בארץ ישראל", done: done, miss: miss)
    /// Animals and where they live in Israel.
    static let lands: [(MelachotThing, [MelachotThing])] = [
        (MelachotThing("מדבר", "home_desert"), [MelachotThing("גמל", "camel"), MelachotThing("לטאה", "lizard")]),
        (MelachotThing("חורש", "home_woods"), [MelachotThing("יחמור", "deer_wood"), MelachotThing("קיפוד", "hedgehog")]),
        (MelachotThing("נחל", "home_wetland"), [MelachotThing("צפרדע", "frog"), MelachotThing("לוטרה", "otter")]),
        (MelachotThing("שונית", "home_reef"), [MelachotThing("דג שושנון", "reef_fish"), MelachotThing("תמנון", "octopus")]),
    ]

    let homes: [HomeDwelling], guests: [HomeAnimal]
    /// The guests that are home, in the order in which they came.
    private(set) var inside = [HomeAnimal]()

    init(_ guests: [HomeAnimal]) {
        self.guests = guests.shuffled()
        homes = Set(guests.map(\.home)).shuffled()
    }

    mutating func enter(_ guest: HomeAnimal, _ home: HomeDwelling) -> Bool? {
        guard !inside.contains(guest) else { return nil }
        guard guest.home == home else { return false }
        inside.append(guest)
        return inside.count == guests.count ? true : nil
    }
}

enum HomeTask {
    case land(HomeLand), sort(MelachotSort)

    var key: String {
        switch self {
        case .land(let round): "\(round.homes.map(\.rawValue))\(round.guests.map(\.name))"
        case .sort(let round): round.cards.compactMap(\.thing.picture).joined(separator: ",")
        }
    }

    static func deal(level: Level) -> [HomeTask] {
        /// One animal of every home, so that no home is empty.
        func some(_ from: [HomeAnimal], _ count: Int) -> [HomeAnimal] {
            var homes = Set<HomeDwelling>()
            return Array(from.shuffled().filter { homes.insert($0.home).inserted }.prefix(count))
        }
        func land(_ guests: [HomeAnimal]) -> HomeTask { .land(HomeLand(guests)) }
        switch level {
        case .baby:
            let guests = HomeAnimal.young.shuffled()
            return [land(Array(guests[0..<3])), land(Array(guests[3..<6])), land([guests[6], guests[0], guests[3], guests[1]])]
        case .little:
            return [land(some(HomeAnimal.farm, 4)), land(some(HomeAnimal.wild, 4)), land(some(HomeAnimal.farm, 2) + some(HomeAnimal.wild, 3))]
        default:
            let cards = HomeLand.lands.enumerated().flatMap { place, land in land.1.map { MelachotCard(thing: $0, place: place) } }
            let habitats = MelachotSort(HomeLand.sorting, HomeLand.lands.map(\.0), cards.shuffled())
            return [land(HomeAnimal.farm), land(HomeAnimal.builders), .sort(habitats), land(some(HomeAnimal.farm, 2) + some(HomeAnimal.builders, 3))]
        }
    }
}

struct HomesGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [HomeTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "ANIMAL_HOMES:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    HomeTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: HomeTask) -> some View {
        switch task {
        case .land(let round): HomeLandBoard(s: s, round: round, total: rounds.count)
        case .sort(let round): MelachotSortBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

/// Sky, hills and grass.
private struct HomeMeadow: View {
    var body: some View {
        Canvas { ctx, size in
            func oval(_ x: CGFloat, _ y: CGFloat, _ color: String) {
                ctx.fill(Path(ellipseIn: CGRect(x: size.width * x, y: size.height * y, width: size.width, height: size.height * 0.5)), with: .color(Color(hex: color)))
            }
            ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: "9FDCF7"), Color(hex: "E8F8FE")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height * 0.4)))
            let r = min(size.width, size.height) * 0.07
            ctx.fill(Path(ellipseIn: CGRect(x: size.width * 0.9 - r, y: size.height * 0.08 - r, width: r * 2, height: r * 2)), with: .color(Color(hex: "FFD35A")))
            oval(-0.3, 0.12, "A9D68C")
            oval(0.3, 0.16, "9CCB7C")
            ctx.fill(Path(CGRect(x: 0, y: size.height * 0.36, width: size.width, height: size.height)), with: .color(Color(hex: "8CC66B")))
        }
        .accessibilityHidden(true)
    }
}

/// It comes up from below, and then moves up and down a little.
private struct HomePeeping: View {
    let guest: HomeAnimal, size: CGFloat, still: Bool
    @State private var up = false

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { time in
            art(guest.inside).frame(width: size, height: size).offset(y: size * 0.035 * sin(moment(time.date) * 2.4 + Double(guest.home.y * 9)))
        }
        .offset(y: up || still ? 0 : size * 0.9)
        .onAppear { withAnimation(.spring(response: 0.6, dampingFraction: 0.45)) { up = true } }
    }
}

private struct HomeLandBoard: View {
    @ObservedObject var s: GameSession
    @State var round: HomeLand
    let total: Int
    @State private var frames = [HomeDwelling: CGRect]()
    @State private var picked: HomeAnimal?
    @State private var over: HomeDwelling?
    @State private var missed: HomeAnimal?
    @State private var shake: CGFloat = 0

    private var next: HomeAnimal? { s.hint ? waiting ?? round.guests.first { !round.inside.contains($0) } : nil }
    private var waiting: HomeAnimal? { picked.flatMap { round.inside.contains($0) ? nil : $0 } }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let size = area.size, count = round.homes.count
                let columns = size.width > size.height * 1.5 ? count : count > 3 ? 2 : size.width > size.height ? 3 : 1
                let rows = stride(from: 0, to: count, by: columns).map { Array(round.homes[$0..<min($0 + columns, count)]) }
                let wide = max(1, size.width / CGFloat(columns) - 6), side = max(1, min(wide - 4, size.height / CGFloat(rows.count) - 46))
                ZStack {
                    HomeMeadow()
                    VStack(spacing: 0) {
                        ForEach(rows, id: \.self) { row in
                            HStack(spacing: 0) {
                                ForEach(row.reversed(), id: \.self) { home in dwelling(home, side).frame(width: wide).frame(maxWidth: .infinity) }
                            }
                            .frame(maxHeight: .infinity)
                        }
                    }
                }
                .frame(width: size.width, height: size.height)
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: round.guests, height: 88, narrow: 3, space: "land", name: \.name, shown: { !round.inside.contains($0) },
                           lit: { picked == $0 || next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { guest, point in if let home = under(point) { enter(guest, home) } }, tap: pick) { guest in
                    VStack(spacing: 0) {
                        art(guest.picture).frame(height: 56)
                        label(guest.name, 15).lineLimit(1).staysOnCard()
                    }
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "land")
        .onAppear { s.begin(total: total, question: HomeLand.question, source: "מחזירים כל בעל חיים הביתה", hint: true) }
    }

    private func under(_ point: CGPoint) -> HomeDwelling? { frames.first { $0.value.contains(point) }?.key }

    private func pick(_ guest: HomeAnimal) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = guest
        s.reader.preview(guest.name)
    }

    private func enter(_ guest: HomeAnimal, _ home: HomeDwelling) {
        guard !s.solved else { return }
        s.dismissHint()
        if let result = round.enter(guest, home) {
            if !result {
                missed = guest
                shake = 1
                withAnimation(.linear(duration: 0.9)) { shake = 0 }
            }
            s.answer(result, completionName: HomeLand.done, missName: HomeLand.miss)
        } else {
            s.reader.preview(home.name)
        }
    }

    private func dwelling(_ home: HomeDwelling, _ side: CGFloat) -> some View {
        let here = (s.solved ? round.guests : round.inside).filter { $0.home == home }
        return Button {
            if let waiting { enter(waiting, home) } else { s.reader.preview(home.name) }
        } label: {
            VStack(spacing: 0) {
                ZStack {
                    if let dark = home.dark {
                        Color(hex: "4A2E1E").frame(width: side * dark.width, height: side * dark.height).position(x: side * dark.midX, y: side * dark.midY)
                    }
                    if home == .web { art(home.picture) }
                    ForEach(Array(here.enumerated()), id: \.element) { i, guest in
                        let size = side * home.size * (here.count > 1 ? 0.8 : 1), place = CGFloat(i) - CGFloat(here.count - 1) / 2
                        HomePeeping(guest: guest, size: size, still: s.solved).position(x: side * home.x + size * place * 0.95, y: side * home.y)
                    }
                    if home != .web { art(home.picture) }
                }
                .frame(width: side, height: side).clipShape(RoundedRectangle(cornerRadius: 20))
                label(home.name, 18).lineLimit(1).padding(.horizontal, 12).padding(.vertical, 3).background(Color(hex: "FFF6DC"), in: RoundedRectangle(cornerRadius: 10))
            }
            .frame(maxWidth: .infinity)
            .background(Color(hex: "FFC23C").opacity(over == home || next?.home == home ? 0.7 : 0), in: RoundedRectangle(cornerRadius: 20))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(home.name) })).modifier(Placed(space: "land") { frames[home] = $0 })
        .accessibilityLabel(home.name).accessibilityIdentifier("home-\(home.rawValue)")
    }
}
