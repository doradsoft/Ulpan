import SwiftUI
import XCTest
@testable import Ulpan

final class StudyTests: XCTestCase {
    func testSourcesCoverTheCompleteDiagrams() throws {
        let units = StudyText.units
        XCTAssertEqual(Set(units.keys), ["SANCTITY", "CAMPS", "REFUGE", "TEMPLE", "FIRST_ZION", "CHIEF_RABBIS"])
        XCTAssertTrue(Set(units.keys).isSubset(of: Set(Catalog.shared.cards.map(\.id))))
        XCTAssertEqual(units["SANCTITY"]?.passages.first?.source, "רמב״ם, הלכות בית הבחירה ז׳, י״ג")
        XCTAssertEqual(units["SANCTITY"]?.passages.last?.source, "רמב״ם, הלכות בית הבחירה ז׳, י״ד")
        XCTAssertEqual(SacredLessons.shared.degrees.count, 10)
        let boundaries = try XCTUnwrap(units["CAMPS"]?.details)
        XCTAssertEqual(boundaries.count, SacredLessons.shared.camps.count)
        XCTAssertTrue(boundaries.allSatisfy { $0.contains("במדבר") && $0.contains("בירושלים") })
        XCTAssertEqual(units["REFUGE"]?.passages.map(\.source), ["יהושע כ׳, ז׳", "יהושע כ׳, ח׳"])
        let cities = VisualLibrary.shared.cities
        XCTAssertEqual(cities.count, 6)
        XCTAssertEqual(cities.filter(\.west).count, 3)
        XCTAssertEqual(units["TEMPLE"]?.passages.map(\.source), ["משנה מידות א׳, ד׳", "משנה מידות ב׳, ו׳"])
        let gates = VisualLibrary.shared.temple
        XCTAssertEqual(gates.count, 13)
        XCTAssertEqual(gates.filter { $0.name.hasPrefix("(") }.count, 6)
        XCTAssertEqual(gates.compactMap(\.alias).count, 2)
    }

    @MainActor
    func testStudyPagesLayOutOnPhoneAndTablet() {
        for (id, text) in StudyText.units {
            for size in [CGSize(width: 320, height: 640), CGSize(width: 1024, height: 768)] {
                let page = StudyPage(id: id, text: text, close: {})
                    .environment(\.layoutDirection, .rightToLeft)
                let host = UIHostingController(rootView: page)
                host.view.frame = CGRect(origin: .zero, size: size)
                host.view.layoutIfNeeded()
                XCTAssertEqual(host.sizeThatFits(in: size), size, id)
            }
        }
    }
}
