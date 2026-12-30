import SwiftUI

// The build validates and exports the curated lesson tables into a single offline resource.
struct VisualLibrary: Decodable {
    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "visual", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let value = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("The visual.json lesson resource is missing or invalid")
        }
        return value
    }()

    struct Scene: Decodable, Identifiable {
        let image, story, caption, alt: String
        let width, height: CGFloat
        let dates, portions: [String]
        let details: [Detail]
        let memory: Detail
        var id: String { image }
        var ratio: CGFloat { width / height }
        func matches(_ day: HebrewDay) -> Bool {
            dates.contains(where: day.occasions.contains) || portions.contains(where: day.parashot.contains)
        }
    }

    struct Detail: Decodable {
        let x, y, rx, ry: CGFloat
        let name: String
        let edit, hue: String?
        let args: [CGFloat]?
    }

    struct Animal: Decodable {
        let name, image: String
        let clean: Bool
        let cm: Int?
        let dates, portions: [String]
        func matches(_ day: HebrewDay) -> Bool { day.matches(dates: dates, portions: portions) }
    }

    struct Role: Decodable {
        let name, group, image, source: String
        let ordinal: Int?
        let emphasis: String?
        let dates, portions: [String]
        func matches(_ day: HebrewDay) -> Bool { day.matches(dates: dates, portions: portions) }
    }

    struct Setting: Decodable {
        let id, food, vessel: String
        let image: String?
        let dates, portions: [String]
        func matches(_ day: HebrewDay) -> Bool { day.matches(dates: dates, portions: portions) }
    }

    struct BlessingItem: Decodable {
        let image, name, blessing, group: String
        let dates, portions: [String]
        func matches(_ day: HebrewDay) -> Bool { day.matches(dates: dates, portions: portions) }
    }

    struct Gate: Decodable {
        let name, image: String
        let angle: Double
        let points: [CGFloat]
        var path: [CGPoint] {
            stride(from: 0, to: points.count, by: 2).map {
                CGPoint(x: points[$0] / 1180, y: points[$0 + 1] / 724)
            }
        }
    }

    struct Arch: Decodable {
        let name, wall: String
        let alias: String?
    }

    struct City: Decodable {
        let name, region, clue: String
        let west: Bool
        let x, y: CGFloat
    }

    let scenes: [Scene]
    let animals: [Animal]
    let roles: [Role]
    let settings: [Setting]
    let foods, fragrances: [BlessingItem]
    let tour: [Gate]
    let temple: [Arch]
    let cities: [City]
    let anatomy: [String: [AnatomyDiagram]]

    func paintings(_ day: HebrewDay) -> [Scene] {
        let order = scenes.shuffled()
        return Array((order.filter { $0.matches(day) } + order.filter { !$0.matches(day) }).prefix(3))
    }

    func blessingBoards(_ level: Level, today: HebrewDay? = nil) -> [[BlessingItem]] {
        let groups = Dictionary(grouping: foods, by: \.group).mapValues {
            $0.preferMatching(today) { $0.matches($1) }
        }
        let bigExtras: [[String]]
        if level == .big {
            let extras = ["HAMOTZI", "MEZONOT", "GEFEN", "SHEHAKOL"].preferMatching(today) { key, day in
                groups[key]?.first?.matches(day) == true
            }
            let pairA = Array(extras.prefix(2)), pairB = Array(extras.suffix(2))
            let hasMatch = today.map { day in pairA.contains { groups[$0]?.first?.matches(day) == true } } ?? false
            bigExtras = hasMatch ? [pairA] + [pairB, pairA, pairB].shuffled() : [pairA, pairB, pairA, pairB].shuffled()
        } else {
            bigExtras = []
        }
        return blessingPages(groups) { i in
            var keys = ["TREE", "GROUND"]
            switch level {
            case .baby, .little: break
            case .big: keys += bigExtras[i]
            case .teen: keys += ["HAMOTZI", "MEZONOT", "GEFEN", "SHEHAKOL"]
            }
            return keys
        }
    }

    func fragranceBoards(_ level: Level) -> [[BlessingItem]] {
        guard level != .baby else { return [] }
        var keys = ["TREE", "HERB"]
        if level == .teen { keys.append("MIXED") }
        let groups = Dictionary(grouping: fragrances, by: \.group).mapValues { $0.shuffled() }
        return blessingPages(groups) { _ in keys }
    }

    /// Cycle each shuffled pool independently. A short pool starts again only after
    /// its last item, keeping adjacent boards different whenever the pool allows it.
    private func blessingPages(_ groups: [String: [BlessingItem]],
                               keys: (Int) -> [String]) -> [[BlessingItem]] {
        var seenCount = [String: Int]()
        return (0..<4).map { page in
            keys(page).map { key in
                let choices = groups[key]!
                let position = seenCount[key, default: 0]
                seenCount[key] = position + 1
                return choices[position % choices.count]
            }
        }
    }
}

struct VisualGame: View {
    @ObservedObject var s: GameSession

    @ViewBuilder var body: some View {
        switch s.id {
        case "ODD_ONE", "MOTION_PATTERNS", "VISUAL_MATRIX", "SHAPE_ANALOGY",
             "PATTERN_PATCH", "PAPER_FOLDING": PatternGame(s: s)
        case "FACE_PARTS": FacePartsGame(s: s)
        case "DIRECTION_ODD": DirectionOddGame(s: s)
        case "CREATION": CreationGame(s: s)
        case "ANIMAL_DIET": FeedingGame(s: s)
        case "RECYCLING": RecyclingGame(s: s)
        case "ROAD_SAFETY": RoadGame(s: s)
        case "WEATHER": WeatherGame(s: s)
        case "EMERGENCY": EmergencyGame(s: s)
        case "IDF_RANKS", "POLICE_RANKS", "MDA_RANKS", "FIRE_RESCUE_RANKS",
             "IDF_UNITS", "POLICE_UNITS", "FIRE_RESCUE_UNITS": ServiceGame(s: s)
        case "CONTINENTS", "JUDEA_SAMARIA_MAP", "POLICE_MAP", "MDA_MAP", "FIRE_RESCUE_MAP": ServiceMapGame(s: s)
        case "IDF_DEPOT", "POLICE_DEPOT", "MDA_DEPOT", "FIRE_RESCUE_DEPOT":
            WarehouseGame(s: s, equipment: ServicePack.pack(for: s.lesson).equipment)
        case "AFTER_BLESSING": AfterBlessingGame(s: s)
        case "PRAYER_ORDER": PrayerGame(s: s)
        case "OSEH_SHALOM": OsehShalomGame(s: s)
        case "KOSHER_KITCHEN": KosherGame(s: s)
        case "LULAV": LulavGame(s: s)
        case "MEZUZAH": MezuzahGame(s: s)
        case "SHOFAR": ShofarGame(s: s)
        case "HANUKKIAH": HanukkahGame(s: s)
        case "TZITZIT": TzitzitGame(s: s)
        case "TEFILLIN": TefillinGame(s: s)
        case "SHABBAT_MELACHOT": MelachotGame(s: s)
        case "HAND_WASHING": HandWashingGame(s: s)
        case "BEIN_ADAM": FriendsGame(s: s)
        case "KOSHER_SIGNS": SignsGame(s: s)
        case "OPPOSITES": OppositesGame(s: s)
        case "SYNONYMS": SynonymsGame(s: s)
        case "MOON_PHASES": MoonGame(s: s)
        case "ANIMAL_HOMES": HomesGame(s: s)
        case "RIVER_CROSSING": RiverGame(s: s)
        case "TOWER_OF_HANOI": HanoiGame(s: s)
        case "MAGIC_SQUARES": SquaresGame(s: s)
        case "MATCHSTICKS": SticksGame(s: s)
        case "SYMMETRY": MirrorsGame(s: s)
        case "WORD_ROOTS": RootsGame(s: s)
        case "PLURALS": PluralsGame(s: s)
        case "GENDER_NUMBERS": GenderGame(s: s)
        case "TERUMOT": TerumotGame(s: s)
        case "SHABBAT_HAVDALAH": SabbathGame(s: s)
        case "EMOTIONS": EmotionGame(s: s)
        case "WEEKDAYS": WeekGame(s: s)
        case "MAZE": MazeGame(s: s, gyro: false)
        case "GYRO_MAZE": MazeGame(s: s, gyro: true)
        case "CHESS": ChessGame(s: s)
        case "CHECKERS": CheckersGame(s: s)
        case "PEG_SOLITAIRE": PegSolitaireGame(s: s)
        case "SUDOKU": SudokuGame(s: s)
        case "LIGHT_SEQUENCE": LightSequenceGame(s: s)
        case "BLOCK_MODELS": BlockModelsGame(s: s)
        case "TANGRAM": TangramGame(s: s)
        case "SLIDING_PICTURE": SlidingPictureGame(s: s)
        case "PARKING": ParkingGame(s: s)
        case "WAREHOUSE": WarehouseGame(s: s)
        case "COLOR_PATHS": ColorPathsGame(s: s)
        case "WORD_SEARCH": WordSearchGame(s: s)
        case "ARROW_CROSSWORD": ArrowCrosswordGame(s: s)
        case "SUM_PYRAMID": SumPyramidGame(s: s)
        case "MAGIC_TRIANGLE": MagicTriangleGame(s: s)
        case "HAMAN", "SEA_LAND": ListeningGame(s: s)
        case "HEBREW_CALENDAR": HebrewCalendarGame(s: s)
        case "GATES": gateLines
        case "BLESSINGS", "FRAGRANCE": BlessingLines(s: s)
        case "TOUR", "TEMPLE": GateVisit(s: s)
        case "DIFFERENCE", "HIDDEN": PictureSearch(s: s)
        case "MEMORY": PictureMemory(s: s)
        case "JIGSAW", "ANIMAL_SILHOUETTES", "REFUGE", "COMPASS",
             "CIRCULATION", "DIGESTION", "NERVES", "RESPIRATION", "SKELETON": PlacementLesson(s: s)
        case "SIZE_COMPARE": AnimalCompare(s: s)
        case "PLATES", "ROLES", "ARK": DropLesson(s: s)
        default: EmptyView()
        }
    }

    private var gateLines: some View {
        let deck = VisualLibrary.shared.tour.map { gate in
            LinePair(id: gate.image, first: LineFace(gate.name) {
                SpokenGatePhoto(reader: s.reader, gate: gate)
            }, second: gate.nameFace(level: s.level, reader: s.reader))
        }
        let prompt = LinePrompts("חברו בקו כל שער לשמו", chooseFirst: "בחרו את התמונה המתאימה",
                                 chooseSecond: "מה שם השער שבחרתם?",
                                 tip: "עֹמְדוֹת הָיוּ רַגְלֵינוּ בִּשְׁעָרַיִךְ יְרוּשָׁלָ͏ִם · תהלים קכ״ב, ב׳",
                                 solved: "יפה מאוד! התאמתם את כל השערים בלוח",
                                 complete: "יישר כוח! זיהיתם את כל שמונת השערים", next: "לשערים הבאים")
        return LineMatchingBoard(s: s, deck: deck, boardSize: s.level.rawValue + 2, prompt: prompt)
    }
}

extension VisualLibrary.Gate {
    @MainActor func nameFace(level: Level, reader: BoardReader) -> LineFace {
        guard level == .baby else { return LineFace(name) }
        return LineFace(name, labelled: true) {
            GeometryReader { geo in
                let size = geo.size
                let label = LineReading(reader: reader, text: name, size: 19, lines: 1)
                if size.height < 90 && size.width >= 130 {
                    HStack(spacing: 4) {
                        Art(image).frame(width: size.width * 0.4)
                        label.frame(maxWidth: .infinity)
                    }.frame(height: size.height)
                } else {
                    let captionHeight = min(26, size.height * 0.42)
                    VStack(spacing: 0) {
                        Art(image).frame(maxWidth: 148, maxHeight: min(104, size.height - captionHeight))
                        label.frame(height: captionHeight)
                    }.frame(width: size.width, height: size.height)
                }
            }.padding(.trailing, 8)
        }
    }
}

private struct SpokenGatePhoto: View {
    @ObservedObject var reader: BoardReader
    let gate: VisualLibrary.Gate

    var body: some View {
        VStack(spacing: 1) {
            Art(gate.image)
            if let reading = Reading.lookup(gate.name) {
                let span = reader.emphasis(for: reading)
                SpokenText(text: gate.name, active: span, emphasis: .perek(.headline, .bold))
                    .font(.perek(.subheadline)).lineLimit(1).minimumScaleFactor(0.55).frame(height: 22)
                    .opacity(span == nil ? 0 : 1)
                    .accessibilityHidden(span == nil)
            }
        }
    }
}

@MainActor
private enum ProduceHistory {
    static var last = Set<String>()
}

private struct BlessingLines: View {
    @ObservedObject var s: GameSession
    @State private var boards: [[VisualLibrary.BlessingItem]] = []
    private var fragrance: Bool { s.id == "FRAGRANCE" }

    var body: some View {
        let tips = ["התבוננו בציור הקטן ליד כל פרי", "געו בעץ או באדמה כדי לשמוע את הברכה",
                    "מה מברכים לפני שאוכלים כל מאכל בפני עצמו?", "המג״ע א״ש · כל מאכל בפני עצמו, לפני האכילה"]
        let prompt = LinePrompts(fragrance ? "חברו כל ריח לברכה שלו" : "חברו כל מאכל לברכה שלו",
                                 chooseFirst: fragrance ? "בחרו מה להריח" : "בחרו את המאכל",
                                 chooseSecond: "מה מברכים?",
                                 tip: fragrance ? "ביום חול, מריחים כל פריט בנפרד כדי ליהנות מריחו" : tips[s.level.rawValue],
                                 solved: "יפה מאוד! מצאתם את הברכות המתאימות",
                                 complete: fragrance ? "יישר כוח! סיימתם את כל לוחות הריח" : "יישר כוח! סיימתם את כל לוחות הברכות",
                                 next: "ללוח הבא")
        ZStack {
            if !boards.isEmpty {
                LineMatchingBoard(s: s, pages: boards.map { $0.map(pair) },
                                  prompts: Array(repeating: prompt, count: boards.count))
            }
        }.onAppear(perform: deal)
    }

    private func deal() {
        guard boards.isEmpty else { return }
        if fragrance {
            boards = DealHistory.dealFresh(key: "FRAGRANCE:\(s.level.rawValue)", signature: {
                $0.first?.map(\.name).sorted().joined(separator: ",") ?? ""
            }) {
                VisualLibrary.shared.fragranceBoards(s.level)
            }
            return
        }
        var fresh: [[VisualLibrary.BlessingItem]]
        var produce: Set<String>
        repeat {
            fresh = VisualLibrary.shared.blessingBoards(s.level, today: s.today)
            produce = []
            for board in fresh {
                for food in board where food.group == "TREE" || food.group == "GROUND" {
                    produce.insert(food.name)
                }
            }
        } while produce == ProduceHistory.last
        ProduceHistory.last = produce
        boards = fresh
    }

    private func pair(_ item: VisualLibrary.BlessingItem) -> LinePair {
        fragrance ? item.fragrancePair(level: s.level, reader: s.reader) : item.blessingPair(level: s.level)
    }
}

extension VisualLibrary.BlessingItem {
    func fragranceClue(level: Level) -> String? {
        guard level == .little else { return nil }
        switch group {
        case "TREE": return "עץ"
        case "HERB": return "עשב"
        default: return nil
        }
    }

    @MainActor func fragrancePair(level: Level, reader: BoardReader) -> LinePair {
        let clue = fragranceClue(level: level)
        let face = LineFace(name, labelled: true) {
            GeometryReader { g in
                let label = VStack(spacing: 1) {
                    LineReading(reader: reader, text: name, size: min(22, max(13, g.size.height * 0.28)), lines: 2)
                    if let clue {
                        Text(clue).font(.perek(.subheadline, .bold)).foregroundStyle(Color.tealGame)
                            .lineLimit(1).minimumScaleFactor(0.65)
                    }
                }
                if g.size.width >= 130 && g.size.width > g.size.height * 1.7 {
                    HStack(spacing: 4) {
                        Art(image).frame(width: g.size.width * 0.37)
                        label.frame(maxWidth: .infinity)
                    }.frame(height: g.size.height)
                } else {
                    VStack(spacing: 0) {
                        Art(image).frame(height: g.size.height * 0.57)
                        label.frame(height: g.size.height * 0.43)
                    }.frame(width: g.size.width)
                }
            }
        }
        return LinePair(id: image, first: face, second: LineFace(blessing))
    }

    @MainActor func blessingPair(level: Level) -> LinePair {
        let visual = level == .baby || level == .little
        let tree = group == "TREE"
        let picture = tree ? "food_tree" : "food_soil"
        let baby = level == .baby
        let face = LineFace(name, labelled: true) {
            VStack(spacing: 2) {
                Art(image).overlay(alignment: .bottomLeading) {
                    if baby {
                        GeometryReader { g in
                            Art(picture).frame(width: g.size.width * 0.32, height: g.size.height * 0.32)
                                .frame(maxHeight: .infinity, alignment: .bottom)
                        }
                    }
                }
                if !visual { Text(name).lineLimit(1).minimumScaleFactor(0.6) }
            }
        }
        let partner = visual ? LineFace(blessing, labelled: true) { Art(picture) } : LineFace(blessing)
        return LinePair(id: image, first: face, second: partner)
    }
}

struct AnimalComparison {
    let animals: [VisualLibrary.Animal]
    let tall: Bool
    let scaled: Bool
    var height: Int { (tall ? animals.compactMap(\.cm).max() : animals.compactMap(\.cm).min())! }
    var question: String {
        if animals.count == 2 { return tall ? "איזו חיה גבוהה יותר?" : "איזו חיה נמוכה יותר?" }
        return tall ? "איזו חיה הכי גבוהה?" : "איזו חיה הכי נמוכה?"
    }

    static func deal(_ level: Level, today: HebrewDay? = nil) -> [Self] {
        let scaled = level == .baby || level == .little
        let stock = VisualLibrary.shared.animals.filter { $0.cm != nil }
        func apart(_ a: VisualLibrary.Animal, _ b: VisualLibrary.Animal) -> Bool {
            let ratio = Double(b.cm!) / Double(a.cm!)
            return ratio >= (level == .baby ? 2 : 1.55) && (!scaled || ratio <= 5.3)
        }
        var groups: [[VisualLibrary.Animal]] = []
        for a in stock {
            for b in stock where apart(a, b) {
                if level == .teen {
                    for c in stock where apart(b, c) { groups.append([a, b, c]) }
                } else { groups.append([a, b]) }
            }
        }
        var pool = groups.shuffled()
        var usage = [String: Int]()
        var picked: [[VisualLibrary.Animal]] = []
        for _ in 0..<5 {
            guard let best = pool.indices.min(by: { a, b in
                let ca = pool[a].reduce(0) { $0 + usage[$1.name, default: 0] }
                let cb = pool[b].reduce(0) { $0 + usage[$1.name, default: 0] }
                if ca != cb { return ca < cb }
                guard let today else { return false }
                let ma = pool[a].filter { $0.matches(today) }.count
                let mb = pool[b].filter { $0.matches(today) }.count
                return ma > mb
            }) else { break }
            let group = pool.remove(at: best)
            for animal in group { usage[animal.name, default: 0] += 1 }
            picked.append(group)
        }
        let ordered = picked.preferMatching(today) { group, day in group.contains { $0.matches(day) } }
        let directions: [Bool] = level == .baby
            ? Array(repeating: true, count: 5)
            : ([true, true, false, false, Bool.random()]).shuffled()
        return zip(ordered, directions).map { group, tall in
            Self(animals: group.shuffled(), tall: tall, scaled: scaled)
        }
    }
}

private struct AnimalCompare: View {
    @ObservedObject var s: GameSession
    @State private var boards: [AnimalComparison] = []
    @State private var miss: String?

    var body: some View {
        HStack(spacing: 8) {
            if boards.indices.contains(s.stage) {
                let board = boards[s.stage]
                ForEach(board.animals.indices, id: \.self) { i in
                    let item = board.animals[i]
                    let win = item.cm == board.height
                    Button { compare(item, to: board) } label: {
                        VStack {
                            Text(s.solved && win ? "✓" : "\(i + 1)")
                            GeometryReader { g in
                                let ratio = CGFloat(item.cm!) / CGFloat(board.animals.compactMap(\.cm).max()!)
                                let factor = board.scaled ? ratio : 1
                                let height = min(g.size.height, g.size.width * 1.2)
                                Art(item.image).frame(width: g.size.width * factor, height: height * factor)
                                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                            }
                            Text(item.name)
                            if s.solved { Text("כ־\(item.cm!) ס״מ") }
                        }
                        .font(.perek(.headline)).minimumScaleFactor(0.55).lineLimit(1).padding(5)
                        .background(s.solved && win ? Color.green.opacity(0.2) :
                                    miss == item.name ? Color.red.opacity(0.2) : Color.white,
                                    in: RoundedRectangle(cornerRadius: 15))
                    }.buttonStyle(AnswerStyle { s.reader.preview(item.name) })
                }
            }
        }
        .task(id: s.stage) {
            if boards.isEmpty {
                boards = DealHistory.dealFresh(key: "COMPARE:\(s.level.rawValue)",
                                               signature: { "\($0[0].tall):\($0[0].animals.map(\.name).sorted().joined(separator: ","))" }) {
                    AnimalComparison.deal(s.level, today: s.today)
                }
            }
            let board = boards[s.stage]
            miss = nil
            s.begin(total: boards.count, question: board.question,
                    source: board.scaled ? "השוו את גובה החיות עד לכתף" : "חשבו על גובה הכתף של חיה בוגרת במציאות")
            s.onNumber = { i in
                if board.animals.indices.contains(i) { compare(board.animals[i], to: board) }
            }
        }
    }

    private func compare(_ animal: VisualLibrary.Animal, to board: AnimalComparison) {
        if s.solved { s.say(animal.name); return }
        let correct = animal.cm == board.height
        miss = correct ? nil : animal.name
        s.answer(correct)
    }
}
