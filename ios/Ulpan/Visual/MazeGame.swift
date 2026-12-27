import CoreMotion
import SwiftUI

struct MazeCell: Hashable {
    let col, row: Int
}

enum MazeDir: Int, CaseIterable {
    case north = 0, east = 1, south = 2, west = 3

    var dc: Int {
        switch self {
        case .east: 1
        case .west: -1
        default: 0
        }
    }

    var dr: Int {
        switch self {
        case .north: -1
        case .south: 1
        default: 0
        }
    }

    var bit: Int { 1 << rawValue }

    var opposite: MazeDir {
        switch self {
        case .north: .south
        case .east: .west
        case .south: .north
        case .west: .east
        }
    }
}

struct MazeGrid {
    let cols, rows: Int
    let passages: [Int]
    let start, goal: MazeCell

    func inBounds(_ col: Int, _ row: Int) -> Bool {
        col >= 0 && col < cols && row >= 0 && row < rows
    }

    func isOpen(_ col: Int, _ row: Int, _ dir: MazeDir) -> Bool {
        inBounds(col, row) && (passages[row * cols + col] & dir.bit) != 0
    }

    func canStep(from: MazeCell, dir: MazeDir) -> MazeCell? {
        guard isOpen(from.col, from.row, dir) else { return nil }
        let nc = from.col + dir.dc
        let nr = from.row + dir.dr
        return inBounds(nc, nr) ? MazeCell(col: nc, row: nr) : nil
    }

    func straightLinePath(from: MazeCell, to target: MazeCell) -> [MazeCell]? {
        guard from != target else { return nil }
        let dir: MazeDir
        if from.col == target.col && target.row < from.row { dir = .north }
        else if from.col == target.col && target.row > from.row { dir = .south }
        else if from.row == target.row && target.col > from.col { dir = .east }
        else if from.row == target.row && target.col < from.col { dir = .west }
        else { return nil }
        var steps = [MazeCell]()
        var cur = from
        while cur != target {
            guard let next = canStep(from: cur, dir: dir) else { return nil }
            cur = next
            steps.append(cur)
        }
        return steps
    }

    func shortestPath(from: MazeCell) -> [MazeCell] {
        var visited: Set<MazeCell> = [from]
        var parent = [MazeCell: MazeCell]()
        var queue = [from]
        var head = 0
        while head < queue.count {
            let cur = queue[head]
            head += 1
            if cur == goal { break }
            for dir in MazeDir.allCases {
                guard let next = canStep(from: cur, dir: dir), !visited.contains(next) else { continue }
                visited.insert(next)
                parent[next] = cur
                queue.append(next)
            }
        }
        guard visited.contains(goal) else { return [from] }
        var path = [MazeCell]()
        var cur: MazeCell? = goal
        while let node = cur {
            path.append(node)
            if node == from { break }
            cur = parent[node]
        }
        return path.reversed()
    }

    func stepBall(
        bx: Double, by: Double, vx: Double, vy: Double,
        ax: Double, ay: Double, dt: Double, radius: Double = 0.28
    ) -> (Double, Double, Double, Double) {
        let damping = 0.90
        var nvx = min(4.2, max(-4.2, (vx + ax * dt) * damping))
        var nvy = min(4.2, max(-4.2, (vy + ay * dt) * damping))
        var nx = bx + nvx * dt
        var ny = by + nvy * dt

        let col = min(cols - 1, max(0, Int(bx)))
        let row = min(rows - 1, max(0, Int(by)))

        if !isOpen(col, row, .west) && nx < Double(col) + radius { nx = Double(col) + radius; nvx = max(0, nvx) }
        if !isOpen(col, row, .east) && nx > Double(col) + 1 - radius { nx = Double(col) + 1 - radius; nvx = min(0, nvx) }
        if !isOpen(col, row, .north) && ny < Double(row) + radius { ny = Double(row) + radius; nvy = max(0, nvy) }
        if !isOpen(col, row, .south) && ny > Double(row) + 1 - radius { ny = Double(row) + 1 - radius; nvy = min(0, nvy) }

        let fx = nx - Double(col)
        let fy = ny - Double(row)
        if fx < radius && fy < radius && (!isOpen(col, row, .west) || !isOpen(col, row, .north)) {
            if abs(fx - radius) < abs(fy - radius) { nx = Double(col) + radius } else { ny = Double(row) + radius }
        }
        if fx > 1 - radius && fy < radius && (!isOpen(col, row, .east) || !isOpen(col, row, .north)) {
            if abs(1 - radius - fx) < abs(fy - radius) { nx = Double(col) + 1 - radius } else { ny = Double(row) + radius }
        }
        if fx < radius && fy > 1 - radius && (!isOpen(col, row, .west) || !isOpen(col, row, .south)) {
            if abs(fx - radius) < abs(1 - radius - fy) { nx = Double(col) + radius } else { ny = Double(row) + 1 - radius }
        }
        if fx > 1 - radius && fy > 1 - radius && (!isOpen(col, row, .east) || !isOpen(col, row, .south)) {
            if abs(1 - radius - fx) < abs(1 - radius - fy) { nx = Double(col) + 1 - radius } else { ny = Double(row) + 1 - radius }
        }

        nx = min(Double(cols) - radius, max(radius, nx))
        ny = min(Double(rows) - radius, max(radius, ny))
        return (nx, ny, nvx, nvy)
    }

    static func generate(cols: Int, rows: Int) -> MazeGrid {
        var passages = Array(repeating: 0, count: cols * rows)
        var visited = Array(repeating: false, count: cols * rows)
        let corners = [
            (MazeCell(col: 0, row: 0), MazeCell(col: cols - 1, row: rows - 1)),
            (MazeCell(col: cols - 1, row: 0), MazeCell(col: 0, row: rows - 1)),
            (MazeCell(col: 0, row: rows - 1), MazeCell(col: cols - 1, row: 0)),
            (MazeCell(col: cols - 1, row: rows - 1), MazeCell(col: 0, row: 0)),
        ]
        let (start, goal) = corners.randomElement()!
        var stack = [start]
        visited[start.row * cols + start.col] = true
        while let cur = stack.last {
            let neighbors = MazeDir.allCases.compactMap { dir -> (MazeDir, MazeCell)? in
                let nc = cur.col + dir.dc
                let nr = cur.row + dir.dr
                if nc >= 0 && nc < cols && nr >= 0 && nr < rows && !visited[nr * cols + nc] {
                    return (dir, MazeCell(col: nc, row: nr))
                }
                return nil
            }
            if neighbors.isEmpty {
                stack.removeLast()
            } else {
                let (dir, next) = neighbors.randomElement()!
                passages[cur.row * cols + cur.col] |= dir.bit
                passages[next.row * cols + next.col] |= dir.opposite.bit
                visited[next.row * cols + next.col] = true
                stack.append(next)
            }
        }
        return MazeGrid(cols: cols, rows: rows, passages: passages, start: start, goal: goal)
    }

    static func deal(gyro: Bool, level: Level) -> [MazeGrid] {
        let size: Int = if gyro {
            switch level {
            case .baby: 4
            case .little: 5
            case .big: 7
            case .teen: 9
            }
        } else {
            switch level {
            case .baby: 4
            case .little: 6
            case .big: 8
            case .teen: 11
            }
        }
        return (0..<3).map { _ in generate(cols: size, rows: size) }
    }
}

struct MazeGame: View {
    @ObservedObject var s: GameSession
    let gyro: Bool
    @State private var grids = [MazeGrid]()

    var body: some View {
        ZStack {
            if grids.indices.contains(s.stage) {
                if gyro {
                    GyroMazeBoard(s: s, grid: grids[s.stage], total: grids.count).id(s.stage)
                } else {
                    ClassicMazeBoard(s: s, grid: grids[s.stage], total: grids.count).id(s.stage)
                }
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if grids.isEmpty {
                grids = DealHistory.dealFresh(key: "\(gyro ? "GYRO_" : "")MAZE:\(s.level.rawValue)",
                                              signature: { "\($0[0].start.col),\($0[0].start.row):\($0[0].passages[0])" }) {
                    MazeGrid.deal(gyro: gyro, level: s.level)
                }
            }
        }
    }
}

private struct ClassicMazeBoard: View {
    @ObservedObject var s: GameSession
    let grid: MazeGrid
    let total: Int
    @State private var position: MazeCell
    @State private var trail: [MazeCell]

    init(s: GameSession, grid: MazeGrid, total: Int) {
        self.s = s
        self.grid = grid
        self.total = total
        _position = State(initialValue: grid.start)
        _trail = State(initialValue: [grid.start])
    }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { geo in
                let side = min(geo.size.width, geo.size.height, 440)
                let hintPath = s.hint ? Array(grid.shortestPath(from: position).prefix(6)) : []
                ZStack {
                    RoundedRectangle(cornerRadius: 20).fill(.white)
                    RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "B5D3CF"), lineWidth: 1.5)
                    Canvas { ctx, size in
                        drawMaze(in: &ctx, size: size, grid: grid, trail: trail, hintPath: hintPath)
                        let cw = size.width / CGFloat(grid.cols)
                        let ch = size.height / CGFloat(grid.rows)
                        drawDisc(in: &ctx,
                                 center: CGPoint(x: (CGFloat(position.col) + 0.5) * cw, y: (CGFloat(position.row) + 0.5) * ch),
                                 radius: min(cw, ch) * 0.30,
                                 color: s.solved ? Color(hex: "1F9D55") : Color.tealGame)
                    }
                    .padding(10)
                    .contentShape(Rectangle())
                    .gesture(DragGesture(minimumDistance: 0).onChanged { value in
                        guard !s.solved else { return }
                        let inner = max(1, side - 20)
                        let c = min(grid.cols - 1, max(0, Int((value.location.x - 10) / (inner / CGFloat(grid.cols)))))
                        let r = min(grid.rows - 1, max(0, Int((value.location.y - 10) / (inner / CGFloat(grid.rows)))))
                        stepTo(MazeCell(col: c, row: r))
                    })
                }
                .frame(width: side, height: side)
                .position(x: geo.size.width / 2, y: geo.size.height / 2)
                .accessibilityIdentifier("maze-board")
            }
            mazePad(prefix: "maze", enabled: !s.solved) { move($0) }
        }
        .onAppear {
            s.begin(total: total, question: "מצאו את הדרך אל היציאה",
                    source: "גררו אצבע במסדרונות או השתמשו בחצים כדי להגיע לכוכב", hint: true)
            s.onNumber = { idx in
                if let dir = MazeDir(rawValue: idx) { move(dir) }
            }
        }
    }

    private func move(_ dir: MazeDir) {
        guard !s.solved, let next = grid.canStep(from: position, dir: dir) else { return }
        s.dismissHint()
        position = next
        if trail.count >= 2 && trail[trail.count - 2] == next { trail.removeLast() } else { trail.append(next) }
        if next == grid.goal { s.answer(true) }
    }

    private func stepTo(_ target: MazeCell) {
        guard !s.solved, let path = grid.straightLinePath(from: position, to: target) else { return }
        s.dismissHint()
        for step in path {
            position = step
            if trail.count >= 2 && trail[trail.count - 2] == step { trail.removeLast() } else { trail.append(step) }
        }
        if position == grid.goal { s.answer(true) }
    }
}

private final class TiltMonitor: ObservableObject {
    private let manager = CMMotionManager()
    var ax: Double = 0
    var ay: Double = 0

    func start() {
        guard manager.isDeviceMotionAvailable else { return }
        manager.deviceMotionUpdateInterval = 1.0 / 30.0
        manager.startDeviceMotionUpdates(to: .main) { [weak self] motion, _ in
            guard let g = motion?.gravity else { return }
            let gx = max(-1, min(1, g.x))
            let gy = max(-1, min(1, -g.y))
            self?.ax = abs(gx) > 0.06 ? gx * 13.0 : 0
            self?.ay = abs(gy) > 0.06 ? gy * 13.0 : 0
        }
    }

    func stop() {
        manager.stopDeviceMotionUpdates()
        ax = 0
        ay = 0
    }
}

private struct GyroMazeBoard: View {
    @ObservedObject var s: GameSession
    let grid: MazeGrid
    let total: Int
    @StateObject private var tilt = TiltMonitor()
    @State private var bx: Double
    @State private var by: Double
    @State private var vx: Double = 0
    @State private var vy: Double = 0
    @State private var manualAx: Double = 0
    @State private var manualAy: Double = 0

    init(s: GameSession, grid: MazeGrid, total: Int) {
        self.s = s
        self.grid = grid
        self.total = total
        _bx = State(initialValue: Double(grid.start.col) + 0.5)
        _by = State(initialValue: Double(grid.start.row) + 0.5)
    }

    private var ballCell: MazeCell {
        MazeCell(col: min(grid.cols - 1, max(0, Int(bx))), row: min(grid.rows - 1, max(0, Int(by))))
    }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { geo in
                let side = min(geo.size.width, geo.size.height, 440)
                let hintPath = s.hint ? Array(grid.shortestPath(from: ballCell).prefix(6)) : []
                ZStack {
                    RoundedRectangle(cornerRadius: 20).fill(Color(hex: "FBF8F1"))
                    RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "7CA4CC"), lineWidth: 2)
                    Canvas { ctx, size in
                        drawMaze(in: &ctx, size: size, grid: grid, trail: [], hintPath: hintPath)
                        let cw = size.width / CGFloat(grid.cols)
                        let ch = size.height / CGFloat(grid.rows)
                        drawDisc(in: &ctx,
                                 center: CGPoint(x: CGFloat(bx) * cw, y: CGFloat(by) * ch),
                                 radius: min(cw, ch) * 0.28,
                                 color: s.solved ? Color(hex: "1F9D55") : Color(hex: "D95D39"))
                    }
                    .padding(10)
                    .contentShape(Rectangle())
                    .gesture(DragGesture(minimumDistance: 4)
                        .onChanged { value in
                            guard !s.solved else { return }
                            manualAx = max(-12, min(12, Double(value.translation.width) * 0.14))
                            manualAy = max(-12, min(12, Double(value.translation.height) * 0.14))
                        }
                        .onEnded { _ in manualAx = 0; manualAy = 0 })
                }
                .frame(width: side, height: side)
                .position(x: geo.size.width / 2, y: geo.size.height / 2)
                .accessibilityIdentifier("gyro-maze-board")
            }
            mazePad(prefix: "gyro", enabled: !s.solved) { nudge($0) }
        }
        .onAppear {
            tilt.start()
            s.begin(total: total, question: "הטו את המבוך וגלגלו את הכדור ליעד",
                    source: "הטו את המכשיר או לחצו על חיצי ההטיה כדי לגלגל את הכדור לכוכב", hint: true)
            s.onNumber = { idx in
                if let dir = MazeDir(rawValue: idx) { nudge(dir) }
            }
        }
        .onDisappear { tilt.stop() }
        .task(id: s.solved) {
            while !s.solved && !Task.isCancelled {
                let ax = tilt.ax + manualAx
                let ay = tilt.ay + manualAy
                if ax != 0 || ay != 0 || vx != 0 || vy != 0 {
                    let next = grid.stepBall(bx: bx, by: by, vx: vx, vy: vy, ax: ax, ay: ay, dt: 0.032)
                    bx = next.0; by = next.1; vx = next.2; vy = next.3
                    if hypot(bx - (Double(grid.goal.col) + 0.5), by - (Double(grid.goal.row) + 0.5)) < 0.36 {
                        s.answer(true)
                        break
                    }
                }
                do { try await Task.sleep(for: .milliseconds(32)) } catch { break }
            }
        }
    }

    private func nudge(_ dir: MazeDir) {
        guard !s.solved, let next = grid.canStep(from: ballCell, dir: dir) else { return }
        s.dismissHint()
        bx = Double(next.col) + 0.5
        by = Double(next.row) + 0.5
        vx = 0
        vy = 0
        if next == grid.goal { s.answer(true) }
    }
}

private func mazePad(prefix: String, enabled: Bool, action: @escaping (MazeDir) -> Void) -> some View {
    let items: [(MazeDir, String, String)] = [
        (.west, "◀", "left"), (.north, "▲", "up"), (.south, "▼", "down"), (.east, "▶", "right")
    ]
    return HStack(spacing: 10) {
        ForEach(items, id: \.2) { dir, symbol, name in
            let shape = RoundedRectangle(cornerRadius: 14)
            Button { action(dir) } label: {
                ZStack {
                    shape.fill(Color.tealGame).offset(y: 3)
                    shape.fill(.white)
                    shape.stroke(Color.tealGame)
                    Text(symbol).font(.perek(.title3, .bold)).foregroundStyle(Color.ink)
                }
            }
            .frame(width: 58, height: 46)
            .buttonStyle(AnswerStyle()).disabled(!enabled)
            .accessibilityLabel(name)
            .accessibilityIdentifier("\(prefix)-\(name)")
        }
    }
    .environment(\.layoutDirection, .leftToRight)
}

private func drawMaze(in ctx: inout GraphicsContext, size: CGSize, grid: MazeGrid,
                      trail: [MazeCell], hintPath: [MazeCell]) {
    let cw = size.width / CGFloat(grid.cols)
    let ch = size.height / CGFloat(grid.rows)
    let wallW = max(3, min(cw, ch) * 0.10)

    if trail.count >= 2 {
        var p = Path()
        p.move(to: CGPoint(x: (CGFloat(trail[0].col) + 0.5) * cw, y: (CGFloat(trail[0].row) + 0.5) * ch))
        for cell in trail.dropFirst() {
            p.addLine(to: CGPoint(x: (CGFloat(cell.col) + 0.5) * cw, y: (CGFloat(cell.row) + 0.5) * ch))
        }
        ctx.stroke(p, with: .color(Color(hex: "9ED4C8")),
                   style: StrokeStyle(lineWidth: min(cw, ch) * 0.24, lineCap: .round, lineJoin: .round))
    }

    if hintPath.count >= 2 {
        var p = Path()
        p.move(to: CGPoint(x: (CGFloat(hintPath[0].col) + 0.5) * cw, y: (CGFloat(hintPath[0].row) + 0.5) * ch))
        for cell in hintPath.dropFirst() {
            p.addLine(to: CGPoint(x: (CGFloat(cell.col) + 0.5) * cw, y: (CGFloat(cell.row) + 0.5) * ch))
        }
        ctx.stroke(p, with: .color(Color(hex: "E9B44C")),
                   style: StrokeStyle(lineWidth: min(cw, ch) * 0.18, lineCap: .round, lineJoin: .round))
    }

    let sr = min(cw, ch) * 0.34
    let sc = CGPoint(x: (CGFloat(grid.start.col) + 0.5) * cw, y: (CGFloat(grid.start.row) + 0.5) * ch)
    ctx.fill(Path(ellipseIn: CGRect(x: sc.x - sr, y: sc.y - sr, width: sr * 2, height: sr * 2)),
             with: .color(Color(hex: "D7F0E7")))

    let gc = CGPoint(x: (CGFloat(grid.goal.col) + 0.5) * cw, y: (CGFloat(grid.goal.row) + 0.5) * ch)
    var star = Path()
    for i in 0..<10 {
        let r = i.isMultiple(of: 2) ? sr : sr * 0.45
        let a = -Double.pi / 2 + Double(i) * Double.pi / 5
        let pt = CGPoint(x: gc.x + r * CGFloat(cos(a)), y: gc.y + r * CGFloat(sin(a)))
        if i == 0 { star.move(to: pt) } else { star.addLine(to: pt) }
    }
    star.closeSubpath()
    ctx.fill(star, with: .color(Color(hex: "E9B44C")))

    var walls = Path()
    for r in 0..<grid.rows {
        for c in 0..<grid.cols {
            let x0 = CGFloat(c) * cw, y0 = CGFloat(r) * ch, x1 = x0 + cw, y1 = y0 + ch
            if !grid.isOpen(c, r, .north) { walls.move(to: CGPoint(x: x0, y: y0)); walls.addLine(to: CGPoint(x: x1, y: y0)) }
            if !grid.isOpen(c, r, .west) { walls.move(to: CGPoint(x: x0, y: y0)); walls.addLine(to: CGPoint(x: x0, y: y1)) }
            if r == grid.rows - 1 && !grid.isOpen(c, r, .south) { walls.move(to: CGPoint(x: x0, y: y1)); walls.addLine(to: CGPoint(x: x1, y: y1)) }
            if c == grid.cols - 1 && !grid.isOpen(c, r, .east) { walls.move(to: CGPoint(x: x1, y: y0)); walls.addLine(to: CGPoint(x: x1, y: y1)) }
        }
    }
    ctx.stroke(walls, with: .color(Color.ink), style: StrokeStyle(lineWidth: wallW, lineCap: .round))
}

private func drawDisc(in ctx: inout GraphicsContext, center: CGPoint, radius: CGFloat, color: Color) {
    ctx.fill(Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2)),
             with: .color(color))
    let hr = radius * 0.35
    let hc = CGPoint(x: center.x - radius * 0.25, y: center.y - radius * 0.25)
    ctx.fill(Path(ellipseIn: CGRect(x: hc.x - hr, y: hc.y - hr, width: hr * 2, height: hr * 2)),
             with: .color(.white.opacity(0.45)))
}
