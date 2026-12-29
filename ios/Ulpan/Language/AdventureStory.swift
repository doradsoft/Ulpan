import SwiftUI

struct AdventureStory: View {
    @ObservedObject var s: GameSession
    let pack: AdventurePack
    let total: Int
    @State var task: StoryTask
    @State private var missed: String?

    var body: some View {
        AdventurePage(s: s, pack: pack, total: total, exercise: .story(task)) {
            GeometryReader { area in
                let width = area.size.width, height = area.size.height
                let columns = !task.ordering && height >= width * 0.8 ? 2 : 3
                let available = height - (task.ordering ? 52 : 0)
                let side = max(44, min(230, (width - 16) / CGFloat(columns), columns == 2 ? (available - 8) / 2 : available))
                VStack(spacing: 8) {
                    if task.ordering && available >= side + 70 {
                        orderStrip(height: min(96, available - side - 12))
                    }
                    ForEach(0..<((3 + columns - 1) / columns), id: \.self) { row in
                        HStack(spacing: 8) {
                            ForEach(row * columns..<min(3, (row + 1) * columns), id: \.self) { index in
                                card(index, side: side)
                            }
                        }
                    }
                    if task.ordering && !s.solved {
                        AdventureActions(undo: { task.undo() }, clear: nil, canUndo: !task.ordered.isEmpty,
                                         canCheck: task.canCheck, submit: check)
                    }
                }
                .environment(\.layoutDirection, .leftToRight)
                .frame(width: width, height: height)
            }
        }
        .onAppear {
            s.onNumber = choose
            s.onEnter = check
        }
    }

    private func orderStrip(height: CGFloat) -> some View {
        HStack(spacing: 8) {
            ForEach(0..<3, id: \.self) { slot in
                if slot > 0 { Image(systemName: "chevron.right").foregroundStyle(Color.tealGame) }
                let shape = RoundedRectangle(cornerRadius: 12)
                if task.ordered.indices.contains(slot),
                   let scene = task.choices.first(where: { $0.item == task.ordered[slot] }) {
                    Button { pack.preview([scene.text], reader: s.reader) } label: {
                        Art(scene.art).clipShape(shape)
                    }
                    .buttonStyle(.plain).accessibilityLabel(scene.text)
                } else {
                    shape.stroke(Color.tealGame.opacity(0.55), style: StrokeStyle(lineWidth: 2, dash: [6, 5]))
                        .aspectRatio(1, contentMode: .fit)
                        .overlay(Text("\(slot + 1)").font(.perek(.headline)).foregroundStyle(Color.tealGame))
                }
            }
        }
        .frame(height: height)
    }

    private func card(_ index: Int, side: CGFloat) -> some View {
        let scene = task.choices[index]
        let place = task.ordered.firstIndex(of: scene.item)
        let correct = !task.ordering && s.solved && scene.item == task.story.answer
        let wrong = s.retrying && (task.ordering ? task.canCheck : missed == scene.item)
        let edge: Color = wrong ? Color(hex: "B43824") : correct || place != nil ? .tealGame : Color(hex: "DCCAA8")
        let shape = RoundedRectangle(cornerRadius: 16)
        return Button { choose(index) } label: {
            Art(scene.art)
                .frame(width: side, height: side)
                .background(.white, in: shape).clipShape(shape)
                .overlay(shape.strokeBorder(edge, lineWidth: wrong || correct || place != nil ? 4 : 1.5))
                .overlay(alignment: .topLeading) {
                    if let place {
                        Text("\(place + 1)").font(.perek(.title3, .bold)).foregroundStyle(.white)
                            .frame(width: 32, height: 32).background(Color.tealGame, in: Circle()).padding(5)
                    } else if correct || wrong {
                        Image(systemName: correct ? "checkmark" : "xmark").font(.headline).foregroundStyle(.white)
                            .frame(width: 30, height: 30).background(edge, in: Circle()).padding(5)
                    }
                }
        }
        .buttonStyle(AnswerStyle(preview: { pack.preview([scene.text], reader: s.reader) }))
        .accessibilityLabel("תמונה \(index + 1)")
        .accessibilityValue(place.map { "מקום \($0 + 1)" } ?? "")
        .accessibilityIdentifier("story-scene-\(index)")
    }

    private func choose(_ index: Int) {
        guard task.choices.indices.contains(index) else { return }
        let scene = task.choices[index]
        if s.solved || task.ordered.contains(scene.item) {
            pack.preview([scene.text], reader: s.reader)
            return
        }
        s.dismissHint()
        let selection = task.choose(scene.item)
        if selection != .ignored, pack.id == .english {
            s.reader.choose(scene.he, after: selection == .ordered ? pack.reading(scene.text) : nil)
        }
        switch selection {
        case .wrong:
            missed = scene.item
            s.answer(false)
        case .solved:
            missed = nil
            s.answer(true)
        case .beginOrdering:
            missed = nil
            let exercise = Adventure.story(task)
            s.speakInstructions(exercise.lines.compactMap(pack.reading), question: exercise.instruction)
        case .ordered:
            if task.correct { check() }
        case .ignored:
            break
        }
    }

    private func check() {
        guard !s.solved, task.canCheck else { return }
        s.answer(task.correct)
    }
}
