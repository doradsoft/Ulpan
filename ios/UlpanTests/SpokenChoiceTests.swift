import XCTest
@testable import Ulpan

final class SpokenChoiceTests: XCTestCase {
    private func checkReading(_ value: Reading, _ text: String) {
        XCTAssertEqual(value.text, text)
        XCTAssertFalse(value.ipa.isEmpty, text)
        XCTAssertEqual(value.spans.count, value.sounds.count, text)
    }

    func testEveryFiveMinuteTimeHasSynchronizedHebrew() {
        for minute in stride(from: 0, to: 720, by: 5) {
            let time = ClockTime(minute)
            let h = mathNumber(time.hour), next = mathNumber(time.hour % 12 + 1)
            let expected: String
            switch time.minute {
            case 0: expected = "\(h) בדיוק"
            case 15: expected = "\(h) ורבע"
            case 30: expected = "\(h) וחצי"
            case 45: expected = "רבע ל\(next)"
            case 31...59: expected = "\(mathNumber(60 - time.minute)) דקות ל\(next)"
            default: expected = "\(h) ו\(mathNumber(time.minute)) דקות"
            }
            checkReading(time.reading, expected)
        }
    }

    @MainActor func testPrintedLabelsHaveOfflineReadingsAndPicturesStaySilent() throws {
        let math = MathLibrary.shared
        for part in math.fractions + math.weights {
            checkReading(try XCTUnwrap(answerReading(part.label)), part.label)
        }
        for n in [30, 60, 90, 120, 150] {
            checkReading(GeometryLesson.degrees(n), "\(mathNumber(n)) מעלות")
        }
        let reader = BoardReader()
        for level in [Level.little, .big, .teen] {
            for lesson in math.cakeBoards(level) {
                for pair in lesson.pairs {
                    XCTAssertNil(pair.first.preview(using: reader))
                    XCTAssertNotNil(pair.second.preview(using: reader))
                }
            }
        }
    }

    @MainActor func testBothSidesOfFragrancePairsCanBeReadAloud() throws {
        let reader = BoardReader()
        for prompt in ["חברו כל ריח לברכה שלו", "בחרו מה להריח", "מה מברכים?"] {
            checkReading(try XCTUnwrap(reader.reading(prompt), prompt), prompt)
        }
        for item in VisualLibrary.shared.fragrances {
            let pair = item.fragrancePair(level: .teen, reader: reader)
            XCTAssertNotNil(Art.load(item.image), item.image)
            XCTAssertEqual(pair.first.reading, item.name)
            XCTAssertEqual(pair.second.reading, item.blessing)
            for face in [pair.first, pair.second] {
                XCTAssertNotNil(face.preview(using: reader), face.reading)
                checkReading(try XCTUnwrap(reader.reading(face.reading), face.reading), face.reading)
            }
        }
    }

    @MainActor func testTourAndClassificationAnswersHaveOfflineReadings() {
        let library = VisualLibrary.shared
        let labels = library.tour.map(\.name) + library.temple.map(\.name) + library.cities.map(\.region)
        for label in labels { XCTAssertNotNil(answerReading(label), label) }
        for id in ["ARK", "ROLES", "STATES", "MAGNETS", "HORMONES"] {
            for label in Set(SortingPage.deal(id, .big).flatMap(\.targets)) {
                XCTAssertNotNil(answerReading(label), label)
            }
        }
        let reader = BoardReader()
        for level in Level.allCases {
            for food in library.foods {
                let pair = food.blessingPair(level: level)
                XCTAssertNotNil(pair.first.preview(using: reader), "\(level)-\(food.name)")
                XCTAssertNotNil(pair.second.preview(using: reader), "\(level)-\(food.blessing)")
                XCTAssertNotNil(Reading.lookup(food.name), food.name)
                XCTAssertNotNil(Reading.lookup(food.blessing), food.blessing)
            }
        }
        for rank in 1...10 {
            XCTAssertNotNil(answerReading("דרגה \(rank)"))
        }
    }
}
