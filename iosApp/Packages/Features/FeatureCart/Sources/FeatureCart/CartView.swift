import SwiftUI
import Shared
import TaySwitfUILibrary
import CoreDomain
import CoreNavigation
import CoreUI

public struct CartView: View {
    @ObservedObject var cartManager: CartManager = .shared
    var onLogout: () -> Void
    var onOpenDrawer: () -> Void = {}
    @Environment(\.pizzaRouter) private var router
    @EnvironmentObject private var managerAPP: PizzaManagerAPP

    public init(onLogout: @escaping () -> Void, onOpenDrawer: @escaping () -> Void = {}) {
        self.onLogout = onLogout
        self.onOpenDrawer = onOpenDrawer
    }
    @State private var showAddressSelection = false
    @State private var showOrderSummary = false
    @State var destiny: ActionNav?
    
    var calculatedDistanceKm: Double? {
        guard let selectedBranch = cartManager.branches.first(where: { $0.identifier == cartManager.branchId }),
              let branchLat = Double(selectedBranch.latitude),
              let branchLng = Double(selectedBranch.longitude),
              let deliveryLat = Double(cartManager.latitude),
              let deliveryLng = Double(cartManager.longitude) else {
            return nil
        }
        return LocationUtils.shared.calculateDistanceInKm(
            lat1: branchLat, lon1: branchLng,
            lat2: deliveryLat, lon2: deliveryLng
        )
    }

    var coverageLimitKm: Double {
        if let firstDeliveryProduct = cartManager.deliveryProducts.first,
           let limit = Double(firstDeliveryProduct.coverageLimitKm) {
            return limit
        }
        return 5.0
    }

    var isDistanceValid: Bool {
        if cartManager.receptionMode == "DELIVERY" {
            if let dist = calculatedDistanceKm {
                return dist <= coverageLimitKm
            }
            return true
        }
        return true
    }

    var isButtonEnabled: Bool {
        let selectedBranch = cartManager.branches.first(where: { $0.identifier == cartManager.branchId }) ?? cartManager.branches.first
        let isOpen = isBranchOpen(opensAt: selectedBranch?.opensAt, closesAt: selectedBranch?.closesAt)
        if cartManager.receptionMode == "RECOJO" {
            return !cartManager.cart.isEmpty && isOpen
        } else {
            return !cartManager.cart.isEmpty && 
                   !cartManager.deliveryAddress.isEmpty && 
                   cartManager.deliveryAddress != "Selecciona dirección en el mapa" &&
                   isDistanceValid &&
                   isOpen
        }
    }
    
    public var body: some View {
        ZStack {
            VStack(spacing: 0) {
                UiToolBarHome(typeFlow: true, onClick: onLogout, onOpenDrawer: onOpenDrawer)
                
                if cartManager.cart.isEmpty {
                    Spacer()
                    VStack(spacing: 16) {
                        Image(systemName: "cart.badge.minus")
                            .font(.system(size: 64))
                            .foregroundColor(.gray)
                        Text("Tu carrito está vacío")
                            .font(Font.uiMontB8)
                            .foregroundColor(.gray)
                    }
                    Spacer()
                } else {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 16) {
                            HStack {
                                Text("Selecciona modo de recojo")
                                    .font(PizzaFonts.bold16)
                                Spacer()
                                let selectedBranch = cartManager.branches.first(where: { $0.identifier == cartManager.branchId }) ?? cartManager.branches.first
                                let isOpen = isBranchOpen(opensAt: selectedBranch?.opensAt, closesAt: selectedBranch?.closesAt)
                                Text(isOpen ? "● Abierto" : "● Cerrado")
                                    .font(PizzaFonts.bold12)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 4)
                                    .background(isOpen ? PizzaColors.green600.opacity(0.1) : PizzaColors.red600.opacity(0.1))
                                    .foregroundColor(isOpen ? PizzaColors.green600 : PizzaColors.red600)
                                    .cornerRadius(8)
                            }
                            
                            HStack(spacing: 12) {
                                ModeButton(label: "DOMICILIO", isSelected: cartManager.receptionMode == "DELIVERY") {
                                    cartManager.receptionMode = "DELIVERY"
                                }
                                ModeButton(label: "LOCAL", isSelected: cartManager.receptionMode == "RECOJO") {
                                    cartManager.receptionMode = "RECOJO"
                                }
                            }
                            
                            if cartManager.branches.count >= 2 {
                                Text("Elije sucursal")
                                    .font(PizzaFonts.bold16)
                                BranchSelectorView(cartManager: cartManager)
                            }
                           
                            if cartManager.receptionMode == "DELIVERY" {
                                Text("Cambiar dirección de entrega")
                                    .font(PizzaFonts.bold14)
                                Button(action: {
                                    destiny = .uiNextAlter
                                    //showAddressSelection = true
                                }) {
                                    HStack {
                                        Text(cartManager.deliveryAddress.isEmpty ? "Selecciona dirección en el mapa" : cartManager.deliveryAddress)
                                            .font(PizzaFonts.medium12)
                                            .foregroundColor(cartManager.deliveryAddress.isEmpty ? .gray : .black)
                                            .lineLimit(1)
                                        Spacer()
                                        Image(systemName: "location.fill")
                                            .foregroundColor(.black)
                                    }
                                    .padding()
                                    .background(Color.white)
                                    .cornerRadius(12)
                                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(Color.black, lineWidth: 1))
                                }
                                .buttonStyle(PlainButtonStyle())

                                if !isDistanceValid {
                                    Text("⚠️ Aún no contamos con delivery para tu ubicación. Elige una ubicación más cercana.")
                                        .font(PizzaFonts.medium12)
                                        .foregroundColor(Color.uiTayRed600)
                                }
                            }
                            
                            ForEach(cartManager.cart) { item in
                                CartItemCard(item: item) {
                                    cartManager.cart.removeAll(where: { $0.id == item.id })
                                }
                            }
                            
                            Spacer().frame(height: 100)
                        }
                        .padding(.horizontal, 24)
                        .padding(.vertical, 16)
                    }
                }
            }
             
            if !cartManager.cart.isEmpty {
                VStack {
                    Image(systemName: "arrow.right")
                        .font(.system(size: 24, weight: .bold))
                        .foregroundColor(.white)
                        .frame(width: 60, height: 60)
                        .background(isButtonEnabled ? PizzaColors.green600 : Color.gray.opacity(0.5))
                        .cornerRadius(16)
                        .shadow(radius: 8)
                }
                .disabled(!isButtonEnabled)
                .padding(16)
                .padding(.bottom, 40)
                .onTapGesture {
                    // Modo invitado: para pagar hace falta cuenta. El carrito se
                    // conserva y, tras iniciar sesión, se vuelve a este tab.
                    if !managerAPP.isLoggedIn {
                        managerAPP.requestLogin()
                    } else if isButtonEnabled {
                        cartManager.fetchServerDeliveryPrice {
                            destiny = .uiNext
                        }
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
            }
        }
        .background(Color.uiTayGrey50.ignoresSafeArea())
        .navigationBarHidden(true)
        .onAppear {
            cartManager.loadUserAddress()
        }.uiTayNavigate(to: {
            router.addressSelection(
                cartManager.latitude,
                cartManager.longitude,
                cartManager.deliveryAddress
            ) { address, lat, lng in
                cartManager.updateDeliveryAddress(address: address, lat: lat, lng: lng)
            }
        }, when: $destiny.cmToBool(.uiNextAlter))
        .uiTayNavigate(to: {
            OrderSummaryView(onConfirm: {
                DispatchQueue.main.async {
                    cartManager.selectedTab = 3
                }
            })
        }, when: $destiny.cmToBool(.uiNext))
    }
}

struct BranchSelectorView: View {
    @ObservedObject var cartManager: CartManager
    
    var body: some View {
        let branches: [BranchModel] = Array(cartManager.branches)
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                ForEach(branches, id: \.identifier) { (branch: BranchModel) in
                    let isSelected = cartManager.branchId == branch.identifier
                    Button(action: { cartManager.branchId = branch.identifier }) {
                        Text(branch.nameBranch)
                            .font(Font.uiMontB10)
                            .padding(.horizontal, 12)
                            .frame(minWidth: 100)
                            .frame(height: 32)
                            .background(isSelected ? PizzaColors.green600 : Color.white)
                            .foregroundColor(isSelected ? .white : PizzaColors.green600)
                            .cornerRadius(10)
                            .overlay(
                                RoundedRectangle(cornerRadius: 10)
                                    .stroke(isSelected ? Color.clear : PizzaColors.green600, lineWidth: 1)
                            )
                    }
                }
            }
            .padding(.vertical, 4)
        }
    }
}

struct ModeButton: View {
    let label: String
    let isSelected: Bool
    let action: () -> Void
    
    var body: some View {
        Text(label)
            .font(PizzaFonts.bold12)
            .frame(maxWidth: .infinity)
            .frame(height: 32)
            .background(isSelected ? Color.uiTayRed600 : Color.white)
            .foregroundColor(isSelected ? .white : Color.uiTayRed600)
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(Color.uiTayRed600, lineWidth: 1)
            )
            .contentShape(Rectangle())
            .onTapGesture {
                action()
            }
    }
}

struct CartItemCard: View {
    let item: OrderItemSwift
    let onRemove: () -> Void
    
    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(alignment: .center) {
                HStack(alignment: .center, spacing: 12) {
                    Text("\(item.quantity)x")
                        .font(Font.uiMontB12)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(Color.uiTayRed600)
                        .foregroundColor(.white)
                        .cornerRadius(8)
                    
                    Text(item.product.nameProduct.uppercased())
                        .font(Font.uiMontB14)
                        .foregroundColor(.black)
                }
                
                Spacer()
                
                Button(action: onRemove) {
                    Image(systemName: "trash")
                        .font(.system(size: 18))
                        .foregroundColor(Color.uiTayRed600)
                }
                .buttonStyle(PlainButtonStyle())
            }
      
            if item.product.type == "1" || !item.note.isEmpty {
                VStack(alignment: .leading, spacing: 2) {
                    if item.product.type == "1" {
                        let hasCheese = item.typeDough != "CRUJIENTE" && item.cheeseFilledCrust
                        HStack(spacing: 0) {
                            Text("Masa: \(item.typeDough)")
                            if hasCheese {
                                Text(", Con Orilla de Queso")
                                    .foregroundColor(Color.uiTayGreen600)
                            }
                        }
                        .font(Font.uiMontM12)
                        .foregroundColor(.gray)
                    }
                    
                    if !item.note.isEmpty {
                        Text("Nota: \(item.note)")
                            .font(Font.uiMontM12)
                            .foregroundColor(.gray)
                            .italic()
                    }
                }
            }
      
            HStack {
                Spacer()
                Text("Total ")
                    .font(Font.uiMontM12)
                    .foregroundColor(.gray)
                
                let hasCheese = item.typeDough != "CRUJIENTE" && item.cheeseFilledCrust
                let unitPrice = (Double(item.product.price) ?? 0.0) + (hasCheese ? (Double(item.product.priceChosse) ?? 0.0) : 0.0)
                Text("$\(String(format: "%.2f", unitPrice * Double(item.quantity)))")
                    .font(Font.uiMontB16)
                    .foregroundColor(Color.uiTayRed600)
            }
        }.padding(14)
        .uiTayBgShadowDark()
    }
}

private func isBranchOpen(opensAt: String?, closesAt: String?) -> Bool {
    let openStr = (opensAt?.isEmpty == false) ? opensAt! : "11:00"
    let closeStr = (closesAt?.isEmpty == false) ? closesAt! : "19:00"
    
    let now = Date()
    let calendar = Calendar.current
    let components = calendar.dateComponents([.hour, .minute], from: now)
    
    guard let currentHour = components.hour, let currentMinute = components.minute else { return true }
    let currentTimeMinutes = currentHour * 60 + currentMinute
    
    let openParts = openStr.split(separator: ":")
    let closeParts = closeStr.split(separator: ":")
    
    guard openParts.count == 2, closeParts.count == 2,
          let openH = Int(openParts[0]), let openM = Int(openParts[1]),
          let closeH = Int(closeParts[0]), let closeM = Int(closeParts[1]) else {
        return true
    }
    
    let openMinutes = openH * 60 + openM
    let closeMinutes = closeH * 60 + closeM
    
    return currentTimeMinutes >= openMinutes && currentTimeMinutes <= closeMinutes
}
