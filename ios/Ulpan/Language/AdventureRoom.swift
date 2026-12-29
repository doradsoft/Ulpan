import SwiftUI

/// The table is square artwork with its top at 26% and its feet at 88%.
/// Taps, drags and previews use the same frames in the room's coordinate space.
struct RoomLayout {
    let table: CGRect
    let zones: [RoomPlace: CGRect]

    init(size: CGSize, places: [RoomPlace]) {
        let third = places.contains(.next)
        let side = min(size.width * (third ? 0.61 : 0.79), size.height * 0.93)
        let x = size.width * (third ? 0.41 : 0.50)
        let y = size.height * 0.55
        table = CGRect(x: x - side / 2, y: y - side / 2, width: side, height: side)
        let slot = min(106, max(44, side * 0.37))
        let top = max(slot / 2 + 2, table.minY + side * 0.27 - slot * 0.43)
        let floor = min(size.height - slot / 2 - 2, table.minY + side * 0.88 - slot * 0.45)
        func box(_ x: CGFloat, _ y: CGFloat) -> CGRect {
            CGRect(x: x - slot / 2, y: y - slot / 2, width: slot, height: slot)
        }
        var frames: [RoomPlace: CGRect] = [.on: box(x, top), .under: box(x, floor)]
        if third { frames[.next] = box(min(size.width - slot / 2 - 4, table.maxX + slot * 0.61), floor) }
        zones = frames
    }

    func hit(_ point: CGPoint) -> RoomPlace? { zones.first { $0.value.contains(point) }?.key }
}

struct AdventureRoom: View {
    @ObservedObject var s: GameSession
    let pack: AdventurePack
    let total: Int
    @State var task: RoomTask
    @State private var wrong: RoomPlace?
    @GestureState private var held: (word: AdventurePack.Word, at: CGPoint)?

    var body: some View {
        AdventurePage(s: s, pack: pack, total: total, exercise: .room(task)) {
            GeometryReader { area in
                let width = area.size.width
                let cell = max(44, min(134, (width - CGFloat(task.tray.count - 1) * 6) / CGFloat(task.tray.count)))
                let height = min(cell, min(130, max(52, area.size.height * 0.26)))
                let room = CGSize(width: width, height: max(100, area.size.height - height - 6))
                let layout = RoomLayout(size: room, places: task.places)
                VStack(spacing: 6) {
                    scene(layout, size: room)
                    HStack(spacing: 6) {
                        ForEach(task.tray) { word in
                            item(word, layout: layout, size: CGSize(width: cell, height: height))
                        }
                    }
                    .teaches("adventure-room", task.completed == 0 && task.selected == nil, (0.5, 0.57), (0.5, -0.32))
                }
                .frame(width: width)
                .overlay(alignment: .topLeading) {
                    if let held {
                        Art(held.word.art).frame(width: height, height: height)
                            .shadow(color: .black.opacity(0.2), radius: 5, y: 4)
                            .position(held.at).allowsHitTesting(false).accessibilityHidden(true)
                    }
                }
                .coordinateSpace(name: "adventure-room")
                .environment(\.layoutDirection, .leftToRight)
            }
        }
    }

    private func scene(_ layout: RoomLayout, size: CGSize) -> some View {
        ZStack(alignment: .topLeading) {
            if let image = Art.load("lang_room_bg") {
                Image(uiImage: image).resizable().scaledToFill()
                    .frame(width: size.width, height: size.height).clipped().accessibilityHidden(true)
            }
            Art("lang_table").frame(width: layout.table.width, height: layout.table.height)
                .position(x: layout.table.midX, y: layout.table.midY)
            ForEach(task.places, id: \.self) { place in
                if let box = layout.zones[place] { destination(place, box: box) }
            }
            if task.steps.count > 1 {
                Text("\(min(task.steps.count, task.completed + 1)) / \(task.steps.count)")
                    .font(.perek(.subheadline, .bold)).monospacedDigit().foregroundStyle(Color.ink)
                    .padding(8).background(.white.opacity(0.95), in: Capsule()).padding(8)
            }
        }
        .frame(width: size.width, height: size.height)
        .clipShape(RoundedRectangle(cornerRadius: 22))
    }

    private func destination(_ place: RoomPlace, box: CGRect) -> some View {
        let command = task.placed.first { $0.place == place }
        let placed = task.tray.first { $0.id == command?.item }
        let hover = held.map { box.contains($0.at) } ?? false
        let missed = s.retrying && wrong == place
        let edge: Color = missed ? .red : hover ? .orange : .tealGame
        return Button {
            if let placed { pack.preview([placed.text], reader: s.reader) }
            else if let selected = task.selected { placeItem(selected, at: place) }
            else { pack.preview([place.label], reader: s.reader) }
        } label: {
            ZStack {
                if let placed {
                    Art(placed.art)
                } else {
                    let shape = RoundedRectangle(cornerRadius: box.width * 0.24)
                    shape.fill(.white.opacity(hover ? 0.95 : 0.78))
                    shape.strokeBorder(edge, style: StrokeStyle(lineWidth: 2.5, dash: [6, 4]))
                    Text(verbatim: place.label).font(.perek(.headline)).foregroundStyle(edge)
                        .lineLimit(1).minimumScaleFactor(0.6).padding(4)
                }
            }
            .frame(width: box.width, height: box.height)
        }
        .buttonStyle(AnswerStyle(preview: { pack.preview([place.label], reader: s.reader) }))
        .accessibilityLabel([placed?.text, place.label].compactMap { $0 }.joined(separator: ", "))
        .accessibilityIdentifier("room-position-" + place.rawValue)
        .position(x: box.midX, y: box.midY)
    }

    private func item(_ word: AdventurePack.Word, layout: RoomLayout, size: CGSize) -> some View {
        let used = task.placed.contains { $0.item == word.id }
        let picked = task.selected == word.id || held?.word.id == word.id
        let shape = RoundedRectangle(cornerRadius: 15)
        let drag = DragGesture(minimumDistance: 8, coordinateSpace: .named("adventure-room"))
            .updating($held) { touch, current, _ in current = (word, touch.location) }
            .onEnded { touch in
                if let zone = layout.hit(touch.location) { placeItem(word.id, at: zone) }
            }
        return Button {
            wrong = nil
            if let choice = task.select(word.id) { pack.choose(choice, reader: s.reader) }
        } label: {
            ZStack {
                shape.fill(picked ? Color(hex: "FFEDC1") : .white)
                if used {
                    Image(systemName: "checkmark.circle.fill").font(.title2).foregroundStyle(Color.tealGame)
                } else {
                    Art(word.art).padding(6).opacity(held?.word.id == word.id ? 0.12 : 1)
                }
                shape.strokeBorder(picked ? Color.orange : Color(hex: "DCCAA8"), lineWidth: picked ? 3 : 1.5)
            }.frame(width: size.width, height: size.height)
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(drag), preview: { pack.preview([word.text], reader: s.reader) }))
        .accessibilityLabel(word.text).accessibilityIdentifier("room-item-" + word.id)
        .accessibilityAddTraits(picked ? .isSelected : [])
        .disabled(used || s.solved)
    }

    private func placeItem(_ id: String, at place: RoomPlace) {
        guard !s.solved, let (correct, direct) = task.place(id, at: place) else { return }
        if let direct { pack.choose(direct, reader: s.reader) }
        wrong = correct ? nil : place
        if !correct || task.finished { s.answer(correct) }
        else {
            s.dismissHint()
            s.speakInstructions(task.prompt.compactMap { pack.reading($0.text) })
        }
    }
}
