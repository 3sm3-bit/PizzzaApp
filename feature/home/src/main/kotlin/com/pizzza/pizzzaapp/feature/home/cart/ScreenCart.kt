package com.pizzza.pizzzaapp.feature.home.cart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pizzza.pizzzaapp.feature.cart.CartViewModel
import com.pizzza.pizzzaapp.feature.cart.CartItemCard
import com.pizzza.pizzzaapp.core.ui.singleton.LocalAppDataOrder
import com.pizzza.pizzzaapp.core.ui.model.OrderItem
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import com.pizzza.pizzzaapp.utils.LocationUtils
import com.valu.uitaycompose.utils.*
import org.koin.compose.viewmodel.koinViewModel

/** Etiquetas para encontrar elementos de la pantalla en los tests de UI. */
object CartTestTags {
    const val EMPTY = "cart_empty"
    const val OPEN_BADGE = "cart_open_badge"
    fun mode(mode: String) = "cart_mode_${mode.lowercase()}"
    fun branch(branchId: String) = "cart_branch_$branchId"
    const val ADDRESS = "cart_address"
    const val DISTANCE_WARNING = "cart_distance_warning"
    fun item(itemId: String) = "cart_item_$itemId"
    const val CONTINUE = "cart_continue"
}

/** Conecta [CartContent] con [CartViewModel]. Es la que usa la navegación. */
@Composable
fun ScreenCart(
    onNavigateToAddressSelection: () -> Unit,
    onNavigateToSummary: () -> Unit,
) {
    val cartViewModel: CartViewModel = koinViewModel()
    val uiState by LocalAppDataOrder.current.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        cartViewModel.loadUserAddress()
    }

    CartContent(
        uiState = uiState,
        onReceptionModeChange = { mode ->
            cartViewModel.setReceptionMode(
                mode = mode,
                defaultDeliveryProduct = uiState.deliveryProducts.firstOrNull()
            )
        },
        onSelectBranch = cartViewModel::selectBranch,
        onRemoveItem = cartViewModel::removeCartItem,
        onAddressClick = onNavigateToAddressSelection,
        onContinue = {
            cartViewModel.fetchAndCalculateDeliveryPrice {
                onNavigateToSummary()
            }
        },
    )
}

/** Solo dibuja: recibe el estado y avisa de las acciones. Se prueba sin Koin. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartContent(
    uiState: OrderUiState,
    onReceptionModeChange: (String) -> Unit,
    onSelectBranch: (String) -> Unit,
    onRemoveItem: (OrderItem) -> Unit,
    onAddressClick: () -> Unit,
    onContinue: () -> Unit,
) {
    val selectedBranch = uiState.branches.find { it.identifier == uiState.branchId }
    val branchLat = selectedBranch?.latitude?.toDoubleOrNull()
    val branchLng = selectedBranch?.longitude?.toDoubleOrNull()
    val deliveryLat = uiState.latitude.toDoubleOrNull()
    val deliveryLng = uiState.longitude.toDoubleOrNull()

    val calculatedDistanceKm = if (branchLat != null && branchLng != null && deliveryLat != null && deliveryLng != null) {
        LocationUtils.calculateDistanceInKm(branchLat, branchLng, deliveryLat, deliveryLng)
    } else null

    val selectedDeliveryProduct = uiState.deliveryProducts.firstOrNull()
    val coverageLimitKm = selectedDeliveryProduct?.coverageLimitKm?.toDoubleOrNull() ?: 5.0

    val isDistanceValid = if (uiState.receptionMode == "DELIVERY") {
        calculatedDistanceKm == null || calculatedDistanceKm <= coverageLimitKm
    } else {
        true
    }

    val isOpen = isBranchOpen(selectedBranch?.opensAt, selectedBranch?.closesAt)

    val isButtonEnabled = if (uiState.receptionMode == "RECOJO") {
        uiState.cart.isNotEmpty() && isOpen
    } else {
        (uiState.cart.isNotEmpty()) &&
                (uiState.deliveryAddress.isNotBlank()) &&
                (uiState.deliveryAddress != "Selecciona dirección en el mapa") &&
                isDistanceValid &&
                isOpen
    }

    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (uiState.cart.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().testTag(CartTestTags.EMPTY), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color.Gray
                        )
                        Text(
                            text = "Tu carrito está vacío",
                            style = textB16,
                            color = Color.Gray
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Selecciona modo de recojo", style = textB16, color = Color.Black)

                                val isOpen = remember(selectedBranch?.identifier) {
                                    isBranchOpen(selectedBranch?.opensAt, selectedBranch?.closesAt)
                                }
                                Surface(
                                    modifier = Modifier.testTag(CartTestTags.OPEN_BADGE),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isOpen) tay_green_600.copy(alpha = 0.1f) else tay_red_600.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        text = if (isOpen) "● Abierto" else "● Cerrado",
                                        style = textB12,
                                        color = if (isOpen) tay_green_600 else tay_red_600,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val modes = listOf("DELIVERY" to "DOMICILIO", "RECOJO" to "LOCAL")
                                modes.forEach { (value, label) ->
                                    val isSelected = uiState.receptionMode == value
                                    Surface(
                                        onClick = { onReceptionModeChange(value) },
                                        modifier = Modifier.weight(1f).height(32.dp).testTag(CartTestTags.mode(value)),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) tay_red_600 else Color.White,
                                        border = if (!isSelected) BorderStroke(1.dp, tay_red_600) else null
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = label, style = textB12, color = if (isSelected) Color.White else tay_red_600)
                                        }
                                    }
                                }
                            }

                            if (uiState.receptionMode == "DELIVERY") {
                                Spacer(Modifier.height(16.dp))
                                Text("Cambiar dirección de entrega", style = textS16, color = Color.Black)
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    onClick = onAddressClick,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag(CartTestTags.ADDRESS),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color.Black),
                                    color = Color.White
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = uiState.deliveryAddress.ifBlank { "Selecciona dirección en el mapa" },
                                            style = textM12,
                                            color = if (uiState.deliveryAddress.isBlank()) Color.Gray else Color.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = Color.Black
                                        )
                                    }
                                }
                            }
                            if (uiState.branches.size >= 2) {
                                Spacer(Modifier.height(16.dp))
                                Text("Elije sucursal", style = textB16, color = Color.Black)
                                Spacer(Modifier.height(8.dp))
                                
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(uiState.branches.size) { index ->
                                        val branch = uiState.branches[index]
                                        val isBranchSelected = uiState.branchId == branch.identifier
                                        Surface(
                                            onClick = { onSelectBranch(branch.identifier) },
                                            modifier = Modifier.widthIn(min = 100.dp).height(32.dp).testTag(CartTestTags.branch(branch.identifier)),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isBranchSelected) tay_green_600 else Color.White,
                                            border = if (!isBranchSelected) BorderStroke(1.dp, tay_green_600) else null
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                Text(
                                                    text = branch.nameBranch, 
                                                    style = textB10, 
                                                    color = if (isBranchSelected) Color.White else tay_green_600
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (uiState.receptionMode == "DELIVERY" && !isDistanceValid) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "⚠️ Aún no contamos con delivery para tu ubicación. Elige una ubicación más cercana.",
                                    style = textM12,
                                    color = tay_red_600,
                                    modifier = Modifier.fillMaxWidth().testTag(CartTestTags.DISTANCE_WARNING)
                                )
                            }
                        }
                    }

                    items(uiState.cart) { item ->
                        Box(Modifier.testTag(CartTestTags.item(item.id))) {
                            CartItemCard(
                                item = item,
                                onRemove = { onRemoveItem(item) },
                            )
                        }
                    }
                    
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }

        if (uiState.cart.isNotEmpty()) {


            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
            ) {
                Surface(
                    onClick = {
                        if (isButtonEnabled) onContinue()
                    },
                    color = if (isButtonEnabled) tay_green_600 else Color.LightGray,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .size(60.dp)
                        .shadow(8.dp, RoundedCornerShape(16.dp))
                        .testTag(CartTestTags.CONTINUE),
                    enabled = isButtonEnabled
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Continuar",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun isBranchOpen(opensAt: String?, closesAt: String?): Boolean {
    val openTime = if (!opensAt.isNullOrBlank()) opensAt else "11:00"
    val closeTime = if (!closesAt.isNullOrBlank()) closesAt else "19:00"
    try {
        val now = java.util.Calendar.getInstance()
        val currentMinutes = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)

        val openParts = openTime.split(":")
        val closeParts = closeTime.split(":")
        if (openParts.size == 2 && closeParts.size == 2) {
            val openMinutes = openParts[0].toInt() * 60 + openParts[1].toInt()
            val closeMinutes = closeParts[0].toInt() * 60 + closeParts[1].toInt()
            return currentMinutes in openMinutes..closeMinutes
        }
    } catch (_: Exception) {}
    return true
}
