package com.shilapi.xcertplay

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.shilapi.xcertplay.host.R
import com.shilapi.xcertplay.update.UpdateAvailability
import com.shilapi.xcertplay.update.UpdateRelease
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

/** 本线的安装包签名和上游不同，「关于」里不能出现上游的检查更新入口；更新走本线自己的在线更新。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "en-w900dp-h600dp-land")
class NoUpstreamUpdateEntryTest {
    @Test fun aboutPageDoesNotOfferUpstreamUpdates() {
        val controller = Robolectric.buildActivity(DiPlayActivity::class.java).setup()
        val activity = controller.get()
        ReflectionHelpers.setField(activity, "page", "settings")
        ReflectionHelpers.setField(activity, "settingsCategory", SettingsCategory.ABOUT)
        ReflectionHelpers.callInstanceMethod<Unit>(activity, "render")

        val texts = descendants(activity.window.decorView).filterIsInstance<TextView>().map { it.text.toString() }.toList()
        assertTrue("「关于」页应已显示", texts.isNotEmpty())
        assertFalse(texts.contains(activity.getString(R.string.update_check)))

        controller.pause().stop().destroy()
    }

    @Test fun homeStaysSilentEvenWithASavedUpstreamRelease() {
        val application = RuntimeEnvironment.getApplication()
        UpdateAvailability.save(
            application,
            UpdateRelease(
                tagName = "v99.0.0",
                apkName = "DiPlay-99.0.0.apk",
                apkUrl = "https://example.com/DiPlay.apk",
                checksumsUrl = "https://example.com/SHA256SUMS.txt",
                releaseNotes = "",
            ),
        )
        val controller = Robolectric.buildActivity(DiPlayActivity::class.java).setup()
        val activity = controller.get()
        ReflectionHelpers.setField(activity, "page", "home")
        ReflectionHelpers.callInstanceMethod<Unit>(activity, "render")

        val texts = descendants(activity.window.decorView).filterIsInstance<TextView>().map { it.text.toString() }.toList()
        assertTrue("首页应已显示", texts.contains(activity.getString(R.string.settings)))
        assertFalse(texts.contains(activity.getString(R.string.update_available_home)))

        controller.pause().stop().destroy()
        UpdateAvailability.clearAllForTest(application)
    }

    private fun descendants(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (i in 0 until view.childCount) yieldAll(descendants(view.getChildAt(i)))
    }
}
