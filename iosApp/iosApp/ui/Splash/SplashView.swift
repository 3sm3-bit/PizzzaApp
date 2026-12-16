import SwiftUI
import Shared
import TaySwitfUILibrary
import CoreDomain
import CoreNavigation
import CoreUI

struct SplashView: View {

    @ObservedObject private var viewModel: AppViewModel = Resolver.shared.resolve(AppViewModel.self)
    @State private var loadingText = "Cargando menú delicioso..."
    @State private var errorMessage: String? = nil
    
    @EnvironmentObject var managerAPP: PizzaManagerAPP

    var body: some View {
        
        BaseViewGeneral(viewModel: viewModel,onDetectedError: {value in
            if value == UiTayActionErrorFlow.finalizeView {
                exit(0)
            }}){
            VStack(spacing: 24) {
                Image("ic_logo_m_pizzzeria")
                    .resizable()
                    .frame(width: 200, height: 150)
                Text("PIZZZERIA")
                    .font(.system(size: 42, weight: .bold))
                    .foregroundColor(.uiTayRed600)
                ProgressView()
                        .progressViewStyle(CircularProgressViewStyle(tint: .uiTayRed600))
                        .scaleEffect(1.5)
                    
                Text(loadingText)
                    .font(.aller(14))
                        .foregroundColor(.uiTayGrey600)
            }.frame(maxWidth: .infinity, maxHeight: .infinity)
            .ignoresSafeArea(.all)
            .background(Color.white)
            .onAppear(){
                viewModel.loadValidate()
            }
           }.onChange(of: viewModel.successLogin) { oldValue, newValue in
               // Sin sesión también se entra al menú (modo invitado).
               if let isSuccess = newValue {
                   managerAPP.isLoggedIn = isSuccess
                   managerAPP.currentScreen = .home
               }
           }
    }
        
}
