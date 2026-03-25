package aeza.hostmaster.therdtask.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import aeza.hostmaster.therdtask.data.model.TaskDto
import aeza.hostmaster.therdtask.data.repository.ApiException
import aeza.hostmaster.therdtask.data.repository.AuthRepository
import aeza.hostmaster.therdtask.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskListUiState(
    val isLoading: Boolean = false,
    val tasks: List<TaskDto> = emptyList(),
    val errorMessage: String? = null,
    val authExpired: Boolean = false,
    val isLoggedOut: Boolean = false
)

class TaskListViewModel(
    private val taskRepository: TaskRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(TaskListUiState(isLoading = true))
    val uiState: StateFlow<TaskListUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, authExpired = false) }
            runCatching { taskRepository.getTasks() }
                .onSuccess { tasks ->
                    _uiState.update { it.copy(isLoading = false, tasks = tasks) }
                }
                .onFailure { error ->
                    val isAuthExpired = (error as? ApiException)?.statusCode == 401
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = (error as? ApiException)?.message ?: "Не удалось загрузить задачи",
                            authExpired = isAuthExpired
                        )
                    }
                }
        }
    }

    fun toggleTask(task: TaskDto) {
        viewModelScope.launch {
            runCatching {
                taskRepository.updateTask(
                    taskId = task.id,
                    title = task.title,
                    description = task.description.orEmpty(),
                    completed = !task.completed
                )
            }.onSuccess {
                refresh()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = (error as? ApiException)?.message ?: "Не удалось обновить задачу")
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { it.copy(isLoggedOut = true, tasks = emptyList()) }
        }
    }

    fun consumeNavigationFlags() {
        _uiState.update { it.copy(authExpired = false, isLoggedOut = false) }
    }

    class Factory(
        private val taskRepository: TaskRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TaskListViewModel(taskRepository, authRepository) as T
        }
    }
}
