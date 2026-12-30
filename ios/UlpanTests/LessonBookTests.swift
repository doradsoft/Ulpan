import XCTest
@testable import Ulpan

final class LessonBookTests: XCTestCase {
    func testHebrewReaderCurlsCalendarUpAndSiddurRightUnlessMotionIsReduced() {
        for count in [2, 12, 13] {
            let pages = LessonBookPages(count: count, current: 0, unlocked: true)
            XCTAssertEqual(pages.descriptors.map(\.id), Array(0..<count))
            XCTAssertTrue(pages.descriptors.allSatisfy { !$0.hasCompanion })
            for reduced in [false, true] {
                let calendar = count > 2
                let reader = pages.configuration(axis: calendar ? .vertical : .horizontal, reduceMotion: reduced)
                XCTAssertEqual(reader.transitionStyle, reduced ? .scroll : .pageCurl)
                XCTAssertEqual(reader.axis, calendar ? .vertical : .horizontal)
                XCTAssertEqual(reader.spineLocation, calendar ? .minimum : .maximum)
                XCTAssertEqual(reader.layoutDirection, .rightToLeft)
                XCTAssertEqual(reader.reduceMotion, reduced)
                XCTAssertFalse(reader.allowsTapToTurn)
            }
        }
    }

    func testBookIsMeasuredInWholePointsOnItsNativeAxis() {
        // The calendar on a 3x phone, where a one-line question leaves a third of a point.
        let book = CGSize(width: 416, height: 611.3333129882812).bookViewport
        XCTAssertEqual(book, CGSize(width: 416, height: 611))
        XCTAssertEqual(CGSize(width: 560, height: 900).bookViewport, CGSize(width: 560, height: 900))
    }

    func testLockedAndSinglePageLessonsHaveNoTurnControls() {
        for (count, current, enabled) in [(12, 6, false), (1, 0, true), (1, 0, false)] {
            let pages = LessonBookPages(count: count, current: current, unlocked: enabled)
            XCTAssertFalse(pages.showsReader)
            XCTAssertFalse(pages.nextEnabled)
            XCTAssertFalse(pages.previousEnabled)
        }
        for task in HebrewCalendarEngine.deal(level: .little) {
            let pages = LessonBookPages(count: task.pages.count, current: task.startPage, unlocked: task.canFlip)
            XCTAssertFalse(pages.showsReader)
            var progress = CalendarProgress(task)
            for (i, date) in task.targets.enumerated() {
                XCTAssertEqual(progress.tap(date), i + 1 == task.targets.count ? .complete : .found)
                XCTAssertEqual(progress.tap(date), .ignored)
            }
            XCTAssertEqual(progress.found, task.targets)
        }
    }

    func testCalendarControlsStopAtBothEndsAndStartOnEachTasksMonth() {
        for level in [Level.big, .teen] {
            for task in HebrewCalendarEngine.deal(level: level) {
                var progress = CalendarProgress(task)
                XCTAssertEqual(progress.page, task.startPage)
                let originalPrompt = task.prompt
                for index in task.pages.indices {
                    progress.page = index
                    let pages = LessonBookPages(count: task.pages.count, current: index, unlocked: task.canFlip)
                    XCTAssertTrue(pages.showsReader)
                    XCTAssertEqual(pages.previousEnabled, index > 0)
                    XCTAssertEqual(pages.nextEnabled, index < task.pages.count - 1)
                    XCTAssertEqual(progress.task.prompt, originalPrompt)
                    XCTAssertTrue(progress.found.isEmpty)
                    XCTAssertNil(progress.wrong)
                }
                for target in task.targets {
                    progress.page = (target.monthIndex + 1) % task.pages.count
                    XCTAssertEqual(progress.tap(target), .ignored)
                    progress.page = target.monthIndex
                    XCTAssertEqual(progress.tap(target), .complete)
                }
            }
        }
    }

    func testCalendarRetainsSelectionsAndRejectsTouchesFromOffscreenPages() {
        let a = CalendarTarget(monthIndex: 0, day: 1), b = CalendarTarget(monthIndex: 1, day: 1)
        let task = CalendarTask(year: 5786, pages: HebrewCalendarEngine.yearPages(5786),
                                startPage: 0, canFlip: true, showGregorian: false,
                                prompt: "סמנו את היום הראשון בכל אחד משני החודשים",
                                hintText: "א׳", targets: [a, b])
        var state = CalendarProgress(task)
        XCTAssertEqual(state.tap(a), .found)
        XCTAssertEqual(state.tap(b), .ignored)
        state.page = 1
        XCTAssertEqual(state.tap(CalendarTarget(monthIndex: 1, day: 2)), .retry)
        XCTAssertEqual(state.found, [a])
        state.page = 0
        XCTAssertEqual(state.tap(a), .ignored)
        state.page = 1
        XCTAssertEqual(state.tap(b), .complete)
        XCTAssertNil(state.wrong)
        XCTAssertEqual(state.found, [a, b])
        XCTAssertTrue(CalendarProgress(task).found.isEmpty)
    }

    func testAmidahHintReachesTheRightPageWithoutChangingAnswers() {
        XCTAssertTrue(AmidahPages.compact(599))
        XCTAssertFalse(AmidahPages.compact(600))
        XCTAssertEqual(AmidahPages.pages, [1...10, 11...19])
        var round = AmidahPages(nil, [.rain, .come, .miracles])
        XCTAssertEqual(round.page, 0)
        XCTAssertNil(round.put(.rain, on: 2))
        round.reveal(.come)
        XCTAssertEqual(round.page, 1)
        XCTAssertNil(round.put(.come, on: 17))
        round.page = 0
        XCTAssertEqual(round.placed, [.rain: 2, .come: 17])
        XCTAssertEqual(round.put(.miracles, on: 9), false)
        round.reveal(.miracles)
        XCTAssertEqual(round.page, 1)
        XCTAssertEqual(round.put(.miracles, on: 18), true)
        XCTAssertEqual(round.placed.count, 3)
        XCTAssertEqual(AmidahPages(nil, [.fast]).page, 0)
    }

    @MainActor func testADropDoesNotRepeatTheNameThatWasReadInTheHand() {
        let reader = BoardReader()
        let lion = Reading("אר|יה", "aʁ|jˈe"), again = Reading("נ|סו שוב", "na|sˈu ʃˈuv")
        reader.soundOn = false
        reader.drop { XCTAssertEqual(reader.rest([lion]), [lion]) }
        reader.lift(lion)
        XCTAssertEqual(reader.rest([lion]), [lion])
        reader.drop { XCTAssertEqual(reader.rest([lion, again]), [again]) }
        // A tap or a long press after the drop still reads it.
        XCTAssertEqual(reader.rest([lion, again]), [lion, again])
    }

    @MainActor func testHostedPageAndTrayUseOneDestinationForBothTapOrdersAndDrops() {
        let reader = BoardReader()
        reader.soundOn = false
        let pairs = Pairs(reader: reader)
        let id = UUID(), rect = CGRect(x: 6, y: 40, width: 260, height: 36)
        let center = CGPoint(x: rect.midX, y: rect.midY)
        var calls = [String]()
        let card = Pairs.Card(key: 17, read: { calls.append("blessing") })
        pairs.keep(id, Pairs.Place(space: "amidah", frame: rect, screen: rect, card: card))
        pairs.keep(UUID(), Pairs.Cards())
        pairs.tapped("amidah", at: center, read: { calls.append("blessing") }, click: {})
        XCTAssertEqual(pairs.ring, rect)
        pairs.tap("amidah", read: { calls.append("slip") }, drop: { point in
            XCTAssertEqual(point, center)
            pairs.answers += 1
        }, otherwise: { XCTFail("Tap should place the slip") })
        XCTAssertEqual(calls, ["blessing", "slip"])
        XCTAssertNil(pairs.ring)
        pairs.tapped("amidah", at: center, read: {}, click: { pairs.answers += 1 })
        XCTAssertNil(pairs.ring)
        pairs.drop("amidah", center) { calls.append("drop") }
        XCTAssertEqual(Array(calls.suffix(2)), ["blessing", "drop"])
        pairs.tapped("amidah", at: center, read: {}, click: {})
        pairs.forget(id)
        XCTAssertNil(pairs.ring)
    }
}
