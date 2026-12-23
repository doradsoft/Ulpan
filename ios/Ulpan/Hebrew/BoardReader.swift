import AVFoundation
import Combine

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
        if lesson.topics.contains("NIQQUD") {
            for sign in Niqqud.allCases {
                let label = sign.label
                vocabulary[label.text] = label
            }
        }
    }

    /// Phrases that a game puts together, such as an amount or a time.
    private func composed(_ text: String) -> Reading? {
        Money.reading(of: text) ?? Length.reading(of: text) ?? Kitchen.reading(of: text) ?? WeekStep.reading(of: text) ?? DayTime.reading(of: text)
            ?? TimeLength.reading(of: text) ?? Celsius.reading(of: text) ?? WorldMoney.reading(of: text)
    }

    func reading(_ text: String) -> Reading? { vocabulary[text] ?? Reading.lookup(text) ?? composed(text) }

    func highlight(for reading: Reading) -> Range<String.Index>? {
        guard active == reading, let syllable, reading.spans.indices.contains(syllable) else { return nil }
        return reading.spans[syllable]
    }

    // Spelling and letter tracing use the precise audio span above at every level.
    func emphasis(for reading: Reading) -> Range<String.Index>? {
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
        playback?.cancel()
        playback = nil
        player?.stop()
        player = nil
        fallback = nil
        system.stopSpeaking(at: .immediate)
        active = nil
        syllable = nil
        failed = false
    }

    func say(_ text: String) {
        guard !text.isEmpty else { return }
        read(reading(text) ?? Reading(text, ""))
    }

    func preview(_ reading: Reading) { read(reading) }

    func preview(_ text: String) {
        guard soundOn, !text.isEmpty else { return }
        read(vocabulary[text] ?? answerReading(text) ?? composed(text) ?? Reading(text, ""))
    }

    func read(_ reading: Reading, followedBy: [Reading] = []) {
        play([reading] + followedBy)
    }

    /// Speaks the name of the wrong pick first, so that the player hears what was picked.
    func retry(after name: String? = nil) {
        let again = Reading("נ|סו שוב", "na|sˈu ʃˈuv")
        guard let name else { return play([again], cue: "uh_oh") }
        play([reading(name) ?? Reading(name, ""), again], cue: "uh_oh", cueBefore: 1)
    }

    func applaud(last: Bool, after name: String? = nil) {
        let words = name.map { [reading($0) ?? Reading($0, "")] } ?? []
        play(words, after: "applause", brief: !last)
    }

    private func play(_ readings: [Reading], cue: String? = nil, cueBefore: Int = 0, after: String? = nil, brief: Bool = false) {
        guard soundOn else { return }
        stop()
        playback = Task { [weak self] in
            guard let self, !Task.isCancelled else { return }
            for (index, reading) in readings.enumerated() {
                guard !Task.isCancelled else { return }
                if index == cueBefore, let cue, let clip = SpeechClip.recording(cue, brief: brief) {
                    await playPCM(clip)
                    guard !Task.isCancelled else { return }
                }
                let clip = await engine.clip(reading)
                guard !Task.isCancelled else { return }
                active = reading
                if let clip {
                    await playPCM(clip)
                } else {
                    await useInstalledVoice(for: reading)
                }
                guard !Task.isCancelled else { return }
                active = nil
                syllable = nil
            }
            if !Task.isCancelled, let after, let clip = SpeechClip.recording(after, brief: brief) {
                await playPCM(clip)
            }
        }
    }

    private func playPCM(_ clip: SpeechClip) async {
        guard let audio = try? AVAudioPlayer(data: clip.wav), audio.play() else {
            failed = true
            return
        }
        player = audio
        while !Task.isCancelled, audio.isPlaying {
            let sample = Int(audio.currentTime * Double(SpeechClip.rate))
            let next = clip.frames.firstIndex { $0.contains(sample) }
            if next != syllable { syllable = next }
            try? await Task.sleep(for: .milliseconds(24))
        }
        if player === audio { player = nil }
    }

    // Generated questions without a supplied phonetic transcription use the installed Hebrew voice.
    private func useInstalledVoice(for reading: Reading) async {
        guard let voice = AVSpeechSynthesisVoice(language: "he-IL") else {
            failed = true
            return
        }
        let utterance = AVSpeechUtterance(string: reading.text)
        utterance.voice = voice
        utterance.rate = AVSpeechUtteranceDefaultSpeechRate * 0.82
        fallback = utterance
        system.speak(utterance)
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
