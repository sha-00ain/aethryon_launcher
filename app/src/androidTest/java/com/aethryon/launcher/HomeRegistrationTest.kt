package com.aethryon.launcher

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeRegistrationTest {
    @Test fun registersAsHomeActivity() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val found = ctx.packageManager.queryIntentActivities(home, 0).any { it.activityInfo.packageName == ctx.packageName }
        assertTrue("Aethryon must declare a HOME activity", found)
    }
}
