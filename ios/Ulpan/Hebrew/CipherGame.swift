import SwiftUI

enum CipherSymbol: CaseIterable {
    case star, circle, triangle, diamond, heart, square, hexagon, moon,
         sun, drop, cross, crown, house, flower, bolt, wave

    var color: Color {
        switch self {
        case .star: Color(hex: "E09F24")
        case .circle: Color(hex: "2B7A78")
        case .triangle: Color(hex: "D95D39")
        case .diamond: Color(hex: "7F5AF0")
        case .heart: Color(hex: "D6456B")
        case .square: Color(hex: "3A7CA5")
        case .hexagon: Color(hex: "3E8E41")
        case .moon: Color(hex: "4A5D9E")
        case .sun: Color(hex: "E67E22")
        case .drop: Color(hex: "1E90B5")
        case .cross: Color(hex: "B55D96")
        case .crown: Color(hex: "C48A18")
        case .house: Color(hex: "8C5A3C")
        case .flower: Color(hex: "CC4B7A")
        case .bolt: Color(hex: "D4A017")
        case .wave: Color(hex: "218C8D")
        }
    }
}

struct CipherPuzzle {
    let sentence: String
    let chars: [Character]
    let mapping: [Character: CipherSymbol]
    let legend: [(Character, CipherSymbol)]
    let letterIndices: [Int]
    let words: [[Int]]

    init(sentence: String, mapping: [Character: CipherSymbol], legend: [(Character, CipherSymbol)]) {
        self.sentence = sentence
        let chars = Array(sentence)
        self.chars = chars
        self.mapping = mapping
        self.legend = legend
        self.letterIndices = chars.indices.filter { chars[$0] != " " }
        var groups = [[Int]]()
        var current = [Int]()
        for i in chars.indices {
            if chars[i] == " " {
                if !current.isEmpty { groups.append(current); current = [] }
            } else {
                current.append(i)
            }
        }
        if !current.isEmpty { groups.append(current) }
        self.words = groups
    }

    static func deal(level: Level) -> [CipherPuzzle] {
        let pool: [String] = switch level {
        case .baby, .little:
            ["שבת שלום", "אור טוב", "חג שמח", "שלום רב", "יום טוב", "לב טוב", "אבא אמא", "שיר חדש"]
        case .big:
            ["אור גדול בשמים", "תורה היא עץ חיים", "ואהבת לרעך כמוך", "שלום על ישראל",
             "מודה אני לפניך", "כבד את אביך", "דרך ארץ קדמה", "עולם חסד יבנה"]
        case .teen:
            ["איזהו חכם הלומד מכל אדם", "אם אין אני לי מי לי", "סוף מעשה במחשבה תחילה",
             "כל ישראל ערבים זה בזה", "טוב שם משמן טוב", "הווי מקבל את כל האדם",
             "לא המדרש עיקר אלא המעשה", "מעט מן האור דוחה חושך"]
        }
        return Array(pool.shuffled().prefix(5)).map { sentence in
            var unique = [Character]()
            for ch in sentence where ch != " " && !unique.contains(ch) { unique.append(ch) }
            let symbols = Array(CipherSymbol.allCases.shuffled().prefix(unique.count))
            let mapping = Dictionary(uniqueKeysWithValues: zip(unique, symbols))
            let legend = unique.map { ($0, mapping[$0]!) }.shuffled()
            return CipherPuzzle(sentence: sentence, mapping: mapping, legend: legend)
        }
    }
}

struct CipherGame: View {
    @ObservedObject var s: GameSession
    @State private var puzzles = [CipherPuzzle]()

    var body: some View {
        ZStack {
            if puzzles.indices.contains(s.stage) {
                CipherBoard(s: s, puzzle: puzzles[s.stage], total: puzzles.count)
                    .id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if puzzles.isEmpty {
                puzzles = DealHistory.dealFresh(key: "CIPHER:\(s.level.rawValue)",
                                                signature: { $0[0].sentence }) {
                    CipherPuzzle.deal(level: s.level)
                }
            }
        }
    }
}

private struct CipherBoard: View {
    @ObservedObject var s: GameSession
    let puzzle: CipherPuzzle
    let total: Int
    @State private var filled = Set<Int>()
    @State private var cursor = 0
    @State private var wrongKey: Character?
    @State private var attempt = 0

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                VStack(spacing: 8) {
                    CipherWrapLayout(hSpacing: 18, vSpacing: 10) {
                        ForEach(puzzle.words.indices, id: \.self) { wIdx in
                            HStack(spacing: 4) {
                                ForEach(puzzle.words[wIdx], id: \.self) { slot in
                                    let ch = puzzle.chars[slot]
                                    let sym = puzzle.mapping[ch]!
                                    let done = s.solved || filled.contains(slot)
                                    let active = !s.solved && slot == cursor
                                    let fill: Color = done ? Color(hex: "CCF1DF") : active ? Color(hex: "FFF2C6") : Color(hex: "F8F6F1")
                                    let edge: Color = done ? Color(hex: "2B7A78") : active ? Color(hex: "D8943A") : Color(hex: "B8C9C6")
                                    Button {
                                        if !s.solved && !done { cursor = slot }
                                    } label: {
                                        VStack(spacing: 4) {
                                            ZStack {
                                                RoundedRectangle(cornerRadius: 8).fill(fill)
                                                RoundedRectangle(cornerRadius: 8).stroke(edge, lineWidth: active ? 2.5 : 1.2)
                                                Text(done ? String(ch) : "")
                                                    .font(.system(size: 20, weight: .heavy))
                                                    .foregroundStyle(Color.ink)
                                            }
                                            .frame(width: 34, height: 34)
                                            Canvas { ctx, size in
                                                drawCipherSymbol(in: &ctx, symbol: sym, size: size)
                                            }
                                            .frame(width: 24, height: 24)
                                        }
                                    }
                                    .buttonStyle(.plain)
                                    .accessibilityLabel(done ? "אות \(ch)" : "משבצת אות")
                                    .accessibilityIdentifier("cipher-slot-\(slot)")
                                }
                            }
                        }
                    }
                    .frame(maxWidth: .infinity)
                    Text(s.solved ? puzzle.sentence : "מלאו את האותיות מעל הסמלים מימין לשמאל בעזרת המקרא")
                        .font(s.solved ? .title3.bold() : .subheadline.bold())
                        .foregroundStyle(Color.tealGame)
                        .multilineTextAlignment(.center)
                }
                .padding(12)
                .background(.white, in: RoundedRectangle(cornerRadius: 20))
                .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "B5D3CF"), lineWidth: 1.5))

                VStack(spacing: 8) {
                    Text("מקרא הסמלים — הקישו על האות המתאימה לסמל המסומן")
                        .font(.subheadline.bold()).foregroundStyle(Color.ink)
                        .multilineTextAlignment(.center)
                    let targetChar = puzzle.chars.indices.contains(cursor) ? puzzle.chars[cursor] : " "
                    CipherWrapLayout(hSpacing: 8, vSpacing: 8) {
                        ForEach(puzzle.legend.indices, id: \.self) { idx in
                            let (letter, sym) = puzzle.legend[idx]
                            let isHint = s.hint && !s.solved && letter == targetChar
                            let isWrong = wrongKey == letter
                            let fill: Color = isWrong ? Color(hex: "FFD7CD") : isHint ? Color(hex: "FFF2C6") : .white
                            let edge: Color = isWrong ? Color(hex: "B52F1E") : isHint ? Color(hex: "D8943A") : Color.tealGame
                            let shape = RoundedRectangle(cornerRadius: 16)
                            Button { pick(letter) } label: {
                                ZStack {
                                    shape.fill(edge).offset(y: 3)
                                    shape.fill(fill)
                                    shape.stroke(edge)
                                    VStack(spacing: 4) {
                                        Canvas { ctx, size in
                                            drawCipherSymbol(in: &ctx, symbol: sym, size: size)
                                        }
                                        .frame(width: 26, height: 26)
                                        Text(String(letter))
                                            .font(.system(size: 21, weight: .heavy))
                                            .foregroundStyle(Color.ink)
                                    }
                                }
                            }
                            .frame(width: 62, height: 74)
                            .buttonStyle(AnswerStyle()).disabled(s.solved)
                            .accessibilityLabel("אות \(letter)")
                            .accessibilityIdentifier("cipher-key-\(idx)")
                        }
                    }
                    .frame(maxWidth: .infinity)
                }
                .padding(10)
                .background(Color(hex: "FBF8F1"), in: RoundedRectangle(cornerRadius: 20))
                .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "DCD3C0")))
            }
            .padding(.vertical, 4)
        }
        .onAppear {
            cursor = puzzle.letterIndices.first ?? 0
            s.begin(total: total, question: "גלו את המשפט בכתב הסתרים",
                    source: "מלאו את האותיות מעל הסמלים מימין לשמאל בעזרת המקרא", hint: true)
            s.onNumber = { idx in
                if puzzle.legend.indices.contains(idx) { pick(puzzle.legend[idx].0) }
            }
        }
        .task(id: attempt) {
            guard wrongKey != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            wrongKey = nil
        }
    }

    private func pick(_ letter: Character) {
        guard !s.solved, puzzle.chars.indices.contains(cursor) else { return }
        s.dismissHint()
        if letter != puzzle.chars[cursor] {
            wrongKey = letter
            attempt += 1
            s.answer(false)
            return
        }
        wrongKey = nil
        filled.insert(cursor)
        if filled.count == puzzle.letterIndices.count {
            s.answer(true)
        } else {
            cursor = puzzle.letterIndices.first { $0 > cursor && !filled.contains($0) }
                ?? puzzle.letterIndices.first { !filled.contains($0) }
                ?? cursor
        }
    }
}

private struct CipherWrapLayout: Layout {
    let hSpacing: CGFloat
    let vSpacing: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? .infinity
        var rows: [(width: CGFloat, height: CGFloat)] = []
        var rowW: CGFloat = 0
        var rowH: CGFloat = 0
        for sub in subviews {
            let sz = sub.sizeThatFits(.unspecified)
            if rowW > 0 && rowW + hSpacing + sz.width > maxWidth {
                rows.append((rowW, rowH))
                rowW = sz.width
                rowH = sz.height
            } else {
                rowW = rowW == 0 ? sz.width : rowW + hSpacing + sz.width
                rowH = max(rowH, sz.height)
            }
        }
        if rowW > 0 { rows.append((rowW, rowH)) }
        let totalH = rows.reduce(0) { $0 + $1.height } + vSpacing * CGFloat(max(0, rows.count - 1))
        let totalW = rows.map(\.width).max() ?? 0
        return CGSize(width: min(maxWidth, totalW), height: totalH)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var rows: [[(LayoutSubview, CGSize)]] = []
        var current: [(LayoutSubview, CGSize)] = []
        var rowW: CGFloat = 0
        for sub in subviews {
            let sz = sub.sizeThatFits(.unspecified)
            if rowW > 0 && rowW + hSpacing + sz.width > bounds.width {
                rows.append(current)
                current = [(sub, sz)]
                rowW = sz.width
            } else {
                current.append((sub, sz))
                rowW = rowW == 0 ? sz.width : rowW + hSpacing + sz.width
            }
        }
        if !current.isEmpty { rows.append(current) }
        var y = bounds.minY
        for row in rows {
            let w = row.reduce(0) { $0 + $1.1.width } + hSpacing * CGFloat(max(0, row.count - 1))
            let h = row.map(\.1.height).max() ?? 0
            var x = bounds.minX + max(0, (bounds.width - w) / 2)
            for (sub, sz) in row {
                sub.place(at: CGPoint(x: x, y: y + (h - sz.height) / 2), proposal: ProposedViewSize(sz))
                x += sz.width + hSpacing
            }
            y += h + vSpacing
        }
    }
}

private func drawCipherSymbol(in ctx: inout GraphicsContext, symbol: CipherSymbol, size: CGSize) {
    let s = min(size.width, size.height)
    let cx = size.width / 2
    let cy = size.height / 2
    let r = s * 0.42
    let c = symbol.color

    switch symbol {
    case .circle:
        ctx.fill(Path(ellipseIn: CGRect(x: cx - r, y: cy - r, width: r * 2, height: r * 2)), with: .color(c))
    case .square:
        ctx.fill(Path(CGRect(x: cx - r * 0.85, y: cy - r * 0.85, width: r * 1.7, height: r * 1.7)), with: .color(c))
    case .triangle:
        var p = Path()
        p.move(to: CGPoint(x: cx, y: cy - r))
        p.addLine(to: CGPoint(x: cx + r * 0.95, y: cy + r * 0.85))
        p.addLine(to: CGPoint(x: cx - r * 0.95, y: cy + r * 0.85))
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .diamond:
        var p = Path()
        p.move(to: CGPoint(x: cx, y: cy - r))
        p.addLine(to: CGPoint(x: cx + r * 0.82, y: cy))
        p.addLine(to: CGPoint(x: cx, y: cy + r))
        p.addLine(to: CGPoint(x: cx - r * 0.82, y: cy))
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .star:
        var p = Path()
        for i in 0..<10 {
            let rad = i.isMultiple(of: 2) ? r : r * 0.44
            let a = -Double.pi / 2 + Double(i) * Double.pi / 5
            let pt = CGPoint(x: cx + rad * CGFloat(cos(a)), y: cy + rad * CGFloat(sin(a)))
            if i == 0 { p.move(to: pt) } else { p.addLine(to: pt) }
        }
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .heart:
        var p = Path()
        p.move(to: CGPoint(x: cx, y: cy + r * 0.88))
        p.addCurve(to: CGPoint(x: cx, y: cy - r * 0.25),
                   control1: CGPoint(x: cx - r * 1.2, y: cy + r * 0.15),
                   control2: CGPoint(x: cx - r * 0.95, y: cy - r * 0.95))
        p.addCurve(to: CGPoint(x: cx, y: cy + r * 0.88),
                   control1: CGPoint(x: cx + r * 0.95, y: cy - r * 0.95),
                   control2: CGPoint(x: cx + r * 1.2, y: cy + r * 0.15))
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .hexagon:
        var p = Path()
        for i in 0..<6 {
            let a = Double(i) * Double.pi / 3
            let pt = CGPoint(x: cx + r * CGFloat(cos(a)), y: cy + r * CGFloat(sin(a)))
            if i == 0 { p.move(to: pt) } else { p.addLine(to: pt) }
        }
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .moon:
        var p = Path()
        p.move(to: CGPoint(x: cx + r * 0.3, y: cy - r * 0.9))
        p.addCurve(to: CGPoint(x: cx + r * 0.3, y: cy + r * 0.9),
                   control1: CGPoint(x: cx - r * 0.9, y: cy - r * 0.6),
                   control2: CGPoint(x: cx - r * 0.9, y: cy + r * 0.6))
        p.addCurve(to: CGPoint(x: cx + r * 0.3, y: cy - r * 0.9),
                   control1: CGPoint(x: cx - r * 0.2, y: cy + r * 0.4),
                   control2: CGPoint(x: cx - r * 0.2, y: cy - r * 0.4))
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .sun:
        ctx.fill(Path(ellipseIn: CGRect(x: cx - r * 0.52, y: cy - r * 0.52, width: r * 1.04, height: r * 1.04)), with: .color(c))
        for i in 0..<8 {
            let a = Double(i) * Double.pi / 4
            var ray = Path()
            ray.move(to: CGPoint(x: cx + r * 0.68 * CGFloat(cos(a)), y: cy + r * 0.68 * CGFloat(sin(a))))
            ray.addLine(to: CGPoint(x: cx + r * 1.02 * CGFloat(cos(a)), y: cy + r * 1.02 * CGFloat(sin(a))))
            ctx.stroke(ray, with: .color(c), style: StrokeStyle(lineWidth: s * 0.09, lineCap: .round))
        }
    case .drop:
        var p = Path()
        p.move(to: CGPoint(x: cx, y: cy - r))
        p.addCurve(to: CGPoint(x: cx, y: cy + r),
                   control1: CGPoint(x: cx + r * 0.9, y: cy + r * 0.1),
                   control2: CGPoint(x: cx + r * 0.75, y: cy + r))
        p.addCurve(to: CGPoint(x: cx, y: cy - r),
                   control1: CGPoint(x: cx - r * 0.75, y: cy + r),
                   control2: CGPoint(x: cx - r * 0.9, y: cy + r * 0.1))
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .cross:
        var p = Path()
        p.move(to: CGPoint(x: cx - r * 0.78, y: cy))
        p.addLine(to: CGPoint(x: cx + r * 0.78, y: cy))
        p.move(to: CGPoint(x: cx, y: cy - r * 0.78))
        p.addLine(to: CGPoint(x: cx, y: cy + r * 0.78))
        ctx.stroke(p, with: .color(c), style: StrokeStyle(lineWidth: s * 0.24, lineCap: .round))
    case .crown:
        var p = Path()
        p.move(to: CGPoint(x: cx - r * 0.88, y: cy + r * 0.62))
        p.addLine(to: CGPoint(x: cx - r * 0.88, y: cy - r * 0.42))
        p.addLine(to: CGPoint(x: cx - r * 0.34, y: cy + r * 0.08))
        p.addLine(to: CGPoint(x: cx, y: cy - r * 0.72))
        p.addLine(to: CGPoint(x: cx + r * 0.34, y: cy + r * 0.08))
        p.addLine(to: CGPoint(x: cx + r * 0.88, y: cy - r * 0.42))
        p.addLine(to: CGPoint(x: cx + r * 0.88, y: cy + r * 0.62))
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .house:
        var p = Path()
        p.move(to: CGPoint(x: cx, y: cy - r * 0.92))
        p.addLine(to: CGPoint(x: cx + r * 0.9, y: cy - r * 0.05))
        p.addLine(to: CGPoint(x: cx + r * 0.68, y: cy - r * 0.05))
        p.addLine(to: CGPoint(x: cx + r * 0.68, y: cy + r * 0.82))
        p.addLine(to: CGPoint(x: cx - r * 0.68, y: cy + r * 0.82))
        p.addLine(to: CGPoint(x: cx - r * 0.68, y: cy - r * 0.05))
        p.addLine(to: CGPoint(x: cx - r * 0.9, y: cy - r * 0.05))
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .flower:
        for i in 0..<5 {
            let a = -Double.pi / 2 + Double(i) * 2 * Double.pi / 5
            let px = cx + r * 0.48 * CGFloat(cos(a))
            let py = cy + r * 0.48 * CGFloat(sin(a))
            ctx.fill(Path(ellipseIn: CGRect(x: px - r * 0.36, y: py - r * 0.36, width: r * 0.72, height: r * 0.72)), with: .color(c))
        }
        ctx.fill(Path(ellipseIn: CGRect(x: cx - r * 0.28, y: cy - r * 0.28, width: r * 0.56, height: r * 0.56)), with: .color(Color(hex: "FFD166")))
    case .bolt:
        var p = Path()
        p.move(to: CGPoint(x: cx + r * 0.15, y: cy - r))
        p.addLine(to: CGPoint(x: cx - r * 0.55, y: cy + r * 0.08))
        p.addLine(to: CGPoint(x: cx - r * 0.02, y: cy + r * 0.08))
        p.addLine(to: CGPoint(x: cx - r * 0.25, y: cy + r))
        p.addLine(to: CGPoint(x: cx + r * 0.55, y: cy - r * 0.12))
        p.addLine(to: CGPoint(x: cx + r * 0.04, y: cy - r * 0.12))
        p.closeSubpath()
        ctx.fill(p, with: .color(c))
    case .wave:
        var p = Path()
        p.move(to: CGPoint(x: cx - r * 0.9, y: cy))
        p.addQuadCurve(to: CGPoint(x: cx, y: cy), control: CGPoint(x: cx - r * 0.45, y: cy - r * 0.78))
        p.addQuadCurve(to: CGPoint(x: cx + r * 0.9, y: cy), control: CGPoint(x: cx + r * 0.45, y: cy + r * 0.78))
        ctx.stroke(p, with: .color(c), style: StrokeStyle(lineWidth: s * 0.11, lineCap: .round))
    }
}
