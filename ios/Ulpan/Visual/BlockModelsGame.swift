import SwiftUI

/// Physical coordinates on the model and the work surface. Both grids have their origin at top left.
struct BlockCell: Hashable {
    let x, y: Int

    init(_ x: Int, _ y: Int) { self.x = x; self.y = y }

    func translated(_ dx: Int, _ dy: Int) -> Self { Self(x + dx, y + dy) }
}

extension Set where Element == BlockCell {
    func relativeCells() -> Self {
        let left = map(\.x).min() ?? 0, top = map(\.y).min() ?? 0
        return Set(map { $0.translated(-left, -top) })
    }

    func quarterTurn() -> Self { Set(map { BlockCell(-$0.y, $0.x) }).relativeCells() }
}

struct BlockBuild {
    struct Piece {
        let color: Int
        let target: Set<BlockCell>
        var shape: Set<BlockCell>
        var oriented: Bool { shape == target.relativeCells() }
        var reading: Reading {
            let name = BlockBuild.palette[color].0
            switch name {
            case "תכלת": return Reading("תכ|לת", "tχˈe|let")
            case "טורקיז": return Reading("טור|קיז", "tuʁ|kˈiz")
            default: return Reading.lookup(name) ?? Reading(name, "")
            }
        }
    }

    static let question = "בנו כמו בדגם"
    static let palette = [
        ("תכלת", "52B7EC"), ("צהוב", "FFC33A"), ("ירוק", "87C44C"), ("אדום", "F0636A"),
        ("סגול", "AE8CEF"), ("טורקיז", "34BCA6"), ("כתום", "FF914C"),
    ]

    // Each letter is a single connected piece. Mirror the entire picture before cutting it up.
    static func patterns(_ level: Level) -> [String] {
        switch level {
        case .baby: []
        case .little: [
            "AAB/ACB/CCB", "AAA/ABB/CCB", "AAB/AAB/CCC", "AAA/BBB/CCC", "ABB/AAB/ACC",
        ]
        case .big: [
            "AABB/ACBB/DCCE/DDDE", "AAAB/CABB/CDDD/CCEE", "AABC/DABC/DDBC/DEEE",
            "ABBB/ACCB/ACCD/AEED", "AAAB/CAAB/CDDB/CDEE", "AABB/ACBB/ACCE/DDDE",
        ]
        case .teen: [
            "AAABB/ACDBB/CCDEE/FDDGE/FFFGG", "AABBB/AAACB/DDECC/DFEGG/DFFFG",
            "AAABB/CDDEB/CDFEB/CFFEG/CCGGG", "AABBC/DAABC/DDEEC/FFGEC/FFGGG",
            "AABBB/ACDEB/ACDEE/FCDEG/FFDGG", "AABCC/ADBBC/DDEEF/DGEEF/GGGFF",
        ]
        }
    }

    static func deal(_ level: Level) -> [Self] {
        patterns(level).shuffled().prefix(4).map { Self($0) }
    }

    let pattern: String
    let side: Int
    let model: [BlockCell: Int]
    private(set) var pieces: [Piece]
    private(set) var placed = Set<Int>()
    private(set) var selected: Int?
    var guide: Int? { selected ?? pieces.indices.first { !placed.contains($0) } }
    var complete: Bool { placed.count == pieces.count }

    init(_ pattern: String, turns: Int = Int.random(in: 0..<4), mirror: Bool = Bool.random()) {
        self.pattern = pattern
        let rows = pattern.split(separator: "/")
        side = rows.count
        var blocks = [Character: Set<BlockCell>]()
        for (y, row) in rows.enumerated() {
            for (x, key) in row.enumerated() {
                var cell = BlockCell(mirror ? side - x - 1 : x, y)
                for _ in 0..<turns { cell = BlockCell(side - cell.y - 1, cell.x) }
                blocks[key, default: []].insert(cell)
            }
        }
        var colors = [BlockCell: Int]()
        var tray = [Piece]()
        var needsTurn = side > 3
        for (color, cells) in zip(Self.palette.indices.shuffled(), blocks.values.shuffled()) {
            for cell in cells { colors[cell] = color }
            var shape = cells.relativeCells()
            // One clockwise turn must be necessary and sufficient. A bar or square cannot teach that.
            if needsTurn && shape.quarterTurn().quarterTurn() != shape {
                shape = shape.quarterTurn().quarterTurn().quarterTurn()
                needsTurn = false
            } else if side == 5 {
                for _ in 0..<Int.random(in: 0..<4) { shape = shape.quarterTurn() }
            }
            tray.append(Piece(color: color, target: cells, shape: shape))
        }
        model = colors
        pieces = tray
    }

    func available(_ index: Int) -> Bool { pieces.indices.contains(index) && !placed.contains(index) }

    mutating func select(_ index: Int) {
        guard available(index) else { return }
        selected = selected == index ? nil : index
    }

    mutating func turn() {
        guard side > 3, let selected else { return }
        pieces[selected].shape = pieces[selected].shape.quarterTurn()
    }

    /// A correct orientation can be dropped on any cell in its destination. Otherwise preserve the grabbed square.
    func footprint(_ index: Int, at cell: BlockCell, handle: BlockCell) -> Set<BlockCell> {
        let piece = pieces[index]
        if piece.target.contains(cell) && piece.oriented { return piece.target }
        return Set(piece.shape.map { $0.translated(cell.x - handle.x, cell.y - handle.y) })
    }

    func fits(_ index: Int, cells: Set<BlockCell>) -> Bool {
        guard available(index) else { return false }
        let piece = pieces[index]
        return cells.count == piece.target.count && cells.relativeCells() == piece.shape &&
            cells.allSatisfy { model[$0] == piece.color }
    }

    /// nil for an ignored event or a correct intermediate step, true only for the last block.
    mutating func place(_ index: Int, at cell: BlockCell, handle: BlockCell? = nil) -> Bool? {
        guard available(index), model[cell] != nil else { return nil }
        let cells = footprint(index, at: cell, handle: handle ?? pieces[index].shape.first!)
        guard fits(index, cells: cells) else { selected = index; return false }
        placed.insert(index)
        selected = nil
        return complete ? true : nil
    }
}

/// The exact same squares drive layout, hit testing and the drag preview.
struct BlockFrames {
    let model, board: CGRect
    let slots: [CGRect]
    let unit: CGFloat

    init(size: CGSize, side: Int, count: Int) {
        let w = max(1, size.width - 16), h = max(1, size.height - 16)
        let rack: CGRect
        let columns: Int
        func square(_ x: CGFloat, _ y: CGFloat, _ edge: CGFloat) -> CGRect {
            CGRect(x: x - edge / 2, y: y - edge / 2, width: edge, height: edge)
        }
        if w > h * 1.35 && w >= 460 {
            let edge = min(h, w * 0.38)
            board = square(8 + w * 0.50, 8 + h / 2, edge)
            model = square(8 + w * 0.855, 8 + h / 2, min(edge * 0.78, w * 0.26))
            rack = CGRect(x: 8, y: 8, width: w * 0.29, height: h)
            columns = count == 7 && w > 3 * h ? 4 : count == 3 ? 2 : 3
        } else if h > w * 1.25 {
            let edge = min(w, h * 0.59)
            board = square(8 + w / 2, 8 + h * 0.70, edge)
            model = square(8 + w * 0.79, 8 + h * 0.19, min(w * 0.41, h * 0.37))
            rack = CGRect(x: 8, y: 8, width: w * 0.55, height: h * 0.37)
            columns = count == 3 ? 2 : 3
        } else {
            let edge = min(w * 0.56, h * 0.61)
            board = square(8 + w * 0.29, 8 + h * 0.31, edge)
            model = square(8 + w * 0.80, 8 + h * 0.31, min(w * 0.38, edge * 0.76))
            rack = CGRect(x: 8, y: 8 + h * 0.66, width: w, height: h * 0.34)
            columns = count == 7 && w < 480 ? 4 : count
        }
        unit = board.width / CGFloat(side)
        let rows = (count + columns - 1) / columns
        let dx = min(rack.width / CGFloat(columns), 122)
        let dy = min(rack.height / CGFloat(rows), 122)
        let edge = max(1, min(dx, dy) - 6)
        slots = (0..<count).map { index in
            let row = index / columns, col = index % columns
            let n = min(columns, count - row * columns)
            let x = rack.midX + (CGFloat(n - 1) / 2 - CGFloat(col)) * dx
            let y = rack.midY + (CGFloat(row) - CGFloat(rows - 1) / 2) * dy
            return square(x, y, edge)
        }
    }

    func cell(at point: CGPoint) -> BlockCell? {
        guard board.contains(point) else { return nil }
        return BlockCell(Int((point.x - board.minX) / unit), Int((point.y - board.minY) / unit))
    }
}

/// Scale the drawing to its card and choose the closest occupied square when the finger lands in empty space.
private struct BlockDrawing {
    let origin: CGPoint
    let unit: CGFloat

    init(_ frame: CGRect, shape: Set<BlockCell>) {
        let columns = CGFloat(shape.map(\.x).max()! + 1), rows = CGFloat(shape.map(\.y).max()! + 1)
        unit = min(frame.width / columns, frame.height / rows) * 0.69
        origin = CGPoint(x: frame.midX - unit * columns / 2, y: frame.midY - unit * rows / 2)
    }

    func handle(_ shape: Set<BlockCell>, at point: CGPoint) -> BlockCell {
        func distance(_ cell: BlockCell) -> CGFloat {
            let x = origin.x + unit * (CGFloat(cell.x) + 0.5) - point.x
            let y = origin.y + unit * (CGFloat(cell.y) + 0.5) - point.y
            return x * x + y * y
        }
        return shape.min { distance($0) < distance($1) }!
    }
}

/// Draw the outer contour of the entire connected block. Internal joins have no dark dividing lines.
private func drawBlock(_ cells: Set<BlockCell>, in context: inout GraphicsContext, origin: CGPoint, unit: CGFloat,
                       color: Color, line: Color = .ink, highlighted: Bool = false) {
    var fill = Path(), edge = Path()
    for cell in cells {
        let x = origin.x + CGFloat(cell.x) * unit, y = origin.y + CGFloat(cell.y) * unit
        let rect = CGRect(x: x, y: y, width: unit, height: unit)
        fill.addRect(rect)
        let a = rect.origin, b = CGPoint(x: rect.maxX, y: y)
        let c = CGPoint(x: rect.maxX, y: rect.maxY), d = CGPoint(x: x, y: rect.maxY)
        if !cells.contains(cell.translated(0, -1)) { edge.move(to: a); edge.addLine(to: b) }
        if !cells.contains(cell.translated(1, 0)) { edge.move(to: b); edge.addLine(to: c) }
        if !cells.contains(cell.translated(0, 1)) { edge.move(to: c); edge.addLine(to: d) }
        if !cells.contains(cell.translated(-1, 0)) { edge.move(to: d); edge.addLine(to: a) }
    }
    context.fill(fill, with: .color(color))
    for cell in cells {
        let center = CGPoint(x: origin.x + (CGFloat(cell.x) + 0.5) * unit, y: origin.y + (CGFloat(cell.y) + 0.5) * unit)
        let radius = unit * 0.21
        let stud = CGRect(x: center.x - radius, y: center.y - radius, width: 2 * radius, height: 2 * radius)
        context.fill(Path(ellipseIn: stud.offsetBy(dx: 0, dy: unit * 0.035)), with: .color(.black.opacity(0.16)))
        context.fill(Path(ellipseIn: stud), with: .linearGradient(Gradient(colors: [.white.opacity(0.45), color]),
                                                                startPoint: stud.origin, endPoint: center))
    }
    let width = max(1, min(2.5, unit * 0.06))
    context.stroke(edge, with: .color(line), style: StrokeStyle(lineWidth: highlighted ? width * 2 : width, lineCap: .round))
}

struct BlockModelsGame: View {
    @ObservedObject var s: GameSession
    @State private var builds = [BlockBuild]()

    var body: some View {
        ZStack {
            if builds.indices.contains(s.stage) {
                BlockPlay(s: s, build: builds[s.stage], total: builds.count).id(s.stage)
            }
        }
        .onAppear {
            if builds.isEmpty {
                builds = DealHistory.dealRounds(key: "BLOCK_MODELS:\(s.level.rawValue)", signature: \.pattern) {
                    BlockBuild.deal(s.level)
                }
            }
        }
    }
}

private struct BlockDrag {
    let index: Int
    let point: CGPoint
    let handle: BlockCell
}

private struct BlockPlay: View {
    @ObservedObject var s: GameSession
    @State var build: BlockBuild
    let total: Int
    @GestureState private var drag: BlockDrag? = nil
    @State private var miss: BlockCell?
    @State private var attempts = 0

    private var guide: Int? { s.hint ? build.guide : nil }
    private var needsTurn: Bool { guide.map { !build.pieces[$0].oriented } ?? false }

    var body: some View {
        VStack(spacing: 4) {
            HStack(spacing: 10) {
                Text(needsTurn ? "סובבו את החלק המסומן" : "חלקים \(build.placed.count) מתוך \(build.pieces.count)")
                    .font(.perek(.headline, .bold)).foregroundStyle(Color.tealGame)
                if build.side > 3 {
                    Button(action: turn) {
                        Label("סיבוב", systemImage: "rotate.right")
                            .font(.perek(.headline, .bold)).foregroundStyle(.white)
                            .padding(.horizontal, 12).frame(minHeight: 44)
                            .background(Color.tealGame, in: Capsule())
                            .overlay(Capsule().strokeBorder(needsTurn ? Color.orange : .clear, lineWidth: 4))
                    }
                    .buttonStyle(.plain).disabled(build.selected == nil || drag != nil)
                    .opacity(build.selected == nil ? 0.5 : 1)
                    .accessibilityIdentifier("block-turn")
                }
            }
            .lineLimit(1).minimumScaleFactor(0.7)
            GeometryReader { space in
                let frames = BlockFrames(size: space.size, side: build.side, count: build.pieces.count)
                ZStack(alignment: .topLeading) {
                    grid(frames.model, sample: true)
                    grid(frames.board, sample: false)
                    ForEach(0..<(build.side * build.side), id: \.self) { cell in
                        target(cell, frames)
                    }
                    ForEach(build.pieces.indices, id: \.self) { index in
                        tray(index, frames)
                    }
                    if let drag { preview(drag, frames) }
                }
                .frame(width: space.size.width, height: space.size.height, alignment: .topLeading)
                .coordinateSpace(name: "block-model")
            }
            .environment(\.layoutDirection, .leftToRight)
        }
        .frame(maxWidth: 1080, maxHeight: 880)
        .onAppear {
            s.begin(total: total, question: BlockBuild.question, source: "גררו חלק אל הלוח או בחרו חלק ואז מקום",
                    hint: true, hintDuration: 4.6)
            s.onNumber = select
            if build.side > 3 { s.onEnter = turn }
        }
        .task(id: attempts) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(600)) } catch { return }
            miss = nil
        }
    }

    private func grid(_ rect: CGRect, sample: Bool) -> some View {
        Canvas { context, size in
            let unit = size.width / CGFloat(build.side)
            for index in 0..<(build.side * build.side) {
                let cell = BlockCell(index % build.side, index / build.side)
                let area = CGRect(x: CGFloat(cell.x) * unit, y: CGFloat(cell.y) * unit, width: unit, height: unit)
                context.fill(Path(area), with: .color(.white))
                context.stroke(Path(area), with: .color(Color(hex: "C7DFDC")), lineWidth: 1.5)
            }
            for index in build.pieces.indices where sample || build.placed.contains(index) || guide == index {
                let piece = build.pieces[index]
                let color = Color(hex: BlockBuild.palette[piece.color].1)
                let hint = guide == index
                drawBlock(piece.target, in: &context, origin: .zero, unit: unit,
                          color: color.opacity(!sample && hint ? 0.38 : 1), line: hint ? .orange : .ink, highlighted: hint)
            }
            if !sample, let miss {
                let area = CGRect(x: unit * CGFloat(miss.x), y: unit * CGFloat(miss.y), width: unit, height: unit)
                context.stroke(Path(area.insetBy(dx: 2, dy: 2)), with: .color(.red), lineWidth: 4)
            }
        }
        .frame(width: rect.width, height: rect.height)
        .padding(5)
        .background(sample ? Color(hex: "FFDB8B") : Color(hex: "9ACAC4"), in: RoundedRectangle(cornerRadius: 8))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(sample ? "כרטיס הדגם" : "לוח הבנייה")
        .accessibilityValue(sample ? modelDescription : "")
        .accessibilityIdentifier(sample ? "block-model" : "block-board")
        .position(x: rect.midX, y: rect.midY)
    }

    private var modelDescription: String {
        (0..<build.side).map { y in
            let row = (0..<build.side).compactMap { x in build.model[BlockCell(x, y)] }
            return "שורה \(y + 1) משמאל " + row.map { BlockBuild.palette[$0].0 }.joined(separator: ", ")
        }.joined(separator: ". ")
    }

    private func target(_ index: Int, _ frames: BlockFrames) -> some View {
        let cell = BlockCell(index % build.side, index / build.side)
        let hinted = guide.map { build.pieces[$0].target.contains(cell) } ?? false
        return Button {
            if let selected = build.selected { place(selected, at: cell) }
        } label: {
            Color.clear.frame(width: frames.unit, height: frames.unit).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel("שורה \(cell.y + 1), עמודה \(cell.x + 1) משמאל")
        .accessibilityValue(hinted ? "רמז" : "")
        .accessibilityIdentifier("block-cell-\(index)")
        .position(x: frames.board.minX + (CGFloat(cell.x) + 0.5) * frames.unit,
                  y: frames.board.minY + (CGFloat(cell.y) + 0.5) * frames.unit)
    }

    private func tray(_ index: Int, _ frames: BlockFrames) -> some View {
        let box = frames.slots[index]
        let piece = build.pieces[index]
        let (name, hex) = BlockBuild.palette[piece.color]
        let placed = build.placed.contains(index)
        let drawing = BlockDrawing(box, shape: piece.shape)
        let active = (drag?.index ?? build.selected) == index
        let outline: Color = guide == index ? .orange : active ? .tealGame : Color(hex: "DECDB0")
        let move = DragGesture(minimumDistance: 6, coordinateSpace: .named("block-model"))
            .updating($drag) { value, held, _ in
                let handle = drawing.handle(piece.shape, at: value.startLocation)
                held = BlockDrag(index: index, point: value.location, handle: handle)
            }
            .onEnded { value in
                guard let cell = frames.cell(at: value.location) else { return }
                place(index, at: cell, handle: drawing.handle(piece.shape, at: value.startLocation))
            }
        return Button { select(index) } label: {
            ZStack(alignment: .topTrailing) {
                RoundedRectangle(cornerRadius: 12).fill(active ? Color(hex: "DFF1E7") : .white)
                if placed {
                    Image(systemName: "checkmark.circle.fill").font(.title2).foregroundStyle(Color.tealGame)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    Canvas { context, _ in
                        let local = CGPoint(x: drawing.origin.x - box.minX, y: drawing.origin.y - box.minY)
                        drawBlock(piece.shape, in: &context, origin: local, unit: drawing.unit, color: Color(hex: hex))
                    }.opacity(drag?.index == index ? 0.25 : 1)
                    Text("\(index + 1)").font(.perek(fixed: min(15, box.width * 0.21), .bold))
                        .foregroundStyle(Color.ink).padding(4)
                }
            }
            .frame(width: box.width, height: box.height)
            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(outline, lineWidth: active || guide == index ? 3 : 1))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(move), preview: { s.reader.preview(piece.reading) }))
        .disabled(placed).allowsHitTesting(!placed)
        .accessibilityLabel("חלק \(index + 1), \(name)")
        .accessibilityValue(placed ? "במקום" : guide == index ? "רמז" : "")
        .accessibilityAddTraits(active ? .isSelected : [])
        .accessibilityIdentifier("block-piece-\(index)")
        .position(x: box.midX, y: box.midY)
    }

    /// The card stays put. Only the colored shape follows the finger at board scale.
    private func preview(_ drag: BlockDrag, _ frames: BlockFrames) -> some View {
        Canvas { context, _ in
            let piece = build.pieces[drag.index]
            let color = Color(hex: BlockBuild.palette[piece.color].1)
            if let cell = frames.cell(at: drag.point) {
                let cells = build.footprint(drag.index, at: cell, handle: drag.handle)
                let fits = build.fits(drag.index, cells: cells)
                drawBlock(cells, in: &context, origin: frames.board.origin, unit: frames.unit,
                          color: color.opacity(0.75), line: fits ? .tealGame : .red, highlighted: true)
            } else {
                let x = drag.point.x - (CGFloat(drag.handle.x) + 0.5) * frames.unit
                let y = drag.point.y - (CGFloat(drag.handle.y) + 0.5) * frames.unit
                drawBlock(piece.shape, in: &context, origin: CGPoint(x: x, y: y), unit: frames.unit, color: color)
            }
        }
        .allowsHitTesting(false).accessibilityHidden(true)
    }

    private func select(_ index: Int) {
        guard !s.solved, build.available(index) else { return }
        miss = nil
        build.select(index)
        s.reader.preview(build.pieces[index].reading)
    }

    private func turn() {
        guard !s.solved, drag == nil else { return }
        miss = nil
        build.turn()
    }

    private func place(_ index: Int, at cell: BlockCell, handle: BlockCell? = nil) {
        guard !s.solved, build.available(index) else { return }
        if build.place(index, at: cell, handle: handle) == false {
            miss = cell
            attempts += 1
            s.answer(false)
        } else {
            miss = nil
            s.dismissHint()
            if build.complete { s.answer(true) }
        }
    }
}
