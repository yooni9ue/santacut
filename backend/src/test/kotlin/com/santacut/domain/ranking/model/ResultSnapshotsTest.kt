package com.santacut.domain.ranking.model

import com.santacut.domain.analysis.model.RepeatedSubmission
import com.santacut.domain.analysis.model.RepeatedSubmissions
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ResultSnapshotsTest {
    private val eta = Instant.parse("2026-12-25T00:03:00Z")
    private val computedAt = Instant.parse("2026-12-01T00:00:00Z")

    @Test
    fun `비었는지 알려 준다`() {
        assertTrue(ResultSnapshots(emptyList()).isEmpty())
        assertFalse(ResultSnapshots(listOf(snapshot("a"))).isEmpty())
    }

    @Test
    fun `밖으로 넘긴 목록을 바꿔도 원래 목록은 그대로다`() {
        val snapshots = ResultSnapshots(listOf(snapshot("a")))
        val copy = snapshots.toList().toMutableList()
        copy.clear()
        assertEquals(listOf("a"), snapshots.toList().map { it.id })
    }

    @Test
    fun `같은 제출로 빠진 평가에는 남긴 줄과 같은 순위의 숨은 스냅숏을 더하고 남긴 줄이 없으면 만들지 않는다`() {
        val kept = ResultSnapshot("kept", "user-later", "assessment-later", 2, 3, eta, computedAt, tied = true)
        val repeated = RepeatedSubmissions(
            listOf(RepeatedSubmission("user-earlier", "assessment-earlier", "assessment-later"), RepeatedSubmission("user-lost", "assessment-lost", "missing")),
        )

        val merged = ResultSnapshots(listOf(kept)).plusMerged(repeated).toList()

        assertEquals(2, merged.size)
        val hidden = merged.last()
        assertEquals("user-earlier", hidden.userId)
        assertEquals("assessment-earlier", hidden.assessmentId)
        assertEquals(listOf(2, 3), listOf(hidden.rank, hidden.deliverySequence))
        assertTrue(hidden.tied)
        assertEquals("kept", hidden.mergedInto)
        assertNull(kept.mergedInto)
    }

    private fun snapshot(id: String): ResultSnapshot =
        ResultSnapshot(id, "user-$id", "assessment-$id", 1, 1, eta, computedAt)
}
