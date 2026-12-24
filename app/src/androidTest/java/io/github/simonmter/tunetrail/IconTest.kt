package io.github.simonmter.tunetrail

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

class IconTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun launchers() = context.packageManager
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName), 0)
        .map { it.activityInfo.name.substringAfterLast('.') }

    @Test fun exactlyOneLauncherEntryWhicheverIconIsChosen() {
        for (variant in AppIcon.VARIANTS + AppIcon.VARIANTS.first()) {
            AppIcon.apply(context, variant)
            assertEquals(listOf("Icon_${variant.key}"), launchers())
        }
    }
}
