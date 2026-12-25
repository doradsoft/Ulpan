import SwiftUI

/// Where a picture is in the square of a scene: the middle `x`, the bottom `foot` and the `height`, as parts of the square. `sx` and `sy` stretch it. Keep everything here in sync with Compose.
struct OppositePose {
    let x: CGFloat, foot: CGFloat, height: CGFloat, sx: CGFloat, sy: CGFloat, alpha: CGFloat, turn: CGFloat

    init(_ x: CGFloat, _ foot: CGFloat, _ height: CGFloat, sx: CGFloat = 1, sy: CGFloat = 1, alpha: CGFloat = 1, turn: CGFloat = 0) {
        self.x = x
        self.foot = foot
        self.height = height
        self.sx = sx
        self.sy = sy
        self.alpha = alpha
        self.turn = turn
    }
}

/// A picture that goes from one pose to the other while the scene turns into its opposite.
struct OppositeLayer {
    let picture: String, from: OppositePose, to: OppositePose

    init(_ picture: String, _ from: OppositePose, _ to: OppositePose? = nil) {
        self.picture = picture
        self.from = from
        self.to = to ?? from
    }
}

/// The sky from its top to its bottom, and the floor.
struct OppositeLook {
    let top: String, bottom: String, floor: String

    init(_ top: String, _ bottom: String, _ floor: String) {
        self.top = top
        self.bottom = bottom
        self.floor = floor
    }
}

/// A scene that shows `a`, and that a finger turns into `b` by moving along `axis`.
struct OppositeScene {
    let a: String, b: String, from: OppositeLook, to: OppositeLook, axis: CGVector, layers: [OppositeLayer]
}

enum OppositeView: CaseIterable {
    case big, day, open, full, hot, happy, up, long, heavy, fast, wet, new, strong

    static let easy: [OppositeView] = [.big, .day, .open, .full, .hot, .happy, .up], further: [OppositeView] = [.long, .heavy, .fast, .wet, .new, .strong]

    var pair: OppositePair { OppositePair(scene.a, scene.b, self) }

    var scene: OppositeScene {
        switch self {
        case .big:
            OppositeScene(a: "גדול", b: "קטן", from: OppositeLook("A9DDF5", "E8F8FE", "8CC66B"), to: OppositeLook("A9DDF5", "E8F8FE", "8CC66B"), axis: CGVector(dx: 0, dy: 1), layers: [
                OppositeLayer("elephant", OppositePose(0.42, 0.92, 0.8), OppositePose(0.42, 0.92, 0.18)),
                OppositeLayer("mouse", OppositePose(0.9, 0.94, 0.13)),
            ])
        case .day:
            OppositeScene(a: "יום", b: "לילה", from: OppositeLook("8AD4F7", "E3F6FD", "8CC66B"), to: OppositeLook("1B2550", "46558F", "3F6B4E"), axis: CGVector(dx: 0, dy: 1), layers: [
                OppositeLayer("stars", OppositePose(0.5, 0.62, 0.6, alpha: 0), OppositePose(0.5, 0.62, 0.6)),
                OppositeLayer("sun", OppositePose(0.76, 0.34, 0.28), OppositePose(0.76, 0.95, 0.28, alpha: 0)),
                OppositeLayer("moon", OppositePose(0.24, -0.1, 0.26, alpha: 0), OppositePose(0.24, 0.34, 0.26)),
                OppositeLayer("house", OppositePose(0.5, 0.93, 0.52)),
            ])
        case .open:
            OppositeScene(a: "פתוח", b: "סגור", from: OppositeLook("F6E3C8", "FBF1E0", "C98B5A"), to: OppositeLook("F6E3C8", "FBF1E0", "C98B5A"), axis: CGVector(dx: 1, dy: 0), layers: [
                OppositeLayer("door_room", OppositePose(0.5, 0.95, 0.9)),
                OppositeLayer("door_leaf", OppositePose(0.266, 0.95, 0.857, sx: 0.16), OppositePose(0.5, 0.95, 0.857)),
            ])
        case .full:
            OppositeScene(a: "מלא", b: "ריק", from: OppositeLook("FFE9C2", "FFF6E3", "E3B778"), to: OppositeLook("FFE9C2", "FFF6E3", "E3B778"), axis: CGVector(dx: 0, dy: -1), layers: [
                OppositeLayer("glass_back", OppositePose(0.5, 0.95, 0.704)),
                OppositeLayer("glass_juice", OppositePose(0.5, 0.92, 0.62), OppositePose(0.5, 0.92, 0.62, sy: 0.03)),
                OppositeLayer("glass_front", OppositePose(0.5, 0.95, 0.86)),
            ])
        case .hot:
            OppositeScene(a: "חם", b: "קר", from: OppositeLook("FFC46B", "FFECC0", "F0C98A"), to: OppositeLook("8FB6D9", "E9F3FA", "F7FBFE"), axis: CGVector(dx: 0, dy: 1), layers: [
                OppositeLayer("sun", OppositePose(0.13, 0.27, 0.24), OppositePose(0.13, 0.27, 0.24, alpha: 0)),
                OppositeLayer("snow_cloud", OppositePose(0.14, 0.28, 0.24, alpha: 0), OppositePose(0.14, 0.28, 0.24)),
                OppositeLayer("child", OppositePose(0.46, 0.98, 0.88)),
                OppositeLayer("child_cold", OppositePose(0.46, 0.98, 0.88, alpha: 0), OppositePose(0.46, 0.98, 0.88)),
                OppositeLayer("child_hot", OppositePose(0.46, 0.98, 0.88), OppositePose(0.46, 0.98, 0.88, alpha: 0)),
                OppositeLayer("thermo_back", OppositePose(0.87, 0.93, 0.7)),
                OppositeLayer("thermo_red", OppositePose(0.87, 0.79, 0.5), OppositePose(0.87, 0.79, 0.5, sy: 0.15)),
            ])
        case .happy:
            OppositeScene(a: "שמח", b: "עצוב", from: OppositeLook("A9DDF5", "FFF3D0", "8CC66B"), to: OppositeLook("8A97AB", "C9D2DC", "7C9A78"), axis: CGVector(dx: 1, dy: 0), layers: [
                OppositeLayer("sun", OppositePose(0.14, 0.27, 0.24), OppositePose(0.14, 0.27, 0.24, alpha: 0)),
                OppositeLayer("rain_cloud", OppositePose(0.14, 0.28, 0.24, alpha: 0), OppositePose(0.14, 0.28, 0.24)),
                OppositeLayer("kid_girl_sad", OppositePose(0.42, 0.95, 0.8)),
                OppositeLayer("kid_girl", OppositePose(0.42, 0.95, 0.8), OppositePose(0.42, 0.95, 0.8, alpha: 0)),
                OppositeLayer("teddy", OppositePose(0.76, 0.95, 0.36), OppositePose(1.5, 0.95, 0.36, alpha: 0)),
            ])
        case .up:
            OppositeScene(a: "למעלה", b: "למטה", from: OppositeLook("8AD4F7", "E3F6FD", "8CC66B"), to: OppositeLook("8AD4F7", "E3F6FD", "8CC66B"), axis: CGVector(dx: 0, dy: 1), layers: [
                OppositeLayer("cloud", OppositePose(0.18, 0.3, 0.2)),
                OppositeLayer("tree_green", OppositePose(0.84, 0.95, 0.62)),
                OppositeLayer("balloon", OppositePose(0.48, 0.44, 0.4), OppositePose(0.48, 0.96, 0.4)),
            ])
        case .long:
            OppositeScene(a: "ארוך", b: "קצר", from: OppositeLook("E7F1FB", "FFFFFF", "C98B5A"), to: OppositeLook("E7F1FB", "FFFFFF", "C98B5A"), axis: CGVector(dx: -1, dy: 0), layers: [
                OppositeLayer("pencil_end", OppositePose(0.172, 0.608, 0.176)),
                OppositeLayer("pencil_body", OppositePose(0.484, 0.6, 0.16), OppositePose(0.273, 0.6, 0.16, sx: 0.12)),
                OppositeLayer("pencil_tip", OppositePose(0.812, 0.6, 0.16), OppositePose(0.39, 0.6, 0.16)),
            ])
        case .heavy:
            OppositeScene(a: "כבד", b: "קל", from: OppositeLook("F3E4F7", "FFFFFF", "C98B5A"), to: OppositeLook("F3E4F7", "FFFFFF", "C98B5A"), axis: CGVector(dx: 0, dy: -1), layers: [
                OppositeLayer("scale_plate", OppositePose(0.5, 0.56, 0.08), OppositePose(0.5, 0.5, 0.08)),
                OppositeLayer("scale_base", OppositePose(0.5, 0.95, 0.42)),
                OppositeLayer("needle", OppositePose(0.5, 0.889, 0.2, turn: 110), OppositePose(0.5, 0.889, 0.2, turn: -100)),
                OppositeLayer("stone", OppositePose(0.5, 0.51, 0.4), OppositePose(0.5, 0.45, 0.4, alpha: 0)),
                OppositeLayer("feather", OppositePose(0.5, 0.49, 0.26, alpha: 0), OppositePose(0.5, 0.43, 0.26)),
            ])
        case .fast:
            OppositeScene(a: "מהיר", b: "איטי", from: OppositeLook("8AD4F7", "E3F6FD", "8D97A3"), to: OppositeLook("8AD4F7", "E3F6FD", "8D97A3"), axis: CGVector(dx: -1, dy: 0), layers: [
                OppositeLayer("speed_lines", OppositePose(0.84, 0.8, 0.26), OppositePose(1.1, 0.8, 0.26, alpha: 0)),
                OppositeLayer("car", OppositePose(0.4, 0.88, 0.38)),
                OppositeLayer("gauge", OppositePose(0.5, 0.36, 0.3)),
                OppositeLayer("needle", OppositePose(0.5, 0.46, 0.3, turn: 62), OppositePose(0.5, 0.46, 0.3, turn: -62)),
            ])
        case .wet:
            OppositeScene(a: "רטוב", b: "יבש", from: OppositeLook("8A97AB", "C9D2DC", "8CC66B"), to: OppositeLook("8AD4F7", "E3F6FD", "8CC66B"), axis: CGVector(dx: 1, dy: 0), layers: [
                OppositeLayer("rain_cloud", OppositePose(0.14, 0.26, 0.24), OppositePose(0.14, 0.26, 0.24, alpha: 0)),
                OppositeLayer("sun", OppositePose(0.86, 0.26, 0.24, alpha: 0), OppositePose(0.86, 0.26, 0.24)),
                OppositeLayer("puddle", OppositePose(0.5, 0.98, 0.1), OppositePose(0.5, 0.98, 0.1, sx: 0.1, alpha: 0)),
                OppositeLayer("garment_shirt", OppositePose(0.5, 0.84, 0.62)),
                OppositeLayer("rope_line", OppositePose(0.5, 0.33, 0.12)),
                OppositeLayer("drops", OppositePose(0.5, 0.88, 0.56), OppositePose(0.5, 1.06, 0.56, alpha: 0)),
            ])
        case .new:
            OppositeScene(a: "חדש", b: "ישן", from: OppositeLook("FFE7A0", "FFF8DF", "E3B778"), to: OppositeLook("B9AE9B", "E3DCCE", "A58C6B"), axis: CGVector(dx: 0, dy: 1), layers: [
                OppositeLayer("teddy", OppositePose(0.5, 0.95, 0.84)),
                OppositeLayer("patches", OppositePose(0.5, 0.95, 0.84, alpha: 0), OppositePose(0.5, 0.95, 0.84)),
                OppositeLayer("sparkles", OppositePose(0.84, 0.46, 0.34), OppositePose(0.84, 0.46, 0.34, alpha: 0)),
            ])
        case .strong:
            OppositeScene(a: "חזק", b: "חלש", from: OppositeLook("FFD9A8", "FFF3E0", "B98A5E"), to: OppositeLook("D5DBE3", "F1F4F7", "B98A5E"), axis: CGVector(dx: 0, dy: 1), layers: [
                // The bar rests on the shoulders, behind the head.
                OppositeLayer("barbell", OppositePose(0.5, 0.55, 0.17), OppositePose(0.5, 0.98, 0.17)),
                OppositeLayer("kid_boy_lift", OppositePose(0.5, 0.95, 0.66), OppositePose(0.5, 0.95, 0.66, alpha: 0)),
                OppositeLayer("kid_boy", OppositePose(0.5, 0.95, 0.66, alpha: 0), OppositePose(0.5, 0.95, 0.66)),
            ])
        }
    }
}

/// Two opposite words, with a scene when they can be seen.
struct OppositePair {
    let a: String, b: String, view: OppositeView?

    init(_ a: String, _ b: String, _ view: OppositeView? = nil) {
        self.a = a
        self.b = b
        self.view = view
    }

    static let traits = [OppositePair("נדיב", "קמצן"), OppositePair("עניו", "גאוותן"), OppositePair("חרוץ", "עצלן"), OppositePair("גלוי", "נסתר"), OppositePair("זמני", "קבוע"), OppositePair("מוקדם", "מאוחר"), OppositePair("אמיץ", "פחדן"), OppositePair("עמוק", "רדוד")]
    static let ideas = [OppositePair("מופשט", "מוחשי"), OppositePair("יזום", "אקראי"), OppositePair("קבוע", "ארעי"), OppositePair("מתון", "קיצוני"), OppositePair("נדיר", "שכיח"), OppositePair("מפורש", "מרומז"), OppositePair("אובייקטיבי", "סובייקטיבי"), OppositePair("אופטימי", "פסימי")]
}

/// A part of a story, and the word after it with its opposite.
struct OppositeBit {
    let text: String, from: String, to: String
}

/// A story that turns into its opposite word by word.
enum OppositeStory: CaseIterable {
    case neighbor, builder, king, idea, meeting, stand, forecast

    var deep: Bool { [.idea, .meeting, .stand, .forecast].contains(self) }
    var bits: [OppositeBit] {
        switch self {
        case .neighbor: [OppositeBit(text: "השכן", from: "הנדיב", to: "הקמצן"), OppositeBit(text: "הגיע", from: "מוקדם", to: "מאוחר"), OppositeBit(text: "עם פתק", from: "גלוי", to: "נסתר")]
        case .builder: [OppositeBit(text: "הילד", from: "החרוץ", to: "העצלן"), OppositeBit(text: "בנה ארון", from: "קבוע", to: "זמני"), OppositeBit(text: "עם שלט", from: "גדול", to: "קטן")]
        case .king: [OppositeBit(text: "המלך", from: "העניו", to: "הגאוותן"), OppositeBit(text: "רכב", from: "לאט", to: "מהר"), OppositeBit(text: "אל שער", from: "פתוח", to: "סגור")]
        case .idea: [OppositeBit(text: "הרעיון", from: "מופשט", to: "מוחשי"), OppositeBit(text: "והדוגמה", from: "נדירה", to: "שכיחה")]
        case .meeting: [OppositeBit(text: "הפגישה", from: "יזומה", to: "אקראית"), OppositeBit(text: "והמשרד", from: "ארעי", to: "קבוע")]
        case .stand: [OppositeBit(text: "העמדה", from: "מתונה", to: "קיצונית"), OppositeBit(text: "וההסבר", from: "מפורש", to: "מרומז")]
        case .forecast: [OppositeBit(text: "הדעה", from: "אובייקטיבית", to: "סובייקטיבית"), OppositeBit(text: "והתחזית", from: "אופטימית", to: "פסימית")]
        }
    }
}

/// A finger turns the picture into its opposite, and the word turns with it. `back` starts from the second word.
struct OppositeTurn {
    static let question = "הופכים את התמונה"

    let view: OppositeView, back: Bool
    /// How much of the way is done.
    private(set) var part: CGFloat = 0

    init(_ view: OppositeView, back: Bool) {
        self.view = view
        self.back = back
    }

    var from: String { back ? view.scene.b : view.scene.a }
    var to: String { back ? view.scene.a : view.scene.b }

    /// Turns the scene by a part of the way, and tells whether it is all the way there.
    mutating func turn(_ by: CGFloat) -> Bool {
        part = min(1, max(0, part + by))
        guard part >= 0.97 else { return false }
        part = 1
        return true
    }
}

/// One card of a pair.
struct OppositeSide: Hashable {
    let pair: Int, second: Bool
}

/// Cards that are put on their opposites. A pair that was found becomes one card with two halves.
struct OppositeMirror {
    static let question = "איפה ההפך?", done = "הפוך על הפוך!", miss = "זה לא ההפך"

    let pairs: [OppositePair], cards: [OppositeSide]
    private(set) var found = [Int]()

    init(_ pairs: [OppositePair]) {
        self.pairs = pairs
        cards = pairs.indices.flatMap { [OppositeSide(pair: $0, second: false), OppositeSide(pair: $0, second: true)] }.shuffled()
    }

    func name(_ side: OppositeSide) -> String { side.second ? pairs[side.pair].b : pairs[side.pair].a }

    mutating func put(_ card: Int, onto other: Int) -> Bool? {
        let pair = cards[card].pair
        guard card != other, !found.contains(pair), !found.contains(cards[other].pair) else { return nil }
        guard cards[other].pair == pair else { return false }
        found.append(pair)
        return found.count == pairs.count ? true : nil
    }
}

/// What is asked and said around a story.
struct OppositeTale {
    let question: String, source: String, done: String, miss: String
}

/// A story whose marked words wait for the right ones out of `words`.
struct OppositeTelling {
    static let opposites = OppositeTale(question: "הופכים את הסיפור", source: "שמים על כל מילה מודגשת את ההפך שלה", done: "הסיפור התהפך!", miss: OppositeMirror.miss)

    let tale: OppositeTale, bits: [OppositeBit], words: [String]
    private(set) var turned = Set<Int>()

    init(_ tale: OppositeTale, bits: [OppositeBit], spare: [String]) {
        self.tale = tale
        self.bits = bits
        words = (bits.map(\.to) + spare).shuffled()
    }

    init(_ story: OppositeStory) {
        let bits = story.bits, others = OppositeStory.allCases.filter { $0 != story && $0.deep == story.deep }.flatMap(\.bits).map(\.to).filter { word in !bits.contains { $0.to == word || $0.from == word } }
        self.init(Self.opposites, bits: bits, spare: Array(others.shuffled().prefix(story.deep ? 2 : 1)))
    }

    func used(_ word: Int) -> Bool { turned.contains { bits[$0].to == words[word] } }

    mutating func put(_ word: Int, on bit: Int) -> Bool? {
        guard !turned.contains(bit), !used(word) else { return nil }
        guard bits[bit].to == words[word] else { return false }
        turned.insert(bit)
        return turned.count == bits.count ? true : nil
    }
}

enum OppositeTask {
    case turn(OppositeTurn), mirror(OppositeMirror), story(OppositeTelling)

    var key: String {
        switch self {
        case .turn(let round): "\(round.view)\(round.back)"
        case .mirror(let round): round.cards.map(round.name).joined(separator: ",")
        case .story(let round): "\(round.bits[0].text)\(round.words)"
        }
    }

    static func deal(level: Level) -> [OppositeTask] {
        func turn(_ view: OppositeView) -> OppositeTask { .turn(OppositeTurn(view, back: Bool.random())) }
        func mirror(_ views: [OppositeView]) -> OppositeTask { .mirror(OppositeMirror(views.map(\.pair))) }
        switch level {
        case .baby:
            let views = OppositeView.easy.shuffled()
            return views[0..<4].map(turn) + [mirror(Array(views[4..<6]))]
        case .little:
            let views = OppositeView.further.shuffled()
            return [turn(views[0]), mirror(Array(views[2..<5])), turn(views[1]), mirror([views[0], views[1], views[5]])]
        case .big, .teen:
            let words = (level == .big ? OppositePair.traits : OppositePair.ideas).shuffled(), stories = OppositeStory.allCases.filter { $0.deep == (level == .teen) }.shuffled()
            return [.mirror(OppositeMirror(Array(words[0..<4]))), .story(OppositeTelling(stories[0])), .mirror(OppositeMirror(Array(words[4...]))), .story(OppositeTelling(stories[1]))]
        }
    }
}

struct OppositesGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [OppositeTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "OPPOSITES:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    OppositeTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: OppositeTask) -> some View {
        switch task {
        case .turn(let round): OppositeTurnBoard(s: s, round: round, total: rounds.count)
        case .mirror(let round): OppositeMirrorBoard(s: s, round: round, total: rounds.count)
        case .story(let round): OppositeStoryBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

private let glow = Color(hex: "FFC23C")

// MARK: - The scene

/// The scene at a `part` of the way from its first word to its second one.
private struct OppositeDrawing: View, Animatable {
    let scene: OppositeScene
    var part: CGFloat

    var animatableData: CGFloat {
        get { part }
        set { part = newValue }
    }

    var body: some View {
        Canvas { ctx, size in
            func between(_ from: CGFloat, _ to: CGFloat) -> CGFloat { from + (to - from) * part }
            // The second look fades in over the first one.
            for (look, alpha) in [(scene.from, 1), (scene.to, min(1, max(0, part)))] {
                var layer = ctx
                layer.opacity = Double(alpha)
                layer.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: look.top), Color(hex: look.bottom)]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height)))
                layer.fill(Path(CGRect(x: 0, y: size.height * 0.82, width: size.width, height: size.height * 0.18)), with: .color(Color(hex: look.floor)))
            }
            let square = min(size.width, size.height), left = (size.width - square) / 2, above = size.height - square
            for piece in scene.layers {
                let alpha = between(piece.from.alpha, piece.to.alpha)
                guard alpha > 0, let image = Art.load("object_\(piece.picture)") else { continue }
                let height = square * between(piece.from.height, piece.to.height)
                let width = height * image.size.width / max(1, image.size.height) * between(piece.from.sx, piece.to.sx), tall = height * between(piece.from.sy, piece.to.sy)
                var layer = ctx
                layer.opacity = Double(min(1, alpha))
                layer.translateBy(x: left + square * between(piece.from.x, piece.to.x), y: above + square * between(piece.from.foot, piece.to.foot) - tall / 2)
                layer.rotate(by: .degrees(Double(between(piece.from.turn, piece.to.turn))))
                layer.draw(Image(uiImage: image), in: CGRect(x: -width / 2, y: -tall / 2, width: max(1, width), height: max(1, tall)))
            }
        }
    }
}

/// A word that turns around into another one.
private struct OppositeFlip<Front: View, Back: View>: View, Animatable {
    var part: CGFloat
    @ViewBuilder let front: () -> Front
    @ViewBuilder let back: () -> Back

    var animatableData: CGFloat {
        get { part }
        set { part = newValue }
    }

    var body: some View {
        ZStack { if part > 0.5 { back() } else { front() } }
            .rotation3DEffect(.degrees(Double(part > 0.5 ? part - 1 : part) * 180), axis: (x: 1, y: 0, z: 0), perspective: 0.3)
    }
}

private struct OppositeTurnBoard: View {
    @ObservedObject var s: GameSession
    @State var round: OppositeTurn
    let total: Int
    @State private var last = CGSize.zero

    var body: some View {
        let done: CGFloat = s.solved ? 1 : round.part, axis = round.view.scene.axis, sign: CGFloat = round.back ? -1 : 1, dx = axis.dx * sign, dy = axis.dy * sign
        VStack(spacing: 10) {
            GeometryReader { area in
                let square = max(1, min(area.size.width, area.size.height))
                let movement = DragGesture(minimumDistance: 4).onChanged { move in
                    let step = CGSize(width: move.translation.width - last.width, height: move.translation.height - last.height)
                    last = move.translation
                    turn((step.width * dx + step.height * dy) / (square * 0.6))
                }.onEnded { _ in last = .zero }
                Button { withAnimation(.spring(response: 0.4, dampingFraction: 0.7)) { turn(0.34) } } label: { OppositeDrawing(scene: round.view.scene, part: round.back ? 1 - done : done) }
                    .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(round.from) })).accessibilityLabel(round.from).accessibilityIdentifier("scene")
                    .teaches("scene", !s.solved) { size in
                        let middle = CGPoint(x: size.width / 2, y: size.height / 2), far = square * 0.25
                        return [CGPoint(x: middle.x - dx * far, y: middle.y - dy * far), CGPoint(x: middle.x + dx * far, y: middle.y + dy * far)]
                    }
                    .overlay {
                        if s.hint && !s.solved {
                            TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                                let way = CGFloat((moment(time.date) * 0.7).truncatingRemainder(dividingBy: 1)) - 0.5
                                art("hand").frame(width: square * 0.2, height: square * 0.2).opacity(Double(1 - abs(way) * 1.2)).offset(x: dx * way * square * 0.5, y: dy * way * square * 0.5)
                            }
                            .allowsHitTesting(false).accessibilityHidden(true)
                        }
                    }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            // The first word is at the right, and the second one turns around with the picture.
            HStack(spacing: 12) {
                OppositeFlip(part: done) { plate("?", Color(hex: "F1E6D0")) } back: { word(round.to, Color(hex: "DDF0D3")) }
                label("↔", 34).accessibilityHidden(true)
                word(round.from, .white)
            }
            .frame(height: 84)
        }
        .onAppear { s.begin(total: total, question: OppositeTurn.question, source: "גוררים את התמונה או מקישים עליה", hint: true, narration: [say(round.from)]) }
    }

    private func plate(_ text: String, _ color: Color) -> some View { label(text, 32).lineLimit(1).frame(maxWidth: 280, maxHeight: .infinity).background(color, in: RoundedRectangle(cornerRadius: 20)) }

    private func word(_ text: String, _ color: Color) -> some View {
        Button { s.reader.preview(text) } label: { plate(text, color) }.buttonStyle(AnswerStyle(preview: { s.reader.preview(text) })).accessibilityLabel(text)
    }

    private func turn(_ by: CGFloat) {
        guard !s.solved, round.part < 1 else { return }
        s.dismissHint()
        if round.turn(by) { s.answer(true, completionName: round.to, missName: round.to) }
    }
}

// MARK: - The pairs

private struct OppositeMirrorBoard: View {
    @ObservedObject var s: GameSession
    @State var round: OppositeMirror
    let total: Int
    @State private var picked: Int?
    @State private var held: Int?
    @State private var over: Int?
    @State private var missed: Int?
    @State private var drag = CGSize.zero
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var gone: [Int] { s.solved ? Array(round.pairs.indices) : round.found }
    private var pictured: Bool { round.pairs.allSatisfy { $0.view != nil } }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let count = round.cards.count, columns = area.size.width < 620 ? 2 : count == 6 ? 3 : 4
                VStack(spacing: 8) {
                    ForEach(Array(stride(from: 0, to: count, by: columns)), id: \.self) { first in
                        HStack(spacing: 8) { ForEach(Array((first..<min(first + columns, count)).reversed()), id: \.self) { card($0) } }.zIndex(held.map { $0 / columns * columns == first } == true ? 1 : 0)
                    }
                }
            }
            .zIndex(1)
            HStack(spacing: 8) {
                ForEach(Array(round.pairs.indices.reversed()), id: \.self) { i in
                    let pair = gone.indices.contains(i) ? gone[i] : nil
                    HStack(spacing: 0) {
                        if let pair {
                            ForEach([true, false], id: \.self) { second in
                                let side = OppositeSide(pair: pair, second: second)
                                Button { s.reader.preview(round.name(side)) } label: { face(side, 15).background(Color(hex: second ? "D9ECFB" : "FFF0C2")) }
                                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.name(side)) })).accessibilityLabel(round.name(side))
                            }
                        }
                    }
                    .frame(maxWidth: 230).frame(height: pictured ? 92 : 64).background(Color(hex: "F1E6D0")).clipShape(RoundedRectangle(cornerRadius: 16))
                    .rotation3DEffect(.degrees(pair == nil ? 0 : 360), axis: (x: 0, y: 1, z: 0), perspective: 0.3).animation(.easeInOut(duration: 0.7), value: pair)
                }
            }
        }
        .coordinateSpace(name: "mirror")
        .onAppear {
            s.begin(total: total, question: OppositeMirror.question, source: "שמים כרטיס על ההפך שלו", hint: true)
            s.onNumber = { if round.cards.indices.contains($0) { tap($0) } }
        }
    }

    private func face(_ side: OppositeSide, _ size: CGFloat) -> some View {
        VStack(spacing: 2) {
            if let view = round.pairs[side.pair].view { OppositeDrawing(scene: view.scene, part: side.second ? 1 : 0).clipShape(RoundedRectangle(cornerRadius: 12)) }
            label(round.name(side), size).lineLimit(1)
        }
        .padding(4).frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    @ViewBuilder private func card(_ i: Int) -> some View {
        let side = round.cards[i], name = round.name(side)
        if gone.contains(side.pair) {
            Color.clear.frame(maxWidth: .infinity, maxHeight: .infinity)
        } else {
            let shape = RoundedRectangle(cornerRadius: 18), next = round.pairs.indices.first { !gone.contains($0) }, bright = picked == i || over == i || (s.hint && side.pair == next)
            let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("mirror")).onChanged { move in
                if held != i {
                    s.pairs.lift()
                    s.reader.preview(name)
                }
                held = i
                drag = move.translation
                over = under(move.location, i)
                s.pairs.over("mirror", move.location, card: i)
            }.onEnded { move in
                held = nil
                drag = .zero
                over = nil
                if let other = under(move.location, i) { s.pairs.drop("mirror", move.location, card: i) { put(i, other) } }
            }
            Button { tap(i) } label: { face(side, 25).background(.white, in: shape).overlay(shape.strokeBorder(Color(hex: bright ? "E79D13" : "DFD5BF"), lineWidth: bright ? 5 : 2)) }
                .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(name) })).modifier(Placed(space: "mirror", card: Pairs.Card(key: i) { s.reader.preview(name) }) { frames[i] = $0 })
                .teaches("card", !s.solved, (0.5, 0.5), (0.5, 1.2)).scaleEffect(held == i ? 1.08 : 1).modifier(Shake(amount: missed == i ? shake : 0)).offset(held == i ? drag : .zero).zIndex(held == i ? 1 : 0).accessibilityLabel(name).accessibilityIdentifier("side-\(i)")
        }
    }

    private func under(_ point: CGPoint, _ card: Int) -> Int? { round.cards.indices.first { $0 != card && !gone.contains(round.cards[$0].pair) && frames[$0]?.contains(point) == true } }

    private func tap(_ card: Int) {
        if let first = picked, first != card {
            return s.reader.politely {
                s.reader.preview(round.name(round.cards[card]))
                put(first, card)
            }
        }
        picked = card
        s.reader.preview(round.name(round.cards[card]))
    }

    private func put(_ card: Int, _ other: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(card, onto: other)
        if result == false {
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? OppositeMirror.done : nil, missName: OppositeMirror.miss) }
    }
}

// MARK: - The story

struct OppositeStoryBoard: View {
    @ObservedObject var s: GameSession
    @State var round: OppositeTelling
    let total: Int
    @State private var picked: Int?
    @State private var over: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var waiting: OppositeBit? { round.bits.indices.first { !round.turned.contains($0) }.map { round.bits[$0] } }

    var body: some View {
        VStack(spacing: 12) {
            VStack(spacing: 0) {
                ForEach(round.bits.indices, id: \.self) { i in
                    let bit = round.bits[i]
                    HStack(spacing: 10) {
                        word(i)
                        Button { s.reader.preview(bit.text) } label: { label(bit.text, 28).lineLimit(1) }.buttonStyle(AnswerStyle(preview: { s.reader.preview(bit.text) })).accessibilityLabel(bit.text)
                    }
                    .frame(maxHeight: .infinity)
                }
            }
            .padding(16).frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(LinearGradient(colors: [Color(hex: "FFF6DC"), Color(hex: "FFE6B0")], startPoint: .top, endPoint: .bottom), in: RoundedRectangle(cornerRadius: 24))
            .overlay(RoundedRectangle(cornerRadius: 24).strokeBorder(Color(hex: "E0B65E"), lineWidth: 4).allowsHitTesting(false))
            .rotation3DEffect(.degrees(s.solved ? 360 : 0), axis: (x: 1, y: 0, z: 0), perspective: 0.3).animation(.easeInOut(duration: 1.1), value: s.solved)
            if !s.solved {
                PrayerHand(s: s, cards: Array(round.words.indices), height: 64, words: true, space: "story", name: { round.words[$0] }, shown: { !round.used($0) }, lit: { picked == $0 || (s.hint && waiting?.to == round.words[$0]) }, shake: { missed == $0 ? shake : 0 },
                           hover: { point in over = point.flatMap(under) }, drop: { word, point in if let bit = under(point) { put(word, bit) } }, tap: { word in
                    picked = word
                    s.reader.preview(round.words[word])
                }) { word in label(round.words[word], 23).lineLimit(1) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "story")
        .onAppear { s.begin(total: total, question: round.tale.question, source: round.tale.source, hint: true, narration: round.bits.flatMap { [say($0.text), say($0.from)] }) }
    }

    private func word(_ i: Int) -> some View {
        let bit = round.bits[i], turned = s.solved || round.turned.contains(i), text = turned ? bit.to : bit.from
        return Button { if let picked, !turned { put(picked, i) } else { s.reader.preview(text) } } label: {
            OppositeFlip(part: turned ? 1 : 0) { plate(bit.from, over == i || (s.hint && waiting?.from == bit.from) ? glow : Color(hex: "D9ECFB")) } back: { plate(bit.to, Color(hex: "BFE3B4")) }.animation(.easeInOut(duration: 0.6), value: turned)
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(text) })).modifier(Placed(space: "story") { frames[i] = $0 }).accessibilityLabel(text).accessibilityIdentifier("bit-\(i)")
    }

    private func plate(_ text: String, _ color: Color) -> some View { label(text, 28).lineLimit(1).padding(.horizontal, 16).padding(.vertical, 12).background(color, in: RoundedRectangle(cornerRadius: 16)) }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func put(_ word: Int, _ bit: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(word, on: bit)
        if result == false {
            missed = word
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? round.tale.done : nil, missName: round.tale.miss) }
    }
}
