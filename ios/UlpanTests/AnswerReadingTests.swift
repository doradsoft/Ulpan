import XCTest
@testable import Ulpan

final class AnswerReadingTests: XCTestCase {
    func testAllNumbersIncludingThreeDigitChoicesHaveAlignedOfflineSpeech() {
        for n in 0...999 {
            let reading = spokenNumber(n)
            XCTAssertEqual(reading.text, mathNumber(n))
            XCTAssertEqual(reading.spans.count, reading.sounds.count)
            XCTAssertFalse(reading.ipa.isEmpty)
        }
        XCTAssertEqual(answerReading("-12")?.text, "מינוס שתים עשרה")
        XCTAssertEqual(answerReading("דרגה 10")?.text, "דרגה עשר")
        XCTAssertEqual(answerReading(">")?.text, "גדול מ־")
        XCTAssertEqual(answerReading("<")?.text, "קטן מ־")
        XCTAssertEqual(answerReading("דוד · 2 דק׳")?.text, "דוד שתי דקות")
        XCTAssertEqual(answerReading("יעקב · 25 דק׳")?.text, "יעקב עשרים וחמש דקות")
    }

    func testPreviewVocabularyIncludesDistractorsAndAppointmentDates() {
        XCTAssertGreaterThan(HebrewLessons.shared.answers.count, 400)
        for (label, pair) in HebrewLessons.shared.answers {
            XCTAssertEqual(answerReading(label)?.text, Reading(pair[0], pair[1]).text, label)
            XCTAssertFalse(answerReading(label)?.ipa.isEmpty ?? true, label)
        }
        for id in ["FIRST_ZION", "CHIEF_RABBIS"] {
            for row in Appointment.roster(id) {
                XCTAssertFalse(answerReading(row.date)?.ipa.isEmpty ?? true, row.date)
            }
        }
    }
}
