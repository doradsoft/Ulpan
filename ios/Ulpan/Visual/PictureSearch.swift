import SwiftUI
import UIKit

struct SearchPage {
    typealias Scene = VisualLibrary.Scene
    typealias Detail = VisualLibrary.Detail
    let scene: Scene
    let targets: [Detail]
    let changedPanel: Int?

    init(scene: Scene, level: Level, comparing: Bool) {
        self.scene = scene
        let pool = scene.details.filter { !comparing || $0.edit != nil }
        let count = level == .teen ? pool.count : 4 + 2 * level.rawValue
        targets = Array(pool.prefix(count).shuffled().prefix(level.rawValue + 2))
        changedPanel = comparing ? Int.random(in: 0...1) : nil
    }

    func hit(_ point: CGPoint, width: CGFloat) -> Int? {
        let tolerance = min(45, max(10, 14 * scene.width / max(1, width)))
        var result: Int?
        var nearest = CGFloat.infinity
        for (i, d) in targets.enumerated() {
            let dx = abs(point.x * scene.width - d.x)
            let dy = abs(point.y * scene.height - d.y)
            let edge = hypot(max(0, dx - d.rx), max(0, dy - d.ry))
            let score = edge + 0.01 * hypot(dx, dy)
            if edge <= tolerance && score < nearest { result = i; nearest = score }
        }
        return result
    }

    func patches() -> [UIImage] {
        guard changedPanel != nil,
              let path = Bundle.main.path(forResource: scene.image, ofType: "webp"),
              let base = UIImage(contentsOfFile: path)?.cgImage else { return [] }
        return targets.map { $0.patch(base, scale: CGFloat(base.width) / scene.width) }
    }
}

// Re-sample only the small painted regions selected for this round, using physical pixels.
private extension VisualLibrary.Detail {
    func patch(_ painting: CGImage, scale: CGFloat) -> UIImage {
        let parameters = args ?? []
        let width = Int((2 * rx * scale).rounded())
        let height = Int((2 * ry * scale).rounded())
        let cx = edit == "copyFrom" ? parameters[0] : x
        let cy = edit == "copyFrom" ? parameters[1] : y
        let left = max(0, min(painting.width - width, Int(((cx - rx) * scale).rounded())))
        let top = max(0, min(painting.height - height, Int(((cy - ry) * scale).rounded())))
        let space = CGColorSpaceCreateDeviceRGB()
        let format = CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
        let bounds = CGRect(x: 0, y: 0, width: width, height: height)
        guard let section = painting.cropping(to: CGRect(x: left, y: top, width: width, height: height)),
              let context = CGContext(data: nil, width: width, height: height, bitsPerComponent: 8,
                                      bytesPerRow: width * 4, space: space, bitmapInfo: format),
              let buffer = context.data?.assumingMemoryBound(to: UInt8.self) else { return UIImage() }
        context.draw(section, in: bounds)
        let input = Array(UnsafeBufferPointer(start: buffer, count: width * height * 4))
        let polygon = edit == "tint" && !parameters.isEmpty
        if polygon {
            context.clear(bounds)
            context.saveGState()
            context.translateBy(x: 0, y: CGFloat(height))
            context.scaleBy(x: scale, y: -scale)
            for n in stride(from: 0, to: parameters.count, by: 2) {
                let p = CGPoint(x: parameters[n] - x + rx, y: parameters[n + 1] - y + ry)
                if n == 0 { context.move(to: p) } else { context.addLine(to: p) }
            }
            context.closePath()
            context.fillPath()
            context.restoreGState()
        }
        let dyes: [String: [Double]] = ["RED": [1.42, 0.53, 0.40], "GREEN": [0.56, 1.02, 0.48],
                                       "BLUE": [0.43, 0.82, 1.26], "GOLD": [1.48, 1.05, 0.34],
                                       "VIOLET": [0.99, 0.60, 1.14]]
        let dye = dyes[hue ?? ""]
        for j in 0..<height {
            for i in 0..<width {
                let out = (j * width + i) * 4
                let dx = Double(2 * i + 1) / Double(width) - 1
                let dy = Double(2 * j + 1) / Double(height) - 1
                let radius = hypot(dx, dy)
                let alpha = polygon ? Double(buffer[out + 3]) / 255 : min(1, max(0, 5 * (1 - radius)))
                var source = out
                if edit == "mirror" { source = (j * width + width - i - 1) * 4 }
                if edit == "scaleBy" {
                    let factor = radius + (1 - radius) / Double(parameters[0])
                    let u = max(0, min(width - 1, Int((dx * factor + 1) * Double(width) / 2)))
                    let v = max(0, min(height - 1, Int((dy * factor + 1) * Double(height) / 2)))
                    source = (v * width + u) * 4
                }
                let r = Double(input[source]), g = Double(input[source + 1]), b = Double(input[source + 2])
                let light = 0.30 * r + 0.59 * g + 0.11 * b
                let strength = 0.83 * min(1, max(0, (255 - light) / 78))
                for channel in 0..<3 {
                    var value = Double(input[source + channel])
                    if let dye, hue != "VIOLET" || (r >= g + 45 && r >= b + 40) {
                        value += (light * dye[channel] - value) * strength
                    }
                    buffer[out + channel] = UInt8(clamping: Int((min(value, 255) * alpha).rounded()))
                }
                buffer[out + 3] = UInt8((alpha * 255).rounded())
            }
        }
        return UIImage(cgImage: context.makeImage()!)
    }
}

struct PictureSearch: View {
    @ObservedObject var s: GameSession
    @Environment(\.verticalSizeClass) private var verticalSize
    @State private var boards: [SearchPage] = []
    @State private var patches: [UIImage] = []
    @State private var found = Set<Int>()
    @State private var caption: VisualLibrary.Scene?
    @State private var pressed: Date?
    @State private var center = UnitPoint.center
    @State private var magnified = false

    var body: some View {
        VStack(spacing: 5) {
            if boards.indices.contains(s.stage) {
                let board = boards[s.stage]
                GeometryReader { g in
                    let side = g.size.width > g.size.height * board.scene.ratio
                    let layout = side ? AnyLayout(HStackLayout(spacing: 5)) : AnyLayout(VStackLayout(spacing: 5))
                    layout {
                        panel(board, index: 0)
                        if board.changedPanel != nil { panel(board, index: 1) }
                    }
                }
                if board.changedPanel == nil && !s.solved { clues(board) }
                HStack {
                    if board.changedPanel != nil {
                        Text("מצאתם \(found.count) מתוך \(board.targets.count)").monospacedDigit()
                    }
                    Button { caption = board.scene } label: {
                        Text(board.scene.caption.isEmpty ? board.scene.story : board.scene.caption)
                            .lineLimit(2).multilineTextAlignment(.center)
                    }
                }
            }
        }
        .onChange(of: caption != nil) { _, shown in s.showingDetail = shown }
        .sheet(item: $caption) { PaintingCaption(scene: $0) }
        .task(id: s.stage) {
            let comparing = s.id == "DIFFERENCE"
            if boards.isEmpty {
                boards = DealHistory.dealFresh(key: "SEARCH:\(s.id):\(s.level.rawValue)", signature: { deal in
                    "\(deal[0].scene.id):\(deal[0].targets.map(\.name).sorted().joined(separator: ","))"
                }) {
                    VisualLibrary.shared.paintings(s.today).map {
                        SearchPage(scene: $0, level: s.level, comparing: comparing)
                    }
                }
            }
            let board = boards[s.stage]
            found = []
            pressed = nil
            magnified = false
            patches = board.patches()
            s.begin(total: boards.count, question: comparing ? "מצאו את ההבדלים" : "מצאו את הפרטים",
                    source: board.scene.story, hint: true)
        }
        .task(id: pressed) {
            guard pressed != nil else { return }
            do { try await Task.sleep(for: .milliseconds(260)) } catch { return }
            magnified = true
        }
        .task(id: s.hint) {
            guard s.hint else { return }
            do { try await Task.sleep(for: .milliseconds(1700)) } catch { return }
            s.dismissHint()
        }
    }

    private func clues(_ board: SearchPage) -> some View {
        GeometryReader { area in
            let labels = verticalSize != .compact && area.size.width >= CGFloat(board.targets.count * 88)
            HStack(spacing: 5) {
                ForEach(board.targets.indices, id: \.self) { i in
                    let d = board.targets[i]
                    let done = found.contains(i)
                    Button { s.say(d.name) } label: {
                        VStack(spacing: 2) {
                            crop(board.scene, d)
                                .overlay(alignment: .topTrailing) {
                                    if done {
                                        Image(systemName: "checkmark.circle.fill")
                                            .foregroundStyle(.white, Color.tealGame)
                                    }
                                }
                            if labels {
                                LineReading(reader: s.reader, text: d.name, size: 15, lines: 1)
                                    .frame(height: 21)
                            }
                        }
                        .padding(4)
                        .background(Color(hex: done ? "CCF0DB" : "FFEDC1"), in: RoundedRectangle(cornerRadius: 12))
                    }
                    .buttonStyle(.plain).accessibilityLabel(d.name)
                    .accessibilityValue(done ? "נמצא" : "טרם נמצא")
                }
            }
        }
        .frame(maxWidth: 630).frame(height: verticalSize == .compact ? 54 : 88)
    }

    private func crop(_ scene: SearchPage.Scene, _ d: SearchPage.Detail) -> some View {
        GeometryReader { g in
            let factor = min(g.size.width / d.rx, g.size.height / d.ry) / 2.56
            let width = scene.width * factor
            let height = scene.height * factor
            let x = min(max(0, width - g.size.width), max(0, d.x * factor - g.size.width / 2))
            let y = min(max(0, height - g.size.height), max(0, d.y * factor - g.size.height / 2))
            Art(scene.image)
                .frame(width: width, height: height)
                .position(x: max(width, g.size.width) / 2 - x, y: max(height, g.size.height) / 2 - y)
        }
        .environment(\.layoutDirection, .leftToRight)
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }

    private func panel(_ board: SearchPage, index: Int) -> some View {
        let scene = board.scene
        return GeometryReader { proxy in
            let width = max(1, min(proxy.size.width, proxy.size.height * scene.ratio))
            let height = width / scene.ratio
            let k = width / scene.width
            ZStack {
                Art(scene.image)
                ForEach(board.targets.indices, id: \.self) { i in
                    let d = board.targets[i]
                    let marked = found.contains(i)
                    let hint = s.hint && i == board.targets.indices.first(where: { !found.contains($0) })
                    ZStack {
                        if board.changedPanel == index && patches.indices.contains(i) {
                            Image(uiImage: patches[i]).resizable().frame(width: 2 * d.rx * k, height: 2 * d.ry * k)
                        }
                        if marked || hint {
                            Ellipse().stroke(marked ? Color.mint : .yellow, lineWidth: 3)
                                .shadow(radius: 2)
                                .frame(width: 2 * d.rx * k + 6, height: 2 * d.ry * k + 6)
                        }
                    }.position(x: d.x * k, y: d.y * k)
                }
            }
            .frame(width: width, height: height)
            .scaleEffect(magnified ? 2.25 : 1, anchor: center)
            .clipped().contentShape(Rectangle())
            .gesture(DragGesture(minimumDistance: 0).onChanged { value in
                if pressed == nil { pressed = value.time }
                center = UnitPoint(x: min(1, max(0, value.location.x / width)),
                                   y: min(1, max(0, value.location.y / height)))
            }.onEnded { value in
                defer { magnified = false; pressed = nil }
                guard !s.solved, !magnified else { return }
                let p = CGPoint(x: value.location.x / width, y: value.location.y / height)
                guard let hit = board.hit(p, width: width) else { s.answer(false); return }
                guard found.insert(hit).inserted else { return }
                s.dismissHint()
                if found.count == board.targets.count { s.answer(true) }
            })
            .accessibilityElement(children: .ignore).accessibilityLabel(scene.alt)
            .position(x: proxy.size.width / 2, y: proxy.size.height / 2)
        }.environment(\.layoutDirection, .leftToRight)
    }
}
