import SwiftUI

struct BoardSquare: Hashable {
    let col, row: Int
    var inBounds8: Bool { col >= 0 && col < 8 && row >= 0 && row < 8 }
}

// MARK: - 1. Chess (שחמט — strictly NO crosses anywhere, including King's crown!)

enum ChessPieceKind: String {
    case king, queen, rook, bishop, knight, pawn
}

struct ChessPiece {
    let kind: ChessPieceKind
    let white: Bool
    let at: BoardSquare
}

struct ChessPuzzle {
    let pieces: [ChessPiece]
    let target: BoardSquare?
    let solutionFrom, solutionTo: BoardSquare
    let clue: String

    func piece(at sq: BoardSquare) -> ChessPiece? { pieces.first { $0.at == sq } }

    func legalMoves(from: BoardSquare) -> [BoardSquare] {
        guard let mover = piece(at: from) else { return [] }
        var result = [BoardSquare]()
        func slide(_ dc: Int, _ dr: Int) {
            var c = from.col + dc, r = from.row + dr
            while c >= 0 && c < 8 && r >= 0 && r < 8 {
                let sq = BoardSquare(col: c, row: r)
                if let occ = piece(at: sq) {
                    if occ.white != mover.white { result.append(sq) }
                    break
                }
                result.append(sq)
                c += dc; r += dr
            }
        }
        switch mover.kind {
        case .rook: slide(1, 0); slide(-1, 0); slide(0, 1); slide(0, -1)
        case .bishop: slide(1, 1); slide(1, -1); slide(-1, 1); slide(-1, -1)
        case .queen:
            slide(1, 0); slide(-1, 0); slide(0, 1); slide(0, -1)
            slide(1, 1); slide(1, -1); slide(-1, 1); slide(-1, -1)
        case .knight:
            for (dc, dr) in [(1,2),(2,1),(-1,2),(-2,1),(1,-2),(2,-1),(-1,-2),(-2,-1)] {
                let sq = BoardSquare(col: from.col + dc, row: from.row + dr)
                if sq.inBounds8 && piece(at: sq)?.white != mover.white { result.append(sq) }
            }
        case .king:
            for dc in -1...1 {
                for dr in -1...1 where dc != 0 || dr != 0 {
                    let sq = BoardSquare(col: from.col + dc, row: from.row + dr)
                    if sq.inBounds8 && piece(at: sq)?.white != mover.white { result.append(sq) }
                }
            }
        case .pawn:
            let dir = mover.white ? -1 : 1
            let fwd = BoardSquare(col: from.col, row: from.row + dir)
            if fwd.inBounds8 && piece(at: fwd) == nil { result.append(fwd) }
            for dc in [-1, 1] {
                let diag = BoardSquare(col: from.col + dc, row: from.row + dir)
                if diag.inBounds8 && piece(at: diag)?.white == !mover.white { result.append(diag) }
            }
        }
        return result
    }

    static func deal(level: Level) -> [ChessPuzzle] {
        let pool: [ChessPuzzle] = switch level {
        case .baby, .little:
            [
                ChessPuzzle(pieces: [ChessPiece(kind: .rook, white: true, at: BoardSquare(col: 1, row: 5))],
                            target: BoardSquare(col: 6, row: 5), solutionFrom: BoardSquare(col: 1, row: 5),
                            solutionTo: BoardSquare(col: 6, row: 5), clue: "הצריח נע בקו ישר לאורך השורה או הטור"),
                ChessPuzzle(pieces: [ChessPiece(kind: .bishop, white: true, at: BoardSquare(col: 2, row: 6))],
                            target: BoardSquare(col: 6, row: 2), solutionFrom: BoardSquare(col: 2, row: 6),
                            solutionTo: BoardSquare(col: 6, row: 2), clue: "הרץ נע באלכסון לאורך משבצות באותו צבע"),
                ChessPuzzle(pieces: [ChessPiece(kind: .knight, white: true, at: BoardSquare(col: 3, row: 5))],
                            target: BoardSquare(col: 4, row: 3), solutionFrom: BoardSquare(col: 3, row: 5),
                            solutionTo: BoardSquare(col: 4, row: 3), clue: "הפרש קופץ בצורת האות ר׳ — שתי משבצות ואחת הצידה"),
                ChessPuzzle(pieces: [ChessPiece(kind: .queen, white: true, at: BoardSquare(col: 1, row: 6))],
                            target: BoardSquare(col: 5, row: 2), solutionFrom: BoardSquare(col: 1, row: 6),
                            solutionTo: BoardSquare(col: 5, row: 2), clue: "המלכה נעה ישר או באלכסון כמה משבצות שרוצים"),
                ChessPuzzle(pieces: [ChessPiece(kind: .king, white: true, at: BoardSquare(col: 4, row: 4))],
                            target: BoardSquare(col: 5, row: 3), solutionFrom: BoardSquare(col: 4, row: 4),
                            solutionTo: BoardSquare(col: 5, row: 3), clue: "המלך צועד משבצת אחת לכל כיוון"),
                ChessPuzzle(pieces: [ChessPiece(kind: .pawn, white: true, at: BoardSquare(col: 4, row: 5))],
                            target: BoardSquare(col: 4, row: 4), solutionFrom: BoardSquare(col: 4, row: 5),
                            solutionTo: BoardSquare(col: 4, row: 4), clue: "הרגלי מתקדם משבצת אחת קדימה"),
                ChessPuzzle(pieces: [ChessPiece(kind: .rook, white: true, at: BoardSquare(col: 5, row: 7))],
                            target: BoardSquare(col: 5, row: 1), solutionFrom: BoardSquare(col: 5, row: 7),
                            solutionTo: BoardSquare(col: 5, row: 1), clue: "הצריח עולה ישר לאורך הטור"),
            ]
        case .big:
            [
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .rook, white: true, at: BoardSquare(col: 2, row: 6)),
                    ChessPiece(kind: .knight, white: false, at: BoardSquare(col: 2, row: 2)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 7, row: 0)),
                ], target: nil, solutionFrom: BoardSquare(col: 2, row: 6), solutionTo: BoardSquare(col: 2, row: 2),
                   clue: "הכו עם הצריח את הפרש החשוף לאורך הטור"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .bishop, white: true, at: BoardSquare(col: 1, row: 6)),
                    ChessPiece(kind: .rook, white: false, at: BoardSquare(col: 5, row: 2)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 0, row: 0)),
                ], target: nil, solutionFrom: BoardSquare(col: 1, row: 6), solutionTo: BoardSquare(col: 5, row: 2),
                   clue: "הכו עם הרץ את הצריח באלכסון הפתוח"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .knight, white: true, at: BoardSquare(col: 4, row: 5)),
                    ChessPiece(kind: .queen, white: false, at: BoardSquare(col: 5, row: 3)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 0, row: 0)),
                ], target: nil, solutionFrom: BoardSquare(col: 4, row: 5), solutionTo: BoardSquare(col: 5, row: 3),
                   clue: "קפצו עם הפרש כדי להכות את המלכה"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .pawn, white: true, at: BoardSquare(col: 3, row: 4)),
                    ChessPiece(kind: .bishop, white: false, at: BoardSquare(col: 4, row: 3)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 0, row: 0)),
                ], target: nil, solutionFrom: BoardSquare(col: 3, row: 4), solutionTo: BoardSquare(col: 4, row: 3),
                   clue: "הרגלי מכה משבצת אחת באלכסון קדימה"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .queen, white: true, at: BoardSquare(col: 2, row: 5)),
                    ChessPiece(kind: .rook, white: false, at: BoardSquare(col: 6, row: 5)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 0, row: 0)),
                ], target: nil, solutionFrom: BoardSquare(col: 2, row: 5), solutionTo: BoardSquare(col: 6, row: 5),
                   clue: "הכו עם המלכה את הצריח בשורה החמישית"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 4, row: 4)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 3, row: 3)),
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 7, row: 0)),
                ], target: nil, solutionFrom: BoardSquare(col: 4, row: 4), solutionTo: BoardSquare(col: 3, row: 3),
                   clue: "המלך יכול להכות כלי בלתי מוגן שצמוד אליו"),
            ]
        case .teen:
            [
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 6, row: 0)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 5, row: 1)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 6, row: 1)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 7, row: 1)),
                    ChessPiece(kind: .rook, white: true, at: BoardSquare(col: 3, row: 5)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                ], target: nil, solutionFrom: BoardSquare(col: 3, row: 5), solutionTo: BoardSquare(col: 3, row: 0),
                   clue: "מט שורה אחורית — הצריח עולה לשורה העליונה"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 4, row: 0)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 4, row: 2)),
                    ChessPiece(kind: .queen, white: true, at: BoardSquare(col: 1, row: 1)),
                ], target: nil, solutionFrom: BoardSquare(col: 1, row: 1), solutionTo: BoardSquare(col: 4, row: 1),
                   clue: "מט בעזרת המלך — המלכה צמודה למלך היריב ומוגנת"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 3, row: 0)),
                    ChessPiece(kind: .rook, white: true, at: BoardSquare(col: 7, row: 1)),
                    ChessPiece(kind: .rook, white: true, at: BoardSquare(col: 0, row: 5)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                ], target: nil, solutionFrom: BoardSquare(col: 0, row: 5), solutionTo: BoardSquare(col: 0, row: 0),
                   clue: "מט מדרגות בשני צריחים — צריח אחד סוגר את השורה השנייה והשני נותן מט"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 7, row: 0)),
                    ChessPiece(kind: .rook, white: false, at: BoardSquare(col: 6, row: 0)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 6, row: 1)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 7, row: 1)),
                    ChessPiece(kind: .knight, white: true, at: BoardSquare(col: 4, row: 3)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                ], target: nil, solutionFrom: BoardSquare(col: 4, row: 3), solutionTo: BoardSquare(col: 5, row: 1),
                   clue: "מט חנק — הפרש נותן שח למלך שחסום בכליו"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 6, row: 0)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 5, row: 1)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 7, row: 1)),
                    ChessPiece(kind: .bishop, white: true, at: BoardSquare(col: 3, row: 4)),
                    ChessPiece(kind: .queen, white: true, at: BoardSquare(col: 6, row: 4)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                ], target: nil, solutionFrom: BoardSquare(col: 6, row: 4), solutionTo: BoardSquare(col: 6, row: 1),
                   clue: "המלכה עולה למשבצת המוגנת על ידי הרץ ונותנת מט"),
                ChessPuzzle(pieces: [
                    ChessPiece(kind: .king, white: false, at: BoardSquare(col: 1, row: 0)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 0, row: 1)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 1, row: 1)),
                    ChessPiece(kind: .pawn, white: false, at: BoardSquare(col: 2, row: 1)),
                    ChessPiece(kind: .queen, white: true, at: BoardSquare(col: 5, row: 4)),
                    ChessPiece(kind: .king, white: true, at: BoardSquare(col: 6, row: 7)),
                ], target: nil, solutionFrom: BoardSquare(col: 5, row: 4), solutionTo: BoardSquare(col: 5, row: 0),
                   clue: "המלכה תוקפת את השורה האחורית למט מיידי"),
            ]
        }
        return Array(pool.shuffled().prefix(5)).map { p in
            guard Bool.random() else { return p }
            func flip(_ sq: BoardSquare) -> BoardSquare { BoardSquare(col: 7 - sq.col, row: sq.row) }
            return ChessPuzzle(pieces: p.pieces.map { ChessPiece(kind: $0.kind, white: $0.white, at: flip($0.at)) },
                               target: p.target.map(flip), solutionFrom: flip(p.solutionFrom),
                               solutionTo: flip(p.solutionTo), clue: p.clue)
        }
    }
}

struct ChessGame: View {
    @ObservedObject var s: GameSession
    @State private var puzzles = [ChessPuzzle]()

    var body: some View {
        ZStack {
            if puzzles.indices.contains(s.stage) {
                ChessBoardView(s: s, puzzle: puzzles[s.stage], total: puzzles.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if puzzles.isEmpty {
                puzzles = DealHistory.dealFresh(key: "CHESS:\(s.level.rawValue)",
                                                signature: { "\($0[0].solutionFrom.col),\($0[0].solutionTo.row)" }) {
                    ChessPuzzle.deal(level: s.level)
                }
            }
        }
    }
}

private struct ChessBoardView: View {
    @ObservedObject var s: GameSession
    let puzzle: ChessPuzzle
    let total: Int
    @State private var selected: BoardSquare?
    @State private var wrongSq: BoardSquare?
    @State private var attempt = 0

    var body: some View {
        let legal: Set<BoardSquare> = (!s.solved && selected != nil && s.level.rawValue <= Level.big.rawValue)
            ? Set(puzzle.legalMoves(from: selected!)) : []
        VStack(spacing: 8) {
            Text(s.solved ? "מהלך מצוין! \(puzzle.clue)" : (s.hint ? puzzle.clue : "בחרו כלי לבן והזיזו אותו למשבצת המתאימה"))
                .font(.headline).foregroundStyle(Color.tealGame).multilineTextAlignment(.center)
            GeometryReader { geo in
                let side = min(geo.size.width, geo.size.height, 440)
                VStack(spacing: 0) {
                    ForEach(0..<8, id: \.self) { r in
                        HStack(spacing: 0) {
                            ForEach(0..<8, id: \.self) { c in
                                let sq = BoardSquare(col: c, row: r)
                                let dark = (c + r) % 2 == 1
                                let isSel = !s.solved && selected == sq
                                let isHint = s.hint && !s.solved && (sq == puzzle.solutionFrom || (s.level == .little && sq == puzzle.solutionTo))
                                let bg: Color = wrongSq == sq ? Color(hex: "FFB5A7")
                                    : (isSel || isHint) ? Color(hex: "FFE599")
                                    : (s.solved && sq == puzzle.solutionTo) ? Color(hex: "A7E9C4")
                                    : dark ? Color(hex: "9AC0B4") : Color(hex: "FFF8E8")
                                let shown: ChessPiece? = if s.solved && sq == puzzle.solutionFrom { nil }
                                    else if s.solved && sq == puzzle.solutionTo {
                                        puzzle.piece(at: puzzle.solutionFrom).map { ChessPiece(kind: $0.kind, white: $0.white, at: sq) }
                                    } else { puzzle.piece(at: sq) }
                                Button { tap(sq) } label: {
                                    ZStack {
                                        bg
                                        Canvas { ctx, size in
                                            if !s.solved && puzzle.target == sq {
                                                drawMiniStar(in: &ctx, center: CGPoint(x: size.width / 2, y: size.height / 2),
                                                             radius: min(size.width, size.height) * 0.36, color: Color(hex: "E9B44C"))
                                            }
                                            if legal.contains(sq) && shown == nil {
                                                let rad = min(size.width, size.height) * 0.18
                                                ctx.fill(Path(ellipseIn: CGRect(x: size.width / 2 - rad, y: size.height / 2 - rad, width: rad * 2, height: rad * 2)),
                                                         with: .color(Color.tealGame.opacity(0.35)))
                                            }
                                            if let shown {
                                                drawCrossFreeChessPiece(in: &ctx, size: size, piece: shown)
                                            }
                                        }
                                        .padding(2)
                                    }
                                }
                                .buttonStyle(.plain).disabled(s.solved)
                                .accessibilityIdentifier("chess-\(c)-\(r)")
                            }
                        }
                    }
                }
                .environment(\.layoutDirection, .leftToRight)
                .frame(width: side, height: side)
                .overlay(RoundedRectangle(cornerRadius: 6).stroke(Color.ink, lineWidth: 2))
                .position(x: geo.size.width / 2, y: geo.size.height / 2)
                .accessibilityIdentifier("chess-board")
            }
        }
        .onAppear {
            if s.level.rawValue <= Level.little.rawValue { selected = puzzle.solutionFrom }
            s.begin(total: total, question: "בצעו את המהלך המתאים בשחמט", source: puzzle.clue, hint: true)
        }
        .task(id: attempt) {
            guard wrongSq != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            wrongSq = nil
        }
    }

    private func tap(_ sq: BoardSquare) {
        guard !s.solved else { return }
        if let piece = puzzle.piece(at: sq), piece.white {
            selected = (selected == sq) ? nil : sq
            return
        }
        guard let from = selected else { return }
        if from == puzzle.solutionFrom && sq == puzzle.solutionTo {
            wrongSq = nil
            s.answer(true)
        } else {
            wrongSq = sq
            attempt += 1
            s.answer(false)
        }
    }
}

private func drawCrossFreeChessPiece(in ctx: inout GraphicsContext, size: CGSize, piece: ChessPiece) {
    let s = min(size.width, size.height)
    let cx = size.width / 2, cy = size.height / 2, r = s * 0.42
    let fill = piece.white ? Color(hex: "FFFCF4") : Color(hex: "23373B")
    let edge = piece.white ? Color(hex: "1A3A3A") : Color(hex: "E9C46A")
    let stroke = StrokeStyle(lineWidth: s * 0.06, lineCap: .round, lineJoin: .round)

    var base = Path()
    base.move(to: CGPoint(x: cx - r * 0.78, y: cy + r * 0.85))
    base.addLine(to: CGPoint(x: cx + r * 0.78, y: cy + r * 0.85))
    base.addLine(to: CGPoint(x: cx + r * 0.62, y: cy + r * 0.56))
    base.addLine(to: CGPoint(x: cx - r * 0.62, y: cy + r * 0.56))
    base.closeSubpath()

    switch piece.kind {
    case .king:
        // Royal 3-point pearl crown — strictly ZERO crosses!
        var body = Path()
        body.move(to: CGPoint(x: cx - r * 0.54, y: cy + r * 0.56))
        body.addLine(to: CGPoint(x: cx - r * 0.70, y: cy - r * 0.25))
        body.addLine(to: CGPoint(x: cx - r * 0.28, y: cy + r * 0.02))
        body.addLine(to: CGPoint(x: cx, y: cy - r * 0.48))
        body.addLine(to: CGPoint(x: cx + r * 0.28, y: cy + r * 0.02))
        body.addLine(to: CGPoint(x: cx + r * 0.70, y: cy - r * 0.25))
        body.addLine(to: CGPoint(x: cx + r * 0.54, y: cy + r * 0.56))
        body.closeSubpath()
        ctx.fill(body, with: .color(fill)); ctx.stroke(body, with: .color(edge), style: stroke)
        ctx.fill(base, with: .color(fill)); ctx.stroke(base, with: .color(edge), style: stroke)
        let jewel = Color(hex: "E9B44C")
        for (px, py, rad) in [(-r * 0.70, -r * 0.34, r * 0.16), (0, -r * 0.60, r * 0.20), (r * 0.70, -r * 0.34, r * 0.16)] {
            ctx.fill(Path(ellipseIn: CGRect(x: cx + px - rad, y: cy + py - rad, width: rad * 2, height: rad * 2)), with: .color(jewel))
        }
    case .queen:
        var body = Path()
        body.move(to: CGPoint(x: cx - r * 0.56, y: cy + r * 0.56))
        body.addLine(to: CGPoint(x: cx - r * 0.76, y: cy - r * 0.34))
        body.addLine(to: CGPoint(x: cx - r * 0.38, y: cy + r * 0.04))
        body.addLine(to: CGPoint(x: cx - r * 0.20, y: cy - r * 0.44))
        body.addLine(to: CGPoint(x: cx, y: cy + r * 0.02))
        body.addLine(to: CGPoint(x: cx + r * 0.20, y: cy - r * 0.44))
        body.addLine(to: CGPoint(x: cx + r * 0.38, y: cy + r * 0.04))
        body.addLine(to: CGPoint(x: cx + r * 0.76, y: cy - r * 0.34))
        body.addLine(to: CGPoint(x: cx + r * 0.56, y: cy + r * 0.56))
        body.closeSubpath()
        ctx.fill(body, with: .color(fill)); ctx.stroke(body, with: .color(edge), style: stroke)
        ctx.fill(base, with: .color(fill)); ctx.stroke(base, with: .color(edge), style: stroke)
    case .rook:
        var body = Path()
        body.move(to: CGPoint(x: cx - r * 0.56, y: cy + r * 0.56))
        body.addLine(to: CGPoint(x: cx - r * 0.56, y: cy - r * 0.56))
        body.addLine(to: CGPoint(x: cx - r * 0.28, y: cy - r * 0.56))
        body.addLine(to: CGPoint(x: cx - r * 0.28, y: cy - r * 0.34))
        body.addLine(to: CGPoint(x: cx - r * 0.12, y: cy - r * 0.34))
        body.addLine(to: CGPoint(x: cx - r * 0.12, y: cy - r * 0.56))
        body.addLine(to: CGPoint(x: cx + r * 0.12, y: cy - r * 0.56))
        body.addLine(to: CGPoint(x: cx + r * 0.12, y: cy - r * 0.34))
        body.addLine(to: CGPoint(x: cx + r * 0.28, y: cy - r * 0.34))
        body.addLine(to: CGPoint(x: cx + r * 0.28, y: cy - r * 0.56))
        body.addLine(to: CGPoint(x: cx + r * 0.56, y: cy - r * 0.56))
        body.addLine(to: CGPoint(x: cx + r * 0.56, y: cy + r * 0.56))
        body.closeSubpath()
        ctx.fill(body, with: .color(fill)); ctx.stroke(body, with: .color(edge), style: stroke)
        ctx.fill(base, with: .color(fill)); ctx.stroke(base, with: .color(edge), style: stroke)
    case .bishop:
        var body = Path()
        body.move(to: CGPoint(x: cx, y: cy - r * 0.62))
        body.addCurve(to: CGPoint(x: cx + r * 0.42, y: cy + r * 0.56),
                      control1: CGPoint(x: cx + r * 0.56, y: cy - r * 0.20),
                      control2: CGPoint(x: cx + r * 0.52, y: cy + r * 0.32))
        body.addLine(to: CGPoint(x: cx - r * 0.42, y: cy + r * 0.56))
        body.addCurve(to: CGPoint(x: cx, y: cy - r * 0.62),
                      control1: CGPoint(x: cx - r * 0.52, y: cy + r * 0.32),
                      control2: CGPoint(x: cx - r * 0.56, y: cy - r * 0.20))
        body.closeSubpath()
        ctx.fill(body, with: .color(fill)); ctx.stroke(body, with: .color(edge), style: stroke)
        let tip = Path(ellipseIn: CGRect(x: cx - r * 0.15, y: cy - r * 0.89, width: r * 0.30, height: r * 0.30))
        ctx.fill(tip, with: .color(fill)); ctx.stroke(tip, with: .color(edge), style: stroke)
        ctx.fill(base, with: .color(fill)); ctx.stroke(base, with: .color(edge), style: stroke)
    case .knight:
        var horse = Path()
        horse.move(to: CGPoint(x: cx - r * 0.46, y: cy + r * 0.56))
        horse.addLine(to: CGPoint(x: cx - r * 0.32, y: cy + r * 0.04))
        horse.addLine(to: CGPoint(x: cx - r * 0.66, y: cy - r * 0.10))
        horse.addLine(to: CGPoint(x: cx - r * 0.24, y: cy - r * 0.62))
        horse.addLine(to: CGPoint(x: cx + r * 0.08, y: cy - r * 0.72))
        horse.addLine(to: CGPoint(x: cx + r * 0.48, y: cy - r * 0.34))
        horse.addLine(to: CGPoint(x: cx + r * 0.54, y: cy + r * 0.56))
        horse.closeSubpath()
        ctx.fill(horse, with: .color(fill)); ctx.stroke(horse, with: .color(edge), style: stroke)
        ctx.fill(base, with: .color(fill)); ctx.stroke(base, with: .color(edge), style: stroke)
    case .pawn:
        var stem = Path()
        stem.move(to: CGPoint(x: cx - r * 0.42, y: cy + r * 0.56))
        stem.addLine(to: CGPoint(x: cx - r * 0.18, y: cy - r * 0.08))
        stem.addLine(to: CGPoint(x: cx + r * 0.18, y: cy - r * 0.08))
        stem.addLine(to: CGPoint(x: cx + r * 0.42, y: cy + r * 0.56))
        stem.closeSubpath()
        ctx.fill(stem, with: .color(fill)); ctx.stroke(stem, with: .color(edge), style: stroke)
        let head = Path(ellipseIn: CGRect(x: cx - r * 0.32, y: cy - r * 0.66, width: r * 0.64, height: r * 0.64))
        ctx.fill(head, with: .color(fill)); ctx.stroke(head, with: .color(edge), style: stroke)
        ctx.fill(base, with: .color(fill)); ctx.stroke(base, with: .color(edge), style: stroke)
    }
}

// MARK: - 2. Checkers (דמקה)

struct CheckerPiece {
    let at: BoardSquare
    let white: Bool
    let king: Bool
    init(at: BoardSquare, white: Bool, king: Bool = false) {
        self.at = at; self.white = white; self.king = king
    }
}

struct CheckersPuzzle {
    let initial: [CheckerPiece]
    let clue: String

    static func captures(in pieces: [CheckerPiece], from: BoardSquare) -> [(BoardSquare, BoardSquare)] {
        guard let mover = pieces.first(where: { $0.at == from }) else { return [] }
        let dirs = mover.king ? [(-1,-1),(1,-1),(-1,1),(1,1)] : (mover.white ? [(-1,-1),(1,-1)] : [(-1,1),(1,1)])
        return dirs.compactMap { dc, dr in
            let mid = BoardSquare(col: from.col + dc, row: from.row + dr)
            let land = BoardSquare(col: from.col + dc * 2, row: from.row + dr * 2)
            guard land.inBounds8,
                  pieces.contains(where: { $0.at == mid && $0.white != mover.white }),
                  !pieces.contains(where: { $0.at == land }) else { return nil }
            return (land, mid)
        }
    }

    static func deal(level: Level) -> [CheckersPuzzle] {
        let pool: [CheckersPuzzle] = switch level {
        case .baby, .little:
            [
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 2, row: 5), white: true), CheckerPiece(at: BoardSquare(col: 3, row: 4), white: false)],
                               clue: "קפצו באלכסון מעל הכלי האדום כדי להכות אותו"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 5, row: 6), white: true), CheckerPiece(at: BoardSquare(col: 4, row: 5), white: false)],
                               clue: "דלגו משבצת אחת באלכסון מעל היריב"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 3, row: 4), white: true), CheckerPiece(at: BoardSquare(col: 4, row: 3), white: false)],
                               clue: "בחרו את הכלי וקפצו מעל היריב באלכסון"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 4, row: 5), white: true), CheckerPiece(at: BoardSquare(col: 3, row: 4), white: false)],
                               clue: "הכאה באלכסון קדימה מעל היריב"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 1, row: 6), white: true), CheckerPiece(at: BoardSquare(col: 2, row: 5), white: false)],
                               clue: "דלגו מעל הכלי האדום למשבצת הפנויה שמאחוריו"),
            ]
        case .big:
            [
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 1, row: 6), white: true), CheckerPiece(at: BoardSquare(col: 2, row: 5), white: false), CheckerPiece(at: BoardSquare(col: 4, row: 3), white: false)],
                               clue: "הכאה כפולה — המשיכו לקפוץ באותו כלי"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 5, row: 6), white: true), CheckerPiece(at: BoardSquare(col: 4, row: 5), white: false), CheckerPiece(at: BoardSquare(col: 2, row: 3), white: false)],
                               clue: "בצעו שתי הכאות רצופות באלכסון"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 2, row: 5), white: true), CheckerPiece(at: BoardSquare(col: 3, row: 4), white: false), CheckerPiece(at: BoardSquare(col: 3, row: 2), white: false)],
                               clue: "קפצו ימינה ואחר כך שמאלה בהכאה כפולה"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 4, row: 5), white: true), CheckerPiece(at: BoardSquare(col: 3, row: 4), white: false), CheckerPiece(at: BoardSquare(col: 3, row: 2), white: false)],
                               clue: "שתי הכאות ברצף עד השורה העליונה להכתרה למלכה"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 3, row: 6), white: true), CheckerPiece(at: BoardSquare(col: 4, row: 5), white: false), CheckerPiece(at: BoardSquare(col: 4, row: 3), white: false)],
                               clue: "קפצו מעל שני הכלים בזיגזג"),
            ]
        case .teen:
            [
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 1, row: 6), white: true), CheckerPiece(at: BoardSquare(col: 2, row: 5), white: false), CheckerPiece(at: BoardSquare(col: 4, row: 3), white: false), CheckerPiece(at: BoardSquare(col: 4, row: 1), white: false)],
                               clue: "הכאה משולשת עד להכתרה בשורה העליונה"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 2, row: 1), white: true, king: true), CheckerPiece(at: BoardSquare(col: 3, row: 2), white: false), CheckerPiece(at: BoardSquare(col: 5, row: 4), white: false), CheckerPiece(at: BoardSquare(col: 5, row: 6), white: false)],
                               clue: "מלכה יכולה להכות גם אחורה וגם קדימה — נקו את כל הכלים"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 6, row: 1), white: true, king: true), CheckerPiece(at: BoardSquare(col: 5, row: 2), white: false), CheckerPiece(at: BoardSquare(col: 3, row: 4), white: false), CheckerPiece(at: BoardSquare(col: 3, row: 6), white: false)],
                               clue: "שרשרת של שלוש הכאות עם המלכה"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 5, row: 6), white: true), CheckerPiece(at: BoardSquare(col: 4, row: 5), white: false), CheckerPiece(at: BoardSquare(col: 2, row: 3), white: false), CheckerPiece(at: BoardSquare(col: 2, row: 1), white: false)],
                               clue: "שלוש קפיצות רצופות באלכסון"),
                CheckersPuzzle(initial: [CheckerPiece(at: BoardSquare(col: 1, row: 2), white: true, king: true), CheckerPiece(at: BoardSquare(col: 2, row: 3), white: false), CheckerPiece(at: BoardSquare(col: 4, row: 5), white: false), CheckerPiece(at: BoardSquare(col: 6, row: 5), white: false)],
                               clue: "המלכה קופצת מטה ומעלה כדי לאסוף את שלושת הכלים"),
            ]
        }
        return Array(pool.shuffled().prefix(5)).map { p in
            guard Bool.random() else { return p }
            return CheckersPuzzle(initial: p.initial.map { CheckerPiece(at: BoardSquare(col: 7 - $0.at.col, row: $0.at.row), white: $0.white, king: $0.king) }, clue: p.clue)
        }
    }
}

struct CheckersGame: View {
    @ObservedObject var s: GameSession
    @State private var puzzles = [CheckersPuzzle]()

    var body: some View {
        ZStack {
            if puzzles.indices.contains(s.stage) {
                CheckersBoardView(s: s, puzzle: puzzles[s.stage], total: puzzles.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if puzzles.isEmpty {
                puzzles = DealHistory.dealFresh(key: "CHECKERS:\(s.level.rawValue)",
                                                signature: { "\($0[0].initial[0].at.col),\($0[0].initial.count)" }) {
                    CheckersPuzzle.deal(level: s.level)
                }
            }
        }
    }
}

private struct CheckersBoardView: View {
    @ObservedObject var s: GameSession
    let puzzle: CheckersPuzzle
    let total: Int
    @State private var pieces: [CheckerPiece]
    @State private var selected: BoardSquare?
    @State private var wrongSq: BoardSquare?
    @State private var attempt = 0

    init(s: GameSession, puzzle: CheckersPuzzle, total: Int) {
        self.s = s; self.puzzle = puzzle; self.total = total
        _pieces = State(initialValue: puzzle.initial)
        _selected = State(initialValue: puzzle.initial.first { $0.white }?.at)
    }

    var body: some View {
        let targets = (!s.solved && selected != nil) ? Set(CheckersPuzzle.captures(in: pieces, from: selected!).map(\.0)) : Set<BoardSquare>()
        VStack(spacing: 8) {
            Text(s.solved ? "הכאה מושלמת!" : puzzle.clue)
                .font(.headline).foregroundStyle(Color.tealGame).multilineTextAlignment(.center)
            GeometryReader { geo in
                let side = min(geo.size.width, geo.size.height, 440)
                VStack(spacing: 0) {
                    ForEach(0..<8, id: \.self) { r in
                        HStack(spacing: 0) {
                            ForEach(0..<8, id: \.self) { c in
                                let sq = BoardSquare(col: c, row: r)
                                let dark = (c + r) % 2 == 1
                                let bg: Color = wrongSq == sq ? Color(hex: "FFB5A7")
                                    : ((!s.solved && selected == sq) || (s.hint && targets.contains(sq))) ? Color(hex: "FFE599")
                                    : dark ? Color(hex: "9C5E3C") : Color(hex: "FFF5E4")
                                let piece = pieces.first { $0.at == sq }
                                Button { tap(sq) } label: {
                                    ZStack {
                                        bg
                                        Canvas { ctx, size in
                                            let cx = size.width / 2, cy = size.height / 2
                                            if targets.contains(sq) && !s.solved {
                                                let rad = min(size.width, size.height) * 0.22
                                                ctx.fill(Path(ellipseIn: CGRect(x: cx - rad, y: cy - rad, width: rad * 2, height: rad * 2)),
                                                         with: .color(Color(hex: "FFD166").opacity(0.65)))
                                            }
                                            if let piece {
                                                let rad = min(size.width, size.height) * 0.40
                                                let rim = piece.white ? Color.ink : Color(hex: "7A281A")
                                                let base = piece.white ? Color.tealGame : Color(hex: "D95D39")
                                                ctx.fill(Path(ellipseIn: CGRect(x: cx - rad, y: cy - rad, width: rad * 2, height: rad * 2)), with: .color(rim))
                                                let ir = rad * 0.85
                                                ctx.fill(Path(ellipseIn: CGRect(x: cx - ir, y: cy - ir, width: ir * 2, height: ir * 2)), with: .color(base))
                                                if piece.king {
                                                    let cr = rad * 0.55
                                                    var crown = Path()
                                                    crown.move(to: CGPoint(x: cx - cr, y: cy + cr * 0.5))
                                                    crown.addLine(to: CGPoint(x: cx - cr, y: cy - cr * 0.4))
                                                    crown.addLine(to: CGPoint(x: cx - cr * 0.4, y: cy))
                                                    crown.addLine(to: CGPoint(x: cx, y: cy - cr * 0.65))
                                                    crown.addLine(to: CGPoint(x: cx + cr * 0.4, y: cy))
                                                    crown.addLine(to: CGPoint(x: cx + cr, y: cy - cr * 0.4))
                                                    crown.addLine(to: CGPoint(x: cx + cr, y: cy + cr * 0.5))
                                                    crown.closeSubpath()
                                                    ctx.fill(crown, with: .color(Color(hex: "FFD166")))
                                                }
                                            }
                                        }
                                        .padding(2)
                                    }
                                }
                                .buttonStyle(.plain).disabled(s.solved)
                                .accessibilityIdentifier("checkers-\(c)-\(r)")
                            }
                        }
                    }
                }
                .environment(\.layoutDirection, .leftToRight)
                .frame(width: side, height: side)
                .overlay(RoundedRectangle(cornerRadius: 6).stroke(Color(hex: "6B3D24"), lineWidth: 2))
                .position(x: geo.size.width / 2, y: geo.size.height / 2)
                .accessibilityIdentifier("checkers-board")
            }
        }
        .onAppear {
            s.begin(total: total, question: "בצעו את ההכאה בדמקה", source: puzzle.clue, hint: true)
        }
        .task(id: attempt) {
            guard wrongSq != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            wrongSq = nil
        }
    }

    private func tap(_ sq: BoardSquare) {
        guard !s.solved else { return }
        if pieces.contains(where: { $0.at == sq && $0.white }) { selected = sq; return }
        guard let from = selected else { return }
        let caps = CheckersPuzzle.captures(in: pieces, from: from)
        guard let match = caps.first(where: { $0.0 == sq }),
              let mover = pieces.first(where: { $0.at == from }) else {
            wrongSq = sq; attempt += 1; s.answer(false); return
        }
        s.dismissHint()
        pieces = pieces.filter { $0.at != from && $0.at != match.1 } +
            [CheckerPiece(at: sq, white: true, king: mover.king || sq.row == 0)]
        selected = sq
        wrongSq = nil
        if !pieces.contains(where: { !$0.white }) { s.answer(true) }
    }
}

// MARK: - 3. Peg Solitaire (מחשבת)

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
                .font(.headline).foregroundStyle(stuck ? Color(hex: "B52F1E") : Color.tealGame)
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

// MARK: - 4. Sudoku (סודוקו)

struct SudokuPuzzle {
    let size, boxCols, boxRows: Int
    let solution, givens: [Int]

    private static let base4 = [1,2,3,4, 3,4,1,2, 2,1,4,3, 4,3,2,1]
    private static let base6 = [
        1,2,3,4,5,6, 4,5,6,1,2,3, 2,3,1,5,6,4,
        5,6,4,2,3,1, 3,1,2,6,4,5, 6,4,5,3,1,2,
    ]
    private static let base9 = [
        5,3,4,6,7,8,9,1,2, 6,7,2,1,9,5,3,4,8, 1,9,8,3,4,2,5,6,7,
        8,5,9,7,6,1,4,2,3, 4,2,6,8,5,3,7,9,1, 7,1,3,9,2,4,8,5,6,
        9,6,1,5,3,7,2,8,4, 2,8,7,4,1,9,6,3,5, 3,4,5,2,8,6,1,7,9,
    ]

    static func generate(level: Level) -> SudokuPuzzle {
        let (n, bc, br, src, blanks): (Int, Int, Int, [Int], Int) = switch level {
        case .baby, .little: (4, 2, 2, base4, 5)
        case .big: (6, 3, 2, base6, 10)
        case .teen: (9, 3, 3, base9, 18)
        }
        let digits = Array(1...n).shuffled()
        let rows = Array(0..<(n / br)).shuffled().flatMap { b in Array(0..<br).shuffled().map { b * br + $0 } }
        let cols = Array(0..<(n / bc)).shuffled().flatMap { s in Array(0..<bc).shuffled().map { s * bc + $0 } }
        var sol = Array(repeating: 0, count: n * n)
        for r in 0..<n {
            for c in 0..<n {
                sol[r * n + c] = digits[src[rows[r] * n + cols[c]] - 1]
            }
        }
        var givens = sol
        for i in Array(0..<(n * n)).shuffled().prefix(blanks) { givens[i] = 0 }
        return SudokuPuzzle(size: n, boxCols: bc, boxRows: br, solution: sol, givens: givens)
    }
}

struct SudokuGame: View {
    @ObservedObject var s: GameSession
    @State private var puzzles = [SudokuPuzzle]()

    var body: some View {
        ZStack {
            if puzzles.indices.contains(s.stage) {
                SudokuBoardView(s: s, puzzle: puzzles[s.stage], total: puzzles.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if puzzles.isEmpty {
                puzzles = (0..<2).map { _ in SudokuPuzzle.generate(level: s.level) }
            }
        }
    }
}

private struct SudokuBoardView: View {
    @ObservedObject var s: GameSession
    let puzzle: SudokuPuzzle
    let total: Int
    @State private var entries: [Int]
    @State private var selected: Int
    @State private var wrongDigit: Int?
    @State private var attempt = 0

    init(s: GameSession, puzzle: SudokuPuzzle, total: Int) {
        self.s = s; self.puzzle = puzzle; self.total = total
        _entries = State(initialValue: puzzle.givens)
        _selected = State(initialValue: puzzle.givens.firstIndex(of: 0) ?? 0)
    }

    var body: some View {
        let n = puzzle.size
        VStack(spacing: 8) {
            GeometryReader { geo in
                let side = min(geo.size.width, geo.size.height, 400)
                ZStack {
                    VStack(spacing: 0) {
                        ForEach(0..<n, id: \.self) { r in
                            HStack(spacing: 0) {
                                ForEach(0..<n, id: \.self) { c in
                                    let idx = r * n + c
                                    let given = puzzle.givens[idx] != 0
                                    let val = s.solved ? puzzle.solution[idx] : entries[idx]
                                    let isSel = !s.solved && idx == selected
                                    let bg: Color = (s.hint && isSel) ? Color(hex: "FFE599")
                                        : isSel ? Color(hex: "FFF2C6")
                                        : given ? Color(hex: "EDF4F7")
                                        : val != 0 ? Color(hex: "CCF1DF") : .white
                                    Button {
                                        if !s.solved && !given && entries[idx] == 0 { selected = idx }
                                    } label: {
                                        ZStack {
                                            bg
                                            if val != 0 {
                                                Text(String(val))
                                                    .font(.system(size: n <= 4 ? 26 : (n <= 6 ? 21 : 17), weight: given ? .heavy : .bold))
                                                    .foregroundStyle(given ? Color.ink : Color.tealGame)
                                            }
                                        }
                                        .overlay(Rectangle().stroke(Color(hex: "B5C7D3"), lineWidth: 0.5))
                                    }
                                    .buttonStyle(.plain)
                                    .accessibilityIdentifier("sudoku-\(c)-\(r)")
                                }
                            }
                        }
                    }
                    Canvas { ctx, size in
                        let cw = size.width / CGFloat(n), ch = size.height / CGFloat(n)
                        var lines = Path()
                        var c = puzzle.boxCols
                        while c < n { lines.move(to: CGPoint(x: CGFloat(c) * cw, y: 0)); lines.addLine(to: CGPoint(x: CGFloat(c) * cw, y: size.height)); c += puzzle.boxCols }
                        var r = puzzle.boxRows
                        while r < n { lines.move(to: CGPoint(x: 0, y: CGFloat(r) * ch)); lines.addLine(to: CGPoint(x: size.width, y: CGFloat(r) * ch)); r += puzzle.boxRows }
                        ctx.stroke(lines, with: .color(Color.ink), lineWidth: 2.5)
                    }.allowsHitTesting(false)
                }
                .environment(\.layoutDirection, .leftToRight)
                .frame(width: side, height: side)
                .overlay(Rectangle().stroke(Color.ink, lineWidth: 2.5))
                .position(x: geo.size.width / 2, y: geo.size.height / 2)
                .accessibilityIdentifier("sudoku-board")
            }
            if s.hint && !s.solved && puzzle.solution.indices.contains(selected) {
                Text("רמז: נסו את הספרה \(puzzle.solution[selected]) במשבצת המסומנת")
                    .font(.subheadline.bold()).foregroundStyle(Color(hex: "9C6615"))
            }
            HStack(spacing: n >= 9 ? 4 : 8) {
                ForEach(1...n, id: \.self) { d in
                    let wrong = wrongDigit == d
                    let shape = RoundedRectangle(cornerRadius: 12)
                    Button { pick(d) } label: {
                        ZStack {
                            shape.fill(wrong ? Color(hex: "B52F1E") : Color.tealGame).offset(y: 3)
                            shape.fill(wrong ? Color(hex: "FFD7CD") : .white)
                            shape.stroke(wrong ? Color(hex: "B52F1E") : Color.tealGame)
                            Text(String(d)).font(.system(size: n >= 9 ? 17 : 21, weight: .heavy)).foregroundStyle(Color.ink)
                        }
                    }
                    .frame(width: n >= 9 ? 36 : 50, height: 46)
                    .buttonStyle(AnswerStyle()).disabled(s.solved)
                    .accessibilityIdentifier("sudoku-key-\(d)")
                }
            }
            .environment(\.layoutDirection, .leftToRight)
        }
        .onAppear {
            s.begin(total: total, question: "השלימו את הסודוקו בלי חזרות",
                    source: "בכל שורה, טור וריבוע פנימי כל ספרה מופיעה פעם אחת בלבד", hint: true)
            s.onNumber = { idx in
                let d = idx + 1
                if d >= 1 && d <= n { pick(d) }
            }
        }
        .task(id: attempt) {
            guard wrongDigit != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            wrongDigit = nil
        }
    }

    private func pick(_ digit: Int) {
        guard !s.solved, entries.indices.contains(selected), entries[selected] == 0 else { return }
        s.dismissHint()
        if puzzle.solution[selected] != digit {
            wrongDigit = digit; attempt += 1; s.answer(false); return
        }
        entries[selected] = digit
        wrongDigit = nil
        if let next = entries.firstIndex(of: 0) {
            selected = next
        } else {
            s.answer(true)
        }
    }
}

private func drawMiniStar(in ctx: inout GraphicsContext, center: CGPoint, radius: CGFloat, color: Color) {
    var p = Path()
    for i in 0..<10 {
        let r = i.isMultiple(of: 2) ? radius : radius * 0.45
        let a = -Double.pi / 2 + Double(i) * Double.pi / 5
        let pt = CGPoint(x: center.x + r * CGFloat(cos(a)), y: center.y + r * CGFloat(sin(a)))
        if i == 0 { p.move(to: pt) } else { p.addLine(to: pt) }
    }
    p.closeSubpath()
    ctx.fill(p, with: .color(color))
}
