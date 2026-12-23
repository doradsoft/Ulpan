import CoreText
import SwiftUI

/// A printed letter paired with the same letter drawn by the bundled handwriting font.
struct CursiveLetter {
    let letter: Character

    static let all = "אבגדהוזחטיכלמנסעפצקרשתךםןףץ".map { CursiveLetter(letter: $0) }

    static func pool(for level: Level) -> [CursiveLetter] {
        let letters: String
        switch level {
        case .baby: letters = "אבגהלמסש"
        case .little: letters = "אבגהוחלמסעפש"
        // The two shortest strokes, ו and י, wait for the full alphabet.
        case .big: letters = "אבגדהזחטכלמנסעפצקרשת"
        case .teen: return all
        }
        return all.filter { letters.contains($0.letter) }
    }

    /// The font's own outline, with its origin on the baseline and y pointing up.
    var outline: CGPath? {
        let font = CTFontCreateWithName(CursiveFrame.font as CFString, CursiveFrame.em, nil)
        // Core Text substitutes a system font when the requested one is missing.
        guard CTFontCopyPostScriptName(font) as String == CursiveFrame.font else { return nil }
        let characters = Array(String(letter).utf16)
        var glyphs = [CGGlyph](repeating: 0, count: characters.count)
        guard CTFontGetGlyphsForCharacters(font, characters, &glyphs, characters.count) else { return nil }
        return CTFontCreatePathForGlyph(font, glyphs[0], nil)
    }
}

/// Card geometry in font units, with y pointing down from the baseline. Every letter shares one scale and
/// baseline, so height and descent tell י, ו and ן apart, and ר from ך. Keep in sync with Compose.
enum CursiveFrame {
    static let font = "GveretLevin-Regular"
    static let em: CGFloat = 1000
    static let top: CGFloat = -1050
    static let bottom: CGFloat = 390
    static let width: CGFloat = 900
    static let letterTop: CGFloat = -600
}

private struct CursiveGlyphView: View {
    let outline: CGPath?
    let color: Color

    var body: some View {
        Canvas { ctx, size in
            let unit = min(size.width / CursiveFrame.width, size.height / (CursiveFrame.bottom - CursiveFrame.top))
            ctx.translateBy(x: size.width / 2,
                            y: size.height / 2 - (CursiveFrame.top + CursiveFrame.bottom) / 2 * unit)
            ctx.scaleBy(x: unit, y: unit)

            // Notebook lines at the top of a regular letter and at the baseline
            var guides = Path()
            for y in [CursiveFrame.letterTop, 0] {
                guides.move(to: CGPoint(x: -CursiveFrame.width / 2, y: y))
                guides.addLine(to: CGPoint(x: CursiveFrame.width / 2, y: y))
            }
            ctx.stroke(guides, with: .color(Color(hex: "D6E4E1")), lineWidth: 16)

            guard let outline else { return }
            // Handwriting overhangs its advance width. Center the ink instead.
            ctx.translateBy(x: -outline.boundingBoxOfPath.midX, y: 0)
            ctx.scaleBy(x: 1, y: -1)
            ctx.fill(Path(outline), with: .color(color))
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
                    CursiveGlyphView(outline: item.outline, color: Color.tealGame)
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
