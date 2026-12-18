package com.pizzza.pizzzaapp.feature.auth.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pizzza.pizzzaapp.core.navigation.ScreenInitNav
import com.pizzza.pizzzaapp.core.ui.R
import com.pizzza.pizzzaapp.feature.auth.AuthUiState
import com.pizzza.pizzzaapp.feature.auth.AuthViewModel
import com.valu.uitaycompose.button.UiTayButton
import com.valu.uitaycompose.label.UiTayEditLayout
import com.valu.uitaycompose.model.UiEditLayoutModel
import com.valu.uitaycompose.model.UiTayButtonModel
import com.valu.uitaycompose.utils.tay_green_600
import com.valu.uitaycompose.utils.tay_grey_800
import com.valu.uitaycompose.utils.tay_red_600
import com.valu.uitaycompose.utils.textB14
import com.valu.uitaycompose.utils.textM14
import org.koin.compose.viewmodel.koinViewModel

/** Etiquetas para encontrar elementos de la pantalla en los tests de UI. */
object LoginTestTags {
    const val USER = "login_user"
    const val PASSWORD = "login_password"
    const val LOGIN_BUTTON = "login_button"
    const val REGISTER = "login_register"
    const val INFO = "login_info"
}

/** Conecta [LoginContent] con [AuthViewModel]. Es la que usa la navegación. */
@Composable
fun LoginScreen(
    onNavigateTo: (ScreenInitNav) -> Unit,
) {
    val viewModel: AuthViewModel = koinViewModel()
    val uiState by viewModel.authUiState.collectAsStateWithLifecycle()
    LoginContent(
        uiState = uiState,
        onUserChange = viewModel::onUserChange,
        onPassChange = viewModel::onPassChange,
        onLogin = { viewModel.login { onNavigateTo(ScreenInitNav.ClientHome) } },
        onNavigateTo = onNavigateTo,
    )
}

/** Solo dibuja: recibe el estado y avisa de las acciones. Se prueba sin Koin. */
@Composable
fun LoginContent(
    uiState: AuthUiState,
    onUserChange: (String) -> Unit,
    onPassChange: (String) -> Unit,
    onLogin: () -> Unit,
    onNavigateTo: (ScreenInitNav) -> Unit,
) {
    val isButtonEnabled = uiState.user.trim().length > 2 && uiState.pass.trim().length > 2

    Scaffold(
        containerColor = Color(0xFFF0F2F5)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(painter = painterResource(R.drawable.ic_logo_pizzzeria),
                    contentDescription = "logo_ic",
                    modifier = Modifier.width(350.dp).height(100.dp))

                Spacer(modifier = Modifier.height(24.dp))

                Box(Modifier.testTag(LoginTestTags.USER)) {
                    UiTayEditLayout(
                        value = uiState.user,
                        onValueChange = { onUserChange(it) },
                        hint = "Usuario o email",
                        model = UiEditLayoutModel(
                            uiStrokeActiveColor = tay_red_600,
                            uiTextColor = tay_red_600,
                            uiTextActiveColor = tay_red_600,
                            uiTitleActiveColor= tay_red_600,
                            uiTextFont = textM14,
                            uiTitleFont = textM14
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(Modifier.testTag(LoginTestTags.PASSWORD)) {
                    UiTayEditLayout(
                        value = uiState.pass,
                        onValueChange = { onPassChange(it) },
                        hint = "Contraseña",
                        isPassword = true,
                        model = UiEditLayoutModel(
                            uiStrokeActiveColor = tay_red_600,
                            uiTextColor = tay_red_600,
                            uiTextActiveColor = tay_red_600,
                            uiTitleActiveColor= tay_red_600,
                            uiIconColor = tay_grey_800,
                            uiIconActiveColor=  tay_red_600,
                            uiTextFont = textM14,
                            uiTitleFont = textM14
                        )
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                Box(Modifier.testTag(LoginTestTags.LOGIN_BUTTON)) {
                    UiTayButton(
                        uiTayText = "Iniciar Sesión",
                        uiTayEnable = isButtonEnabled,
                        uiTayClick = onLogin,
                        uiTayBtnModifier = UiTayButtonModel(
                            uTBgColor = tay_red_600,
                            uTStrokeColor = tay_red_600,
                            uTBgSelectedColor = tay_red_600,
                            uTStrokeSelectedColor = tay_red_600,
                        )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Registrate ahora",
                    style = textB14.copy(textDecoration = TextDecoration.Underline),
                    color = tay_green_600,
                    modifier = Modifier
                        .testTag(LoginTestTags.REGISTER)
                        .clickable {  onNavigateTo(ScreenInitNav.Register) }
                )
            }

            Text(
                text = "Información y Ayuda",
                style = textB14.copy(textDecoration = TextDecoration.Underline),
                color = tay_red_600,
                modifier = Modifier
                    .testTag(LoginTestTags.INFO)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .clickable {
                        onNavigateTo(ScreenInitNav.InformationView)
                    }
            )
        }
    }
}
