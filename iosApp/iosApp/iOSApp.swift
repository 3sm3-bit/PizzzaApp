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
            // didBecomeActive sí se dispara al abrir la app (onChange de scenePhase no
            // se dispara con el valor inicial), y también al volver de background.
            .onReceive(NotificationCenter.default.publisher(for: UIApplication.didBecomeActiveNotification)) { _ in
                requestTrackingPermissionIfNeeded()
            }
        }
    }

    /// App Tracking Transparency: el sistema solo muestra el diálogo si la app está activa,
    /// por eso se pide al entrar en .active y con un pequeño retraso (no en didFinishLaunching).
    private func requestTrackingPermissionIfNeeded() {
        guard ATTrackingManager.trackingAuthorizationStatus == .notDetermined else { return }
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.0) {
            ATTrackingManager.requestTrackingAuthorization { _ in }
        }
    }
}
