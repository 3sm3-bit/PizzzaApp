package com.pizzza.pizzzaapp.feature.auth.register

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pizzza.pizzzaapp.core.navigation.ScreenInitNav
import com.pizzza.pizzzaapp.core.ui.R
import com.pizzza.pizzzaapp.feature.auth.AuthUiState
import com.pizzza.pizzzaapp.feature.auth.AuthViewModel
import com.valu.uitaycompose.button.UiTayButton
import org.koin.compose.viewmodel.koinViewModel
import com.valu.uitaycompose.label.UiTayEditLayout
import com.valu.uitaycompose.model.*
import com.valu.uitaycompose.utils.*

/** Campos editables del registro. */
enum class RegisterField { NAME_USER, NAMES, LAST_NAME, EMAIL, PASS, PHONE }

/** Etiquetas para encontrar elementos de la pantalla en los tests de UI. */
object RegisterTestTags {
    fun field(field: RegisterField) = "register_${field.name.lowercase()}"
    const val ADDRESS = "register_address"
    const val REGISTER_BUTTON = "register_button"
}

/** Conecta [RegisterContent] con [AuthViewModel]. Es la que usa la navegación. */
@Composable
fun RegisterScreen(
    onNavigateTo: (ScreenInitNav) -> Unit
) {
    val viewModel: AuthViewModel = koinViewModel()
    val uiState by viewModel.authUiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    RegisterContent(
        uiState = uiState,
        onFieldChange = { field, value ->
            when (field) {
                RegisterField.NAME_USER -> viewModel.onRegisterFieldChange(nameUser = value)
                RegisterField.NAMES -> viewModel.onRegisterFieldChange(names = value)
                RegisterField.LAST_NAME -> viewModel.onRegisterFieldChange(lastName = value)
                RegisterField.EMAIL -> viewModel.onRegisterFieldChange(email = value)
                RegisterField.PASS -> viewModel.onRegisterFieldChange(pass = value)
                RegisterField.PHONE -> viewModel.onRegisterFieldChange(phone = value)
            }
        },
        onRegister = {
            viewModel.register { _ ->
                Toast.makeText(context, "Registro exitoso", Toast.LENGTH_LONG).show()
                onNavigateTo(ScreenInitNav.Login)
            }
        },
        onNavigateTo = onNavigateTo,
    )
}

/** Solo dibuja: recibe el estado y avisa de las acciones. Se prueba sin Koin. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterContent(
    uiState: AuthUiState,
    onFieldChange: (RegisterField, String) -> Unit,
    onRegister: () -> Unit,
    onNavigateTo: (ScreenInitNav) -> Unit,
) {
    val cleanEmail = uiState.email.trim()
    val cleanPhone = uiState.phone.trim()
    val isEmailValid = Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()
    val isPhoneValid = cleanPhone.length == 10 && cleanPhone.all { it.isDigit() }

    val isButtonEnabled = uiState.nameUser.trim().isNotBlank() &&
            uiState.names.trim().isNotBlank() &&
            uiState.lastName.trim().isNotBlank() &&
            isEmailValid &&
            uiState.pass.trim().isNotBlank() &&
            isPhoneValid &&
            uiState.address.trim().isNotBlank() &&
            uiState.address != "Selecciona dirección en el mapa" &&
            uiState.address != "Obteniendo dirección..."

    Scaffold(
        containerColor = Color(0xFFF0F2F5)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.ic_logo_pizzzeria),
                        contentDescription = "logo_ic",
                        modifier = Modifier.width(350.dp).height(100.dp)
                    )
                }

                item {
                    Box(Modifier.testTag(RegisterTestTags.field(RegisterField.NAME_USER))) {
                        UiTayEditLayout(
                            value = uiState.nameUser,
                            onValueChange = { onFieldChange(RegisterField.NAME_USER, it) },
                            hint = "Nombre de usuario",
                            imeAction = ImeAction.Next,
                            model = UiEditLayoutModel(
                                uiStrokeActiveColor = tay_red_600,
                                uiTextColor = tay_red_600,
                                uiTextActiveColor = tay_red_600,
                                uiTitleActiveColor = tay_red_600,
                                uiTextFont = textM14,
                                uiTitleFont = textM14
                            )
                        )
                    }
                }
                item {
                    Box(Modifier.testTag(RegisterTestTags.field(RegisterField.NAMES))) {
                        UiTayEditLayout(
                            value = uiState.names,
                            onValueChange = { onFieldChange(RegisterField.NAMES, it) },
                            hint = "Nombres",
                            imeAction = ImeAction.Next,
                            model = UiEditLayoutModel(
                                uiStrokeActiveColor = tay_red_600,
                                uiTextColor = tay_red_600,
                                uiTextActiveColor = tay_red_600,
                                uiTitleActiveColor = tay_red_600,
                                uiTextFont = textM14,
                                uiTitleFont = textM14
                            )
                        )
                    }
                }
                item {
                    Box(Modifier.testTag(RegisterTestTags.field(RegisterField.LAST_NAME))) {
                        UiTayEditLayout(
                            value = uiState.lastName,
                            onValueChange = { onFieldChange(RegisterField.LAST_NAME, it) },
                            hint = "Apellidos",
                            imeAction = ImeAction.Next,
                            model = UiEditLayoutModel(
                                uiStrokeActiveColor = tay_red_600,
                                uiTextColor = tay_red_600,
                                uiTextActiveColor = tay_red_600,
                                uiTitleActiveColor = tay_red_600,
                                uiTextFont = textM14,
                                uiTitleFont = textM14
                            )
                        )
                    }
                }
                item {
                    Box(Modifier.testTag(RegisterTestTags.field(RegisterField.EMAIL))) {
                        UiTayEditLayout(
                            value = uiState.email,
                            onValueChange = { onFieldChange(RegisterField.EMAIL, it) },
                            hint = "Correo electrónico",
                            keyboardType = KeyboardType.Email,
                            isError = uiState.email.isNotBlank() && !isEmailValid,
                            errorMessage = "Formato de correo inválido",
                            imeAction = ImeAction.Next,
                            model = UiEditLayoutModel(
                                uiStrokeActiveColor = tay_red_600,
                                uiTextColor = tay_red_600,
                                uiTextActiveColor = tay_red_600,
                                uiTitleActiveColor = tay_red_600,
                                uiTextFont = textM14,
                                uiTitleFont = textM14
                            )
                        )
                    }
                }
                item {
                    Box(Modifier.testTag(RegisterTestTags.field(RegisterField.PASS))) {
                        UiTayEditLayout(
                            value = uiState.pass,
                            onValueChange = { onFieldChange(RegisterField.PASS, it) },
                            hint = "Contraseña",
                            isPassword = true,
                            imeAction = ImeAction.Next,
                            model = UiEditLayoutModel(
                                uiStrokeActiveColor = tay_red_600,
                                uiTextColor = tay_red_600,
                                uiTextActiveColor = tay_red_600,
                                uiTitleActiveColor = tay_red_600,
                                uiIconColor = tay_grey_800,
                                uiIconActiveColor = tay_red_600,
                                uiTextFont = textM14,
                                uiTitleFont = textM14
                            )
                        )
                    }
                }
                item {
                    Box(Modifier.testTag(RegisterTestTags.field(RegisterField.PHONE))) {
                        UiTayEditLayout(
                            value = uiState.phone,
                            onValueChange = { onFieldChange(RegisterField.PHONE, it) },
                            hint = "Celular",
                            keyboardType = KeyboardType.Number,
                            maxLength = 10,
                            isError = uiState.phone.isNotBlank() && !isPhoneValid,
                            errorMessage = "Debe ser de 10 dígitos",
                            imeAction = ImeAction.Done,
                            model = UiEditLayoutModel(
                                uiStrokeActiveColor = tay_red_600,
                                uiTextColor = tay_red_600,
                                uiTextActiveColor = tay_red_600,
                                uiTitleActiveColor = tay_red_600,
                                uiTextFont = textM14,
                                uiTitleFont = textM14
                            )
                        )
                    }
                }
                item {
                    Surface(
                        onClick = { onNavigateTo(ScreenInitNav.AddressSelection(fromRegister = true)) },
                        modifier = Modifier
                            .testTag(RegisterTestTags.ADDRESS)
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, tay_green_600),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.address.ifBlank { "Selecciona dirección en el mapa" },
                                style = textM12,
                                color = if (uiState.address.isBlank()) Color.Gray else tay_red_600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = tay_green_600
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
                    .testTag(RegisterTestTags.REGISTER_BUTTON)
            ) {
                UiTayButton(
                    uiTayText = "Registrarse",
                    uiTayEnable = isButtonEnabled,
                    uiTayClick = onRegister,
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
