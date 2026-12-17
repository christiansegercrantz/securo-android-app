package com.usesecuro.core.designsystem.component

import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.usesecuro.core.designsystem.icon.SecuroIcons
import com.usesecuro.core.designsystem.theme.SecuroTheme

@PreviewLightDark
@Composable
private fun SecuroNavigationRailPreview() {
    SecuroTheme {
        Surface {
            SecuroNavigationRail(
                items = listOf(
                    FloatingNavItem(SecuroIcons.Home, "Home", selectedIcon = SecuroIcons.Home),
                    FloatingNavItem(SecuroIcons.AccountsOutlined, "Accounts", selectedIcon = SecuroIcons.Accounts, badge = 3),
                    FloatingNavItem(SecuroIcons.BudgetsOutlined, "Budgets", selectedIcon = SecuroIcons.Budgets),
                    FloatingNavItem(SecuroIcons.Setup, "Setup"),
                ),
                selectedIndex = 1,
                onSelect = {},
                modifier = Modifier.height(480.dp),
            )
        }
    }
}

/** A phone in landscape: the rail is shorter than its sections, which scroll instead of falling off. */
@PreviewLightDark
@Composable
private fun SecuroNavigationRailShortPreview() {
    SecuroTheme {
        Surface {
            SecuroNavigationRail(
                items = listOf(
                    FloatingNavItem(SecuroIcons.Home, "Home", selectedIcon = SecuroIcons.Home),
                    FloatingNavItem(SecuroIcons.AccountsOutlined, "Transactions", selectedIcon = SecuroIcons.Accounts),
                    FloatingNavItem(SecuroIcons.BudgetsOutlined, "Budgets", selectedIcon = SecuroIcons.Budgets),
                    FloatingNavItem(SecuroIcons.Setup, "Setup"),
                ),
                selectedIndex = 0,
                onSelect = {},
                modifier = Modifier.height(240.dp),
            )
        }
    }
}
