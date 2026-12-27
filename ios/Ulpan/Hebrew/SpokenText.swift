import SwiftUI

extension Reading {
    func emphasis(_ syllable: Range<String.Index>, level: Level) -> Range<String.Index> {
        guard level >= .big else { return syllable }
        var first = syllable.lowerBound
        var last = syllable.upperBound
        while first > text.startIndex {
            let previous = text.index(before: first)
            if text[previous].isWhitespace { break }
            first = previous
        }
        while last < text.endIndex && !text[last].isWhitespace {
            last = text.index(after: last)
        }
        return first..<last
    }
}

/// Reserve the fully emphasized label before playback. Only the overlay changes
/// with speech, so surrounding controls never move when a spoken line wraps.
struct SpokenText: View {
    let text: String
    let active: Range<String.Index>?
    let emphasis: Font
    var color: Color = .tealGame
    var alignment: Alignment = .center

    var body: some View {
        Text(verbatim: text)
            .font(emphasis)
            .hidden()
            .overlay(alignment: alignment) { Text(styled) }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(text)
    }

    private var styled: AttributedString {
        guard let active else { return AttributedString(text) }
        var marked = AttributedString(String(text[active]))
        marked.font = emphasis
        marked.foregroundColor = color
        var result = AttributedString(String(text[..<active.lowerBound]))
        result.append(marked)
        result.append(AttributedString(String(text[active.upperBound...])))
        return result
    }
}

/// A line in the language being learned. Tapping a word reads only that word.
struct SpokenWords: View {
    let line: Reading
    let active: Range<String.Index>?
    let font: Font
    let emphasis: Font
    var color = Color(hex: "96390C")
    let onWord: (Int) -> Void

    var body: some View {
        let words = line.words
        if words.count < 2 {
            SpokenText(text: line.text, active: active, emphasis: emphasis, color: color).font(font)
        } else {
            CenteredWrap(hSpacing: 3, vSpacing: 0) {
                ForEach(words.indices, id: \.self) { index in
                    let word = String(line.text[words[index]])
                    Button { onWord(index) } label: {
                        SpokenText(text: word, active: part(of: words[index], in: word), emphasis: emphasis, color: color)
                            .font(font).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityIdentifier("spoken-word-\(index)")
                }
            }
            .accessibilityElement(children: .contain)
        }
    }

    /// The spoken part of the line, as positions in this word alone.
    private func part(of word: Range<String.Index>, in label: String) -> Range<String.Index>? {
        guard let active, active.overlaps(word) else { return nil }
        let text = line.text, spoken = active.clamped(to: word)
        let first = label.index(label.startIndex, offsetBy: text.distance(from: word.lowerBound, to: spoken.lowerBound))
        let last = label.index(label.startIndex, offsetBy: text.distance(from: word.lowerBound, to: spoken.upperBound))
        return first..<last
    }
}
