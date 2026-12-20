import SwiftUI

struct ScienceGame: View {
    @ObservedObject var s: GameSession

    var body: some View {
        switch s.id {
        case "CIRCUIT": CircuitGame(s: s)
        case "LOGIC_GATES": LogicGatesGame(s: s)
        case "MIX_COLORS": PaintGame(s: s)
        case "ELEMENTS": ElementGame(s: s)
        case "TEMPERATURE": TemperatureGame(s: s)
        default: DropLesson(s: s)
        }
    }
}
