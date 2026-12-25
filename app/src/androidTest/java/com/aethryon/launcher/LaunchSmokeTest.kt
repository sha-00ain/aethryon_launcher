package com.aethryon.launcher

import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchSmokeTest {
    @Test fun launcherActivityStartsAndResumes() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
        }
    }

    @Test fun homeIntentResolvesToAethryonWhenInstalled() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        assertTrue(ctx.packageManager.queryIntentActivities(home, 0).any { it.activityInfo.packageName == ctx.packageName })
    }

    @Test fun pinShortcutReceiverIsDeclared() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val i = Intent("android.content.pm.action.CONFIRM_PIN_SHORTCUT").setPackage(ctx.packageName)
        assertTrue(ctx.packageManager.queryIntentActivities(i, 0).isNotEmpty())
    }

    @Test fun recreationDoesNotCrash() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.recreate()
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
        }
    }
}
