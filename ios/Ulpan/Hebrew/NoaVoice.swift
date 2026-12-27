import Foundation
#if canImport(onnxruntime_objc)
import onnxruntime_objc
#endif

struct Reading: Hashable {
    // Both the playback queue and the clip cache distinguish speakers, even for identical IPA.
    static let hebrewSpeaker = "noa"
    let speaker: String
    let text: String
    let ipa: String
    let spelling: String
    let pronunciation: String
    let spans: [Range<String.Index>]
    let sounds: [Range<Int>]

    init(_ spelling: String, _ pronunciation: String, speaker: String = Reading.hebrewSpeaker) {
        self.speaker = speaker
        self.spelling = spelling
        self.pronunciation = pronunciation
        let text = spelling.replacingOccurrences(of: "|", with: "")
        self.text = text
        self.ipa = pronunciation.replacingOccurrences(of: "|", with: "")
        let indices = Array(text.indices) + [text.endIndex]
        self.spans = Self.segments(spelling).compactMap { range in
            guard indices.indices.contains(range.lowerBound), indices.indices.contains(range.upperBound) else {
                return nil
            }
            let start = indices[range.lowerBound]
            let end = indices[range.upperBound]
            return start..<end
        }
        // Written text indexes Swift characters. IPA indexes individual model symbols, including
        // combining marks such as the syllabic consonant in "kitten" (n + U+0329).
        self.sounds = Self.segments(pronunciation, phonemes: true)
    }

    static func lookup(_ text: String) -> Reading? {
        guard let pair = HebrewLessons.shared.readings[text], pair.count == 2 else { return nil }
        return Reading(pair[0], pair[1])
    }

    /// The written words, in the order of `word(_:)`.
    var words: [Range<String.Index>] {
        text.split(separator: " ").map { $0.startIndex..<$0.endIndex }
    }

    /// One word of the line as its own utterance, so that it is heard whole and without the line's intonation.
    func word(_ index: Int) -> Reading {
        func part(_ marked: String) -> String {
            marked.split(separator: " ")[index].trimmingCharacters(in: CharacterSet(charactersIn: ".,!?;:"))
        }
        return Reading(part(spelling), ipa.isEmpty ? "" : part(pronunciation), speaker: speaker)
    }

    // Raise each quiet hum independently, returning to unity at both word boundaries.
    func boostHums(in pcm: inout [Int16], frames: [Range<Int>]) {
        guard text.contains("___") else { return }
        let fade = SpeechClip.rate / 100
        for (span, frame) in zip(spans, frames) where text[span].contains("___") {
            let range = frame.clamped(to: pcm.indices)
            guard let peak = pcm[range].lazy.map({ abs(Int($0)) }).max(),
                  peak > 0, peak < 29_500 else { continue }
            let gain = min(2.55, 29_500.0 / Double(peak))
            for i in range {
                let edge = min(i - range.lowerBound, range.upperBound - 1 - i, fade)
                let scale = 1 + (gain - 1) * (Double(edge) / Double(fade))
                pcm[i] = Int16(Double(pcm[i]) * scale)
            }
        }
    }

    private static func segments(_ marked: String, phonemes: Bool = false) -> [Range<Int>] {
        var spans = [Range<Int>]()
        var start = 0, end = 0
        for ch in marked + "|" {
            if ch == "|" || ch == " " {
                if start < end { spans.append(start..<end) }
                if ch == " " { end += 1 }
                start = end
            } else {
                end += phonemes ? ch.unicodeScalars.count : 1
            }
        }
        return spans
    }
}

// Noa can pronounce the /k/ of קמץ as /χ/ without an initial word boundary.
// Only the model sees the space and the blank that follows it.
struct NoaInput {
    private static let boundary = " "
    let text: String
    let scales: [Float]

    init(_ reading: Reading) {
        // A boundary before the pause keeps the last consonant of single English words audible.
        let tail = reading.speaker == "ljspeech" && !reading.ipa.contains(" ") ? Self.boundary : ""
        text = Self.boundary + reading.ipa + tail + (reading.text.hasSuffix("?") ? "?" : ".")
        scales = [0.45, reading.speaker == "ljspeech" ? 1.22 : 1.5, 0.35]
    }

    func frameIndex(_ ipaOffset: Int) -> Int {
        2 * (Self.boundary.count + ipaOffset)
    }
}

struct SpeechClip {
    static let rate = 22050
    /// The slower of the two speeds that a repeated language prompt alternates between.
    static let slowSpeed: Float = 0.667
    let pcm: Data
    let frames: [Range<Int>]

    // AVAudioPlayer accepts a PCM WAV stream. Keep the Android resource bytes unchanged on disk.
    var wav: Data {
        var data = Data("RIFF".utf8)
        func append<T: FixedWidthInteger>(_ value: T) {
            var le = value.littleEndian
            withUnsafeBytes(of: &le) { data.append(contentsOf: $0) }
        }
        append(UInt32(36 + pcm.count))
        data.append(Data("WAVEfmt ".utf8))
        append(UInt32(16))
        append(UInt16(1))
        append(UInt16(1))
        append(UInt32(Self.rate))
        append(UInt32(Self.rate * 2))
        append(UInt16(2))
        append(UInt16(16))
        data.append(Data("data".utf8))
        append(UInt32(pcm.count))
        data.append(pcm)
        return data
    }

    static func recording(_ name: String, brief: Bool = false) -> SpeechClip? {
        guard let url = Bundle.main.url(forResource: name, withExtension: "pcm"),
              let data = try? Data(contentsOf: url), !data.isEmpty, data.count.isMultiple(of: 2)
        else { return nil }
        if !brief { return SpeechClip(pcm: data, frames: []) }
        // The bundle is read-only. Fade an owned copy and decode little-endian
        // signed samples without assuming alignment of the file's byte buffer.
        let count = min(data.count / 2, rate * 760 / 1000)
        let fade = rate * 160 / 1000
        var bytes = Array(data.prefix(count * 2))
        for i in 0..<count {
            let lo = 2 * i, hi = lo + 1
            let sample = Int16(bitPattern: UInt16(bytes[lo]) | (UInt16(bytes[hi]) << 8))
            let scale = 0.8 * min(1.0, Double(count - i - 1) / Double(fade))
            let faded = UInt16(bitPattern: Int16(Double(sample) * scale))
            bytes[lo] = UInt8(truncatingIfNeeded: faded)
            bytes[hi] = UInt8(truncatingIfNeeded: faded >> 8)
        }
        return SpeechClip(pcm: Data(bytes), frames: [])
    }
}

#if canImport(onnxruntime_objc)
private enum VoiceError: Error { case unavailable, badPhoneme, invalidClip }

private final class NoaVoice {
    private struct Config: Decodable {
        let phoneme_id_map: [String: [Int64]]
        let speaker_id_map: [String: Int64]
        let hop_length: Int
    }

    private let config: Config
    private let environment: ORTEnv
    private let session: ORTSession

    init() throws {
        guard let url = Bundle.main.url(forResource: "noa", withExtension: "json"),
              let path = Bundle.main.path(forResource: "noa", ofType: "onnx") else {
            throw VoiceError.unavailable
        }
        config = try JSONDecoder().decode(Config.self, from: Data(contentsOf: url))
        let env = try ORTEnv(loggingLevel: .warning)
        environment = env
        let options = try ORTSessionOptions()
        try options.setIntraOpNumThreads(2)
        session = try ORTSession(env: env, modelPath: path, sessionOptions: options)
    }

    private func tensor<T>(_ data: [T], _ type: ORTTensorElementDataType, _ shape: [NSNumber]) throws -> ORTValue {
        let bytes = data.withUnsafeBytes { NSMutableData(bytes: $0.baseAddress, length: $0.count) }
        return try ORTValue(tensorData: bytes, elementType: type, shape: shape)
    }

    private func floats(_ value: ORTValue?) throws -> [Float] {
        guard let value else { throw VoiceError.invalidClip }
        let data = try value.tensorData()
        let pointer = data.bytes.assumingMemoryBound(to: Float.self)
        return Array(UnsafeBufferPointer(start: pointer, count: data.length / MemoryLayout<Float>.stride))
    }

    func render(_ reading: Reading) throws -> SpeechClip {
        guard let speaker = config.speaker_id_map[reading.speaker],
              !reading.ipa.isEmpty, reading.sounds.count == reading.spans.count else {
            throw VoiceError.badPhoneme
        }
        func token(_ symbol: String) throws -> Int64 {
            guard let id = config.phoneme_id_map[symbol]?.first else { throw VoiceError.badPhoneme }
            return id
        }
        let input = NoaInput(reading)
        let ipa = input.text.unicodeScalars
        var ids = Array(repeating: try token("_"), count: ipa.count * 2 + 2)
        ids[0] = try token("^")
        for (i, ch) in ipa.enumerated() { ids[2 * i + 1] = try token(String(ch)) }
        ids[ids.count - 1] = try token("$")
        let inputs = try [
            "input": tensor(ids, .int64, [1, NSNumber(value: ids.count)]),
            "input_lengths": tensor([Int64(ids.count)], .int64, [1]),
            "sid": tensor([speaker], .int64, [1]),
            "scales": tensor(input.scales, .float, [3])
        ]
        let result = try session.run(withInputs: inputs, outputNames: ["output", "frame_ends"], runOptions: nil)
        let samples = try floats(result["output"])
        let ends = try floats(result["frame_ends"])
        let hop = config.hop_length
        guard ends.count == ids.count, ends.allSatisfy({ $0.isFinite && $0 >= 0 }),
              Int(ends[ids.count - 1]) * hop == samples.count,
              let peak = samples.lazy.map({ abs($0) }).max(), peak.isFinite, peak > 0 else {
            throw VoiceError.invalidClip
        }
        var pcm = samples.map { Int16($0 * (29500 / peak)) }
        let ranges = reading.sounds.map { sound in
            let first = Int(ends[input.frameIndex(sound.lowerBound)]) * hop
            let limit = Int(ends[input.frameIndex(sound.upperBound)]) * hop
            return first..<max(first, limit)
        }
        reading.boostHums(in: &pcm, frames: ranges)
        return SpeechClip(pcm: pcm.withUnsafeBytes { Data($0) }, frames: ranges)
    }
}
#endif

// Serialize inference and retain at most one small batch of clips, including across mute.
actor HebrewSpeech {
    private var cache = [Reading: SpeechClip]()
    private var order = [Reading]()
    #if canImport(onnxruntime_objc)
    private var model: NoaVoice?
    private var release: Task<Void, Never>?
    #endif

    func clip(_ reading: Reading) -> SpeechClip? {
        if let result = cache[reading] { return result }
        guard !Task.isCancelled, !reading.ipa.isEmpty else { return nil }
        #if canImport(onnxruntime_objc)
        if model == nil { model = try? NoaVoice() }
        release?.cancel()
        release = Task { [weak self] in
            try? await Task.sleep(for: .seconds(4))
            if !Task.isCancelled { await self?.unload() }
        }
        guard let result = try? model?.render(reading) else { return nil }
        while order.count >= 18 { cache.removeValue(forKey: order.removeFirst()) }
        order.append(reading)
        cache[reading] = result
        return result
        #else
        return nil
        #endif
    }

    private func unload() {
        #if canImport(onnxruntime_objc)
        model = nil
        #endif
    }
}
