import SwiftUI

struct ContinentsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [ContinentRound]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                ContinentBoard(s: s, deal: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .task {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "CONTINENTS:\(s.level.rawValue)",
                                               signature: { $0[0].deck.prefix(3).map(\.name).joined(separator: ",") }) {
                    ContinentRound.deal(s.level)
                }
            }
        }
    }
}

/// Physical coordinates in a left-to-right drawing space. Slot zero is on the right.
struct ContinentLayout {
    let cards, targets: [CGRect]
    let progressY: CGFloat

    init(_ size: CGSize, count: Int) {
        let columns = size.width >= CGFloat(count) * 105 || size.height < 236 ? count :
            count == 4 ? 2 : 3
        let rows = count / columns
        let free = max(1, size.height - 32)
        let targetsHeight = min(CGFloat(rows) * 106, max(CGFloat(rows) * 52, free * 0.46), free * 0.62)
        let cardHeight = min(free - targetsHeight, size.width * 0.22 + 78)
        let top = (free - targetsHeight - cardHeight) / 2
        progressY = top + cardHeight + 16
        let cardWidth = size.width / 3
        let targetWidth = size.width / CGFloat(columns)
        let targetHeight = targetsHeight / CGFloat(rows)
        cards = (0..<3).map { i in
            CGRect(x: CGFloat(2 - i) * cardWidth, y: top, width: cardWidth, height: cardHeight)
                .insetBy(dx: 3, dy: 3)
        }
        targets = (0..<count).map { i in
            let x = CGFloat(columns - 1 - i % columns) * targetWidth
            let y = top + cardHeight + 32 + CGFloat(i / columns) * targetHeight
            return CGRect(x: x, y: y, width: targetWidth, height: targetHeight).insetBy(dx: 3, dy: 3)
        }
    }

    func hit(_ point: CGPoint) -> Int? { targets.firstIndex { $0.contains(point) } }
}

private struct ContinentBoard: View {
    @ObservedObject var s: GameSession
    let total: Int
    @State private var round: ContinentRound
    @State private var guide: Int?
    @State private var feedback: Int?
    @State private var correct = false
    @State private var attempt = 0
    @GestureState private var dragging: CGPoint? = nil

    init(s: GameSession, deal: ContinentRound, total: Int) {
        self.s = s
        self.total = total
        _round = State(initialValue: deal)
    }

    var body: some View {
        GeometryReader { geo in
            let layout = ContinentLayout(geo.size, count: round.regions.count)
            ZStack(alignment: .topLeading) {
                progress.position(x: geo.size.width / 2, y: layout.progressY)
                ForEach(round.regions.indices, id: \.self) { i in
                    target(i, layout)
                }
                ForEach(round.slots.indices, id: \.self) { slot in
                    if let card = round.slots[slot] {
                        country(card, slot, layout).id(card.name)
                    }
                }
                if let point = dragging, let slot = round.selection, let card = round.slots[slot] {
                    let box = layout.cards[slot]
                    cardFace(card, slot, box, selected: true)
                        .scaleEffect(0.78)
                        .position(x: point.x, y: point.y - box.height * 0.41)
                        .allowsHitTesting(false).accessibilityHidden(true)
                }
            }
            .frame(width: geo.size.width, height: geo.size.height, alignment: .topLeading)
            .coordinateSpace(name: "continents")
            .environment(\.layoutDirection, .leftToRight)
            .disabled(s.solved)
        }
        .onAppear {
            s.begin(total: total, question: ContinentRound.question,
                    source: "אפשר גם ללחוץ על מדינה ואז על יבשת", hint: true)
            s.onNumber = { select($0, toggle: true) }
            s.onLetter = { drop($0) }
        }
        .onChange(of: s.hint) { _, visible in
            if visible {
                feedback = nil
                guide = round.hint()
            } else { guide = nil }
        }
        .task(id: attempt) {
            guard feedback != nil else { return }
            do { try await Task.sleep(for: .milliseconds(820)) } catch { return }
            feedback = nil
        }
    }

    private var progress: some View {
        HStack(spacing: 8) {
            Text("\(round.completed) מתוך \(round.deck.count)")
                .font(.perek(.subheadline, .bold)).foregroundStyle(Color.tealGame)
            ProgressView(value: Double(round.completed), total: Double(round.deck.count))
                .frame(width: 108).tint(.tealGame)
        }
        .environment(\.layoutDirection, .rightToLeft)
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier("continents-progress")
    }

    private func select(_ slot: Int, toggle: Bool = false) {
        guard !s.solved, let card = round.select(slot, toggle: toggle) else { return }
        s.dismissHint()
        feedback = nil
        s.say(card.name)
    }

    private func drop(_ index: Int) {
        guard !s.solved, round.regions.indices.contains(index) else { return }
        let name = round.regions[index]
        guard let right = round.pair(with: index) else {
            s.say(name)
            return
        }
        s.dismissHint()
        correct = right
        feedback = index
        attempt += 1
        if !right { s.answer(false) }
        else if round.finished { s.answer(true) }
        else { s.say(name) }
    }

    private func cardFace(_ card: CountryCard, _ slot: Int, _ box: CGRect, selected: Bool) -> some View {
        let shape = RoundedRectangle(cornerRadius: 16)
        let ink = selected ? Color(hex: "AA5E10") : Color(hex: "8CBAB4")
        let nameHeight = min(48, box.height * 0.39)
        return VStack(spacing: 3) {
            Art(card.map)
                .environment(\.layoutDirection, .leftToRight)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color(hex: "DAF1F1"), in: RoundedRectangle(cornerRadius: 10))
                .clipShape(RoundedRectangle(cornerRadius: 10))
            HStack(spacing: 2) {
                Text(String(slot + 1)).font(.perek(.caption, .bold))
                    .frame(width: 17, height: 17).background(Color.paper, in: Circle())
                LineReading(reader: s.reader, text: card.name, size: 21, lines: 2)
                    .frame(maxWidth: .infinity)
            }
            .frame(height: nameHeight)
        }
        .padding(5)
        .frame(width: box.width, height: box.height)
        .background(selected ? Color(hex: "FFE8AF") : .white, in: shape)
        .overlay(shape.stroke(ink, lineWidth: selected ? 3 : 1))
        .contentShape(shape)
        .environment(\.layoutDirection, .rightToLeft)
    }

    private func country(_ card: CountryCard, _ slot: Int, _ layout: ContinentLayout) -> some View {
        let box = layout.cards[slot]
        let selected = round.selection == slot
        let movement = DragGesture(minimumDistance: 8, coordinateSpace: .named("continents"))
            .updating($dragging) { value, state, _ in state = value.location }
            .onChanged { _ in
                if round.selection != slot { select(slot) }
            }
            .onEnded { value in
                guard round.slots[slot] == card, let destination = layout.hit(value.location) else { return }
                if round.selection != slot { select(slot) }
                drop(destination)
            }
        return Button { select(slot, toggle: true) } label: {
            cardFace(card, slot, box, selected: selected)
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(card.name) }))
        .accessibilityLabel(card.name)
        .accessibilityAddTraits(selected ? .isSelected : [])
        .accessibilityIdentifier("continents-card-\(slot)")
        .opacity(selected && dragging != nil ? 0.55 : 1)
        .position(x: box.midX, y: box.midY)
    }

    private func target(_ index: Int, _ layout: ContinentLayout) -> some View {
        let box = layout.targets[index]
        let name = round.regions[index]
        let here = round.placed.filter { $0.region == name }
        let lit = guide == index || dragging.flatMap { layout.hit($0) } == index
        let success = feedback == index && correct
        let miss = feedback == index && !correct
        let fill = lit ? Color(hex: "FFE8AF") : miss ? Color(hex: "FFD7CD") :
            success ? Color(hex: "B7ECCA") : Color(hex: "E0F1EB")
        let edge = lit ? Color(hex: "AA5E10") : miss ? Color(hex: "B52F1E") : .tealGame
        let shape = RoundedRectangle(cornerRadius: 16)
        return Button { drop(index) } label: {
            VStack(spacing: 1) {
                HStack(spacing: 3) {
                    Text(success ? "✓" : miss ? "×" : String(Array("אבגדהו")[index]))
                        .font(.perek(.caption, .bold)).foregroundStyle(edge)
                        .frame(width: 18, height: 18).background(.white, in: Circle())
                    LineReading(reader: s.reader, text: name, size: 21, lines: 2)
                        .frame(maxWidth: .infinity)
                }
                Text(here.last.map { "\(here.count) · \($0.name)" } ?? " ")
                    .font(.perek(.subheadline, .bold)).lineLimit(1).minimumScaleFactor(0.6)
                    .frame(height: min(20, box.height * 0.28))
                    .foregroundStyle(Color.tealGame)
            }
            .padding(4)
            .frame(width: box.width, height: box.height)
            .background(fill, in: shape)
            .overlay(shape.stroke(edge, lineWidth: lit || miss || success ? 3 : 1))
            .contentShape(shape)
            .environment(\.layoutDirection, .rightToLeft)
        }
        .buttonStyle(AnswerStyle { s.reader.preview(name) })
        .accessibilityLabel(name)
        .accessibilityValue(guide == index ? "היבשת המתאימה" : here.last.map { "\(here.count) · \($0.name)" } ?? "")
        .accessibilityIdentifier("continents-target-\(index)")
        .position(x: box.midX, y: box.midY)
    }
}
