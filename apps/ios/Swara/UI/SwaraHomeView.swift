import SwiftUI
import SwaraShared

struct SwaraRootView: View {
    @EnvironmentObject private var audioEngine: SwaraAudioEngine
    @State private var query: String = ""

    var body: some View {
        TabView {
            NavigationStack {
                VStack(alignment: .leading, spacing: 16) {
                    Text(SwaraSharedInfo.shared.APP_NAME)
                        .font(.largeTitle.bold())
                    Text("Swara iOS • Core v\(SwaraSharedInfo.shared.VERSION)")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                    Spacer()
                }
                .padding()
                .navigationTitle("Home")
            }
            .tabItem { Label("Home", systemImage: "house.fill") }

            NavigationStack {
                VStack(spacing: 12) {
                    TextField("Search songs, artists...", text: $query)
                        .textFieldStyle(.roundedBorder)
                        .padding()
                    Spacer()
                }
                .navigationTitle("Search")
            }
            .tabItem { Label("Search", systemImage: "magnifyingglass") }

            NavigationStack {
                List {
                    Text("Liked Songs")
                    Text("Downloads")
                    Text("Playlists")
                }
                .navigationTitle("Library")
            }
            .tabItem { Label("Library", systemImage: "books.vertical.fill") }
        }
        .safeAreaInset(edge: .bottom) {
            if let track = audioEngine.currentTrack {
                HStack(spacing: 12) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(track.title).font(.subheadline.weight(.semibold)).lineLimit(1)
                        Text(track.artist).font(.caption).foregroundStyle(.secondary).lineLimit(1)
                    }
                    Spacer()
                    Button(action: { audioEngine.togglePlayPause() }) {
                        Image(systemName: audioEngine.isPlaying ? "pause.fill" : "play.fill")
                            .font(.title3)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 10)
                .background(.ultraThinMaterial)
            }
        }
    }
}
