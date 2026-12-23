import SwiftUI

struct CursiveLetter {
    let letter: Character
    let strokes: [[CGPoint]]

    static func s(_ coords: Int...) -> [CGPoint] {
        stride(from: 0, to: coords.count, by: 2).map {
            CGPoint(x: CGFloat(coords[$0]), y: CGFloat(coords[$0 + 1]))
        }
    }

    static let all: [CursiveLetter] = [
        CursiveLetter(letter: "א", strokes: [s(48,20, 34,26, 26,38, 24,50, 26,62, 34,74, 48,80), s(68,20, 68,80)]),
        CursiveLetter(letter: "ב", strokes: [s(30,24, 52,20, 66,26, 70,40, 68,62, 62,76, 48,80, 24,80)]),
        CursiveLetter(letter: "ג", strokes: [s(38,20, 56,30, 64,46, 62,64, 50,76, 36,80, 52,80)]),
        CursiveLetter(letter: "ד", strokes: [s(26,24, 56,20, 66,26, 62,46, 52,58, 60,64, 66,74, 60,82)]),
        CursiveLetter(letter: "ה", strokes: [s(28,24, 54,20, 68,28, 72,46, 72,80), s(30,48, 30,80)]),
        CursiveLetter(letter: "ו", strokes: [s(50,20, 50,80)]),
        CursiveLetter(letter: "ז", strokes: [s(30,24, 54,20, 64,28, 56,42, 38,52, 56,56, 66,68, 58,80, 36,82)]),
        CursiveLetter(letter: "ח", strokes: [s(30,80, 30,24, 48,20, 66,26, 70,42, 70,80)]),
        CursiveLetter(letter: "ט", strokes: [s(62,22, 42,32, 28,50, 30,68, 46,80, 66,76, 74,60, 70,44, 54,42, 46,50)]),
        CursiveLetter(letter: "י", strokes: [s(48,20, 52,32, 52,44)]),
        CursiveLetter(letter: "כ", strokes: [s(32,22, 56,24, 68,36, 72,50, 68,64, 56,76, 32,80)]),
        CursiveLetter(letter: "ל", strokes: [s(30,6, 32,26, 44,38, 64,44, 72,58, 64,74, 48,80, 30,74, 28,60)]),
        CursiveLetter(letter: "מ", strokes: [s(26,80, 26,22, 46,54, 58,34, 68,24, 74,40, 74,80)]),
        CursiveLetter(letter: "נ", strokes: [s(54,20, 58,48, 56,68, 44,78, 30,80)]),
        CursiveLetter(letter: "ס", strokes: [s(50,20, 68,28, 74,50, 68,72, 50,80, 32,72, 26,50, 32,28, 50,20)]),
        CursiveLetter(letter: "ע", strokes: [s(70,22, 62,48, 48,68, 32,78, 24,72, 32,58, 48,54), s(30,22, 34,44, 46,60)]),
        CursiveLetter(letter: "פ", strokes: [s(48,50, 36,56, 28,46, 30,30, 48,20, 68,28, 74,48, 70,68, 54,80, 28,80)]),
        CursiveLetter(letter: "צ", strokes: [s(30,24, 54,20, 68,30, 62,44, 44,50, 64,56, 70,70, 56,80, 30,80)]),
        CursiveLetter(letter: "ק", strokes: [s(30,20, 30,94), s(46,24, 68,28, 74,44, 66,60, 48,64)]),
        CursiveLetter(letter: "ר", strokes: [s(30,22, 56,22, 68,32, 70,52, 70,80)]),
        CursiveLetter(letter: "ש", strokes: [s(30,22, 26,50, 30,72, 48,80, 68,72, 74,48, 66,24, 50,42, 42,58, 58,64)]),
        CursiveLetter(letter: "ת", strokes: [s(32,26, 54,20, 68,28, 72,48, 72,80), s(34,26, 34,68, 28,78, 18,80)]),
        CursiveLetter(letter: "ך", strokes: [s(30,22, 56,22, 66,30, 66,94)]),
        CursiveLetter(letter: "ם", strokes: [s(32,20, 32,82), s(32,30, 56,26, 72,42, 70,64, 52,76, 32,72)]),
        CursiveLetter(letter: "ן", strokes: [s(50,20, 50,94)]),
        CursiveLetter(letter: "ף", strokes: [s(62,36, 48,22, 32,28, 30,46, 46,56, 62,48, 54,68, 38,94)]),
        CursiveLetter(letter: "ץ", strokes: [s(30,90, 42,60, 58,34, 52,20, 34,24, 34,42, 54,56, 68,78)]),
    ]

    static func pool(for level: Level) -> [CursiveLetter] {
        let map = Dictionary(uniqueKeysWithValues: all.map { ($0.letter, $0) })
        let chars: [Character] = switch level {
        case .baby: ["א", "ב", "ג", "ה", "ל", "מ", "ס", "ש"]
        case .little: ["א", "ב", "ג", "ה", "ו", "ח", "ל", "מ", "ס", "ע", "פ", "ש"]
        case .big: ["א", "ב", "ג", "ד", "ה", "ז", "ט", "כ", "ל", "מ", "נ", "ע", "פ", "צ", "ק", "ש"]
        case .teen: ["א", "ב", "ג", "ד", "ה", "ז", "ח", "ט", "כ", "ל", "מ", "ע", "פ", "צ", "ק", "ר", "ש", "ת", "ך", "ם", "ן", "ף", "ץ"]
        }
        return chars.compactMap { map[$0] }
    }
}

private struct CursiveGlyphView: View {
    let letter: CursiveLetter
    let color: Color

    var body: some View {
        Canvas { ctx, size in
            let unit = min(size.width, size.height) / 100
            let ox = (size.width - 100 * unit) / 2
            let oy = (size.height - 100 * unit) / 2
            func pt(_ p: CGPoint) -> CGPoint { CGPoint(x: ox + p.x * unit, y: oy + p.y * unit) }

            var guides = Path()
            guides.move(to: pt(CGPoint(x: 12, y: 20)))
            guides.addLine(to: pt(CGPoint(x: 88, y: 20)))
            guides.move(to: pt(CGPoint(x: 12, y: 80)))
            guides.addLine(to: pt(CGPoint(x: 88, y: 80)))
            ctx.stroke(guides, with: .color(Color(hex: "D6E4E1")), lineWidth: 1.6 * unit)

            let style = StrokeStyle(lineWidth: 7.4 * unit, lineCap: .round, lineJoin: .round)
            for pts in letter.strokes where pts.count >= 2 {
                var path = Path()
                path.move(to: pt(pts[0]))
                if pts.count == 2 {
                    path.addLine(to: pt(pts[1]))
                } else {
                    for i in 1..<(pts.count - 1) {
                        let mid = CGPoint(x: (pts[i].x + pts[i + 1].x) / 2, y: (pts[i].y + pts[i + 1].y) / 2)
                        path.addQuadCurve(to: pt(mid), control: pt(pts[i]))
                    }
                    path.addLine(to: pt(pts.last!))
                }
                ctx.stroke(path, with: .color(color), style: style)
            }
        }
    }
}

struct CursiveMatchGame: View {
    @ObservedObject var s: GameSession

    var body: some View {
        let models = HebrewLessons.shared.letters
        let deck = CursiveLetter.pool(for: s.level).map { item -> LinePair in
            let voice = models[String(item.letter)]?.reading ?? Reading(String(item.letter), "")
            return LinePair(
                id: String(item.letter),
                first: LineFace(voice) {
                    Text(String(item.letter))
                        .font(.custom("FrankRuhlLibre-Bold", size: 46))
                        .minimumScaleFactor(0.45)
                        .foregroundStyle(Color.ink)
                },
                second: LineFace(voice) {
                    CursiveGlyphView(letter: item, color: Color.tealGame)
                        .padding(6)
                }
            )
        }
        let prompt = LinePrompts(
            "חברו כל אות בדפוס לכתב יד",
            chooseFirst: "מצאו את האות בדפוס",
            chooseSecond: "מצאו את האות בכתב יד",
            tip: "האותיות מימין בדפוס ומימין לשמאל מותאמות לאותיות בכתב יד",
            solved: "כל הכבוד! חיברתם את כל האותיות בלוח",
            complete: "יישר כוח! סיימתם את כל לוחות הדפוס וכתב היד"
        )
        return LineMatchingBoard(s: s, deck: deck, boardSize: s.level == .little ? 3 : 4, prompt: prompt)
    }
}
