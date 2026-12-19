import SwiftUI
import UIKit
import RetiShared

struct ContentView: View {
    @State private var isDarkTheme: Bool = false
    private let maiaBridge = IosCoreMLMaiaBridge()

    var body: some View {
        RetiComposeView(
            appVersion: Self.bundleVersion,
            maiaBridge: maiaBridge,
            isDarkTheme: $isDarkTheme
        )
        .ignoresSafeArea(.all)
        .preferredColorScheme(isDarkTheme ? .dark : .light)
    }

    private static var bundleVersion: String {
        (Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String) ?? "1.2.1"
    }
}

private struct RetiComposeView: UIViewControllerRepresentable {
    let appVersion: String
    let maiaBridge: IosMaiaBridge
    @Binding var isDarkTheme: Bool

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(
            appVersion: appVersion,
            maiaBridge: maiaBridge,
            onDarkThemeChanged: { dark in
                let nextDark = dark.boolValue
                DispatchQueue.main.async {
                    if isDarkTheme != nextDark {
                        isDarkTheme = nextDark
                    }
                }
            }
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        // State is owned by RetiGameController inside Compose.
    }
}
