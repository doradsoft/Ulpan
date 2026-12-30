import AVFoundation
import Combine

/// How a line that a board waits for ended.
enum Heard { case whole, silent, stopped }

@MainActor
private final class Outcome { var heard = Heard.stopped }

@MainActor
final class BoardReader: NSObject, ObservableObject, AVSpeechSynthesizerDelegate {
    @Published var soundOn = true {
        didSet { if !soundOn { stop() } }
    }
    @Published private(set) var failed = false
    @Published private var active: Reading?
    @Published private var syllable: Int?
    private let engine = HebrewSpeech()
    private let system = AVSpeechSynthesizer()
    private var fallback: AVSpeechUtterance?
    private var player: AVAudioPlayer?
    private var playback: Task<Void, Never>?
    private var preparation: Task<Void, Never>?
    /// The names that are read before an answer that waits for them.
    private var waiting: Task<Void, Never>?
    /// Names that wait for the one that is read now.
    private var following = [Reading]()
    /// Current and pending parts of committed selections, including deliberate repeats.
    @Published private(set) var choiceLines = [Reading]()
    private var afterChoices: (() -> Void)?
    private var requested: Reading?
    private var polite = false
    /// The thing in the hand, or the one that was dropped last. Its name is read when it is lifted, and its drop does not read it again.
    private var lifted: Reading?
    private var dropping = false
    /// Whether an answer waits for the names that are read now.
    private var patient = false
    private var turn = 0
    /// The place of the word that is read by itself, in the line that shows it.
    @Published private var excerpt: (line: Reading, word: Range<String.Index>)?
    /// The language prompt on the board, and how many times it started.
    private var prompt = [Reading]()
    private var heard = 0

    override init() {
        super.init()
        system.delegate = self
    }

    // The same unpointed word can mean a sign, an object or a color.
    // The lesson supplies its own readings before the general vocabulary.
    private var vocabulary = [String: Reading]()
    private var level: Level = .little

    func useVocabulary(for lesson: Lesson, level: Level) {
        self.level = level
        vocabulary.removeAll(keepingCapacity: true)
        if lesson.id == "WEEKDAYS" {
            for day in WeekDay.allCases { vocabulary[day.label] = day.reading }
        }
        if lesson.topics.contains("NIQQUD") {
            for sign in Niqqud.allCases {
                let label = sign.label
                vocabulary[label.text] = label
            }
        }
        if let topic = lesson.topics.first, lesson.id.hasPrefix(topic + "_"), let pack = ServicePack.all[topic] {
            // These cards share their prompts and spoken labels in answer_labels.tsv.
            for text in pack.vocabulary { vocabulary[text] = answerReading(text) }
        }
        if let map = ServiceMap.map(for: lesson) {
            for text in map.vocabulary { vocabulary[text] = answerReading(text) }
        }
    }

    /// Phrases that a game puts together, such as an amount or a time.
    private func composed(_ text: String) -> Reading? {
        Money.reading(of: text) ?? Length.reading(of: text) ?? Kitchen.reading(of: text) ?? WeekStep.reading(of: text) ?? DayTime.reading(of: text)
            ?? TimeLength.reading(of: text) ?? Celsius.reading(of: text) ?? WorldMoney.reading(of: text) ?? TableMeal.reading(of: text)
    }

    func reading(_ text: String) -> Reading? { vocabulary[text] ?? Reading.lookup(text) ?? composed(text) }

    func highlight(for reading: Reading) -> Range<String.Index>? {
        guard active == reading, let syllable, reading.spans.indices.contains(syllable) else { return nil }
        return reading.spans[syllable]
    }

    // Spelling and letter tracing use the precise audio span above at every level.
    func emphasis(for reading: Reading) -> Range<String.Index>? {
        if let excerpt, excerpt.line == reading { return excerpt.word }
        guard let span = highlight(for: reading) else { return nil }
        return reading.emphasis(span, level: level)
    }

    func prepare(_ readings: [Reading]) {
        preparation?.cancel()
        preparation = Task { [engine] in
            var seen = Set<Reading>()
            for reading in readings where seen.insert(reading).inserted {
                guard !Task.isCancelled else { return }
                _ = await engine.clip(reading)
            }
        }
    }

    func stop() {
        if !choiceLines.isEmpty { choiceLines.removeAll() }
        afterChoices = nil
        playback?.cancel()
        playback = nil
        waiting?.cancel()
        waiting = nil
        following.removeAll()
        requested = nil
        patient = false
        player?.stop()
        player = nil
        fallback = nil
        system.stopSpeaking(at: .immediate)
        active = nil
        syllable = nil
        excerpt = nil
        failed = false
    }

    /// What `act` reads waits for what is read now, so that both names of a pair are heard, one after the other.
    func politely(_ act: () -> Void) {
        let before = polite
        polite = true
        act()
        polite = before
    }

    /// Something is lifted, and its name is read once for the whole drag. After a quick drag it goes on until the next one.
    func lift(_ reading: Reading) {
        if choiceLines.isEmpty { stop() }
        politely { preview(reading) }
        lifted = reading
        patient = true
    }

    func lift(_ text: String) { lift(previewed(text)) }

    /// What was lifted is dropped. `act` does not read its name again, and what it does read waits for the names that are read now.
    func drop(_ act: () -> Void) {
        let before = dropping
        dropping = true
        politely(act)
        dropping = before
    }

    /// What is still to be read of `lines`.
    func rest(_ lines: [Reading]) -> [Reading] { dropping ? lines.filter { $0.text != lifted?.text } : lines }

    /// The names that wait are not needed any more.
    func forget() { following.removeAll() }

    /// Whether nothing is read and nothing waits to be read.
    var idle: Bool { playback == nil }

    /// Reads one line for a board that answers to the voice itself. `.silent` means that no voice
    /// was heard, and `.stopped` that something else interrupted it.
    func narrate(_ reading: Reading, onSyllable: @escaping (Int) -> Void) async -> Heard {
        guard soundOn else { return .silent }
        stop()
        turn += 1
        let mine = turn
        let outcome = Outcome()
        let job = Task { [weak self] in
            guard let self else { return }
            let clip = await engine.clip(reading)
            guard !Task.isCancelled else { return }
            if let clip { await playPCM(clip, onSyllable: onSyllable) } else { failed = true }
            guard !Task.isCancelled else { return }
            outcome.heard = failed ? .silent : .whole
        }
        playback = job
        // The board may go away in the middle of the line.
        await withTaskCancellationHandler { await job.value } onCancel: { job.cancel() }
        if turn == mine {
            playback = nil
            syllable = nil
        }
        return outcome.heard
    }

    func say(_ text: String) {
        guard !text.isEmpty else { return }
        read(reading(text) ?? Reading(text, ""))
    }

    /// A pack with its own voice never depends on an installed system voice.
    func say(_ text: String, in pack: LanguagePack) {
        guard soundOn, !text.isEmpty else { return }
        if let reading = pack.reading(text) { return read(reading) }
        stop()
        guard pack.speaker == nil, pack.pronunciations == nil else { failed = true; return }
        _ = speak(text, locale: pack.locale)
    }

    /// Every further `replay` of the same prompt changes between regular speed and `SpeechClip.slowSpeed`.
    func recite(_ lines: [Reading], replay: Bool) {
        guard soundOn, !lines.isEmpty else { return }
        let speed = nextSpeed(lines, replay: replay)
        play(lines, speed: speed) { [weak self] in self?.heard += 1 }
    }

    func recite(_ text: String, in pack: LanguagePack, replay: Bool) {
        if let reading = pack.reading(text) { return recite([reading], replay: replay) }
        guard soundOn, pack.speaker == nil, pack.pronunciations == nil else { return say(text, in: pack) }
        let speed = nextSpeed([Reading(text, "")], replay: replay)
        stop()
        if speak(text, locale: pack.locale, speed: speed) != nil { heard += 1 }
    }

    private func nextSpeed(_ lines: [Reading], replay: Bool) -> Float {
        if !replay || lines != prompt { heard = 0 }
        prompt = lines
        return heard.isMultiple(of: 2) ? 1 : SpeechClip.slowSpeed
    }

    func previewWord(_ index: Int, of line: Reading) {
        play([line.word(index)], within: (line, line.words[index]))
    }

    func previewWord(_ index: Int, of text: String, in pack: LanguagePack) {
        if let line = pack.reading(text) { return previewWord(index, of: line) }
        say(Reading(text, "").word(index).text, in: pack)
    }

    func preview(_ reading: Reading) { read(reading) }

    func preview(_ text: String) {
        guard soundOn, !text.isEmpty else { return }
        read(previewed(text))
    }

    private func previewed(_ text: String) -> Reading { vocabulary[text] ?? answerReading(text) ?? composed(text) ?? Reading(text, "") }

    func read(_ reading: Reading, followedBy: [Reading] = []) {
        play([reading] + followedBy)
    }

    /// A new selection interrupts the prompt, never a selection already being pronounced.
    func choose(_ meaning: String, after english: Reading? = nil) {
        guard soundOn, !meaning.isEmpty else { return }
        let translation = reading(meaning) ?? Reading(meaning, "")
        enqueue([english].compactMap { $0 } + [translation])
    }

    func spell(_ inserted: String, in language: ExerciseLanguage) {
        guard soundOn, !inserted.isEmpty else { return }
        enqueue(LanguageLibrary.shared.letters(inserted, in: language))
    }

    private func enqueue(_ lines: [Reading]) {
        guard !lines.isEmpty else { return }
        if choiceLines.isEmpty {
            play(lines, choice: true)
        } else {
            choiceLines += lines
            // A later attempt supersedes a pending retry or a prompt it has already answered.
            afterChoices = nil
        }
    }

    /// Speaks the name of the wrong pick first, so that the player hears what was picked.
    func retry(after name: String? = nil) {
        let again = Reading("נ|סו שוב", "na|sˈu ʃˈuv")
        let names = rest(name.map { [reading($0) ?? Reading($0, "")] } ?? [])
        play(names + [again], cue: "uh_oh", cueBefore: names.count)
    }

    func applaud(last: Bool, after name: String? = nil) {
        let words = name.map { [reading($0) ?? Reading($0, "")] } ?? []
        play(words, after: "applause", brief: !last)
    }

    private func play(_ lines: [Reading], cue: String? = nil, cueBefore: Int = 0, after: String? = nil, brief: Bool = false,
                      speed: Float = 1, within: (line: Reading, word: Range<String.Index>)? = nil,
                      choice: Bool = false, onStart: (() -> Void)? = nil) {
        guard soundOn else { return }
        if !polite { lifted = nil }
        let name = cue == nil && after == nil, readings = rest(lines)
        if name, readings.isEmpty { return }
        if !choiceLines.isEmpty {
            // Feedback or the next instruction follows the last translation. A preview cannot replace it.
            if afterChoices == nil || !name || onStart != nil {
                afterChoices = { [weak self] in
                    self?.play(readings, cue: cue, cueBefore: cueBefore, after: after, brief: brief,
                               speed: speed, within: within, onStart: onStart)
                }
            }
            return
        }
        func short(_ all: [Reading]) -> Bool { all.reduce(0) { $0 + $1.spans.count } <= 10 }
        if !choice, polite, name, playback != nil {
            for reading in readings where reading != requested && !following.contains(reading) { following.append(reading) }
            // An answer does not wait for whole sentences.
            patient = requested != nil && requested == lifted || short(following + [requested].compactMap { $0 })
            return
        }
        let before = patient && !name ? playback : nil
        if before == nil { stop() }
        if choice { choiceLines = readings }
        waiting = before
        excerpt = within
        patient = polite && name && short(readings)
        if name { requested = readings.first }
        turn += 1
        let mine = turn
        playback = Task { [weak self] in
            await before?.value
            guard let self, !Task.isCancelled else { return }
            var queue = readings, index = -1
            while true {
                let reading: Reading
                if choice {
                    guard let first = choiceLines.first else { break }
                    reading = first
                } else {
                    if queue.isEmpty {
                        guard name, !following.isEmpty else { break }
                        queue.append(following.removeFirst())
                    }
                    reading = queue.removeFirst()
                }
                index += 1
                requested = reading
                guard !Task.isCancelled else { return }
                if index == cueBefore, let cue, let clip = SpeechClip.recording(cue, brief: brief) {
                    await playPCM(clip)
                    guard !Task.isCancelled else { return }
                }
                let clip = await engine.clip(reading)
                guard !Task.isCancelled else { return }
                active = reading
                if let clip {
                    if index == 0 { onStart?() }
                    await playPCM(clip, speed: speed)
                } else if reading.speaker == Reading.hebrewSpeaker {
                    await useInstalledVoice(for: reading)
                } else {
                    failed = true
                }
                guard !Task.isCancelled else { return }
                active = nil
                syllable = nil
                excerpt = nil
                if choice { choiceLines.removeFirst() }
            }
            if !Task.isCancelled, let after, let clip = SpeechClip.recording(after, brief: brief) {
                await playPCM(clip)
            }
            if turn == mine {
                playback = nil
                requested = nil
                let next = afterChoices
                afterChoices = nil
                next?()
            }
        }
    }

    private func playPCM(_ clip: SpeechClip, speed: Float = 1, onSyllable: ((Int) -> Void)? = nil) async {
        guard let audio = try? AVAudioPlayer(data: clip.wav) else {
            failed = true
            return
        }
        // The rate keeps the pitch, and currentTime keeps following the recording.
        audio.enableRate = speed != 1
        if speed != 1 { audio.rate = speed }
        guard audio.play() else {
            failed = true
            return
        }
        player = audio
        while !Task.isCancelled, audio.isPlaying {
            let sample = Int(audio.currentTime * Double(SpeechClip.rate))
            let next = clip.frames.firstIndex { $0.contains(sample) }
            if next != syllable {
                syllable = next
                if let next { onSyllable?(next) }
            }
            try? await Task.sleep(for: .milliseconds(24))
        }
        if player === audio { player = nil }
    }

    private func speak(_ text: String, locale: String, speed: Float = 1) -> AVSpeechUtterance? {
        guard let voice = AVSpeechSynthesisVoice(language: locale) else {
            failed = true
            return nil
        }
        let utterance = AVSpeechUtterance(string: text)
        utterance.voice = voice
        utterance.rate = AVSpeechUtteranceDefaultSpeechRate * 0.82 * speed
        system.speak(utterance)
        return utterance
    }

    // Generated questions without a supplied phonetic transcription use the installed Hebrew voice.
    private func useInstalledVoice(for reading: Reading) async {
        guard let utterance = speak(reading.text, locale: "he-IL") else { return }
        fallback = utterance
        while !Task.isCancelled && system.isSpeaking {
            try? await Task.sleep(for: .milliseconds(30))
        }
        if fallback === utterance { fallback = nil }
    }

    nonisolated func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer,
                                      willSpeakRangeOfSpeechString range: NSRange,
                                      utterance: AVSpeechUtterance) {
        Task { @MainActor [weak self] in
            guard let self, self.fallback === utterance, let active = self.active,
                  let span = Range(range, in: active.text) else { return }
            self.syllable = active.spans.firstIndex { $0.overlaps(span) }
        }
    }
}
