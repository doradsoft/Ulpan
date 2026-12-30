import Foundation

/// The bundle is opened only when a prayer game first requests the siddur.
/// Keep slices of the file and decode pointed paragraphs only for hosted pages.
struct SiddurBook: Sendable {
    struct Page: Identifiable, Sendable {
        let id: Int
        let service, serviceName, title: String
        fileprivate let bytes: Data

        var text: String {
            String(decoding: bytes, as: UTF8.self).replacingOccurrences(of: "\\n", with: "\n")
        }

        /// The editions can nest a direction inside another bracketed direction.
        static func spans(in text: String) -> [(text: Substring, instruction: Bool)] {
            var spans = [(Substring, Bool)]()
            var start = text.startIndex, depth = 0
            for index in text.indices {
                if text[index] == "[" {
                    if depth == 0 {
                        if index > start { spans.append((text[start..<index], false)) }
                        start = index
                    }
                    depth += 1
                } else if text[index] == "]", depth > 0 {
                    depth -= 1
                    if depth == 0 {
                        spans.append((text[start...index], true))
                        start = text.index(after: index)
                    }
                }
            }
            if start < text.endIndex { spans.append((text[start...], depth > 0)) }
            return spans
        }
    }

    struct Rite: Identifiable, Sendable {
        let id, name: String
        fileprivate(set) var pages = [Page]()
        fileprivate(set) var services = [Page]()
        fileprivate(set) var sections = [String: [Page]]()

        fileprivate mutating func append(_ page: Page) {
            let newService = pages.last?.service != page.service
            if newService { services.append(page) }
            if newService || pages.last?.title != page.title {
                sections[page.service, default: []].append(page)
            }
            pages.append(page)
        }

        func opening(_ level: Level) -> Int {
            guard let morning = sections["shacharit"], let first = morning.first else { return 0 }
            if level == .teen, let amidah = morning.first(where: { $0.title.hasPrefix("עמידה") }) {
                return amidah.id
            }
            return first.id
        }

        func corresponding(to page: Page, level: Level) -> Int {
            guard let prayers = sections[page.service] else { return opening(level) }
            return prayers.first { $0.title == page.title }?.id ?? prayers.first?.id ?? opening(level)
        }
    }

    private(set) var rites = [Rite]()

    static let bundled: SiddurBook? = {
        guard let url = Bundle.main.url(forResource: "siddur", withExtension: "tsv"),
              let data = try? Data(contentsOf: url, options: .mappedIfSafe) else { return nil }
        return SiddurBook(data)
    }()

    init?(_ data: Data) {
        for line in data.split(separator: 10) {
            let row = line.last == 13 ? line.dropLast() : line
            let fields = row.split(separator: 9, omittingEmptySubsequences: false)
            guard fields.count == 6, !fields.contains(where: \.isEmpty) else { return nil }
            func field(_ index: Int) -> String { String(decoding: fields[index], as: UTF8.self) }
            let slug = field(0)
            let index = rites.firstIndex { $0.id == slug } ?? rites.count
            if index == rites.count { rites.append(Rite(id: slug, name: field(1))) }
            let page = Page(id: rites[index].pages.count, service: field(2), serviceName: field(3),
                            title: field(4), bytes: fields[5])
            rites[index].append(page)
        }
        if rites.isEmpty { return nil }
    }

    func preferred(_ savedID: String) -> Rite {
        rites.first { $0.id == savedID } ?? rites[0]
    }
}
