import SwiftUI

struct ServiceMapGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [MapRound]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                ServiceMapBoard(s: s, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .onAppear {
            guard rounds.isEmpty, let map = ServiceMap.map(for: s.lesson) else { return }
            let parts = DealHistory.pickSubjects(key: s.id, from: map.districts, count: ServiceMap.partCount(s.level), id: \.puzzle)
            rounds = DealHistory.dealRounds(key: "\(s.id):\(s.level.rawValue)", signature: \.signature) { map.deal(s.level, parts: parts) }
        }
    }
}

private let palette = ["A9D8B8", "F3A6C0", "B0B9D9", "F5A676", "E6C79A", "CDB6EA", "FFD97A", "9CC9EC", "BFDC7A", "F7B7A3", "7FD0CA", "D9A9D0"]
    .map { Color(hex: $0) }
private let outlineInk = Color(hex: "3F5663")
private let land = Color(hex: "E8E0CB")
private let amber = Color(hex: "E79D13")

private struct ServiceMapBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MapRound
    let total: Int
    @State private var picked: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var held: (card: Int, point: CGPoint)?
    @State private var map = CGRect.zero

    private var hinted: Int? { s.hint && !s.solved ? picked ?? round.hand.first : nil }

    var body: some View {
        GeometryReader { area in
            let wide = area.size.width > area.size.height
            let layout = wide ? AnyLayout(HStackLayout(spacing: 16)) : AnyLayout(VStackLayout(spacing: 8))
            layout {
                drawing.frame(maxWidth: .infinity, maxHeight: .infinity)
                if !s.solved {
                    hand(columns: wide ? 2 : 4, height: wide ? min(150, area.size.height / 2 - 6) : min(96, area.size.height * 0.2))
                        .frame(maxWidth: wide ? min(340, area.size.width * 0.4) : 560)
                }
            }
            .frame(width: area.size.width, height: area.size.height)
            .overlay { if let held { ghost(held.card, at: held.point) } }
            .coordinateSpace(name: "map")
        }
        .environment(\.layoutDirection, .leftToRight)
        .frame(maxWidth: 1000)
        .onAppear {
            let source = round.isPuzzle ? "גררו כל חלק למקומו במפה, או געו בחלק ואז במקום"
                : round.cards.contains { $0.shape != nil } ? "גררו כל מדינה ליבשת שלה, או געו במדינה ואז ביבשת" : "גררו כל שם לאזור שלו, או געו בשם ואז באזור"
            s.begin(total: total, question: round.question, source: source, hint: true, hintDuration: 4, foundation: round.isPuzzle && !round.board.stations.isEmpty)
            s.onNumber = { i in if round.slots.indices.contains(i), let card = round.slots[i] { pick(card) } }
        }
    }

    // MARK: - The map

    private var drawing: some View {
        let shape = RoundedRectangle(cornerRadius: 22)
        return Canvas { context, size in draw(&context, size) }
            .background(LinearGradient(colors: round.board.inland ? [Color(hex: "DDE8D6"), Color(hex: "CADBC3")] : [Color(hex: "D9F0F8"), Color(hex: "B9DFEE")], startPoint: .top, endPoint: .bottom))
            .clipShape(shape).overlay(shape.strokeBorder(Color(hex: "91BBC1"), lineWidth: 3))
            .contentShape(shape)
            .modifier(AnswerSurface(preview: { hear(region($0)) }, answer: { point in
                if let picked, !s.solved { drop(picked, at: boardPoint(point)) } else { hear(region(point)) }
            }))
            .accessibilityElement(children: .contain)
            .accessibilityChildren {
                ForEach(round.board.pieces.indices, id: \.self) { i in
                    Button(round.shows(i) ? round.board.pieces[i].name : "מקום \(i + 1)") {
                        if let picked, !s.solved {
                            if !round.isPuzzle || !round.shows(i) { place(picked, on: i) }
                        } else { hear(i) }
                    }
                }
            }
            .accessibilityIdentifier("service-map")
            .aspectRatio(round.board.width / round.board.height, contentMode: .fit)
            .background(GeometryReader { area in
                let frame = area.frame(in: .named("map"))
                Color.clear.onAppear { map = frame }.onChange(of: frame) { _, new in map = new }
            })
    }

    /// `point` is measured from the corner of the map.
    private func boardPoint(_ point: CGPoint) -> CGPoint? {
        guard map.width > 0, CGRect(origin: .zero, size: map.size).contains(point) else { return nil }
        return CGPoint(x: point.x * round.board.width / map.width, y: point.y * round.board.height / map.height)
    }

    private func region(_ point: CGPoint) -> Int? { boardPoint(point).flatMap(round.board.region) }

    private func draw(_ context: inout GraphicsContext, _ size: CGSize) {
        let unit = size.width / round.board.width
        layer(&context, unit: unit, origin: .zero, zoom: 1)
        guard let lens = round.board.lens else { return }
        let window = Path(roundedRect: lens.frame, cornerRadius: 16).applying(CGAffineTransform(scaleX: unit, y: unit))
        let from = lens.source(lens.frame.origin)
        let source = CGRect(x: from.x * unit, y: from.y * unit, width: lens.w / lens.zoom * unit, height: lens.h / lens.zoom * unit)
        let frame = Color(hex: "35707F")
        context.stroke(Path(roundedRect: source, cornerRadius: 5 * unit), with: .color(frame), lineWidth: 2 * unit)
        context.drawLayer { inner in
            inner.clip(to: window)
            inner.fill(window, with: .color(Color(hex: "C5E5F2")))
            layer(&inner, unit: unit * lens.zoom, origin: CGPoint(x: lens.dx * unit, y: lens.dy * unit), zoom: lens.zoom)
        }
        context.stroke(window, with: .color(frame), lineWidth: 2 * unit)
    }

    /// Draws the map once at its own size and once through the lens. Lines and names don't grow with it.
    private func layer(_ context: inout GraphicsContext, unit: CGFloat, origin: CGPoint, zoom: CGFloat) {
        let place = CGAffineTransform(translationX: origin.x, y: origin.y).scaledBy(x: unit, y: unit)
        // A map of one district has room for large names.
        let world = round.board.world
        let big: CGFloat = round.board.lens == nil && !(world && !round.board.stations.isEmpty) ? 1.45 : 1
        func written(_ name: String, _ point: CGPoint) -> Bool { (round.board.lens?.fits(name, at: point) ?? false) == (zoom > 1) }
        let line = (world ? 0.7 : 1.2) * unit / zoom * (zoom > 1 ? 1.4 : 1)
        let pieces = round.board.pieces, whole = FillStyle(eoFill: true)
        if let sea = round.board.sea { context.fill(Path(ServiceMap.path(sea)).applying(place), with: .color(Color(hex: "C5E5F2"))) }
        if let rest = round.board.land { context.fill(Path(ServiceMap.path(rest)).applying(place), with: .color(land), style: whole) }
        for (i, piece) in pieces.enumerated() {
            let shown = round.shows(i), path = Path(piece.path).applying(place)
            context.fill(path, with: .color(shown ? palette[i % palette.count] : round.outlined ? Color(hex: "F7F2E4") : land), style: whole)
            let dash = shown || !round.outlined ? [] : [3 * line, 3 * line]
            context.stroke(path, with: .color(shown || round.outlined ? outlineInk : land),
                           style: StrokeStyle(lineWidth: line, lineJoin: .round, dash: dash))
        }
        // The hidden places must not cover the border of a piece beside them.
        if !round.outlined {
            for (i, piece) in pieces.enumerated() where round.shows(i) {
                context.stroke(Path(piece.path).applying(place), with: .color(outlineInk), style: StrokeStyle(lineWidth: line, lineJoin: .round))
            }
        }
        if let hinted {
            let path = Path(pieces[round.cards[hinted].region].path).applying(place)
            context.fill(path, with: .color(Color(hex: "FFD34D").opacity(0.4)))
            context.stroke(path, with: .color(amber), style: StrokeStyle(lineWidth: 3 * line, lineJoin: .round))
        }
        for (i, piece) in pieces.enumerated() where round.shows(i) && written(piece.name, piece.center) {
            let width = piece.path.boundingBox.width
            // The sea and the plain land leave room for the name of a small country, and every word gets a line.
            let lines = world ? piece.name.components(separatedBy: " ") : [piece.name]
            let fit = width * 1.5 / CGFloat(lines.map(\.count).max() ?? 1)
            let height = min(11 * big / zoom, world ? max(7.5, fit) : fit) * unit * (zoom > 1 ? 1.15 : 1)
            let center = piece.center.applying(place)
            for (k, word) in lines.enumerated() {
                let y = center.y + (CGFloat(k) - CGFloat(lines.count - 1) / 2) * height
                write(word, &context, at: CGPoint(x: center.x, y: y), height: height, ink: "1F3340", opacity: round.isPuzzle ? 1 : 0.62)
            }
        }
        let pinned = unit / zoom * (zoom > 1 ? 1.25 : world ? 0.85 : big)
        for (i, card) in round.cards.enumerated() {
            let done = round.placed.contains(i)
            guard let spot = card.at, done || round.dots else { continue }
            let at = spot.applying(place)
            let pin = MapPin.shape.applying(CGAffineTransform(translationX: at.x, y: at.y).scaledBy(x: pinned, y: pinned))
            context.fill(pin, with: .color(done ? Color(hex: "C4372F") : .white))
            context.stroke(pin, with: .color(Color(hex: "5B2320")), lineWidth: 0.8 * pinned)
            guard written(card.name, spot) else { continue }
            write(card.name, &context, at: CGPoint(x: at.x, y: at.y + 6.5 * pinned), height: (world ? 7.6 : 7) * pinned, ink: "6D1712")
        }
    }

    private func write(_ name: String, _ context: inout GraphicsContext, at point: CGPoint, height: CGFloat, ink: String, opacity: Double = 1) {
        let font = Font.perek(fixed: height, .bold), edge = height * 0.09
        var text = context
        text.opacity = opacity
        for (x, y) in [(-1, 0), (1, 0), (0, -1), (0, 1), (-0.7, -0.7), (0.7, 0.7), (-0.7, 0.7), (0.7, -0.7)] as [(CGFloat, CGFloat)] {
            text.draw(Text(name).font(font).foregroundStyle(.white), at: CGPoint(x: point.x + x * edge, y: point.y + y * edge))
        }
        text.draw(Text(name).font(font).foregroundStyle(Color(hex: ink)), at: point)
    }

    // MARK: - The cards

    private func hand(columns: Int, height: CGFloat) -> some View {
        let slots = round.slots
        return VStack(spacing: 8) {
            ForEach(Array(stride(from: 0, to: slots.count, by: columns)), id: \.self) { start in
                HStack(spacing: 8) {
                    // The first card is on the right.
                    ForEach((start..<start + columns).reversed(), id: \.self) { slot in
                        if let i = slots[slot] { card(i).id(i).frame(height: height) } else { Color.clear.frame(height: height) }
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func picture(_ i: Int) -> some View {
        let region = round.cards[i].region
        if let rings = round.cards[i].shape {
            CountryShape(rings: rings).aspectRatio(1, contentMode: .fit)
        } else if round.isPuzzle {
            let shape = PieceShape(piece: round.board.pieces[region])
            shape.fill(palette[region % palette.count], style: FillStyle(eoFill: true))
                .overlay(shape.stroke(outlineInk, style: StrokeStyle(lineWidth: 1.5, lineJoin: .round)))
        } else { MapPin() }
    }

    private func card(_ i: Int) -> some View {
        let lit = picked == i || hinted == i
        let shape = RoundedRectangle(cornerRadius: 16)
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("map")).onChanged { move in
            if held?.card != i {
                missed = nil
                s.reader.lift(round.cards[i].name)
                s.pairs.lift()
            }
            held = (i, move.location)
        }.onEnded { move in
            held = nil
            s.reader.drop { drop(i, at: boardPoint(CGPoint(x: move.location.x - map.minX, y: move.location.y - map.minY))) }
        }
        let label = VStack(spacing: 2) {
            picture(i)
                .frame(maxWidth: .infinity, maxHeight: .infinity).opacity(held?.card == i ? 0 : 1)
            Text(round.cards[i].name).font(.perek(16, .bold)).foregroundStyle(Color.ink)
                .lineLimit(2).minimumScaleFactor(0.6).multilineTextAlignment(.center).frame(height: 32)
        }
        .padding(5).frame(maxWidth: .infinity, maxHeight: .infinity).background(.white, in: shape)
        .overlay(shape.strokeBorder(lit ? amber : Color(hex: "DFD5BF"), lineWidth: lit ? 4 : 2))
        return Button { pick(i) } label: { label }
            .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(round.cards[i].name) }))
            .teaches("map", !s.solved && i == round.hand.first) { size in
                let middle = CGPoint(x: size.width / 2, y: size.height * 0.4)
                return [middle, CGPoint(x: middle.x, y: middle.y - 150)]
            }
            .modifier(Shake(amount: missed == i ? shake : 0))
            .accessibilityLabel(round.cards[i].name).accessibilityAddTraits(picked == i ? .isSelected : [])
            .accessibilityIdentifier("map-card-\(i)")
    }

    /// A dragged piece has the size of the map, or of the lens, under the finger, which holds its middle.
    @ViewBuilder
    private func ghost(_ card: Int, at point: CGPoint) -> some View {
        let over = boardPoint(CGPoint(x: point.x - map.minX, y: point.y - map.minY))
        let unit = map.width / round.board.width * (over.map(round.board.zoom) ?? 1)
        Canvas { context, _ in
            if let rings = round.cards[card].shape {
                CountryShape.draw(rings, &context, in: CGRect(x: point.x - 36, y: point.y - 36, width: 72, height: 72))
            } else if round.isPuzzle {
                let region = round.cards[card].region, piece = round.board.pieces[region]
                let place = CGAffineTransform(translationX: point.x, y: point.y).scaledBy(x: unit, y: unit)
                    .translatedBy(x: -piece.center.x, y: -piece.center.y)
                let path = Path(piece.path).applying(place)
                context.fill(path.offsetBy(dx: 3, dy: 6), with: .color(.black.opacity(0.25)))
                context.fill(path, with: .color(palette[region % palette.count]), style: FillStyle(eoFill: true))
                context.stroke(path, with: .color(outlineInk), style: StrokeStyle(lineWidth: 2, lineJoin: .round))
            } else {
                let pin = MapPin.shape.applying(CGAffineTransform(translationX: point.x, y: point.y).scaledBy(x: 2.8, y: 2.8))
                context.fill(pin, with: .color(Color(hex: "C4372F")))
                context.stroke(pin, with: .color(Color(hex: "5B2320")), lineWidth: 2)
            }
        }
        .allowsHitTesting(false).accessibilityHidden(true)
    }

    // MARK: - Play

    /// The names of the empty places stay a riddle.
    private func hear(_ region: Int?) {
        if let region, round.shows(region) { s.reader.preview(round.board.pieces[region].name) }
    }

    private func pick(_ card: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        missed = nil
        picked = picked == card ? nil : card
        s.reader.preview(round.cards[card].name)
    }

    private func drop(_ card: Int, at point: CGPoint?) {
        if let point, let region = round.landing(card, at: point) { place(card, on: region) }
    }

    private func place(_ card: Int, on region: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        switch round.put(card, on: region) {
        case .ignore: return
        case .retry:
            picked = card
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.6)) { shake = 0 }
            s.answer(false)
        case .placed:
            picked = nil
            s.reader.preview(round.cards[card].name)
        case .solved:
            picked = nil
            s.answer(true, completionName: round.cards[card].name)
        }
    }
}

private struct PieceShape: Shape {
    let piece: ServiceMap.Piece

    func path(in rect: CGRect) -> Path {
        let box = piece.path.boundingBox, unit = min(rect.width / box.width, rect.height / box.height) * 0.92
        return Path(piece.path).applying(CGAffineTransform(translationX: rect.midX, y: rect.midY).scaledBy(x: unit, y: unit)
            .translatedBy(x: -box.midX, y: -box.midY))
    }
}

/// The shape of a country, from a square of 100 units.
private struct CountryShape: View {
    let rings: [[CGFloat]]

    static func draw(_ rings: [[CGFloat]], _ context: inout GraphicsContext, in box: CGRect) {
        let path = Path(ServiceMap.path(rings)).applying(CGAffineTransform(translationX: box.minX, y: box.minY)
            .scaledBy(x: box.width / 100, y: box.width / 100))
        context.fill(path, with: .color(Color(hex: "8FC58A")), style: FillStyle(eoFill: true))
        context.stroke(path, with: .color(outlineInk), style: StrokeStyle(lineWidth: 1, lineJoin: .round))
    }

    var body: some View {
        Canvas { context, size in Self.draw(rings, &context, in: CGRect(origin: .zero, size: size)) }
    }
}

private struct MapPin: View {
    /// The point of the pin is at zero.
    static let shape: Path = {
        var path = Path()
        path.move(to: .zero)
        path.addLine(to: CGPoint(x: -4, y: -6))
        path.addArc(center: CGPoint(x: 0, y: -8.27), radius: 4.6, startAngle: .degrees(150.5), endAngle: .degrees(389.5), clockwise: false)
        path.closeSubpath()
        return path
    }()

    var body: some View {
        Canvas { context, size in
            let unit = size.height / 17
            let pin = Self.shape.applying(CGAffineTransform(translationX: size.width / 2, y: size.height * 0.95).scaledBy(x: unit, y: unit))
            context.fill(pin, with: .color(Color(hex: "C4372F")))
            context.stroke(pin, with: .color(Color(hex: "5B2320")), lineWidth: 0.8 * unit)
        }
    }
}
