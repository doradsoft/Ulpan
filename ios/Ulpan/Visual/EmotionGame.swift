import SwiftUI

/// The positions of one face, which move smoothly from one to another. Keep in sync with Compose.
struct Pose: Equatable {
    /// How high the brows are, and how their inner ends turn: -1 is angry and 1 is worried.
    var lift, tilt: CGFloat
    /// How far the eyes are open, and 1 when they are bent by a smile.
    var open, bend: CGFloat
    /// The corners of the mouth go up at 1, and `gape` opens it.
    var curve, gape: CGFloat
}

enum Brows: Int, CaseIterable {
    case flat, raised, angry, worried
    var shape: (lift: CGFloat, tilt: CGFloat) { [(0, 0), (1, 0.1), (-0.7, -1), (0.3, 1)][rawValue] }
}

enum Eyes: Int, CaseIterable {
    case open, wide, smiling, heavy
    var shape: (open: CGFloat, bend: CGFloat) { [(1, 0), (1.45, 0), (1, 1), (0.42, 0)][rawValue] }
}

enum Mouth: Int, CaseIterable {
    case smile, line, gentle, frown, round
    var shape: (curve: CGFloat, gape: CGFloat) { [(1, 0.25), (0, 0), (0.7, 0), (-0.9, 0), (0, 1)][rawValue] }
}

struct Face: Equatable {
    var brows: Brows
    var eyes: Eyes
    var mouth: Mouth

    var pose: Pose {
        Pose(lift: brows.shape.lift, tilt: brows.shape.tilt, open: eyes.shape.open, bend: eyes.shape.bend,
             curve: mouth.shape.curve, gape: mouth.shape.gape)
    }

    static func random() -> Face {
        Face(brows: Brows.allCases.randomElement()!, eyes: Eyes.allCases.randomElement()!, mouth: Mouth.allCases.randomElement()!)
    }
}

/// The first choice of every part draws the emotion, and the others show it as well.
struct Emotion: Equatable {
    let id, label, request: String
    let brows: [Brows]
    let eyes: [Eyes]
    let mouth: [Mouth]
    let story, picture: String
    /// How red the cheeks are.
    var blush = 0.0

    static func == (a: Emotion, b: Emotion) -> Bool { a.id == b.id }

    var face: Face { Face(brows: brows[0], eyes: eyes[0], mouth: mouth[0]) }
    /// How many parts do not show the emotion yet.
    func wrong(_ face: Face) -> [MoodPart] {
        MoodPart.allCases.filter { part in
            switch part {
            case .brows: !brows.contains(face.brows)
            case .eyes: !eyes.contains(face.eyes)
            case .mouth: !mouth.contains(face.mouth)
            }
        }
    }

    static let happy = Emotion(id: "happy", label: "שמח", request: "הראו פנים שמחות", brows: [.raised, .flat], eyes: [.smiling, .open, .wide],
                               mouth: [.smile, .gentle], story: "קיבלתי בלון", picture: "balloon")
    static let sad = Emotion(id: "sad", label: "עצוב", request: "הראו פנים עצובות", brows: [.worried], eyes: [.open, .heavy],
                             mouth: [.frown], story: "הגלידה שלי נפלה", picture: "icecream")
    static let angry = Emotion(id: "angry", label: "כועס", request: "הראו פנים כועסות", brows: [.angry], eyes: [.open, .wide, .heavy],
                               mouth: [.frown, .line], story: "הרסו לי את המגדל", picture: "castle")
    static let surprised = Emotion(id: "surprised", label: "מופתע", request: "הראו פנים מופתעות", brows: [.raised], eyes: [.wide, .open],
                                   mouth: [.round], story: "מתנה בשבילי!", picture: "gift")
    static let afraid = Emotion(id: "afraid", label: "מפחד", request: "הראו פנים מפוחדות", brows: [.worried], eyes: [.wide],
                                mouth: [.round, .frown], story: "שמעתי רעם חזק", picture: "storm")
    static let tired = Emotion(id: "tired", label: "עייף", request: "הראו פנים עייפות", brows: [.flat, .worried], eyes: [.heavy],
                               mouth: [.round, .line], story: "אני רוצה לישון", picture: "bed")
    static let worried = Emotion(id: "worried", label: "מודאג", request: "הראו פנים מודאגות", brows: [.worried], eyes: [.open, .wide],
                                 mouth: [.line, .frown], story: "מחר יש לי מבחן", picture: "pencil")
    static let disappointed = Emotion(id: "disappointed", label: "מאוכזב", request: "הראו פנים מאוכזבות", brows: [.worried], eyes: [.heavy],
                                      mouth: [.frown, .line], story: "הטיול בוטל בגלל הגשם", picture: "umbrella")
    static let proud = Emotion(id: "proud", label: "גאה", request: "הראו פנים גאות", brows: [.raised], eyes: [.open, .smiling],
                               mouth: [.gentle, .smile], story: "רכבתי לבד על אופניים", picture: "bicycle")
    static let frustrated = Emotion(id: "frustrated", label: "מתוסכל", request: "הראו פנים מתוסכלות", brows: [.angry], eyes: [.heavy],
                                    mouth: [.line, .frown], story: "הדגם שוב התפרק", picture: "rocket")
    static let calm = Emotion(id: "calm", label: "רגוע", request: "הראו פנים רגועות", brows: [.flat], eyes: [.smiling, .heavy, .open],
                              mouth: [.gentle], story: "אני יושב מול הים", picture: "beach")
    static let bored = Emotion(id: "bored", label: "משועמם", request: "הראו פנים משועממות", brows: [.flat, .worried], eyes: [.heavy],
                               mouth: [.line, .frown], story: "מחכים ומחכים בתור", picture: "clock")
    static let excited = Emotion(id: "excited", label: "מתרגש", request: "הראו פנים מתרגשות", brows: [.raised], eyes: [.wide],
                                 mouth: [.smile, .gentle, .round], story: "מחר יוצאים לטיול", picture: "suitcase")
    static let shy = Emotion(id: "shy", label: "מתבייש", request: "הראו פנים מתביישות", brows: [.worried], eyes: [.heavy],
                             mouth: [.gentle, .line], story: "אני צריך לדבר מול כולם", picture: "megaphone", blush: 1)
    static let embarrassed = Emotion(id: "embarrassed", label: "נבוך", request: "הראו פנים נבוכות", brows: [.raised, .worried], eyes: [.wide, .open],
                                     mouth: [.line], story: "יש לי חור בגרב", picture: "sock", blush: 1)
    static let grateful = Emotion(id: "grateful", label: "אסיר תודה", request: "הראו פנים של תודה", brows: [.flat, .raised, .worried],
                                  eyes: [.smiling, .open], mouth: [.smile, .gentle], story: "עזרו לי לסחוב את הסל", picture: "basket")
    static let jealous = Emotion(id: "jealous", label: "מקנא", request: "הראו פנים מקנאות", brows: [.angry, .worried], eyes: [.open, .heavy],
                                 mouth: [.line, .frown], story: "לחבר שלי יש עפיפון", picture: "kite")

    static let simple = [happy, sad, angry, surprised]
    static let every = simple + [afraid, tired, worried, disappointed, proud, frustrated, calm,
                                 bored, excited, shy, embarrassed, grateful, jealous]
}

enum MoodPart: Int, CaseIterable {
    case brows, eyes, mouth
    var name: String { ["הגבות", "העיניים", "הפה"][rawValue] }
}

/// A friend in trouble and the thing that helps.
struct Trouble {
    let id: String
    let emotion: Emotion
    let story, help: String
    var alsoHelps = ""

    static let question = "מה יעזור לו?"
    static let every = [
        Trouble(id: "fallen", emotion: .sad, story: "הגלידה שלי נפלה", help: "icecream"),
        Trouble(id: "hurt", emotion: .sad, story: "נפלתי ונפצעתי", help: "bandage"),
        Trouble(id: "lonely", emotion: .sad, story: "אין לי עם מי לשחק", help: "ball"),
        Trouble(id: "dark", emotion: .afraid, story: "חשוך כאן", help: "flashlight"),
        Trouble(id: "rain", emotion: .disappointed, story: "אני נרטב בגשם", help: "umbrella"),
        Trouble(id: "lost", emotion: .worried, story: "איבדתי את המפתח שלי", help: "key", alsoHelps: "flashlight"),
        Trouble(id: "bored", emotion: .bored, story: "משעמם לי", help: "book"),
    ]
    static let names = ["icecream": "גלידה", "bandage": "פלסטר", "ball": "כדור", "flashlight": "פנס", "umbrella": "מטרייה", "key": "מפתח",
                        "book": "ספר", "hammer": "פטיש", "scissors": "מספריים", "ladder": "סולם", "spoon": "כף"]
    static let useless = ["hammer", "scissors", "ladder", "spoon", "key", "bandage", "umbrella", "flashlight"]
}

/// What a body says without a face. The first feeling is the one that is named. Keep in sync with Compose.
struct Stance {
    let id: String
    let shows: [Emotion]
    /// The elbow and the hand of the right arm, measured from its shoulder.
    let elbow, hand: CGPoint
    /// How far the head sinks between the shoulders, and how far the knees bend.
    let sink, crouch: CGFloat

    static let question = "הראו את הפנים שלו"
    static let jumps = Stance(id: "jumps", shows: [.happy, .excited, .proud, .grateful],
                              elbow: CGPoint(x: 0.62, y: -0.5), hand: CGPoint(x: 0.85, y: -1.35), sink: 0, crouch: 0)
    static let droops = Stance(id: "droops", shows: [.sad, .disappointed],
                               elbow: CGPoint(x: 0.08, y: 0.8), hand: CGPoint(x: -0.02, y: 1.6), sink: 0.62, crouch: 0.12)
    static let stamps = Stance(id: "stamps", shows: [.angry, .frustrated],
                               elbow: CGPoint(x: 0.72, y: 0.5), hand: CGPoint(x: 0.5, y: 1.15), sink: 0.12, crouch: 0)
    static let hides = Stance(id: "hides", shows: [.afraid, .worried],
                              elbow: CGPoint(x: 0.72, y: -0.2), hand: CGPoint(x: -0.05, y: -0.85), sink: 0.45, crouch: 0.75)
    static let every = [jumps, droops, stamps, hides]
}

/// The player shapes a face, and the round ends by itself when it shows the asked emotion.
/// With `cycle`, for BABY, the whole face changes at once.
/// With `stance`, the boy is seen from behind, and only his posture tells what he feels.
struct FaceTask {
    let emotion: Emotion
    let kid: Int
    let cycle: [Emotion]
    let stance: Stance?
    private(set) var face: Face

    init(_ emotion: Emotion, kid: Int, whole: Bool = false, stance: Stance? = nil) {
        self.emotion = emotion
        self.kid = kid
        self.stance = stance
        cycle = whole ? Emotion.simple.shuffled() : []
        face = Emotion.simple.filter { $0 != emotion }.randomElement()!.face
        // The face starts at least two parts away from the request, and from every feeling that fits the posture.
        if !whole {
            let shows = stance?.shows ?? [emotion]
            var start = Face.random()
            while shows.contains(where: { $0.wrong(start).count < 2 }) { start = .random() }
            face = start
        }
    }

    /// A posture may show more than one feeling, and each of them is right.
    var right: Bool { (stance?.shows ?? [emotion]).contains { $0.wrong(face).isEmpty } }

    /// What the whole face shows now.
    var shown: Emotion? { cycle.first { $0.face == face } }

    /// Moves one part to its next shape, or to the one before it. Returns true once the emotion shows.
    mutating func turn(_ part: MoodPart, _ way: Int = 1) -> Bool {
        func next<T: Equatable>(_ all: [T], _ now: T) -> T { all[(all.firstIndex(of: now)! + way + all.count) % all.count] }
        if let shown {
            face = next(cycle, shown).face
        } else {
            switch part {
            case .brows: face.brows = next(Brows.allCases, face.brows)
            case .eyes: face.eyes = next(Eyes.allCases, face.eyes)
            case .mouth: face.mouth = next(Mouth.allCases, face.mouth)
            }
        }
        return right
    }
}

struct HelpTask {
    let trouble: Trouble
    let kid: Int
    let tray: [String]

    init(_ trouble: Trouble, kid: Int, size: Int) {
        self.trouble = trouble
        self.kid = kid
        tray = (Trouble.useless.filter { $0 != trouble.help && $0 != trouble.alsoHelps }.shuffled().prefix(size - 1) + [trouble.help]).shuffled()
    }
}

enum EmotionStep {
    case face(FaceTask)
    case help(HelpTask)

    var signature: String {
        switch self {
        case .face(let task): task.stance.map { "body-\($0.id)" } ?? task.emotion.id
        case .help(let task): task.trouble.id
        }
    }

    static func deal(level: Level) -> [EmotionStep] {
        let kids = Child.all.indices.shuffled(), troubles = Trouble.every.shuffled()
        if level == .baby {
            return Emotion.simple.shuffled().enumerated().map { .face(FaceTask($1, kid: kids[$0], whole: true)) }
        }
        if level == .little {
            let asked = (Emotion.simple + [.afraid, .tired, .bored, .excited, .shy, .proud]).shuffled()
            return [.face(FaceTask(asked[0], kid: kids[0])), .face(FaceTask(asked[1], kid: kids[1])), .help(HelpTask(troubles[0], kid: kids[2], size: 3)),
                    .face(FaceTask(asked[2], kid: kids[3])), .help(HelpTask(troubles[1], kid: kids[0], size: 3))]
        }
        let asked = [Emotion.worried, .disappointed, .proud, .frustrated, .calm, .embarrassed, .grateful, .jealous].shuffled()
        let stance = Stance.every.randomElement()!
        return [.face(FaceTask(asked[0], kid: kids[0])), .face(FaceTask(stance.shows[0], kid: kids[1], stance: stance)),
                .help(HelpTask(troubles[0], kid: kids[2], size: 5)), .face(FaceTask(asked[1], kid: kids[3])), .help(HelpTask(troubles[1], kid: kids[0], size: 5))]
    }
}

struct EmotionGame: View {
    @ObservedObject var s: GameSession
    @State private var steps = [EmotionStep]()

    var body: some View {
        ZStack {
            if steps.indices.contains(s.stage) {
                switch steps[s.stage] {
                case .face(let task): FaceBoard(s: s, task: task, total: steps.count).id(s.stage)
                case .help(let task): HelpBoard(s: s, task: task, total: steps.count).id(s.stage)
                }
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        // The faces look the same on both platforms.
        .environment(\.layoutDirection, .leftToRight)
        .onAppear {
            if steps.isEmpty {
                steps = DealHistory.dealFresh(key: "EMOTIONS:\(s.level.rawValue)", signature: { $0.map(\.signature).joined(separator: ";") }) {
                    EmotionStep.deal(level: s.level)
                }
            }
        }
    }
}

/// What the boy says, beside a picture of it.
private struct Bubble: View {
    @ObservedObject var s: GameSession
    let story: String
    let picture: String?

    var body: some View {
        Button { s.reader.preview(story) } label: {
            HStack(spacing: 10) {
                Text(story).font(.custom("Assistant-ExtraLight", size: 21).weight(.bold)).foregroundStyle(Color.ink)
                    .multilineTextAlignment(.center)
                if let picture, let image = Art.load("object_\(picture)") {
                    Image(uiImage: image).resizable().scaledToFit().frame(width: 52, height: 52)
                }
            }
            .padding(.horizontal, 14).padding(.vertical, 8)
            .background(.white, in: RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "E3B7BF"), lineWidth: 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(story) })).accessibilityIdentifier("story")
    }
}

private struct FaceBoard: View {
    @ObservedObject var s: GameSession
    @State var task: FaceTask
    let total: Int
    @State private var steps = 0

    var body: some View {
        let face = s.solved && !task.right ? task.emotion.face : task.face
        VStack(spacing: 8) {
            if let stance = task.stance {
                Standing(kid: task.kid, stance: stance).frame(maxHeight: .infinity)
            } else {
                Bubble(s: s, story: task.emotion.story, picture: task.emotion.picture)
            }
            GeometryReader { area in
                let r = min(area.size.height * 0.36, area.size.width * 0.34)
                ZStack {
                    Color(hex: "FCE4E1")
                    Circle().fill(Color(hex: "FFF6EE")).frame(width: r * 3, height: r * 3)
                    Boy(kid: task.kid, pose: face.pose, r: r, blush: task.stance == nil ? task.emotion.blush : 0).animation(.spring(response: 0.4, dampingFraction: 0.55), value: face)
                        .accessibilityHidden(true)
                    if !s.solved {
                        if task.cycle.isEmpty {
                            ForEach(MoodPart.allCases, id: \.self) { part in
                                handle(part, r: r).offset(y: r * [-0.42, 0.03, 0.58][part.rawValue])
                            }
                        } else {
                            handle(.eyes, r: r)
                        }
                    }
                }
                .frame(width: area.size.width, height: area.size.height)
            }
            .clipShape(RoundedRectangle(cornerRadius: 28))
        }
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: task.stance == nil ? task.emotion.request : Stance.question,
                    source: task.stance != nil ? "הגוף שלו מראה מה הוא מרגיש" : task.cycle.isEmpty ? "הקישו על הגבות, על העיניים ועל הפה" : "הקישו על הפנים כדי לשנות אותן",
                    hint: true, narration: task.stance == nil ? [Reading.lookup(task.emotion.story)].compactMap { $0 } : [])
            s.onNumber = { index in
                if let part = MoodPart(rawValue: index) { move(part, 1) }
            }
        }
    }

    private func move(_ part: MoodPart, _ way: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        if task.turn(part, way) {
            s.answer(true, completionName: task.emotion.label)
        } else if let shown = task.shown {
            s.reader.preview(shown.label)
        }
    }

    private func handle(_ part: MoodPart, r: CGFloat) -> some View {
        let whole = !task.cycle.isEmpty
        let lit = s.hint && (whole || task.emotion.wrong(task.face).contains(part))
        // Every stretch of a drag moves the part by one shape.
        let slide = DragGesture(minimumDistance: 12).onChanged { value in
            let now = Int((-value.translation.height / 44).rounded(.towardZero))
            if now != steps {
                move(part, now > steps ? 1 : -1)
                steps = now
            }
        }.onEnded { _ in steps = 0 }
        return Button { move(part, 1) } label: {
            RoundedRectangle(cornerRadius: r * 0.2).strokeBorder(lit ? Color(hex: "E79D13") : .clear, lineWidth: 4)
                .overlay(alignment: .trailing) {
                    if !whole {
                        VStack(spacing: r * 0.1) {
                            Triangle().fill(Color(hex: "D6828C"))
                            Triangle().fill(Color(hex: "D6828C")).rotationEffect(.degrees(180))
                        }
                        .frame(width: r * 0.22, height: r * 0.36)
                    }
                }
                .frame(width: r * (whole ? 2 : 2.84), height: r * (whole ? 2 : [0.42, 0.44, 0.6][part.rawValue]))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(slide), preview: { s.reader.preview(whole ? "הפנים" : part.name) }))
        .accessibilityLabel(whole ? "הפנים" : part.name).accessibilityIdentifier("part-\(part)")
    }
}

/// The boy stands with his back to the player and moves as he feels.
private struct Standing: View {
    let kid: Int
    let stance: Stance
    @State private var began = Date()

    var body: some View {
        TimelineView(.animation) { clock in
            Canvas { ctx, size in draw(clock.date.timeIntervalSince(began), size, in: &ctx) }
        }
        .background(Color(hex: "DDEBF3"))
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .accessibilityHidden(true)
    }

    private func draw(_ time: Double, _ size: CGSize, in ctx: inout GraphicsContext) {
        let child = Child.all[kid]
        let shirt = Color(hex: child.shirt), skin = Color(hex: child.skin)
        let r = min(size.height / 7.4, size.width / 6), floor = size.height - r * 0.75
        let jump: CGFloat = stance.id == "jumps" ? 0.75 * abs(sin(time * .pi * 1.3)) : 0
        let stamp: CGFloat = stance.id == "stamps" ? max(0, sin(time * .pi * 2.4)) : 0
        let fist: CGFloat = stance.id == "stamps" ? sin(time * 24) * 0.03 : 0
        let tremble: CGFloat = stance.id == "hides" ? sin(time * 42) * 0.045 : 0
        let sigh: CGFloat = stance.id == "droops" ? sin(time * 1.6) * 0.05 : 0
        // Everything is measured in head sizes from the floor under the boy, and up is negative.
        func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: size.width / 2 + r * (x + tremble), y: floor + r * y) }
        func box(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> CGRect { CGRect(origin: p(x, y), size: CGSize(width: r * w, height: r * h)) }
        func disc(_ x: CGFloat, _ y: CGFloat, _ radius: CGFloat, _ color: Color) {
            ctx.fill(Path(ellipseIn: box(x - radius, y - radius, radius * 2, radius * 2)), with: .color(color))
        }
        func limb(_ color: Color, _ width: CGFloat, _ points: [CGPoint]) {
            var path = Path()
            path.addLines(points)
            ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: r * width, lineCap: .round, lineJoin: .round))
        }
        ctx.fill(Path(CGRect(x: 0, y: floor - r * 0.35, width: size.width, height: size.height)), with: .color(Color(hex: "E5CFA9")))
        ctx.fill(Path(ellipseIn: box(-1.1 + jump * 0.4, -0.14, 2.2 - jump * 0.8, 0.36)), with: .color(.black.opacity(0.14)))

        let hip = -jump - (1.75 - stance.crouch), shoulder = hip - 1.75 + sigh
        for side: CGFloat in [-1, 1] {
            let foot = -jump - (side > 0 ? stamp * 0.6 : 0)
            limb(Color(hex: "3F4C6B"), 0.5, [p(side * 0.36, hip), p(side * (0.42 + stance.crouch * 0.55), (hip + foot) / 2), p(side * 0.42, foot - 0.15)])
            ctx.fill(Path(roundedRect: box(side * 0.42 - 0.3, foot - 0.18, 0.6, 0.3), cornerRadius: r * 0.14), with: .color(Color(hex: "2E2622")))
        }
        if stance.id == "stamps", stamp == 0 {
            for side: CGFloat in [-1, 1] { limb(Color(hex: "B08B5A"), 0.09, [p(0.42 + side * 0.5, 0), p(0.42 + side * 0.8, -0.22)]) }
        }
        ctx.fill(Path(roundedRect: box(-0.8, shoulder - 0.2, 1.6, hip - shoulder + 0.45), cornerRadius: r * 0.45), with: .color(shirt))

        let head = shoulder - (1.12 - stance.sink)
        ctx.fill(Path(roundedRect: box(-0.22, head, 0.44, shoulder - head + 0.05), cornerRadius: r * 0.1), with: .color(skin))
        for side: CGFloat in [-1, 1] { disc(side * 0.88, head + 0.08, 0.18, skin) }
        disc(0, head, 0.9, Color(hex: child.hair))
        // A bowed head hides most of the kippah, and only its edge is seen.
        let cap = Path(ellipseIn: box(-0.56, head - 0.92, 1.12, stance.id == "droops" ? 0.34 : 0.72))
        ctx.fill(cap, with: .color(Color(hex: child.cap)))
        ctx.stroke(cap, with: .color(.black.opacity(0.18)), lineWidth: r * 0.03)

        for side: CGFloat in [-1, 1] {
            func at(_ point: CGPoint) -> CGPoint { p(side * (0.66 + point.x), shoulder + 0.08 + point.y + fist) }
            limb(shirt, 0.4, [p(side * 0.66, shoulder + 0.08), at(stance.elbow)])
            limb(skin, 0.3, [at(stance.elbow), at(stance.hand)])
            disc(side * (0.66 + stance.hand.x), shoulder + 0.08 + stance.hand.y + fist, stance.id == "stamps" ? 0.26 : 0.21, skin)
            if stance.id == "hides" {
                for step: CGFloat in [0, 0.3] {
                    limb(Color(hex: "7F9BB0"), 0.07, [p(side * (1.75 + step), head - 0.3), p(side * (1.85 + step), head), p(side * (1.75 + step), head + 0.3)])
                }
            }
        }
    }
}

/// Shows that a part can be pushed up and down.
private struct Triangle: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.addLines([CGPoint(x: rect.midX, y: rect.minY), CGPoint(x: rect.maxX, y: rect.maxY), CGPoint(x: rect.minX, y: rect.maxY)])
        path.closeSubpath()
        return path
    }
}

/// A friend is in trouble, and the player hands over the one thing that helps.
private struct HelpBoard: View {
    @ObservedObject var s: GameSession
    let task: HelpTask
    let total: Int
    @State private var held: String?
    @State private var drag = CGSize.zero
    @State private var missed: String?
    @State private var shake: CGFloat = 0

    var body: some View {
        VStack(spacing: 8) {
            Bubble(s: s, story: task.trouble.story, picture: nil)
            GeometryReader { area in
                let r = min(area.size.height * 0.31, area.size.width * 0.3)
                ZStack {
                    Color(hex: task.trouble.id == "dark" && !s.solved ? "46507A" : "DDF0F7")
                    Boy(kid: task.kid, pose: (s.solved ? Emotion.happy : task.trouble.emotion).face.pose, r: r)
                        .animation(.spring(response: 0.4, dampingFraction: 0.55), value: s.solved)
                        .offset(y: -area.size.height * 0.04).accessibilityHidden(true)
                    if s.solved { picture(task.trouble.help).frame(width: r * 0.95, height: r * 0.95).offset(y: area.size.height / 2 - r * 0.5 - 6) }
                }
                .frame(width: area.size.width, height: area.size.height)
            }
            .clipShape(RoundedRectangle(cornerRadius: 28))
            if !s.solved {
                HStack(spacing: 8) { ForEach(task.tray, id: \.self) { item($0) } }
                    .frame(maxWidth: .infinity).padding(10)
                    .background(Color(hex: "E8D8BC"), in: RoundedRectangle(cornerRadius: 20)).zIndex(1)
            }
        }
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: Trouble.question, source: "גררו אליו את מה שיעזור", hint: true,
                    narration: [Reading.lookup(task.trouble.story)].compactMap { $0 })
            s.onNumber = { index in
                if task.tray.indices.contains(index) { give(task.tray[index]) }
            }
        }
    }

    @ViewBuilder private func picture(_ thing: String) -> some View {
        if let image = Art.load("object_\(thing)") { Image(uiImage: image).resizable().scaledToFit() }
    }

    private func give(_ thing: String) {
        guard !s.solved else { return }
        s.dismissHint()
        let name = Trouble.names[thing]
        if thing == task.trouble.help {
            s.answer(true, completionName: name)
        } else {
            missed = thing
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: name)
        }
    }

    private func item(_ thing: String) -> some View {
        let lit = s.hint && thing == task.trouble.help, shape = RoundedRectangle(cornerRadius: 18), name = Trouble.names[thing] ?? thing
        let movement = DragGesture(minimumDistance: 6).onChanged { value in
            held = thing
            drag = value.translation
        }.onEnded { value in
            held = nil
            drag = .zero
            if value.translation.height < -50 { give(thing) }
        }
        return Button { give(thing) } label: {
            picture(thing).padding(12).frame(maxWidth: 112, maxHeight: 112).aspectRatio(1, contentMode: .fit).carried(held == thing, drag)
                .background(.white, in: shape)
                .overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color(hex: "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(name) }))
        .teaches("card", !s.solved, (0.5, 0.4), (0.5, -1.2))
        .modifier(Shake(amount: missed == thing ? shake : 0)).zIndex(held == thing ? 1 : 0)
        .accessibilityLabel(name).accessibilityIdentifier("help-\(thing)")
    }
}

struct Shake: ViewModifier, Animatable {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func body(content: Content) -> some View { content.offset(x: sin(amount * 22) * 10 * amount) }
}

struct Child {
    let skin, hair, cap, shirt: String

    static let all = [
        Child(skin: "F6CFA8", hair: "6B4226", cap: "2F62C4", shirt: "3D9A8B"),
        Child(skin: "C98F63", hair: "2B1D16", cap: "F4F1E8", shirt: "E59A35"),
        Child(skin: "FBDDC2", hair: "C9752F", cap: "7A3E8E", shirt: "5B79D6"),
        Child(skin: "8E5B3C", hair: "1E1512", cap: "D8452F", shirt: "6FAE57"),
    ]
}

/// A boy with a kippah. His head is in the middle, and `r` is its radius. The drawing matches Compose.
struct Boy: View, Animatable {
    let kid: Int
    var pose: Pose
    let r: CGFloat
    var blush = 0.0

    typealias Two = AnimatablePair<CGFloat, CGFloat>
    var animatableData: AnimatablePair<Two, AnimatablePair<Two, Two>> {
        get { AnimatablePair(Two(pose.lift, pose.tilt), AnimatablePair(Two(pose.open, pose.bend), Two(pose.curve, pose.gape))) }
        set {
            pose = Pose(lift: newValue.first.first, tilt: newValue.first.second,
                        open: max(0.05, newValue.second.first.first), bend: newValue.second.first.second,
                        curve: newValue.second.second.first, gape: max(0, newValue.second.second.second))
        }
    }

    var body: some View {
        Canvas { ctx, size in draw(CGPoint(x: size.width / 2, y: size.height / 2), in: &ctx) }
    }

    private func draw(_ at: CGPoint, in ctx: inout GraphicsContext) {
        let child = Child.all[kid], line = Color(hex: "3A2A22")
        func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: at.x + r * x, y: at.y + r * y) }
        func box(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> CGRect { CGRect(origin: p(x, y), size: CGSize(width: r * w, height: r * h)) }
        func disc(_ x: CGFloat, _ y: CGFloat, _ radius: CGFloat) -> Path { Path(ellipseIn: box(x - radius, y - radius, radius * 2, radius * 2)) }
        func curve(_ from: CGPoint, _ control: CGPoint, _ to: CGPoint) -> Path {
            var path = Path()
            path.move(to: from)
            path.addQuadCurve(to: to, control: control)
            return path
        }
        func pen(_ width: CGFloat) -> StrokeStyle { StrokeStyle(lineWidth: r * width, lineCap: .round) }
        // Shoulders and neck.
        ctx.fill(Path(roundedRect: box(-1.05, 1.15, 2.1, 4), cornerRadius: r * 0.55), with: .color(Color(hex: child.shirt)))
        ctx.fill(Path(roundedRect: box(-0.26, 0.8, 0.52, 0.55), cornerRadius: r * 0.2), with: .color(Color(hex: child.skin)))
        ctx.fill(Path(ellipseIn: box(-0.26, 0.88, 0.52, 0.2)), with: .color(.black.opacity(0.08)))
        for side: CGFloat in [-1, 1] {
            ctx.fill(disc(side * 0.98, 0.08, 0.2), with: .color(Color(hex: child.skin)))
            ctx.fill(disc(side * 0.98, 0.08, 0.1), with: .color(.black.opacity(0.1)))
        }
        ctx.fill(disc(0, -0.08, 1.03), with: .color(Color(hex: child.hair)))
        ctx.fill(Path(ellipseIn: box(-0.93, -0.72, 1.86, 1.76)), with: .color(Color(hex: child.skin)))
        // The fringe, and the kippah above it.
        var fringe = Path()
        fringe.move(to: p(-1.1, -0.34))
        fringe.addQuadCurve(to: p(-0.5, -0.72), control: p(-0.75, -0.56))
        fringe.addQuadCurve(to: p(0.1, -0.74), control: p(-0.2, -0.54))
        fringe.addQuadCurve(to: p(0.62, -0.7), control: p(0.4, -0.56))
        fringe.addQuadCurve(to: p(1.1, -0.34), control: p(0.85, -0.54))
        fringe.addLine(to: p(1.1, -1.3))
        fringe.addLine(to: p(-1.1, -1.3))
        fringe.closeSubpath()
        ctx.drawLayer { layer in
            layer.clip(to: Path(ellipseIn: box(-0.95, -1.05, 1.9, 2.05)))
            layer.fill(fringe, with: .color(Color(hex: child.hair)))
        }
        ctx.drawLayer { layer in
            layer.clip(to: Path(box(-0.7, -1.3, 1.4, 0.52)))
            let cap = Path(ellipseIn: box(-0.62, -1.2, 1.24, 0.84))
            layer.fill(cap, with: .color(Color(hex: child.cap)))
            layer.stroke(cap, with: .color(.black.opacity(0.18)), lineWidth: r * 0.03)
        }
        for side: CGFloat in [-1, 1] {
            ctx.fill(Path(ellipseIn: box(side * 0.58 - 0.17, 0.3, 0.34, 0.22)),
                     with: .color(Color(hex: "E8705E").opacity(0.16 + 0.2 * Double(max(0, pose.curve)) + 0.45 * blush)))
            let eye = CGPoint(x: side * 0.38, y: 0.02)
            if pose.bend > 0.5 {
                ctx.stroke(curve(p(eye.x - 0.17, eye.y + 0.06), p(eye.x, eye.y - 0.2), p(eye.x + 0.17, eye.y + 0.06)), with: .color(line), style: pen(0.07))
            } else {
                let high = 0.21 * pose.open
                let shape = Path(ellipseIn: box(eye.x - 0.18, eye.y - high, 0.36, high * 2))
                ctx.fill(shape, with: .color(.white))
                ctx.drawLayer { layer in
                    layer.clip(to: shape)
                    layer.fill(disc(eye.x, eye.y, 0.115), with: .color(Color(hex: "4A2F20")))
                    layer.fill(disc(eye.x + 0.04, eye.y - 0.04, 0.035), with: .color(.white))
                }
                ctx.stroke(shape, with: .color(line), lineWidth: r * 0.03)
                // A heavy lid shows tired eyes.
                if pose.open < 0.75 {
                    var lid = Path()
                    lid.move(to: p(eye.x - 0.2, eye.y - high * 0.8))
                    lid.addLine(to: p(eye.x + 0.2, eye.y - high * 0.8))
                    ctx.stroke(lid, with: .color(line), style: pen(0.06))
                }
            }
            let y = -0.29 - 0.11 * pose.lift
            ctx.stroke(curve(p(side * 0.2, y - 0.13 * pose.tilt), p(side * 0.42, y - 0.09 - 0.03 * pose.lift), p(side * 0.6, y + 0.09 * pose.tilt)),
                       with: .color(Color(hex: child.hair)), style: pen(0.085))
        }
        ctx.stroke(curve(p(-0.07, 0.3), p(0, 0.38), p(0.07, 0.3)), with: .color(line.opacity(0.55)), style: pen(0.04))

        // An open mouth is narrower, like an O.
        let half = 0.34 - 0.18 * pose.gape * (1 - max(0, pose.curve))
        let corner = 0.58 - 0.12 * pose.curve, middle = 0.58 + 0.16 * pose.curve
        let upper = middle - 0.26 * pose.gape, lower = middle + 0.34 * pose.gape
        var mouth = Path()
        mouth.move(to: p(-half, corner))
        mouth.addCurve(to: p(half, corner), control1: p(-half * 0.8, upper), control2: p(half * 0.8, upper))
        mouth.addCurve(to: p(-half, corner), control1: p(half * 0.8, lower), control2: p(-half * 0.8, lower))
        mouth.closeSubpath()
        ctx.fill(mouth, with: .color(Color(hex: "8C2F35")))
        if pose.gape > 0.3 {
            ctx.drawLayer { layer in
                layer.clip(to: mouth)
                layer.fill(disc(0, middle + 0.3 * pose.gape, 0.16), with: .color(Color(hex: "E58A8F")))
            }
        }
        ctx.stroke(mouth, with: .color(line), style: pen(0.05))
    }
}
