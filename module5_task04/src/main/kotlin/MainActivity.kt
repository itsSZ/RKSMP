package ru.mirea.module5.task04

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.mirea.module4.common.PracticeActivity
import ru.mirea.module5.task04.navigation.TodoNav
import ru.mirea.module5.task04.presentation.viewmodel.TodoViewModel

class MainActivity : PracticeActivity() {
    @Composable
    override fun Screen() {
        val vm: TodoViewModel = viewModel()
        TodoNav(vm)
    }
}
