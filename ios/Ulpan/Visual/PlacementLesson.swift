import SwiftUI

struct PlacementPage {
    enum Kind { case puzzle, silhouette, compass, map, anatomy, elements }

    struct Cut {
        let top, right, bottom, left: Int
    }

    static let directions = ["צפון", "צפון מזרח", "מזרח", "דרום מזרח", "דרום", "דרום מערב", "מערב", "צפון מערב"]
    static let positions = ["למעלה", "למעלה מימין", "מימין", "למטה מימין", "למטה", "למטה משמאל", "משמאל", "למעלה משמאל"]
    let kind: Kind
    let level: Level
    let slots: [Int]
    let tray: [Int]
    let dial: [Int]
    let north: Int
    let turns: [Int: Double]
    let scene: VisualLibrary.Scene?
    let anatomy: AnatomyDiagram?
    let block: Matter.Block?
    let cols, rows: Int
    let cuts: [Cut]
    var hasCutouts: Bool { kind == .anatomy || kind == .silhouette }

    // Distinguish the picture or section of the table, independently of the order of loose pieces.
    var subject: String {
        if let block { return "table:\(block.group):\(block.period)" }
        if let anatomy { return anatomy.base }
        if let scene { return scene.id }
        return "\(slots.sorted()):\(north)"
    }

    func canPlace(at index: Int, found: Set<Int>) -> Bool {
        slots.contains(index) && !found.contains(index)
    }

    init(_ kind: Kind, _ level: Level, _ ids: [Int], dial: [Int] = [], north: Int = 0,
         scene: VisualLibrary.Scene? = nil, anatomy: AnatomyDiagram? = nil, block: Matter.Block? = nil) {
        self.kind = kind
        self.level = level
        self.slots = ids
        self.dial = dial
        self.north = north
        self.scene = scene
        self.anatomy = anatomy
        self.block = block
        var shuffled = ids.shuffled()
        if shuffled == ids && (ids.count > 2 || kind == .puzzle) { shuffled.append(shuffled.removeFirst()) }
        tray = shuffled
        let columns = level.rawValue + 2
        cols = columns
        rows = max(2, columns - 1)
        turns = Dictionary(uniqueKeysWithValues: ids.map {
            ($0, kind == .silhouette && level == .big
                ? [-150.0, -120.0, -60.0, -40.0, -25.0, 25.0, 40.0, 60.0, 120.0, 150.0, 180.0].randomElement()! : 0)
        })
        var borders: [Cut] = []
        if kind == .puzzle {
            for i in ids {
                let top = i < columns ? 0 : -borders[i - columns].bottom
                let left = i % columns == 0 ? 0 : -borders[i - 1].right
                let right = i % columns == columns - 1 ? 0 : Bool.random() ? 1 : -1
                let bottom = i >= ids.count - columns ? 0 : Bool.random() ? 1 : -1
                borders.append(Cut(top: top, right: right, bottom: bottom, left: left))
            }
        }
        cuts = borders
    }

    static func deal(_ id: String, level: Level, day: HebrewDay) -> [Self] {
        let library = VisualLibrary.shared
        if let diagrams = library.anatomy[id] {
            return diagrams.shuffled().map { $0.deal(level) }
        }
        switch id {
        case "ELEMENTS":
            return Matter.shared.blocks.shuffled().prefix(4).map { block in
                let missing = block.elements.indices.shuffled().prefix(level == .big ? 3 : 5)
                return Self(.elements, level, Array(missing), block: block)
            }
        case "JIGSAW":
            let cols = level.rawValue + 2
            let count = cols * max(2, cols - 1)
            return library.paintings(day).map { Self(.puzzle, level, Array(0..<count), scene: $0) }
        case "REFUGE":
            let ids = Array(library.cities.indices)
            guard level == .little else { return [Self(.map, level, ids)] }
            let west = ids.filter { library.cities[$0].west }
            let east = ids.filter { !library.cities[$0].west }
            let first = Array(west.shuffled().prefix(2)) + [east.randomElement()!]
            let mixed = [first, ids.filter { !first.contains($0) }].shuffled()
            return ([west, east].shuffled() + mixed).map { Self(.map, level, $0) }
        case "COMPASS":
            let all = Array(0..<8), main = [0, 2, 4, 6]
            if level == .little {
                let phases = [[0, 4], [2, 6]].shuffled() + [Array(main.shuffled().prefix(3)), main]
                return phases.map { Self(.compass, level, $0, dial: main) }
            }
            if level == .big {
                let given = all.shuffled().prefix(2)
                let finalTurn = [0, 2, 4, 6].randomElement()!
                return [Self(.compass, level, main, dial: main),
                        Self(.compass, level, [1, 3, 5, 7], dial: all),
                        Self(.compass, level, all.filter { !given.contains($0) }, dial: all),
                        Self(.compass, level, all, dial: all, north: finalTurn)]
            }
            return (1...7).shuffled().prefix(4).map { Self(.compass, level, all, dial: all, north: $0) }
        default:
            let n = (level.rawValue + 1) * 2
            let allIds = Array(library.animals.indices)
            var queue = allIds.preferMatching(day) { library.animals[$0].matches($1) }
            var prev = Set<Int>()
            return (0..<5).map { _ in
                var chosen: [Int] = []
                func take(_ candidates: [Int]) {
                    for item in candidates {
                        if chosen.count == n { break }
                        if !chosen.contains(item) { chosen.append(item) }
                    }
                }
                take(queue.filter { !prev.contains($0) })
                let takenFirst = Set(chosen)
                queue.removeAll { takenFirst.contains($0) }
                if chosen.count < n {
                    take(allIds.filter { !prev.contains($0) && !chosen.contains($0) }.shuffled())
                    take(queue.filter { !chosen.contains($0) })
                    take(allIds.filter { !chosen.contains($0) }.shuffled())
                    let finalSet = Set(chosen)
                    queue.removeAll { finalSet.contains($0) }
                    let queuedSet = Set(queue)
                    queue.append(contentsOf: allIds.filter { !finalSet.contains($0) && !queuedSet.contains($0) }.shuffled())
                }
                prev = Set(chosen)
                return Self(.silhouette, level, chosen.shuffled())
            }
        }
    }

    var question: String {
        switch kind {
        case .puzzle: "הרכיבו את התמונה"
        case .compass: "איפה כל כיוון במצפן?"
        case .map: "איפה נמצאות ערי המקלט?"
        case .silhouette: "למי שייך הצל?"
        case .anatomy: "איפה כל חלק באיור?"
        case .elements: "מקמו את היסודות בטבלה"
        }
    }

    var source: String {
        switch kind {
        case .puzzle: scene!.story
        case .compass: "החוד האדום מצביע לצפון · בראשית כ״ח, י״ד"
        case .map: "יהושע כ׳, ז׳–ח׳ · מכות ט׳ ע״ב · המיקומים במפה משוערים"
        case .silhouette: "אפשר גם ללחוץ על איור ואז על הצללית שלו"
        case .anatomy: anatomy!.fact
        case .elements: "טורים הם קבוצות ושורות הן מחזורים · המספר הוא המספר האטומי\nדוגמאות ב־\(Matter.Sample.conditions)"
        }
    }

    func name(_ i: Int) -> String {
        switch kind {
        case .puzzle: "חלק \(tray.firstIndex(of: i)! + 1)"
        case .map: VisualLibrary.shared.cities[i].name
        case .compass: Self.directions[i]
        case .silhouette: VisualLibrary.shared.animals[i].name
        case .anatomy: anatomy!.organs[i].name
        case .elements: block!.elements[i].reading.text
        }
    }

    func cardLabel(_ i: Int) -> String {
        block?.elements[i].label ?? name(i)
    }

    func placeName(_ i: Int) -> String {
        switch kind {
        case .puzzle: return "שורה \(i / cols + 1), עמודה \(i % cols + 1) משמאל"
        case .compass: return Self.positions[(i + north) % 8]
        case .map:
            let city = VisualLibrary.shared.cities[i]
            let region = level == .teen ? ["צפון", "מרכז", "דרום"][i % 3] : city.region
            return region + (city.west ? " ממערב לירדן" : " ממזרח לירדן")
        case .silhouette: return "צללית \(slots.firstIndex(of: i)! + 1)"
        case .anatomy: return anatomy!.organs[i].position
        case .elements: return "קבוצה \(block!.column(i)), מחזור \(block!.row(i))"
        }
    }
}

struct PlacementFrames {
    private let bounds: CGRect
    let field: CGRect
    let destinations, tray: [Int: CGRect]

    init(_ page: PlacementPage, size: CGSize) {
        bounds = CGRect(origin: .zero, size: size)
        if let block = page.block {
            let layout = block.layout(page, in: size)
            field = layout.field
            destinations = layout.destinations
            tray = layout.tray
            return
        }
        if let diagram = page.anatomy {
            let layout = diagram.layout(page, in: size)
            field = layout.field
            destinations = layout.destinations
            tray = layout.tray
            return
        }
        if let scene = page.scene {
            let layout = Self.puzzle(page, in: size, aspect: scene.ratio)
            field = layout.field
            destinations = layout.destinations
            tray = layout.tray
            return
        }
        let side = size.width > size.height * 1.12
        let count = page.slots.count
        let ratio: CGFloat = page.kind == .map ? 1000 / 1200 : 1
        let share: CGFloat = page.kind == .silhouette ? 0.5 : 0.62
        let area = CGRect(x: 0, y: 0, width: side ? size.width * share : size.width,
                          height: side ? size.height : size.height * share)
        let rack = CGRect(x: side ? area.width : 0, y: side ? 0 : area.height,
                          width: side ? size.width - area.width : size.width,
                          height: side ? size.height : size.height - area.height)
        let w = min(area.width, area.height * ratio)
        let fit = CGRect(x: area.midX - w / 2, y: area.midY - w / ratio / 2, width: w, height: w / ratio)
        field = page.kind == .silhouette ? area : fit
        func grid(_ frame: CGRect, _ columns: Int, _ rows: Int, _ cell: Int) -> CGRect {
            let width = frame.width / CGFloat(columns), height = frame.height / CGFloat(rows)
            return CGRect(x: frame.minX + width * CGFloat(cell % columns),
                          y: frame.minY + height * CGFloat(cell / columns), width: width, height: height)
        }
        let columns: Int
        if page.kind == .silhouette { columns = side ? (count == 2 ? 1 : 2) : (count == 6 ? 3 : 2) }
        else { columns = side ? (count <= 4 ? 1 : 2) : min(4, count == 6 ? 3 : count) }
        let rows = (count + columns - 1) / columns
        var pieces: [Int: CGRect] = [:], slots: [Int: CGRect] = [:]
        for (k, i) in page.tray.enumerated() {
            pieces[i] = grid(rack, columns, rows, k).insetBy(dx: 3, dy: 3)
        }
        tray = pieces
        for (k, i) in (page.kind == .compass ? page.dial : page.slots).enumerated() {
            switch page.kind {
            case .puzzle, .anatomy, .elements: break
            case .compass:
                let a = CGFloat(page.north + i) * .pi / 4
                let x = fit.midX + sin(a) * w * 0.379, y = fit.midY - cos(a) * w * 0.39
                slots[i] = CGRect(x: x - w * 0.12, y: y - w * 0.073, width: w * 0.24, height: w * 0.146)
            case .map:
                let city = VisualLibrary.shared.cities[i]
                let x = fit.minX + city.x / 1000 * w, y = fit.minY + city.y / 1200 * fit.height
                slots[i] = CGRect(x: x - w * 0.087, y: y - w * 0.076, width: w * 0.174, height: w * 0.152)
            case .silhouette: slots[i] = grid(area, columns, rows, k).insetBy(dx: 3, dy: 3)
            }
        }
        destinations = slots
    }

    // Test every column count on both axes. Keep the picture large enough to study
    // while leaving room to grab each interlocking piece without covering a neighbour.
    private static func puzzle(_ page: PlacementPage, in size: CGSize, aspect: CGFloat)
        -> (field: CGRect, destinations: [Int: CGRect], tray: [Int: CGRect]) {
        let pad = min(8, size.width / 16, size.height / 16)
        let w = 1 / CGFloat(page.cols), h = 1 / (aspect * CGFloat(page.rows))
        let gap = 0.68 * min(w, h)
        let count = page.slots.count
        var best: CGFloat = -1
        var field = CGRect.zero
        var pieces: [Int: CGRect] = [:], places: [Int: CGRect] = [:]
        for side in [true, false] {
            for cols in 1...count {
                let rows = (count + cols - 1) / cols
                let rackW = CGFloat(cols) * (w + gap), rackH = CGFloat(rows) * (h + gap)
                let big = side ? min(size.height * aspect, (size.width - 4 * pad) / (1 + 0.68 * rackW))
                    : min(size.width, (size.height - 4 * pad) / (1 / aspect + 0.68 * rackH))
                let freeW = side ? size.width - 4 * pad - big : size.width - 2 * pad
                let freeH = side ? size.height - 2 * pad : size.height - 4 * pad - big / aspect
                let small = min(big, freeW / rackW, freeH / rackH)
                let score = big * big * small * (0.65 + 0.35 * CGFloat(count) / CGFloat(rows * cols))
                if score <= best { continue }
                best = score
                let dx = rackW * small + 4 * pad, dy = rackH * small + 4 * pad
                let x = (size.width - big + (side ? dx : 0)) / 2
                let y = (size.height - big / aspect - (side ? 0 : dy)) / 2
                field = CGRect(x: x, y: y, width: big, height: big / aspect)
                let startX = (size.width - rackW * small - (side ? big + 2 * pad : 0)) / 2
                let startY = (size.height - rackH * small + (side ? 0 : big / aspect + 2 * pad)) / 2
                for (k, id) in page.tray.enumerated() {
                    let px = startX + (CGFloat(k % cols) * (w + gap) + gap / 2) * small
                    let py = startY + (CGFloat(k / cols) * (h + gap) + gap / 2) * small
                    pieces[id] = CGRect(x: px, y: py, width: w * small, height: h * small)
                    let left = x + CGFloat(id % page.cols) * w * big
                    let top = y + CGFloat(id / page.cols) * h * big
                    places[id] = CGRect(x: left, y: top, width: w * big, height: h * big)
                }
            }
        }
        return (field, places, pieces)
    }

    func cutoutFrame(_ i: Int, at point: CGPoint) -> CGRect {
        let target = destinations[i]!
        return target.offsetBy(dx: point.x - target.midX, dy: point.y - target.midY)
    }

    func hit(_ point: CGPoint, for i: Int, on page: PlacementPage) -> Int? {
        guard bounds.contains(point) else { return nil }
        let exact = page.slots.first { destinations[$0]!.contains(point) }
        if page.kind != .puzzle, let exact { return exact }
        let box = destinations[i]!
        let edge = min(box.width, box.height) * (page.kind == .puzzle ? 0.24 : 0.18)
        return box.insetBy(dx: -edge, dy: -edge).contains(point) ? i : exact
    }
}

struct PlacementLesson: View {
    @ObservedObject var s: GameSession
    @State private var pages: [PlacementPage] = []
    @State private var caption: VisualLibrary.Scene?

    var body: some View {
        VStack(spacing: 3) {
            if pages.indices.contains(s.stage) {
                let page = pages[s.stage]
                PlacementPlay(s: s, page: page).id(s.stage)
                if let scene = page.scene {
                    Button { caption = scene } label: {
                        Text(scene.caption.isEmpty ? scene.story : scene.caption).lineLimit(2)
                    }
                }
            }
        }
        .onChange(of: caption != nil) { _, shown in s.showingDetail = shown }
        .sheet(item: $caption) { PaintingCaption(scene: $0) }
        .task(id: s.stage) {
            if pages.isEmpty {
                pages = DealHistory.dealRounds(key: "PLACE:\(s.id):\(s.level.rawValue)",
                                               signature: \.subject, detail: { "\($0.tray)" }) {
                    PlacementPage.deal(s.id, level: s.level, day: s.today)
                }
            }
            let page = pages[s.stage]
            s.begin(total: pages.count, question: page.question, source: page.source, hint: true,
                    narration: page.kind == .compass ? [Reading("ה|חוד ה|א|דום מצ|בי|ע ל|צ|פון",
                                                               "ha|χˈud ha|ʔa|dˈom mats|bˈi|a la|tsa|fˈon")] : [])
        }
    }
}

private struct PlacementPlay: View {
    @ObservedObject var s: GameSession
    let page: PlacementPage
    @State private var found = Set<Int>()
    @State private var picked: Int?
    @GestureState private var drag: TrayDrag<Int>? = nil
    private var selection: Int? { drag?.id ?? picked }
    @State private var wrong: Int?
    @State private var errorCount = 0

    var body: some View {
        VStack(spacing: 2) {
            HStack {
                Text("\(found.count) / \(page.slots.count)").monospacedDigit()
                Text(selection == nil ? "גררו חלק או בחרו אותו ואת מקומו" : "בחרו את המקום המתאים")
                    .font(.perek(.subheadline)).lineLimit(1).minimumScaleFactor(0.7)
            }
            GeometryReader { proxy in
                let frames = PlacementFrames(page, size: proxy.size)
                ZStack(alignment: .topLeading) {
                    base(frames.field)
                    ForEach(page.kind == .compass ? page.dial : page.slots, id: \.self) { i in
                        target(i, frames.destinations[i]!)
                    }
                    ForEach(page.tray, id: \.self) { i in
                        if !found.contains(i) { piece(i, frames) }
                    }
                    if page.hasCutouts, let drag {
                        let i = drag.id
                        let preview = frames.cutoutFrame(i, at: drag.point)
                        let art = page.anatomy?.organs[i].art ?? VisualLibrary.shared.animals[i].image
                        Art(art).padding(page.kind == .silhouette ? 6 : 0)
                            .frame(width: preview.width, height: preview.height)
                            .position(x: preview.midX, y: preview.midY)
                            .allowsHitTesting(false).accessibilityHidden(true).zIndex(3)
                    }
                }
                .frame(width: proxy.size.width, height: proxy.size.height, alignment: .topLeading)
                .coordinateSpace(name: "placement")
            }.environment(\.layoutDirection, .leftToRight)
        }
        .task(id: errorCount) {
            guard wrong != nil else { return }
            do { try await Task.sleep(for: .milliseconds(650)) } catch { return }
            wrong = nil
        }
        .task(id: s.hint) {
            guard s.hint else { return }
            do { try await Task.sleep(for: .milliseconds(page.kind == .puzzle ? 3200 : 4200)) } catch { return }
            s.dismissHint()
        }
    }

    private func base(_ rect: CGRect) -> some View {
        Group {
            switch page.kind {
            case .puzzle:
                let opacity = [0.50, 0.32, 0.15, 0.0][page.level.rawValue]
                Art(page.scene!.image).opacity(s.hint || s.solved ? 1 : opacity)
            case .map: RefugeDrawing()
            case .compass: CompassDrawing(north: page.north)
            case .silhouette: Color.clear
            case .anatomy: AnatomyBackground(diagram: page.anatomy!, missing: page.slots)
            case .elements: ElementBackground(block: page.block!, missing: page.slots) { s.reader.read($0) }
            }
        }.frame(width: rect.width, height: rect.height).position(x: rect.midX, y: rect.midY)
    }

    @ViewBuilder private func content(_ i: Int, target: Bool, lifted: Bool = false) -> some View {
        let given = !page.slots.contains(i)
        let visible = !target || found.contains(i) || given || s.hint
        let highlight = s.hint && target && !found.contains(i) && (selection ?? page.tray.first { !found.contains($0) }) == i
        let border: Color = target && wrong == i ? .red : highlight || (!target && selection == i) ? .orange : .tealGame
        if let block = page.block {
            ElementCard(element: block.elements[i], numbered: page.level == .big,
                        display: .init(target: target, found: found.contains(i), wrong: wrong == i,
                                       selected: selection == i, hint: s.hint))
        } else if let diagram = page.anatomy {
            AnatomyPiece(organ: diagram.organs[i], target: target, visible: visible,
                         selected: selection == i, wrong: target && wrong == i, lifted: lifted)
        } else if page.kind == .puzzle {
            PuzzleTile(page: page, i: i, visible: !target || found.contains(i), line: border,
                       bold: highlight || target && wrong == i, done: s.solved)
        } else {
            ZStack {
                RoundedRectangle(cornerRadius: 10).fill(given ? Color.paper : Color.white.opacity(0.95))
                if page.kind == .silhouette {
                    let animal = VisualLibrary.shared.animals[i]
                    Art(animal.image).padding(6).colorMultiply(visible ? .white : .black)
                        .scaleEffect(target && page.level == .big ? 0.73 : 1)
                        .rotationEffect(.degrees(target ? page.turns[i]! : 0))
                        .opacity(lifted ? 0 : 1)
                } else {
                    VStack(spacing: 1) {
                        Text(visible ? page.name(i) : "?" ).font(.perek(.headline))
                        if target && page.kind == .map && page.level != .teen {
                            Text(VisualLibrary.shared.cities[i].region).font(.perek(.caption))
                        }
                    }.padding(2).lineLimit(1).minimumScaleFactor(0.35)
                }
                RoundedRectangle(cornerRadius: 10).stroke(border, lineWidth: border == .tealGame ? 1 : 3)
            }
        }
    }

    /// The accessibility location can include extra clues. Read just the printed part of the slot.
    private func targetPreview(_ i: Int) -> (() -> Void)? {
        let visible = found.contains(i) || !page.slots.contains(i) || s.hint
        switch page.kind {
        case .map:
            if visible { return { s.reader.preview(page.name(i)) } }
            if page.level != .teen { return { s.reader.preview(VisualLibrary.shared.cities[i].region) } }
        case .compass:
            if visible { return { s.reader.preview(page.name(i)) } }
        case .elements:
            guard let element = page.block?.elements[i], wrong != i else { return nil }
            if visible { return { s.reader.preview(element.reading) } }
            if page.level == .big { return { s.reader.preview(String(element.number)) } }
        case .puzzle, .silhouette, .anatomy:
            break
        }
        return nil
    }

    private func target(_ i: Int, _ box: CGRect) -> some View {
        Button {
            if let selection, page.canPlace(at: i, found: found) { place(selection, at: i) }
            else { targetPreview(i)?() }
        } label: {
            content(i, target: true)
                .frame(width: box.width, height: box.height).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: targetPreview(i)))
        .accessibilityIdentifier("placement-place-\(i)")
        .accessibilityLabel(found.contains(i) || !page.slots.contains(i) ||
                            (page.kind == .elements && s.hint && wrong != i) ? page.cardLabel(i) : page.placeName(i))
        .position(x: box.midX, y: box.midY)
    }

    private func piecePreview(_ i: Int) -> (() -> Void)? {
        if let block = page.block { return { s.reader.preview(block.elements[i].reading) } }
        if page.kind == .puzzle || page.kind == .silhouette { return nil }
        return { s.reader.preview(page.name(i)) }
    }

    private func piece(_ i: Int, _ frames: PlacementFrames) -> some View {
        let box = frames.tray[i]!
        let moving = drag?.id == i
        let lifted = moving && page.hasCutouts
        let location = moving && !lifted ? drag!.point : CGPoint(x: box.midX, y: box.midY)
        let movement = DragGesture(minimumDistance: 8, coordinateSpace: .named("placement"))
            .updating($drag) { value, movement, _ in
                if movement == nil {
                    if let block = page.block { s.reader.lift(block.elements[i].reading) }
                    else if page.kind == .anatomy { s.reader.lift(page.name(i)) }
                }
                movement = (i, value.location)
            }
            .onEnded { value in
                if let destination = frames.hit(value.location, for: i, on: page) { s.reader.drop { place(i, at: destination) } }
            }
        return Button {
            picked = picked == i ? nil : i
            if let block = page.block {
                s.reader.read(block.elements[i].reading)
            } else if page.kind != .puzzle {
                let clue = page.kind == .map && page.level == .little
                s.say(clue ? VisualLibrary.shared.cities[i].clue : page.name(i))
            }
        } label: {
            content(i, target: false, lifted: lifted)
                .frame(width: box.width, height: box.height).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: piecePreview(i))).accessibilityLabel(page.cardLabel(i))
        .accessibilityIdentifier("placement-piece-\(i)")
        .position(location).zIndex(moving ? 2 : 1)
    }

    private func place(_ i: Int, at target: Int) {
        guard !s.solved, !found.contains(i), page.canPlace(at: target, found: found) else { return }
        guard i == target else {
            picked = i
            wrong = target
            errorCount += 1
            s.answer(false)
            return
        }
        picked = nil
        wrong = nil
        found.insert(i)
        s.dismissHint()
        if found.count == page.slots.count { s.answer(true) }
    }
}
