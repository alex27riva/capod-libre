package eu.darken.capod.common.upgrade.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Verified
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import eu.darken.capod.R
import eu.darken.capod.common.compose.Preview2
import eu.darken.capod.common.compose.PreviewWrapper
import eu.darken.capod.common.error.ErrorEventHandler
import eu.darken.capod.common.navigation.Nav
import eu.darken.capod.common.navigation.NavigationEventHandler

// Every feature is unlocked in this build, so the upgrade route only confirms that. It stays
// registered because shared code still routes to it from its Pro gates.
@Composable
fun UpgradeScreenHost(
    @Suppress("UNUSED_PARAMETER") route: Nav.Main.Upgrade = Nav.Main.Upgrade(),
    vm: UpgradeViewModel = hiltViewModel(),
) {
    ErrorEventHandler(vm)
    NavigationEventHandler(vm)

    UpgradeScreen(onNavigateUp = vm::navUp)
}

@Composable
internal fun UpgradeScreen(
    onNavigateUp: () -> Unit = {},
) {
    UpgradeScreenScaffold(
        title = upgradeScreenTitle(upgraded = true),
        onNavigateUp = onNavigateUp,
    ) { paddingValues ->
        UpgradeScreenContent(
            paddingValues = paddingValues,
        ) {
            UpgradeHeader(
                mascotSize = 104.dp,
            )

            UpgradeSectionCard(
                title = stringResource(R.string.upgrade_foss_all_unlocked_title),
                icon = Icons.TwoTone.Verified,
                modifier = Modifier.testTag(UpgradeScreenTags.FOSS_STATUS_UPGRADED),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                UpgradeSectionBody(text = stringResource(R.string.upgrade_foss_all_unlocked_body))
            }
        }
    }
}

@Preview2
@Composable
private fun UpgradeScreenPreview() {
    PreviewWrapper {
        UpgradeScreen()
    }
}
