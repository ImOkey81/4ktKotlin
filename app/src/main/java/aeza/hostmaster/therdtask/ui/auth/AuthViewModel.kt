package aeza.hostmaster.therdtask.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import aeza.hostmaster.therdtask.data.repository.ApiException
import aeza.hostmaster.therdtask.data.repository.AuthRepository
import java.net.ConnectException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    Login,
    Register
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.Login,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isAuthorized: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val hasToken = authRepository.hasSavedToken()
            _uiState.update { it.copy(isLoading = false, isAuthorized = hasToken) }
        }
    }

    fun setMode(mode: AuthMode) {
        _uiState.update { it.copy(mode = mode, errorMessage = null) }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                authRepository.login(email.trim(), password)
            }.onSuccess {
                _uiState.update { it.copy(isLoading = false, isAuthorized = true) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = when (error) {
                            is ApiException -> error.message
                            is ConnectException -> "Нет соединения с сервером. Запустите backend на порту 18080."
                            else -> "Не удалось выполнить вход"
                        }
                    )
                }
            }
        }
    }

    fun register(username: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                authRepository.register(username.trim(), email.trim(), password)
            }.onSuccess {
                _uiState.update { it.copy(isLoading = false, isAuthorized = true) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = when (error) {
                            is ApiException -> error.message
                            is ConnectException -> "Нет соединения с сервером. Запустите backend на порту 18080."
                            else -> "Не удалось выполнить регистрацию"
                        }
                    )
                }
            }
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
