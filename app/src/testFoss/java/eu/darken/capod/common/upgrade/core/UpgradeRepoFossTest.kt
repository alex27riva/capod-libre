package eu.darken.capod.common.upgrade.core

import eu.darken.capod.common.upgrade.UpgradeRepo
import eu.darken.capod.common.upgrade.isProForUi
import eu.darken.capod.common.upgrade.isProSettled
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import testhelpers.BaseTest

class UpgradeRepoFossTest : BaseTest() {

    @Test
    fun `always reports a settled pro entitlement`() = runTest {
        val repo = UpgradeRepoFoss()

        val info = repo.upgradeInfo.first()
        info.isPro shouldBe true
        info.isSettled shouldBe true
        info.error shouldBe null
        info.type shouldBe UpgradeRepo.Type.FOSS
    }

    @Test
    fun `gates pass without waiting`() = runTest {
        val repo = UpgradeRepoFoss()

        repo.isProForUi() shouldBe true
        repo.isProSettled() shouldBe true
    }

    @Test
    fun `refresh keeps the entitlement`() = runTest {
        val repo = UpgradeRepoFoss()

        repo.refresh()

        repo.upgradeInfo.first().isPro shouldBe true
    }
}
