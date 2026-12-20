import SwiftUI

/// Crops in the same unmirrored 480 × 620 drawing used to render the transparent pieces.
struct AnatomyDiagram: Decodable {
    struct Organ: Decodable {
        let art, name, position: String
        let x, y, width, height: CGFloat

        func frame(in board: CGRect) -> CGRect {
            CGRect(x: board.minX + board.width * x / 480, y: board.minY + board.height * y / 620,
                   width: board.width * width / 480, height: board.height * height / 620)
        }
    }

    let base, fact: String
    let organs: [Organ]

    func deal(_ level: Level) -> [PlacementPage] {
        let count = level.rawValue + 1
        let deck = organs.indices.shuffled()
        return (0..<3).map { stage in
            let missing = (0..<count).map { deck[(stage * count + $0) % deck.count] }
            return PlacementPage(.anatomy, level, missing, anatomy: self)
        }
    }

    func layout(_ page: PlacementPage, in size: CGSize)
        -> (field: CGRect, destinations: [Int: CGRect], tray: [Int: CGRect]) {
        let beside = size.width > size.height
        let count = page.tray.count
        let rack = beside ? min(size.width * 0.42, size.height * 0.94)
            : min(size.height * 0.31, size.width * 0.4)
        let areaW = beside ? size.width - rack : size.width
        let areaH = beside ? size.height : size.height - rack
        let scale = min(areaW / 480, areaH / 620)
        let board = CGRect(x: (areaW - scale * 480) / 2, y: (areaH - scale * 620) / 2,
                           width: scale * 480, height: scale * 620)
        let columns = beside ? (count == 4 ? 2 : 1) : count
        let w = min((beside ? rack : size.width) / CGFloat(columns), 194)
        let h = min((beside ? size.height : rack) / CGFloat(count / columns), 190)
        let x = (beside ? areaW : 0) + ((beside ? rack : size.width) - CGFloat(columns) * w) / 2
        let y = beside ? (size.height - CGFloat(count / columns) * h) / 2 : areaH
        let gap = min(w * 0.05, h * 0.05, 5)
        var slots: [Int: CGRect] = [:], tray: [Int: CGRect] = [:]
        for (k, id) in page.tray.enumerated() {
            slots[id] = organs[id].frame(in: board)
            tray[id] = CGRect(x: x + CGFloat(k % columns) * w, y: y + CGFloat(k / columns) * h,
                              width: w, height: h).insetBy(dx: gap, dy: gap)
        }
        return (board, slots, tray)
    }
}

struct AnatomyBackground: View {
    let diagram: AnatomyDiagram
    let missing: [Int]

    var body: some View {
        GeometryReader { proxy in
            let board = CGRect(origin: .zero, size: proxy.size)
            ZStack(alignment: .topLeading) {
                Art(diagram.base)
                ForEach(diagram.organs.indices, id: \.self) { i in
                    if !missing.contains(i) {
                        let organ = diagram.organs[i]
                        let box = organ.frame(in: board)
                        Art(organ.art).frame(width: box.width, height: box.height)
                            .position(x: box.midX, y: box.midY)
                    }
                }
            }
        }.accessibilityHidden(true)
    }
}

struct AnatomyPiece: View {
    let organ: AnatomyDiagram.Organ
    let target, visible, selected, wrong: Bool

    @ViewBuilder var body: some View {
        if target {
            if visible {
                Art(organ.art)
            } else {
                Color(hex: wrong ? "C03927" : "557579").mask { Art(organ.art) }
            }
        } else {
            VStack(spacing: 2) {
                Art(organ.art)
                Text(organ.name).font(.headline).foregroundStyle(Color.ink)
                    .lineLimit(2).minimumScaleFactor(0.55).multilineTextAlignment(.center)
                    .layoutPriority(1)
            }
            .padding(5)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(selected ? Color(hex: "FFE6A3") : .white, in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16)
                .stroke(selected ? Color.tealGame : Color(hex: "B3CFCB"), lineWidth: selected ? 3 : 1))
        }
    }
}
