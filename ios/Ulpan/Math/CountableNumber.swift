import SwiftUI

/// The same visual quantity accompanies a numeral on both toddler answer boards.
struct CountableNumber: View {
    let value: Int
    let color: Color

    static func rows(_ value: Int) -> [Int] {
        value <= 4 ? [value] : [(value + 1) / 2, value / 2]
    }

    var body: some View {
        GeometryReader { geo in
            let size = geo.size
            let numeral = Text(verbatim: String(value))
                .font(.system(size: 42, weight: .heavy, design: .rounded))
                .lineLimit(1).minimumScaleFactor(0.25)
            if size.height >= size.width * 0.9 {
                VStack(spacing: 0) {
                    numeral.frame(height: size.height / 2)
                    dots
                }
            } else {
                let width = min(size.width, 176)
                HStack(spacing: 0) {
                    numeral.frame(width: width * 0.34)
                    dots
                }
                .frame(width: width, height: size.height)
                .frame(maxWidth: .infinity)
            }
        }.foregroundStyle(color)
    }

    private var dots: some View {
        GeometryReader { geo in
            // A fixed grid keeps individual dots the same size on all choices.
            let side = min(26, geo.size.width / 4, geo.size.height / 2)
            let counts = Self.rows(value)
            VStack(spacing: 0) {
                ForEach(counts.indices, id: \.self) { row in
                    HStack(spacing: 0) {
                        ForEach(0..<counts[row], id: \.self) { _ in
                            Circle().frame(width: side * 0.68, height: side * 0.68)
                                .frame(width: side, height: side)
                        }
                    }
                }
            }
            .frame(width: geo.size.width, height: geo.size.height)
        }.accessibilityHidden(true)
    }
}
