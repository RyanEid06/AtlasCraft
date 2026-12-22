package com.ryaneid.atlascraft.nativev2.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class RendererLaunchGateTest {
    @Test
    fun waitsForTheOldRendererAndCoalescesDuplicateTap() {
        val fixture = Fixture()
        fixture.rendererRunning = true
        fixture.request()
        fixture.request()
        fixture.advance(600)
        assertEquals(0, fixture.opens)
        fixture.rendererRunning = false
        fixture.advance(60)
        assertEquals(1, fixture.opens)
        assertEquals(0, fixture.timeouts)
    }

    @Test
    fun deadProcessLaunchesImmediatelyButASecondQuickTapDoesNot() {
        val fixture = Fixture()
        fixture.request()
        fixture.request()
        fixture.advance(300)
        fixture.request()
        assertEquals(1, fixture.opens)
    }

    @Test
    fun userLeavingTheScreenCancelsTheWaitingLaunch() {
        val fixture = Fixture()
        fixture.rendererRunning = true
        fixture.request()
        fixture.visible = false
        fixture.advance(60)
        fixture.rendererRunning = false
        fixture.advance(4_000)
        assertEquals(0, fixture.opens)
        assertEquals(0, fixture.timeouts)
    }

    @Test
    fun boundedWaitFallsBackAndCanBeRetriedAfterTheRendererExits() {
        val fixture = Fixture()
        fixture.rendererRunning = true
        fixture.request()
        fixture.advance(3_000)
        assertEquals(0, fixture.opens)
        assertEquals(1, fixture.timeouts)
        fixture.rendererRunning = false
        fixture.request()
        assertEquals(1, fixture.opens)
        assertEquals(1, fixture.timeouts)
    }

    private class Fixture {
        private var now = 0L
        private val queue = java.util.PriorityQueue<Pair<Long, () -> Unit>>(compareBy { it.first })
        private val gate = RendererLaunchGate({ now }, { delay, block -> queue.add(now + delay to block) })
        var rendererRunning = false
        var visible = true
        var opens = 0
        var timeouts = 0

        fun request() = gate.request({ visible }, { rendererRunning }, { opens++ }, { timeouts++ })

        fun advance(deltaMs: Long) {
            val end = now + deltaMs
            while (queue.isNotEmpty() && queue.peek().first <= end) {
                val (time, block) = queue.remove()
                now = time
                block()
            }
            now = end
        }
    }
}
