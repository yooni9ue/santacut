package com.santacut.presentation.roast.controller

import com.santacut.IntegrationTest
import com.santacut.TestDossiers
import com.santacut.TestParticipants.REGION_CODE
import com.santacut.TestParticipants.uniqueNickname
import com.santacut.application.participant.command.RegisterParticipantCommand
import com.santacut.application.participant.facade.ParticipantFacade
import com.santacut.domain.analysis.model.AnalysisEvents
import com.santacut.domain.analysis.model.AnalysisScope
import com.santacut.domain.analysis.model.AnalysisJob
import com.santacut.domain.analysis.model.AnalysisPayload
import com.santacut.domain.analysis.model.AnalysisSubmission
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.EarnedBadges
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.IdempotencyKey
import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.Score
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.analysis.model.ScoredAssessment
import com.santacut.domain.analysis.model.SpeakerCount
import com.santacut.domain.analysis.model.SpeakerCounts
import com.santacut.domain.analysis.service.AssessmentService
import com.santacut.domain.dossier.model.DossierDraft
import com.santacut.domain.dossier.model.VolumeStats
import com.santacut.domain.dossier.service.DossierService
import com.santacut.domain.ranking.service.RankingService
import com.santacut.domain.roast.model.RoastDraft
import com.santacut.domain.roast.model.ReportPart
import com.santacut.domain.roast.model.ReportSectionGroup
import com.santacut.domain.roast.model.ReportSectionKind
import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.roast.model.RoastReportQuote
import com.santacut.domain.roast.model.RoastReportSection
import com.santacut.domain.roast.service.RecapReportService
import com.santacut.domain.roast.service.RoastService
import jakarta.servlet.http.Cookie
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.anyOf
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.endsWith
import org.hamcrest.Matchers.everyItem
import org.hamcrest.Matchers.greaterThanOrEqualTo
import org.hamcrest.Matchers.hasItems
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.`in`
import org.hamcrest.Matchers.`is`
import org.hamcrest.Matchers.lessThanOrEqualTo
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.notNullValue
import org.hamcrest.Matchers.nullValue
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.support.TransactionTemplate
import tools.jackson.databind.ObjectMapper
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** GET /v1/me/recap. 문장은 대체 문장으로 저장한 결과라 구조와 서버 숫자만 본다. */
@IntegrationTest
class RecapApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val participantFacade: ParticipantFacade,
    private val assessmentService: AssessmentService,
    private val roastService: RoastService,
    private val recapReportService: RecapReportService,
    private val dossierService: DossierService,
    private val objectMapper: ObjectMapper,
    private val rankingService: RankingService,
    private val transactionTemplate: TransactionTemplate,
    private val clock: Clock,
) {
    @Test
    fun `선물 결과는 이유, 깎인 말, 판정, 결론 순서의 9대16 카드 덱과 서버 숫자를 돌려준다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = true)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.skin").value("GIFT"))
            .andExpect(jsonPath("$.share_text").value(allOf(startsWith("산타가 내 단톡방 다 읽고도 "), endsWith("점 줌. 이게 인성이다. 너도 까봐. #산타컷 #굴뚝프리패스"))))
            .andExpect(jsonPath("$.share_text_mild").doesNotExist())
            .andExpect(jsonPath("$.cards[0].kind").value("REASON"))
            .andExpect(jsonPath("$.cards[-2:].kind", contains("VERDICT", "CONCLUSION")))
            .andExpect(jsonPath("$.cards[*].kind", everyItem(not(`is`("CUTLINE")))))
            .andExpect(jsonPath("$.cards.length()").value(allOf(greaterThanOrEqualTo(MIN_CARDS), lessThanOrEqualTo(MAX_CARDS))))
            .andExpect(jsonPath("$.cards[*].kind", everyItem(not(`is`("KEEP")))))
            .andExpect(jsonPath("$.cards[*].width", everyItem(`is`(1080))))
            .andExpect(jsonPath("$.cards[*].height", everyItem(`is`(1920))))
            .andExpect(jsonPath("$.cards[-2].verdict").value("착한 아이"))
            .andExpect(jsonPath("$.cards[-2].cut").value(65))
            .andExpect(jsonPath("$.cards[-2].grade").value("굴뚝 프리패스"))
            .andExpect(jsonPath("$.cards[-2].cut_distance").value(startsWith("+")))
            .andExpect(jsonPath("$.cards[-2].verdict_line").isString)
            .andExpect(jsonPath("$.cards[-2].verdict_mild").doesNotExist())
            .andExpect(jsonPath("$.cards[-2].stamp_mild").doesNotExist())
            .andExpect(jsonPath("$.cards[-2].teaser").value("착한 짓과 나쁜 짓을 달아 봤어요"))
            .andExpect(jsonPath("$.cards[-2].bands.length()").value(6))
            .andExpect(jsonPath("$.cards[-2].band_position").value(0))
            .andExpect(jsonPath("$.cards[-2].delivery_note").value(nullValue()))
            .andExpect(jsonPath("$.cards[0].chip_text").isString)
            .andExpect(jsonPath("$.cards[0].label").value(endsWith("상")))
            .andExpect(jsonPath("$.cards[0].kicker").value(startsWith("착한 짓")))
            .andExpect(jsonPath("$.cards[0].side").value("NICE"))
            .andExpect(jsonPath("$.cards[?(@.kind == 'CUT')].side", everyItem(`is`("NAUGHTY"))))
            .andExpect(jsonPath("$.cards[-1].best_nice.label").value(endsWith("상")))
            .andExpect(jsonPath("$.cards[0].dim_tag").value(nullValue()))
            .andExpect(jsonPath("$.cards[-1:].friend_call", everyItem(`in`(GiftVerdict.friendCallsOf(true, null)))))
            .andExpect(jsonPath("$.cards[-1:].band_tag", contains("굴뚝프리패스")))
    }

    @Test
    fun `회귀 - 참가자가 100명보다 적으면 모든 카드에 순위만 있고 상위 비율은 싣지 않는다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = true)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.ranking_pending").value(false))
            .andExpect(jsonPath("$.recap_pending").value(false))
            .andExpect(jsonPath("$.rank").isNumber)
            .andExpect(jsonPath("$.top_percent").doesNotExist())
            .andExpect(jsonPath("$.cards[*].rank", everyItem(notNullValue())))
            .andExpect(jsonPath("$.cards[0].top_percent").doesNotExist())
            .andExpect(jsonPath("$.cards[-1:].top_percent", everyItem(nullValue())))
    }

    @Test
    fun `모든 카드에 응답과 같은 점수 표시가 있다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = true)

        val body = mockMvc.perform(get(RECAP_PATH).cookie(session)).andReturn().response.contentAsString
        val scoreText = Regex("\"score_text\":\"([^\"]+)\"").find(body)?.groupValues?.get(1)
        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(jsonPath("$.cards[*].score_text", everyItem(`is`(scoreText))))
    }

    @Test
    fun `컷 아래 결과는 살아남은 말(착한 짓), 깎인 말(나쁜 짓), 판정, 결론 순서이고 도착 시각 대신 배송 한 줄이 있다`() {
        val session = participantWithResult(COAL_SCORES, withRoast = true)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.skin").value("COAL"))
            .andExpect(jsonPath("$.share_text").value("산타가 내 단톡방 다 읽더니 대기만성형이래. 크게 될 상이라는데 그게 언제냐. 너도 읽혀 봐. #산타컷 #대기만성형"))
            .andExpect(jsonPath("$.cards[-2].verdict").value("내년 유망주"))
            .andExpect(jsonPath("$.cards[-2].passed").value(false))
            .andExpect(jsonPath("$.cards[-2].grade").value("대기만성형"))
            .andExpect(jsonPath("$.cards[-2].delivery_eta").value(nullValue()))
            .andExpect(jsonPath("$.cards[-2].delivery_note").value("선물은 내년 크리스마스로 예약됨"))
            .andExpect(jsonPath("$.cards[0].kind").value("KEEP"))
            .andExpect(jsonPath("$.cards[0].side").value("NICE"))
            .andExpect(jsonPath("$.cards[0].kicker").value("착한 짓"))
            .andExpect(jsonPath("$.cards[-3:].kind", contains("CUT", "VERDICT", "CONCLUSION")))
            .andExpect(jsonPath("$.cards[?(@.kind == 'CUT')].kicker", everyItem(startsWith("나쁜 짓"))))
            .andExpect(jsonPath("$.cards[*].kind", everyItem(not(`is`("REASON")))))
            .andExpect(jsonPath("$.cards[-1:].friend_call", everyItem(`in`(GiftVerdict.friendCallsOf(false, null)))))
    }

    @Test
    fun `작가 프롬프트 4판으로 저장한 옛 결과도 500 없이 통계 카드와 대체 결론으로 돌려준다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = false, legacyJson = LEGACY_V4_JSON)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.cards[-2].verdict_line").value("옛 판결 한 줄이다. 선물 명단에 올린다."))
            .andExpect(jsonPath("$.cards[0].kind").value("REASON"))
            .andExpect(jsonPath("$.cards[0].chip_text").value("ㅋ 한 번에 최대 12개"))
            .andExpect(jsonPath("$.cards[0].quote").value(nullValue()))
            .andExpect(jsonPath("$.cards[-2:].kind", contains("VERDICT", "CONCLUSION")))
            .andExpect(jsonPath("$.cards.length()").value(allOf(greaterThanOrEqualTo(MIN_CARDS), lessThanOrEqualTo(MAX_CARDS))))
    }

    @Test
    fun `저장한 팩폭 결과를 읽을 수 없어도 500 없이 구간별 대체 내용으로 돌려준다`() {
        val session = participantWithResult(COAL_SCORES, withRoast = false, legacyJson = "not json")

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.cards.length()").value(COAL_FALLBACK_CARDS))
            .andExpect(jsonPath("$.cards[*].kind", contains("VERDICT", "CONCLUSION")))
    }

    @Test
    fun `이 기능 전 결과라 팩폭 문장이 없으면 404 RECAP_NOT_FOUND다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = false)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("RECAP_NOT_FOUND"))
    }

    @Test
    fun `결과 응답의 recap_available은 최신 결과에 팩폭 문장이 있을 때만 true다`() {
        val withRoast = participantWithResult(GIFT_SCORES, withRoast = true)
        val withoutRoast = participantWithResult(GIFT_SCORES, withRoast = false)

        mockMvc.perform(get(RESULT_PATH).cookie(withRoast)).andExpect(status().isOk).andExpect(jsonPath("$.recap_available").value(true))
        mockMvc.perform(get(RESULT_PATH).cookie(withoutRoast)).andExpect(status().isOk).andExpect(jsonPath("$.recap_available").value(false))
    }

    @Test
    fun `점수가 나온 결과가 아직 없으면 404 RESULT_NOT_FOUND다`() {
        val participant = participantFacade.register(RegisterParticipantCommand(uniqueNickname(), REGION_CODE))

        mockMvc.perform(get(RECAP_PATH).cookie(Cookie(SESSION_COOKIE, participant.sessionToken)))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("RESULT_NOT_FOUND"))
    }

    @Test
    fun `세션 없이 부르면 401이다`() {
        mockMvc.perform(get(RECAP_PATH)).andExpect(status().isUnauthorized)
    }

    @Test
    fun `조서 집계가 있으면 맨 앞에 숫자 카드를 두고 말풍선 수와 최장 연속 일수, 순위를 싣는다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = true, withDossier = true, dossier = BUSY_DOSSIER)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.cards[0].kind").value("NUMBERS"))
            .andExpect(jsonPath("$.cards[0].index").value(0))
            .andExpect(jsonPath("$.cards[0].message_count").value(BUSY_MESSAGES))
            .andExpect(jsonPath("$.cards[0].big_value").value("2,000개"))
            .andExpect(jsonPath("$.cards[0].teaser").value(endsWith("에 보낸 말풍선은…")))
            .andExpect(jsonPath("$.cards[0].comparison").doesNotExist())
            .andExpect(jsonPath("$.cards[0].longest_streak_days").value(greaterThanOrEqualTo(MIN_BUSY_STREAK_DAYS)))
            .andExpect(jsonPath("$.cards[0].streak_line").value(endsWith(" 개근상")))
            .andExpect(jsonPath("$.cards[0].santa_aside").isString)
            .andExpect(jsonPath("$.cards[0].rank").value(notNullValue()))
            .andExpect(jsonPath("$.cards[0].rank_label").isString)
            .andExpect(jsonPath("$.cards[1].kind").value("STAT"))
            .andExpect(jsonPath("$.cards[1].index").value(1))
    }

    @Test
    fun `조서 집계가 있으면 숫자 카드 뒤, 근거 카드 앞에 기록 카드를 서버 값으로 싣고 덱은 열다섯 장을 넘지 않는다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = true, withDossier = true, dossier = BUSY_DOSSIER)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.cards.length()").value(lessThanOrEqualTo(MAX_DECK_CARDS)))
            .andExpect(jsonPath("$.cards[0].kind").value("NUMBERS"))
            .andExpect(jsonPath("$.cards[1].kind").value("STAT"))
            .andExpect(jsonPath("$.cards[1].stat").value(`in`(listOf("TIME", "HABIT", "DAYS", "STYLE"))))
            .andExpect(jsonPath("$.cards[?(@.kind == 'STAT')].teaser", everyItem(endsWith("…"))))
            .andExpect(jsonPath("$.cards[?(@.kind == 'STAT')].big_value", everyItem(notNullValue())))
            .andExpect(jsonPath("$.cards[?(@.kind == 'STAT')].santa_aside", everyItem(notNullValue())))
            .andExpect(jsonPath("$.cards[?(@.kind == 'STAT')].santa_aside", everyItem(notNullValue())))
            .andExpect(jsonPath("$.cards[?(@.kind == 'STAT')].reveal", everyItem(`in`(listOf("COUNT_UP", "SLOT", "FLIP")))))
            .andExpect(jsonPath("$.cards[?(@.kind == 'STAT')].rank_label", everyItem(anyOf(startsWith("전국 "), startsWith("참가자 ")))))
            .andExpect(jsonPath("$.cards[?(@.kind == 'STAT')].metric_key", everyItem(notNullValue())))
            .andExpect(jsonPath("$.cards[?(@.kind == 'VERDICT')].index", everyItem(greaterThanOrEqualTo(2))))
    }

    @Test
    fun `이슈 232 - 값이 빠진 대체 덱과 옛 보고서의 응답 글 어디에도 null이나 undefined 글자가 없다`() {
        val legacy = REPORT.copy(summaryPoints = emptyList(), sections = REPORT.sections.map { section -> section.copy(headline = null, facts = emptyList()) })
        listOf(GIFT_SCORES, COAL_SCORES).forEach { scores ->
            val session = participantWithResult(
                scores, withRoast = false, withDossier = true, dossier = BUSY_DOSSIER, recapPending = true, reportPlanned = true, report = legacy,
            )
            val body = mockMvc.perform(get(RECAP_PATH).cookie(session)).andExpect(status().isOk).andReturn().response.getContentAsString(Charsets.UTF_8)

            assertEquals(emptyList(), JSON_STRING.findAll(body).map(MatchResult::value).filter { text -> NULL_WORDS.any(text::contains) }.toList())
        }
    }

    @Test
    fun `리캡 덱은 착한 짓·나쁜 짓 다음 캐릭터 카드, 미니 컷 표를 실은 판정, 요약 칸을 실은 결론으로 끝나고 컷 표 카드는 없다`() {
        listOf(GIFT_SCORES, COAL_SCORES).forEach { scores ->
            val session = participantWithResult(scores, withRoast = true, withDossier = true, dossier = BUSY_DOSSIER)

            mockMvc.perform(get(RECAP_PATH).cookie(session))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.cards.length()").value(lessThanOrEqualTo(MAX_DECK_CARDS)))
                .andExpect(jsonPath("$.cards[-3:].kind", contains("PERSONA", "VERDICT", "CONCLUSION")))
                .andExpect(jsonPath("$.cards[*].kind", everyItem(not(`is`("CUTLINE")))))
                .andExpect(jsonPath("$.cards[-3].kicker").value("올해의 단톡 캐릭터"))
                .andExpect(jsonPath("$.cards[-3].title").isString)
                .andExpect(jsonPath("$.cards[-3].traits.length()").value(allOf(greaterThanOrEqualTo(1), lessThanOrEqualTo(3))))
                .andExpect(jsonPath("$.cards[-3].archetype_name").isString)
                .andExpect(jsonPath("$.cards[-2].teaser").value("착한 짓과 나쁜 짓을 달아 봤어요"))
                .andExpect(jsonPath("$.cards[-2].bands.length()").value(6))
                .andExpect(jsonPath("$.cards[-2].band_position").isNumber)
                .andExpect(jsonPath("$.cards[-1].highlights[0].label").value("말풍선"))
                .andExpect(jsonPath("$.cards[-1].highlights[0].value").value("2,000개"))
                .andExpect(jsonPath("$.cards[-1].highlights.length()").value(allOf(greaterThanOrEqualTo(2), lessThanOrEqualTo(4))))
                .andExpect(jsonPath("$.cards[?(@.kind in ['REASON', 'CUT', 'KEEP'])].kind", hasSize<String>(allOf(greaterThanOrEqualTo(1), lessThanOrEqualTo(5)))))
                .andExpect(jsonPath("$.cards[?(@.kind in ['REASON', 'CUT', 'KEEP'])].kicker", everyItem(anyOf(startsWith("착한 짓"), startsWith("나쁜 짓")))))
                .andExpect(jsonPath("$.cards[?(@.kind in ['REASON', 'CUT', 'KEEP'])].dim_tag", everyItem(nullValue())))
                .andExpect(jsonPath("$.cards[*].rank_label", everyItem(anyOf(startsWith("전국 "), startsWith("참가자 ")))))
        }
    }

    @Test
    fun `최장 연속 일수를 세기 전 집계 3판 조서도 그대로 읽고 숫자 카드는 연속 한 줄만 비운다`() {
        assertNull(objectMapper.readValue(LEGACY_VOLUME_JSON, VolumeStats::class.java).longestStreakDays)
        val current = TestDossiers.draft(TestDossiers.selves(DOSSIER_TEXTS))
        val legacy = current.copy(statsJson = current.statsJson.replace(Regex(",\"longest_streak_days\":\\d+"), ""))
        assertFalse(legacy.statsJson.contains("longest_streak_days"))
        val session = participantWithResult(GIFT_SCORES, withRoast = true, withDossier = true, dossier = legacy)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.cards[0].kind").value("NUMBERS"))
            .andExpect(jsonPath("$.cards[0].message_count").value(DOSSIER_TEXTS.size))
            .andExpect(jsonPath("$.cards[0].longest_streak_days").value(nullValue()))
            .andExpect(jsonPath("$.cards[0].streak_line").value(nullValue()))
    }

    @Test
    fun `순위가 나온 덱은 숫자·근거·캐릭터·판정·결론 모든 카드에 같은 순위 표시를 싣는다`() {
        listOf(GIFT_SCORES, COAL_SCORES).forEach { scores ->
            val session = participantWithResult(scores, withRoast = true, withDossier = true)

            mockMvc.perform(get(RECAP_PATH).cookie(session))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.ranking_pending").value(false))
                .andExpect(jsonPath("$.cards[?(@.rank_label == null)]").isEmpty)
                .andExpect(jsonPath("$.cards[*].rank_label", everyItem(anyOf(startsWith("전국 "), startsWith("참가자 ")))))
        }
    }

    @Test
    fun `순위 반영 전 덱도 모든 카드에 곧 나올 등수를 순위 표시로 싣는다`() {
        listOf(GIFT_SCORES, COAL_SCORES).forEach { scores ->
            val session = participantWithResult(scores, withRoast = true, withDossier = true, ranked = false)

            mockMvc.perform(get(RECAP_PATH).cookie(session))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.ranking_pending").value(true))
                .andExpect(jsonPath("$.cards[0].kind").value("NUMBERS"))
                .andExpect(jsonPath("$.cards[*].rank_label", everyItem(`is`("곧 나올 등수"))))
                .andExpect(jsonPath("$.cards[*].kind", hasItems("NUMBERS", "PERSONA", "VERDICT", "CONCLUSION")))
        }
    }

    @Test
    fun `작가 문장을 기다리는 동안은 순위가 나왔어도 숫자·기록 카드만 recap_pending과 ranking_pending을 참으로 돌려준다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = false, withDossier = true, recapPending = true)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.recap_pending").value(true))
            .andExpect(jsonPath("$.report_pending").value(false))
            .andExpect(jsonPath("$.ranking_pending").value(true))
            .andExpect(jsonPath("$.rank").isNumber)
            .andExpect(jsonPath("$.cards[0].kind").value("NUMBERS"))
            .andExpect(jsonPath("$.cards[0].index").value(0))
            .andExpect(jsonPath("$.cards[*].kind", everyItem(`in`(listOf("NUMBERS", "STAT")))))
    }

    @Test
    fun `작가 문장을 기다리는 결과도 조서 집계가 없으면 빈 덱 대신 판정 카드 한 장을 돌려준다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = false, recapPending = true)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.recap_pending").value(true))
            .andExpect(jsonPath("$.cards.length()").value(1))
            .andExpect(jsonPath("$.cards[0].kind").value("VERDICT"))
    }

    @Test
    fun `저장한 장문 보고서는 report로 여섯 절과 인용을 snake_case로 싣고 카드는 그대로 둔다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = false, withDossier = true, recapPending = true, reportPlanned = true, report = REPORT)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.recap_pending").value(false))
            .andExpect(jsonPath("$.report_pending").value(false))
            .andExpect(jsonPath("$.report.title").value(REPORT.title))
            .andExpect(jsonPath("$.report.lead").value(REPORT.summary))
            .andExpect(jsonPath("$.report.sections.length()").value(ReportSectionKind.entries.size))
            .andExpect(jsonPath("$.report.sections[*].key", contains(*ReportSectionKind.keys().toTypedArray())))
            .andExpect(jsonPath("$.report.sections[0].heading").value("1. 산타의 판결"))
            .andExpect(jsonPath("$.report.summary_points", contains(*REPORT.summaryPoints.toTypedArray())))
            .andExpect(jsonPath("$.report.sections[0].headline").value(REPORT_HEADLINE))
            .andExpect(jsonPath("$.report.sections[0].facts", contains(REPORT_FACT)))
            .andExpect(jsonPath("$.report.sections[3].paragraphs.length()").value(2))
            .andExpect(jsonPath("$.report.sections[3].quotes[0].text").value(SCENE_QUOTE))
            .andExpect(jsonPath("$.report.sections[3].quotes[0].note").value(SCENE_NOTE))
            .andExpect(jsonPath("$.report.sections[3].quotes[0].speaker").value(RoastReportQuote.SELF_SPEAKER))
            .andExpect(jsonPath("$.report.sections[3].quotes[0].sent_at").value(SCENE_SENT_AT))
            .andExpect(jsonPath("$.report.sections[3].quotes[1].speaker").value(nullValue()))
            .andExpect(jsonPath("$.report.sections[3].quotes[1].sent_at").value(nullValue()))
            .andExpect(jsonPath("$.report.sections[0].quotes.length()").value(0))
            .andExpect(jsonPath("$.cards[-2:].kind", contains("VERDICT", "CONCLUSION")))
    }

    @Test
    fun `4판 전에 저장한 장문 보고서는 headline이 null이고 facts와 summary_points가 빈 배열이다`() {
        val legacy = REPORT.copy(summaryPoints = emptyList(), sections = REPORT.sections.map { section -> section.copy(headline = null, facts = emptyList()) })
        val session = participantWithResult(GIFT_SCORES, withRoast = false, withDossier = true, recapPending = true, reportPlanned = true, report = legacy)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.report.lead").value(REPORT.summary))
            .andExpect(jsonPath("$.report.summary_points.length()").value(0))
            .andExpect(jsonPath("$.report.sections[0].headline").value(nullValue()))
            .andExpect(jsonPath("$.report.sections[0].facts.length()").value(0))
    }

    @Test
    fun `작가 문장이 오고 장문 보고서만 기다리는 동안은 완성 덱을 주고 report_pending과 ranking_pending만 참이며, 보고서가 없는 결과는 report 없이 카드만 준다`() {
        val waiting = participantWithResult(GIFT_SCORES, withRoast = false, withDossier = true, recapPending = true, reportPlanned = true)
        val plain = participantWithResult(GIFT_SCORES, withRoast = true, withDossier = true)

        mockMvc.perform(get(RECAP_PATH).cookie(waiting))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.recap_pending").value(false))
            .andExpect(jsonPath("$.report_pending").value(true))
            .andExpect(jsonPath("$.ranking_pending").value(true))
            .andExpect(jsonPath("$.report").doesNotExist())
            .andExpect(jsonPath("$.cards[-2:].kind", contains("VERDICT", "CONCLUSION")))
        mockMvc.perform(get(RECAP_PATH).cookie(plain))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.recap_pending").value(false))
            .andExpect(jsonPath("$.report_pending").value(false))
            .andExpect(jsonPath("$.ranking_pending").value(false))
            .andExpect(jsonPath("$.report").doesNotExist())
    }

    @Test
    fun `2026-12-14 - 장문 보고서를 부르지 않은 결과는 report가 없고 report_pending이 거짓, report_sections_pending이 빈 배열이며 report_ms가 null이다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = true, withDossier = true)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.recap_pending").value(false))
            .andExpect(jsonPath("$.report").doesNotExist())
            .andExpect(jsonPath("$.report_pending").value(false))
            .andExpect(jsonPath("$.report_sections_pending.length()").value(0))
            .andExpect(jsonPath("$.timing.scored_ms").isNumber)
            .andExpect(jsonPath("$.timing.report_ms").value(nullValue()))
            .andExpect(jsonPath("$.cards[-2:].kind", contains("VERDICT", "CONCLUSION")))
    }

    @Test
    fun `판결 묶음만 끝났으면 report_pending이 참인 채로 끝난 절만 report로 싣고 남은 절 key를 report_sections_pending으로 준다`() {
        val lead = REPORT.copy(sections = REPORT.sections.filter { section -> section.key in ReportSectionGroup.LEAD.keys() })
        val session = participantWithResult(
            GIFT_SCORES, withRoast = false, withDossier = true, recapPending = true, reportPlanned = true, part = ReportPart(ReportSectionGroup.LEAD, lead),
        )

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.report_pending").value(true))
            .andExpect(jsonPath("$.ranking_pending").value(true))
            .andExpect(jsonPath("$.report.title").value(REPORT.title))
            .andExpect(jsonPath("$.report.sections[*].key", contains("ruling", "scores")))
            .andExpect(jsonPath("$.report_sections_pending", contains("nice", "naughty", "scenes", "advice")))
    }

    @Test
    fun `판결 묶음 전에 끝난 묶음은 보이지 않고 모든 절이 쓰는 중이며, 보고서를 다 쓰면 report_sections_pending이 빈 배열이다`() {
        val deeds = REPORT.copy(title = "", summary = "", summaryPoints = emptyList(), sections = REPORT.sections.filter { section -> section.key in ReportSectionGroup.DEEDS.keys() })
        val early = participantWithResult(
            GIFT_SCORES, withRoast = false, withDossier = true, recapPending = true, reportPlanned = true, part = ReportPart(ReportSectionGroup.DEEDS, deeds),
        )
        val done = participantWithResult(GIFT_SCORES, withRoast = false, withDossier = true, recapPending = true, reportPlanned = true, report = REPORT)

        mockMvc.perform(get(RECAP_PATH).cookie(early))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.report_pending").value(true))
            .andExpect(jsonPath("$.report").doesNotExist())
            .andExpect(jsonPath("$.report_sections_pending", contains("ruling", "scenes", "scores", "advice")))
        mockMvc.perform(get(RECAP_PATH).cookie(done))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.report_pending").value(false))
            .andExpect(jsonPath("$.report_sections_pending.length()").value(0))
    }

    /**
     * 항목 점수 [scores]로 평가와 순위를 저장한 참가자의 세션. [withRoast]면 그 평가의 팩폭 결과(대체 문장)도 저장한다.
     * [legacyJson]이 있으면 그 JSON을 옛 작가 프롬프트(4판) 결과로 저장한다.
     * [withDossier]면 조서 [dossier]도 저장하고, [ranked]가 거짓이면 순위를 다시 계산하지 않아 순위 반영 전 상태로 둔다.
     * [recapPending]이면 팩폭 결과를 작가 문장을 기다리는 대체 문장 결과로 저장한다. [reportPlanned]면 장문 보고서도 기다리게 저장하고,
     * 그때 작가 문장은 반영해 둔다(보고서만 남은 상태). [report]가 있으면 그 보고서를 반영하고, [part]가 있으면 그 묶음만 반영한다.
     */
    @Test
    fun `2026-12-10 - 분석 범위와 점수·지표 기준을 싣고 근거 부족 항목을 뺀 총점의 바꾼 전후와 순위 모집단을 밝힌다`() {
        val tally = TestDossiers.tally(TestDossiers.selves(DOSSIER_TEXTS)).withScope(SCOPE)
        val session = participantWithResult(
            listOf(80, 90, 55, 60), withRoast = true, withDossier = true, dossier = tally.toDraft(objectMapper.writeValueAsString(tally.stats)),
            lowConfidence = LowConfidenceDimensions(listOf(ScoreDimension.RESPECTFUL_COMMUNICATION)), excludeLowConfidence = true,
        )

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.scope.file_message_count").value(10_909))
            .andExpect(jsonPath("$.scope.file_first_date").value("2019-04-01"))
            .andExpect(jsonPath("$.scope.file_last_date").value("2026-12-07"))
            .andExpect(jsonPath("$.scope.period_start").value("2026-01-01"))
            .andExpect(jsonPath("$.scope.analyzed_message_count").value(880))
            .andExpect(jsonPath("$.scope.speaker_counts[0].speaker").value("본인"))
            .andExpect(jsonPath("$.scope.speaker_counts[0].count").value(244))
            .andExpect(jsonPath("$.scope.speaker_counts[2].speaker").value("상대2"))
            .andExpect(jsonPath("$.scope.speaker_counts[2].count").value(184))
            .andExpect(jsonPath("$.scope.sampled").value(false))
            .andExpect(jsonPath("$.scope.first_message_at").value("2026-01-16 21:13"))
            .andExpect(jsonPath("$.scope.last_message_at").value("2026-12-07 14:38"))
            .andExpect(jsonPath("$.phrase_facts[?(@.phrase == '진짜')].count", contains(40)))
            .andExpect(jsonPath("$.phrase_facts[?(@.phrase == '진짜')].first_at", contains("03-02 10:00")))
            .andExpect(jsonPath("$.definitions.score_formula.version").value("EXCLUDE_LOW_CONFIDENCE"))
            .andExpect(jsonPath("$.definitions.score_formula.total_hundredths").value(7800))
            .andExpect(jsonPath("$.definitions.score_formula.total_before_hundredths").value(7225))
            .andExpect(jsonPath("$.definitions.score_formula.excluded_dimensions", contains("respectful_communication")))
            .andExpect(jsonPath("$.definitions.items[*].key", hasItems("weights", "score_formula", "cut_line", "burst", "service_rank", "comparison", "delivery")))
            .andExpect(jsonPath("$.definitions.items[?(@.key == 'weights')].text", contains(startsWith("공감 30% · 응원 25% · 존중 25% · 협력 20%. 가중치는 산타컷이 정한 값"))))
            .andExpect(jsonPath("$.definitions.items[?(@.key == 'score_formula')].text", contains(startsWith("근거 부족으로 총점에서 뺀 항목: 존중."))))
            .andExpect(jsonPath("$.definitions.items[?(@.key == 'burst')].text", contains(containsString("3분 안에"))))
            .andExpect(jsonPath("$.definitions.items[?(@.key == 'service_rank')].text", contains(containsString("점수를 받은 참가자"))))
            .andExpect(jsonPath("$.cards[*].rank_label", everyItem(startsWith("참가자 "))))
        mockMvc.perform(get(RESULT_PATH).cookie(session))
            .andExpect(jsonPath("$.score_hundredths").value(7800))
            .andExpect(jsonPath("$.score_formula.version").value("EXCLUDE_LOW_CONFIDENCE"))
            .andExpect(jsonPath("$.score_formula.total_before_hundredths").value(7225))
            .andExpect(jsonPath("$.low_confidence_dimensions", contains("respectful_communication")))
    }

    @Test
    fun `2026-12-10 - 분석 범위를 세기 전 결과는 scope가 없고 옛 공식으로 낸 총점이라 밝힌다`() {
        val session = participantWithResult(GIFT_SCORES, withRoast = true, withDossier = true)

        mockMvc.perform(get(RECAP_PATH).cookie(session))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.scope").doesNotExist())
            .andExpect(jsonPath("$.definitions.score_formula.version").value("ALL_DIMENSIONS"))
            .andExpect(jsonPath("$.definitions.score_formula.total_before_hundredths").doesNotExist())
            .andExpect(jsonPath("$.definitions.items[?(@.key == 'score_formula')].text", contains(startsWith("이 결과는 네 항목을 모두 합산한 예전 공식"))))
        mockMvc.perform(get(RESULT_PATH).cookie(session))
            .andExpect(jsonPath("$.score_formula.version").value("ALL_DIMENSIONS"))
            .andExpect(jsonPath("$.score_formula.excluded_dimensions", hasSize<Any>(0)))
    }

    private fun participantWithResult(
        scores: List<Int>,
        withRoast: Boolean,
        legacyJson: String? = null,
        withDossier: Boolean = false,
        ranked: Boolean = true,
        dossier: DossierDraft = TestDossiers.draft(TestDossiers.selves(DOSSIER_TEXTS)),
        recapPending: Boolean = false,
        reportPlanned: Boolean = false,
        report: RoastReport? = null,
        part: ReportPart? = null,
        lowConfidence: LowConfidenceDimensions = LowConfidenceDimensions.NONE,
        excludeLowConfidence: Boolean = false,
    ): Cookie {
        val participant = participantFacade.register(RegisterParticipantCommand(uniqueNickname(), REGION_CODE))
        val now = clock.instant()
        val job = AnalysisJob.enqueue(participant.id, IdempotencyKey.from("key-" + UUID.randomUUID()), EMPTY_SUBMISSION, AnalysisPayload("{}"), now)
        val score = Score.shrunk(scores.map { BigDecimal(it) }, lowConfidence, null, excludeLowConfidence = excludeLowConfidence)
        transactionTemplate.executeWithoutResult {
            val assessment = assessmentService.record(job, ScoredAssessment(score, 1, null, EarnedBadges(emptyList())), now)
            val fallback = roastService.fallbackDraft(score.hundredths, score.components, dossier, 0)
            if (withRoast) roastService.record(assessment, fallback, now)
            if (recapPending) roastService.recordPending(assessment, fallback, now, reportPlanned)
            if (reportPlanned) roastService.complete(assessment.id, fallback)
            if (report != null) recapReportService.complete(assessment.id, report)
            if (part != null) recapReportService.applyPart(assessment.id, part)
            if (withDossier) dossierService.record(assessment, dossier, now)
            if (legacyJson != null) roastService.record(assessment, RoastDraft(legacyJson, LEGACY_PROMPT_VERSION, LEGACY_MODEL), now)
            if (ranked) rankingService.rebuild(now)
        }
        return Cookie(SESSION_COOKIE, participant.sessionToken)
    }

    companion object {
        private const val RECAP_PATH = "/v1/me/recap"

        /** 응답 JSON의 문자열 값(키 포함). 값이 null인 필드(`"line":null`)는 문자열이 아니라 잡히지 않는다. */
        private val JSON_STRING = Regex("\"(?:[^\"\\\\]|\\\\.)*\"")
        private val NULL_WORDS = listOf("null", "undefined")
        private const val RESULT_PATH = "/v1/me/result"
        private const val SESSION_COOKIE = "sc_session"
        private val GIFT_SCORES = listOf(99, 99, 99, 99)
        private val COAL_SCORES = listOf(5, 5, 5, 5)
        private val EMPTY_SUBMISSION = AnalysisSubmission(DataSource.KAKAO, AnalysisEvents(emptyList()))
        private val DOSSIER_TEXTS = List(40) { "진짜 ㅋㅋㅋ 고마워" }

        /** 오너 보고 파일(2019~2026 카카오톡)과 같은 모양의 분석 범위(합성 값). */
        private val SCOPE = AnalysisScope(
            10_909, LocalDate.of(2019, 4, 1), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 7), 880, 244, false, 880, 244,
            SpeakerCounts(listOf(SpeakerCount("본인", 244), SpeakerCount("상대1", 452), SpeakerCount("상대2", 184))),
            LocalDateTime.of(2026, 1, 16, 21, 13), LocalDateTime.of(2026, 12, 7, 14, 38),
        )
        private const val BUSY_MESSAGES = 2_000
        private const val MAX_DECK_CARDS = 15

        /** 30분 간격 2,000개는 3월 2일부터 40일 넘게 하루도 빠짐없이 이어져 개근상 줄이 나온다. 방 집계가 없어 비교 문구는 없다(기준 분포와 견주지 않는다, 2026-12-10). */
        private const val MIN_BUSY_STREAK_DAYS = 30
        private const val BUSY_INTERVAL_MINUTES = 30L
        private val BUSY_DOSSIER = TestDossiers.draft(TestDossiers.selves(List(BUSY_MESSAGES) { "진짜 ㅋㅋㅋ 고마워" }, BUSY_INTERVAL_MINUTES))

        /** 최장 연속 일수를 세기 전(집계 3판, 2026-12-02 전)에 저장한 volume 꼴(합성 예시). */
        private const val LEGACY_VOLUME_JSON =
            "{\"message_count\":40,\"text_count\":40,\"char_count\":400,\"active_days\":2,\"busiest_day\":{\"count\":24,\"month\":3}}"
        private const val MIN_CARDS = 3

        /** 18차: 석탄 대체 덱의 깎인 말·살아남은 말 항목 점수 카드는 못 한 것을 짚는 카드라 싣지 않아 판정·결론 두 장이다. */
        private const val COAL_FALLBACK_CARDS = 2
        private const val MAX_CARDS = 15
        private const val LEGACY_PROMPT_VERSION = 4
        private const val LEGACY_MODEL = "legacy-model"
        private const val SCENE_QUOTE = "이번 주 금요일 다 모여"
        private const val SCENE_SENT_AT = "2026-03-14 21:05"
        private const val SCENE_NOTE = "3월, 모임 날짜를 정하던 중"
        private const val REPORT_HEADLINE = "이분은 밤 11시에 방을 깨웁니다"
        private const val REPORT_FACT = "밤 11시 말풍선 349개"

        /** 검증을 통과해 저장된 꼴의 장문 보고서(합성 예시). 여섯 절이고 주요 장면은 인용 하나에 문단 하나다. */
        private val REPORT = RoastReport(
            "밤 11시의 소집 담당자 분석 보고서", "총점 99.00점입니다. 밤 11시에 가장 많이 말합니다.",
            ReportSectionKind.entries.map { kind ->
                val quotes = if (kind == ReportSectionKind.SCENES) listOf(RoastReportQuote(SCENE_QUOTE, SCENE_NOTE, RoastReportQuote.SELF_SPEAKER, SCENE_SENT_AT), RoastReportQuote("고마워 진짜", null)) else emptyList()
                RoastReportSection(kind.key, kind.heading, listOf("${kind.key} 첫 문단.", "${kind.key} 둘째 문단."), quotes, REPORT_HEADLINE, listOf(REPORT_FACT))
            },
            listOf("총점 99.00점입니다.", "밤 11시에 가장 많이 말합니다."),
        )

        /** 작가 프롬프트 4판 결과 꼴(합성 예시). 칭호·담백 판결·짝·쪽지·줄거리가 있고 근거·결론은 없다. */
        private val LEGACY_V4_JSON = """
            {"verdict":"gift","title":{"text":"옛 칭호","source":"AI"},
            "verdict_line":{"text":"옛 판결 한 줄이다. 선물 명단에 올린다.","source":"AI"},
            "verdict_mild":{"text":"옛 담백 판결이다.","source":"AI"},
            "pairs":[{"fact_key":"laugh_max_run","roast":"옛 놀림","flip":"근데 옛 뒤집기","source":"AI","chip":{"label":"ㅋ 한 번에 최대","value":"12개"}},
            {"fact_key":"generic","roast":"일반 놀림","flip":"근데 일반 뒤집기","source":"FALLBACK"}],
            "letter":{"text":"옛 쪽지","source":"AI"},
            "story":[{"act":1,"line":"봄. 옛 줄거리.","source":"AI"}]}
        """.trimIndent()
    }
}
