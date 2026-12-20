package com.ryaneid.atlascraft.nativev2.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupGrantLeasesTest {
    @Test fun defersRevocationUntilAllWritersFinishIncludingDuplicateClose() {
        val grants = BackupGrantLeases()
        val released = mutableListOf<String>()
        fun drain() = grants.drain(setOf("old", "idle"), "new") { released.add(it); true }
        val a = grants.acquire("old")
        val b = grants.acquire("old")
        val retire = drain()
        assertEquals(setOf("old"), retire)
        assertEquals(listOf("idle"), released)
        a.close()
        a.close()
        assertEquals(setOf("old"), grants.drain(retire, "new") { released.add(it); true })
        b.close()
        assertEquals(emptySet<String>(), grants.drain(retire, "new") { released.add(it); true })
        assertEquals(listOf("idle", "old"), released)
    }

    @Test fun selectingTheOldTreeAgainCancelsItsRetirement() {
        val grants = BackupGrantLeases()
        val active = grants.acquire("A")
        val released = mutableListOf<String>()
        val retired = grants.drain(setOf("A"), "B") { released.add(it); true }
        assertEquals(setOf("A"), retired)
        assertEquals(emptySet<String>(), grants.drain(retired, "A") { released.add(it); true })
        active.close()
        assertEquals(emptyList<String>(), released)
    }

    @Test fun failedWriterKeepsGrantThroughStagingCleanup() {
        val grants = BackupGrantLeases()
        val releaseOrder = mutableListOf<String>()
        val lease = grants.acquire("A")
        val retired = setOf("A")
        try {
            throw java.io.IOException("synthetic provider error")
        } catch (_: java.io.IOException) {
            assertEquals(retired, grants.drain(retired, null) { releaseOrder.add("revoke"); true })
        } finally {
            releaseOrder.add("cleanup")
            lease.close()
        }
        assertEquals(emptySet<String>(), grants.drain(retired, null) { releaseOrder.add("revoke"); true })
        assertEquals(listOf("cleanup", "revoke"), releaseOrder)
    }

    @Test fun failedReleaseStaysPendingAndCanFinishAfterProcessRestart() {
        val pending = BackupGrantLeases().drain(setOf("A"), null) { false }
        assertEquals(setOf("A"), pending)
        val completed = mutableListOf<String>()
        assertEquals(emptySet<String>(), BackupGrantLeases().drain(pending, null) { completed.add(it); true })
        assertEquals(listOf("A"), completed)
    }
}
