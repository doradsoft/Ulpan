import SwiftUI

/// Each position has a fixed set of choices for the whole visit, including return trips.
struct SanctityVisit {
    enum Mode { case tour, map }
    let mode: Mode
    let stations: [Int]
    let options: [[Int]]
    private(set) var position: Int
    private(set) var solved = Set<Int>()
    private(set) var wrong: Int?

    init(_ mode: Mode, level: Level) {
        self.mode = mode
        let places = SacredLessons.shared.mount
        let count: Int
        if mode == .tour {
            stations = Array(places.indices)
            position = places.firstIndex { $0.id == "mount" }!
            count = level.rawValue * 2
        } else {
            let sample = [Int.random(in: 0...2), Int.random(in: 3...6), Int.random(in: 7...9)]
            let rest = places.indices.filter { !sample.contains($0) }.shuffled()
            stations = (sample + rest.prefix(level.rawValue)).shuffled()
            position = 0
            count = 4
        }
        options = stations.map { target in
            let others = places.indices.filter { $0 != target }.shuffled()
            let nearby = others.filter { abs($0 - target) <= 3 }
            let further = others.filter { abs($0 - target) > 3 }
            return ([target] + (nearby + further).prefix(count - 1)).shuffled()
        }
    }

    var target: Int { stations[position] }
    var currentSolved: Bool { solved.contains(target) }
    var complete: Bool { solved.count == stations.count }
    var next: Int? {
        guard currentSolved else { return nil }
        return (1..<stations.count).map { (position + $0) % stations.count }.first { !solved.contains(stations[$0]) }
    }

    mutating func jump(to index: Int) {
        guard stations.indices.contains(index) else { return }
        wrong = nil
        position = index
    }

    mutating func select(_ answer: Int) -> Bool? {
        guard !currentSolved, options[position].contains(answer) else { return nil }
        guard answer == target else { wrong = answer; return false }
        wrong = nil
        solved.insert(answer)
        return true
    }
}

struct SanctityVisitBoard: View {
    @ObservedObject var s: GameSession
    @State private var visit: SanctityVisit?
    @State private var picture = CGRect.zero
    @GestureState private var drag: TrayDrag<Int>? = nil
    private let lessons = SacredLessons.shared

    var body: some View {
        ZStack {
            if let visit {
                VStack(spacing: 5) {
                    if visit.mode == .tour { strip(visit) }
                    GeometryReader { g in
                        let wide = g.size.width > 520 && g.size.width > g.size.height * 1.2
                        let layout = wide ? AnyLayout(HStackLayout(spacing: 12)) : AnyLayout(VStackLayout(spacing: 6))
                        layout {
                            MountViewer(station: lessons.mount[visit.target], planOnly: visit.mode == .map,
                                        expanded: $s.showingDetail)
                                .id(visit.target)
                                .overlay {
                                    if let drag, picture.contains(drag.point) {
                                        RoundedRectangle(cornerRadius: 16).stroke(Color.orange, lineWidth: 4)
                                    }
                                }
                                .background(GeometryReader { image in
                                    Color.clear.onChange(of: image.frame(in: .named("mount")), initial: true) { _, rect in
                                        picture = rect
                                    }
                                })
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                            controls(visit, compact: g.size.height < 330)
                                .frame(width: wide ? g.size.width * 0.41 : nil)
                        }
                    }
                }
            }
        }
        .coordinateSpace(name: "mount")
        .overlay(alignment: .topLeading) {
            if let drag {
                Text(lessons.degrees[drag.id]).font(.perek(.headline))
                    .padding(9).background(Color.paper, in: Capsule()).shadow(radius: 3)
                    .position(drag.point).allowsHitTesting(false)
            }
        }
        .onAppear {
            if visit == nil {
                begin(DealHistory.dealFresh(key: "SANCTITY:\(s.stage):\(s.level.rawValue)", signature: {
                    "\($0.options[$0.position])"
                }) { SanctityVisit(s.stage == 0 ? .tour : .map, level: s.level) })
            }
            s.onNumber = { slot in
                guard let v = visit, v.options[v.position].indices.contains(slot) else { return }
                choose(v.options[v.position][slot])
            }
            s.onEnter = { if let next = visit?.next { jump(next) } }
        }
    }

    private func strip(_ v: SanctityVisit) -> some View {
        HStack(spacing: 3) {
            ForEach(v.stations.indices, id: \.self) { i in
                let done = v.solved.contains(v.stations[i])
                let current = i == v.position
                Button { jump(i) } label: {
                    Text("\(i + 1)").font(.perek(.subheadline, .bold))
                        .foregroundStyle(done ? Color.white : .ink)
                        .frame(maxWidth: .infinity).frame(height: 32)
                        .background(done ? Color.tealGame : current ? Color(hex: "FFD77C") : .white, in: Capsule())
                        .overlay(Capsule().stroke(current ? Color.ink : Color.tealGame.opacity(0.5), lineWidth: current ? 2 : 1))
                        .overlay(alignment: .topTrailing) {
                            if done {
                                Image(systemName: "checkmark.circle.fill").font(.caption)
                                    .foregroundStyle(Color.tealGame, Color.white)
                                    .accessibilityHidden(true)
                                    .allowsHitTesting(false)
                            }
                        }
                }
                .buttonStyle(.plain)
                .accessibilityLabel("תחנה \(i + 1)")
                .accessibilityValue(done ? lessons.degrees[v.stations[i]] : "טרם זוהתה")
                .accessibilityIdentifier("mount-stop-\(i)")
                .accessibilityAddTraits(current ? .isSelected : [])
                .accessibilityRemoveTraits(current ? [] : .isSelected)
            }
        }.frame(maxWidth: 540)
    }

    private func controls(_ v: SanctityVisit, compact: Bool) -> some View {
        VStack(spacing: compact ? 4 : 8) {
            if v.mode == .tour {
                Text(lessons.mount[v.target].clue)
                    .font(.perek(compact ? .subheadline : .body, .semibold))
                    .lineLimit(2).minimumScaleFactor(0.7)
                    .multilineTextAlignment(.center)
            } else {
                HStack {
                    Text("תחנה \(v.position + 1) מתוך \(v.stations.count)")
                    if s.level == .little || s.hint || v.currentSolved {
                        Text("דרגה \(v.target + 1) מתוך 10").accessibilityIdentifier("mount-rank")
                    }
                }.font(.perek(.subheadline, .bold)).foregroundStyle(Color.tealGame)
            }
            if v.currentSolved {
                Tile("✓  " + lessons.degrees[v.target], selected: true) { s.say(lessons.degrees[v.target]) }
                    .accessibilityIdentifier("mount-identified")
                if let next = v.next {
                    Tile("לתחנה הבאה") { jump(next) }.accessibilityIdentifier("mount-next")
                }
            } else {
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: compact ? 4 : 7) {
                    ForEach(v.options[v.position].indices, id: \.self) { slot in
                        choice(v, slot: slot, compact: compact)
                    }
                }
            }
        }.frame(maxWidth: 670)
    }

    private func choice(_ v: SanctityVisit, slot: Int, compact: Bool) -> some View {
        let degree = v.options[v.position][slot]
        let name = lessons.degrees[degree]
        let hint = s.hint && degree == v.target
        let miss = v.wrong == degree
        let movement = DragGesture(minimumDistance: 8, coordinateSpace: .named("mount"))
            .updating($drag) { value, drag, _ in drag = (degree, value.location) }
            .onEnded { value in if picture.contains(value.location) { choose(degree) } }
        return Button { choose(degree) } label: {
            HStack(spacing: 4) {
                Text("\(slot + 1)").font(.perek(.caption, .bold)).foregroundStyle(Color.tealGame)
                LineReading(reader: s.reader, text: name, size: compact ? 16 : 19, lines: 2)
                    .frame(maxWidth: .infinity)
            }
            .padding(.horizontal, 6).frame(height: compact ? 34 : 46)
            .background(hint ? Color(hex: "FFE5AC") : miss ? Color(hex: "FFD7CD") : .white,
                        in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(miss ? Color.red : .tealGame))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(name) }))
        .accessibilityLabel(name)
        .accessibilityValue(hint ? "רמז" : miss ? "נסו שוב" : "")
        .accessibilityIdentifier("mount-answer-\(degree)")
    }

    private func begin(_ v: SanctityVisit, after name: String? = nil) {
        visit = v
        let place = lessons.mount[v.target]
        let question = v.mode == .tour ? "איזו דרגת קדושה רואים בתמונה?" : "איזו דרגת קדושה מסומנת במפה?"
        let progress = v.mode == .tour ? "זיהיתם \(v.solved.count) מתוך \(v.stations.count) · " : ""
        let source = "\(progress)\(place.source)\nכלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב"
        s.begin(total: 3, question: question, source: source, hint: !v.currentSolved, foundation: v.mode == .tour) {
            if v.currentSolved { s.say(lessons.degrees[v.target]) }
            else if let name { s.say([name, question]) }
            else { s.repeatPrompt() }
        }
    }

    private func jump(_ index: Int) {
        guard var v = visit, !s.solved, !s.showingDetail, v.position != index else { return }
        v.jump(to: index)
        begin(v)
    }

    private func choose(_ answer: Int) {
        guard !s.solved, !s.showingDetail, var v = visit, let right = v.select(answer) else { return }
        visit = v
        if !right {
            s.answer(false, completionName: nil, missName: lessons.degrees[answer])
        } else if v.complete {
            s.answer(true, completionName: lessons.degrees[answer])
        } else if v.mode == .map, let next = v.next {
            v.jump(to: next)
            begin(v, after: lessons.degrees[answer])
        } else {
            begin(v)
        }
    }
}
