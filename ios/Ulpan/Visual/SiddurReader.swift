import SwiftUI

struct SiddurReader: View {
    let level: Level
    let close: () -> Void
    @AppStorage("siddur.rite") private var savedRite = ""
    @State private var position: Position?
    @State private var unavailable = false

    private struct Position {
        let book: SiddurBook
        let rite: SiddurBook.Rite
        var page: Int
    }

    var body: some View {
        VStack(spacing: 8) {
            if let selection = Binding($position) {
                reader(selection)
            } else {
                back
                if unavailable {
                    Text("לא ניתן לפתוח את הסידור").font(.perek(.headline))
                } else {
                    ProgressView()
                }
            }
        }
        .padding(.horizontal, 12).padding(.vertical, 6)
        .frame(maxWidth: 720).frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.paper.ignoresSafeArea())
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("siddur-reader")
        .accessibilityAddTraits(.isModal)
        .accessibilityAction(.escape, close)
        .task {
            let book = await Task.detached(priority: .userInitiated) { SiddurBook.bundled }.value
            guard !Task.isCancelled else { return }
            guard let book else { unavailable = true; return }
            let rite = book.preferred(savedRite)
            position = Position(book: book, rite: rite, page: rite.opening(level))
        }
    }

    private var back: some View {
        Button("חזרה למשחק", action: close)
            .font(.perek(.headline, .bold)).lineLimit(1).minimumScaleFactor(0.75).frame(minHeight: 44)
            .keyboardShortcut(.cancelAction)
            .accessibilityIdentifier("siddur-close")
    }

    private func reader(_ selection: Binding<Position>) -> some View {
        let current = selection.wrappedValue
        let rite = current.rite, page = rite.pages[current.page]
        return VStack(spacing: 8) {
            HStack(spacing: 8) {
                Text("סידור לימות החול").font(.perek(.title2, .bold)).lineLimit(2)
                    .multilineTextAlignment(.center).minimumScaleFactor(0.7).accessibilityAddTraits(.isHeader)
                menu("נוסח", "rite", rite.name, current.book.rites, name: \.name, key: { $0.id }) { next in
                    guard next.id != rite.id else { return }
                    position = Position(book: current.book, rite: next, page: next.corresponding(to: page, level: level))
                    savedRite = next.id
                }
                back
            }
            HStack(spacing: 8) {
                menu("תפילה", "service", page.serviceName, rite.services, name: \.serviceName, key: { $0.service }) {
                    selection.page.wrappedValue = $0.id
                }
                menu("חלק בתפילה", "section", page.title, rite.sections[page.service] ?? [],
                     name: \.title, key: { String($0.id) }) {
                    selection.page.wrappedValue = $0.id
                }
            }
            LessonBook(count: rite.pages.count, page: selection.page, unlocked: true, hintPage: nil,
                       title: { "עמוד \($0 + 1) מתוך \(rite.pages.count)" },
                       destinations: { _ in EmptyView() }) { index in
                sheet(rite.pages[index])
            }
            // Page numbers are local to a rite, so don't reuse another rite's controllers.
            .id(rite.id)
        }
    }

    private func menu<Item: Identifiable>(_ label: String, _ id: String, _ selected: String,
                                          _ options: [Item], name: KeyPath<Item, String>,
                                          key: @escaping (Item) -> String,
                                          choose: @escaping (Item) -> Void) -> some View {
        Menu {
            ForEach(options) { item in
                let title = item[keyPath: name]
                Button { choose(item) } label: {
                    if title == selected { Label(title, systemImage: "checkmark") }
                    else { Text(verbatim: title) }
                }
                .accessibilityIdentifier("siddur-\(id)-\(key(item))")
            }
        } label: {
            HStack(spacing: 4) {
                VStack(alignment: .leading, spacing: 0) {
                    Text(label).font(.perek(.caption)).foregroundStyle(Color.tealGame)
                    Text(verbatim: selected).font(.perek(.headline, .bold))
                        .lineLimit(2).minimumScaleFactor(0.7)
                }
                Spacer(minLength: 0)
                Image(systemName: "chevron.down").font(.caption.bold())
            }
            .padding(.horizontal, 10).frame(minHeight: 44)
            .foregroundStyle(Color.ink).background(.white, in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color.tealGame.opacity(0.45)))
        }
        .accessibilityLabel(label).accessibilityValue(selected)
        .accessibilityIdentifier("siddur-\(id)")
    }

    private func sheet(_ page: SiddurBook.Page) -> some View {
        ScrollView(.vertical) {
            VStack(spacing: 12) {
                Text(verbatim: page.title).font(.perek(.title2, .bold))
                    .foregroundStyle(Color.tealGame).multilineTextAlignment(.center)
                    .accessibilityAddTraits(.isHeader).accessibilityIdentifier("siddur-title")
                Rectangle().fill(Color(hex: "CBAB67")).frame(width: 72, height: 2)
                Text(prayer(page.text)).font(.perek(24, relativeTo: .title2))
                    .foregroundStyle(Color.ink)
                    .lineSpacing(7).multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .accessibilityIdentifier("siddur-text")
            }
            .padding(.vertical, 18)
        }
        .accessibilityIdentifier("siddur-page")
        // Keep both turning edges clear of the text's vertical scroll gesture.
        .padding(.horizontal, 24)
        .background(Color(hex: "FFFEF9"))
        .overlay(Rectangle().strokeBorder(Color(hex: "D4BC87"), lineWidth: 1))
        .overlay(alignment: .leading) {
            Rectangle().fill(Color.tealGame).frame(width: 4).allowsHitTesting(false)
        }
    }

    private func prayer(_ text: String) -> AttributedString {
        var result = AttributedString()
        for span in SiddurBook.Page.spans(in: text) {
            var part = AttributedString(String(span.text))
            if span.instruction {
                part.font = Font.perek(18, .medium)
                part.foregroundColor = Color(hex: "805322")
            }
            result.append(part)
        }
        return result
    }
}
