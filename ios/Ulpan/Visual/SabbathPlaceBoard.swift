import SwiftUI

/// What lies on a table, and whether it makes a meal for the kiddush. Keep in sync with Compose.
enum SabbathServed: String, CaseIterable {
    case bread = "חלות", cake = "עוגה", fruit = "פרי", nothing = "שולחן ריק"

    var picture: String? { self == .bread ? "challah" : self == .cake ? "cake" : self == .fruit ? "apple" : nil }
    var meal: Bool { self == .bread || self == .cake }
}

/// Four tables, and cups of kiddush for those where one eats.
struct SabbathPlace {
    static let question = "איפה מקדשים?", done = "קידוש במקום סעודה", noMeal = "אין כאן סעודה", cup = "גביע"

    let tables = SabbathServed.allCases.shuffled()
    private(set) var blessed = Set<SabbathServed>()

    mutating func put(_ table: SabbathServed) -> Bool? {
        guard !blessed.contains(table) else { return nil }
        guard table.meal else { return false }
        blessed.insert(table)
        return blessed.count == tables.filter(\.meal).count ? true : nil
    }
}

struct SabbathPlaceBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SabbathPlace
    let total: Int
    @State private var picked = false
    @State private var over: SabbathServed?
    @State private var shake: CGFloat = 0
    @State private var frames = [SabbathServed: CGRect]()

    var body: some View {
        VStack(spacing: 10) {
            ForEach([0, 2], id: \.self) { from in HStack(spacing: 10) { ForEach([round.tables[from + 1], round.tables[from]], id: \.self) { table($0) } } }
            if !s.solved {
                PrayerHand(s: s, cards: [0], height: 100, space: "kiddush", name: { _ in SabbathPlace.cup }, shown: { _ in true }, lit: { _ in picked }, shake: { _ in shake },
                           hover: { point in over = point.flatMap(under) }, drop: { _, point in if let table = under(point) { give(table) } }, tap: { _ in
                               picked = true
                               s.reader.preview(SabbathPlace.cup)
                           }) { _ in picture("kiddush_cup").padding(6) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "kiddush")
        .onAppear {
            s.begin(total: total, question: SabbathPlace.question, source: "אורח חיים רע״ג ה׳. יש שמקפידים על סעודה עם לחם", hint: true)
            s.onNumber = { if round.tables.indices.contains($0) { give(round.tables[$0]) } }
        }
    }

    @ViewBuilder private func picture(_ name: String) -> some View {
        if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
    }

    private func under(_ point: CGPoint) -> SabbathServed? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ table: SabbathServed) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = false
        let result = round.put(table)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: SabbathPlace.done, missName: SabbathPlace.noMeal) } else { s.reader.preview(table.rawValue) }
    }

    private func table(_ table: SabbathServed) -> some View {
        let there = table.meal && (s.solved || round.blessed.contains(table)), lit = !s.solved && (over == table || s.hint && table.meal && !there)
        let shape = RoundedRectangle(cornerRadius: 20)
        return Button { if picked { give(table) } else { s.reader.preview(table.rawValue) } } label: {
            GeometryReader { area in
                let w = area.size.width, h = area.size.height, side = min(h * 0.46, w * 0.46), top = h * 0.68
                ZStack(alignment: .bottom) {
                    Canvas { ctx, size in
                        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(hex: there ? "FFE2A6" : "CBBFD0")))
                        ctx.fill(Path(CGRect(x: 0, y: h * 0.92, width: w, height: h * 0.08)), with: .color(Color(hex: "B98452")))
                        for x in [0.16, 0.8] { ctx.fill(Path(CGRect(x: w * x, y: top, width: w * 0.04, height: h * 0.27)), with: .color(Color(hex: "8A5B36"))) }
                        ctx.fill(Path(roundedRect: CGRect(x: w * 0.06, y: top - h * 0.02, width: w * 0.88, height: h * 0.15), cornerRadius: 8), with: .color(Color(hex: "FDFBF4")))
                    }
                    HStack(alignment: .bottom, spacing: 4) {
                        if let name = table.picture { picture(name).frame(width: side, height: side, alignment: .bottom) }
                        if there { picture("kiddush_cup").frame(width: side * 0.8, height: side * 0.8, alignment: .bottom) }
                    }
                    .padding(.bottom, h * 0.31)
                }
                .frame(width: w, height: h, alignment: .bottom)
            }
            .clipShape(shape).overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color.clear, lineWidth: 5))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(table.rawValue) })).modifier(Placed(space: "kiddush") { frames[table] = $0 })
        .accessibilityLabel(table.rawValue).accessibilityIdentifier("table-\(table)")
    }
}
