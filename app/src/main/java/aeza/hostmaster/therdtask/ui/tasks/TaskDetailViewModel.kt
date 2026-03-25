package aeza.hostmaster.therdtask.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import aeza.hostmaster.therdtask.data.model.TaskDto
import aeza.hostmaster.therdtask.data.repository.ApiException
import aeza.hostmaster.therdtask.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskDetailUiState(
    val isLoading: Boolean = true,
    val task: TaskDto? = null,
    val errorMessage: String? = null,
    val authExpired: Boolean = false,
    val deleted: Boolean = false
)

class TaskDetailViewModel(
    private val taskRepository: TaskRepository,
    private val taskId: Long
) : ViewModel() {
    private val _uiState = MutableStateFlow(TaskDetailUiState())
    val uiState: StateFlow<TaskDetailUiState> = _uiState.asStateFlow()

    init {
        loadTask()
    }

    fun loadTask() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, authExpired = false) }
            runCatching { taskRepository.getTask(taskId) }
                .onSuccess { task ->
                    _uiState.update { it.copy(isLoading = false, task = task) }
                }
                .onFailure { error ->
                    val apiError = error as? ApiException
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = apiError?.message ?: "Не удалось загрузить задачу",
                            authExpired = apiError?.statusCode == 401
                        )
                    }
                }
        }
    }

    fun deleteTask() {
        viewModelScope.launch {
            runCatching { taskRepository.deleteTask(taskId) }
                .onSuccess {
                    _uiState.update { it.copy(deleted = true) }
                }
                .onFailure { error ->
                    val apiError = error as? ApiException
                    _uiState.update {
                        it.copy(
                            errorMessage = apiError?.message ?: "Не удалось удалить задачу",
                            authExpired = apiError?.statusCode == 401
                        )
                    }
                }
        }
    }

    class Factory(
        private val taskRepository: TaskRepository,
        private val taskId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TaskDetailViewModel(taskRepository, taskId) as T
        }
    }
}
