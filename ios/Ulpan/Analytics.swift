import Foundation

/// Sends anonymous play events to Google Analytics without its SDK.
/// Builds without a key, including pull request builds, send nothing.
@MainActor
enum Analytics {
    /// A development build or a simulator sends nothing, even with a key.
    #if DEBUG || targetEnvironment(simulator)
    static let released = false
    #else
    static let released = true
    #endif

    static let visit = Visit(version: setting("CFBundleShortVersionString") ?? "", send: send)

    private static let session: URLSession = {
        let config = URLSessionConfiguration.ephemeral
        config.httpCookieStorage = nil
        config.urlCache = nil
        config.timeoutIntervalForRequest = 10
        return URLSession(configuration: config)
    }()

    static func setting(_ key: String) -> String? {
        let value = Bundle.main.object(forInfoDictionaryKey: key) as? String
        return value?.isEmpty == false ? value : nil
    }

    private static func send(_ event: [String: Any]) {
        guard released, let stream = setting("UlpanAnalyticsID"), let secret = setting("UlpanAnalyticsSecret"),
              var url = URLComponents(string: "https://www.google-analytics.com/mp/collect"),
              let body = try? JSONSerialization.data(withJSONObject: event)
        else { return }
        url.queryItems = [URLQueryItem(name: "measurement_id", value: stream),
                          URLQueryItem(name: "api_secret", value: secret)]
        guard let address = url.url else { return }
        var request = URLRequest(url: address)
        request.httpMethod = "POST"
        request.httpBody = body
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        // The default values name the system version and the device's languages.
        request.setValue("Ulpan", forHTTPHeaderField: "User-Agent")
        request.setValue("he", forHTTPHeaderField: "Accept-Language")
        // Offline play is normal. Drop the event instead of storing it on the device.
        session.dataTask(with: request).resume()
    }
}

/// One run of the app, as Google Analytics sees it. The visit number is random, lives in memory and changes on
/// every launch, so nothing connects two visits or identifies a player or device. See Play counts in spec.md.
/// Apple's rules for children's apps also exclude device information, so unlike Android no device type is sent.
@MainActor
final class Visit {
    private struct Play {
        let game: String
        var level: Level
        var from: String
        var began: TimeInterval
        var started = true
        var boards = 0
        var mistakes = 0
        var hints = 0

        mutating func reset(_ now: TimeInterval) {
            began = now
            boards = 0
            mistakes = 0
            hints = 0
        }

        var names: [String: Any] { ["game": game, "level": Visit.name(level)] }
        func totals(_ now: TimeInterval) -> [String: Any] {
            names.merging(["boards": boards, "mistakes": mistakes, "hints": hints,
                           "seconds": Int(now - began)]) { $1 }
        }
    }

    private let client = "\(Int32.random(in: 1...Int32.max)).\(Int32.random(in: 1...Int32.max))"
    private let session = String(Int32.random(in: 1...Int32.max))
    private let version: String
    private let clock: () -> TimeInterval
    private let send: @MainActor ([String: Any]) -> Void
    private var play: Play?
    private var title = ""
    private var path = ""
    private var idle: TimeInterval = 0
    private var stopped: TimeInterval?
    private var last: TimeInterval

    init(version: String, clock: @escaping () -> TimeInterval = { Date.timeIntervalSinceReferenceDate },
         send: @escaping @MainActor ([String: Any]) -> Void) {
        self.version = version
        self.clock = clock
        self.send = send
        last = clock()
    }

    /// Time with the app on screen.
    private var now: TimeInterval { (stopped ?? clock()) - idle }

    func pause() {
        if stopped == nil { stopped = clock() }
    }

    func resume() {
        if let stopped { idle += clock() - stopped }
        stopped = nil
    }

    /// Home, or a series when one is open. Coming back from an unfinished game also reports leaving it.
    func library(series: String?) {
        if let play, play.started { event("game_leave", play.totals(now)) }
        play = nil
        if let series { page("Series/" + series, "series/\(series.lowercased())/") } else { page("Home", "") }
    }

    func start(_ game: String, level: Level, from: String) {
        page("Game/" + game, "game/\(game.lowercased())/")
        play = Play(game: game, level: level, from: from, began: now)
        reportStart()
    }

    func level(_ level: Level) {
        guard play != nil, play?.level != level else { return }
        play?.level = level
        play?.reset(now)
        if let play, play.started { event("level_change", play.names) }
    }

    func mistake() {
        resumePlay()
        play?.mistakes += 1
    }

    func hint() {
        resumePlay()
        play?.hints += 1
        if let play { event("hint_use", play.names.merging(["board": play.boards + 1]) { $1 }) }
    }

    func study() {
        if let play { event("study_open", play.names) }
    }

    func board(last: Bool) {
        resumePlay()
        play?.boards += 1
        guard let done = play else { return }
        event(last ? "game_finish" : "board_finish", done.totals(now))
        if last {
            // Another round of the same game begins with the player's next action.
            play?.started = false
            play?.from = "replay"
            play?.reset(now)
        }
    }

    private func resumePlay() {
        guard play?.started == false else { return }
        play?.started = true
        reportStart()
    }

    private func reportStart() {
        if let play { event("game_start", play.names.merging(["opened_from": play.from]) { $1 }) }
    }

    private func page(_ title: String, _ path: String) {
        guard title != self.title else { return }
        self.title = title
        self.path = path
        event("page_view", [:])
    }

    private func event(_ name: String, _ details: [String: Any]) {
        let now = now
        let shared: [String: Any] = [
            "session_id": session, "engagement_time_msec": max(1, Int((now - last) * 1000)),
            "source_platform": "iOS", "app_version": version,
            "page_title": title, "page_location": "https://ulpan.games/" + path,
        ]
        last = now
        let entry: [String: Any] = ["name": name, "params": shared.merging(details) { $1 }]
        send(["client_id": client,
              "consent": ["ad_user_data": "DENIED", "ad_personalization": "DENIED"],
              "events": [entry]])
    }

    /// The same names as Android's Difficulty.
    nonisolated static func name(_ level: Level) -> String {
        switch level {
        case .baby: "BABY"
        case .little: "LITTLE"
        case .big: "BIG"
        case .teen: "TEEN"
        }
    }
}
