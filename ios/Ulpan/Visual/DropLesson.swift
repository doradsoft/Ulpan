import SwiftUI

struct SortingPage {
    struct Item {
        let name, image, destination: String
        var size: Int?
        var role: VisualLibrary.Role?
        var symbol: String?
    }
    let items: [Item]
    let targets: [String]
    let setting: VisualLibrary.Setting?
    let question, instruction, source: String
    var symbols: [String: String] = [:]

    var subject: String { items.map(\.name).sorted().joined(separator: ",") }

    static func deal(_ game: String, _ level: Level, today: HebrewDay? = nil) -> [Self] {
        dealer(game, level, today: today)()
    }

    static func dealer(_ game: String, _ level: Level, today: HebrewDay?) -> () -> [Self] {
        if ["PLATES", "ARK", "ROLES"].contains(game) {
            return { themed(game, level, today: today) }
        }
        let lesson = Classification.load(game)
        return { lesson.deal(level) }
    }

    private static func themed(_ game: String, _ level: Level, today: HebrewDay?) -> [Self] {
        let books = VisualLibrary.shared
        if game == "PLATES" {
            let count = [2, 3, 4, 4][level.rawValue]
            let sizes = [43...52, 44...52, 43...49, 56...62][level.rawValue].shuffled()
            let bread = books.settings.first { $0.id == "BREAD" }!
            let extras = books.settings.filter { $0.id != "BREAD" }
                .preferMatching(today) { $0.matches($1) }.prefix(4)
            return ([bread] + extras).preferMatching(today) { $0.matches($1) }.enumerated().map { n, setting in
                let start = sizes[n]
                let pieces = (0..<count).map { i in
                    let step = (Double(i) * Double(100 - start) / Double(count - 1)).rounded()
                    return Item(name: setting.food, image: setting.image ?? "", destination: String(i),
                                size: start + Int(step))
                }
                let source = setting.id == "BREAD" ? "וְאֶקְחָה פַת לֶחֶם · בראשית י״ח, ה׳" :
                    "השוו את גודל המאכל למקום הפנוי בתוך הכלי"
                let items = pieces.shuffled()
                var targets = items.map(\.destination).shuffled()
                while items.count > 2 && targets == items.map(\.destination) {
                    targets = items.map(\.destination).shuffled()
                }
                return Self(items: items, targets: targets,
                            setting: setting, question: "התאימו כל \(setting.food) ל\(setting.vessel) לפי הגודל",
                            instruction: "גררו מאכל ושחררו מעל הכלי", source: source)
            }
        }
        if game == "ARK" {
            let n = level.rawValue + 1
            let cleanPool = books.animals.filter(\.clean)
            let uncleanPool = books.animals.filter { !$0.clean }
            var cleanQueue = cleanPool.preferMatching(today) { $0.matches($1) }
            var uncleanQueue = uncleanPool.preferMatching(today) { $0.matches($1) }
            var prevNames = Set<String>()
            var seenBoards = Set<Set<String>>()
            func draw(_ count: Int, from queue: inout [VisualLibrary.Animal], pool: [VisualLibrary.Animal]) -> [VisualLibrary.Animal] {
                var picked: [VisualLibrary.Animal] = []
                func take(_ candidates: [VisualLibrary.Animal]) {
                    for item in candidates {
                        if picked.count == count { break }
                        if !picked.contains(where: { $0.name == item.name }) { picked.append(item) }
                    }
                }
                take(queue.filter { !prevNames.contains($0.name) })
                let takenFirst = Set(picked.map(\.name))
                queue.removeAll { takenFirst.contains($0.name) }
                if picked.count < count {
                    let chosenNames = { Set(picked.map(\.name)) }
                    take(pool.filter { !prevNames.contains($0.name) && !chosenNames().contains($0.name) }.shuffled())
                    take(queue.filter { !chosenNames().contains($0.name) })
                    take(pool.filter { !chosenNames().contains($0.name) }.shuffled())
                    let finalNames = chosenNames()
                    queue.removeAll { finalNames.contains($0.name) }
                    let queuedNames = Set(queue.map(\.name))
                    queue.append(contentsOf: pool.filter { !finalNames.contains($0.name) && !queuedNames.contains($0.name) }.shuffled())
                }
                return picked
            }
            return (0..<5).map { _ in
                let (cCount, uCount): (Int, Int)
                switch level {
                case .big:
                    let splits = [(3, 3), (4, 2), (2, 4)]
                    (cCount, uCount) = splits.randomElement()!
                case .teen:
                    let splits = [(4, 4), (5, 3), (3, 5)]
                    (cCount, uCount) = splits.randomElement()!
                default:
                    (cCount, uCount) = (n, n)
                }
                var clean = draw(cCount, from: &cleanQueue, pool: cleanPool)
                let unclean = draw(uCount, from: &uncleanQueue, pool: uncleanPool)
                if seenBoards.contains(Set((clean + unclean).map(\.name))) {
                    let cleanNames = Set(clean.map(\.name))
                    if let swap = cleanPool.first(where: { !cleanNames.contains($0.name) }) { clean[0] = swap }
                }
                let chosen = clean + unclean
                prevNames = Set(chosen.map(\.name))
                seenBoards.insert(prevNames)
                let pieces = chosen.map { animal in
                    Item(name: animal.name, image: animal.image,
                         destination: animal.clean ? "טהורות · שביעיות" : "טמאות · זוגות")
                }
                return Self(items: pieces.shuffled(), targets: ["טהורות · שביעיות", "טמאות · זוגות"].shuffled(),
                            setting: nil, question: "מיינו את החיות לתבת נח", instruction: "גררו כל חיה לקבוצה שלה",
                            source: "שִׁבְעָה שִׁבְעָה ... שְׁנַיִם אִישׁ וְאִשְׁתּוֹ · בראשית ז׳, ב׳")
            }
        }
        let groups = ["KOHEN", "LEVI", "YISRAEL"].shuffled()
        let names = ["KOHEN": "כהן", "LEVI": "לוי", "YISRAEL": "ישראל"]
        let decks: [String: [VisualLibrary.Role]] = Dictionary(grouping: books.roles, by: \.group).mapValues { pool in
            let first = pool.preferMatching(today) { $0.matches($1) }
            let second = [first[0]] + [first[1], first[2]].shuffled() + [first[3], first[4]].shuffled()
            return first + second
        }
        var indices: [String: Int] = [:]
        return (0..<5).map { board in
            var pieces: [Item] = []
            var source: [String] = []
            for group in groups {
                let deck = decks[group]!
                let extra = level == .teen || (level == .big && groups[board % 3] == group)
                for _ in 0..<(extra ? 2 : 1) {
                    let role = deck[indices[group, default: 0] % deck.count]
                    indices[group, default: 0] += 1
                    pieces.append(Item(name: role.name, image: role.image, destination: names[group]!, role: role))
                }
            }
            if pieces.contains(where: { $0.role?.ordinal != nil }) {
                source.append("סדר העליות הרגיל כששלושתם בבית הכנסת")
            }
            if pieces.contains(where: { $0.role?.emphasis == "האב" }) {
                source.append("בפדיון הבן מדובר כאן בבכור לאם בת ישראל")
            }
            if source.isEmpty { source.append("חפשו את המקור מתחת לכל כרטיס שמיינתם") }
            return Self(items: pieces.shuffled(), targets: names.values.shuffled(), setting: nil,
                        question: "למי מתאים כל כרטיס, לכהן, ללוי או לישראל?", instruction: "גררו כל כרטיס לקבוצה שלו",
                        source: source.joined(separator: "\n"))
        }
    }
}

struct DropLesson: View {
    @ObservedObject var s: GameSession
    @State private var pages: [SortingPage] = []

    var body: some View {
        ZStack {
            if pages.indices.contains(s.stage) {
                DropPlay(s: s, page: pages[s.stage]).id(s.stage)
            }
        }.task(id: s.stage) {
            if pages.isEmpty {
                pages = DealHistory.dealRounds(key: "DROP:\(s.id):\(s.level.rawValue)",
                                               signature: \.subject,
                                               detail: { $0.targets.joined(separator: ",") },
                                               build: SortingPage.dealer(s.id, s.level, today: s.today))
            }
            let page = pages[s.stage]
            s.begin(total: pages.count, question: page.question, source: page.source, hint: !page.symbols.isEmpty)
        }
    }
}

private struct DropLayout {
    let objects: [CGRect]
    let goals: [CGRect]
    let width, height, shelf: CGFloat

    init(_ page: SortingPage, _ size: CGSize) {
        let rows = page.items.count > 4 ? 2 : 1
        let cols = page.items.count / rows
        let h = max(10, (size.height - 38) / 2)
        width = size.width
        height = size.height
        shelf = h
        let cw = size.width / CGFloat(cols), ch = h / CGFloat(rows)
        objects = page.items.indices.map { i in
            CGRect(x: CGFloat(cols - 1 - i % cols) * cw, y: CGFloat(i / cols) * ch,
                   width: cw, height: ch).insetBy(dx: 3, dy: 3)
        }
        let tw = size.width / CGFloat(page.targets.count)
        goals = page.targets.indices.map { i in
            CGRect(x: CGFloat(page.targets.count - 1 - i) * tw, y: size.height - h,
                   width: tw, height: h).insetBy(dx: 3, dy: 3)
        }
    }

    func lane(_ point: CGPoint) -> Int? {
        guard point.y >= shelf, point.y <= height, point.x >= 0, point.x <= width, width > 0 else { return nil }
        return goals.count - 1 - min(goals.count - 1, Int(point.x / width * CGFloat(goals.count)))
    }
}

private struct DropPlay: View {
    struct Falling: Identifiable {
        let id = UUID()
        let piece, target: Int
        let from, to: CGPoint
    }
    @ObservedObject var s: GameSession
    let page: SortingPage
    @State private var placed: [Int] = []
    @State private var selection: Int?
    @GestureState private var drag: TrayDrag<Int>? = nil
    @State private var flight: Falling?
    @State private var position: CGPoint?

    private var guide: Int? {
        guard s.hint, flight == nil else { return nil }
        return drag?.id ?? selection ?? page.items.indices.first { !placed.contains($0) }
    }

    var body: some View {
        GeometryReader { g in
            let layout = DropLayout(page, g.size)
            ZStack(alignment: .topLeading) {
                Text(s.solved ? "✓" : page.instruction)
                    .font(.perek(.headline)).lineLimit(1).minimumScaleFactor(0.55).foregroundStyle(Color.tealGame)
                    .position(x: g.size.width / 2, y: g.size.height / 2)
                ForEach(page.targets.indices, id: \.self) { i in lane(i, layout).disabled(s.solved) }
                ForEach(page.items.indices, id: \.self) { i in piece(i, layout) }
            }
            .frame(width: g.size.width, height: g.size.height, alignment: .topLeading)
            .coordinateSpace(name: "table").modifier(HasCards { page.items.indices.flatMap { [placed.contains($0), selection == $0, flight?.piece == $0] } })
            .disabled(flight != nil)
        }
        .environment(\.layoutDirection, .leftToRight)
        .task(id: flight?.id) {
            guard let move = flight else { return }
            let clock = ContinuousClock()
            let start = clock.now
            while !Task.isCancelled {
                let duration = start.duration(to: clock.now).components
                let seconds = Double(duration.seconds) + Double(duration.attoseconds) * 1e-18
                let t = CGFloat(min(1, seconds / 0.4))
                position = CGPoint(x: move.from.x + (move.to.x - move.from.x) * t,
                                   y: move.from.y + (move.to.y - move.from.y) * t * t)
                if t == 1 { break }
                do { try await Task.sleep(for: .milliseconds(16)) } catch { return }
            }
            guard !Task.isCancelled else { return }
            if page.items[move.piece].destination == page.targets[move.target] {
                placed.append(move.piece)
                if placed.count == page.items.count { s.reader.drop { s.answer(true) } }
            } else {
                s.reader.drop { s.answer(false) }
                withAnimation(.easeOut(duration: 0.28)) { position = nil }
                do { try await Task.sleep(for: .milliseconds(280)) } catch { return }
            }
            selection = nil
            flight = nil
            position = nil
        }
    }

    private func release(_ i: Int, into target: Int, from point: CGPoint, layout: DropLayout) {
        guard flight == nil, !placed.contains(i) else { return }
        s.dismissHint()
        let area = layout.goals[target]
        let start = CGPoint(x: point.x, y: min(point.y, area.midY - layout.height * 0.16))
        selection = i
        position = start
        flight = Falling(piece: i, target: target, from: start, to: CGPoint(x: area.midX, y: area.midY))
    }

    private func piece(_ i: Int, _ layout: DropLayout) -> some View {
        let box = layout.objects[i], item = page.items[i]
        let origin = CGPoint(x: box.midX, y: box.midY)
        let active = (drag?.id ?? selection) == i
        let center = active ? position ?? drag?.point ?? origin : origin
        let completed = placed.contains(i)
        let sample = Matter.Sample.sorting(s.id, symbol: item.symbol)
        let label = sample?.label(item.name, symbol: item.symbol ?? "") ?? item.name
        let suffix = page.setting == nil ? "" : " בגודל \((Int(item.destination) ?? 0) + 1) מתוך \(page.items.count)"
        let movement = DragGesture(minimumDistance: 8, coordinateSpace: .named("table"))
            .updating($drag) { value, current, _ in
                guard !completed, flight == nil else { return }
                if current == nil {
                    s.pairs.lift()
                    if page.setting == nil { s.reader.lift(item.name) }
                }
                current = (i, value.location)
                s.pairs.over("table", value.location)
            }
            .onEnded { value in
                guard !completed, flight == nil else { return }
                if let target = layout.lane(value.location) { s.pairs.drop("table", value.location) { release(i, into: target, from: value.location, layout: layout) } }
            }
        return Button {
            if completed { s.reader.preview(item.name); return }
            s.pairs.tap("table", read: { s.say(item.name) }, drop: { point in if let target = layout.lane(point) { release(i, into: target, from: origin, layout: layout) } }, otherwise: {
                selection = active ? nil : i
                s.say(item.name)
            })
        } label: {
            ZStack {
                RoundedRectangle(cornerRadius: 12).fill(active || guide == i ? Color.yellow.opacity(0.24) : .white)
                if let sample, let symbol = item.symbol {
                    SampleCard(sample: sample, name: item.name, symbol: symbol)
                        .padding(4)
                        .overlay(alignment: .topLeading) {
                            if completed {
                                Image(systemName: "checkmark.circle.fill").foregroundStyle(Color.tealGame)
                                    .background(.white, in: Circle()).padding(3)
                            }
                        }
                } else if completed {
                    VStack(spacing: 1) {
                        Image(systemName: "checkmark.circle.fill").foregroundStyle(Color.tealGame)
                        if let role = item.role {
                            Text(role.source).font(.perek(.caption)).minimumScaleFactor(0.6).lineLimit(2)
                        }
                    }
                } else if let symbol = item.symbol {
                    VStack(spacing: 2) {
                        Text(symbol).font(.perek(fixed: min(46, box.height * 0.43), .bold))
                            .environment(\.layoutDirection, .leftToRight)
                            .minimumScaleFactor(0.18).lineLimit(1).foregroundStyle(Color.tealGame)
                        Text(item.name).font(.perek(.headline)).minimumScaleFactor(0.5).lineLimit(item.name.wordLines)
                    }.padding(3)
                } else if let setting = page.setting {
                    TableDrawing(setting: setting, size: item.size!, vessel: false, food: true)
                } else {
                    VStack(spacing: 1) {
                        Art(item.image).overlay(alignment: .topTrailing) {
                            if let n = item.role?.ordinal {
                                Text("\(n)").bold().padding(3).background(Color.paper, in: Circle())
                            }
                        }
                        roleText(item).font(.perek(.subheadline)).minimumScaleFactor(0.58).lineLimit(3)
                    }.padding(3)
                }
                RoundedRectangle(cornerRadius: 12).stroke(active ? Color.orange : Color.tealGame.opacity(0.25))
            }
            .environment(\.layoutDirection, .rightToLeft)
            .frame(width: box.width, height: box.height)
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: page.setting == nil ? { s.reader.preview(item.name) } : nil))
        .disabled(completed ? sample == nil : s.solved)
        .accessibilityLabel(label + suffix + (completed ? " הושלם " + (item.role?.source ?? "") : ""))
        .position(center).zIndex(active ? 1 : 0)
    }

    private func roleText(_ item: SortingPage.Item) -> Text {
        if let emphasis = item.role?.emphasis, item.name.hasPrefix(emphasis) {
            return Text(emphasis).bold().foregroundColor(.tealGame) + Text(String(item.name.dropFirst(emphasis.count)))
        }
        return Text(item.name).bold()
    }

    private func lane(_ i: Int, _ layout: DropLayout) -> some View {
        let box = layout.goals[i], goal = page.targets[i]
        let occupants = placed.filter { page.items[$0].destination == goal }
        let lit = flight?.target == i || drag.flatMap({ layout.lane($0.point) }) == i ||
            guide.map { page.items[$0].destination == goal } == true
        let title = page.setting.map { "\($0.vessel) בגודל \((Int(goal) ?? 0) + 1) מתוך \(page.targets.count)" } ?? goal
        return Button {
            if let sel = selection {
                let rect = layout.objects[sel]
                release(sel, into: i, from: CGPoint(x: rect.midX, y: rect.midY), layout: layout)
            } else if page.setting == nil { s.reader.preview(goal) }
        } label: {
            ZStack {
                RoundedRectangle(cornerRadius: 12).fill(lit ? Color.orange.opacity(0.3) : Color.tealGame.opacity(0.1))
                if let setting = page.setting {
                    let size = page.items.first { $0.destination == goal }!.size!
                    TableDrawing(setting: setting, size: size, vessel: true, food: !occupants.isEmpty)
                } else {
                    VStack(spacing: 2) {
                        Text(goal).font(.perek(.headline)).minimumScaleFactor(0.5).lineLimit(1)
                            .padding(2).frame(maxWidth: .infinity)
                            .foregroundStyle(.white)
                            .background(goal.hasPrefix("טמאות") ? Color.indigo : .tealGame,
                                        in: RoundedRectangle(cornerRadius: 7))
                        if let icon = page.symbols[goal] {
                            if occupants.isEmpty {
                                Text(icon).font(.perek(fixed: min(42, box.height * 0.4)))
                            }
                            ForEach(occupants, id: \.self) { index in
                                Text("✓ " + page.items[index].name).font(.perek(.headline))
                                    .minimumScaleFactor(0.5).lineLimit(page.items[index].name.wordLines).foregroundStyle(Color.tealGame)
                            }
                        } else if s.id == "ARK" {
                            let copies = goal.hasPrefix("טהורות") ? 7 : 2
                            let capacity = max(occupants.count, page.items.count / 2)
                            ForEach(0..<capacity, id: \.self) { row in
                                if occupants.indices.contains(row) {
                                    let animal = page.items[occupants[row]]
                                    MultipliedAnimals(image: animal.image, count: copies)
                                        .accessibilityLabel("\(animal.name) · קבוצה של \(copies)")
                                } else {
                                    HStack(spacing: 0) {
                                        ForEach(0..<copies, id: \.self) { _ in
                                            Circle().fill(Color.tealGame.opacity(0.25))
                                                .frame(maxWidth: 9, maxHeight: 9)
                                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                                        }
                                    }
                                }
                            }
                            ArkHull().frame(height: min(23, box.height * 0.17))
                        } else {
                            HStack(spacing: 2) {
                                ForEach(occupants, id: \.self) { index in
                                    Art(page.items[index].image)
                                }
                            }
                        }
                    }.padding(4).environment(\.layoutDirection, .rightToLeft)
                }
            }.frame(width: box.width, height: box.height)
        }
        .buttonStyle(AnswerStyle(preview: { if page.setting == nil { s.reader.preview(goal) } })).modifier(Placed(space: "table") { _ in })
        .accessibilityLabel(title).accessibilityValue("הונחו \(occupants.count)")
        .position(x: box.midX, y: box.midY)
    }
}

private struct ArkHull: View {
    var body: some View {
        Canvas { context, size in
            let w = size.width, h = size.height
            let water = CGRect(x: 0, y: h * 0.55, width: w, height: h * 0.45)
            context.fill(Path(water), with: .color(Color(hex: "85C7D6")))
            var hull = Path()
            hull.move(to: .zero)
            hull.addLine(to: CGPoint(x: w, y: 0))
            hull.addQuadCurve(to: CGPoint(x: w * 0.8, y: h * 0.9), control: CGPoint(x: w * 0.93, y: h * 0.9))
            hull.addLine(to: CGPoint(x: w * 0.2, y: h * 0.9))
            hull.addQuadCurve(to: .zero, control: CGPoint(x: w * 0.07, y: h * 0.9))
            context.fill(hull, with: .color(Color(hex: "9A5526")))
            context.fill(Path(CGRect(x: 0, y: 0, width: w, height: h * 0.22)), with: .color(Color(hex: "EAAA54")))
            for i in 0..<7 {
                let x = (0.21 + CGFloat(i) * 0.096) * w
                let rivet = CGRect(x: x - h * 0.09, y: h * 0.43, width: h * 0.18, height: h * 0.18)
                context.fill(Path(ellipseIn: rivet), with: .color(.paper))
            }
        }
    }
}

private struct MultipliedAnimals: View {
    let image: String
    let count: Int
    @State private var open = false

    var body: some View {
        GeometryReader { g in
            let width = min(g.size.width / CGFloat(count), g.size.height * 1.4)
            ForEach(0..<count, id: \.self) { i in
                let offset = CGFloat(i) - CGFloat(count - 1) / 2
                Art(image).frame(width: width, height: g.size.height)
                    .position(x: g.size.width / 2 + (open ? offset * width : 0), y: g.size.height / 2)
            }
        }.onAppear { withAnimation(.easeOut(duration: 0.54)) { open = true } }
    }
}
