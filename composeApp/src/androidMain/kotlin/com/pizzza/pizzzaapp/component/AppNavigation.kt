package com.pizzza.pizzzaapp.component

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.pizzza.pizzzaapp.core.navigation.ScreenInitNav
import com.pizzza.pizzzaapp.core.navigation.navigateSafe
import com.pizzza.pizzzaapp.feature.auth.AuthViewModel
import com.pizzza.pizzzaapp.feature.auth.login.LoginScreen
import com.pizzza.pizzzaapp.feature.auth.register.RegisterScreen
import com.pizzza.pizzzaapp.feature.cart.AddressScreen
import com.pizzza.pizzzaapp.feature.cart.CartViewModel
import com.pizzza.pizzzaapp.feature.cart.ScreenOrderSummary
import com.pizzza.pizzzaapp.feature.cart.ScreenPaymentWebView
import com.pizzza.pizzzaapp.feature.home.ScreenClientHome
import com.pizzza.pizzzaapp.feature.monitoring.ScreenMonitor
import com.pizzza.pizzzaapp.feature.orders.ScreenDetailOrder
import com.pizzza.pizzzaapp.feature.orders.ScreenOrderHistory
import com.pizzza.pizzzaapp.feature.info.ScreenInfoMain
import com.pizzza.pizzzaapp.feature.info.ScreenInfoDetail
import com.pizzza.pizzzaapp.feature.info.ScreenInfoWebView
import com.pizzza.pizzzaapp.ui.splash.SplashScreen
import org.koin.compose.viewmodel.koinViewModel

/**
 * Grafo de navegación de la app.
 * @param navController por defecto el de la app; los tests instrumentales
 *   pasan un `TestNavHostController` para comprobar a qué pantalla se navega.
 */
@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
) {
    val onBack: () -> Unit = { navController.popBackStack() }

    NavHost(
        navController = navController,
        startDestination = ScreenInitNav.Splash,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None }
    ) {
        composable<ScreenInitNav.Splash> {
            SplashScreen(
                onNavigateTo = { idNav ->
                        navController.navigateSafe(idNav) {
                            popUpTo<ScreenInitNav.Splash> { inclusive = true }
                        }

                }
            )
        }

        composable<ScreenInitNav.Login> {
            LoginScreen(
                onNavigateTo = { idNav ->
                    navController.navigateSafe(idNav) {
                        if (idNav == ScreenInitNav.ClientHome){
                            popUpTo(ScreenInitNav.Login) { inclusive = true }
                        }
                    }
                }

            )
        }

        composable<ScreenInitNav.Register> {
            RegisterScreen(
                onNavigateTo = { idNav ->
                    navController.navigateSafe(idNav)
                }
            )
        }

        composable<ScreenInitNav.AddressSelection> { backStackEntry ->
            val route: ScreenInitNav.AddressSelection = backStackEntry.toRoute()
            
            if (route.fromRegister) {
                val registerEntry = remember(backStackEntry) {
                    navController.getBackStackEntry<ScreenInitNav.Register>()
                }
                val authViewModel: AuthViewModel = koinViewModel(viewModelStoreOwner = registerEntry)
                val authState by authViewModel.authUiState.collectAsStateWithLifecycle()
                
                AddressScreen(
                    initialLat = authState.latitude,
                    initialLng = authState.longitude,
                    initialAddress = authState.address,
                    onConfirm = { address, lat, lng ->
                        authViewModel.updateAddress(address, lat, lng)
                    },
                    onBack = onBack
                )
            } else {
                val homeEntry = remember(backStackEntry) {
                    navController.getBackStackEntry<ScreenInitNav.ClientHome>()
                }
                val cartViewModel: CartViewModel = koinViewModel(viewModelStoreOwner = homeEntry)
                val uiState by cartViewModel.cartUiState.collectAsStateWithLifecycle()

                AddressScreen(
                    initialLat = uiState.latitude,
                    initialLng = uiState.longitude,
                    initialAddress = uiState.deliveryAddress,
                    onConfirm = { address, lat, lng ->
                        cartViewModel.updateDeliveryAddress(address, lat, lng)
                    },
                    onBack = onBack
                )
            }
        }

        composable<ScreenInitNav.ClientHome> {
            ScreenClientHome(
                onNavigateTo = {  idNav ->
                    navController.navigateSafe(idNav) {
                        if (idNav == ScreenInitNav.Login){
                            popUpTo<ScreenInitNav.ClientHome> { inclusive = true }
                        }
                    }
                }
            )
        }

        composable<ScreenInitNav.OrderDetail> {
            ScreenDetailOrder(onBack = onBack)
        }

        composable<ScreenInitNav.OrderHistory> {
            ScreenOrderHistory(
                onNavigateToMonitor = { navController.navigateSafe(ScreenInitNav.Monitor) },
                onBack = onBack
            )
        }

        composable<ScreenInitNav.Monitor> {
            ScreenMonitor(onBack = onBack)
        }

        composable<ScreenInitNav.OrderSummary> {
            ScreenOrderSummary(
                onConfirm = {
                    navController.navigateSafe(ScreenInitNav.ClientHome) {
                        popUpTo(ScreenInitNav.ClientHome) { inclusive = true }
                    }
                },
                onPaymentRedirect = { url ->
                    navController.navigateSafe(ScreenInitNav.PaymentWebView(url))
                },
                onNavigateTo = { nav ->
                    navController.navigateSafe(nav)
                },
                onBack = onBack
            )
        }

        composable<ScreenInitNav.PaymentWebView> { backStackEntry ->
            val route: ScreenInitNav.PaymentWebView = backStackEntry.toRoute()
            val cartViewModel: CartViewModel = koinViewModel()
            
            ScreenPaymentWebView(
                url = route.url,
                onSuccess = {
                    cartViewModel.confirmOrder(statePay = "PAGADO") {
                        navController.navigateSafe(ScreenInitNav.ClientHome) {
                            popUpTo(ScreenInitNav.ClientHome) { inclusive = true }
                        }
                    }
                },
                onCancelOrder = {
                    cartViewModel.cancelPendingOrder {
                        navController.navigateSafe(ScreenInitNav.ClientHome) {
                            popUpTo(ScreenInitNav.ClientHome) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable<ScreenInitNav.InformationView> {
            ScreenInfoMain(
                onNavigateTo = { idNav ->
                    navController.navigateSafe(idNav)
                },
                onBack = onBack
            )
        }

        composable<ScreenInitNav.InformationDetail> { backStackEntry ->
            val route: ScreenInitNav.InformationDetail = backStackEntry.toRoute()
            ScreenInfoDetail(
                title = route.title,
                content = route.content,
                onBack = onBack
            )
        }

        composable<ScreenInitNav.InformationWebView> { backStackEntry ->
            val route: ScreenInitNav.InformationWebView = backStackEntry.toRoute()
            ScreenInfoWebView(
                title = route.title,
                url = route.url,
                onBack = onBack
            )
        }
    }
}
