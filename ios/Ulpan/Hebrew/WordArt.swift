import Foundation

/// Use only reviewed forms. For example, a prefix may turn a noun into a different word.
struct WordArt {
    let forms: [String: String]

    static let shared: WordArt = {
        guard let url = Bundle.main.url(forResource: "word_art", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let entries = try? JSONDecoder().decode([String: String].self, from: data)
        else { preconditionFailure("Missing or invalid word_art.json") }
        return WordArt(forms: entries)
    }()

    func pictures(in text: String, limit: Int = 2) -> [String] {
        guard limit > 0 else { return [] }
        let plain = String(text.unicodeScalars.filter {
            $0 != "|" && !CharacterSet.nonBaseCharacters.contains($0)
        }).trimmingCharacters(in: .whitespacesAndNewlines.union(.punctuationCharacters))
        if let exact = forms[plain] { return [exact] }
        var pictures = [String]()
        for token in plain.split(whereSeparator: { !$0.isLetter && !$0.isNumber }) {
            guard let stem = forms[String(token)], !pictures.contains(stem) else { continue }
            pictures.append(stem)
            if pictures.count == limit { break }
        }
        return pictures
    }

    func balancedChoices(_ choices: [String]) -> [String] {
        guard choices.count > 1, choices.allSatisfy({ $0.count <= 30 }) else { return [] }
        let pictures = choices.compactMap { self.pictures(in: $0, limit: 1).first }
        return pictures.count == choices.count ? pictures : []
    }
}
