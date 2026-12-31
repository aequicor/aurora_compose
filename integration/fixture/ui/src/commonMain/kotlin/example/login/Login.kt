package example.login

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginApp() {
    val state = remember { Session() }
    MaterialTheme {
        Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val account = state.account
            if (account == null) {
                Text("Вход", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(state.name, { state.name = it }, Modifier.fillMaxWidth().testTag("name"),
                    label = { Text("Имя") }, singleLine = true)
                OutlinedTextField(state.password, { state.password = it }, Modifier.fillMaxWidth().testTag("password"),
                    label = { Text("Пароль") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                state.warning?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(state::submit, Modifier.testTag("submit")) { Text("Войти") }
            } else {
                Text("Кабинет", style = MaterialTheme.typography.headlineSmall)
                Text(account)
                Button(state::exit, Modifier.testTag("logout")) { Text("Выйти") }
            }
        }
    }
}
