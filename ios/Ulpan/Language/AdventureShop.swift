import SwiftUI

struct AdventureShop: View {
    @ObservedObject var s: GameSession
    let pack: AdventurePack
    let total: Int
    @State var task: ShopTask

    var body: some View {
        AdventurePage(s: s, pack: pack, total: total, exercise: .shop(task)) {
            GeometryReader { area in
                let width = area.size.width, height = area.size.height
                let compact = height < 268 && width > 290
                let customerWidth = min(114, width - 200)
                let layout = compact ? AnyLayout(HStackLayout(spacing: 6)) : AnyLayout(VStackLayout(spacing: 5))
                layout {
                    customer(compact: compact)
                        .frame(width: compact ? customerWidth : nil, height: compact ? nil : min(180, max(92, height * 0.32)))
                    VStack(spacing: 5) {
                        shelf
                        basket.frame(height: min(88, max(44, height * 0.19)))
                        AdventureActions(undo: { task.undo() }, clear: { task.clear() },
                                         canUndo: !task.basket.isEmpty && !s.solved,
                                         canCheck: !task.basket.isEmpty && !s.solved, submit: serve)
                    }
                }
            }
        }
        .onAppear {
            s.onNumber = add
            s.onEnter = serve
        }
    }

    private func customer(compact: Bool) -> some View {
        let layout = compact ? AnyLayout(VStackLayout(spacing: 2)) : AnyLayout(HStackLayout(spacing: 8))
        return layout {
            Button { s.reader.recite(task.requests.compactMap { pack.reading($0.text) }, replay: true) } label: {
                Art("lang_customer")
            }
            .buttonStyle(.plain)
            .accessibilityLabel("האזנה להזמנה")
            VStack(spacing: 4) {
                clarification("Which item?", reply: task.requests.map(\.which), id: "shop-which")
                clarification("How many?", reply: task.requests.map(\.howMany), id: "shop-count")
            }
            .frame(maxWidth: 180)
        }
        .frame(maxWidth: 420)
    }

    private func clarification(_ label: String, reply: [String], id: String) -> some View {
        Button { pack.preview(reply, reader: s.reader) } label: {
            HStack(spacing: 4) {
                Image(systemName: "speaker.wave.2.fill").font(.caption).accessibilityHidden(true)
                Text(verbatim: label).font(.perek(.headline)).lineLimit(1).minimumScaleFactor(0.65)
            }
            .environment(\.layoutDirection, .leftToRight)
            .foregroundStyle(Color.ink).padding(.horizontal, 6).frame(maxWidth: .infinity, minHeight: 44)
            .background(Color(hex: "FFEDC1"), in: RoundedRectangle(cornerRadius: 15))
        }
        .buttonStyle(AnswerStyle(preview: { pack.preview([label], reader: s.reader) }))
        .accessibilityIdentifier(id)
    }

    private var shelf: some View {
        HStack(spacing: 6) {
            ForEach(task.shelf.indices, id: \.self) { index in
                let product = task.shelf[index]
                let count = task.basket.filter { $0 == product.id }.count
                let shape = RoundedRectangle(cornerRadius: 14)
                Button { add(index) } label: {
                    Art(product.art).padding(6)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background(.white, in: shape)
                        .overlay(shape.strokeBorder(count > 0 ? Color.tealGame : Color(hex: "DCCAA8"), lineWidth: 2))
                        .overlay(alignment: .topTrailing) {
                            if count > 0 {
                                Text("\(count)").font(.perek(.headline)).foregroundStyle(.white)
                                    .frame(width: 26, height: 26).background(Color.tealGame, in: Circle()).padding(3)
                            }
                        }
                }
                .buttonStyle(AnswerStyle(preview: { pack.preview([product.text], reader: s.reader) }))
                .accessibilityLabel(product.text)
                .accessibilityValue("\(count) בסל")
                .accessibilityIdentifier("shop-product-\(index)")
                .disabled(s.solved)
            }
        }
        .padding(.bottom, 4)
        .background(alignment: .bottom) {
            Capsule().fill(Color(hex: "B67136")).frame(height: 7)
        }
    }

    private var basket: some View {
        let shape = RoundedRectangle(cornerRadius: 18)
        return HStack(spacing: 4) {
            Image(systemName: "basket.fill").font(.title2).foregroundStyle(Color(hex: "86512C"))
            if task.basket.isEmpty {
                Text("הסל שלי").font(.perek(.headline)).foregroundStyle(Color.ink)
            } else {
                ForEach(task.basket.indices, id: \.self) { index in
                    if let word = task.shelf.first(where: { $0.id == task.basket[index] }) {
                        Art(word.art)
                    }
                }
            }
        }
        .padding(.horizontal, 10).padding(.vertical, 4)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(hex: "F8DEB0"), in: shape)
        .overlay(shape.strokeBorder(s.solved ? Color.tealGame : s.retrying ? Color.red : Color(hex: "BA854D"), lineWidth: 2))
        .accessibilityElement(children: .ignore).accessibilityLabel("הסל שלי")
        .accessibilityValue("\(task.basket.count) פריטים").accessibilityIdentifier("shop-basket")
    }

    private func add(_ index: Int) {
        guard !s.solved, task.shelf.indices.contains(index) else { return }
        let word = task.shelf[index]
        guard task.add(word.id) else { return }
        s.dismissHint()
        pack.choose(word, reader: s.reader)
    }

    private func serve() {
        guard !s.solved, !task.basket.isEmpty else { return }
        s.answer(task.correct)
    }
}
