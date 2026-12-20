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
