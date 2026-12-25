import SwiftUI

struct ChessGame: View {
    @ObservedObject var s: GameSession
    var body: some View { BoardRounds(s: s, key: "CHESS") { BoardPlay.chess(level: s.level) } }
}

struct CheckersGame: View {
    @ObservedObject var s: GameSession
    var body: some View { BoardRounds(s: s, key: "CHECKERS") { BoardPlay.checkers(level: s.level) } }
}

private struct BoardRounds: View {
    @ObservedObject var s: GameSession
    let key: String, deal: () -> [BoardPlay]
    @State private var rounds = [BoardPlay]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { BoardTable(s: s, play: rounds[s.stage], total: rounds.count).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty { rounds = DealHistory.dealFresh(key: "\(key):\(s.level.rawValue)", signature: { $0.map(\.signature).joined(separator: ";") }, build: deal) }
        }
    }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

private func chessPicture(_ piece: Int) -> UIImage? {
    ChessMan(rawValue: abs(piece)).flatMap { Art.load("object_chess_\(piece > 0 ? "white" : "black")_\($0.picture)") }
}

private func circle(_ at: CGPoint, _ r: CGFloat) -> Path { Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)) }

/// A wooden man, or a queen with a crown.
private func disc(_ ctx: GraphicsContext, _ at: CGPoint, _ wide: CGFloat, _ kind: Int) {
    let r = wide / 2, color = Color(hex: kind > 0 ? "FFF4DC" : "7A2E3A"), edge = Color(hex: kind > 0 ? "A69F8F" : "4F1E26")
    let high = abs(kind) == 2 ? r * 0.3 : r * 0.16, top = CGPoint(x: at.x, y: at.y - high * 0.5)
    ctx.fill(circle(CGPoint(x: at.x, y: at.y + r * 0.22), r), with: .color(.black.opacity(0.27)))
    ctx.fill(circle(CGPoint(x: at.x, y: at.y + high * 0.5), r), with: .color(edge))
    ctx.fill(circle(top, r), with: .color(color))
    for ring in [0.82, 0.58] { ctx.stroke(circle(top, r * ring), with: .color(edge.opacity(0.45)), lineWidth: r * 0.06) }
    guard abs(kind) == 2 else { return }
    let corners: [(CGFloat, CGFloat)] = [(-0.46, 0.34), (-0.52, -0.24), (-0.22, 0.04), (0, -0.4), (0.22, 0.04), (0.52, -0.24), (0.46, 0.34)]
    var crown = Path()
    crown.addLines(corners.map { CGPoint(x: top.x + $0.0 * r, y: top.y + $0.1 * r) })
    crown.closeSubpath()
    ctx.fill(crown, with: .color(Color(hex: "F2B632")))
}

private struct BoardTable: View {
    @ObservedObject var s: GameSession
    @State var play: BoardPlay
    let total: Int
    @State private var chosen: Int?
    /// Where the touch began and where it is, once it moves far enough to be a drag.
    @State private var began: CGPoint?
    @State private var finger: CGPoint?
    @State private var holding: Task<Void, Never>?
    @State private var held = false
    @State private var crowning = [BoardMove]()
    @State private var advised: BoardMove?
    @State private var moved = Date.distantPast
    @State private var pictures = [Int: UIImage]()

    private var mine: Bool { !s.solved && !play.lost && play.now.player }
    private var from: Int? { mine ? chosen.flatMap { play.now.cells[$0] > 0 ? $0 : nil } : nil }
    private var steps: [BoardMove] {
        guard let from else { return [] }
        return play.now.moves.filter { $0.from == from }
    }

    var body: some View {
        VStack(spacing: 8) {
            HStack(spacing: 10) {
                if !status.isEmpty {
                    label(status, 18).lineLimit(1).padding(.horizontal, 14).padding(.vertical, 5)
                        .background(Color(hex: play.check != nil ? "FFD0C4" : "E3F1FB"), in: RoundedRectangle(cornerRadius: 14)).accessibilityIdentifier("turn")
                }
                if play.aim == .game { captured }
            }
            .frame(height: 38)
            GeometryReader { area in
                let side = min(area.size.width, area.size.height, 620)
                ZStack {
                    RoundedRectangle(cornerRadius: 16).fill(LinearGradient(colors: [Color(hex: "8A5A36"), Color(hex: "5E3A20")], startPoint: .topLeading, endPoint: .bottomTrailing))
                    board(side * 0.95)
                    if !crowning.isEmpty { crowns(side) }
                }
                .frame(width: side, height: side)
                .position(x: area.size.width / 2, y: area.size.height / 2)
            }
            if !s.solved {
                HStack(spacing: 8) {
                    let ready = play.made > 0 && (play.now.player || play.lost)
                    PuzzleCommand(s: s, name: PuzzleCommand.back, color: play.lost && play.against ? "FFE08A" : "E6E0F5", ready: ready, id: "undo") { if ready { undo(all: false) } }
                    PuzzleCommand(s: s, name: PuzzleCommand.restart, ready: ready, id: "restart") { if ready { undo(all: true) } }
                }
                .frame(maxWidth: 620).frame(height: 50)
            }
        }
        .onAppear {
            if play.chess { for man in ChessMan.allCases { for kind in [man.rawValue, -man.rawValue] { pictures[kind] = chessPicture(kind) } } }
            if play.aim == .stars { chosen = play.now.cells.firstIndex { $0 > 0 } }
            s.begin(total: total, question: play.question, source: play.source, hint: true)
        }
        .task(id: play.made) { await respond() }
        .task(id: s.hint ? play.made : -1) { await advise() }
    }

    private var status: String {
        if s.solved { return "" }
        if play.aim == .stars { return "עוד \(play.stars.count)" }
        if play.lost, play.against { return "אפשר לחזור צעד אחורה" }
        if !play.now.player, !play.lost { return "המחשב חושב" }
        if play.check != nil { return "שח! מצילים את המלך" }
        if !play.chess, play.now.moves.contains(where: { $0.taken >= 0 }) { return "חייבים לאכול" }
        return "התור שלכם"
    }

    /// What the player took.
    private var captured: some View {
        let before = play.first.cells, now = play.now.cells
        let taken: [Int] = play.chess
            ? (1...5).flatMap { kind in Array(repeating: -kind, count: max(0, before.filter { $0 == -kind }.count - now.filter { $0 == -kind }.count)) }
            : Array(repeating: -1, count: before.filter { $0 < 0 }.count - now.filter { $0 < 0 }.count)
        return HStack(spacing: -9) {
            ForEach(taken.indices, id: \.self) { i in
                if let picture = pictures[taken[i]] { Image(uiImage: picture).resizable().scaledToFit().frame(width: 24, height: 24) } else {
                    Canvas { ctx, size in disc(ctx, CGPoint(x: size.width / 2, y: size.height / 2), size.width * 0.9, -1) }.frame(width: 24, height: 24)
                }
            }
        }
    }

    /// The pieces that a pawn can become.
    private func crowns(_ side: CGFloat) -> some View {
        HStack(spacing: 6) {
            ForEach(crowning, id: \.self) { move in
                let man = ChessMan(rawValue: move.becomes) ?? .queen
                Button { act(move) } label: {
                    ZStack { if let picture = pictures[move.becomes] { Image(uiImage: picture).resizable().scaledToFit() } }
                        .frame(width: side * 0.17, height: side * 0.17).background(Color(hex: "E3F1FB"), in: RoundedRectangle(cornerRadius: 14))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(man.name) })).accessibilityLabel(man.name).accessibilityIdentifier("crown-\(man.picture)")
            }
        }
        .padding(8).background(.white.opacity(0.95), in: RoundedRectangle(cornerRadius: 20))
    }

    // MARK: Playing

    private func act(_ move: BoardMove) {
        chosen = nil
        crowning = []
        s.dismissHint()
        moved = Date()
        let result = play.make(move)
        if let answer = result { s.answer(answer, completionName: play.done, missName: play.miss) } else if play.now.player, !play.against { chosen = move.to }
    }

    private func undo(all: Bool) {
        s.dismissHint()
        chosen = nil
        crowning = []
        play.undo(all: all)
        if play.aim == .stars { chosen = play.now.cells.firstIndex { $0 > 0 } }
    }

    /// Goes to a square with the chosen piece, or chooses the piece that stands there.
    private func touch(_ square: Int) {
        guard mine, crowning.isEmpty else { return }
        let here = steps.filter { $0.to == square }
        if here.count == 1 { act(here[0]) } else if !here.isEmpty { crowning = here } else {
            chosen = play.now.cells[square] > 0 && square != from ? square : nil
            s.dismissHint()
        }
    }

    /// The computer plays its turn. A puzzle that failed begins again. A game that was lost waits for the player, who can go back.
    private func respond() async {
        if play.lost, !play.against {
            do { try await Task.sleep(for: .seconds(1.7)) } catch { return }
            undo(all: true)
            return
        }
        guard !s.solved, !play.lost, !play.now.player, !play.now.moves.isEmpty else { return }
        do { try await Task.sleep(for: .seconds(0.5)) } catch { return }
        let current = play
        let reply = await Task.detached(priority: .userInitiated) { current.reply() }.value
        guard !Task.isCancelled, let move = reply else { return }
        moved = Date()
        let result = play.make(move)
        if let answer = result { s.answer(answer, completionName: play.done, missName: play.miss) } else if play.check != nil { s.reader.preview(BoardPlay.checked) }
    }

    private func advise() async {
        advised = nil
        guard s.hint, mine else { return }
        let current = play
        _ = current.now.moves
        let move = await Task.detached(priority: .userInitiated) { current.advice() }.value
        if !Task.isCancelled { advised = move }
    }

    // MARK: The board

    private func square(_ point: CGPoint, _ wide: CGFloat) -> Int {
        let side = play.now.side
        func part(_ value: CGFloat) -> Int { min(side - 1, max(0, Int(value / wide * CGFloat(side)))) }
        return part(point.y) * side + part(point.x)
    }

    /// One gesture for a tap, a drag and a long press, because each of them needs its square.
    private func gesture(_ wide: CGFloat) -> some Gesture {
        DragGesture(minimumDistance: 0).onChanged { value in
            if began != value.startLocation {
                began = value.startLocation
                finger = nil
                held = false
                holding?.cancel()
                let name = play.name(square(value.startLocation, wide))
                holding = Task {
                    do { try await Task.sleep(for: .seconds(0.5)) } catch { return }
                    held = true
                    if let name { s.reader.preview(name) }
                }
            }
            guard !held, hypot(value.translation.width, value.translation.height) > 8 else { return }
            holding?.cancel()
            if finger == nil {
                let start = square(value.startLocation, wide)
                guard mine, crowning.isEmpty, play.now.cells[start] > 0 else { return }
                chosen = start
            }
            finger = value.location
        }.onEnded { value in
            holding?.cancel()
            began = nil
            if finger != nil {
                finger = nil
                let end = square(value.location, wide)
                if end != chosen { touch(end) }
            } else if !held, hypot(value.translation.width, value.translation.height) <= 8 { touch(square(value.location, wide)) }
        }
    }

    private func board(_ wide: CGFloat) -> some View {
        let play = play, from = from, steps = steps, advised = advised, finger = finger, solved = s.solved, mine = mine, moved = moved, pictures = pictures
        return TimelineView(.animation(minimumInterval: 1 / 30)) { time in
            Canvas { ctx, size in
                BoardPicture(play: play, from: from, steps: steps, advised: advised, finger: finger, solved: solved, mine: mine, slide: max(0, 1 - time.date.timeIntervalSince(moved) / 0.28), pictures: pictures)
                    .draw(ctx, size.width, moment(time.date))
            }
        }
        .frame(width: wide, height: wide).clipShape(RoundedRectangle(cornerRadius: 6)).contentShape(Rectangle()).gesture(gesture(wide))
        .accessibilityElement().accessibilityLabel(play.question).accessibilityIdentifier("board")
    }
}

/// Everything that is drawn on the squares.
private struct BoardPicture {
    let play: BoardPlay, from: Int?, steps: [BoardMove], advised: BoardMove?, finger: CGPoint?, solved: Bool, mine: Bool, slide: Double, pictures: [Int: UIImage]

    func draw(_ ctx: GraphicsContext, _ wide: CGFloat, _ time: Double) {
        let now = play.now, side = now.side, cell = wide / CGFloat(side)
        func middle(_ square: Int) -> CGPoint { CGPoint(x: (CGFloat(square % side) + 0.5) * cell, y: (CGFloat(square / side) + 0.5) * cell) }
        func tile(_ square: Int, _ part: CGFloat = 1) -> Path {
            let at = middle(square), size = cell * part
            return Path(CGRect(x: at.x - size / 2, y: at.y - size / 2, width: size, height: size))
        }
        for square in 0..<side * side { ctx.fill(tile(square), with: .color(Color(hex: (square % side + square / side) % 2 == 0 ? "F1DDB9" : "B78560"))) }
        if let last = play.last {
            ctx.fill(tile(last.from), with: .color(Color(hex: "F7D34C").opacity(0.4)))
            ctx.fill(tile(last.to), with: .color(Color(hex: "F7D34C").opacity(0.53)))
        }
        if let check = play.check {
            let red = Color(hex: "E5332A")
            ctx.fill(circle(middle(check), cell * 0.62), with: .radialGradient(Gradient(colors: [red, red.opacity(0)]), center: middle(check), startRadius: 0, endRadius: cell * 0.62))
        }
        if let from { ctx.fill(tile(from), with: .color(Color(hex: "57B8A5").opacity(0.6))) }
        for star in play.stars { draw(star: middle(star), cell * (0.3 + 0.03 * sin(time * 3 + Double(star))), ctx) }
        let green = Color(hex: "2E8B7B").opacity(0.69)
        for square in Set(steps.map(\.to)) {
            if steps.contains(where: { $0.to == square && $0.taken >= 0 }) { ctx.stroke(circle(middle(square), cell * 0.44), with: .color(green), lineWidth: cell * 0.08) } else { ctx.fill(circle(middle(square), cell * 0.15), with: .color(green)) }
        }
        // Whoever can take must take, so those pieces are marked.
        if !play.chess, mine, from == nil {
            for square in Set(now.moves.filter { $0.taken >= 0 }.map(\.from)) { ctx.stroke(circle(middle(square), cell * 0.47), with: .color(Color(hex: "57B8A5")), lineWidth: cell * 0.06) }
        }
        if let advised {
            for square in [advised.from, advised.to] { ctx.stroke(tile(square, 0.92), with: .color(Color(hex: "FFC23C").opacity(0.75 + 0.25 * sin(time * 6))), lineWidth: cell * 0.08) }
        }
        let held = finger == nil ? nil : from
        for (square, kind) in now.cells.enumerated() where kind != 0 && square != held {
            var at = middle(square), large: CGFloat = 1
            if let last = play.last, last.to == square {
                let start = middle(last.from)
                at.x += (start.x - at.x) * slide
                at.y += (start.y - at.y) * slide
                if !play.chess || abs(kind) == ChessMan.knight.rawValue { large += 0.18 * sin(slide * .pi) }
            }
            if solved, kind > 0 { at.y -= abs(sin(time * 4 + Double(square % side) * 0.7)) * cell * 0.1 }
            draw(kind, at, cell, large, ctx)
        }
        if let held, let finger { draw(now.cells[held], CGPoint(x: finger.x, y: finger.y - cell * 0.25), cell, 1.25, ctx) }
    }

    private func draw(_ kind: Int, _ at: CGPoint, _ cell: CGFloat, _ large: CGFloat, _ ctx: GraphicsContext) {
        guard play.chess else { return disc(ctx, at, cell * 0.8 * large, kind) }
        let wide = cell * 0.96 * large
        ctx.fill(Path(ellipseIn: CGRect(x: at.x - wide * 0.3, y: at.y + wide * 0.34, width: wide * 0.6, height: wide * 0.14)), with: .color(.black.opacity(0.27)))
        if let picture = pictures[kind] { ctx.draw(Image(uiImage: picture), in: CGRect(x: at.x - wide / 2, y: at.y - wide / 2, width: wide, height: wide)) }
    }

    private func draw(star at: CGPoint, _ r: CGFloat, _ ctx: GraphicsContext) {
        var path = Path()
        path.addLines((0..<10).map { i in
            let turn = Double(i) * .pi / 5, far = i % 2 == 0 ? r : r * 0.48
            return CGPoint(x: at.x + sin(turn) * far, y: at.y - cos(turn) * far)
        })
        path.closeSubpath()
        ctx.fill(path, with: .color(Color(hex: "FFC928")))
        ctx.stroke(path, with: .color(Color(hex: "B97A12")), lineWidth: r * 0.12)
    }
}
