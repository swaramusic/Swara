import SwiftUI
import SwaraShared

@main
struct SwaraApp: App {
    @StateObject private var audioEngine = SwaraAudioEngine()

    var body: some Scene {
        WindowGroup {
            SwaraRootView()
                .environmentObject(audioEngine)
                .preferredColorScheme(.dark)
        }
    }
}
