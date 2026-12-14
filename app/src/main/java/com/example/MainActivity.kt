package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.TaskBoxViewModel
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.TaskBoxTheme

object Routes {
  const val HOME = "home"
  const val CATEGORY_DETAIL = "category/{categoryId}"

  fun categoryDetail(categoryId: Long): String = "category/$categoryId"
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TaskBoxTheme {
        TaskBoxApp()
      }
    }
  }
}

@Composable
fun TaskBoxApp(viewModel: TaskBoxViewModel = viewModel()) {
  val navController = rememberNavController()

  NavHost(navController = navController, startDestination = Routes.HOME) {
    composable(Routes.HOME) {
      HomeScreen(
        viewModel = viewModel,
        onOpenCategory = { categoryId ->
          navController.navigate(Routes.categoryDetail(categoryId))
        },
      )
    }

    composable(
      route = Routes.CATEGORY_DETAIL,
      arguments = listOf(navArgument("categoryId") { type = NavType.LongType }),
    ) { backStackEntry ->
      val categoryId = backStackEntry.arguments?.getLong("categoryId") ?: return@composable
      CategoryDetailScreen(
        categoryId = categoryId,
        viewModel = viewModel,
        onBack = { navController.popBackStack() },
      )
    }
  }
}
