package example.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraText
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraPasswordTextField
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

@Composable
fun LoginApp() {
    val state = remember { Session() }
    AuroraTheme(ThemeMode.AuroraLight) {
        val space = Aurora.spacing
        val colors = Aurora.colors
        Box(
            Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState())
                .padding(space.large),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.widthIn(max = space.sidebarWidth + space.headerHeight * 2).fillMaxWidth()
                    .background(colors.surface, Aurora.shapes.large).padding(space.extraLarge),
                verticalArrangement = Arrangement.spacedBy(space.medium),
            ) {
                val account = state.account
                if (account == null) {
                    AuroraText("Вход", style = Aurora.typography.titleLarge)
                    AuroraOutlinedTextField(
                        state.name, { state.name = it }, "Имя", Modifier.fillMaxWidth().testTag("name"),
                        errorText = state.warning?.takeIf { state.name.isBlank() },
                    )
                    AuroraPasswordTextField(
                        state.password, { state.password = it }, "Пароль", Modifier.fillMaxWidth().testTag("password"),
                        errorText = state.warning?.takeIf { state.name.isNotBlank() },
                    )
                    AuroraButton("Войти", state::submit, Modifier.fillMaxWidth().testTag("submit"))
                } else {
                    AuroraText("Кабинет", style = Aurora.typography.titleLarge)
                    AuroraText(account)
                    AuroraButton("Выйти", state::exit, Modifier.fillMaxWidth().testTag("logout"))
                }
            }
        }
    }
}
