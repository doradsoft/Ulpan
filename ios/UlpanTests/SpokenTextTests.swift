import SwiftUI
import XCTest
@testable import Ulpan

final class SpokenTextTests: XCTestCase {
    func testAgeChangesSpokenRangeButLeavesLetterTimingIntact() {
        let reading = Reading("ג|זר ג|זר", "ɡˈe|zeʁ ɡˈe|zeʁ")
        let last = reading.spans[3]
        for level in Level.allCases {
            let active = reading.emphasis(last, level: level)
            XCTAssertEqual(String(reading.text[active]), level < .big ? "זר" : "גזר")
            XCTAssertEqual(active.upperBound, reading.text.endIndex)
        }
        XCTAssertEqual(String(reading.text[last]), "זר")
    }

    func testWholeWordStopsAtSpacesAndKeepsHebrewMarks() {
        let reading = Reading("הַ|יּוֹם נֵ|לֵךְ יַ|חַד", "")
        let span = reading.emphasis(reading.spans[2], level: .teen)
        XCTAssertEqual(String(reading.text[span]), "נֵלֵךְ")
    }

    @MainActor
    func testLongNarrationDoesNotMoveTheNextControl() {
        let line = Reading("האוטובוס יצא מירושלים ו|עבר ארבעים קילומטרים בשעה הראשונה", "")
        let syllable = line.spans[3]
        let word = line.emphasis(syllable, level: .big)
        for width in [CGFloat(268), 380, 630] {
            @MainActor func measure(_ range: Range<String.Index>?) -> CGSize {
                let view = VStack {
                    SpokenText(text: line.text, active: range, emphasis: .title2.bold())
                        .font(.body.weight(.semibold))
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity, minHeight: 26)
                        .fixedSize(horizontal: false, vertical: true)
                    Text("טבלת עזר").frame(height: 44)
                }
                .environment(\.layoutDirection, .rightToLeft)
                let host = UIHostingController(rootView: view)
                return host.sizeThatFits(in: CGSize(width: width, height: 1200))
            }
            let resting = measure(nil)
            XCTAssertGreaterThan(resting.height, 44)
            XCTAssertEqual(measure(syllable), resting)
            XCTAssertEqual(measure(word), resting)
            XCTAssertEqual(measure(line.spans.last), resting)
        }
    }

    @MainActor
    func testATappedWordIsReadWithoutPunctuationAndHighlightedInItsLine() {
        let line = Reading("Two apples, please.", "tˈuː ˈæpəlz, plˈiːz", speaker: "ljspeech")
        let words = line.words.indices.map(line.word)
        XCTAssertEqual(words.map(\.text), ["Two", "apples", "please"])
        XCTAssertEqual(words.map(\.ipa), ["tˈuː", "ˈæpəlz", "plˈiːz"])
        XCTAssertTrue(words.allSatisfy { $0.speaker == "ljspeech" && $0.spans.count == 1 && $0.sounds.count == 1 })
        let reader = BoardReader()
        reader.previewWord(1, of: line)
        XCTAssertEqual(reader.emphasis(for: line).map { String(line.text[$0]) }, "apples,")
        XCTAssertNil(reader.emphasis(for: line.word(0)))
        reader.stop()
        XCTAssertNil(reader.emphasis(for: line))
        reader.soundOn = false
        reader.previewWord(1, of: line)
        XCTAssertNil(reader.emphasis(for: line))
    }
}
