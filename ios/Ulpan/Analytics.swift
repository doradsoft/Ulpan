import Foundation

/// Anonymous play counts for Google Analytics, sent without its SDK. The visit number is random, lives in
/// memory and changes on every launch, so nothing connects two visits or identifies a player or device.
/// Builds without a key, including debug and pull request builds, send nothing.
@MainActor
enum Analytics {
    private static let visit = Visit()
    private static let session: URLSession = {
        let config = URLSessionConfiguration.ephemeral
        config.httpCookieStorage = nil
        config.urlCache = nil
        config.timeoutIntervalForRequest = 10
        return URLSession(configuration: config)
    }()

    static func gameStart(_ id: String, level: Level) { send("game_start", id, level) }
    static func gameFinish(_ id: String, level: Level) { send("game_finish", id, level) }

    static func setting(_ key: String) -> String? {
        let value = Bundle.main.object(forInfoDictionaryKey: key) as? String
        return value?.isEmpty == false ? value : nil
    }

    private static func send(_ event: String, _ id: String, _ level: Level) {
        guard let stream = setting("UlpanAnalyticsID"), let secret = setting("UlpanAnalyticsSecret"),
              var url = URLComponents(string: "https://www.google-analytics.com/mp/collect"),
              let body = try? JSONSerialization.data(withJSONObject: visit.body(event, game: id, level: level))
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
        // Offline play is normal. Drop the count instead of storing it on the device.
        session.dataTask(with: request).resume()
    }
}

struct Visit {
    private let client = "\(Int32.random(in: 1...Int32.max)).\(Int32.random(in: 1...Int32.max))"
    private let session = String(Int32.random(in: 1...Int32.max))

    func body(_ event: String, game: String, level: Level) -> [String: Any] {
        ["client_id": client,
         "consent": ["ad_user_data": "DENIED", "ad_personalization": "DENIED"],
         "events": [["name": event,
                     "params": ["session_id": session, "engagement_time_msec": 1, "app": "ios",
                                "game": game, "level": Self.name(level)] as [String: Any]] as [String: Any]]]
    }

    /// The same names as Android's Difficulty.
    static func name(_ level: Level) -> String {
        switch level {
        case .baby: "BABY"
        case .little: "LITTLE"
        case .big: "BIG"
        case .teen: "TEEN"
        }
    }
}
