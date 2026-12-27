import SwiftUI

/// A light backing keeps transparent vessels legible even on the dark solved tiles.
struct SamplePortrait: View {
    let sample: Matter.Sample

    var body: some View {
        Art(sample.image)
            .background(Circle().fill(Color(hex: "F2F7F6")))
            .accessibilityHidden(true)
    }
}

/// Use a side-by-side layout for the short periods of the table in landscape.
/// Keep the symbol and name together below the specimen on narrow upright cards.
struct SampleCard: View {
    let sample: Matter.Sample
    let name, symbol: String
    var number: Int?

    var body: some View {
        GeometryReader { proxy in
            let size = proxy.size
            let beside = size.width > size.height * 1.3
            let side = beside ? min(size.height, size.width * 0.4) : min(size.width, size.height * 0.53)
            let line = min(29, max(12, (beside ? size.height : size.height - side) * 0.44))
            let layout = beside ? AnyLayout(HStackLayout(spacing: 3)) : AnyLayout(VStackLayout(spacing: 1))
            layout {
                SamplePortrait(sample: sample).frame(width: side, height: side)
                VStack(spacing: 0) {
                    HStack(spacing: 3) {
                        if let number {
                            Text(String(number)).font(.system(size: max(10, line * 0.67), weight: .medium))
                        }
                        Text(verbatim: symbol).font(.system(size: line, weight: .bold))
                    }
                    .environment(\.layoutDirection, .leftToRight)
                    Text(name).font(.system(size: min(19, max(11, line * 0.76)), weight: .bold))
                        .lineLimit(number == nil && name.contains(" ") ? 2 : 1)
                }
                .lineLimit(1).minimumScaleFactor(0.5)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }
}
