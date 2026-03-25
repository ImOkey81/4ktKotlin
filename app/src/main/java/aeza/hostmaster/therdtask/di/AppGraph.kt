package aeza.hostmaster.therdtask.di

import android.content.Context
import aeza.hostmaster.therdtask.data.local.SessionStorage
import aeza.hostmaster.therdtask.data.network.ApiClient
import aeza.hostmaster.therdtask.data.repository.AuthRepository
import aeza.hostmaster.therdtask.data.repository.TaskRepository

object AppGraph {
    private var initialized = false

    lateinit var sessionStorage: SessionStorage
        private set
    lateinit var apiClient: ApiClient
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var taskRepository: TaskRepository
        private set

    fun init(context: Context) {
        if (initialized) return

        sessionStorage = SessionStorage(context.applicationContext)
        apiClient = ApiClient(sessionStorage)
        authRepository = AuthRepository(apiClient, sessionStorage)
        taskRepository = TaskRepository(apiClient)
        initialized = true
    }
}
