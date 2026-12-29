package io.github.aedev.flow.utils

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DetectContentCountryTest {
    @Test
    fun `the SIM country wins over the network and the locale`() {
        assertThat(detectContentCountry("id", "sg", "US")).isEqualTo("ID")
    }

    @Test
    fun `without a SIM the network and then the locale decide`() {
        assertThat(detectContentCountry("", "sg", "US")).isEqualTo("SG")
        assertThat(detectContentCountry(null, null, "ID")).isEqualTo("ID")
    }

    @Test
    fun `US is the answer only when nothing names a country`() {
        assertThat(detectContentCountry("", null, "419")).isEqualTo("US")
    }
}
