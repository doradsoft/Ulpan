import SwiftUI

// ספר יצירה, נוסח הגר״א ב׳ ג׳. For זשרס״ץ see רבנו בחיי on שמות ד׳ י׳.
struct ArticulationGroup: Decodable, Identifiable, Equatable {
    let id: Int
    let mnemonic, name: String
    let x, y: CGFloat

    static var all: [Self] { HebrewLessons.shared.articulation }
    static let question = "מהיכן הוגים את האותיות?"

    var letters: String {
        mnemonic.replacingOccurrences(of: "״", with: "")
            .replacingOccurrences(of: "ץ", with: "צ").replacingOccurrences(of: "ף", with: "פ")
    }

    var names: [Reading] { letters.map { HebrewLessons.shared.letters[String($0)]!.reading } }
    var spelling: Reading { .spelled(mnemonic, names: names) }
    var spokenLetters: String { names.map(\.text).joined(separator: ", ") }
    var place: String { name == "פה (שפתיים)" ? "שפתיים" : name }
    var explanation: String { "אותיות \(mnemonic) יוצאות מן ה\(place)" }

    // Coordinates in the source image are always physical, measured from the top left.
    static func profile(in size: CGSize) -> CGRect {
        let width = min(size.width, size.height * 4 / 3)
        let height = width * 3 / 4
        return CGRect(x: (size.width - width) / 2, y: (size.height - height) / 2,
                      width: width, height: height)
    }

    func pin(in rect: CGRect) -> CGPoint {
        CGPoint(x: rect.minX + x * rect.width, y: rect.minY + y * rect.height)
    }

    @MainActor func begin(_ session: GameSession, reading: Reading? = nil) {
        session.begin(total: Self.all.count, question: Self.question,
                      source: "על פי ספר יצירה, פרק ב׳", hint: true, narration: [reading ?? spelling])
        let stage = session.stage
        session.onNumber = { [weak session] index in
            guard let session, session.stage == stage, !session.solved, Self.all.indices.contains(index) else { return }
            session.answer(Self.all[index] == self)
        }
    }
}

struct ArticulationRound {
    let target: ArticulationGroup
    let promptText: String
    let promptReading: Reading
    let promptSpoken: String
    let buttonOrder: [ArticulationGroup]

    static func deal() -> [Self] {
        ArticulationGroup.all.shuffled().map { target in
            let buttons = ArticulationGroup.all.shuffled()
            let pick = Int.random(in: 0..<10)
            if pick < 4 {
                return Self(target: target, promptText: target.mnemonic, promptReading: target.spelling,
                            promptSpoken: target.spokenLetters, buttonOrder: buttons)
            }
            let models = HebrewLessons.shared.letters
            let chars = Array(target.letters)
            if pick < 7 {
                let ch = String(chars.randomElement()!)
                let name = models[ch]!.reading
                return Self(target: target, promptText: ch, promptReading: Reading(ch, name.ipa),
                            promptSpoken: name.text, buttonOrder: buttons)
            }
            let count = Bool.random() ? 2 : 3
            let subset = Array(chars.shuffled().prefix(count))
            let names = subset.map { models[String($0)]!.reading }
            let text = subset.map(String.init).joined(separator: " ")
            let spelling = Reading(text, names.map { $0.ipa.replacingOccurrences(of: " ", with: ",") }.joined(separator: " "))
            return Self(target: target, promptText: text, promptReading: spelling,
                        promptSpoken: names.map(\.text).joined(separator: ", "), buttonOrder: buttons)
        }
    }
}

struct ArticulationGame: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    @State private var rounds: [ArticulationRound] = []

    private var round: ArticulationRound? { rounds.indices.contains(s.stage) ? rounds[s.stage] : nil }
    private var target: ArticulationGroup { round?.target ?? ArticulationGroup.all[0] }
    private var places: [ArticulationGroup] { ArticulationGroup.all }
    private var buttons: [ArticulationGroup] { round?.buttonOrder ?? ArticulationGroup.all }

    var body: some View {
        GeometryReader { geo in
            let wide = geo.size.width >= 540 && geo.size.width >= geo.size.height
            let height = max(geo.size.height, wide ? 188 : 388)
            ScrollView {
                if wide && height < 304 {
                    HStack(spacing: 8) {
                        profile
                        VStack(spacing: 4) {
                            mnemonic(compact: true)
                            answerRows(gap: 4)
                        }
                        .frame(width: min(410, geo.size.width * 0.52))
                    }
                    .frame(height: height)
                } else if wide {
                    HStack(spacing: 12) {
                        profileWithGroup(compact: height < 350)
                        VStack(spacing: 8) {
                            ForEach(buttons) { answer($0, pin: false) }
                        }
                        .frame(width: min(320, max(208, geo.size.width * 0.30)))
                    }
                    .frame(height: height)
                } else {
                    VStack(spacing: 8) {
                        profileWithGroup(compact: height < 450)
                        answerRows(gap: 6)
                            .frame(maxWidth: 600)
                            .frame(height: min(190, height * 0.39))
                    }
                    .frame(height: height)
                }
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .onChange(of: s.stage, initial: true) { _, _ in
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "ARTICULATION",
                                               signature: { "\($0[0].target.id):\($0[0].promptText)" }) {
                    ArticulationRound.deal()
                }
            }
            if let current = round { current.target.begin(s, reading: current.promptReading) }
        }
    }

    private func profileWithGroup(compact: Bool) -> some View {
        VStack(spacing: compact ? 4 : 8) {
            mnemonic(compact: compact)
            profile
        }
    }

    private func answerRows(gap: CGFloat) -> some View {
        VStack(spacing: gap) {
            ForEach(0..<2) { row in
                HStack(spacing: 6) {
                    answer(buttons[2 * row], pin: false)
                    answer(buttons[2 * row + 1], pin: false)
                }
            }
            answer(buttons[4], pin: false)
        }
    }

    private var profile: some View {
        GeometryReader { geo in
            let rect = ArticulationGroup.profile(in: geo.size)
            let bounds = CGRect(origin: .zero, size: rect.size)
            ZStack(alignment: .topLeading) {
                Art("articulation_profile")
                    .frame(width: rect.width, height: rect.height)
                ForEach(places) { group in
                    answer(group, pin: true, diameter: min(40, max(24, rect.width * 0.08)))
                        .position(group.pin(in: bounds))
                }
            }
            .frame(width: rect.width, height: rect.height)
            .accessibilityElement(children: .contain)
            .accessibilityIdentifier("articulation-profile")
            .position(x: rect.midX, y: rect.midY)
        }
        .environment(\.layoutDirection, .leftToRight)
    }

    private func mnemonic(compact: Bool) -> some View {
        let spelling = s.solved ? target.spelling : (round?.promptReading ?? target.spelling)
        let spoken = s.solved ? target.spokenLetters : (round?.promptSpoken ?? target.spokenLetters)
        let size: CGFloat = s.solved ? 21 : compact ? 27 : 35
        var text = AttributedString(spelling.text)
        if let active = reader.highlight(for: spelling),
           let range = text.range(of: String(spelling.text[active.lowerBound])) {
            text[range].backgroundColor = Color(hex: "FFCA65")
            text[range].font = Font.system(size: size * 1.3, weight: .heavy)
        }
        if s.solved {
            text = AttributedString("אותיות ") + text + AttributedString(" יוצאות מן ה\(target.place)")
        }
        return Button { reader.read(spelling) } label: {
            HStack(spacing: 8) {
                if reader.soundOn { Image(systemName: "speaker.wave.2.fill").font(.body) }
                Text(text).font(.system(size: size, weight: .bold))
                    .lineLimit(s.solved ? 2 : 1).minimumScaleFactor(0.55)
                    .multilineTextAlignment(.center)
            }
            .foregroundStyle(Color.ink)
            .padding(.horizontal, 14)
            .frame(maxWidth: 410)
            .frame(height: compact ? 44 : 60)
            .background(Color(hex: "FFEDC1"), in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(Color(hex: "DFBB75")))
        }
        .buttonStyle(.plain)
        .disabled(!reader.soundOn)
        .accessibilityLabel(s.solved
            ? target.explanation.replacingOccurrences(of: target.mnemonic, with: target.spokenLetters)
            : spoken)
        .accessibilityIdentifier("articulation-mnemonic")
    }

    private func answer(_ group: ArticulationGroup, pin: Bool, diameter: CGFloat = 30) -> some View {
        let marked = group == target && (s.solved || s.hint)
        let gold = Color(hex: "FFD478")
        let fill = marked ? (s.solved ? Color.tealGame : gold) : Color.white
        let ink = marked && s.solved ? Color.white : Color.ink
        let bright = marked && (pin ? !s.solved : s.solved)
        let badge = Text(String(group.id)).font(.system(size: diameter * 0.55, weight: .heavy))
            .foregroundStyle(bright ? Color.ink : Color.white)
            .frame(width: diameter, height: diameter)
            .background(bright ? gold : Color.tealGame, in: Circle())
        return Button { s.onNumber?(group.id - 1) } label: {
            if pin {
                badge.overlay(Circle().stroke(marked ? gold : Color.white, lineWidth: marked ? 4 : 2))
                    .shadow(color: .black.opacity(0.35), radius: 2, y: 1)
                    .frame(width: 44, height: 44)
                    .contentShape(Circle())
            } else {
                HStack(spacing: 6) {
                    badge
                    Text(group.name).font(.title3.bold()).foregroundStyle(ink)
                        .lineLimit(1).minimumScaleFactor(0.58)
                        .frame(maxWidth: .infinity)
                }
                .padding(.horizontal, 9)
                .frame(maxWidth: .infinity, minHeight: 44, maxHeight: 64)
                .background(fill, in: RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14)
                    .stroke(marked ? Color.ink : Color(hex: "87BFB5"), lineWidth: marked ? 2 : 1))
            }
        }
        .buttonStyle(AnswerStyle { s.reader.preview(group.name) })
        .accessibilityLabel("\(group.id), \(group.name)")
        .accessibilityValue(marked ? (s.solved ? "נכון" : "רמז") : "")
        .accessibilityAddTraits(marked ? .isSelected : [])
        .accessibilityIdentifier("articulation-\(pin ? "pin" : "name")-\(group.id)")
        .disabled(s.solved)
    }
}
