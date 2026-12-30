import SwiftUI

struct NiqqudGame: View {
    @ObservedObject var s: GameSession
    @State private var signs = [Niqqud]()
    @State private var words = [PointedWord]()

    private static let vavCompatible: Set<Niqqud> = [.patah, .qamats, .hiriq, .sheva]

    private var names: some View {
        let deck = Niqqud.pool(s.level).enumerated().map { index, sign in
            let vav = s.level.rawValue >= 2 && Self.vavCompatible.contains(sign) && index.isMultiple(of: 2)
            return LinePair(id: sign.rawValue, first: LineFace(sign.label.text) {
                SignPicture(sign: sign, vavCarrier: vav)
            }, second: LineFace(sign.label.text))
        }
        let prompt = LinePrompts("חברו כל סימן לשמו", chooseFirst: "מצאו את הסימן",
                                 chooseSecond: "בחרו את שם הסימן", tip: "געו בסימן כדי לשמוע את שמו",
                                 solved: "כל הכבוד! התאמתם את כל הסימנים בלוח",
                                 complete: "יישר כוח! סיימתם את כל לוחות הניקוד")
        return LineMatchingBoard(s: s, deck: deck, boardSize: deck.count / 3, prompt: prompt)
    }

    var body: some View {
        // Keep the host mounted while the first deal is being prepared.
        ZStack {
            if s.id == "NIQQUD_NAMES" {
                names
            } else if s.id == "NIQQUD_DRAW", signs.indices.contains(s.stage) {
                DrawSign(s: s, reader: s.reader, sign: signs[s.stage]).id(s.stage)
            } else if words.indices.contains(s.stage) {
                PointingBoard(s: s, reader: s.reader, board: words[s.stage]).id(s.stage)
            }
        }.onAppear {
            if s.id == "NIQQUD_DRAW", signs.isEmpty {
                signs = DealHistory.dealRounds(key: "NIQQUD_DRAW:\(s.level.rawValue)", signature: \.rawValue) {
                    Array(Niqqud.pool(s.level).shuffled().prefix(5))
                }
            }
            if s.id == "NIQQUD_WORDS", words.isEmpty {
                words = DealHistory.dealRounds(key: "NIQQUD_WORDS:\(s.level.rawValue)", signature: \.reading.text) {
                    PointedWord.deal(s.level)
                }
            }
        }
    }
}

enum NiqqudDisplay {
    case card, blank, trace, faint, hint

    static func drawing(_ level: Level, hint: Bool, solved: Bool) -> Self {
        if solved { return .blank }
        if hint { return .hint }
        switch level {
        case .little: return .trace
        case .big: return .faint
        default: return .blank
        }
    }
}

private struct SignPicture: View {
    let sign: Niqqud
    var display = NiqqudDisplay.card
    var strokes = [PenStroke]()
    var wrong = false
    var vavCarrier = false

    var body: some View {
        Canvas { context, size in
            let scale = min(size.width, size.height) / 100
            context.translateBy(x: size.width / 2 - 50 * scale, y: size.height / 2 - 50 * scale)
            context.scaleBy(x: scale, y: scale)
            let muted = Color(red: 0.48, green: 0.61, blue: 0.64)
            if sign == .shuruk {
                context.drawPen([CGPoint(x: 51, y: 24), CGPoint(x: 60, y: 24), CGPoint(x: 60, y: 53)],
                                color: muted, width: 7)
            } else if vavCarrier {
                context.drawPen([CGPoint(x: 44, y: 24), CGPoint(x: 53, y: 24), CGPoint(x: 53, y: 53)],
                                color: muted, width: 7)
            } else {
                let frame = CGRect(x: 32, y: 21, width: 36, height: 34)
                let carrier = Path(roundedRect: frame, cornerRadius: 7)
                context.fill(carrier, with: .color(muted.opacity(0.12)))
                if display == .card {
                    context.stroke(carrier, with: .color(muted), style: StrokeStyle(lineWidth: 2, dash: [5, 4]))
                } else {
                    context.stroke(carrier, with: .color(muted.opacity(0.55)), lineWidth: 1.2)
                }
            }
            switch display {
            case .blank: break
            case .card, .hint:
                let color = display == .hint ? Color(hex: "FFCA65") : .ink
                for line in sign.model {
                    context.drawPen(line, color: color, width: line.count == 1 ? 9 : 8)
                }
            case .trace, .faint:
                let color = Color.tealGame.opacity(display == .trace ? 0.68 : 0.40)
                for line in sign.model {
                    if line.count == 1, let p = line.first {
                        let rect = CGRect(x: p.x - 3.4, y: p.y - 3.4, width: 6.8, height: 6.8)
                        context.stroke(Path(ellipseIn: rect), with: .color(color), lineWidth: 1.6)
                    } else {
                        context.drawPen(line, color: color, width: 2.4, dash: [3, 4.75])
                    }
                }
            }
            for line in strokes {
                context.drawPen(line, color: wrong ? .red : .tealGame, width: line.count == 1 ? 6 : 5)
            }
        }
        .environment(\.layoutDirection, .leftToRight)
        .accessibilityLabel(sign.label.text)
    }
}

private struct DrawSign: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let sign: Niqqud
    @State private var ink = [PenStroke]()
    @State private var live = PenStroke()
    @State private var wrong = false

    var body: some View {
        VStack(spacing: 8) {
            Button { reader.read(sign.label) } label: {
                Text(sign.label.text).font(.perek(.title2, .bold))
                    .foregroundStyle(Color.ink)
                    .padding(.horizontal, 18).frame(minHeight: 48)
                    .background(.orange.opacity(reader.highlight(for: sign.label) == nil ? 0.14 : 0.38), in: Capsule())
            }
            SignPicture(sign: sign, display: .drawing(s.level, hint: s.hint, solved: s.solved),
                        strokes: ink + [live], wrong: wrong)
                .aspectRatio(1, contentMode: .fit)
                .background(.white, in: RoundedRectangle(cornerRadius: 20))
                .overlay(RoundedRectangle(cornerRadius: 20).stroke(
                    wrong ? Color.red : Color.tealGame.opacity(0.4), lineWidth: 2))
                .overlay {
                    GeometryReader { proxy in
                        let scale = 100 / max(1, min(proxy.size.width, proxy.size.height))
                        Color.clear.contentShape(Rectangle())
                            .highPriorityGesture(DragGesture(minimumDistance: 0)
                                .onChanged { event in put(event.location, scale: scale) }
                                .onEnded { event in
                                    put(event.location, scale: scale)
                                    if !live.isEmpty { ink.append(live) }
                                    live = []
                                })
                    }.environment(\.layoutDirection, .leftToRight)
                }
            HStack {
                Tile("ביטול קו") {
                    if !ink.isEmpty { ink.removeLast() }
                    wrong = false
                }
                Tile("ניקוי") {
                    ink = []
                    wrong = false
                }
                Tile("בדיקה", selected: true) {
                    wrong = !sign.accepts(ink)
                    s.answer(!wrong)
                }
            }.frame(height: 48).disabled(ink.isEmpty || !live.isEmpty || s.solved)
        }.frame(maxWidth: 480)
            // A finished sign needs no button.
            .onChange(of: ink) { if !s.solved && sign.accepts(ink) { s.answer(true) } }
            .onAppear {
                s.begin(total: 5, question: "ציירו את סימן הניקוד",
                        source: "געו פעם אחת לנקודה, והחליקו כדי לצייר קו", hint: true, narration: [sign.label])
            }
    }

    private func put(_ location: CGPoint, scale: CGFloat) {
        guard !s.solved, ink.count < 8 else { return }
        if live.isEmpty {
            reader.stop()
            wrong = false
        }
        let p = CGPoint(x: location.x * scale, y: location.y * scale)
        if live.count < 256 && (live.last?.penDistance(p) ?? 1) > 0.65 { live.append(p) }
    }
}

private struct PointingBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let board: PointedWord
    @State private var chosen: Niqqud?
    @GestureState private var dragging: TrayDrag<Niqqud>? = nil
    @State private var frames = [Int: CGRect]()
    @State private var filled = Set<Int>()
    @State private var wrong: Int?

    private let area = "niqqud-board"
    private var hover: Int? {
        guard let dragging else { return nil }
        return frames.first { $0.value.contains(dragging.point) }?.key
    }

    var body: some View {
        VStack(spacing: 10) {
            Button { reader.read(board.reading) } label: {
                HStack(spacing: 6) {
                    WordSpeaker(word: board.reading.text)
                    Text("האזנה  ·  \(filled.count) מתוך \(board.holes.count)")
                }
                .font(.perek(.headline)).foregroundStyle(Color.tealGame)
                .padding(.horizontal, 12).frame(minHeight: 48)
                .background(.white, in: Capsule())
            }
            HStack(spacing: 3) {
                ForEach(board.letters.indices, id: \.self) { i in
                    if board.letters[i] == " " { Spacer().frame(width: 12) }
                    else { letter(i) }
                }
            }.frame(maxHeight: 158)
            HStack(spacing: 6) {
                ForEach(board.cards, id: \.self) { sign in
                    card(sign)
                }
            }.frame(maxWidth: 540, maxHeight: 155)
        }
        .frame(maxWidth: 720)
        .coordinateSpace(name: area)
        .overlay {
            if let dragging {
                SignPicture(sign: dragging.id).frame(width: 68, height: 68)
                    .background(.yellow.opacity(0.9), in: RoundedRectangle(cornerRadius: 14))
                    .position(x: dragging.point.x, y: dragging.point.y - 42)
                    .allowsHitTesting(false).accessibilityHidden(true)
            }
        }
        .onAppear {
            s.begin(total: 5, question: "גררו את סימני הניקוד",
                    source: "בראשית א, \(board.verse) · אפשר גם לגעת בסימן ואז באות",
                    hint: true, narration: [board.reading])
        }
    }

    private func letter(_ index: Int) -> some View {
        let open = board.holes[index] != nil && !filled.contains(index)
        let text = board.letters[index]
        let pos = board.reading.text.index(board.reading.text.startIndex, offsetBy: index)
        let reading = reader.highlight(for: board.reading)?.contains(pos) == true
        let emphasized = reading || open && (s.hint || dragging != nil && hover == index)
        let fill = wrong == index ? Color.red.opacity(0.22) : filled.contains(index) ? Color.green.opacity(0.18)
            : emphasized ? Color.orange.opacity(0.23) : .white
        let edge = wrong == index ? Color.red : open ? Color.orange : Color.tealGame.opacity(0.4)
        let title = open && !s.hint ? board.incomplete(index) : text
        let value = open && !s.hint ? "חסר ניקוד" : (PointedWord.sign(text)?.label.text ?? "ללא תנועה")
        return Button {
            if open, let chosen { place(chosen, on: index) }
            else { reader.read(board.reading) }
        } label: {
            GeometryReader { geo in
                let size = min(geo.size.width, geo.size.height * 0.7)
                Text(title)
                    .font(.perek(fixed: size * (reading ? 0.95 : 0.74), reading ? .heavy : .semibold))
                    .foregroundStyle(Color.ink)
                    .lineLimit(1).minimumScaleFactor(0.7)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(fill, in: RoundedRectangle(cornerRadius: 12))
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(edge, lineWidth: open ? 2 : 1))
                    .overlay(alignment: .bottom) {
                        if open && !s.hint {
                            Capsule().fill(.orange).frame(width: size / 2, height: 4).padding(.bottom, 4)
                        }
                    }
                    .onChange(of: geo.frame(in: .named(area)), initial: true) { _, frame in frames[index] = frame }
            }
        }.buttonStyle(AnswerStyle {
            let letter = String(text.unicodeScalars.first!)
            if let item = HebrewLessons.shared.letters[letter] { reader.preview(item.reading) }
        })
            .accessibilityLabel("אות \(String(text.unicodeScalars.first!)), מקום \(index + 1)")
            .accessibilityValue(value)
    }


    private func card(_ sign: Niqqud) -> some View {
        let chosen = (dragging?.id ?? self.chosen) == sign
        let label = VStack(spacing: 1) {
            SignPicture(sign: sign)
            Text(sign.label.text)
                .font(.perek(.headline)).foregroundStyle(Color.ink)
                .lineLimit(1).minimumScaleFactor(0.45)
        }
        .padding(5)
        .frame(maxWidth: 130)
        .background(chosen ? Color.orange.opacity(0.24) : Color.white, in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(chosen ? Color.orange : Color.tealGame.opacity(0.4)))
        .contentShape(Rectangle())
        let movement = DragGesture(minimumDistance: 8, coordinateSpace: .named(area))
            .updating($dragging) { event, drag, _ in
                if drag == nil { reader.lift(sign.label) }
                drag = (sign, event.location)
            }
            .onEnded { event in
                if let i = frames.first(where: { $0.value.contains(event.location) })?.key { reader.drop { place(sign, on: i) } }
            }
        return Button { select(sign) } label: { label }
            .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { reader.preview(sign.label) }))
            .accessibilityLabel(sign.label.text)
    }

    private func select(_ sign: Niqqud) {
        reader.read(sign.label)
        chosen = sign
        wrong = nil
    }

    private func place(_ sign: Niqqud, on index: Int) {
        guard !s.solved, let expected = board.holes[index], !filled.contains(index) else { return }
        chosen = nil
        guard sign == expected else {
            wrong = index
            s.answer(false)
            return
        }
        wrong = nil
        filled.insert(index)
        if filled.count == board.holes.count { s.answer(true) }
    }
}
