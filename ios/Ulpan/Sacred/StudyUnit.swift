import SwiftUI

struct StudyText: Decodable {
    struct Passage: Decodable {
        let source, text: String
    }

    struct Card: Decodable {
        let title: String
        let subtitle: String?
        let detail: String
        /// Bundled pictures by name, joined by text such as + or 12.
        let art: [String]
        /// Arithmetic and time run from left to right.
        let ltr: Bool?

        static func isPicture(_ piece: String) -> Bool {
            piece.range(of: "^[a-z][a-z0-9]*(_[a-z0-9]+)+$", options: .regularExpression) != nil
        }
    }

    let title, explanation, diagram, caption: String
    let passages: [Passage]
    let details: [String]?
    let cards: [Card]?

    static let units: [String: StudyText] = {
        guard let url = Bundle.main.url(forResource: "study", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let values = try? JSONDecoder().decode([String: StudyText].self, from: data) else {
            preconditionFailure("Missing study.json lessons")
        }
        return values
    }()
}

struct StudyPage: View {
    let id: String
    let text: StudyText
    let close: () -> Void

    var body: some View {
        VStack(spacing: 8) {
            HStack {
                Text(text.title).font(.perek(.title2, .bold)).accessibilityAddTraits(.isHeader)
                Spacer()
                Button("חזרה למשחק", action: close)
                    .font(.perek(.headline)).frame(minHeight: 44)
                    .accessibilityIdentifier("study-close")
            }
            GeometryReader { geo in
                ScrollView {
                    let layout = geo.size.width >= 600
                        ? AnyLayout(HStackLayout(alignment: .top, spacing: 16))
                        : AnyLayout(VStackLayout(spacing: 16))
                    layout {
                        // Cards take two columns, so the text beside them is narrower.
                        passages.frame(maxWidth: geo.size.width >= 600 && text.cards != nil
                            ? geo.size.width * 0.37 : .infinity)
                        illustration.frame(maxWidth: .infinity)
                    }
                }
            }
        }
        .padding(.horizontal, 16).padding(.vertical, 8)
        .frame(maxWidth: 1100).frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.paper.ignoresSafeArea())
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isModal)
        .accessibilityAction(.escape, close)
    }

    private var passages: some View {
        VStack(alignment: .leading, spacing: 12) {
            ForEach(text.passages, id: \.source) { passage in
                VStack(alignment: .leading, spacing: 6) {
                    Text(passage.source).font(.perek(.headline)).foregroundStyle(Color.tealGame)
                    Text("״\(passage.text)״")
                        .font(.perek(21, relativeTo: .title3))
                        .lineSpacing(5)
                }
                .padding(14).frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
            }
            Text(text.explanation).lineSpacing(4)
        }
        .fixedSize(horizontal: false, vertical: true)
    }

    private var illustration: some View {
        VStack(spacing: 8) {
            Text(text.diagram).font(.perek(.title3, .bold)).foregroundStyle(Color.tealGame)
            switch id {
            case "FIRST_ZION", "CHIEF_RABBIS":
                ForEach(Appointment.roster(id), id: \.year) { term in
                    AppointmentPlate(term: term).frame(height: term.names.count == 2 ? 166 : 112)
                }
            case "SANCTITY":
                StudyRegions(names: SacredLessons.shared.degrees, details: [], index: 0)
            case "CAMPS":
                StudyRegions(names: SacredLessons.shared.camps, details: text.details ?? [], index: 0)
            case "REFUGE":
                StudyCities()
            case "TEMPLE":
                StudyCourt()
            default:
                if let cards = text.cards {
                    StudyCards(cards: cards)
                }
            }
            Text(text.caption).font(.perek(.callout))
        }
        .multilineTextAlignment(.center)
    }
}

private struct StudyCards: View {
    let cards: [StudyText.Card]

    var body: some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 236), spacing: 8, alignment: .top)], spacing: 8) {
            ForEach(Array(cards.enumerated()), id: \.offset) { _, card in
                VStack(alignment: .leading, spacing: 4) {
                    StudyArt(pieces: card.art, ltr: card.ltr ?? false)
                    HStack(alignment: .center, spacing: 8) {
                        Text(card.title).font(.perek(.headline)).foregroundStyle(Color.tealGame)
                        Spacer(minLength: 4)
                        if let subtitle = card.subtitle, !subtitle.isEmpty {
                            Text(subtitle).font(.perek(.subheadline, .semibold))
                                .foregroundStyle(Color.ink)
                                .padding(.horizontal, 8).padding(.vertical, 2)
                                .background(Color(hex: "D8F3ED"), in: RoundedRectangle(cornerRadius: 10))
                        }
                    }
                    Text(card.detail).font(.perek(.body)).foregroundStyle(Color.ink)
                        .lineSpacing(3)
                }
                .padding(12).frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
            }
        }
        .multilineTextAlignment(.leading)
        .fixedSize(horizontal: false, vertical: true)
    }
}

/// What the card explains, as pictures joined by signs and numbers. The text of the card repeats it for VoiceOver.
private struct StudyArt: View {
    let pieces: [String]
    let ltr: Bool

    private var height: CGFloat {
        if pieces.count == 1, !pieces[0].hasPrefix("object_") { return 136 }
        switch pieces.filter(StudyText.Card.isPicture).count {
        case ...2: return 80
        case 3: return 62
        case 4: return 50
        default: return 38
        }
    }

    var body: some View {
        Group {
            if pieces.count == 1, StudyText.Card.isPicture(pieces[0]) {
                Art(pieces[0]).frame(maxHeight: height)
            } else {
                CenteredWrap(hSpacing: 6, vSpacing: 4) {
                    ForEach(Array(pieces.enumerated()), id: \.offset) { _, piece in
                        if StudyText.Card.isPicture(piece), let size = Art.load(piece)?.size {
                            let width = min(height * size.width / size.height, 116)
                            Art(piece).frame(width: width, height: width * size.height / size.width)
                        } else {
                            Text(piece).font(.perek(.title2, .bold)).foregroundStyle(Color.ink)
                        }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity).padding(.bottom, 4)
        .environment(\.layoutDirection, ltr ? .leftToRight : .rightToLeft)
        .accessibilityHidden(true)
    }
}

private struct StudyRegions: View {
    let names, details: [String]
    let index: Int
    static let colors = ["FFEDC1", "FFD997", "FFBC86", "F8D9B4", "E5EDB6",
                         "C2E7B2", "9ADCC8", "76C4B0", "16786B", "0D514B"]

    var body: some View {
        let shade = index * (Self.colors.count - 1) / (names.count - 1)
        VStack(spacing: 5) {
            HStack(spacing: 6) {
                Text(String(index + 1)).font(.perek(.subheadline, .bold))
                    .foregroundStyle(Color.ink).padding(4).background(.white, in: Circle())
                Text(names[index]).font(.perek(.headline))
            }
            if details.indices.contains(index) { Text(details[index]).font(.perek(.callout)) }
            if index + 1 < names.count {
                StudyRegions(names: names, details: details, index: index + 1)
            }
        }
        .foregroundStyle(shade >= 8 ? Color.white : Color.ink)
        .padding(.vertical, 6).padding(.horizontal, 5).frame(maxWidth: .infinity)
        .background(Color(hex: Self.colors[shade]), in: RoundedRectangle(cornerRadius: 16))
    }
}

private struct StudyCities: View {
    var body: some View {
        RefugeDrawing()
            .aspectRatio(1000.0 / 1200, contentMode: .fit)
            .overlay {
                GeometryReader { geo in
                    let width = geo.size.width
                    ForEach(VisualLibrary.shared.cities, id: \.name) { city in
                        let x = city.x / 1000 * width
                        let y = city.y / 1200 * geo.size.height
                        let side: CGFloat = city.west ? -1 : 1
                        let bar = width * 0.07
                        Rectangle().fill(Color.tealGame)
                            .frame(width: bar, height: 3)
                            .position(x: x + side * bar / 2, y: y)
                        Circle().fill(Color.tealGame)
                            .overlay(Circle().stroke(.white, lineWidth: 2))
                            .frame(width: width * 0.032, height: width * 0.032)
                            .position(x: x, y: y)
                        Text(city.name).font(.perek(.headline)).lineLimit(1).minimumScaleFactor(0.5)
                            .foregroundStyle(.white)
                            .frame(width: width * 0.22, height: width * 0.102)
                            .background(Color.tealGame, in: Capsule())
                            .accessibilityLabel("\(city.name) · \(city.clue)")
                            .position(x: x + side * width * 0.145, y: y)
                    }
                }
            }
            .environment(\.layoutDirection, .leftToRight)
    }
}

private struct StudyCourt: View {
    private let gates = VisualLibrary.shared.temple

    var body: some View {
        VStack(spacing: 6) {
            CourtDrawing()
                .aspectRatio(720.0 / 450, contentMode: .fit)
                .overlay {
                    GeometryReader { geo in
                        let map = GateProjection(size: geo.size, temple: true, labels: true)
                        ForEach(gates.indices, id: \.self) { index in
                            number(index).position(map.point(index)).accessibilityHidden(true)
                        }
                    }
                }
                .environment(\.layoutDirection, .leftToRight)
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 128), alignment: .top)], spacing: 12) {
                ForEach(["NORTH", "SOUTH", "EAST", "WEST"], id: \.self) { wall in
                    VStack(alignment: .leading, spacing: 5) {
                        let horizontal = wall == "NORTH" || wall == "SOUTH"
                        Text(VisitMap.walls[wall]! + (horizontal ? " · ממערב למזרח" : " · מצפון לדרום"))
                            .font(.perek(.caption, .bold)).foregroundStyle(Color.brown)
                        ForEach(gates.indices.filter { gates[$0].wall == wall }, id: \.self) { index in
                            HStack(spacing: 4) {
                                number(index)
                                VStack(spacing: 0) {
                                    Text(gates[index].name).font(.perek(.subheadline, .bold))
                                    if let alias = gates[index].alias {
                                        Text(alias).font(.perek(.subheadline)).foregroundStyle(Color.tealGame)
                                    }
                                }
                            }.accessibilityElement(children: .combine)
                        }
                    }
                }
            }
        }
        .padding(8)
        .background(Color(hex: "F9EBD0"), in: RoundedRectangle(cornerRadius: 18))
    }

    private func number(_ index: Int) -> some View {
        Text(String(index + 1)).font(.perek(.subheadline, .bold)).lineLimit(1).minimumScaleFactor(0.5)
            .foregroundStyle(.white).frame(width: 24, height: 24).background(Color.tealGame, in: Circle())
    }
}
