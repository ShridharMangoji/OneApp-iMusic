package com.example

import com.example.core.audio.AudioModeController
import com.example.core.audio.BassProcessor
import com.example.core.audio.EqualizerProcessor
import com.example.core.audio.HRTFProcessor
import com.example.core.media.LrcParser
import com.example.domain.model.AudioMode
import com.example.domain.model.EqPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AudioDspEngineTest {

    @Test
    fun modeControllerCrossfadesSmoothlyWithoutInstantJump() {
        val controller = AudioModeController()
        controller.setSampleRate(44100)
        assertEquals(1f, controller.w2d, 0.001f)
        assertEquals(0f, controller.w8d, 0.001f)

        controller.targetMode = AudioMode.BINAURAL_8D
        repeat(500) { controller.stepWeights() }
        // Mid-transition both weights should be strictly between 0 and 1
        assertTrue(controller.w2d > 0.01f && controller.w2d < 0.99f)
        assertTrue(controller.w8d > 0.01f && controller.w8d < 0.99f)

        repeat(4000) { controller.stepWeights() }
        assertEquals(0f, controller.w2d, 0.001f)
        assertEquals(1f, controller.w8d, 0.001f)
    }

    @Test
    fun hrtfBinauralProducesDistinctChannelCuesForLeftVsRightAzimuth() {
        val hrtf = HRTFProcessor()
        hrtf.setSampleRate(44100)
        val outLeft = FloatArray(2)
        val outRight = FloatArray(2)

        // Feed steady tone positioned strongly to the RIGHT (+PI/2)
        repeat(2000) {
            val s = kotlin.math.sin(2.0 * Math.PI * 1000.0 * it / 44100.0).toFloat() * 0.5f
            hrtf.processBinaural(s, s, (Math.PI / 2.0).toFloat(), 1.0f, 0.2f, 0.0f, outRight)
        }
        hrtf.reset()
        repeat(2000) {
            val s = kotlin.math.sin(2.0 * Math.PI * 1000.0 * it / 44100.0).toFloat() * 0.5f
            hrtf.processBinaural(s, s, (-Math.PI / 2.0).toFloat(), 1.0f, 0.2f, 0.0f, outLeft)
        }

        // Right-panned azimuth should favor right ear output; left should favor left
        assertTrue("Expected right/left cues to differ", abs(outRight[1] - outRight[0]) > 0.01f)
        assertTrue("Expected left/right cues to mirror", abs(outLeft[0] - outLeft[1]) > 0.01f)
    }

    @Test
    fun equalizerAndClippingGuardStayBounded() {
        val eq = EqualizerProcessor()
        val bass = BassProcessor()
        eq.setSampleRate(44100)
        bass.setSampleRate(44100)
        eq.update(true, false, EqPreset.DANCE.gains5, EqPreset.DANCE.gains10)
        bass.update(1.0f, 1.0f)

        val eqOut = FloatArray(2)
        val bassOut = FloatArray(2)
        repeat(1000) {
            eq.processFrame(0.95f, -0.95f, eqOut)
            bass.processFrame(eqOut[0], eqOut[1], bassOut)
            val guarded = bass.applyClippingGuard(bassOut[0])
            assertTrue("Output must never clip above 1.0", abs(guarded) <= 1.0f)
        }
    }

    @Test
    fun lrcParserReadsSynchronizedTimestamps() {
        val lrc = """
            [00:04.50] Neon lights across the city
            [00:12.00] Feel the 8D rhythm move
        """.trimIndent()
        assertTrue(LrcParser.looksLikeLrc(lrc))
        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals(4500L, parsed[0].timeMs)
        assertEquals("Feel the 8D rhythm move", parsed[1].text)
    }
}
