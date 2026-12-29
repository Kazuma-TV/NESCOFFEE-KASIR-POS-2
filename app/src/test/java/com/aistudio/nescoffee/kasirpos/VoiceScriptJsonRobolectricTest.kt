package com.aistudio.nescoffee.kasirpos

import com.aistudio.nescoffee.kasirpos.audio.CustomVoiceToken
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptGenerator
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VoiceScriptJsonRobolectricTest {

    @Test
    fun parseAndSanitizeOverrides_stripsFencesAndBlocksLockedCoreTokens() {
        val raw = """
            ```json
            {
              "pembuka": "Halo QRIS Nescaffee",
              "penutup": "Terima kasih kak!",
              "promo_pagi": "Diskon pagi aktif",
              "masuk": "UBAH_MASUK",
              "rupiah": "DOLLAR",
              "satu": "ONE",
              "seribu": "THOUSAND",
              "juta": "MILLION",
              "tidak_dikenal": "diabaikan"
            }
            ```
        """.trimIndent()

        val result = VoiceScriptGenerator.parseAndSanitizeOverrides(
            rawResponse = raw,
            allowedCustomKeys = setOf("promo_pagi")
        )
        assertTrue(result.isSuccess)
        val map = result.getOrThrow()
        assertEquals("Halo QRIS Nescaffee", map["pembuka"])
        assertEquals("Terima kasih kak!", map["penutup"])
        assertEquals("Diskon pagi aktif", map["promo_pagi"])
        assertFalse(map.containsKey("masuk"))
        assertFalse(map.containsKey("rupiah"))
        assertFalse(map.containsKey("satu"))
        assertFalse(map.containsKey("seribu"))
        assertFalse(map.containsKey("juta"))
        assertFalse(map.containsKey("tidak_dikenal"))
    }

    @Test
    fun buildCombinedPrompt_includesStoreStyleAndCustomTokenWithoutMutatingLocked() {
        val prompt = VoiceScriptGenerator.buildCombinedPrompt(
            style = VoiceScriptStyle.CERIA,
            storeName = "Nescaffee",
            customTokens = listOf(CustomVoiceToken("selamat_pagi", "Selamat pagi", "Pagi kak"))
        )
        assertTrue(prompt.contains("Nescaffee"))
        assertTrue(prompt.contains("Ceria"))
        assertTrue(prompt.contains("pembuka"))
        assertTrue(prompt.contains("penutup"))
        assertTrue(prompt.contains("selamat_pagi"))
        assertTrue(prompt.contains("21 kata angka/mata uang inti"))
    }

    @Test
    fun parseAndSanitizeOverrides_rejectsNonJsonOrOnlyLockedTokens() {
        assertTrue(VoiceScriptGenerator.parseAndSanitizeOverrides("bukan json").isFailure)
        assertTrue(VoiceScriptGenerator.parseAndSanitizeOverrides("""{"masuk":"X","rupiah":"Y"}""").isFailure)
    }
}
