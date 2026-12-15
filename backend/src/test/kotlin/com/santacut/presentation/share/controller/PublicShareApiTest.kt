package com.santacut.presentation.share.controller

import com.jayway.jsonpath.JsonPath
import com.santacut.IntegrationTest
import com.santacut.TestCsrf.withCsrf
import com.santacut.TestDossiers
import com.santacut.TestParticipants.REGION_CODE
import com.santacut.TestParticipants.uniqueNickname
import com.santacut.application.participant.command.RegisterParticipantCommand
import com.santacut.application.participant.facade.ParticipantFacade
import com.santacut.domain.analysis.model.AnalysisEvents
import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.AnalysisPayload
import com.santacut.domain.analysis.model.AnalysisSubmission
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.EarnedBadges
import com.santacut.domain.analysis.model.IdempotencyKey
import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.Score
import com.santacut.domain.analysis.model.ScoredAssessment
import com.santacut.domain.analysis.service.AssessmentService
import com.santacut.domain.ranking.service.RankingService
import com.santacut.domain.roast.service.RoastService
import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.support.TransactionTemplate
import java.math.BigDecimal
import java.time.Clock
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GET /v1/public/shares/{token}: 프론트 공개 결과 화면이 읽는 공유 당시 결과와 개인정보를 거른 카드 덱. */
@IntegrationTest
class PublicShareApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val participantFacade: ParticipantFacade,
    private val assessmentService: AssessmentService,
    private val roastService: RoastService,
    private val rankingService: RankingService,
    private val transactionTemplate: TransactionTemplate,
    private val jdbcTemplate: JdbcTemplate,
    private val clock: Clock,
) {
    @Test
    fun `로그인 없이 공유 당시 결과와 저장한 카드를 같은 순서로 snake_case JSON으로 준다`() {
        val token = createShare(participantWithResult(withRoast = true))
        val stored = assertNotNullJson(token)

        val body = publicOf(token)

        assertEquals(JsonPath.read<List<String>>(stored, "$.cards[*].kind"), JsonPath.read<List<String>>(body, "$.cards[*].kind"))
        assertEquals(JsonPath.read<String>(stored, "$.skin"), JsonPath.read<String>(body, "$.skin"))
        assertTrue(JsonPath.read<List<String>>(body, "$.cards[*].score_text").isNotEmpty())
        assertTrue(Regex("\\d{4}-\\d{2}-\\d{2}").matches(JsonPath.read<String>(body, "$.eta_date")))
        assertTrue(JsonPath.read<String>(body, "$.eta").contains("T"))
        assertTrue(JsonPath.read<Int>(body, "$.participant_count") > 0)
        assertTrue(JsonPath.read<String>(body, "$.image_url").endsWith("/s/$token/image.png"))
    }

    @Test
    fun `공개 결과에는 상대 말, 조서 문장, 고르지 않은 한마디가 없다`() {
        val token = createShare(participantWithResult(withRoast = true))

        val body = publicOf(token)

        listOf(SELF_SECRET, PARTNER_SECRET, "delivery_eta", "deliveryEta").forEach { secret ->
            assertFalse(body.contains(secret), "공개 결과에 나오면 안 되는 문자열: $secret")
        }
        assertEquals(null, JsonPath.read<String?>(body, "$.quote"))
    }

    @Test
    fun `심판 덱 카드는 구조 값을 snake_case로 싣고 도착 표시는 날짜만 남긴다`() {
        val token = createShare(participantWithResult(withRoast = true))
        jdbcTemplate.update("UPDATE shares SET recap_json = ? WHERE token = ?", JUDGMENT_DECK, token)

        val body = publicOf(token)

        assertEquals(listOf("SCORE_BREAKDOWN", "GIFT_SENTENCE", "GROUP_TABLE"), JsonPath.read<List<String>>(body, "$.cards[*].kind"))
        assertEquals(30, JsonPath.read<Int>(body, "$.cards[0].items[0].weight"))
        assertEquals(0, BigDecimal("82.00").compareTo(BigDecimal(JsonPath.read<Any>(body, "$.cards[0].items[0].score").toString())))
        assertEquals("12월 25일", JsonPath.read<String>(body, "$.cards[1].delivery_label"))
        assertFalse(JsonPath.read<Map<String, Any>>(body, "$.cards[1]").toString().contains("2:24"), "카드에 분까지 찍힌 도착 표시가 남았습니다.")
        assertEquals(true, JsonPath.read<Boolean>(body, "$.cards[2].rows[0].is_self"))
        assertEquals("상대1", JsonPath.read<String>(body, "$.cards[2].rows[1].speaker"))
    }

    @Test
    fun `카드 덱이 없거나 1판 덱인 링크는 카드 없이 요약 값만 준다`() {
        val token = createShare(participantWithResult(withRoast = false))
        val oldToken = createShare(participantWithResult(withRoast = true))
        jdbcTemplate.update("UPDATE shares SET recap_json = ? WHERE token = ?", """{"version":1,"skin":"GIFT","cards":[]}""", oldToken)

        listOf(token, oldToken).forEach { shared ->
            val body = publicOf(shared)
            assertEquals(null, JsonPath.read<Any?>(body, "$.cards"))
            assertEquals(null, JsonPath.read<Any?>(body, "$.skin"))
            assertTrue(JsonPath.read<String>(body, "$.score_text").isNotBlank())
        }
    }

    @Test
    fun `없거나 취소된 링크는 JSON 404다`() {
        mockMvc.perform(get("$PUBLIC_PATH/${"a".repeat(TOKEN_LENGTH)}").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("SHARE_NOT_FOUND"))
    }

    private fun publicOf(token: String): String = mockMvc.perform(get("$PUBLIC_PATH/$token").accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk)
        .andExpect(header().string(HttpHeaders.CACHE_CONTROL, NO_STORE))
        .andReturn().response.getContentAsString(Charsets.UTF_8)

    private fun createShare(session: Cookie): String {
        val body = mockMvc.perform(withCsrf(mockMvc, post(SHARES_PATH).cookie(session))).andExpect(status().isOk).andReturn().response.contentAsString
        return JsonPath.read(body, "$.token")
    }

    private fun assertNotNullJson(token: String): String =
        requireNotNull(jdbcTemplate.queryForObject("SELECT recap_json FROM shares WHERE token = ?", String::class.java, token))

    /** 평가와 순위를 저장한 참가자의 세션. [withRoast]면 그 평가의 팩폭 결과(대체 문장)도 저장한다. */
    private fun participantWithResult(withRoast: Boolean): Cookie {
        val participant = participantFacade.register(RegisterParticipantCommand(uniqueNickname(), REGION_CODE))
        val now = clock.instant()
        val job = AnalysisJob.enqueue(participant.id, IdempotencyKey.from("key-" + UUID.randomUUID()), EMPTY_SUBMISSION, AnalysisPayload("{}"), now)
        val score = Score.shrunk(SCORES.map { BigDecimal(it) }, LowConfidenceDimensions.NONE, null)
        val dossier = TestDossiers.draft(TestDossiers.selves(DOSSIER_TEXTS) + PARTNER_MESSAGES)
        transactionTemplate.executeWithoutResult {
            val assessment = assessmentService.record(job, ScoredAssessment(score, 1, null, EarnedBadges(emptyList())), now)
            if (withRoast) roastService.record(assessment, roastService.fallbackDraft(score.hundredths, score.components, dossier, 0), now)
            rankingService.rebuild(now)
        }
        return Cookie(SESSION_COOKIE, participant.sessionToken)
    }

    companion object {
        private const val PUBLIC_PATH = "/v1/public/shares"
        private const val SHARES_PATH = "/v1/shares"
        private const val SESSION_COOKIE = "sc_session"
        private const val NO_STORE = "no-store"
        private const val TOKEN_LENGTH = 43
        private val SCORES = listOf(90, 90, 90, 90)
        private val EMPTY_SUBMISSION = AnalysisSubmission(DataSource.KAKAO, AnalysisEvents(emptyList()))
        private const val SELF_SECRET = "조서비공개문장4b1d"
        private const val PARTNER_SECRET = "상대고유발언6e8a"
        private const val PARTNER_MESSAGE_COUNT = 20
        private const val PARTNER_OFFSET_MINUTES = 30L
        private const val MINUTES_APART = 60L
        private val DOSSIER_TEXTS = List(40) { "진짜 ㅋㅋㅋ 고마워 $SELF_SECRET" }
        private val PARTNER_MESSAGES = List(PARTNER_MESSAGE_COUNT) { index ->
            TestDossiers.partner(TestDossiers.START.plusMinutes(PARTNER_OFFSET_MINUTES + index * MINUTES_APART), "$PARTNER_SECRET 고마워")
        }

        /** 카드 내용 21판으로 저장한 심판 덱 세 장(점수 내역, 선고, 단체 판정표). 선고 카드의 도착 표시는 분까지 찍혀 있다. */
        private val JUDGMENT_DECK = """
            {"version":2,"skin":"GIFT","revision":21,"cards":[
            {"index":0,"kind":"SCORE_BREAKDOWN","scoreText":"70.63","title":"70.63","cutDistance":"+5.63","formula":"식","weightSum":100,
             "items":[{"name":"공감","score":82.00,"weight":30,"contribution":24.60}],"details":["공감 82.00 × 30","식"]},
            {"index":1,"kind":"GIFT_SENTENCE","scoreText":"70.63","title":"한정판 장갑","line":"선고","giftEligible":true,"passed":true,
             "deliveryLabel":"12월 25일 새벽 2:24","details":["12월 25일 새벽 2:24"]},
            {"index":2,"kind":"GROUP_TABLE","scoreText":"70.63","title":"2명","basis":"근거",
             "rows":[{"speaker":"본인","verdictWord":"착한 아이","scoreText":"70.63","typeTitle":"총대","isSelf":true},
                     {"speaker":"상대1","verdictWord":"나쁜 아이","scoreText":"간이 60점","typeTitle":"올빼미","isSelf":false}]}
            ]}
        """.trimIndent()
    }
}
