package com.ryaneid.atlascraft.nativev2.ui

import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpeditionEntryTest {
    @Test fun absentUnreadableAndWrongFormatPackDoNotPassPreflight() {
        assertFalse(hasExpeditionPackHeader { throw FileNotFoundException() })
        assertFalse(hasExpeditionPackHeader {
            object : ByteArrayInputStream(byteArrayOf()) {
                override fun read(): Int = throw IOException("read failed")
            }
        })
        listOf("", "GDP", "PK\u0003\u0004", "gdpc").forEach { header ->
            assertFalse(hasExpeditionPackHeader { header.byteInputStream() })
        }
    }

    @Test fun packPreflightOnlyReadsMagicAndClosesStream() {
        var reads = 0
        var closed = false
        assertTrue(hasExpeditionPackHeader {
            object : ByteArrayInputStream("GDPC-not-a-full-pack".encodeToByteArray()) {
                override fun read(): Int {
                    reads++
                    return super.read()
                }
                override fun close() {
                    closed = true
                    super.close()
                }
            }
        })
        assertEquals(4, reads)
        assertTrue(closed)
    }

    @Test fun regionalIdsUseThePrivateRendererContractWithoutNormalization() {
        listOf("heritage-1", "heritage-28", "rivers-c703ffe1ee35", "a".repeat(90))
            .forEach { id -> assertTrue(id, isValidRegionalSiteId(id)) }
        listOf("", "a".repeat(91), "Heritage-1", " heritage-1", "heritage-1\n",
            "heritage_1", "heritage/1", "--site=heritage-1")
            .forEach { id -> assertFalse(id, isValidRegionalSiteId(id)) }
    }

    @Test fun allAuthoredPlaceRoutesKeepTheirStableRendererKeys() {
        val keys = listOf("range", "everest", "nile", "dubai", "hagia", "baalbek", "london",
            "paris", "antarctica", "kilauea", "rainier")
        assertEquals(keys, ExpeditionDestination.entries.map { it.key })
        ExpeditionDestination.entries.forEach { destination ->
            assertEquals(destination, geographicExpedition("place-${destination.key}"))
        }
        assertNull(geographicExpedition("place-regional"))
    }
}
