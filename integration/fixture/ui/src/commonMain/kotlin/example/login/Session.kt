package example.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Offline fixture. Only checks required input, never sends or saves credentials. */
internal class Session {
    var name by mutableStateOf("")
    var password by mutableStateOf("")
    var warning by mutableStateOf<String?>(null)
        private set
    var account by mutableStateOf<String?>(null)
        private set

    fun submit() {
        warning = when {
            name.isBlank() -> "Введите имя"
            password.isEmpty() -> "Введите пароль"
            else -> null
        }
        if (warning == null) {
            account = name.trim()
            password = ""
        }
    }

    fun exit() {
        account = null
    }
}
