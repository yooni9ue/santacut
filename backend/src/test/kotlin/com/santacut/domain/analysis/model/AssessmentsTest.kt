package com.santacut.domain.analysis.model

import com.santacut.domain.global.model.Coordinate
import com.santacut.domain.participant.model.Participant
import com.santacut.domain.participant.model.Participants
import com.santacut.domain.participant.model.Region
import com.santacut.domain.participant.model.Regions
import com.santacut.domain.ranking.model.RankingEntries
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AssessmentsTest {
    private val region = Region("KR-11-110", "종로구", 37.5729, 126.9794)
    private val origin = Coordinate(37.5252, 126.9253)
    private val deliveryStart = ZonedDateTime.of(2026, 12, 25, 0, 0, 0, 0, ZoneId.of("Asia/Seoul"))
    private val assessedAt = Instant.parse("2026-11-01T00:00:00Z")

    @Test
    fun `참가자와 지역이 모두 있는 평가를 점수 높은 순으로 줄 세운다`() {
        val assessments = Assessments(listOf(assessment("low", 7000), assessment("high", 9000)))
        val entries = assessments.toRankingEntries(
            Participants(listOf(participant("low", region.code), participant("high", region.code))),
            Regions(listOf(region)),
        )
        assertEquals(listOf("high", "low"), userIdsOf(entries))
    }

    @Test
    fun `참가자가 없거나 참가자의 지역이 없는 평가는 빠진다`() {
        val assessments = Assessments(listOf(assessment("kept", 9000), assessment("ghost", 8000), assessment("lost", 7000)))
        val entries = assessments.toRankingEntries(
            Participants(listOf(participant("kept", region.code), participant("lost", "KR-00-000"))),
            Regions(listOf(region)),
        )
        assertEquals(listOf("kept"), userIdsOf(entries))
    }

    @Test
    fun `평가가 없으면 순위 후보도 없다`() {
        val entries = Assessments(emptyList()).toRankingEntries(Participants(emptyList()), Regions(emptyList()))
        assertTrue(userIdsOf(entries).isEmpty())
    }

    @Test
    fun `같은 채점 입력의 평가는 닉네임이 달라도 가장 최근 하나만 순위 후보로 남고 해시를 모르는 평가는 그대로다`() {
        val earlier = assessment("earlier", 6926)
        val later = Assessment("assessment-later", "later", DataSource.KAKAO, 7063, "판정", "한마디", "[]", assessedAt.plusSeconds(60))
        val other = assessment("other", 8000)
        val digests = AssessmentDigests(listOf(AssessmentDigest(earlier.id, SAME_FILE, "요청1"), AssessmentDigest(later.id, SAME_FILE, "요청2")))

        val entries = Assessments(listOf(earlier, later, other)).withoutRepeatedSubmissions(digests).toRankingEntries(
            Participants(listOf(participant("earlier", region.code), participant("later", region.code), participant("other", region.code))),
            Regions(listOf(region)),
        )

        assertEquals(listOf("other", "later"), userIdsOf(entries))
    }

    @Test
    fun `파서 판이 바뀌어 채점 입력 해시가 달라도 같은 원본 요청 해시면 닉네임이 달라도 가장 최근 하나만 순위 후보로 남는다`() {
        val beforeParserFix = assessment("현시기", 6926)
        val afterParserFix = Assessment("assessment-현시기1", "현시기1", DataSource.KAKAO, 7063, "판정", "한마디", "[]", assessedAt.plusSeconds(60))
        val other = assessment("other", 8000)
        val digests = AssessmentDigests(
            listOf(
                AssessmentDigest(beforeParserFix.id, "파서 고치기 전 채점 입력", SAME_UPLOAD),
                AssessmentDigest(afterParserFix.id, "파서 고친 뒤 채점 입력", SAME_UPLOAD),
                AssessmentDigest(other.id, "다른 채점 입력", "다른 원본"),
            ),
        )

        val kept = Assessments(listOf(beforeParserFix, afterParserFix, other)).withoutRepeatedSubmissions(digests)
        val repeated = Assessments(listOf(beforeParserFix, afterParserFix, other)).repeatedSubmissions(digests).toList()

        assertEquals(listOf("other", "현시기1"), userIdsOf(kept.toRankingEntries(participantsOf("현시기", "현시기1", "other"), Regions(listOf(region)))))
        assertEquals(listOf(RepeatedSubmission("현시기", beforeParserFix.id, afterParserFix.id)), repeated)
    }

    @Test
    fun `요청 해시로 이어진 평가와 채점 입력 해시로 이어진 평가는 한 제출로 묶고 채점 입력 해시가 없는 평가도 요청 해시로 묶는다`() {
        val first = assessment("first", 6000)
        val second = Assessment("assessment-second", "second", DataSource.KAKAO, 6100, "판정", "한마디", "[]", assessedAt.plusSeconds(60))
        val third = Assessment("assessment-third", "third", DataSource.KAKAO, 6200, "판정", "한마디", "[]", assessedAt.plusSeconds(120))
        val digests = AssessmentDigests(
            listOf(
                AssessmentDigest(first.id, null, SAME_UPLOAD),
                AssessmentDigest(second.id, SAME_FILE, SAME_UPLOAD),
                AssessmentDigest(third.id, SAME_FILE, "다시 내보낸 같은 대화"),
            ),
        )

        val keys = listOf(first, second, third).map(digests::submissionKeyOf).toSet()

        assertEquals(1, keys.size)
    }

    private fun participantsOf(vararg userIds: String): Participants = Participants(userIds.map { userId -> participant(userId, region.code) })

    private fun userIdsOf(entries: RankingEntries): List<String> =
        entries.toSnapshots(origin, deliveryStart, assessedAt, DELIVERY_DAYS).toList().map { it.userId }

    private fun assessment(userId: String, score: Int): Assessment =
        Assessment("assessment-$userId", userId, DataSource.KAKAO, score, "판정", "한마디", "[]", assessedAt)

    private fun participant(userId: String, regionCode: String): Participant =
        Participant(userId, userId, userId, regionCode, assessedAt)

    companion object {
        private const val DELIVERY_DAYS = 7
        private const val SAME_FILE = "같은 파일·같은 본인 이름"
        private const val SAME_UPLOAD = "같은 원본 바이트·같은 본인 이름"
    }
}
