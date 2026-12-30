import XCTest
@testable import Ulpan

final class SiddurBookTests: XCTestCase {
    func testNestedDirectionsStayDistinctAndPreservePointedText() {
        let text = "אֲ[ב [ג] ד]\nהֵ[ו]זִ"
        let spans = SiddurBook.Page.spans(in: text)
        XCTAssertEqual(spans.map(\.instruction), [false, true, false, true, false])
        XCTAssertEqual(spans[1].text, "[ב [ג] ד]")
        XCTAssertEqual(spans.map(\.text).joined(), text)
    }

    func testBundledPrayersArePointedAndOpenAtTheRightPlace() throws {
        let book = try XCTUnwrap(SiddurBook.bundled)
        XCTAssertEqual(book.rites.map(\.id), ["ashkenaz", "sefard", "mizrach"])
        XCTAssertEqual(book.preferred("unknown").id, book.rites.first?.id)
        XCTAssertNotNil(Bundle.main.url(forResource: "Siddur", withExtension: "txt"))
        for rite in book.rites {
            XCTAssertEqual(book.preferred(rite.id).name, rite.name)
            XCTAssertEqual(rite.services.map(\.service), ["shacharit", "mincha", "arvit", "bedtime", "meals"])
            let morning = try XCTUnwrap(rite.services.first { $0.service == "shacharit" })
            XCTAssertEqual(rite.opening(.big), morning.id)
            let amidah = rite.pages[rite.opening(.teen)]
            XCTAssertEqual(amidah.service, "shacharit")
            XCTAssertEqual(amidah.title, "עמידה · אבות")
            XCTAssertTrue(amidah.text.unicodeScalars.contains { (0x05B0...0x05BB).contains($0.value) })
            let mincha = try XCTUnwrap(rite.sections["mincha"]?.first { $0.title == "עמידה · אבות" })
            for other in book.rites {
                let matched = other.pages[other.corresponding(to: mincha, level: .teen)]
                XCTAssertEqual(matched.service, "mincha")
                XCTAssertEqual(matched.title, mincha.title)
            }
            for service in rite.services {
                let sections = try XCTUnwrap(rite.sections[service.service])
                XCTAssertEqual(sections.first?.id, service.id)
                for section in sections {
                    XCTAssertEqual(rite.pages[section.id].service, service.service)
                    XCTAssertEqual(rite.pages[section.id].title, section.title)
                    XCTAssertFalse(section.text.contains("\\n"))
                }
            }
        }
    }

    func testSectionsGroupAdjacentPagesAndRiteChangesStayInTheSameService() throws {
        let rows = [
            "a\tא\tmincha\tמנחה\tעמידה\tא",
            "a\tא\tshacharit\tשחרית\tפתיחה\tב",
            "a\tא\tshacharit\tשחרית\tעמידה\tג\\nד",
            "a\tא\tshacharit\tשחרית\tעמידה\tה",
            "a\tא\tshacharit\tשחרית\tסיום\tו",
            "b\tב\tshacharit\tשחרית\tפתיחה\tז",
            "b\tב\tshacharit\tשחרית\tעמידה\tח",
        ]
        let book = try XCTUnwrap(SiddurBook(Data(rows.joined(separator: "\r\n").utf8)))
        let first = book.preferred(""), second = book.preferred("b")
        XCTAssertEqual(first.services.map(\.id), [0, 1])
        XCTAssertEqual(first.sections["shacharit"]?.map(\.id), [1, 2, 4])
        XCTAssertEqual(first.opening(.big), 1)
        XCTAssertEqual(first.opening(.teen), 2)
        XCTAssertEqual(first.pages[2].text, "ג\nד")
        XCTAssertEqual(first.corresponding(to: second.pages[1], level: .big), 2)
        XCTAssertEqual(second.corresponding(to: first.pages[3], level: .big), 1)
        XCTAssertEqual(second.corresponding(to: first.pages[4], level: .teen), 0)
        XCTAssertEqual(second.corresponding(to: first.pages[0], level: .teen), 1)
        XCTAssertNil(SiddurBook(Data()))
        XCTAssertNil(SiddurBook(Data("a\tא\tshacharit\tשחרית\t\tא".utf8)))
    }
}
