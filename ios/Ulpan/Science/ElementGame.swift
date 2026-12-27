import SwiftUI

struct ElementGame: View {
    @ObservedObject var s: GameSession
    var body: some View { PlacementLesson(s: s).frame(maxWidth: 880) }
}

private struct TableGrid {
    let block: Matter.Block
    let head, side, width, height: CGFloat

    init(_ block: Matter.Block, in size: CGSize) {
        self.block = block
        head = min(30, size.height / 6, size.width / 6)
        side = min(44, size.width / 6)
        width = (size.width - side) / CGFloat(block.columns)
        height = (size.height - head) / CGFloat(block.rows)
    }

    func cell(_ i: Int) -> CGRect {
        CGRect(x: side + CGFloat(i % block.columns) * width, y: head + CGFloat(i / block.columns) * height,
               width: width, height: height)
    }
}

extension Matter.Block {
    func layout(_ page: PlacementPage, in size: CGSize)
        -> (field: CGRect, destinations: [Int: CGRect], tray: [Int: CGRect]) {
        let beside = size.width > size.height * 1.12
        let w = beside ? size.width * 0.62 : size.width
        let h = beside ? size.height : size.height * 0.62
        let board = CGRect(x: 0, y: 0, width: w, height: h)
        let grid = TableGrid(self, in: board.size)
        let count = page.slots.count
        let cols = beside ? (count == 3 ? 1 : 2) : 3
        let rows = (count + cols - 1) / cols
        let dx = beside ? w + min(6, size.width / 8) : 0
        let dy = beside ? 0 : h + min(6, size.height / 8)
        let cw = (size.width - dx) / CGFloat(cols), ch = (size.height - dy) / CGFloat(rows)
        var slots = [Int: CGRect](), tray = [Int: CGRect]()
        for (k, id) in page.tray.enumerated() {
            slots[id] = grid.cell(id)
            tray[id] = CGRect(x: dx + CGFloat(k % cols) * cw, y: dy + CGFloat(k / cols) * ch,
                              width: cw, height: ch)
        }
        return (board, slots, tray)
    }
}

struct ElementBackground: View {
    let block: Matter.Block
    let missing: [Int]
    let read: (Reading) -> Void

    var body: some View {
        GeometryReader { proxy in
            let grid = TableGrid(block, in: proxy.size)
            ZStack(alignment: .topLeading) {
                RoundedRectangle(cornerRadius: 15).fill(Color(hex: "F0EBDB"))
                ForEach(0..<block.columns, id: \.self) { col in
                    let x = grid.side + (CGFloat(col) + 0.5) * grid.width
                    Text("טור \(block.group + col)").frame(width: grid.width, height: grid.head)
                        .position(x: x, y: grid.head / 2)
                }
                ForEach(0..<block.rows, id: \.self) { row in
                    let y = grid.head + (CGFloat(row) + 0.5) * grid.height
                    Text("\(block.period + row)").frame(width: grid.side, height: grid.height)
                        .position(x: grid.side / 2, y: y)
                }
                ForEach(block.elements.indices, id: \.self) { index in
                    if !missing.contains(index) {
                        let rect = grid.cell(index)
                        let element = block.elements[index]
                        Button { read(element.reading) } label: {
                            ElementCard(element: element, numbered: true, display: .given)
                                .frame(width: rect.width, height: rect.height)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(element.label)
                        .position(x: rect.midX, y: rect.midY)
                    }
                }
            }
            .foregroundStyle(Color.tealGame).font(.perek(.subheadline, .bold)).lineLimit(1).minimumScaleFactor(0.52)
        }
    }
}

struct ElementCard: View {
    enum Display {
        case given, loose, selected, placed, hint, empty, error

        init(target: Bool, found: Bool, wrong: Bool, selected: Bool, hint: Bool) {
            if target { self = found ? .placed : wrong ? .error : hint ? .hint : .empty }
            else { self = selected ? .selected : .loose }
        }

        var background: Color {
            switch self {
            case .given: Color(hex: "D9F1F4")
            case .loose: .white
            case .selected, .hint: Color(hex: "FFE39A")
            case .placed: .tealGame
            case .empty: .paper
            case .error: Color(hex: "FFE8DF")
            }
        }
    }

    let element: Matter.Element
    let numbered: Bool
    let display: Display

    var body: some View {
        let edge = display == .error ? Color(hex: "AB3822") : display == .empty ? Color(hex: "946D3E") : .tealGame
        ZStack {
            RoundedRectangle(cornerRadius: 11).fill(display.background)
            if display == .empty || display == .error {
                Text(display == .error ? "×" : numbered ? String(element.number) : "?")
                    .font(.perek(.title2, .bold)).foregroundStyle(edge)
            } else {
                SampleCard(sample: element.sample, name: element.reading.text, symbol: element.symbol, number: element.number)
                    .padding(2).foregroundStyle(display == .placed ? Color.white : Color.ink)
            }
            RoundedRectangle(cornerRadius: 11).stroke(edge, lineWidth: display == .selected ? 3 : 1)
        }
        .lineLimit(1).minimumScaleFactor(0.42).padding(2)
    }
}
