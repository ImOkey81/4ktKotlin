package aeza.hostmaster.therdtask.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import aeza.hostmaster.therdtask.data.repository.ApiException
import aeza.hostmaster.therdtask.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskEditUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val title: String = "",
    val description: String = "",
    val completed: Boolean = false,
    val errorMessage: String? = null,
    val authExpired: Boolean = false,
    val saveCompleted: Boolean = false,
    val isEditMode: Boolean = false
)

class TaskEditViewModel(
    private val taskRepository: TaskRepository,
    private val taskId: Long?
) : ViewModel() {
    private val _uiState = MutableStateFlow(TaskEditUiState(isLoading = taskId != null, isEditMode = taskId != null))
    val uiState: StateFlow<TaskEditUiState> = _uiState.asStateFlow()

    init {
        if (taskId != null) {
            loadTask(taskId)
        }
    }

    fun updateTitle(value: String) {
        _uiState.update { it.copy(title = value, errorMessage = null) }
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(description = value, errorMessage = null) }
    }

    fun updateCompleted(value: Boolean) {
        _uiState.update { it.copy(completed = value, errorMessage = null) }
    }

    fun save() {
        viewModelScope.launch {
            val snapshot = _uiState.value
            val normalizedTitle = snapshot.title.trim()
            if (normalizedTitle.isBlank()) {
                _uiState.update { it.copy(errorMessage = "Название задачи не может быть пустым") }
                return@launch
            }

            _uiState.update { it.copy(isSaving = true, errorMessage = null, authExpired = false) }

            runCatching {
                if (taskId == null) {
                    taskRepository.createTask(normalizedTitle, snapshot.description)
                } else {
                    taskRepository.updateTask(taskId, normalizedTitle, snapshot.description, snapshot.completed)
                }
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, saveCompleted = true) }
            }.onFailure { error ->
                val apiError = error as? ApiException
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = apiError?.message ?: "Не удалось сохранить задачу",
                        authExpired = apiError?.statusCode == 401
                    )
                }
            }
        }
    }

    private fun loadTask(id: Long) {
        viewModelScope.launch {
            runCatching { taskRepository.getTask(id) }
                .onSuccess { task ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            title = task.title,
                            description = task.description.orEmpty(),
                            completed = task.completed
                        )
                    }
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

    class Factory(
        private val taskRepository: TaskRepository,
        private val taskId: Long?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TaskEditViewModel(taskRepository, taskId) as T
        }
    }
}
