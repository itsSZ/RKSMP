package ru.mirea.module6.task06

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ru.mirea.module4.common.PracticeActivity
import ru.mirea.module6.nobel.presentation.*
import ru.mirea.module6.task06.data.OwnNobelRepository

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val vm: NobelViewModel = viewModel(factory = viewModelFactory {
            initializer {
                val repo = OwnNobelRepository(BuildConfig.SERVER_URL.trimEnd('/'))
                NobelViewModel(repo, repo)
            }
        })
        NobelScreen(vm, hasAccount = true)
    }
}
