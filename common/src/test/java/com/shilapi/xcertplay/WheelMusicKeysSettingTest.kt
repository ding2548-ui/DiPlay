package com.shilapi.xcertplay

import android.content.Context
import com.shilapi.xcertplay.airplay.AirPlayConfig
import com.shilapi.xcertplay.airplay.AirPlayDisplayConfig
import com.shilapi.xcertplay.airplay.AirPlayIdentity
import com.shilapi.xcertplay.airplay.AirPlayMediaHandler
import com.shilapi.xcertplay.airplay.AirPlaySessionListener
import com.shilapi.xcertplay.airplay.PairingStore
import com.shilapi.xcertplay.hud.BydOutputSettings
import com.shilapi.xcertplay.transport.Iap2IdentificationConfig
import com.shilapi.xcertplay.orchestration.CarPlayController
import com.shilapi.xcertplay.orchestration.CarPlayRuntimeConfig
import com.shilapi.xcertplay.orchestration.MfiTarget
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The driver's switch that keeps the wheel's music keys on the car's own player. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
class WheelMusicKeysSettingTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val reports = mutableListOf<String>()
    private val controller = CarPlayController(context,
        CarPlayRuntimeConfig(mfiTarget = MfiTarget.LOCAL,
            identification = Iap2IdentificationConfig("test", "test", "test", "test", "1", "1", 3)),
        AirPlayConfig("test", "02:00:00:00:00:02", "02:00:00:00:00:01", "1", AirPlayDisplayConfig(800, 480)),
        AirPlayIdentity.generate(), PairingStore(), object : AirPlaySessionListener {}, object : AirPlayMediaHandler {}, {})

    @After fun tearDown() {
        LeapmotorMediaKeys.onDiagnostic = null
        LeapmotorMediaKeys.detach(controller)
        controller.close()
    }

    @Test fun theSwitchSurvivesClearingLearnedKeys() {
        assertTrue(WheelLearningStore.musicKeysEnabled(context))
        WheelLearningStore.setMusicKeysEnabled(context, false)
        WheelLearningStore.clear(context)
        assertFalse(WheelLearningStore.musicKeysEnabled(context))
    }

    @Test fun aWheelPressReachesCarPlayOnlyWhileTheSwitchIsOn() {
        LeapmotorMediaKeys.onDiagnostic = { reports.add(it) }
        LeapmotorMediaKeys.attach(context, controller)
        LeapmotorMediaKeys.dispatch("nextOne", "test")
        assertTrue(reports.toString(), reports.any { it.contains("nextOne -> CarPlay") })
        reports.clear()
        WheelLearningStore.setMusicKeysEnabled(context, false)
        LeapmotorMediaKeys.dispatch("preOne", "test")
        assertTrue(reports.toString(), reports.any { it.contains("music keys off") })
        assertFalse(reports.toString(), reports.any { it.contains("-> CarPlay") })
    }

    @Test fun videoWhileParkedIsOffUntilChosen() {
        assertFalse(BydOutputSettings.videoWhileParked(context))
    }
}
