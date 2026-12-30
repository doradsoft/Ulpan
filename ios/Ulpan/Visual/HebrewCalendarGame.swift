import SwiftUI

struct HebrewMonthPage {
    let year: Int
    let yearLabel: String
    let monthSlot: Int
    let name: String
    let daysCount: Int
    let firstWeekday: Int
    let startEpochDay: Int
    let roshChodeshTwoDays: Bool

    func weekday(of day: Int) -> Int { (firstWeekday + day - 1) % 7 }
    func gregorian(of day: Int) -> (Int, Int, Int) { HebrewCalendarEngine.toGregorian(startEpochDay + day - 1) }

    func badge(day: Int) -> String? {
        switch (monthSlot, day) {
        case (0, 1), (0, 2): return "ר״ה"
        case (0, 10): return "כיפור"
        case (0, 15): return "סוכות"
        case (0, 22): return "ש״ת"
        case (2, 25): return "חנוכה"
        case (4, 15): return "ט״ו בשבט"
        case (6, 14): return "פורים"
        case (7, 15): return "פסח"
        case (8, 18): return "ל״ג בעומר"
        case (8, 28): return "ירושלים"
        case (9, 6): return "שבועות"
        default: return (day == 1 || day == 30) ? "ר״ח" : nil
        }
    }
}

struct CalendarTarget: Hashable {
    let monthIndex, day: Int
}

struct CalendarTask {
    let year: Int
    let pages: [HebrewMonthPage]
    let startPage: Int
    let canFlip: Bool
    let showGregorian: Bool
    let prompt: String
    let hintText: String
    let targets: Set<CalendarTarget>
}

struct CalendarProgress {
    let task: CalendarTask
    var page: Int
    private(set) var found = Set<CalendarTarget>()
    var wrong: CalendarTarget?

    init(_ task: CalendarTask) {
        self.task = task
        page = task.startPage
    }

    enum Tap: Equatable { case ignored, retry, found, complete }

    mutating func tap(_ target: CalendarTarget) -> Tap {
        guard target.monthIndex == page, found != task.targets, !found.contains(target) else { return .ignored }
        guard task.targets.contains(target) else {
            wrong = target
            return .retry
        }
        found.insert(target)
        wrong = nil
        return found == task.targets ? .complete : .found
    }
}

enum HebrewCalendarEngine {
    static let dayLetters = [
        "", "א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ז׳", "ח׳", "ט׳", "י׳",
        "י״א", "י״ב", "י״ג", "י״ד", "ט״ו", "ט״ז", "י״ז", "י״ח", "י״ט", "כ׳",
        "כ״א", "כ״ב", "כ״ג", "כ״ד", "כ״ה", "כ״ו", "כ״ז", "כ״ח", "כ״ט", "ל׳",
    ]
    static let weekdayShort = ["א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳"]
    static let weekdayFull = ["יום ראשון", "יום שני", "יום שלישי", "יום רביעי", "יום חמישי", "יום שישי", "יום שבת"]
    static let gregMonths = ["", "ינואר", "פברואר", "מרץ", "אפריל", "מאי", "יוני",
                             "יולי", "אוגוסט", "ספטמבר", "אוקטובר", "נובמבר", "דצמבר"]

    static func isLeap(_ year: Int) -> Bool { (7 * year + 1) % 19 < 7 }

    static func roshHashanahEpoch(_ year: Int) -> Int {
        let months = (235 * year - 234) / 19
        let hour = 1080
        let molad = 5 * hour + 204 + months * ((29 * 24 + 12) * hour + 793)
        var day = 1 + molad / (24 * hour)
        let time = molad % (24 * hour)
        let wd = day % 7
        if time >= 18 * hour ||
            (wd == 2 && !isLeap(year) && time >= 9 * hour + 204) ||
            (wd == 1 && isLeap(year - 1) && time >= 15 * hour + 589) {
            day += 1
        }
        return [0, 3, 5].contains(day % 7) ? day + 1 : day
    }

    static func toGregorian(_ epochDay: Int) -> (Int, Int, Int) {
        let jdn = epochDay + 347997
        let l0 = jdn + 68569
        let n = (4 * l0) / 146097
        let l1 = l0 - (146097 * n + 3) / 4
        let i = (4000 * (l1 + 1)) / 1461001
        let l2 = l1 - (1461 * i) / 4 + 31
        let j = (80 * l2) / 2447
        let day = l2 - (2447 * j) / 80
        let l3 = j / 11
        let month = j + 2 - 12 * l3
        let year = 100 * (n - 49) + i + l3
        return (year, month, day)
    }

    static func yearPages(_ year: Int) -> [HebrewMonthPage] {
        let start = roshHashanahEpoch(year)
        let next = roshHashanahEpoch(year + 1)
        let length = next - start
        let leap = length > 355
        let yearLabel = year == 5786 ? "תשפ״ו" : (year == 5787 ? "תשפ״ז" : String(year))
        let lengths = [30, length % 10 == 5 ? 30 : 29, length % 10 == 3 ? 29 : 30, 29, 30,
                       leap ? 30 : 0, 29, 30, 29, 30, 29, 30, 29]
        let names = ["תשרי", "חשוון", "כסלו", "טבת", "שבט", "אדר א׳", leap ? "אדר ב׳" : "אדר",
                     "ניסן", "אייר", "סיוון", "תמוז", "אב", "אלול"]
        var result = [HebrewMonthPage]()
        var cur = start
        var prevLen = 29
        for slot in lengths.indices where lengths[slot] > 0 {
            result.append(HebrewMonthPage(year: year, yearLabel: yearLabel, monthSlot: slot,
                                          name: names[slot], daysCount: lengths[slot],
                                          firstWeekday: cur % 7, startEpochDay: cur,
                                          roshChodeshTwoDays: prevLen == 30))
            cur += lengths[slot]
            prevLen = lengths[slot]
        }
        return result
    }

    static func deal(level: Level) -> [CalendarTask] {
        let p5786 = yearPages(5786)
        let p5787 = yearPages(5787)
        var tasks = [CalendarTask]()
        switch level {
        case .baby, .little:
            let m1 = Int.random(in: 0..<p5786.count)
            let wd1 = [0, 1, 5, 6].randomElement()!
            let page1 = p5786[m1]
            let col = Set((1...page1.daysCount).filter { page1.weekday(of: $0) == wd1 }.map { CalendarTarget(monthIndex: 0, day: $0) })
            tasks.append(CalendarTask(year: 5786, pages: [page1], startPage: 0, canFlip: false, showGregorian: false,
                                      prompt: "סמנו את כל \(weekdayFull[wd1]) בחודש \(page1.name)",
                                      hintText: "חפשו את עמודת \(weekdayShort[wd1]) וסמנו את כל הימים שבה", targets: col))
            let page2 = p5786[(m1 + 2) % p5786.count]
            let wd2 = [0, 5, 6].randomElement()!
            let pickFirst = Bool.random()
            let matching = (1...page2.daysCount).filter { page2.weekday(of: $0) == wd2 }
            let day2 = pickFirst ? matching.first! : matching.last!
            tasks.append(CalendarTask(year: 5786, pages: [page2], startPage: 0, canFlip: false, showGregorian: false,
                                      prompt: "סמנו את \(weekdayFull[wd2]) \(pickFirst ? "הראשון" : "האחרון") בחודש \(page2.name)",
                                      hintText: "עקבו אחרי עמודת \(weekdayShort[wd2])", targets: [CalendarTarget(monthIndex: 0, day: day2)]))
            let kislev = p5786.first { $0.monthSlot == 2 }!
            let kd = [11, 14, 25].randomElement()!
            tasks.append(CalendarTask(year: 5786, pages: [kislev], startPage: 0, canFlip: false, showGregorian: false,
                                      prompt: "סמנו את \(dayLetters[kd]) בכסלו",
                                      hintText: "מצאו בלוח את התאריך \(dayLetters[kd])", targets: [CalendarTarget(monthIndex: 0, day: kd)]))
            let shvat = p5786.first { $0.monthSlot == 4 }!
            tasks.append(CalendarTask(year: 5786, pages: [shvat], startPage: 0, canFlip: false, showGregorian: false,
                                      prompt: "סמנו את ט״ו בשבט (ראש השנה לאילנות)",
                                      hintText: "חפשו את היום ה־15 בחודש (ט״ו)", targets: [CalendarTarget(monthIndex: 0, day: 15)]))
        case .big:
            let shvatIdx = p5786.firstIndex { $0.monthSlot == 4 }!
            tasks.append(CalendarTask(year: 5786, pages: p5786, startPage: 2, canFlip: true, showGregorian: true,
                                      prompt: "דפדפו לחודש שבט וסמנו את ט״ו בשבט",
                                      hintText: "דפדפו קדימה מכסלו דרך טבת אל שבט וסמנו ט״ו",
                                      targets: [CalendarTarget(monthIndex: shvatIdx, day: 15)]))
            let nisanIdx = p5786.firstIndex { $0.monthSlot == 7 }!
            let jump = [5, 7].randomElement()!
            let nisan = p5786[nisanIdx]
            tasks.append(CalendarTask(year: 5786, pages: p5786, startPage: nisanIdx, canFlip: true, showGregorian: true,
                                      prompt: "היום \(weekdayFull[nisan.weekday(of: 3)]) ג׳ בניסן — סמנו מה התאריך בעוד \(jump == 7 ? "שבוע בדיוק" : "5 ימים")",
                                      hintText: "ספרו \(jump) ימים קדימה מג׳ בניסן",
                                      targets: [CalendarTarget(monthIndex: nisanIdx, day: 3 + jump)]))
            let sivanIdx = p5786.firstIndex { $0.monthSlot == 9 }!
            tasks.append(CalendarTask(year: 5786, pages: p5786, startPage: nisanIdx, canFlip: true, showGregorian: true,
                                      prompt: "דפדפו לחודש סיוון וסמנו את חג השבועות (ו׳ בסיוון)",
                                      hintText: "עברו מניסן דרך אייר אל סיוון וסמנו ו׳",
                                      targets: [CalendarTarget(monthIndex: sivanIdx, day: 6)]))
            let iyarIdx = p5786.firstIndex { $0.monthSlot == 8 }!
            let (gy, gm, gd) = p5786[iyarIdx].gregorian(of: 18)
            tasks.append(CalendarTask(year: 5786, pages: p5786, startPage: iyarIdx, canFlip: true, showGregorian: true,
                                      prompt: "סמנו בלוח את התאריך העברי המקביל ל־\(gd) ב\(gregMonths[gm]) \(gy)",
                                      hintText: "הציצו בתאריך הלועזי הקטן בתחתית כל משבצת בחודש אייר",
                                      targets: [CalendarTarget(monthIndex: iyarIdx, day: 18)]))
        case .teen:
            let iyarIdx = p5786.firstIndex { $0.monthSlot == 8 }!
            let sivanIdx = p5786.firstIndex { $0.monthSlot == 9 }!
            tasks.append(CalendarTask(year: 5786, pages: p5786, startPage: iyarIdx, canFlip: true, showGregorian: true,
                                      prompt: "היום כ״ז באייר — דפדפו קדימה וסמנו מה יהיה התאריך בעוד 6 ימים",
                                      hintText: "באייר יש 29 ימים בלבד, ולכן בעוד 6 ימים כבר נמצאים בסיוון",
                                      targets: [CalendarTarget(monthIndex: sivanIdx, day: 4)]))
            let adar1Idx = p5787.firstIndex { $0.monthSlot == 5 }!
            let adar2Idx = p5787.firstIndex { $0.monthSlot == 6 }!
            tasks.append(CalendarTask(year: 5787, pages: p5787, startPage: adar1Idx, canFlip: true, showGregorian: true,
                                      prompt: "בשנה המעוברת תשפ״ז — דפדפו לחודש שבו חוגגים פורים וסמנו י״ד בו",
                                      hintText: "בשנה מעוברת חוגגים פורים באדר ב׳ (מגילה ו׳ ב׳)",
                                      targets: [CalendarTarget(monthIndex: adar2Idx, day: 14)]))
            let shvatIdx = p5786.firstIndex { $0.monthSlot == 4 }!
            tasks.append(CalendarTask(year: 5786, pages: p5786, startPage: shvatIdx - 1, canFlip: true, showGregorian: true,
                                      prompt: "דפדפו לחודש שבט המלא (30 יום) וסמנו את היום הראשון של ראש חודש אדר (ל׳ בשבט)",
                                      hintText: "אחרי חודש מלא בן 30 יום יש ראש חודש של יומיים: ל׳ וא׳",
                                      targets: [CalendarTarget(monthIndex: shvatIdx, day: 30)]))
            let (gy, gm, gd) = p5786[1].gregorian(of: 7)
            tasks.append(CalendarTask(year: 5786, pages: p5786, startPage: 0, canFlip: true, showGregorian: true,
                                      prompt: "דפדפו מתשרי קדימה וסמנו את התאריך העברי שחל ב־\(gd) ב\(gregMonths[gm]) \(gy)",
                                      hintText: "דפדפו לחשוון וחפשו את התאריך הלועזי \(gd)/\(gm)",
                                      targets: [CalendarTarget(monthIndex: 1, day: 7)]))
        }
        return tasks.shuffled()
    }
}

struct HebrewCalendarGame: View {
    @ObservedObject var s: GameSession
    @State private var tasks = [CalendarTask]()

    var body: some View {
        ZStack {
            if tasks.indices.contains(s.stage) {
                HebrewCalendarBoard(s: s, task: tasks[s.stage], total: tasks.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if tasks.isEmpty {
                tasks = DealHistory.dealFresh(key: "HEBREW_CALENDAR:\(s.level.rawValue)",
                                              signature: { $0[0].prompt }) {
                    HebrewCalendarEngine.deal(level: s.level)
                }
            }
        }
    }
}

private struct HebrewCalendarBoard: View {
    @ObservedObject var s: GameSession
    @Environment(\.verticalSizeClass) private var verticalSize
    let task: CalendarTask
    let total: Int
    @State private var progress: CalendarProgress
    @State private var attempt = 0

    init(s: GameSession, task: CalendarTask, total: Int) {
        self.s = s; self.task = task; self.total = total
        _progress = State(initialValue: CalendarProgress(task))
    }

    var body: some View {
        let state = progress
        let hintTarget = s.hint && !s.solved ? task.targets.first { !state.found.contains($0) } : nil
        VStack(spacing: 8) {
            Text(s.solved ? "כל הכבוד! מצאתם בלוח השנה" : (s.hint ? task.hintText : task.prompt))
                .font(.perek(.headline, .bold)).foregroundStyle(Color.tealGame)
                .multilineTextAlignment(.center).padding(.horizontal, 6)
                .accessibilityIdentifier("cal-question")
            LessonBook(count: task.pages.count, page: $progress.page, unlocked: task.canFlip && !s.solved,
                       axis: .vertical, hintPage: hintTarget?.monthIndex,
                       title: { "\(task.pages[$0].name) \(task.pages[$0].yearLabel)" },
                       destinations: { _ in EmptyView() }) { idx in
                GeometryReader { area in
                    // Keep vertical swipes with FlipBook, even on a short landscape screen.
                    monthSheet(task.pages[idx], pageIndex: idx, hintTarget: hintTarget, state: state,
                               compact: area.size.height < 300)
                }
            }
            .frame(maxWidth: verticalSize == .compact ? 760 : 560, maxHeight: .infinity)
        }
        .onAppear {
            s.begin(total: total, question: "מצאו וסמנו בלוח השנה", source: task.prompt, hint: true)
        }
        .task(id: attempt) {
            guard progress.wrong != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            progress.wrong = nil
        }
    }

    private func monthSheet(_ month: HebrewMonthPage, pageIndex: Int, hintTarget: CalendarTarget?,
                            state: CalendarProgress, compact: Bool) -> some View {
        let firstG = month.gregorian(of: 1), lastG = month.gregorian(of: month.daysCount)
        let gregHeader = firstG.1 == lastG.1
            ? "\(HebrewCalendarEngine.gregMonths[firstG.1]) \(firstG.0)"
            : "\(HebrewCalendarEngine.gregMonths[firstG.1])–\(HebrewCalendarEngine.gregMonths[lastG.1]) \(lastG.0)"
        let weeks = (month.firstWeekday + month.daysCount + 6) / 7
        return VStack(spacing: compact ? 2 : 6) {
            HStack {
                Text("\(month.name) \(month.yearLabel)")
                    .font(.perek(compact ? 16 : 22, .bold)).foregroundStyle(.white)
                    .accessibilityIdentifier("cal-month-title")
                Spacer()
                Text(task.showGregorian ? "\(gregHeader) · \(month.daysCount) ימים" : "\(month.daysCount) ימים")
                    .font(.perek(.caption, .bold)).foregroundStyle(Color(hex: "FFF2C6"))
            }
            .padding(.horizontal, 12).padding(.vertical, compact ? 2 : 6)
            .background(Color.tealGame, in: RoundedRectangle(cornerRadius: 12))

            HStack(spacing: 4) {
                ForEach(0..<7, id: \.self) { wd in
                    Text(HebrewCalendarEngine.weekdayShort[wd])
                        .font(.perek(.caption, .bold)).foregroundStyle(Color.ink)
                        .frame(maxWidth: .infinity).padding(.vertical, compact ? 0 : 3)
                        .background(wd == 6 ? Color(hex: "FFEDC1") : Color(hex: "E7F2EE"),
                                    in: RoundedRectangle(cornerRadius: 6))
                }
            }

            VStack(spacing: compact ? 2 : 4) {
                ForEach(0..<weeks, id: \.self) { w in
                    HStack(spacing: 4) {
                        ForEach(0..<7, id: \.self) { wd in
                            let day = w * 7 + wd - month.firstWeekday + 1
                            if (1...month.daysCount).contains(day) {
                                let key = CalendarTarget(monthIndex: pageIndex, day: day)
                                let isFound = state.found.contains(key)
                                let isWrong = state.wrong == key
                                let isHint = hintTarget == key
                                let badge = month.badge(day: day)
                                let bg: Color = isFound ? Color(hex: "CCF1DF") : isWrong ? Color(hex: "FFD7CD")
                                    : isHint ? Color(hex: "FFE599") : wd == 6 ? Color(hex: "FFF6DD")
                                    : badge != nil ? Color(hex: "F0F7FF") : .white
                                let edge: Color = isFound ? Color(hex: "1F9D55") : isWrong ? Color(hex: "B52F1E")
                                    : isHint ? Color(hex: "D8943A") : Color(hex: "D4DDD9")
                                Button { tap(pageIndex, day) } label: {
                                    dateLabel(month, day: day, badge: badge, compact: compact)
                                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                                        .background(bg, in: RoundedRectangle(cornerRadius: 8))
                                        .overlay(RoundedRectangle(cornerRadius: 8).stroke(edge, lineWidth: isFound || isHint || isWrong ? 2 : 1))
                                }
                                // Require a tap, even when a locked page has no pager to cancel a drag.
                                .buttonStyle(AnswerStyle()).disabled(s.solved)
                                .accessibilityAddTraits(isFound ? .isSelected : [])
                                .accessibilityValue(isHint ? "רמז" : isWrong ? "נסו שוב" : "")
                                .accessibilityIdentifier("cal-day-\(pageIndex)-\(day)")
                            } else {
                                Color.clear.frame(maxWidth: .infinity, maxHeight: .infinity)
                            }
                        }
                    }
                }
            }
        }
        .padding(compact ? 4 : 10).background(Color(hex: "FFFCF5"))
    }

    private func dateLabel(_ month: HebrewMonthPage, day: Int, badge: String?, compact: Bool) -> some View {
        let layout = compact ? AnyLayout(HStackLayout(spacing: 2)) : AnyLayout(VStackLayout(spacing: 1))
        return layout {
            Text(HebrewCalendarEngine.dayLetters[day])
                .font(.perek(.caption, .bold)).foregroundStyle(Color.ink).lineLimit(1)
            if badge != nil || task.showGregorian {
                VStack(spacing: compact ? 0 : 1) {
                    if let badge {
                        Text(badge).font(.perek(fixed: 9, .bold))
                            .foregroundStyle(Color.tealGame).lineLimit(1).minimumScaleFactor(0.75)
                    }
                    if task.showGregorian {
                        let g = month.gregorian(of: day)
                        Text("\(g.2)/\(g.1)").font(.perek(fixed: 9))
                            .foregroundStyle(Color(hex: "5D7673")).lineLimit(1)
                    }
                }
            }
        }
    }

    private func tap(_ monthIndex: Int, _ day: Int) {
        guard !s.solved else { return }
        let result = progress.tap(CalendarTarget(monthIndex: monthIndex, day: day))
        guard result != .ignored else { return }
        s.dismissHint()
        if result == .retry { attempt += 1; s.answer(false) }
        if result == .complete { s.answer(true) }
    }
}
