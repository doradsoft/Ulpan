import SwiftUI

/// One stop in the offline Second Temple model. Coordinates belong to the plan,
/// measured from its physical top left, regardless of the language of the UI.
struct MountStation: Decodable, Identifiable {
    let id, scene, walk, plan: String
    let x, y: CGFloat
    let clue, source: String
}

struct MountViewer: View {
    let station: MountStation
    let planOnly: Bool
    @Binding var expanded: Bool
    @State private var overhead = false
    private var plan: Bool { planOnly || overhead }

    var body: some View {
        Button { expanded = true } label: {
            MountPicture(station: station, plan: plan, animate: true)
                .id(station.id)
                .clipShape(RoundedRectangle(cornerRadius: 16))
                .overlay(alignment: .topTrailing) {
                    Image(systemName: "arrow.up.left.and.arrow.down.right")
                        .frame(width: 34, height: 34).background(Color.paper, in: Circle()).padding(6)
                }
                .overlay(alignment: .bottomLeading) {
                    Text("הדמיית בית שני").font(.perek(.caption, .bold)).foregroundStyle(.white)
                        .padding(.horizontal, 9).padding(.vertical, 3)
                        .background(Color.black.opacity(0.65), in: Capsule()).padding(6)
                }
                .contentShape(RoundedRectangle(cornerRadius: 16))
        }
        .accessibilityLabel(plan ? "הגדלת המפה" : "הגדלת התמונה")
        .accessibilityValue("הדמיית בית שני")
        .accessibilityIdentifier("mount-expand")
        .overlay(alignment: .topLeading) {
            if !planOnly {
                Button { overhead.toggle() } label: {
                    Label(plan ? "תמונה" : "מפה", systemImage: plan ? "photo" : "map.fill")
                        .font(.perek(.subheadline, .bold))
                        .padding(.horizontal, 10).frame(height: 34)
                        .background(Color.paper, in: Capsule())
                }
                .accessibilityLabel(plan ? "תמונה" : "מפה")
                .accessibilityIdentifier("mount-toggle")
                .padding(6)
            }
        }
        .buttonStyle(.plain)
        .fullScreenCover(isPresented: $expanded) {
            MountDetail(station: station, plan: plan) { expanded = false }
        }
    }
}

private struct MountPicture: View {
    let station: MountStation
    let plan: Bool
    let animate: Bool
    var magnification: CGFloat = 1
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var frame = 0

    var body: some View {
        GeometryReader { g in
            let w = g.size.width, h = g.size.height
            if plan {
                Art(station.plan)
                Circle().fill(Color(hex: "CC371C"))
                    .overlay(Circle().stroke(.white, lineWidth: 2))
                    .overlay(Circle().fill(.white).padding(5))
                    .frame(width: 16, height: 16).shadow(radius: 3)
                    .scaleEffect(1 / magnification)
                    .position(x: w * station.x, y: h * station.y)
                    .accessibilityHidden(true)
            } else if animate, !reduceMotion, frame < 16, let strip = Art.load(station.walk) {
                // Draw only inside the viewport. A clipped, oversized Image can still
                // intercept taps on the station strip when it moves behind the buttons.
                Canvas { context, size in
                    context.draw(Image(uiImage: strip), in: CGRect(
                        x: -size.width * CGFloat(frame % 4), y: -size.height * CGFloat(frame / 4),
                        width: size.width * 4, height: size.height * 4))
                }
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
                    .task {
                        while frame < 16 {
                            do { try await Task.sleep(for: .milliseconds(63)) } catch { return }
                            frame += 1
                        }
                    }
            } else {
                Art(station.scene)
            }
        }
        .aspectRatio(16.0 / 9.0, contentMode: .fit)
        .clipped()
        .environment(\.layoutDirection, .leftToRight)
    }
}

private struct MountDetail: View {
    let station: MountStation
    let plan: Bool
    let close: () -> Void
    @State private var zoom: CGFloat = 1
    @State private var offset = CGSize.zero
    @GestureState private var pinch: CGFloat = 1
    @GestureState private var drag = CGSize.zero

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Button("סגירה", action: close).accessibilityIdentifier("mount-close")
                Spacer()
                Text("הדמיית בית שני")
                Spacer()
                Button { resize(zoom - 1) } label: {
                    Image(systemName: "minus.magnifyingglass").frame(width: 44, height: 44)
                }.accessibilityLabel("הקטנה").disabled(zoom <= 1)
                Button { resize(zoom + 1) } label: {
                    Image(systemName: "plus.magnifyingglass").frame(width: 44, height: 44)
                }.accessibilityLabel("הגדלה").accessibilityIdentifier("mount-plus").disabled(zoom >= 5)
            }.font(.perek(.headline)).padding(.horizontal)
            GeometryReader { g in
                let scale = min(5, max(1, zoom * pinch))
                MountPicture(station: station, plan: plan, animate: false, magnification: scale)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .scaleEffect(scale)
                    .offset(pan(drag, in: g.size, at: scale))
                    .contentShape(Rectangle())
                    .onTapGesture(count: 2) { resize(zoom > 1 ? 1 : 2) }
                    .gesture(MagnifyGesture()
                        .updating($pinch) { value, amount, _ in amount = value.magnification }
                        .onEnded { resize(zoom * $0.magnification) })
                    .simultaneousGesture(DragGesture()
                        .updating($drag) { value, delta, _ in delta = value.translation }
                        .onEnded { offset = pan($0.translation, in: g.size, at: zoom) })
            }
            .environment(\.layoutDirection, .leftToRight)
            .clipped()
            Text(station.source).font(.perek(.subheadline)).padding(6)
        }
        .tint(.white).foregroundStyle(.white).background(Color.black.ignoresSafeArea())
        .accessibilityAction(.escape, close)
    }

    private func resize(_ amount: CGFloat) {
        zoom = min(5, max(1, amount))
        if zoom == 1 { offset = .zero }
    }

    private func pan(_ delta: CGSize, in size: CGSize, at scale: CGFloat) -> CGSize {
        let width = min(size.width, size.height * 16 / 9) * scale
        func bounded(_ previous: CGFloat, _ drag: CGFloat, excess: CGFloat) -> CGFloat {
            let limit = max(0, excess / 2)
            let start = min(limit, max(-limit, previous))
            return min(limit, max(-limit, start + drag))
        }
        return CGSize(width: bounded(offset.width, delta.width, excess: width - size.width),
                      height: bounded(offset.height, delta.height, excess: width * 9 / 16 - size.height))
    }
}
