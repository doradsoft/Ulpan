import AVFoundation
import XCTest
@testable import Ulpan

final class LightSequenceTests: XCTestCase {
    func testSharedQuestionSoundsAndLevelRules() throws {
        let card = try XCTUnwrap(Catalog.shared.cards.first { $0.id == "LIGHT_SEQUENCE" })
        XCTAssertEqual(card.levels, [.little, .big, .teen])
        XCTAssertNotNil(Reading.lookup(LightSequenceRun.question))
        var unique = Set<Data>()
        for index in 0..<6 {
            let url = try XCTUnwrap(LightSounds.url(index))
            let player = try AVAudioPlayer(contentsOf: url)
            XCTAssertEqual(player.numberOfChannels, 1)
            XCTAssertEqual(player.format.sampleRate, 22_050)
            XCTAssertGreaterThan(player.duration, 0)
            XCTAssertLessThan(player.duration, 0.33)
            XCTAssertTrue(unique.insert(try Data(contentsOf: url)).inserted)
        }
        for (level, count, opening, duration) in [(Level.little, 3, 2, 600), (.big, 4, 3, 450), (.teen, 6, 4, 330)] {
            let run = LightSequenceRun(level: level)
            XCTAssertEqual(run.count, count)
            XCTAssertEqual(run.initial, opening)
            XCTAssertEqual(run.flashMilliseconds, duration)
        }
    }

    /// Check the entire demonstration, including the dark interval after every flash.
    private func watch(_ run: inout LightSequenceRun) {
        XCTAssertEqual(run.phase, .lead)
        XCTAssertEqual(run.delay, 300)
        XCTAssertFalse(run.tap(0))
        run.tick()
        for (index, light) in run.sequence.enumerated() {
            XCTAssertTrue((0..<run.count).contains(light))
            XCTAssertEqual(run.phase, .flash(index))
            XCTAssertEqual(run.lit, light)
            XCTAssertEqual(run.delay, run.flashMilliseconds)
            XCTAssertFalse(run.tap(light))
            run.tick()
            XCTAssertEqual(run.phase, .gap(index))
            XCTAssertNil(run.lit)
            XCTAssertEqual(run.delay, 180)
            XCTAssertFalse(run.tap(light))
            run.tick()
        }
        XCTAssertEqual(run.phase, .input(0))
        XCTAssertNil(run.delay)
        XCTAssertNil(run.lit)
    }

    @MainActor func testEveryWinAddsOneAndOnlyTheFullyRecalledLengthCounts() {
        for level in [Level.little, .big, .teen] {
            var run = LightSequenceRun(level: level)
            XCTAssertFalse(run.finish())
            XCTAssertFalse(run.tap(0))
            run.start()
            XCTAssertEqual(run.sequence.count, run.initial)
            for _ in 0..<18 {
                watch(&run)
                let prior = run.sequence
                let score = run.recalled
                for light in prior.dropLast() {
                    XCTAssertTrue(run.tap(light))
                    XCTAssertEqual(run.lit, light)
                    XCTAssertEqual(run.delay, 170)
                    run.tick()
                    XCTAssertNil(run.lit)
                    XCTAssertEqual(run.recalled, score)
                }
                XCTAssertTrue(run.tap(prior.last!))
                XCTAssertEqual(run.phase, .won)
                XCTAssertEqual(run.recalled, prior.count)
                XCTAssertEqual(run.sequence.count, prior.count + 1)
                XCTAssertEqual(Array(run.sequence.dropLast()), prior)
                XCTAssertFalse(run.tap(0))
                run.tick()
            }
            watch(&run)
            let earned = run.recalled
            let first = run.sequence[0]
            XCTAssertTrue(run.tap((first + 1) % run.count))
            XCTAssertEqual(run.phase, .missed)
            XCTAssertEqual(run.recalled, earned)
            XCTAssertFalse(run.tap(first))
            let priorOpening = Array(run.sequence.prefix(run.initial))
            run.start()
            XCTAssertEqual(run.recalled, 0)
            XCTAssertEqual(run.sequence.count, run.initial)
            XCTAssertNotEqual(run.sequence, priorOpening)
            watch(&run)
        }
    }

    @MainActor func testReplayAndResumeResetTheCursorAndFinishStopsAllInput() {
        var run = LightSequenceRun(level: .teen)
        run.pause()
        run.resume()
        XCTAssertEqual(run.phase, .ready)
        run.start()
        let opening = run.sequence
        run.tick()
        run.pause()
        XCTAssertEqual(run.phase, .paused)
        XCTAssertNil(run.delay)
        XCTAssertNil(run.lit)
        XCTAssertFalse(run.tap(opening[0]))
        run.resume()
        watch(&run)
        XCTAssertFalse(run.tap(-1))
        XCTAssertFalse(run.tap(6))
        XCTAssertTrue(run.tap(opening[0]))
        run.replay()
        XCTAssertEqual(run.sequence, opening)
        XCTAssertNil(run.lit)
        watch(&run)
        XCTAssertTrue(run.tap(opening[0]))
        run.pause()
        run.resume()
        XCTAssertEqual(run.sequence, opening)
        watch(&run)
        XCTAssertTrue(run.finish())
        XCTAssertFalse(run.finish())
        run.pause()
        run.resume()
        run.replay()
        run.start()
        XCTAssertEqual(run.phase, .finished)
        XCTAssertFalse(run.tap(opening[0]))
        XCTAssertNil(run.delay)
    }

    @MainActor func testBestLengthPersistsPerLevelWithoutSavingPartialRuns() throws {
        let suite = "LightSequenceTests.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suite))
        defer { defaults.removePersistentDomain(forName: suite) }
        var run = LightSequenceRun(level: .big)
        run.start()
        watch(&run)
        let sequence = run.sequence
        XCTAssertTrue(run.tap(sequence[0]))
        XCTAssertEqual(run.best(in: defaults), 0)
        for light in sequence.dropFirst() { XCTAssertTrue(run.tap(light)) }
        XCTAssertEqual(run.best(in: defaults), 3)
        XCTAssertEqual(LightSequenceRun(level: .big).best(in: defaults), 3)
        XCTAssertEqual(LightSequenceRun(level: .little).best(in: defaults), 0)
        XCTAssertEqual(LightSequenceRun(level: .teen).best(in: defaults), 0)
        XCTAssertEqual(defaults.persistentDomain(forName: suite)?.count, 1)
    }
}
