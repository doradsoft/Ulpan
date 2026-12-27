import SwiftUI

struct SacredLessons: Decodable {
    struct Texts: Decodable {
        let title, source, question: String
    }

    let degrees, camps: [String]
    let banners: [[String]]
    let formations: [String: Texts]
    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "sacred", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let value = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("Missing sacred.json lessons")
        }
        return value
    }()

    func deal(_ id: String, _ level: Level) -> [SacredRound] {
        switch id {
        case "FIRST_ZION", "CHIEF_RABBIS":
            return Appointment.deal(id, level)
        case "SANCTITY":
            return [SacredRound("RANKS", degrees, level, start: 0)]
        case "CAMPS":
            let formations = level == .little ? ["DESERT", "CITY"] : ["DESERT", "CITY"].shuffled()
            return formations.map { SacredRound($0, camps, level) }
        default:
            let formations = level == .little ? ["REST", "BOX", "COLUMN"] : ["REST", "BOX", "COLUMN"].shuffled()
            return formations.flatMap { formation -> [SacredRound] in
                let groups = banners.map { $0.shuffled() }
                return (0..<level.rawValue).map { wave in
                    let turn = (level == .little || formation == "COLUMN") ? 0 : Int.random(in: 0..<4)
                    return SacredRound(formation, groups.map { $0[wave] }, level, compassTurn: turn)
                }
            }
        }
    }
}

struct SacredRound {
    let formation: String
    let names: [String]
    let level: Level
    let start: Int
    let ranks: [Int]
    let compassTurn: Int
    let tray: [Int]
    let appointments: [Appointment]
    var text: SacredLessons.Texts { SacredLessons.shared.formations[formation]! }
    var column: Bool { formation == "COLUMN" }
    var bands: Bool { names.count == 3 }
    var tenRings: Bool { names.count == 10 }

    init(_ formation: String, _ names: [String], _ level: Level, start: Int = 0,
         appointments: [Appointment] = [], ranks: [Int]? = nil, compassTurn: Int = 0) {
        self.appointments = appointments
        self.formation = formation
        self.names = names
        self.level = level
        self.start = start
        self.ranks = ranks ?? names.indices.map { start + $0 }
        self.compassTurn = compassTurn
        var order = names.indices.shuffled()
        while names.count > 2 && order == Array(names.indices) { order = names.indices.shuffled() }
        tray = order
    }

    func place(_ i: Int) -> String {
        if !appointments.isEmpty { return appointments[i].date }
        switch formation {
        case "RANKS": return "דרגה \(ranks[i] + 1)"
        case "DESERT": return ["דגלי השבטים", "סביב המשכן", "מחצר המשכן פנימה"][i]
        case "CITY": return ["משערי העיר עד הר הבית", "מהר הבית עד שער העזרה", "משער העזרה פנימה"][i]
        case "COLUMN": return ["ראשון", "שני", "שלישי", "רביעי"][i]
        default: return ["מזרח", "דרום", "מערב", "צפון"][i]
        }
    }

    func clue(_ i: Int) -> String {
        if level == .big && !bands && !tenRings { return "דגל " + SacredLessons.shared.banners[i][0] }
        if level != .little { return "" }
        if bands && formation != "RANKS" { return ["חיצוני", "אמצעי", "פנימי"][i] }
        return place(i)
    }

    func target(_ i: Int) -> CGPoint {
        if bands { return CGPoint(x: 0.737, y: 0.20 + CGFloat(i) * 0.30) }
        if column { return CGPoint(x: 0.56, y: 0.143 + CGFloat(i) * 0.238) }
        return [CGPoint(x: 0.817, y: 0.5), CGPoint(x: 0.5, y: 0.84),
                CGPoint(x: 0.183, y: 0.5), CGPoint(x: 0.5, y: 0.16)][(i + compassTurn) % 4]
    }
}

struct SacredFrames {
    private let bounds: CGRect
    let board: CGRect
    let cards, slots: [CGRect]

    init(_ round: SacredRound, _ size: CGSize) {
        bounds = CGRect(origin: .zero, size: size)
        let w = size.width, h = size.height
        if !round.appointments.isEmpty {
            let gap = min(10, w / 45, h / 45)
            let spine = min(29, w * 0.06)
            let width = (w - spine - gap * 3) / 2
            let height = (h - gap * 4) / 3
            func column(_ x: CGFloat) -> [CGRect] {
                (0..<3).map { CGRect(x: x, y: gap + CGFloat($0) * (height + gap), width: width, height: height) }
            }
            board = CGRect(origin: .zero, size: size)
            cards = column(w - width - gap)
            slots = column(spine + gap)
            return
        }
        if round.tenRings {
            let side = w >= h * 1.15
            let gap = max(2, min(6, w / 64, h / 64))
            let rect: CGRect
            let trayCards: [CGRect]
            if side {
                let trayW = min(w * 0.34, 300)
                let pw = (trayW - gap) / 2
                let ph = min(62, (h - gap * 4) / 5)
                let trayTop = (h - (ph * 5 + gap * 4)) / 2
                rect = CGRect(x: 0, y: 0, width: w - trayW - gap, height: h)
                trayCards = round.names.indices.map { i in
                    let x = w - pw - CGFloat(i % 2) * (pw + gap)
                    let y = trayTop + CGFloat(i / 2) * (ph + gap)
                    return CGRect(x: x, y: y, width: pw, height: ph)
                }
            } else {
                let cols = 5, rows = 2
                let pw = (w - gap * CGFloat(cols - 1)) / CGFloat(cols)
                let ph = min(60, (h * 0.34 - gap) / CGFloat(rows))
                let used = CGFloat(rows) * ph + CGFloat(rows + 1) * gap
                rect = CGRect(x: 0, y: 0, width: w, height: h - used)
                trayCards = round.names.indices.map { i in
                    let x = w - pw - CGFloat(i % cols) * (pw + gap)
                    let y = rect.maxY + gap + CGFloat(i / cols) * (ph + gap)
                    return CGRect(x: x, y: y, width: pw, height: ph)
                }
            }
            let slotsLeft = rect.width * (side ? 0.38 : 0.35) + gap
            let slotsW = rect.width - slotsLeft - gap
            let sw = (slotsW - gap) / 2
            let sh = min(62, (rect.height - gap * 6) / 5)
            let slotsTop = (rect.height - (sh * 5 + gap * 4)) / 2
            board = rect
            cards = trayCards
            slots = round.names.indices.map { i in
                let colFromLeft = 1 - i / 5
                let row = i % 5
                let x = slotsLeft + CGFloat(colFromLeft) * (sw + gap)
                let y = slotsTop + CGFloat(row) * (sh + gap)
                return CGRect(x: x, y: y, width: sw, height: sh)
            }
            return
        }
        let side = w >= h * 1.3
        let gap = min(9, w / 48, h / 48)
        let columns = side ? 1 : (round.bands ? 3 : 2)
        let rows = round.names.count / columns
        let width = side ? min(w * 0.25, 184) : (w + gap) / CGFloat(columns) - gap
        let height = min(84, ((side ? h : h * 0.3) + gap) / CGFloat(rows) - gap)
        let used = CGFloat(rows) * (height + gap)
        let rect = CGRect(x: 0, y: 0, width: side ? w - width - gap : w, height: side ? h : h - used)
        board = rect
        cards = round.names.indices.map { i in
            let x = w - width - CGFloat(i % columns) * (width + gap)
            let y = (side ? (h - used + gap) / 2 : rect.maxY + gap) + CGFloat(i / columns) * (height + gap)
            return CGRect(x: x, y: y, width: width, height: height)
        }
        slots = round.names.indices.map { i in
            let p = round.target(i)
            let dx = rect.width * (round.bands ? 0.244 : round.column ? 0.31 : 0.167)
            let dy = rect.height * (round.column ? 0.105 : 0.132)
            return CGRect(x: rect.width * p.x - dx, y: rect.height * p.y - dy, width: dx * 2, height: dy * 2)
        }
    }

    func hit(_ p: CGPoint, piece: Int) -> Int? {
        guard bounds.contains(p) else { return nil }
        if let i = slots.firstIndex(where: { $0.contains(p) }) { return i }
        let r = slots[piece]
        return r.insetBy(dx: -r.width * 0.18, dy: -r.height * 0.18).contains(p) ? piece : nil
    }
}

struct SanctityMapModel {
    let stations: [Int]
    let optionsByStation: [[Int]]

    static func deal(_ level: Level) -> Self {
        let count = level == .little ? 4 : level == .big ? 5 : 6
        let outer = Int.random(in: 0...2), middle = Int.random(in: 3...6), inner = Int.random(in: 7...9)
        let rest = (0..<10).filter { ![outer, middle, inner].contains($0) }.shuffled().prefix(count - 3)
        let stations = ([outer, middle, inner] + rest).shuffled()
        let options = stations.map { correct -> [Int] in
            let nearby = (0..<10).filter { $0 != correct && abs($0 - correct) <= 3 }.shuffled()
            let others = (0..<10).filter { $0 != correct && !nearby.contains($0) }.shuffled()
            return ([correct] + Array((nearby + others).prefix(3))).shuffled()
        }
        return Self(stations: stations, optionsByStation: options)
    }
}

struct SanctityTourStep: Equatable {
    let from: Int
    let inward: Bool
    var answer: Int { inward ? from + 1 : from - 1 }
}

struct SanctityTourModel {
    let steps: [SanctityTourStep]
    let optionsByStep: [[Int]]

    static func deal(_ level: Level) -> Self {
        let count = level == .little ? 4 : level == .big ? 5 : 6
        let inwardStarts = Array(0...8).shuffled()
        let outwardStarts = Array(1...9).shuffled()
        var outIndex = 0
        var steps = [SanctityTourStep]()
        for i in 0..<count {
            let inward = level == .little || i.isMultiple(of: 2)
            let from = inward ? inwardStarts[i] : outwardStarts[outIndex]
            if !inward { outIndex += 1 }
            steps.append(SanctityTourStep(from: from, inward: inward))
        }
        let options = steps.map { step -> [Int] in
            let nearby = [step.answer - 1, step.answer + 1, step.answer - 2, step.answer + 2]
                .filter { (0..<10).contains($0) && $0 != step.answer && $0 != step.from }.shuffled()
            let others = (0..<10).filter { $0 != step.answer && $0 != step.from && !nearby.contains($0) }.shuffled()
            return ([step.answer] + Array((nearby + others).prefix(3))).shuffled()
        }
        return Self(steps: steps, optionsByStep: options)
    }
}

private let tenSanctityColors = ["FFEDC1", "FFD997", "FFBC86", "F8D9B4", "E5EDB6",
                                 "C2E7B2", "9ADCC8", "76C4B0", "16786B", "0D514B"].map { Color(hex: $0) }

struct SacredGame: View {
    @ObservedObject var s: GameSession
    @State private var pages: [SacredRound] = []
    @State private var mapModel: SanctityMapModel?
    @State private var tourModel: SanctityTourModel?

    var body: some View {
        ZStack {
            if s.id == "SANCTITY" {
                if s.stage == 0, let first = pages.first {
                    SacredBoard(s: s, round: first).id(0)
                } else if s.stage == 1, let mapModel {
                    SanctityMapBoard(s: s, model: mapModel, level: s.level).id(1)
                } else if s.stage == 2, let tourModel {
                    SanctityTourBoard(s: s, model: tourModel).id(2)
                }
            } else if pages.indices.contains(s.stage) {
                SacredBoard(s: s, round: pages[s.stage]).id(s.stage)
            }
        }.task(id: s.stage) {
            if pages.isEmpty {
                pages = DealHistory.dealFresh(key: "SACRED:\(s.id):\(s.level.rawValue)", signature: { deal in
                    let p = deal[0]
                    return "\(p.formation):\(p.ranks):\(p.names.joined(separator: ",")):\(p.compassTurn)"
                }) {
                    SacredLessons.shared.deal(s.id, s.level)
                }
                if s.id == "SANCTITY" {
                    mapModel = SanctityMapModel.deal(s.level)
                    tourModel = SanctityTourModel.deal(s.level)
                }
            }
            if s.id == "SANCTITY" {
                switch s.stage {
                case 0:
                    let text = pages[0].text
                    s.begin(total: 3, question: text.question, source: text.title + "\n" + text.source, hint: true)
                case 1:
                    s.begin(total: 3, question: "איזו דרגת קדושה מסומנת במפה?",
                            source: "מפת עשר הקדושות · תרשים סכמטי מן החוץ פנימה\nכלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב", hint: true)
                default:
                    s.begin(total: 3, question: "סיור בדרך אל הקודש",
                            source: "סיור בעשר הקדושות · צעד אחר צעד\nכלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב", hint: true)
                }
            } else {
                let text = pages[s.stage].text
                s.begin(total: pages.count, question: text.question, source: text.title + "\n" + text.source, hint: true)
            }
        }
    }
}

private struct SanctityMapBoard: View {
    @ObservedObject var s: GameSession
    let model: SanctityMapModel
    let level: Level
    @State private var step = 0
    @State private var miss: Int?

    var body: some View {
        let degrees = SacredLessons.shared.degrees
        let current = min(step, model.stations.count - 1)
        let target = model.stations[current]
        let opts = model.optionsByStation[current]
        let completed = Set(model.stations.prefix(s.solved ? model.stations.count : current))
        VStack(spacing: 8) {
            Text("תחנה \(current + 1) מתוך \(model.stations.count) · מן החוץ (1) אל הקודש פנימה (10)")
                .font(.perek(.subheadline, .bold)).foregroundStyle(Color.tealGame)
            ZStack(alignment: .topTrailing) {
                Canvas { ctx, size in
                    let w = size.width, h = size.height
                    for i in 0..<10 {
                        let frac = CGFloat(i) / 10
                        let left = w * (0.02 + frac * 0.44)
                        let top = h * (0.04 + frac * 0.36)
                        let right = w * (0.98 - frac * 0.28)
                        let bottom = h * (0.96 - frac * 0.36)
                        let rect = CGRect(x: left, y: top, width: max(16, right - left), height: max(16, bottom - top))
                        let radius = 14 * (1 - frac * 0.5)
                        let path = Path(roundedRect: rect, cornerRadius: radius)
                        ctx.fill(path, with: .color(tenSanctityColors[i]))
                        let strokeColor: Color = i == target ? Color(hex: "D63B1F") : completed.contains(i) ? .tealGame : .paper
                        ctx.stroke(path, with: .color(strokeColor), lineWidth: i == target ? 4 : 1.5)
                    }
                    let tFrac = CGFloat(target) / 10
                    let pinX = w * (0.045 + tFrac * 0.44) + (target == 9 ? w * 0.08 : w * 0.02)
                    let pinY = h * 0.50
                    for (radius, color): (CGFloat, Color) in [(14, .white), (10, Color(hex: "D63B1F")), (4, Color(hex: "FFD77C"))] {
                        ctx.fill(Path(ellipseIn: CGRect(x: pinX - radius, y: pinY - radius, width: radius * 2, height: radius * 2)),
                                 with: .color(color))
                    }
                }
                if level == .little || s.hint || s.solved {
                    Text("דרגה \(target + 1) מתוך 10")
                        .font(.perek(.caption, .bold)).foregroundStyle(.white)
                        .padding(.horizontal, 10).padding(.vertical, 3)
                        .background(Color.tealGame, in: Capsule())
                        .padding(8)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color(red: 0.98, green: 0.92, blue: 0.80), in: RoundedRectangle(cornerRadius: 22))
            .environment(\.layoutDirection, .leftToRight)

            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 8) {
                ForEach(opts.indices, id: \.self) { slot in
                    let idx = opts[slot]
                    let isHint = s.hint && idx == target
                    Tile(degrees[idx], selected: (s.solved && idx == target) || isHint,
                         preview: { s.reader.preview(degrees[idx]) }) {
                        guard !s.solved else { return }
                        s.dismissHint()
                        if idx != target {
                            miss = slot
                            s.answer(false)
                        } else if step + 1 < model.stations.count {
                            miss = nil
                            step += 1
                            s.say(degrees[idx])
                        } else {
                            miss = nil
                            s.answer(true)
                        }
                    }
                }
            }
        }
    }
}

private struct SanctityTourBoard: View {
    @ObservedObject var s: GameSession
    let model: SanctityTourModel
    @State private var index = 0
    @State private var miss: Int?

    var body: some View {
        let degrees = SacredLessons.shared.degrees
        let current = min(index, model.steps.count - 1)
        let tourStep = model.steps[current]
        let opts = model.optionsByStep[current]
        let walked = Set(model.steps.prefix(s.solved ? model.steps.count : current).map(\.answer))
        VStack(spacing: 10) {
            VStack(spacing: 8) {
                Text("צעד \(current + 1) מתוך \(model.steps.count)")
                    .font(.perek(.subheadline, .bold)).foregroundStyle(Color.tealGame)
                HStack(spacing: 4) {
                    ForEach(0..<10, id: \.self) { i in
                        let isHere = i == tourStep.from
                        let isTarget = (s.solved || s.hint) && i == tourStep.answer
                        let bg: Color = isHere ? Color(hex: "FFD77C")
                            : isTarget ? .tealGame
                            : walked.contains(i) ? Color(hex: "76C4B0")
                            : tenSanctityColors[i]
                        Text("\(i + 1)")
                            .font(.perek(.caption, .bold))
                            .foregroundStyle((isTarget || (!isHere && i >= 8)) ? Color.white : Color.ink)
                            .frame(maxWidth: .infinity).frame(height: 32)
                            .background(bg, in: Circle())
                            .overlay(Circle().stroke(isHere ? Color.ink : Color.paper, lineWidth: isHere || isTarget ? 2.5 : 1))
                    }
                }
                Text(tourStep.inward
                     ? "עומדים ב: \(degrees[tourStep.from]) ← מהי הדרגה הבאה פנימה?"
                     : "עומדים ב: \(degrees[tourStep.from]) → מהי הדרגה שלפניה מבחוץ?")
                    .font(.perek(.title3, .bold)).multilineTextAlignment(.center)
                    .padding(.horizontal, 12).padding(.vertical, 10)
                    .frame(maxWidth: .infinity)
                    .background(.white, in: RoundedRectangle(cornerRadius: 14))
            }
            .padding(12)
            .background(Color(red: 0.98, green: 0.92, blue: 0.80), in: RoundedRectangle(cornerRadius: 20))

            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 8) {
                ForEach(opts.indices, id: \.self) { slot in
                    let idx = opts[slot]
                    let isHint = s.hint && idx == tourStep.answer
                    Tile(degrees[idx], selected: (s.solved && idx == tourStep.answer) || isHint,
                         preview: { s.reader.preview(degrees[idx]) }) {
                        guard !s.solved else { return }
                        s.dismissHint()
                        if idx != tourStep.answer {
                            miss = slot
                            s.answer(false)
                        } else if index + 1 < model.steps.count {
                            miss = nil
                            index += 1
                            s.say(degrees[idx])
                        } else {
                            miss = nil
                            s.answer(true)
                        }
                    }
                }
            }
            Spacer(minLength: 0)
        }
    }
}

private struct SacredBoard: View {
    @ObservedObject var s: GameSession
    let round: SacredRound
    @State private var placed = Set<Int>()
    @State private var picked: Int?
    @GestureState private var drag: TrayDrag<Int>? = nil
    private var selected: Int? { drag?.id ?? picked }
    @State private var miss: Int?
    @State private var attempt = 0

    var body: some View {
        VStack(spacing: 5) {
            HStack {
                Text("\(placed.count) / \(round.names.count)").monospacedDigit()
                let prompt = round.appointments.isEmpty ? "בחרו שם והניחו במקום המתאים" : "התאימו כל כרטיס לשנה שלו"
                Text(selected == nil ? prompt : "בחרו מקום בתרשים")
                    .lineLimit(1).minimumScaleFactor(0.62)
            }.font(.perek(.subheadline, .bold)).foregroundStyle(Color.ink)
            GeometryReader { proxy in
                let frames = SacredFrames(round, proxy.size)
                ZStack(alignment: .topLeading) {
                    if round.appointments.isEmpty {
                        SacredDiagram(round: round)
                            .frame(width: frames.board.width, height: frames.board.height)
                    } else {
                        AppointmentSpine().frame(width: frames.board.width, height: frames.board.height)
                    }
                    ForEach(round.names.indices, id: \.self) { i in
                        target(i, frames.slots[i])
                    }
                    ForEach(round.tray.indices, id: \.self) { slot in
                        let i = round.tray[slot]
                        if !placed.contains(i) { card(i, frames.cards[slot], frames) }
                    }
                }.frame(width: proxy.size.width, height: proxy.size.height, alignment: .topLeading)
                    .coordinateSpace(name: "sacred-board")
            }.environment(\.layoutDirection, .leftToRight)
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(650)) } catch { return }
            miss = nil
        }
    }

    @ViewBuilder private func plate(_ i: Int, _ rect: CGRect, target: Bool) -> some View {
        if round.appointments.isEmpty {
            traditionalPlate(i, rect, target: target)
        } else {
            let filled = placed.contains(i)
            AppointmentPlate(term: round.appointments[i], people: !target || filled || s.hint,
                             year: target || round.level == .little, active: target ? s.hint && !filled : selected == i,
                             filled: filled, wrong: target && miss == i)
                .frame(width: rect.width, height: rect.height)
        }
    }

    private func traditionalPlate(_ i: Int, _ rect: CGRect, target: Bool) -> some View {
        let filled = placed.contains(i)
        let show = filled || s.hint
        let wrong = target && miss == i
        let active = target ? s.hint && !filled : selected == i
        let tint: Color = wrong ? .red : filled ? .tealGame : active ? .orange : .brown.opacity(0.42)
        let name = target && !show ? round.place(i) : round.names[i]
        let note = target ? (show ? round.place(i) : "") : round.clue(i)
        return VStack(spacing: 2) {
            LineReading(reader: s.reader, text: name, size: 22, lines: 2)
            if !note.isEmpty { Text(note).font(.perek(.subheadline, .bold)).lineLimit(1).minimumScaleFactor(0.5) }
        }.padding(4)
            .multilineTextAlignment(.center).environment(\.layoutDirection, .rightToLeft)
            .frame(width: rect.width, height: rect.height)
            .foregroundStyle(filled ? Color.white : Color.ink)
            .background(filled ? Color.tealGame : wrong || active ? tint.opacity(0.24) : .white,
                        in: RoundedRectangle(cornerRadius: 14))
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(tint, lineWidth: 2))
            .contentShape(Rectangle())
    }

    private func target(_ i: Int, _ rect: CGRect) -> some View {
        Button {
            if placed.contains(i) { s.say(round.names[i]) }
            else if let selected { place(selected, i) }
            else { s.reader.preview(round.place(i)) }
        } label: { plate(i, rect, target: true) }
            .buttonStyle(AnswerStyle {
                s.reader.preview(placed.contains(i) || s.hint ? round.names[i] : round.place(i))
            })
            .position(x: rect.midX, y: rect.midY)
    }

    private func card(_ i: Int, _ rect: CGRect, _ frames: SacredFrames) -> some View {
        let moving = drag?.id == i
        let position = moving ? drag!.point : CGPoint(x: rect.midX, y: rect.midY)
        let movement = DragGesture(minimumDistance: 8, coordinateSpace: .named("sacred-board"))
            .updating($drag) { value, movement, _ in movement = (i, value.location) }
            .onEnded { value in
                if let destination = frames.hit(value.location, piece: i) { place(i, destination) }
            }
        return Button {
            picked = picked == i ? nil : i
            s.say(round.names[i])
        } label: { plate(i, rect, target: false) }
            .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(round.names[i]) }))
            .position(position).zIndex(moving ? 2 : 1)
    }

    private func place(_ i: Int, _ slot: Int) {
        guard !s.solved, !placed.contains(i), !placed.contains(slot) else { return }
        s.dismissHint()
        if i != slot {
            picked = i
            miss = slot
            attempt += 1
            s.answer(false)
            return
        }
        miss = nil
        placed.insert(i)
        picked = nil
        if placed.count == round.names.count { s.answer(true) }
    }
}

private struct SacredDiagram: View {
    let round: SacredRound
    let bands = [Color(red: 0.47, green: 0.77, blue: 0.70), Color(red: 0.96, green: 0.85, blue: 0.58),
                 Color(red: 0.87, green: 0.47, blue: 0.35)]

    var body: some View {
        Canvas { ctx, size in
            let w = size.width, h = size.height, u = min(w, h)
            func at(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x * w, y: y * h) }
            func circle(_ c: CGPoint, _ r: CGFloat, _ color: Color) {
                let p = Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2))
                ctx.fill(p, with: .color(color))
            }
            func line(_ a: CGPoint, _ b: CGPoint, _ color: Color, _ thickness: CGFloat) {
                var path = Path()
                path.addLines([a, b])
                ctx.stroke(path, with: .color(color), lineWidth: thickness * u)
            }
            func tent(_ c: CGPoint, _ r: CGFloat) {
                for k in [CGFloat(1), 0.36] {
                    var p = Path()
                    p.addLines([CGPoint(x: c.x - r * k, y: c.y + r * 0.61),
                                CGPoint(x: c.x, y: c.y - r * k * 0.85),
                                CGPoint(x: c.x + r * k, y: c.y + r * 0.61)])
                    p.closeSubpath()
                    ctx.fill(p, with: .color(k == 1 ? .paper : .tealGame))
                    ctx.stroke(p, with: .color(.ink), lineWidth: r * 0.07)
                }
            }
            if round.tenRings {
                let side = w >= h * 1.05
                let center = at(side ? 0.19 : 0.175, 0.5)
                let maxR = min(center.x - 0.02 * w, 0.45 * h)
                for i in 0..<10 {
                    let radius = maxR * (1 - CGFloat(i) * 0.088)
                    circle(center, radius + 0.004 * u, .paper)
                    circle(center, radius, tenSanctityColors[i])
                }
                for i in 0..<10 {
                    let radius = maxR * (1 - CGFloat(i) * 0.088) - maxR * 0.044
                    let angle = (-65.0 + Double(i) * 14.5) * .pi / 180.0
                    let from = CGPoint(x: center.x + CGFloat(cos(angle)) * radius,
                                       y: center.y + CGFloat(sin(angle)) * radius)
                    let to = CGPoint(x: (side ? 0.37 : 0.345) * w, y: (0.10 + CGFloat(i % 5) * 0.20) * h)
                    line(from, to, .ink.opacity(0.45), 0.005)
                    circle(from, 0.014 * u, .ink)
                    circle(from, 0.008 * u, tenSanctityColors[i])
                }
            } else if round.bands {
                let center = at(0.237, 0.5)
                let r = min(0.225 * w, 0.40 * h)
                if round.formation == "RANKS" {
                    for i in 0..<10 {
                        let slot = round.ranks.firstIndex(of: i)
                        let color = slot.map { bands[$0] } ?? Color.paper
                        let point = at(0.023 + CGFloat(i) * 0.096, 0.932)
                        let rect = CGRect(origin: point, size: CGSize(width: w * 0.084, height: h * 0.045))
                        ctx.fill(Path(rect), with: .color(color))
                        circle(CGPoint(x: rect.midX, y: rect.midY), u * 0.008, slot != nil ? .ink : bands[0].opacity(0.4))
                    }
                }
                for i in 0..<3 {
                    let radius = r * (1 - CGFloat(i) * 0.30)
                    circle(center, radius + 0.007 * u, .paper)
                    circle(center, radius, bands[i])
                }
                let xx: [CGFloat] = [0.53, 0.55, 0.17], yy: [CGFloat] = [-0.67, 0, 0.22]
                for i in 0..<3 {
                    let from = CGPoint(x: center.x + xx[i] * r, y: center.y + yy[i] * r)
                    let to = at(0.55, round.target(i).y)
                    line(from, to, .paper, 0.025)
                    line(from, to, .ink, 0.009)
                    circle(from, 0.025 * u, .ink)
                    circle(from, 0.014 * u, bands[i])
                }
                if round.formation != "RANKS" { tent(center, r * 0.21) }
            } else {
                if round.column { line(at(0.15, 0.12), at(0.15, 0.872), .tealGame, 0.014) }
                else {
                    var p = Path()
                    p.addLines([at(0.5, 0.16), at(0.817, 0.5), at(0.5, 0.84), at(0.183, 0.5)])
                    p.closeSubpath()
                    ctx.fill(p, with: .color(bands[0].opacity(0.43)))
                    ctx.stroke(p, with: .color(.tealGame), lineWidth: 0.009 * u)
                    if round.formation == "REST" { tent(at(0.5, 0.5), 0.104 * u) }
                }
                for i in 0...3 {
                    let target = round.target(i)
                    let slot = (i + round.compassTurn) % 4
                    let x = target.x - (slot % 2 == 1 ? 0.24 : 0)
                    let y = target.y - (slot % 2 == 0 ? 0.23 : 0)
                    let c = round.column ? at(0.15, target.y) : at(x, y)
                    let r = u * 0.066
                    let start = CGPoint(x: c.x, y: c.y - r)
                    line(start, CGPoint(x: c.x, y: c.y + r), .ink, 0.012)
                    let flag = CGRect(origin: start, size: CGSize(width: 1.16 * r, height: 0.95 * r))
                    let colors = ["44AACC", "D72E3A", "2A344A", "354CA9"].map { Color(hex: $0) }
                    ctx.fill(Path(flag), with: .color(colors[i]))
                    circle(start, r * 0.14, .orange)
                }
            }
        }
        .background(Color(red: 0.98, green: 0.92, blue: 0.80))
        .clipShape(RoundedRectangle(cornerRadius: 22))
    }
}
