import AVFoundation
import XCTest
@testable import Ulpan

final class ShofarTests: XCTestCase {
    private let sets: [ShofarSet] = [.tashrat, .tashat, .tarat]
    private var time = 0

    private func blow(_ run: inout ShofarRun, _ length: Int) -> ShofarRun.Blown? {
        time += 5000 // Pauses are free.
        XCTAssertTrue(run.press(time))
        time += length
        return run.release(time)
    }

    func testCardSoundAndVoicedQuestions() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "SHOFAR" })
        XCTAssertEqual(card.levels, Level.allCases)
        let player = try AVAudioPlayer(contentsOf: XCTUnwrap(ShofarSound.url))
        XCTAssertEqual(player.numberOfChannels, 1)
        XCTAssertGreaterThan(player.duration, Double(ShofarRun.breath) / 1000)
        for level in Level.allCases {
            for _ in 0..<20 {
                let rounds = ShofarRound.deal(level)
                XCTAssertEqual(rounds.count, [3, 3, 4, 5][level.rawValue])
                XCTAssertEqual(rounds.filter { $0.mode == .echo }.count, [0, 1, 1, 2][level.rawValue])
                let plain = rounds.filter { $0.mode != .echo }.map(\.set)
                XCTAssertEqual(Set(plain).count, plain.count)
                if level >= .big { XCTAssertEqual(Set(plain), Set(sets)) }
                for round in rounds {
                    XCTAssertNotNil(Reading.lookup(round.question), round.question)
                    XCTAssertNotNil(Reading.lookup(round.set.rawValue))
                }
            }
        }
    }

    func testTekiahIsNeverShorterThanTheLongestAcceptedMiddle() {
        for level in [Level.little, .big, .teen] {
            for set in sets {
                var run = ShofarRun(set, level: level)
                XCTAssertEqual(run.targetUnits, set == .tashrat ? 18 : 9)
                XCTAssertEqual(blow(&run, run.target - 1), .short)
                XCTAssertEqual(run.part, 0)
                XCTAssertEqual(blow(&run, run.target), .note)
                var middle = 0
                while run.parts[run.part] != .tekiah {
                    let length = run.limit(run.part)
                    middle += length
                    XCTAssertEqual(blow(&run, length), .note)
                }
                XCTAssertEqual(middle, run.target)
                let kept = run.notes
                XCTAssertEqual(blow(&run, run.target - 1), .short)
                XCTAssertEqual(run.notes, kept)
                XCTAssertEqual(blow(&run, run.target), .done)
                XCTAssertFalse(run.press(time))
            }
        }
    }

    func testLongSoundResetsTheMiddleAndKeepsTheFirstTekiah() {
        var run = ShofarRun(.tashrat, level: .big)
        _ = blow(&run, run.target)
        _ = blow(&run, 600)
        XCTAssertEqual(blow(&run, 901), .long)
        XCTAssertEqual(run.notes.map(\.count), [1, 0, 0, 0])
        for _ in 0..<3 { _ = blow(&run, 600) }
        for _ in 0..<8 { _ = blow(&run, 100) }
        XCTAssertEqual(run.notes.map(\.count), [1, 3, 8, 0])
        XCTAssertTrue(run.press(1_000_000))
        XCTAssertNil(run.tick(1_000_300))
        XCTAssertEqual(run.tick(1_000_301), .long)
        XCTAssertNil(run.release(1_000_900))
        XCTAssertEqual(run.notes.map(\.count), [1, 0, 0, 0])
        XCTAssertEqual(run.part, 1)
    }

    func testShortGroansExtraSobsToddlersAndInterruptions() {
        var groans = ShofarRun(.tashat, level: .little)
        _ = blow(&groans, groans.target)
        XCTAssertEqual(blow(&groans, groans.unit), .short)
        XCTAssertEqual(blow(&groans, groans.unit + 1), .note)
        var sobs = ShofarRun(.tarat, level: .little)
        _ = blow(&sobs, sobs.target)
        for _ in 0..<9 { _ = blow(&sobs, 80) }
        XCTAssertEqual(blow(&sobs, 80), .extra)
        XCTAssertTrue(sobs.press(time + 10))
        sobs.cancel()
        XCTAssertNil(sobs.release(time + 9000))
        XCTAssertEqual(blow(&sobs, sobs.target), .done)
        var baby = ShofarRun(.shevarim, level: .baby)
        XCTAssertEqual(blow(&baby, 4000), .note)
        XCTAssertEqual(baby.notes, [[600]])
        _ = blow(&baby, 20)
        XCTAssertEqual(blow(&baby, 20), .done)
    }

    func testExampleIsASetTheGameWouldAccept() {
        for level in Level.allCases {
            for set in ShofarSet.allCases {
                var run = ShofarRun(set, level: level)
                let example = run.example(60_000)
                XCTAssertTrue(example.ended)
                XCTAssertFalse(example.sounding)
                XCTAssertTrue(run.example(1).sounding)
                for length in example.notes.flatMap({ $0 }) { XCTAssertNotEqual(blow(&run, length), .long) }
                XCTAssertTrue(run.done)
            }
        }
    }
}
