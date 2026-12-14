package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class TaskColorSwatch(
  val index: Int,
  val name: String,
  val accent: Color,
  val softLight: Color,
  val softDark: Color,
)

object TaskColorPalette {
  val swatches = listOf(
    TaskColorSwatch(
      index = 0,
      name = "Cobalt",
      accent = Color(0xFF3459D1),
      softLight = Color(0xFFEDF2FF),
      softDark = Color(0xFF1D294D),
    ),
    TaskColorSwatch(
      index = 1,
      name = "Coral",
      accent = Color(0xFFE85D3F),
      softLight = Color(0xFFFFEFEA),
      softDark = Color(0xFF47221B),
    ),
    TaskColorSwatch(
      index = 2,
      name = "Emerald",
      accent = Color(0xFF1A8D58),
      softLight = Color(0xFFE7F8EF),
      softDark = Color(0xFF143A28),
    ),
    TaskColorSwatch(
      index = 3,
      name = "Amber",
      accent = Color(0xFFD97706),
      softLight = Color(0xFFFEF5E4),
      softDark = Color(0xFF442E12),
    ),
    TaskColorSwatch(
      index = 4,
      name = "Teal",
      accent = Color(0xFF0D9488),
      softLight = Color(0xFFE6F8F6),
      softDark = Color(0xFF133B37),
    ),
    TaskColorSwatch(
      index = 5,
      name = "Plum",
      accent = Color(0xFF7C3AED),
      softLight = Color(0xFFF3EEFF),
      softDark = Color(0xFF301D52),
    ),
    TaskColorSwatch(
      index = 6,
      name = "Rose",
      accent = Color(0xFFDB2777),
      softLight = Color(0xFFFDF0F6),
      softDark = Color(0xFF4A1B33),
    ),
    TaskColorSwatch(
      index = 7,
      name = "Slate",
      accent = Color(0xFF475569),
      softLight = Color(0xFFF1F4F8),
      softDark = Color(0xFF252E3A),
    ),
  )

  fun getSwatch(index: Int): TaskColorSwatch =
    swatches.getOrElse(index.coerceIn(0, swatches.lastIndex)) { swatches.first() }
}

data class CategoryIconOption(
  val key: String,
  val label: String,
  val icon: ImageVector,
)

object CategoryIcons {
  val options = listOf(
    CategoryIconOption("folder", "General", Icons.Rounded.Folder),
    CategoryIconOption("person", "Personal", Icons.Rounded.Person),
    CategoryIconOption("work", "Work", Icons.Rounded.Work),
    CategoryIconOption("shopping", "Errands", Icons.Rounded.ShoppingBag),
    CategoryIconOption("home", "Home", Icons.Rounded.Home),
    CategoryIconOption("star", "Priority", Icons.Rounded.Star),
    CategoryIconOption("fitness", "Health", Icons.Rounded.FitnessCenter),
    CategoryIconOption("code", "Projects", Icons.Rounded.Code),
  )

  fun iconFor(key: String): ImageVector =
    options.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Folder
}
