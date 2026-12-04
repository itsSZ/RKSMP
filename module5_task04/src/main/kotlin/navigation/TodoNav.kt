package ru.mirea.module5.task04.navigation

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import ru.mirea.module5.task04.domain.model.Task
import ru.mirea.module5.task04.presentation.ui.screen.*
import ru.mirea.module5.task04.presentation.viewmodel.TodoViewModel

@Composable
fun TodoNav(vm: TodoViewModel) {
    val nav = rememberNavController()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    NavHost(nav, startDestination = "list") {
        composable("list") {
            TodoScreen(vm) { nav.navigate("edit/$it") }
        }
        composable("edit/{id}", arguments = listOf(
            navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val task = if (id == 0L) Task(title = "")
                else tasks.firstOrNull { it.id == id }
            if (task != null) EditScreen(task, {
                vm.save(it)
                nav.popBackStack()
            }, { nav.popBackStack() })
        }
    }
}
