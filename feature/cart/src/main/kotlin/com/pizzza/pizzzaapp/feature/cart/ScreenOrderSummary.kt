package com.pizzza.pizzzaapp.feature.cart

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzza.pizzzaapp.core.ui.singleton.LocalAppDataOrder
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import androidx.compose.ui.platform.testTag
import com.pizzza.pizzzaapp.core.ui.model.calculateDeliveryPrice
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valu.uitaycompose.button.UiTayButton
import com.pizzza.pizzzaapp.core.navigation.ScreenInitNav
import com.valu.uitaycompose.model.UiTayButtonModel
import com.valu.uitaycompose.utils.tay_green_600
import com.valu.uitaycompose.utils.tay_red_600
import com.valu.uitaycompose.utils.textB12
import com.valu.uitaycompose.utils.textB14
import com.valu.uitaycompose.utils.textB16
import com.valu.uitaycompose.utils.textB18
import com.valu.uitaycompose.utils.textB20
import com.valu.uitaycompose.utils.textM12
import com.valu.uitaycompose.utils.textM14
import org.koin.compose.viewmodel.koinViewModel

/** Etiquetas para encontrar elementos de la pantalla en los tests de UI. */
object OrderSummaryTestTags {
    const val BACK = "summary_back"
    fun item(itemId: String) = "summary_item_$itemId"
    const val TOTAL = "summary_total"
    const val PAY_BUTTON = "summary_pay"
}

/** Conecta [OrderSummaryContent] con [CartViewModel]. Es la que usa la navegación. */
@Composable
fun ScreenOrderSummary(
    cartViewModel: CartViewModel = koinViewModel(),
    onConfirm: () -> Unit,
    onPaymentRedirect: (String) -> Unit,
    onNavigateTo: (ScreenInitNav) -> Unit = {},
    onBack: () -> Unit,
) {
    val uiState by LocalAppDataOrder.current.state.collectAsStateWithLifecycle()
    OrderSummaryContent(
        uiState = uiState,
        onPay = {
            cartViewModel.startPayment { url ->
                onPaymentRedirect(url)
            }
        },
        onBack = onBack,
    )
}

/** Solo dibuja: recibe el estado y avisa de las acciones. Se prueba sin Koin. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderSummaryContent(
    uiState: OrderUiState,
    onPay: () -> Unit,
    onBack: () -> Unit,
) {
    val cartProductsTotal = uiState.cart.sumOf {
        val basePrice = it.product.price.toDoubleOrNull() ?: 0.0
        val crustPrice = if (it.cheeseFilledCrust) it.product.priceChosse.toDoubleOrNull() ?: 0.0 else 0.0
        (basePrice + crustPrice) * it.quantity
    }
    
    val deliveryPrice = uiState.calculateDeliveryPrice()
    val cartTotal = cartProductsTotal + deliveryPrice

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resumen de Pedido", style = textB20, color = tay_red_600) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag(OrderSummaryTestTags.BACK)) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = tay_red_600)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                )
            )
        },
        containerColor = Color(0xFFF0F2F5)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Detalles de tu Orden",
                            style = textB18,
                            color = Color.Black,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        uiState.cart.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .testTag(OrderSummaryTestTags.item(item.id))
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.quantity}x ${item.product.nameProduct.uppercase()}",
                                        style = textB14,
                                        color = Color.Black
                                    )
                                    if (item.product.type == "1") {
                                        Text(
                                            text = "Masa: ${item.typeDough}${if (item.cheeseFilledCrust) " + Orilla Queso" else ""}",
                                            style = textM12,
                                            color = Color.Gray
                                        )
                                    }
                                    if (item.note.isNotBlank()) {
                                        Text(
                                            text = "Nota: ${item.note}",
                                            style = textM12,
                                            color = Color.Gray,
                                            fontStyle = FontStyle.Italic
                                        )
                                    }
                                }
                                val itemPrice = (item.product.price.toDoubleOrNull() ?: 0.0) +
                                        (if (item.cheeseFilledCrust) item.product.priceChosse.toDoubleOrNull() ?: 0.0 else 0.0)
                                Text(
                                    text = "$${String.format(java.util.Locale.US, "%.2f", itemPrice * item.quantity)}",
                                    style = textB14,
                                    color = Color.Black
                                )
                            }
                            HorizontalDivider(color = Color(0xFFF0F2F5), thickness = 1.dp)
                        }

                        if (uiState.receptionMode == "DELIVERY") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Envío:",
                                    style = textM14,
                                    color = tay_green_600
                                )
                                Text(
                                    text = "$${deliveryPrice.toLong()}",
                                    style = textB14,
                                    color = tay_green_600
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Surface(
                            color = Color(0xFFF0F2F5),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (uiState.receptionMode == "RECOJO") "RECOJO EN LOCAL" else "ENTREGA A DOMICILIO",
                                    style = textB12,
                                    color = tay_red_600
                                )
                                if (uiState.receptionMode == "DELIVERY") {
                                    Text(
                                        text = uiState.deliveryAddress,
                                        style = textM12,
                                        color = Color.Gray,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Total a Pagar", style = textB16, color = Color.Black)
                            Text(
                                text = "$${String.format(java.util.Locale.US, "%.2f", cartTotal)}",
                                style = textB20,
                                color = tay_red_600,
                                modifier = Modifier.testTag(OrderSummaryTestTags.TOTAL)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(Modifier.testTag(OrderSummaryTestTags.PAY_BUTTON)) {
                UiTayButton(
                    uiTayText = "Pagar y Enviar Pedido",
                    uiTayClick = onPay,
                    uiTayBtnModifier = UiTayButtonModel(
                        uTBgColor = tay_red_600,
                        uTStrokeColor = tay_red_600,
                        uTBgSelectedColor = tay_red_600,
                        uTStrokeSelectedColor = tay_red_600,
                    )
                )
            }
        }
    }
}
