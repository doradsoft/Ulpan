import SwiftUI

struct GateRoute {
    let temple: Bool
    let order: [Int]
    let clockwise: Bool
    var choices: [[Int]] = []
    var solved = Set<Int>()
    var walked = Set<Int>()
    var step = 0

    init(temple: Bool, level: Level) {
        self.temple = temple
        let clockwise = Bool.random()
        self.clockwise = clockwise
        if temple {
            order = VisualLibrary.shared.temple.indices.shuffled()
        } else {
            let n = VisualLibrary.shared.tour.count
            let start = Int.random(in: 0..<n)
            order = (0..<n).map { (start + (clockwise ? $0 : -$0) + n) % n }
        }
        deal(level)
    }

    mutating func deal(_ level: Level) {
        let n = level.rawValue * 2
        let arches = VisualLibrary.shared.temple
        choices = order.map { answer in
            let others = order.filter { $0 != answer }
            let distractors: [Int]
            if temple && level == .teen {
                let wall = arches[answer].wall
                let sameWall = others.filter { arches[$0].wall == wall }.shuffled()
                let otherWall = others.filter { arches[$0].wall != wall }.shuffled()
                distractors = Array((sameWall + otherWall).prefix(n - 1))
            } else {
                distractors = Array(others.shuffled().prefix(n - 1))
            }
            return ([answer] + distractors).shuffled()
        }
    }

    var answer: Int { order[step] }
    var complete: Bool { solved.count == order.count }
    var currentSolved: Bool { solved.contains(answer) }

    var next: Int? {
        guard currentSolved else { return step }
        return (1..<order.count).map { (step + $0) % order.count }.first { !solved.contains(order[$0]) }
    }

    mutating func select(_ id: Int) -> Bool? {
        guard !currentSolved, choices[step].contains(id) else { return nil }
        guard id == answer else { return false }
        solved.insert(id)
        return true
    }

    func label(_ id: Int) -> String {
        temple ? VisualLibrary.shared.temple[id].name : VisualLibrary.shared.tour[id].name
    }

    var source: String {
        guard temple else { return "עֹמְדוֹת הָיוּ רַגְלֵינוּ בִּשְׁעָרַיִךְ יְרוּשָׁלָ͏ִם · תהלים קכ״ב, ב׳" }
        let alias = currentSolved ? VisualLibrary.shared.temple[answer].alias : nil
        let qualifier = alias.map { " · נקרא גם \($0)" } ?? ""
        return "חכמים מונים שבעה שערים בעזרה. בסוגריים ששת הפתחים שמוסיף אבא יוסי בן חנן" + qualifier
    }

    func leg(_ position: Int) -> [CGPoint] {
        let gates = VisualLibrary.shared.tour
        let a = gates[order[position]], b = gates[order[position + 1]]
        return clockwise ? a.path + [b.path[0]] : Array((b.path + [a.path[0]]).reversed())
    }
}

// Keep only the current game in memory when the shell rebuilds for a difficulty change.
@MainActor
private enum VisitCache {
    static var current: [String: (id: UUID, route: GateRoute)] = [:]
}

struct GateVisit: View {
    @ObservedObject var s: GameSession
    @State private var route: GateRoute?
    @State private var wrong: Int?
    @State private var progress: CGFloat = 1
    @State private var aerial = true
    @State private var sheet: GateSheet?
    @State private var jumpPending = false
    @State private var dragging: Int?
    @State private var finger = CGPoint.zero
    @State private var picture = CGRect.zero
    @State private var approach: UUID?

    enum GateSheet: String, Identifiable {
        case map, mount, hint, photo
        var id: String { rawValue }
    }

    var body: some View {
        VStack(spacing: 5) {
            if let route {
                steps(route)
                GeometryReader { g in
                    let wide = g.size.width > g.size.height * 1.28
                    if wide {
                        HStack(spacing: 10) {
                            mainPicture(route)
                            VStack(spacing: 4) { secondary(route); choices(route) }
                                .frame(width: g.size.width * 0.425)
                        }
                    } else {
                        VStack(spacing: 5) {
                            mainPicture(route)
                            secondary(route).frame(height: max(58, g.size.height * 0.29))
                            choices(route)
                        }
                    }
                }
            }
        }
        .coordinateSpace(name: "visit")
        .overlay(alignment: .topLeading) {
            if let id = dragging, let route {
                Text(route.label(id)).bold().padding(9).background(Color.paper, in: Capsule())
                    .position(finger).allowsHitTesting(false)
            }
        }
        .onAppear { restore() }
        .onChange(of: s.stage) { _, stage in
            guard var next = route, next.step != stage, next.order.indices.contains(stage) else { return }
            let walking = !next.temple && !jumpPending && stage == next.step + 1 && next.currentSolved
            jumpPending = false
            if walking { next.walked.insert(next.step) }
            next.step = stage
            begin(next, walking: walking)
        }
        .onChange(of: s.hint) { _, show in
            if show {
                sheet = .hint
                s.dismissHint()
            }
        }
        .onChange(of: sheet != nil) { _, shown in s.showingDetail = shown }
        .sheet(item: $sheet, onDismiss: { s.dismissHint() }) { panel in
            if let route {
                NavigationStack {
                    sheetContent(route, panel)
                        .padding(10)
                        .background(Color.paper)
                        .toolbar { Button("סגירה") { sheet = nil } }
                }
            }
        }
        .task(id: approach) {
            guard approach != nil else { return }
            let clock = ContinuousClock()
            let start = clock.now
            while !Task.isCancelled && progress < 1 {
                do { try await Task.sleep(for: .milliseconds(16)) } catch { return }
                let elapsed = start.duration(to: clock.now).components
                progress = min(1, (CGFloat(elapsed.seconds) + CGFloat(elapsed.attoseconds) * 1e-18) / 1.65)
            }
        }
    }

    private func restore() {
        guard route == nil else { return }
        let saved = VisitCache.current[s.id]
        var model = GateRoute(temple: s.id == "TEMPLE", level: s.level)
        if let saved, saved.id == s.roundID {
            model = saved.route
            model.deal(s.level)
            s.jump(to: model.step, solved: model.currentSolved)
        } else {
            let lastGate = saved?.route.order.last
            model = DealHistory.dealFresh(key: "VISIT:\(s.id)", attempts: 16, signature: { candidate in
                candidate.order.map(String.init).joined(separator: ",")
            }) {
                var candidate = GateRoute(temple: s.id == "TEMPLE", level: s.level)
                if let saved {
                    var tries = 0
                    while tries < 16 && (candidate.order == saved.route.order ||
                        (candidate.temple && candidate.order.first == lastGate)) {
                        candidate = GateRoute(temple: candidate.temple, level: s.level)
                        tries += 1
                    }
                }
                return candidate
            }
        }
        begin(model, walking: false)
    }

    private func begin(_ model: GateRoute, walking: Bool) {
        wrong = nil
        progress = walking ? 0 : 1
        approach = walking ? UUID() : nil
        if model.currentSolved { s.jump(to: model.step, solved: true) }
        s.begin(total: model.order.count, question: model.temple ? "איזה שער מסומן?" : "איזה שער לפנינו?",
                source: model.source, hint: true)
        let options = model.choices[model.step]
        s.onNumber = { i in
            if options.indices.contains(i), sheet == nil { choose(options[i]) }
        }
        persist(model)
    }

    private func persist(_ model: GateRoute) {
        route = model
        VisitCache.current[s.id] = (s.roundID, model)
        s.progressOverride = model.complete ? model.order.count : nil
        let next = model.next
        s.nextStage = { next }
    }

    private func jump(_ gate: Int) {
        guard let route, let position = route.order.firstIndex(of: gate) else { return }
        sheet = nil
        guard route.step != position else { return }
        jumpPending = true
        s.jump(to: position, solved: route.solved.contains(gate))
    }

    private func choose(_ gate: Int) {
        guard var model = route else { return }
        guard let correct = model.select(gate) else { s.say(model.label(gate)); return }
        wrong = correct ? nil : gate
        persist(model)
        s.answer(correct)
    }

    private func steps(_ model: GateRoute) -> some View {
        HStack(spacing: 1) {
            ForEach(model.order.indices, id: \.self) { index in
                let gate = model.order[index]
                let done = model.solved.contains(gate)
                let active = index == model.step
                Button { jump(gate) } label: {
                    Text(done ? "✓" : "\(index + 1)").bold().minimumScaleFactor(0.6)
                        .foregroundStyle(done ? Color.white : .ink)
                        .frame(maxWidth: 34, maxHeight: 34)
                        .background(Circle().fill(done ? Color.tealGame : .white))
                        .overlay(Circle().stroke(active ? .orange : .tealGame, lineWidth: active ? 3 : 1))
                }.buttonStyle(.plain)
                    .accessibilityLabel("שער \(index + 1), " + (done ? "הושלם" : "טרם הושלם"))
                    .accessibilityAddTraits(active ? .isSelected : [])
            }
        }.frame(height: 34)
    }

    @ViewBuilder private func mainPicture(_ model: GateRoute) -> some View {
        if model.temple {
            VisitMap(model: model, fraction: 1, photo: false, labels: false, select: jump)
                .overlay(alignment: .topLeading) { expandButton(.map) }
        } else {
            ZStack {
                if progress < 1 { CityApproach(clockwise: model.clockwise, progress: progress) }
                Art(VisualLibrary.shared.tour[model.answer].image)
                    .opacity(min(1, max(0, Double((progress - 0.54) / 0.46))))
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color.ink.opacity(0.08), in: RoundedRectangle(cornerRadius: 14))
            .overlay(alignment: .topLeading) { expandButton(.photo) }
            .background(GeometryReader { g in
                Color.clear.onChange(of: g.frame(in: .named("visit")), initial: true) { _, frame in picture = frame }
            })
        }
    }

    @ViewBuilder private func secondary(_ model: GateRoute) -> some View {
        if model.temple {
            HStack {
                Button { sheet = .mount } label: {
                    Art("temple_mount").overlay(alignment: .bottom) {
                        Text("הר הבית כיום · מבט מדרום").font(.perek(.caption2)).lineLimit(1)
                            .minimumScaleFactor(0.6).padding(3).background(Color.paper.opacity(0.92))
                    }
                }
                let arch = VisualLibrary.shared.temple[model.answer]
                VStack {
                    Text("מידות א׳, ד׳–ה׳ · ב׳, ו׳")
                    if model.currentSolved, let alias = arch.alias { Text("נקרא גם \(alias)").bold() }
                }.font(.perek(.caption)).multilineTextAlignment(.center)
            }
        } else {
            VisitMap(model: model, fraction: progress, photo: aerial, labels: false, select: jump)
                .overlay(alignment: .topTrailing) {
                    Button { aerial.toggle() } label: {
                        Image(systemName: aerial ? "map.fill" : "camera.fill")
                            .padding(7).background(Color.paper, in: Circle())
                    }.accessibilityLabel("החלפת תצוגת המפה")
                }.overlay(alignment: .topLeading) { expandButton(.map) }
        }
    }

    private func expandButton(_ page: GateSheet) -> some View {
        Button { sheet = page } label: {
            Image(systemName: "arrow.up.left.and.arrow.down.right")
                .padding(7).background(Color.paper, in: Circle())
        }.accessibilityLabel("הגדלה")
    }

    private func choices(_ model: GateRoute) -> some View {
        let ids = model.choices[model.step]
        return LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 4) {
            ForEach(ids.indices, id: \.self) { index in
                let gate = ids[index]
                let good = model.currentSolved && gate == model.answer
                let label = model.label(gate)
                Button { choose(gate) } label: {
                    HStack(spacing: 4) {
                        Text(good ? "✓" : "\(index + 1)").font(.perek(.caption, .bold))
                        Text(label).lineLimit(1).minimumScaleFactor(0.48).bold().frame(maxWidth: .infinity)
                    }
                    .padding(.horizontal, 5).frame(minHeight: 36)
                    .background(good ? Color.mint.opacity(0.35) : wrong == gate ? .red.opacity(0.22) : .white,
                                in: RoundedRectangle(cornerRadius: 10))
                    .overlay(RoundedRectangle(cornerRadius: 10).stroke(good ? Color.tealGame : .brown.opacity(0.4)))
                }
                .buttonStyle(AnswerStyle(
                    drag: AnyGesture(DragGesture(minimumDistance: 8, coordinateSpace: .named("visit"))
                        .onChanged { value in
                            guard !model.temple, !model.currentSolved else { return }
                            dragging = gate
                            finger = value.location
                        }
                        .onEnded { value in
                            if dragging == gate && picture.contains(value.location) { choose(gate) }
                            dragging = nil
                        }),
                    preview: { s.reader.preview(label) }
                ))
            }
        }
    }

    @ViewBuilder private func sheetContent(_ model: GateRoute, _ page: GateSheet) -> some View {
        switch page {
        case .photo: Art(VisualLibrary.shared.tour[model.answer].image)
        case .mount:
            VStack {
                Art("temple_mount")
                Text("הר הבית כיום · מבט מדרום")
            }
        case .map:
            VisitMap(model: model, fraction: 1, photo: aerial, labels: false, select: jump)
        case .hint:
            ScrollView {
                VStack(spacing: 10) {
                    Text(model.temple ? "שערי העזרה" : "שערי ירושלים").font(.perek(.title2, .bold))
                    VisitMap(model: model, fraction: 1, photo: true, labels: true, select: { s.say(model.label($0)) })
                        .aspectRatio(1.23, contentMode: .fit)
                    if model.temple {
                        Text("חכמים מונים שבעה שערים בעזרה. אבא יוסי בן חנן מונה שלושה עשר. ששת הפתחים הנוספים מסומנים בסוגריים.")
                        ForEach(["NORTH", "SOUTH", "EAST", "WEST"], id: \.self) { wall in
                            let names = VisualLibrary.shared.temple.filter { $0.wall == wall }
                            let labels = names.map { item in
                                let id = VisualLibrary.shared.temple.firstIndex { $0.name == item.name }!
                                return "\(id + 1) " + item.name + (item.alias.map { " · \($0)" } ?? "")
                            }
                            let horizontal = wall == "NORTH" || wall == "SOUTH"
                            Text(VisitMap.walls[wall]! + (horizontal ? " · ממערב למזרח" : " · מצפון לדרום")).bold()
                            Text(labels.joined(separator: ", "))
                        }
                        Text("מידות א׳ ד׳–ה׳, ב׳ ו׳ · שקלים ו׳ ג׳ · תפארת ישראל")
                    }
                }.multilineTextAlignment(.center)
            }
        }
    }
}
