/// The arrow points to the correction. Neither the label nor VoiceOver reveals the target.
enum NumericGuidance: Equatable {
    case tooLow, tooHigh

    init?(_ adjustedValue: Int?, target: Int) {
        guard let value = adjustedValue, value != target else { return nil }
        self = value < target ? .tooLow : .tooHigh
    }

    var label: String { self == .tooLow ? "נמוך מדי" : "גבוה מדי" }
    var arrow: String { self == .tooLow ? "↑" : "↓" }
    var display: String { "\(label) \(arrow)" }
    var accessibility: String { label + (self == .tooLow ? ", הזיזו למעלה" : ", הזיזו למטה") }
}
