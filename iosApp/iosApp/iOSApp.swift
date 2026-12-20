import SwiftUI
import AppTrackingTransparency

import TaySwitfUILibrary
import CoreNavigation

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate
    @StateObject var managerApp = PizzaManagerAPP()

    init(){
         IniTaySwitUI.initCMDefault(name: "CMDeviceHelper.cmSmallDevice")
         registerDependencies()
       }

    var body: some Scene {
        WindowGroup {
            UiTayPrivacyGuard{
                AppContentView().environmentObject(managerApp).preferredColorScheme(.light)
            }
            // Se pide al aparecer la vista (primer arranque) y cada vez que la app vuelve
            // a estar activa (por si la primera vez iOS no pudo mostrar el diálogo).
            .task { await TrackingPermission.requestIfNeeded() }
            .onReceive(NotificationCenter.default.publisher(for: UIApplication.didBecomeActiveNotification)) { _ in
                Task { await TrackingPermission.requestIfNeeded() }
            }
        }
    }
}

/// App Tracking Transparency: iOS solo muestra el diálogo si la app está activa
/// (en primer plano y sin otra alerta del sistema encima). Si se pide antes, iOS lo
/// ignora sin error, por eso se espera a que la app esté activa y se reintenta.
@MainActor
enum TrackingPermission {
    private static var isRequesting = false

    static func requestIfNeeded() async {
        guard !isRequesting, ATTrackingManager.trackingAuthorizationStatus == .notDetermined else { return }
        isRequesting = true
        defer { isRequesting = false }

        // Esperar (máx. ~5 s) a que la app esté realmente activa.
        for _ in 0..<10 where UIApplication.shared.applicationState != .active {
            try? await Task.sleep(for: .milliseconds(500))
        }
        // Margen para que termine la animación de arranque.
        try? await Task.sleep(for: .seconds(1))

        guard UIApplication.shared.applicationState == .active,
              ATTrackingManager.trackingAuthorizationStatus == .notDetermined else { return }
        _ = await ATTrackingManager.requestTrackingAuthorization()
    }
}
