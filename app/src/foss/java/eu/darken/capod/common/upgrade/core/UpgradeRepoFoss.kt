package eu.darken.capod.common.upgrade.core

import eu.darken.capod.common.debug.logging.log
import eu.darken.capod.common.debug.logging.logTag
import eu.darken.capod.common.upgrade.UpgradeRepo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Every feature is unlocked in this build: there is no purchase or sponsor flow, so the entitlement
 * is a constant.
 */
@Singleton
class UpgradeRepoFoss @Inject constructor() : UpgradeRepo {

    override val storeSite: String = RELEASES_SITE
    override val upgradeSite: String = RELEASES_SITE
    override val betaSite: String = RELEASES_SITE

    override val upgradeInfo: Flow<UpgradeRepo.Info> = MutableStateFlow(Info())

    override suspend fun refresh() {
        log(TAG) { "refresh(): nothing to refresh, always pro" }
    }

    data class Info(
        override val isPro: Boolean = true,
        override val upgradedAt: Instant? = null,
        override val error: Throwable? = null,
    ) : UpgradeRepo.Info {
        override val type: UpgradeRepo.Type = UpgradeRepo.Type.FOSS
        override val isSettled: Boolean = true
    }

    companion object {
        private const val RELEASES_SITE = "https://github.com/alex27riva/capod-libre/releases"
        private val TAG = logTag("Upgrade", "Foss", "Repo")
    }
}
