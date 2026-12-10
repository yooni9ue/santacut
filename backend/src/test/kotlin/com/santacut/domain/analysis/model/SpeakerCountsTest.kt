package com.santacut.domain.analysis.model

import com.santacut.TestDossiers
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SpeakerCountsTest {
    @Test
    fun `본인을 맨 앞에 두고 상대는 화자 표시 번호 순서로 세며 합은 이벤트 수와 같다`() {
        val speakers = listOf("상대2", null, "상대10", "상대1", null, "상대2")

        val counts = SpeakerCounts.of(speakers)

        assertEquals(
            listOf(SpeakerCount("본인", 2), SpeakerCount("상대1", 1), SpeakerCount("상대2", 2), SpeakerCount("상대10", 1)),
            counts.toList(),
        )
        assertEquals(speakers.size, counts.total())
    }

    @Test
    fun `JSON 배열 하나로 쓰고 다시 읽는다`() {
        val counts = SpeakerCounts.of(listOf(null, "상대"))

        val json = TestDossiers.mapper.writeValueAsString(counts)

        assertEquals("""[{"speaker":"본인","count":1},{"speaker":"상대","count":1}]""", json)
        assertEquals(counts.toList(), TestDossiers.mapper.readValue(json, SpeakerCounts::class.java).toList())
    }
}
