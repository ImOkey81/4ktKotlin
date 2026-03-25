package aeza.hostmaster.therdtask

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import aeza.hostmaster.therdtask.data.model.TaskDto
import aeza.hostmaster.therdtask.di.AppGraph
import aeza.hostmaster.therdtask.ui.auth.AuthMode
import aeza.hostmaster.therdtask.ui.auth.AuthViewModel
import aeza.hostmaster.therdtask.ui.tasks.TaskDetailUiState
import aeza.hostmaster.therdtask.ui.tasks.TaskDetailViewModel
import aeza.hostmaster.therdtask.ui.tasks.TaskEditUiState
import aeza.hostmaster.therdtask.ui.tasks.TaskEditViewModel
import aeza.hostmaster.therdtask.ui.tasks.TaskListUiState
import aeza.hostmaster.therdtask.ui.tasks.TaskListViewModel
import aeza.hostmaster.therdtask.ui.theme.TherdTaskTheme

private object Routes {
    const val Auth = "auth"
    const val Tasks = "tasks"
    const val TaskDetail = "task/{taskId}"
    const val TaskEdit = "task/edit/{taskId}"
    const val TaskCreate = "task/new"

    fun taskDetail(taskId: Long): String = "task/$taskId"
    fun taskEdit(taskId: Long): String = "task/edit/$taskId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.init(applicationContext)
        enableEdgeToEdge()

        setContent {
            TherdTaskTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val navController = rememberNavController()
    val snackbars = remember { SnackbarHostState() }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFF4EFE7), Color(0xFFE2E7D7), Color(0xFFD6E0F0))
                    )
                )
        ) {
            NavHost(navController = navController, startDestination = Routes.Auth) {
                composable(Routes.Auth) {
                    val vm: AuthViewModel = viewModel(
                        factory = AuthViewModel.Factory(AppGraph.authRepository)
                    )
                    val state by vm.uiState.collectAsState()

                    LaunchedEffect(state.isAuthorized) {
                        if (state.isAuthorized) {
                            navController.navigate(Routes.Tasks) {
                                popUpTo(Routes.Auth) { inclusive = true }
                            }
                        }
                    }

                    AuthScreen(
                        mode = state.mode,
                        isLoading = state.isLoading,
                        errorMessage = state.errorMessage,
                        onModeChange = vm::setMode,
                        onLogin = vm::login,
                        onRegister = vm::register
                    )
                }

                composable(Routes.Tasks) {
                    val vm: TaskListViewModel = viewModel(
                        factory = TaskListViewModel.Factory(AppGraph.taskRepository, AppGraph.authRepository)
                    )
                    val state by vm.uiState.collectAsState()

                    LaunchedEffect(state.errorMessage) {
                        state.errorMessage?.let { snackbars.showSnackbar(it) }
                    }

                    LaunchedEffect(state.authExpired, state.isLoggedOut) {
                        if (state.authExpired || state.isLoggedOut) {
                            if (state.authExpired) {
                                AppGraph.authRepository.logout()
                            }
                            vm.consumeNavigationFlags()
                            navController.navigate(Routes.Auth) {
                                popUpTo(Routes.Tasks) { inclusive = true }
                            }
                        }
                    }

                    TaskListScreen(
                        state = state,
                        snackbarHostState = snackbars,
                        onRefresh = vm::refresh,
                        onToggleTask = vm::toggleTask,
                        onLogout = vm::logout,
                        onOpenTask = { navController.navigate(Routes.taskDetail(it)) },
                        onCreateTask = { navController.navigate(Routes.TaskCreate) }
                    )
                }

                composable(
                    route = Routes.TaskDetail,
                    arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                ) { backStackEntry ->
                    val taskId = backStackEntry.arguments?.getLong("taskId") ?: return@composable
                    val vm: TaskDetailViewModel = viewModel(
                        factory = TaskDetailViewModel.Factory(AppGraph.taskRepository, taskId)
                    )
                    val state by vm.uiState.collectAsState()

                    LaunchedEffect(state.authExpired) {
                        if (state.authExpired) {
                            AppGraph.authRepository.logout()
                            navController.navigate(Routes.Auth) {
                                popUpTo(Routes.Tasks) { inclusive = true }
                            }
                        }
                    }

                    LaunchedEffect(state.deleted) {
                        if (state.deleted) {
                            navController.popBackStack()
                        }
                    }

                    TaskDetailScreen(
                        state = state,
                        snackbarHostState = snackbars,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.taskEdit(taskId)) },
                        onDelete = vm::deleteTask,
                        onReload = vm::loadTask
                    )
                }

                composable(Routes.TaskCreate) {
                    val vm: TaskEditViewModel = viewModel(
                        factory = TaskEditViewModel.Factory(AppGraph.taskRepository, null)
                    )
                    val state by vm.uiState.collectAsState()

                    LaunchedEffect(state.authExpired) {
                        if (state.authExpired) {
                            AppGraph.authRepository.logout()
                            navController.navigate(Routes.Auth) {
                                popUpTo(Routes.Tasks) { inclusive = true }
                            }
                        }
                    }

                    LaunchedEffect(state.saveCompleted) {
                        if (state.saveCompleted) {
                            navController.popBackStack()
                        }
                    }

                    TaskEditScreen(
                        state = state,
                        snackbarHostState = snackbars,
                        onBack = { navController.popBackStack() },
                        onTitleChange = vm::updateTitle,
                        onDescriptionChange = vm::updateDescription,
                        onCompletedChange = vm::updateCompleted,
                        onSave = vm::save
                    )
                }

                composable(
                    route = Routes.TaskEdit,
                    arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                ) { backStackEntry ->
                    val taskId = backStackEntry.arguments?.getLong("taskId") ?: return@composable
                    val vm: TaskEditViewModel = viewModel(
                        factory = TaskEditViewModel.Factory(AppGraph.taskRepository, taskId)
                    )
                    val state by vm.uiState.collectAsState()

                    LaunchedEffect(state.authExpired) {
                        if (state.authExpired) {
                            AppGraph.authRepository.logout()
                            navController.navigate(Routes.Auth) {
                                popUpTo(Routes.Tasks) { inclusive = true }
                            }
                        }
                    }

                    LaunchedEffect(state.saveCompleted) {
                        if (state.saveCompleted) {
                            navController.popBackStack()
                        }
                    }

                    TaskEditScreen(
                        state = state,
                        snackbarHostState = snackbars,
                        onBack = { navController.popBackStack() },
                        onTitleChange = vm::updateTitle,
                        onDescriptionChange = vm::updateDescription,
                        onCompletedChange = vm::updateCompleted,
                        onSave = vm::save
                    )
                }
            }

            SnackbarHost(
                hostState = snackbars,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun AuthScreen(
    mode: AuthMode,
    isLoading: Boolean,
    errorMessage: String?,
    onModeChange: (AuthMode) -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit
) {
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFBF7))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("TherdTask", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = if (mode == AuthMode.Login) "Вход" else "Регистрация",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                if (mode == AuthMode.Register) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Имя пользователя") },
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Пароль") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    onClick = {
                        if (mode == AuthMode.Login) {
                            onLogin(email, password)
                        } else {
                            onRegister(username, email, password)
                        }
                    }
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(if (mode == AuthMode.Login) "Войти" else "Создать аккаунт")
                    }
                }

                TextButton(
                    onClick = {
                        onModeChange(if (mode == AuthMode.Login) AuthMode.Register else AuthMode.Login)
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(if (mode == AuthMode.Login) "Нет аккаунта?" else "Уже есть аккаунт?")
                }
            }
        }
    }
}

@Composable
private fun TaskListScreen(
    state: TaskListUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onToggleTask: (TaskDto) -> Unit,
    onLogout: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onCreateTask: () -> Unit
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateTask) {
                Text("+")
            }
        },
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Мои задачи", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row {
                    TextButton(onClick = onRefresh) { Text("Обновить") }
                    TextButton(onClick = onLogout) { Text("Выход") }
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (state.tasks.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFBF7)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Пока нет задач. Создайте первую через +", modifier = Modifier.padding(20.dp))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.tasks, key = { it.id }) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTask(task.id) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (task.completed) Color(0xFFE2F2DE) else Color(0xFFFDFBF7)
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(
                                    checked = task.completed,
                                    onCheckedChange = { onToggleTask(task) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, fontWeight = FontWeight.SemiBold)
                                    if (!task.description.isNullOrBlank()) {
                                        Text(task.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskDetailScreen(
    state: TaskDetailUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReload: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onBack) { Text("Назад") }
                TextButton(onClick = onReload) { Text("Обновить") }
            }

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                state.task != null -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFBF7)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(state.task.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(state.task.description.orEmpty().ifBlank { "Без описания" })
                            HorizontalDivider()
                            Text(if (state.task.completed) "Статус: выполнено" else "Статус: в работе")

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onEdit) { Text("Редактировать") }
                                TextButton(onClick = onDelete) { Text("Удалить") }
                            }
                        }
                    }
                }

                else -> {
                    Text(state.errorMessage ?: "Не удалось получить задачу")
                }
            }
        }
    }
}

@Composable
private fun TaskEditScreen(
    state: TaskEditUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onBack) { Text("Назад") }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFBF7)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (state.isEditMode) "Редактирование задачи" else "Создание задачи",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    if (state.isLoading) {
                        CircularProgressIndicator()
                    } else {
                        OutlinedTextField(
                            value = state.title,
                            onValueChange = onTitleChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Название") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = state.description,
                            onValueChange = onDescriptionChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Описание") }
                        )

                        if (state.isEditMode) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = state.completed,
                                    onCheckedChange = onCompletedChange
                                )
                                Text("Выполнено")
                            }
                        }

                        if (!state.errorMessage.isNullOrBlank()) {
                            Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
                        }

                        Button(
                            onClick = onSave,
                            enabled = !state.isSaving,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Сохранить")
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
