import SwiftUI

struct BoardSquare: Hashable {
    let col, row: Int
}

/// מחשבת: a classic board of 33 holes.
struct PegJump: Equatable {
    let from, over, to: BoardSquare
}

enum PegBoard {
    static func isValidHole(_ col: Int, _ row: Int) -> Bool {
        guard col >= 0 && col <= 6 && row >= 0 && row <= 6 else { return false }
        return !((col < 2 || col > 4) && (row < 2 || row > 4))
    }

    static func validJumps(pegs: Set<BoardSquare>) -> [PegJump] {
        var result = [PegJump]()
        for from in pegs {
            for (dc, dr) in [(0,-1),(1,0),(0,1),(-1,0)] {
                let over = BoardSquare(col: from.col + dc, row: from.row + dr)
                let to = BoardSquare(col: from.col + dc * 2, row: from.row + dr * 2)
                if isValidHole(to.col, to.row) && pegs.contains(over) && !pegs.contains(to) {
                    result.append(PegJump(from: from, over: over, to: to))
                }
            }
        }
        return result
    }

    static func generate(targetPegs: Int) -> (Set<BoardSquare>, [PegJump]) {
        var pegs: Set<BoardSquare> = [BoardSquare(col: 3, row: 3)]
        var rev = [PegJump]()
        var attempts = 0
        while pegs.count < targetPegs && attempts < 200 {
            attempts += 1
            var cands = [PegJump]()
            for land in pegs {
                for (dc, dr) in [(0,-1),(1,0),(0,1),(-1,0)] {
                    let over = BoardSquare(col: land.col + dc, row: land.row + dr)
                    let from = BoardSquare(col: land.col + dc * 2, row: land.row + dr * 2)
                    if isValidHole(over.col, over.row) && isValidHole(from.col, from.row) &&
                        !pegs.contains(over) && !pegs.contains(from) {
                        cands.append(PegJump(from: from, over: over, to: land))
                    }
                }
            }
            guard let chosen = cands.randomElement() else { break }
            pegs.remove(chosen.to); pegs.insert(chosen.from); pegs.insert(chosen.over)
            rev.append(chosen)
        }
        return (pegs, rev.reversed())
    }
}

struct PegSolitaireGame: View {
    @ObservedObject var s: GameSession
    @State private var boards = [(Set<BoardSquare>, [PegJump])]()

    var body: some View {
        ZStack {
            if boards.indices.contains(s.stage) {
                PegSolitaireBoardView(s: s, initialPegs: boards[s.stage].0, solution: boards[s.stage].1, total: boards.count)
                    .id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if boards.isEmpty {
                let count = s.level == .teen ? 10 : (s.level == .big ? 7 : 4)
                boards = (0..<3).map { _ in PegBoard.generate(targetPegs: count) }
            }
        }
    }
}

private struct PegSolitaireBoardView: View {
    @ObservedObject var s: GameSession
    let initialPegs: Set<BoardSquare>
    let solution: [PegJump]
    let total: Int
    @State private var pegs: Set<BoardSquare>
    @State private var history = [Set<BoardSquare>]()
    @State private var selected: BoardSquare?

    init(s: GameSession, initialPegs: Set<BoardSquare>, solution: [PegJump], total: Int) {
        self.s = s; self.initialPegs = initialPegs; self.solution = solution; self.total = total
        _pegs = State(initialValue: initialPegs)
    }

    var body: some View {
        let valid = PegBoard.validJumps(pegs: pegs)
        let hintJump: PegJump? = s.hint ? (solution.first { valid.contains($0) } ?? valid.first) : nil
        let stuck = !s.solved && pegs.count > 1 && valid.isEmpty
        VStack(spacing: 8) {
            Text(s.solved ? "נשארה גולה אחת! כל הכבוד!" : (stuck ? "אין עוד מהלכים — לחצו ביטול צעד או מההתחלה" : "נותרו \(pegs.count) גולות"))
                .font(.perek(.headline)).foregroundStyle(stuck ? Color(hex: "B52F1E") : Color.tealGame)
            GeometryReader { geo in
                let side = min(geo.size.width, geo.size.height, 400)
                VStack(spacing: 0) {
                    ForEach(0..<7, id: \.self) { r in
                        HStack(spacing: 0) {
                            ForEach(0..<7, id: \.self) { c in
                                let sq = BoardSquare(col: c, row: r)
                                if !PegBoard.isValidHole(c, r) {
                                    Color.clear
                                } else {
                                    let hasPeg = pegs.contains(sq)
                                    let isSel = !s.solved && selected == sq
                                    let isTarget = !s.solved && selected != nil && valid.contains { $0.from == selected && $0.to == sq }
                                    let isHint = hintJump != nil && (sq == hintJump!.from || sq == hintJump!.to)
                                    Button { tap(sq, valid: valid) } label: {
                                        Canvas { ctx, size in
                                            let cx = size.width / 2, cy = size.height / 2
                                            let rad = min(size.width, size.height) * 0.38
                                            let holeColor = isHint ? Color(hex: "FFE599") : isTarget ? Color(hex: "CCF1DF") : Color(hex: "D7C8AE")
                                            ctx.fill(Path(ellipseIn: CGRect(x: cx - rad, y: cy - rad, width: rad * 2, height: rad * 2)), with: .color(holeColor))
                                            if hasPeg {
                                                let pr = rad * 0.88
                                                ctx.fill(Path(ellipseIn: CGRect(x: cx - pr, y: cy - pr, width: pr * 2, height: pr * 2)),
                                                         with: .color(isSel ? Color(hex: "D95D39") : Color.tealGame))
                                            }
                                        }
                                        .padding(2)
                                    }
                                    .buttonStyle(.plain).disabled(s.solved)
                                    .accessibilityIdentifier("peg-\(c)-\(r)")
                                }
                            }
                        }
                    }
                }
                .environment(\.layoutDirection, .leftToRight)
                .padding(16)
                .frame(width: side, height: side)
                .background(Color(hex: "F7EEDB"), in: Circle())
                .overlay(Circle().stroke(Color(hex: "8ABB7E"), lineWidth: 2))
                .position(x: geo.size.width / 2, y: geo.size.height / 2)
                .accessibilityIdentifier("peg-board")
            }
            if !s.solved {
                HStack(spacing: 12) {
                    Tile("ביטול צעד") {
                        guard let prev = history.popLast() else { return }
                        pegs = prev; selected = nil
                    }.frame(width: 126).disabled(history.isEmpty)
                    Tile("מההתחלה") {
                        pegs = initialPegs; history = []; selected = nil
                    }.frame(width: 126).disabled(history.isEmpty)
                }
            }
        }
        .onAppear {
            s.begin(total: total, question: "קפצו מעל גולות עד שתישאר אחת",
                    source: "בחרו גולה וקפצו מעל גולה שכנה אל גומה ריקה", hint: true)
        }
    }

    private func tap(_ sq: BoardSquare, valid: [PegJump]) {
        guard !s.solved else { return }
        if pegs.contains(sq) { selected = (selected == sq) ? nil : sq; return }
        guard let from = selected else { return }
        guard let jump = valid.first(where: { $0.from == from && $0.to == sq }) else { s.answer(false); return }
        s.dismissHint()
        history.append(pegs)
        pegs.remove(jump.from); pegs.remove(jump.over); pegs.insert(jump.to)
        selected = nil
        if pegs.count == 1 { s.answer(true) }
    }
}
