import AVFoundation
import XCTest
@testable import Ulpan

final class ListeningTests: XCTestCase {
    private let book = ListeningBook.shared

    @MainActor func testLevelsSoundsPicturesAndQuestions() throws {
        for id in ["HAMAN", "SEA_LAND"] {
            let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == id })
            XCTAssertEqual(card.levels, Level.allCases)
        }
        XCTAssertNotNil(Reading.lookup(ListeningGame.seaQuestion.text))
        XCTAssertNotNil(Reading.lookup(ListeningGame.hamanQuestion.text))
        for name in ["gragger", "splash"] {
            let player = try AVAudioPlayer(contentsOf: XCTUnwrap(ListeningSounds.url(name)))
            XCTAssertGreaterThan(player.duration, 0.2)
        }
        for thing in book.sea.things + book.haman.names { XCTAssertNotNil(Art.load(thing.art), thing.art) }
    }

    func testDealsFitTheirLevels() {
        var verses = Set<String>()
        for _ in 0..<40 {
            for level in Level.allCases {
                for round in book.deal("SEA_LAND", level) {
                    XCTAssertFalse(round.haman)
                    XCTAssertEqual(round.calls.count, [4, 6, 8, 10][level.rawValue])
                    for call in round.calls {
                        guard let art = call.art else { continue }
                        XCTAssertEqual(book.sea.things.first { $0.art == art }?.side, call.target.rawValue)
                    }
                    guard level != .baby else { continue }
                    let places = [CallPlace.land] + round.calls.map(\.target)
                    let stays = zip(places, places.dropFirst()).map { $0 == $1 }
                    XCTAssertGreaterThanOrEqual(stays.filter { $0 }.count, 2)
                    XCTAssertGreaterThanOrEqual(stays.filter { !$0 }.count, 3)
                }
                let megillah = book.deal("HAMAN", level)
                XCTAssertEqual(megillah.count, 3)
                for round in megillah {
                    XCTAssertTrue(round.haman)
                    for call in round.calls {
                        XCTAssertEqual(call.spoken.spans.count, call.spoken.sounds.count)
                        let named = call.spoken.text.split(separator: " ").contains { word in
                            word == "המן" || word.count == 4 && word.hasSuffix("המן")
                        }
                        XCTAssertEqual(call.target == .land, named, call.spoken.text)
                    }
                    if let source = round.source { verses.insert(source) }
                }
                // Only נוער meets a verse without him.
                let empty = megillah.filter { round in !round.calls.contains { $0.target == .land } }
                XCTAssertEqual(empty.count, level == .teen ? 1 : 0)
            }
        }
        XCTAssertEqual(verses, Set(book.haman.verses.map(\.source)))
    }

    private func sea(_ targets: CallPlace..., window: Int = 1000) -> CallRun {
        CallRun(ListeningRound(calls: targets.map { ListeningCall(spoken: Reading("ים", "jˈam"), target: $0, hold: 1000) },
                               pace: ListeningPace(window: window, rest: 400), start: .land))
    }

    private func haman(_ targets: CallPlace..., window: Int = 1000, hush: Int = 1000) -> CallRun {
        CallRun(ListeningRound(calls: targets.map { ListeningCall(spoken: Reading("ה|מן", "ha|mˈan"), target: $0, hold: 300) },
                               pace: ListeningPace(window: window, noise: 1500, hush: hush), start: .sea))
    }

    private func hear(_ run: inout CallRun) {
        run.open()
        run.spoken()
    }

    private func wait(_ run: inout CallRun, _ time: Int) {
        for _ in 0..<(time / 40) { run.tick(40) }
    }

    func testJumpAndStayUntilTheRunEnds() {
        var run = sea(.sea, .sea, .land)
        run.start()
        XCTAssertEqual(run.place, .land)
        hear(&run)
        run.move(to: .sea)
        XCTAssertEqual(run.phase, .rest)
        wait(&run, 400)
        hear(&run)
        XCTAssertEqual(run.phase, .react)
        wait(&run, 1000)
        XCTAssertEqual(run.index, 2)
        run.open()
        run.move(to: .land)
        XCTAssertEqual(run.phase, .open)
        run.spoken()
        wait(&run, 400)
        XCTAssertEqual(run.phase, .done)
    }

    func testMistakesAtSeaStartOver() {
        var run = sea(.land, .sea)
        run.start()
        hear(&run)
        wait(&run, 1000)
        hear(&run)
        wait(&run, 960)
        XCTAssertEqual(run.phase, .react)
        wait(&run, 40)
        XCTAssertEqual(run.phase, .missed)
        run.retry()
        XCTAssertEqual(run.index, 0)
        hear(&run)
        run.move(to: .sea)
        XCTAssertEqual(run.phase, .missed)
        run.retry()
        XCTAssertEqual(run.place, .land)
    }

    func testNoiseOnlyAtHamanAndThenQuiet() {
        var run = haman(.sea, .land, .sea)
        run.start()
        hear(&run)
        wait(&run, 320)
        hear(&run)
        run.move(to: .land)
        XCTAssertEqual(run.phase, .noise)
        wait(&run, 1520)
        XCTAssertEqual(run.phase, .hush)
        run.move(to: .sea)
        wait(&run, 400)
        XCTAssertEqual(run.index, 2)
        run.move(to: .land)
        XCTAssertEqual(run.phase, .missed)

        var loud = haman(.land)
        loud.start()
        hear(&loud)
        loud.move(to: .land)
        wait(&loud, 2520)
        XCTAssertEqual(loud.phase, .missed)

        var early = haman(.land)
        early.start()
        early.move(to: .land)
        XCTAssertEqual(early.phase, .missed)
    }

    func testToddlersAreWaitedForAndACutCallIsHeardAgain() {
        var run = haman(.sea, .land, window: 0, hush: 0)
        run.start()
        hear(&run)
        wait(&run, 320)
        hear(&run)
        wait(&run, 20_000)
        XCTAssertEqual(run.phase, .react)
        run.move(to: .land)
        wait(&run, 20_000)
        XCTAssertEqual(run.phase, .hush)
        run.move(to: .sea)
        wait(&run, 400)
        XCTAssertEqual(run.phase, .done)

        var cut = sea(.sea)
        cut.start()
        cut.open()
        cut.move(to: .sea)
        cut.rewind()
        XCTAssertEqual(cut.phase, .listen)
        XCTAssertEqual(cut.place, .land)
    }

    func testOnlyRepeatedTurnsMakeNoise() {
        var rattle = Rattle()
        rattle.pulse(1000)
        XCTAssertFalse(rattle.on(1001))
        rattle.pulse(1600)
        XCTAssertFalse(rattle.on(1601))
        rattle.pulse(1900)
        XCTAssertTrue(rattle.on(1901))
        XCTAssertFalse(rattle.on(2320))
        rattle.burst(3000)
        XCTAssertTrue(rattle.on(3799))
        for step in 0...20 { rattle.follow(0, CGFloat(step * 30), least: 22, 5000 + step * 10) }
        XCTAssertFalse(rattle.on(5201))
        for step in 0...6 { rattle.follow(0, step % 2 == 0 ? 0 : 60, least: 22, 6000 + step * 100) }
        XCTAssertTrue(rattle.on(6601))
    }

    func testTheWholeVerseFitsTheScroll() {
        for verse in book.haman.verses {
            let text = verse.phrases.map(\.reading.text).joined(separator: " ")
            XCTAssertGreaterThan(VerseText.fit(text, in: CGSize(width: 290, height: 200)), 15, verse.source)
        }
    }
}
