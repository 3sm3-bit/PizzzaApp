import Foundation
import Shared
import Combine
import CoreDomain
import CoreUI

@MainActor
class AppViewModel: BaseViewModel {
    
    private let dataUseCase = KoinHelper.shared.getDataUseCase()
    @Published var successLogin : Bool? = nil
    
    
    func loadValidate(){
        DispatchQueue.main.asyncAfter(deadline: .now() + 2) {
            if UtilsSecurity.getJailbrokenStatus() {
                self.setErrorUI(code: "0",title : "Ocurrio un error"
                                ,message: "Se detecto una vulnerabilidad, intentelo mas tarde",
                                action: .finalizeView)
            }else{
                self.loadValidData()
            }
        }
    }
    
    func loadValidData(){
        Task{
            await self.execute(loading: false) {
                let response = try await self.dataUseCase.syncProducts()
                let branches = try await self.dataUseCase.getBranch()
                
                CartManager.shared.pizzaProducts = response.filter { $0.type == "1" }
                CartManager.shared.extraProducts = response.filter { $0.type == "2" || $0.type == "3" }
                CartManager.shared.promotionsProducts = response.filter { $0.type == "4" }
                CartManager.shared.deliveryProducts = response.filter { $0.type == "5" }
                CartManager.shared.branches = branches
                
                if let firstBranch = branches.first {
                    CartManager.shared.branchId = firstBranch.identifier
                } else {
                    CartManager.shared.branchId = "1"
                }

                let user = try await self.dataUseCase.checkSessionAndRefreshToken()
                if let safeUser = user {
                    let userRole = safeUser.rol.uppercased()
                    self.successLogin = (userRole == "CLIENTE" || userRole == "ADMIN")
                } else {
                    self.successLogin = false
                }
            }
        }
    }
    
}
