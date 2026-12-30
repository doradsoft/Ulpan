import SwiftUI
import UIKit

private let subjects = Catalog.shared.topics.reduce(into: [String]()) { all, topic in
    if !all.contains(topic.category) { all.append(topic.category) }
}

private func topicsOf(_ subject: String) -> [Topic] {
    Catalog.shared.topics.filter { $0.category == subject }
}

struct Home: View {
    @Binding var level: Level
    let open: (Lesson, Level, HebrewDay) -> Void
    @Environment(\.isEnabled) private var enabled
    @Environment(\.scenePhase) private var phase
    @State private var today = HebrewDay.today()
    @State private var filter = LibraryFilter()
    @State private var sheet: LibrarySheet?
    @State private var activeSeries: GameSeries?
    @State private var searchID: UUID?
    private var searching: Bool { searchID != nil }
    @State private var played = Set<String>()

    private var active: Bool { enabled && phase == .active && sheet == nil && activeSeries == nil }
    private var games: [Lesson] { filter.games(on: today) }

    private func launch(_ game: Lesson, from source: String) {
        // Scene phase gates timers and keyboard shortcuts. A tap can arrive
        // before SwiftUI reports the transition back to the active phase.
        guard enabled && sheet == nil else { return }
        let choice = filter.level(for: game, preferred: level)
        level = choice
        played.insert(game.id)
        Analytics.visit.start(game.id, level: choice, from: source)
        open(game, choice, today)
    }

    private func play() {
        if let game = DealHistory.pickGame(games) { launch(game, from: "random") }
    }

    private var summary: String {
        var names = [String]()
        for category in subjects {
            let children = topicsOf(category)
            let included = children.filter { filter.topics.contains($0.id) }
            names += included.count == children.count ? [category] : included.map(\.name)
        }
        return names.isEmpty ? "כל הקטגוריות" : names.joined(separator: " · ")
    }

    var body: some View {
        let choices = games
        let activeSeriesGames: [Lesson] = {
            guard let series = activeSeries else { return [] }
            let byId = Dictionary(uniqueKeysWithValues: choices.map { ($0.id, $0) })
            return series.games.compactMap { byId[$0] }
        }()
        let showingSeries = activeSeries != nil && activeSeriesGames.count >= 2
        let libraryCovered = showingSeries || searching
        ZStack {
            GeometryReader { geo in
                let wide = geo.size.width >= 820
                let width = geo.size.width - (wide ? 56 : 28)
                ScrollView {
                    LazyVStack(spacing: 8) {
                        Welcome(wide: wide, tall: geo.size.height >= 720, available: !choices.isEmpty,
                                play: play, search: { searchID = UUID() })
                        filters
                        if filter.seasonal {
                            Text(today.label).font(.perek(.headline)).foregroundStyle(Color.tealGame)
                                .multilineTextAlignment(.center).accessibilityIdentifier("calendar-summary")
                        }
                        let languagesSelected = filter.selected && topicsOf("לימוד שפות").contains { filter.topics.contains($0.id) }
                        let missingPack = !filter.languages.hasLessons
                        let showPicker = languagesSelected || (missingPack && (!filter.selected || filter.topics.isEmpty))
                        sections(choices, width: width, wide: wide, showPicker: showPicker)
                        if choices.isEmpty && !(languagesSelected && missingPack) {
                            Text("אין משחקים מתאימים לבחירה הזו").font(.perek(.title3)).padding(.top)
                            Tile("להצגת כל המשחקים", selected: true) { filter = LibraryFilter() }
                                .frame(maxWidth: 290, minHeight: 48)
                        }
                        HStack(spacing: 16) {
                            Button("מקורות וקריינות") { sheet = .credits }
                            Button("מדיניות פרטיות ותנאי שימוש") { sheet = .privacy }
                        }.foregroundStyle(Color.tealGame).font(.perek(.body, .bold)).multilineTextAlignment(.center).padding(.vertical)
                    }
                    .frame(width: max(1, width))
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                }
                .accessibilityIdentifier("library")
                .accessibilityHidden(libraryCovered || !enabled)
            }
            // Keep both scroll axes mounted and the library viewport stable as the keyboard appears.
            .ignoresSafeArea(.keyboard)
            .opacity(libraryCovered ? 0 : 1)
            .allowsHitTesting(!libraryCovered)
            .disabled(libraryCovered)
            .accessibilityHidden(libraryCovered)

            if let searchID {
                // Keep the same field and scroll view through play, but never reuse them on a new search.
                GameSearch(games: choices, close: { self.searchID = nil }) { game in
                    launch(game, from: "home")
                }
                .id(searchID)
            } else if showingSeries, let series = activeSeries {
                SeriesView(series: series, games: activeSeriesGames, played: played, close: { activeSeries = nil },
                           launch: { launch($0, from: "series") })
            }
        }
        .onChange(of: enabled ? (showingSeries ? activeSeries?.id ?? "" : "") : nil, initial: true) { _, series in
            if let series { Analytics.visit.library(series: series.isEmpty ? nil : series) }
        }
        .foregroundStyle(Color.ink)
        .background(Color.paper.ignoresSafeArea())
        .background {
            HomeKeyboard(active: active && !searching, play: play)
        }
        .sheet(item: $sheet) { value in
            Group {
                if value == .filters {
                    TopicEditor(day: today, filter: filter) { filter = $0 }
                } else {
                    LibraryInfo(sheet: value)
                }
            }.environment(\.layoutDirection, .rightToLeft)
        }
        .task(id: active) {
            while active && !Task.isCancelled {
                today = HebrewDay.today()
                try? await Task.sleep(for: .seconds(30))
            }
        }
    }

    @ViewBuilder
    private func sections(_ available: [Lesson], width: CGFloat, wide: Bool, showPicker: Bool) -> some View {
        let rows = filter.gamesByTopic(available)
        ForEach(subjects, id: \.self) { category in
            let topics = topicsOf(category).filter { rows[$0.id] != nil }
            let picker = showPicker && category == "לימוד שפות"
            if !topics.isEmpty || picker {
                HStack(spacing: 14) {
                    Text(category)
                        .font(.perek(wide ? 32 : 27, .heavy))
                        .foregroundStyle(Color.tealGame).accessibilityAddTraits(.isHeader)
                    Capsule().fill(Color(hex: "E6D5B8")).frame(height: 2)
                }.padding(.top, 12)
                if picker {
                    LanguagePickerView(selection: filter.languages) { filter.languages = $0 }
                        .frame(maxWidth: 760)
                }
                ForEach(topics) { topic in
                    let items = filter.rowItems(for: rows[topic.id] ?? [])
                    LibraryRow(topic: topic, items: items, played: played, width: width, wide: wide,
                               active: active && !searching, launch: { launch($0, from: "home") }, openSeries: { activeSeries = $0 })
                        .id(topic.id + items.map(\.id).joined(separator: ","))
                }
            }
        }
    }

    private var filters: some View {
        VStack(spacing: 4) {
            HStack(spacing: 12) {
                checkButton("מעגל השנה", on: filter.seasonal) { filter.seasonal.toggle() }
                    .accessibilityIdentifier("filter-calendar")
                checkButton("קטגוריות נבחרות", on: filter.selected) {
                    if filter.selected { filter.selected = false } else { sheet = .filters }
                }.accessibilityIdentifier("filter-selection")
            }
            if filter.selected {
                Button(summary + "    לשינוי ›") { sheet = .filters }
                    .font(.perek(.subheadline, .bold)).foregroundStyle(Color.tealGame)
                    .padding(.horizontal, 14).padding(.vertical, 7)
                    .background(Color(hex: "DFF1E7"), in: Capsule())
                    .accessibilityIdentifier("edit-filters")
            }
            HStack(spacing: 4) {
                ForEach([nil] + Level.allCases.map(Optional.some), id: \.self) { age in
                    let checked = filter.age == age
                    Button { filter.age = age } label: {
                        VStack(spacing: 3) {
                            HStack(spacing: 3) {
                                Image(systemName: checked ? "largecircle.fill.circle" : "circle")
                                    .foregroundStyle(Color.tealGame)
                                if let age { Image(systemName: age.symbol) }
                            }
                            .font(.perek(.title3)).minimumScaleFactor(0.6).frame(height: 24)
                            AgeLabel(level: age)
                        }
                        .frame(maxWidth: .infinity, minHeight: 74)
                        .background(Color(hex: checked ? "DFF1E7" : "F6F0E3"), in: RoundedRectangle(cornerRadius: 15))
                    }.buttonStyle(.plain)
                        .accessibilityLabel(age?.accessibleLabel ?? "כל הגילים")
                        .accessibilityAddTraits(checked ? .isSelected : [])
                        .accessibilityIdentifier("age-" + (age.map { String(describing: $0).uppercased() } ?? "ALL"))
                }
            }
            .accessibilityElement(children: .contain)
            .accessibilityLabel("דרגת קושי")
            .frame(maxWidth: 460)
        }
    }
}

private func tick(_ checked: Bool, partial: Bool = false) -> some View {
    Image(systemName: partial ? "minus.square.fill" : checked ? "checkmark.square.fill" : "square")
        .font(.perek(.title3)).foregroundStyle(Color.tealGame).accessibilityHidden(true)
}

private func checkButton(_ label: String, on: Bool, action: @escaping () -> Void) -> some View {
    Button(action: action) {
        HStack(spacing: 6) {
            tick(on)
            Text(label).font(.perek(.body, .bold)).lineLimit(1).minimumScaleFactor(0.72)
        }.frame(minHeight: 44)
    }.buttonStyle(.plain).accessibilityAddTraits(on ? .isSelected : [])
}

private struct Welcome: View {
    let wide, tall, available: Bool
    let play: () -> Void
    let search: () -> Void

    private var heading: some View {
        HStack(spacing: 6) {
            Art("ulpan").frame(width: wide ? 88 : 58, height: wide ? 88 : 58)
            Text("אולפן").font(.perek(wide ? 58 : 38, .heavy))
        }
        .padding(.horizontal, 50)
        .overlay(alignment: .trailing) {
            Button(action: search) {
                Image(systemName: "magnifyingglass").font(.title2.bold()).foregroundStyle(Color.tealGame)
                    .frame(width: 44, height: 44).background(Color(hex: "DFF1E7"), in: Circle())
            }
            .buttonStyle(.plain).accessibilityLabel("חיפוש משחק").accessibilityIdentifier("open-search")
        }
    }

    private var landscape: some View {
        Color.clear.overlay {
            if let image = Art.load("landscape") {
                Image(uiImage: image).resizable().scaledToFill()
            }
        }.clipShape(RoundedRectangle(cornerRadius: 26))
            .allowsHitTesting(false).accessibilityHidden(true)
    }

    private var button: some View {
        Button(action: play) {
            HStack(spacing: 14) {
                Image(systemName: "play.fill")
                    .font(.perek(fixed: wide ? 19 : 16, .bold))
                    .foregroundStyle(Color.ink).frame(width: wide ? 42 : 34, height: wide ? 42 : 34)
                    .background(Color(hex: "FFD77C"), in: Circle())
                Text("משחקים").font(.perek(fixed: wide ? 32 : 26, .heavy))
            }.foregroundStyle(.white).frame(width: wide ? 278 : 218)
                .padding(.vertical, wide ? 15 : 9)
                .background {
                    RoundedRectangle(cornerRadius: 19)
                        .fill(available ? Color.tealGame : .gray)
                        .shadow(color: Color.ink, radius: 0, y: 4)
                }
                .contentShape(Rectangle())
        }.disabled(!available).accessibilityIdentifier("play-random")
    }

    var body: some View {
        Group {
            if wide {
                HStack(spacing: 24) {
                    VStack(spacing: 26) {
                        heading
                        button
                    }
                    landscape.frame(height: tall ? 278 : 208)
                }.frame(maxWidth: 1260)
            } else {
                VStack(spacing: 6) {
                    heading
                    ZStack(alignment: .bottom) {
                        landscape.frame(height: tall ? 158 : 112).padding(.bottom, 26)
                        button
                    }
                }
            }
        }.padding(.bottom, 6)
    }
}

private struct GameSearch: View {
    let games: [Lesson]
    let close: () -> Void
    let launch: (Lesson) -> Void
    @Environment(\.isEnabled) private var enabled
    @State private var query = ""
    @State private var openedID: String?
    @FocusState private var editing: Bool

    var body: some View {
        let matches = LibrarySearch.results(for: query, in: games)
        GeometryReader { geo in
            let wide = geo.size.width >= 820
            let gap: CGFloat = wide ? 16 : 10
            let width = min(1080, max(1, geo.size.width - (wide ? 56 : 28)))
            let columns = max(2, Int((width + gap) / ((wide ? 210 : 156) + gap)))
            let cardWidth = max(1, min(270, (width + gap) / CGFloat(columns) - gap))
            VStack(spacing: 10) {
                field
                ScrollViewReader { proxy in
                    ScrollView {
                        if matches.isEmpty {
                            Text("לא נמצאו משחקים").font(.perek(.title3, .bold))
                                .padding().accessibilityIdentifier("search-empty")
                        } else {
                            results(matches, columns: columns, width: cardWidth, gap: gap)
                        }
                    }
                    .scrollDismissesKeyboard(.interactively)
                    .accessibilityIdentifier("search-results")
                    .id(query)
                    .onChange(of: enabled) { _, active in
                        guard active, let id = openedID else { return }
                        openedID = nil
                        // Without an anchor SwiftUI moves only as far as necessary after a resize.
                        if matches.contains(where: { $0.id == id }) { proxy.scrollTo(id) }
                    }
                }
            }
            .frame(width: width).frame(maxWidth: .infinity).padding(.top, 8)
        }
        .background(Color.paper.ignoresSafeArea())
        // Give Escape its own container. Otherwise the first button can inherit
        // the entire screen as its accessibility frame after returning from play.
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(enabled ? .isModal : [])
        .accessibilityAction(.escape) { if enabled { dismiss() } }
        .onAppear { editing = enabled && openedID == nil }
        .onChange(of: query) { _, value in if value.isEmpty { dismiss() } }
    }

    private func results(_ matches: [Lesson], columns: Int, width: CGFloat, gap: CGFloat) -> some View {
        let items = Array(repeating: GridItem(.fixed(width), spacing: gap), count: columns)
        return LazyVGrid(columns: items, spacing: gap + 4) {
            ForEach(matches) { game in
                Button {
                    editing = false
                    openedID = game.id
                    launch(game)
                } label: {
                    LibraryCard(item: .single(game), layout: LibraryCardLayout(width: width))
                }
                .buttonStyle(.plain).accessibilityIdentifier("game-" + game.id)
                .id(game.id)
            }
        }
        .padding(.vertical, 5)
    }

    private var field: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass").accessibilityHidden(true)
            TextField("חיפוש משחק", text: $query)
                .font(.perek(.title3)).foregroundStyle(Color.ink)
                .textInputAutocapitalization(.never).autocorrectionDisabled()
                .focused($editing).submitLabel(.search).onSubmit { editing = false }
                .accessibilityIdentifier("game-search")
            Button(action: dismiss) {
                Image(systemName: "xmark.circle.fill").font(.title2)
                    .frame(width: 44, height: 44).contentShape(Rectangle())
            }
            .buttonStyle(.plain).keyboardShortcut(.cancelAction)
            .frame(width: 44, height: 44)
            .accessibilityLabel(query.isEmpty ? "סגירת החיפוש" : "ניקוי וסגירת החיפוש")
            .accessibilityIdentifier("search-clear")
        }
        .foregroundStyle(Color.tealGame).padding(.leading, 14).padding(.trailing, 4)
        .padding(.vertical, 3).background(.white, in: Capsule())
        .overlay(Capsule().strokeBorder(Color.tealGame, lineWidth: 1.5).allowsHitTesting(false))
        .frame(maxWidth: 680)
    }

    private func dismiss() {
        editing = false
        openedID = nil
        query = ""
        close()
    }
}

private struct LibraryRow: View {
    let topic: Topic
    let items: [LibraryRowItem]
    let played: Set<String>
    let width: CGFloat
    let wide, active: Bool
    let launch: (Lesson) -> Void
    let openSeries: (GameSeries) -> Void
    @State private var page: Int? = 0
    @State private var hovering = false
    @GestureState private var dragging = false
    @FocusState private var focused: Bool
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.accessibilityVoiceOverEnabled) private var voiceOver

    private var gap: CGFloat { wide ? 16 : 10 }
    private var slots: Int { max(2, Int((width + gap) / ((wide ? 210 : 156) + gap))) }
    private var cardWidth: CGFloat { max(1, min(270, (width + gap) / CGFloat(slots) - gap)) }
    private var last: Int { max(0, items.count - slots) }
    private var index: Int { min(last, page ?? 0) }
    private var idle: Bool { active && last > 0 && !dragging && !hovering && !focused && !reduceMotion && !voiceOver }

    var body: some View {
        let layout = LibraryCardLayout(width: cardWidth, row: items)
        VStack(alignment: .leading, spacing: 5) {
            if last > 0 {
                ViewThatFits(in: .horizontal) {
                    HStack {
                        title.fixedSize()
                        Spacer(minLength: 12)
                        buttons(0...last).fixedSize()
                    }
                    VStack(alignment: .leading, spacing: 0) {
                        title
                        let fit = max(1, Int(width / 40))
                        let rows = last / fit + 1
                        let perRow = (last + rows) / rows
                        ForEach(0..<rows, id: \.self) { row in
                            buttons((row * perRow)...min(last, row * perRow + perRow - 1))
                        }
                    }
                }
            } else { title }
            ScrollView(.horizontal) {
                HStack(spacing: gap) {
                    ForEach(items.indices, id: \.self) { i in
                        let item = items[i]
                        Button {
                            switch item {
                            case .single(let game): launch(game)
                            case .series(let series, _): openSeries(series)
                            }
                        } label: {
                            LibraryCard(item: item, layout: layout, played: played)
                        }
                        .buttonStyle(.plain)
                        .accessibilityIdentifier(item.id)
                        .id(i)
                    }
                }.scrollTargetLayout().padding(.bottom, 5)
            }
            .scrollIndicators(.hidden).scrollTargetBehavior(.viewAligned)
            .scrollPosition(id: $page, anchor: .leading)
            .simultaneousGesture(DragGesture().updating($dragging) { _, state, _ in state = true })
            .focused($focused)
        }
        .frame(width: max(1, width), alignment: .leading)
        .onHover { hovering = $0 }
        .onChange(of: last) { _, n in if (page ?? 0) > n { page = n } }
        .task(id: "\(idle)-\(index)") {
            guard idle else { return }
            try? await Task.sleep(for: .milliseconds(8500))
            if !Task.isCancelled { go(index == last ? 0 : index + 1) }
        }
    }

    private var title: some View {
        Text(topic.name).font(.perek(fixed: wide ? 24 : 20, .bold))
            .lineLimit(1).minimumScaleFactor(0.7)
            .accessibilityAddTraits(.isHeader).accessibilityIdentifier("topic-" + topic.id)
    }

    private func go(_ target: Int) {
        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.38)) { page = target }
    }

    private func buttons(_ range: ClosedRange<Int>) -> some View {
        HStack(spacing: 0) {
            ForEach(Array(range), id: \.self) { i in
                Button { go(i) } label: {
                    Capsule().fill(i == index ? Color.tealGame : Color(hex: "CCB98F"))
                        .frame(width: i == index ? 21 : 10, height: 10)
                        .frame(width: 40, height: 40).contentShape(Rectangle())
                }.accessibilityLabel("עמוד \(i + 1) מתוך \(last + 1)")
                    .accessibilityAddTraits(i == index ? .isSelected : [])
            }
        }
    }
}

/// Compute the space above the artwork once for the whole row, including offscreen series.
struct LibraryCardLayout {
    let width: CGFloat
    let reservesStack: Bool
    let backRise: CGFloat = 10
    let badgeRise: CGFloat = 9
    let badgeHeight: CGFloat = 20

    init(width: CGFloat, row: [LibraryRowItem] = []) {
        self.width = width
        reservesStack = row.contains {
            if case .series = $0 { return true }
            return false
        }
    }

    var headroom: CGFloat { reservesStack ? backRise + 2 : 0 }
    var artInset: CGFloat { reservesStack ? badgeHeight - badgeRise + 4 : 10 }
    var artSize: CGFloat { min(width * 0.54, 116) }
}

struct LibraryCard: View {
    let item: LibraryRowItem
    let layout: LibraryCardLayout
    var played = Set<String>()

    var body: some View {
        switch item {
        case .single(let game):
            face(game.art, game.title, game.subtitle, fill: Color(hex: game.fill), outline: Color(hex: game.edge))
        case .series(let series, let games):
            let done = games.filter { played.contains($0.id) }.count
            let badge = done > 0 ? "סדרה · \(done)/\(games.count)" : "סדרה · \(games.count) משחקים"
            face(series.art, series.title, series.subtitle, fill: Color(hex: series.fill),
                 outline: Color(hex: series.edge), badge: badge)
                .accessibilityLabel("\(series.title), סדרה של \(games.count) משחקים")
                .accessibilityValue("שיחקתם \(done) מתוך \(games.count)")
        }
    }

    private func face(_ art: String, _ title: String, _ subtitle: String, fill: Color,
                      outline: Color, badge: String? = nil) -> some View {
        let large = layout.width >= 200
        let shape = RoundedRectangle(cornerRadius: 18)
        return VStack(spacing: 3) {
            Art(art).frame(width: layout.artSize, height: layout.artSize)
            Text(title).font(.perek(fixed: large ? 23 : 20, .heavy))
                .lineLimit(1).minimumScaleFactor(0.58).frame(height: large ? 31 : 27)
            Text(subtitle).font(.perek(fixed: large ? 17 : 15))
                .lineLimit(2).minimumScaleFactor(0.63).multilineTextAlignment(.center)
                .frame(height: large ? 46 : 40)
        }
        .padding(.horizontal, 8).padding(.top, layout.artInset).padding(.bottom, 10)
        .frame(width: layout.width)
        .background {
            ZStack(alignment: .top) {
                if badge != nil {
                    RoundedRectangle(cornerRadius: 14)
                        .fill(outline.opacity(0.25))
                        .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(outline))
                        .frame(width: max(1, layout.width - 32), height: 32)
                        .offset(y: -layout.backRise)
                    RoundedRectangle(cornerRadius: 16)
                        .fill(fill)
                        .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(outline))
                        .frame(width: max(1, layout.width - 16), height: 32)
                        .offset(y: -layout.backRise / 2)
                }
                shape.fill(outline).offset(y: 3)
                shape.fill(fill)
            }
        }
        .overlay(shape.strokeBorder(outline))
        .overlay(alignment: .top) {
            if let badge {
                Text(badge)
                    .font(.perek(fixed: large ? 12 : 11, .bold)).foregroundStyle(.white)
                    .lineLimit(1).minimumScaleFactor(0.65)
                    .padding(.horizontal, 8).frame(height: layout.badgeHeight)
                    .background(Color.tealGame, in: Capsule())
                    .padding(.horizontal, 4).offset(y: -layout.badgeRise)
            }
        }
        .padding(.top, layout.headroom)
        .contentShape(Rectangle())
        .accessibilityElement(children: .combine)
    }
}

private struct SeriesView: View {
    let series: GameSeries
    let games: [Lesson]
    let played: Set<String>
    let close: () -> Void
    let launch: (Lesson) -> Void

    var body: some View {
        let done = games.filter { played.contains($0.id) }.count
        let nextGame = games.first { !played.contains($0.id) } ?? games[0]
        let nextLabel = done == 0
            ? "התחילו בסדרה: \(nextGame.title)"
            : done < games.count
                ? "המשיכו למשחק הבא: \(nextGame.title)"
                : "שחקו שוב: \(nextGame.title)"
        GeometryReader { geo in
            let wide = geo.size.width >= 820
            let margin: CGFloat = wide ? 28 : 14
            let gap: CGFloat = wide ? 16 : 10
            let usable = min(1080, max(1, geo.size.width - margin * 2))
            let columns = max(2, Int((usable + gap) / ((wide ? 220 : 160) + gap)))
            let cardWidth = max(1, min(270, (usable + gap) / CGFloat(columns) - gap))
            ScrollView {
                VStack(spacing: 12) {
                    HStack(spacing: 12) {
                        Button(action: close) {
                            Art("ulpan").frame(width: 48, height: 44)
                                .overlay(alignment: .bottomLeading) {
                                    Image(systemName: "house.fill").font(.caption.bold()).foregroundStyle(.white)
                                        .padding(4).background(Color.tealGame, in: Circle())
                                }
                        }
                        .accessibilityLabel("לאולפן").accessibilityIdentifier("home")
                        VStack(alignment: .leading, spacing: 2) {
                            Text(series.title)
                                .font(.perek(wide ? 34 : 26, .heavy))
                                .accessibilityAddTraits(.isHeader)
                            Text(series.subtitle).font(.perek(fixed: wide ? 18 : 15))
                        }
                        Spacer()
                        Art(series.art).frame(width: wide ? 64 : 48, height: wide ? 64 : 48)
                    }
                    VStack(alignment: .leading, spacing: 6) {
                        Text("\(games.count) משחקים פתוחים בסדרה · שיחקתם \(done) מתוך \(games.count)")
                            .font(.perek(fixed: wide ? 17 : 15, .bold))
                            .accessibilityIdentifier("series-progress")
                        HStack(spacing: 6) {
                            ForEach(games) { game in
                                let visited = played.contains(game.id)
                                let isNext = game.id == nextGame.id
                                Capsule()
                                    .fill(visited || isNext ? Color.tealGame : Color(hex: "CCB993"))
                                    .frame(width: isNext ? 24 : 12, height: 10)
                            }
                        }
                    }
                    .padding(.horizontal, 14).padding(.vertical, 10)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color(hex: series.fill), in: RoundedRectangle(cornerRadius: 18))
                    .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: series.edge), lineWidth: 1.5))

                    Tile(nextLabel, selected: true) { launch(nextGame) }
                        .frame(maxWidth: 420, minHeight: 48)
                        .accessibilityIdentifier("series-next")

                    LazyVGrid(columns: Array(repeating: GridItem(.fixed(cardWidth), spacing: gap), count: columns), spacing: gap) {
                        ForEach(Array(games.enumerated()), id: \.element.id) { index, game in
                            let visited = played.contains(game.id)
                            let isNext = game.id == nextGame.id && done > 0 && done < games.count
                            Button { launch(game) } label: {
                                ZStack(alignment: .topLeading) {
                                    LibraryCard(item: .single(game), layout: LibraryCardLayout(width: cardWidth))
                                    HStack(spacing: 4) {
                                        Text(visited ? "✓" : "\(index + 1)")
                                            .font(.perek(fixed: 13, .heavy))
                                            .foregroundStyle(visited ? .white : Color.tealGame)
                                            .frame(width: 26, height: 26)
                                            .background(visited ? Color.tealGame : Color.paper, in: Circle())
                                            .overlay(Circle().strokeBorder(Color.tealGame, lineWidth: 1.5))
                                        if isNext {
                                            Text("הבא")
                                                .font(.perek(fixed: 12, .bold))
                                                .foregroundStyle(Color.ink)
                                                .padding(.horizontal, 7).padding(.vertical, 2)
                                                .background(Color(hex: "FFD77C"), in: Capsule())
                                        }
                                    }
                                    .padding(8)
                                }
                            }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier("game-" + game.id)
                        }
                    }
                }
                .frame(maxWidth: 1080)
                .frame(maxWidth: .infinity)
                .padding(.horizontal, margin).padding(.vertical, 10)
            }
            .background(Color.paper.ignoresSafeArea())
            .accessibilityIdentifier("series-view")
        }
        .onKeyPress(.escape) {
            close()
            return .handled
        }
    }
}

private enum LibrarySheet: String, Identifiable {
    case filters = "קטגוריות נבחרות"
    case credits = "מקורות וקריינות"
    case privacy = "מדיניות פרטיות ותנאי שימוש"
    var id: String { rawValue }
}

private struct TopicEditor: View {
    let day: HebrewDay
    let apply: (LibraryFilter) -> Void
    @State private var draft: LibraryFilter
    @State private var expanded: String?
    @Environment(\.dismiss) private var close

    init(day: HebrewDay, filter: LibraryFilter, apply: @escaping (LibraryFilter) -> Void) {
        self.day = day
        self.apply = apply
        var copy = filter
        copy.selected = true
        _draft = State(initialValue: copy)
    }

    private var eligible: [Lesson] {
        var copy = draft
        copy.selected = false
        return copy.games(on: day)
    }

    var body: some View {
        let count = draft.games(on: day).count
        VStack {
            HStack {
                Text("קטגוריות נבחרות").font(.perek(.title2, .bold)).accessibilityAddTraits(.isHeader)
                Spacer()
                Button("ביטול") { close() }
            }
            ScrollView {
                Text("בלי סימון יוצגו כל הקטגוריות").font(.perek(.body))
                ForEach(subjects, id: \.self) { category in
                    group(category)
                }
            }
            Text(count == 0 ? "אין משחקים מתאימים" : count == 1 ? "משחק אחד מתאים" : "\(count) משחקים מתאימים")
                .foregroundStyle(Color.tealGame).font(.perek(.headline)).accessibilityAddTraits(.updatesFrequently)
            Tile("אישור", selected: true) {
                apply(draft)
                close()
            }.accessibilityIdentifier("apply-filters")
        }
        .padding().background(Color.paper).foregroundStyle(Color.ink)
        .presentationDetents([.medium, .large])
    }

    private func group(_ category: String) -> some View {
        let topics = topicsOf(category)
        let ids = Set(topics.map(\.id))
        let checked = draft.topics.isSuperset(of: ids)
        let partial = !checked && !draft.topics.isDisjoint(with: ids)
        let open = category == expanded
        let available = eligible.filter { $0.topics.contains(where: ids.contains) }.count
        return VStack(spacing: 0) {
            HStack {
                Button {
                    if checked { draft.topics.subtract(ids) } else { draft.topics.formUnion(ids) }
                } label: {
                    tick(checked, partial: partial).frame(width: 44, height: 44)
                }
                .accessibilityLabel("כל הנושאים ב" + category)
                .accessibilityValue(partial ? "בחירה חלקית" : checked ? "נבחר" : "לא נבחר")
                Button {
                    expanded = open ? nil : category
                } label: {
                    HStack {
                        Text(category).font(.perek(.headline))
                        Spacer()
                        Text(available == 0 ? "ללא משחקים" : available == 1 ? "משחק אחד" : "\(available) משחקים")
                            .font(.perek(.subheadline))
                        Image(systemName: open ? "chevron.up" : "chevron.down")
                    }.padding(.trailing).frame(minHeight: 46)
                }
            }
            if open {
                if category == "לימוד שפות" {
                    LanguagePickerView(selection: draft.languages) { draft.languages = $0 }
                        .padding(.horizontal, 12).padding(.vertical, 6)
                }
                ForEach(topics) { topic in
                    let selected = draft.topics.contains(topic.id)
                    HStack {
                        checkButton(topic.name, on: selected) {
                            if selected { draft.topics.remove(topic.id) } else { draft.topics.insert(topic.id) }
                        }.accessibilityIdentifier("subcategory-" + topic.id)
                        Spacer()
                        if !eligible.contains(where: { $0.topics.contains(topic.id) }) {
                            Text("ללא משחקים").font(.perek(.footnote))
                        }
                    }.padding(.leading, 42).padding(.trailing)
                }
            }
        }.background(Color(hex: open ? "E6F4ED" : "F6F0E3"), in: RoundedRectangle(cornerRadius: 15))
    }
}

private struct LanguagePickerView: View {
    let selection: LanguageSelection
    let update: (LanguageSelection) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                Text("שפת אם:").font(.perek(.subheadline, .bold))
                Text(selection.nativeLabel)
                    .font(.perek(.subheadline, .heavy)).foregroundStyle(Color.tealGame)
                    .padding(.horizontal, 12).padding(.vertical, 4)
                    .background(Color(hex: "DFF1E7"), in: Capsule())
                    .accessibilityIdentifier("lang-native")
            }
            Text("שפה ללימוד:").font(.perek(.subheadline, .bold))
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(StudyLanguage.allCases) { lang in
                        chip(lang.label, selected: selection.primary == lang, id: "lang-primary-\(lang.rawValue)") {
                            update(selection.withPrimary(lang))
                        }
                    }
                }
            }
            Text("שפת לימוד משנית (אופציונלית):").font(.perek(.subheadline, .bold))
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    chip("ללא", selected: selection.secondary == nil, id: "lang-secondary-NONE") {
                        update(selection.withSecondary(nil))
                    }
                    ForEach(StudyLanguage.allCases.filter { $0 != selection.primary }) { lang in
                        chip(lang.label, selected: selection.secondary == lang, id: "lang-secondary-\(lang.rawValue)") {
                            update(selection.withSecondary(lang))
                        }
                    }
                }
            }
            Text("שפות פעילות: \(selection.activeLanguages.joined(separator: " · "))")
                .font(.perek(.footnote, .bold)).foregroundStyle(Color.tealGame)
                .accessibilityIdentifier("lang-summary")
            if !selection.hasLessons {
                Text("כרגע אפשר ללמוד אנגלית. שיעורים בשפות נוספות יתווספו בהמשך.")
                    .font(.perek(.subheadline))
                Tile("לבחירת אנגלית", selected: true) { update(selection.withSecondary(.english)) }
                    .accessibilityIdentifier("lang-choose-english")
            }
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(.white, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(Color.tealGame.opacity(0.35), lineWidth: 1.5))
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("lang-picker")
    }

    private func chip(_ label: String, selected: Bool, id: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .font(.perek(.subheadline, .bold))
                .foregroundStyle(selected ? .white : Color.ink)
                .padding(.horizontal, 12).padding(.vertical, 6)
                .background(selected ? Color.tealGame : Color(hex: "F6F0E3"), in: Capsule())
                .overlay(Capsule().strokeBorder(selected ? Color.tealGame : Color(hex: "CCB993")))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
        .accessibilityIdentifier(id)
    }
}

private struct LibraryInfo: View {
    let sheet: LibrarySheet
    @Environment(\.dismiss) private var close

    private var sections: [(String, String)] {
        let credits = sheet == .credits
        guard let url = Bundle.main.url(forResource: credits ? "gates" : "index", withExtension: credits ? "txt" : "html"),
              let text = try? String(contentsOf: url, encoding: .utf8) else { return [] }
        if credits {
            let licenses = ["Siddur.txt", "AlHeperek.txt", "GveretLevin.txt", "NotoEmoji.txt", "FlipBook.txt", "onnxruntime-LICENSE"]
            return [("", text)] + licenses.compactMap { name -> (String, String)? in
                guard let file = Bundle.main.url(forResource: name, withExtension: nil),
                      let license = try? String(contentsOf: file, encoding: .utf8) else { return nil }
                return ((name as NSString).deletingPathExtension, license)
            }
        }
        let main = text.components(separatedBy: "<main>").last?.components(separatedBy: "</main>").first ?? ""
        return main.components(separatedBy: "<h2>").map { part in
            let pieces = part.components(separatedBy: "</h2>")
            let body = (pieces.last ?? "").replacingOccurrences(of: "</p>", with: "\n")
                .replacingOccurrences(of: "<[^>]+>", with: "", options: .regularExpression)
                .replacingOccurrences(of: "&amp;", with: "&").trimmingCharacters(in: .whitespacesAndNewlines)
            return (pieces.count > 1 ? pieces[0] : "", body)
        }
    }

    var body: some View {
        VStack {
            HStack {
                Text(sheet.rawValue).font(.perek(.title2, .bold))
                Spacer()
                Button("סגירה") { close() }
            }
            ScrollView {
                VStack(alignment: .leading, spacing: 10) {
                    ForEach(sections, id: \.0) { section in
                        if !section.0.isEmpty {
                            Text(section.0).font(.perek(.headline)).accessibilityAddTraits(.isHeader)
                        }
                        Text(verbatim: section.1).font(.perek(.body))
                    }
                }.frame(maxWidth: .infinity, alignment: .leading).textSelection(.enabled)
            }
        }.padding().background(Color.paper)
    }
}

private struct HomeKeyboard: UIViewRepresentable {
    let active: Bool
    let play: () -> Void

    final class KeyView: UIView {
        var choose: (() -> Void)?
        override var canBecomeFirstResponder: Bool { choose != nil }

        override func pressesBegan(_ presses: Set<UIPress>, with event: UIPressesEvent?) {
            guard let code = presses.first?.key?.keyCode.rawValue, let choose else {
                super.pressesBegan(presses, with: event)
                return
            }
            if code == 40 || code == 88 { choose() } // Return or numeric keypad Enter
            else { super.pressesBegan(presses, with: event) }
        }
    }

    func makeUIView(context: Context) -> KeyView {
        let view = KeyView()
        view.isUserInteractionEnabled = true
        return view
    }

    func updateUIView(_ view: KeyView, context: Context) {
        view.choose = active ? play : nil
        if active && !view.isFirstResponder {
            DispatchQueue.main.async { if view.canBecomeFirstResponder { view.becomeFirstResponder() } }
        } else if !active && view.isFirstResponder {
            view.resignFirstResponder()
        }
    }
}
