package com.example.smartattendance.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

data class BottomNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val badgeCount: Int = 0,
)

@Composable
fun BottomNavigationBar(
    items: List<BottomNavItem>,
    currentIndex: Int,
    onItemClick: (Int, BottomNavItem) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == currentIndex

            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.15f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "iconScale"
            )

            NavigationBarItem(
                selected  = selected,
                onClick   = { onItemClick(index, item) },
                icon      = {
                    BadgedBox(
                        badge = {
                            if (item.badgeCount > 0) {
                                Badge { Text("${item.badgeCount}") }
                            }
                        }
                    ) {
                        Icon(
                            imageVector        = if (selected) item.selectedIcon else item.icon,
                            contentDescription = null,
                            modifier           = Modifier
                                .size(24.dp)
                                .scale(iconScale)
                        )
                    }
                },
                label     = { Text(item.title, style = MaterialTheme.typography.labelMedium) },
                colors    = NavigationBarItemDefaults.colors(
                    indicatorColor       = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor    = MaterialTheme.colorScheme.primary,
                    selectedTextColor    = MaterialTheme.colorScheme.primary,
                    unselectedIconColor  = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor  = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            )
        }
    }
}

// Pre-built item sets
object StudentNavItems {
    val items = listOf(
        BottomNavItem("courses",      "Courses",      Icons.Outlined.Home,          Icons.Filled.Home),
        BottomNavItem("history",      "History",      Icons.Outlined.CheckCircle,   Icons.Filled.CheckCircle),
        BottomNavItem("stats",        "Stats",        Icons.Outlined.BarChart,      Icons.Filled.BarChart),
        BottomNavItem("profile",      "Profile",      Icons.Outlined.Person,        Icons.Filled.Person),
    )
}

object TeacherNavItems {
    val items = listOf(
        BottomNavItem("dashboard",    "Dashboard",    Icons.Outlined.Home,          Icons.Filled.Home),
        BottomNavItem("courses",      "Courses",      Icons.Outlined.CalendarToday, Icons.Filled.CalendarToday),
        BottomNavItem("profile",      "Profile",      Icons.Outlined.Person,        Icons.Filled.Person),
    )
}
