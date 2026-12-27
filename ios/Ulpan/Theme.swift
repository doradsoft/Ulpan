import SwiftUI
import ImageIO

extension Color {
    init(hex: String) {
        let v = Int(hex.trimmingCharacters(in: CharacterSet(charactersIn: "#")), radix: 16) ?? 0
        self.init(red: Double(v >> 16 & 255) / 255, green: Double(v >> 8 & 255) / 255, blue: Double(v & 255) / 255)
    }
    static let paper = Color(hex: "FFFAF1")
    static let ink = Color(hex: "133F39")
    static let tealGame = Color(hex: "126558")
}

/// Al HaPerek, the lettering of Bible On Site. tools/heperek_font.py brings new releases.
enum Perek {
    static func face(_ weight: Font.Weight) -> String {
        switch weight {
        case .bold, .heavy, .black: "AlHeperekUI-Bold"
        case .medium, .semibold: "AlHeperekUI-SemiBold"
        default: "AlHeperekUI-Regular"
        }
    }

    /// The default point sizes of the system text styles.
    static func size(_ style: Font.TextStyle) -> CGFloat {
        switch style {
        case .largeTitle: 34
        case .title: 28
        case .title2: 22
        case .title3: 20
        case .callout: 16
        case .subheadline: 15
        case .footnote: 13
        case .caption: 12
        case .caption2: 11
        default: 17
        }
    }
}

extension Font {
    /// Grows with the player's text size, as the given style does.
    static func perek(_ size: CGFloat, _ weight: Weight = .regular, relativeTo style: TextStyle = .body) -> Font {
        .custom(Perek.face(weight), size: size, relativeTo: style)
    }

    static func perek(_ style: TextStyle, _ weight: Weight? = nil) -> Font {
        perek(Perek.size(style), weight ?? (style == .headline ? .semibold : .regular), relativeTo: style)
    }

    /// For lettering sized by the board around it.
    static func perek(fixed size: CGFloat, _ weight: Weight = .regular) -> Font {
        .custom(Perek.face(weight), fixedSize: size)
    }
}

extension String {
    /// One word shrinks to stay whole; a name of several words may take a second line.
    var wordLines: Int { trimmingCharacters(in: .whitespaces).contains(" ") ? 2 : 1 }
}

struct Art: View {
    let name: String
    init(_ name: String) { self.name = name }

    private static let cache: NSCache<NSString, UIImage> = {
        let cache = NSCache<NSString, UIImage>()
        cache.totalCostLimit = 36 * 1024 * 1024
        return cache
    }()

    static func load(_ name: String) -> UIImage? {
        if let image = cache.object(forKey: name as NSString) { return image }
        // resources.py flattens asset folders, including samples/*.png, into the app bundle.
        let file = (name as NSString).lastPathComponent
        let suffix: String? = file.hasSuffix(".png") ? nil : "webp"
        guard let url = Bundle.main.url(forResource: file, withExtension: suffix),
              let image = UIImage(contentsOfFile: url.path) else { return nil }
        let cost = Int(image.size.width * image.size.height * 4)
        cache.setObject(image, forKey: name as NSString, cost: cost)
        return image
    }

    var body: some View {
        if let image = Self.load(name) {
            Image(uiImage: image).resizable().scaledToFit().accessibilityHidden(true)
        }
    }
}

/// The printed words and their narration already supply the accessible names.
struct WordPictures: View {
    let stems: [String]
    let side: CGFloat

    var body: some View {
        HStack(spacing: 8) {
            ForEach(stems, id: \.self) { stem in
                Art(stem).frame(width: side, height: side)
            }
        }
        .accessibilityHidden(true)
    }
}

/// Share the replay button's space with the illustration so the keyboard and drawing area stay clear.
struct WordSpeaker: View {
    let word: String

    var body: some View {
        if let stem = WordArt.shared.pictures(in: word, limit: 1).first {
            Art(stem).frame(width: 48, height: 48)
                .overlay(alignment: .bottomTrailing) {
                    Image(systemName: "speaker.wave.2.fill").font(.caption2.bold()).foregroundStyle(.white)
                        .padding(4).background(Color.tealGame, in: Circle())
                }
        } else {
            Image(systemName: "speaker.wave.2.fill").frame(width: 42, height: 44)
        }
    }
}

struct Tile: View {
    let title: String
    let selected: Bool
    let preview: (() -> Void)?
    let action: () -> Void
    init(_ title: String, selected: Bool = false, preview: (() -> Void)? = nil, action: @escaping () -> Void) {
        self.preview = preview
        self.title = title
        self.selected = selected
        self.action = action
    }

    var body: some View {
        let button = Button(action: action) {
            Text(title).font(.perek(.headline)).multilineTextAlignment(.center).minimumScaleFactor(0.65)
                .lineLimit(2).padding(.horizontal, 6).frame(maxWidth: .infinity, minHeight: 43)
                .foregroundStyle(selected ? Color.white : .ink)
                .background(selected ? Color.tealGame : .white, in: RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(selected ? Color.ink : Color(hex: "DFCEB3")))
        }
        if let preview {
            button.buttonStyle(AnswerStyle(preview: preview))
        } else {
            button.buttonStyle(.plain)
        }
    }
}
