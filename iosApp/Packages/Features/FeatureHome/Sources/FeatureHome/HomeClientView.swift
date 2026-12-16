import SwiftUI
import TaySwitfUILibrary
import CoreDomain
import CoreNavigation
import CoreUI
enum ActiveHomeAlert: Identifiable {
    case logout
    case deleteUser

    var id: Int {
        switch self {
        case .logout: return 1
        case .deleteUser: return 2
        }
    }
}

public struct HomeClientView: View {
    
    @ObservedObject private var viewModel: HomeViewModel = Resolver.shared.resolve(HomeViewModel.self)
    @ObservedObject var cartManager = CartManager.shared
    @State private var badgeInfo: (Int, Int) = (2, 0)
    @State var tabs : [UITayTabItem] = []
    @State private var activeAlert: ActiveHomeAlert? = nil
    @State private var isDrawerOpen = false
    @State private var showInfoView = false
    @EnvironmentObject var managerAPP: PizzaManagerAPP
    @Environment(\.pizzaRouter) private var router

    public init() {}

    var views: [AnyView] {[
        AnyView(PizzaView(viewModel: viewModel, onLogout: { activeAlert = .logout }, onOpenDrawer: { isDrawerOpen = true })),
        AnyView(ExtraView(viewModel: viewModel, onLogout: { activeAlert = .logout }, onOpenDrawer: { isDrawerOpen = true })),
        router.cartTab({ activeAlert = .logout }, { isDrawerOpen = true }),
        router.ordersTab(OrdersTabInput(
            orders: viewModel.orders,
            isLoggedIn: managerAPP.isLoggedIn,
            onRefresh: { viewModel.getGeneralOrderList(forceLoading: $0) },
            onLogin: { managerAPP.requestLogin() },
            onLogout: { activeAlert = .logout },
            onOpenDrawer: { isDrawerOpen = true }
        )),
        AnyView(EmptyView())
    ]}
    
    public var body: some View {
        BaseViewGeneral(viewModel: viewModel){
            ZStack {
                let isLargeScreen = UIScreen.main.bounds.width >= 414
                UITayNavigationBotton(selectedTab: $cartManager.selectedTab,
                                   tabs: tabs,
                                   tayView:views,
                                   uiBadge: $badgeInfo,
                                   uiTypeBadge: cartManager.cart.count > 0)
                .scaleEffect(isLargeScreen ? 1.15 : 1.0, anchor: .bottom)
                .onChange(of: cartManager.cart.count) { oldValue, newValue in
                    badgeInfo = (2, newValue)
                }
                .onAppear{
                    // Home se vuelve a crear al regresar del login: el carrito
                    // se conserva, así que el contador se recalcula aquí.
                    badgeInfo = (2, cartManager.cart.count)
                    viewModel.loadProductsFromLocal()
                    self.tabs = [
                        UITayTabItem(id : 0,iconName: "ic_pizza",title: "Pizza"),
                        UITayTabItem(id : 1,iconName: "ic_extra", title: "Extra"),
                        UITayTabItem(id : 2,iconName: "ic_cart", title: "Cart"),
                        UITayTabItem(id : 3,iconName: "ic_orden", title: "Orden")
                    ]
                }

                HomeDrawerView(
                    isOpen: $isDrawerOpen,
                    userName: cartManager.userName,
                    isLoggedIn: managerAPP.isLoggedIn,
                    onLogin: {
                        managerAPP.requestLogin()
                    },
                    onNavigateToInfo: {
                        showInfoView = true
                    },
                    onNavigateToDeleteUser: {
                        activeAlert = .deleteUser
                    },
                    onLogout: {
                        activeAlert = .logout
                    }
                )
            }
        }
        .alert(item: $activeAlert) { alertType in
            switch alertType {
            case .logout:
                return Alert(
                    title: Text("Cerrar Sesión"),
                    message: Text("¿Estás seguro de que deseas cerrar sesión?"),
                    primaryButton: .destructive(Text("Sí, salir"), action: {
                        viewModel.logout {
                            managerAPP.didLogout()
                        }
                    }),
                    secondaryButton: .cancel(Text("No"))
                )
            case .deleteUser:
                return Alert(
                    title: Text("¿Eliminar tu cuenta?"),
                    message: Text("Esta acción es permanente. Al eliminar tu cuenta se borrará todo tu historial de pedidos, direcciones y datos registrados."),
                    primaryButton: .destructive(Text("Sí, eliminar"), action: {
                        viewModel.deleteUser {
                            managerAPP.didLogout()
                        }
                    }),
                    secondaryButton: .cancel(Text("Cancelar"))
                )
            }
        }
        .uiTayNavigate(to: { router.info() }, when: $showInfoView)
    }
        
   
}
