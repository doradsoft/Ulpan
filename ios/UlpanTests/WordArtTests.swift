import XCTest
@testable import Ulpan

final class WordArtTests: XCTestCase {
    private let art = WordArt(forms: [
        "אור": "light", "ירח": "moon", "אור ירח": "moonlight",
        "כדור": "ball", "כדורים": "ball"
    ])

    func testReviewedWordsOnlyInReadingOrder() {
        XCTAssertEqual(art.pictures(in: "אור ירח!"), ["moonlight"])
        XCTAssertEqual(art.pictures(in: "כַּ|דּוּר, כדורים. א֣וֹר וירח ירח"), ["ball", "light"])
        XCTAssertEqual(art.pictures(in: "ירח כדור", limit: 1), ["moon"])
        XCTAssertEqual(art.pictures(in: "אור", limit: 0), [])
        XCTAssertTrue(art.pictures(in: "כדורגל הירח וירח").isEmpty)
        XCTAssertTrue(art.pictures(in: "___").isEmpty)
        XCTAssertTrue(art.pictures(in: "").isEmpty)
    }

    func testOnlyBalancedShortChoicesAreIllustrated() {
        XCTAssertEqual(art.balancedChoices(["ירח", "כדור, אור"]), ["moon", "ball"])
        XCTAssertEqual(art.balancedChoices(["ירח", "לא ידוע"]), [])
        XCTAssertEqual(art.balancedChoices(["כדור"]), [])
        let long = String(repeating: "א", count: 26) + " ירח"
        XCTAssertEqual(art.balancedChoices(["כדור", long]), ["ball", "moon"])
        XCTAssertEqual(art.balancedChoices(["כדור", long + "!"]), [])
    }

    func testQuizNeverIllustratesHiddenWordsOrSupersedesAuthoredArtwork() {
        func example(art: String? = nil, map: String? = nil) -> Quiz {
            Quiz(group: "test", key: "fill", text: "אכלתי ___", voice: nil, clue: "תפוח",
                 answer: "תפוח", choices: ["אגס", "תפוח"], counters: [], point: [], mapArt: map, art: art)
        }
        let quiz = example()
        XCTAssertTrue(quiz.pictures(solved: false).isEmpty)
        XCTAssertEqual(quiz.pictures(solved: true), ["object_apple"])
        XCTAssertEqual(quiz.choicePictures.count, quiz.choices.count)
        XCTAssertTrue(example(art: "object_apple").pictures(solved: true).isEmpty)
        XCTAssertTrue(example(map: "world_land").pictures(solved: true).isEmpty)
        XCTAssertTrue(example(map: "world_land").choicePictures.isEmpty)
    }

    func testAllReviewedPicturesAreBundled() {
        XCTAssertEqual(WordArt.shared.pictures(in: "תַּפּוּחַ"), ["object_apple"])
        for stem in Set(WordArt.shared.forms.values) {
            XCTAssertNotNil(Art.load(stem), stem)
        }
    }
}
