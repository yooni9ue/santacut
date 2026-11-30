package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 11차(작가 프롬프트 15판) 구조 고침: 떨어뜨리는 규칙과 벌점 규칙 나누기, 필드마다 후보 고르기, 14판 응답 그대로 읽기, 9차 규칙 충돌(판정 한 줄 구체 낱말,
 * 친구 금지어, 대표 칩과 대표 사실 칩), 시각 말, 다른 말풍선 엮기, 횟수 적은 칩, 말풍선 낱말 대체 문장, 닳은 끝말 대체 문장.
 */
class RecapRound10Test {
    private val rules = TestRoasts.catalog.rules
    private val fallback = TestRoasts.catalog.fallback
    private val mapper = TestRoasts.mapper

    private val sweet = briefOf(
        GIFT, listOf(metric(KIND, 33.0, 99.0), phrase("hwaiting", "화이팅", "18번"), phrase("gomawo", "고마워", "53번")),
        listOf("고마워 자기 진짜 최고야", "자기도 오늘 하루 화이팅이야", "포폴부터 모의면접까지 다 고마워 진심으로", "새벽에 약봉투 챙겨 줘서 고마워"),
        RoastSlots(2, 0, 0), quotes = listOf("화이팅", "고마워"), kinds = TestRoasts.dossier.kinds, transcript = true, partners = 1,
        times = listOf(NOON, NOON, NOON, LocalDateTime.of(2026, 5, 2, 2, 10)),
    )

    @Test
    fun `사실·안전 사유는 떨어뜨리고 맛 사유는 벌점만 쌓는다`() {
        listOf("숫자 표현(세 개)", "이름 의심(민수)", "목록 밖 인용(가자)", "말풍선 베낌(포폴부터)", "외모·성별 단정어(훈남, 놀림은 행동에만 한다)",
            "칩이 말하지 않는 시간대(새벽)", "칩 횟수가 받쳐 주지 않는 잦음 낱말(연발)", "다른 구간의 표현(넌 남아)", "본인 말투다(내가, 산타가 이 사람에게 하는 말로 쓴다)",
            "글자 수 50자(12~45자)", "JSON으로 읽을 수 없다", "말풍선이 칩과 맞지 않는다(물음표가 든 말풍선만)", "line: 칭찬을 뒤집는 말풍선(근데)은 reason·keep 근거로 쓰지 않는다")
            .forEach { reason -> assertEquals(RoastSeverity.HARD, RoastSeverity.of(reason), reason) }
        listOf("판정 한 줄이 구간·판정만 되읽는다(이 사람 버릇이나 입버릇을 한 낱말 넣어 찌른다)", "line: 일반론(말풍선·칩과 겹치는 낱말이 없다)",
            "label: 라벨이 말풍선을 그대로 옮겼다(고마워)", "line: 끝이 밋밋하다(명사나 따옴표로 끝내지 말고 찌른다)", "title: 칭호 끝말 금지(왕)",
            "title: 칭호가 조금 길다(9자, 8자 안으로 줄인다)", "덱에서 같은 밈 틀(딸깍)을 다시 썼다(틀마다 덱에 한 번만 쓴다)", "line: 다른 말풍선의 일을 한 장면에 엮었다(고기국수·축하)")
            .forEach { reason -> assertEquals(RoastSeverity.SOFT, RoastSeverity.of(reason), reason) }
        assertTrue(RoastCheck("verdict_line", listOf("line: 일반론(말풍선·칩과 겹치는 낱말이 없다)")).passed)
        assertFalse(RoastCheck("verdict_line", listOf("숫자 표현(세 개)")).passed)
        assertEquals(1, RoastCheck("verdict_line", listOf("숫자 표현(세 개)", "line: 일반론(말풍선·칩과 겹치는 낱말이 없다)")).penalty())
    }

    @Test
    fun `후보 가운데 떨어지지 않는 것, 그다음 벌점이 적은 것, 그다음 앞 후보를 고른다`() {
        val review = RoastReview.of(responseOf(verdicts = listOf("화이팅 세 번에 선물 확정.", "올해 선물 확정.", "약봉투 챙긴 화이팅, 선물 확정.")), sweet, rules, mapper)

        assertEquals("약봉투 챙긴 화이팅, 선물 확정.", checkNotNull(review.output).verdictLine)
        assertTrue(review.checks.passed(RoastChecks.VERDICT_LINE_FIELD))
        val tied = RoastReview.of(responseOf(verdicts = listOf("약봉투 챙긴 화이팅, 선물 확정.", "모의면접 챙긴 화이팅, 선물 확정.")), sweet, rules, mapper)
        assertEquals("약봉투 챙긴 화이팅, 선물 확정.", checkNotNull(tied.output).verdictLine)
    }

    @Test
    fun `근거 카드는 라벨과 한 줄 후보 짝 가운데 떨어지지 않는 짝을 고른다`() {
        val review = RoastReview.of(
            responseOf(lines = listOf("화이팅 세 번 보냄. 받는 쪽 할 일이 응원 답장 쓰느라 밀림.", "첫마디부터 화이팅 보내고 시작했음. 받는 쪽 할 일이 응원 답장 쓰느라 밀림.")),
            sweet, rules, mapper,
        )

        assertEquals("첫마디부터 화이팅 보내고 시작했음. 받는 쪽 할 일이 응원 답장 쓰느라 밀림.", checkNotNull(review.output).evidence.toList().first().line)
        assertTrue(review.checks.passed(EvidenceDrafts.fieldOf(0)), review.checks.toList().toString())
    }

    @Test
    fun `14판처럼 문장 필드를 한 문자열로 낸 응답도 그대로 읽고 검증한다`() {
        val legacy = """{"verdict_line":"약봉투 챙긴 화이팅, 선물 확정.","evidence":[{"kind":"reason","line_id":2,"chip_key":"phrase_hwaiting","label":"응원배송상",""" +
            """"line":"첫마디부터 화이팅 보내고 시작했음. 받는 쪽 할 일이 응원 답장 쓰느라 밀림."}],""" +
            """"conclusion":{"title":"응원 배송러","hero_line_id":3,"hero_chip_key":"phrase_gomawo","final_line":"약봉투까지 챙긴 응원단, 선물 확정.","santa_memo":"화이팅 배달은 산타가 수첩에 따로 적어 둠."}}"""
        val review = RoastReview.of(legacy, sweet, rules, mapper)
        val output = checkNotNull(review.output)

        assertEquals("약봉투 챙긴 화이팅, 선물 확정.", output.verdictLine)
        assertEquals("응원배송상", output.evidence.toList().single().label)
        assertEquals("응원 배송러", output.conclusion.title)
        assertTrue(review.checks.passed(RoastChecks.VERDICT_LINE_FIELD))
        assertEquals(listOf("가", "나"), RoastJson.textsOf(mapper.readTree("""{"x":"가","x_options":["가","나",""]}"""), "x"))
    }

    @Test
    fun `판정 한 줄은 버릇 낱말 대신 대화 속 구체 낱말만 넣어도 구간만 되읽은 것이 아니다`() {
        val concrete = TextProblems.of("약봉투 들고 선물 확정.", RoastTextKind.VERDICT_LINE, sweet, rules).toList()
        val bare = TextProblems.of("올해 선물 확정.", RoastTextKind.VERDICT_LINE, sweet, rules).toList()

        assertFalse(concrete.any { reason -> "구간·판정만" in reason }, concrete.toString())
        assertTrue(bare.any { reason -> "구간·판정만" in reason }, bare.toString())
    }

    @Test
    fun `친구 같은 흔한 말은 금지어가 아니고 재심 같은 판정 번복 말은 그대로 막는다`() {
        listOf("친구", "모두", "우리", "남들", "추억").forEach { word -> assertNull(rules.bannedIn("모임 $word 챙김."), word) }
        assertNotNull(rules.bannedIn("재심 요청함."))
        assertNotNull(rules.bannedIn("모임 상대 챙김."), "작가 프롬프트 17판(12차)부터 '상대'는 카드 문장에 쓰지 않는다")
    }

    @Test
    fun `새벽에 보낸 말풍선을 짚은 새벽 시각 말은 숫자로 떨어지지 않고 받쳐 주지 않는 시각은 떨어진다`() {
        val night = EvidenceDraft(REASON, 4, KIND, "약봉투배달상", "새벽 두 시에 약봉투 챙겨 준 고마움 전함. 잠은 산타가 대신 자는 중.").problems(sweet, rules)
        val noon = EvidenceDraft(REASON, 1, KIND, "칭찬배송상", "새벽 두 시에 자기 최고야 보냄. 잠은 산타가 대신 자는 중.").problems(sweet, rules)

        assertFalse(night.any { reason -> "숫자 표현" in reason }, night.toString())
        assertTrue(noon.any { reason -> "숫자 표현" in reason }, noon.toString())
        assertEquals(2, sweet.hourOfLine(4))
    }

    @Test
    fun `칭호가 상한을 조금 넘기면 벌점이고 많이 넘기면 떨어진다`() {
        assertEquals(RoastSeverity.SOFT, RoastSeverity.of(checkNotNull(RoastTextKind.TITLE.lengthProblemOf("화이팅배송전문가"+"님"))))
        assertEquals(RoastSeverity.HARD, RoastSeverity.of(checkNotNull(RoastTextKind.TITLE.lengthProblemOf("화이팅 배송 전문 담당자님"))))
    }

    @Test
    fun `다른 말풍선의 구체 낱말을 한 장면으로 엮으면 벌점이다`() {
        val joined = EvidenceDraft(REASON, 3, "phrase_gomawo", "감사정산상", "모의면접 끝나자 약봉투까지 챙겨 줌. 감사 정산하다 통장 털릴 지경임.").problems(sweet, rules)

        assertTrue(joined.any { reason -> EvidenceDraft.JOINED in reason }, joined.toString())
        assertTrue(joined.filter { reason -> EvidenceDraft.JOINED in reason }.none(RoastSeverity::isHard))
    }

    @Test
    fun `작가 입력 칩 후보는 붙여도 되는 줄 번호와 횟수 적은 칩 표시를 싣는다`() {
        val few = briefOf(GIFT, listOf(phrase("chukhahae", "축하", "4번"), metric(KIND, 16.0, 99.0)), listOf("헐 축하해 진짜", "고마워 수고했어"), RoastSlots(1, 0, 0),
            kinds = TestRoasts.dossier.kinds, transcript = true)
        val chips = few.input().chips.toList()

        assertEquals(listOf(1), chips.first { chip -> chip.chipKey == "phrase_chukhahae" }.lines)
        assertEquals(true, chips.first { chip -> chip.chipKey == "phrase_chukhahae" }.lowCount)
        assertNull(chips.first { chip -> chip.chipKey == KIND }.lowCount)
    }

    @Test
    fun `대표 사실 칩에 맞는 줄이 있으면 대표 본인 말 칩도 그 칩이다`() {
        val roaster = briefOf(
            GIFT, listOf(metric(KIND, 16.0, 99.0), metric(LAUGH, 1.2, 82.0), phrase("mwoim", "뭐임", "38번"), phrase("nodap", "노답", "27번")),
            listOf("생일 축하한다고 전해줘 단톡 막내", "와 이 자신감 뭐임 인정 ㅋㅋ", "400장 중에 고른 게 이거면 노답", "노답 꿈이네 ㅋㅋㅋ"),
            RoastSlots(3, 1, 0), quotes = listOf("뭐임", "노답"), kinds = TestRoasts.dossier.kinds, transcript = true, partners = 9,
        )

        assertEquals(roaster.signatureKey(), roaster.heroKey())
    }

    @Test
    fun `말풍선을 붙인 대체 카드는 그 말풍선의 구체 낱말로 놀리고 닳은 끝말 틀은 대체 문장에 쓰지 않는다`() {
        val card = RoastEvidence(EvidenceKind.CUT, 3, "phrase_gomawo", null, "포폴부터 모의면접까지 다 고마워 진심으로", "감사과속상", "고마워 소리가 많음. 귀가 닳음.", RoastSource.FALLBACK)
        val line = sweet.withQuoteWords(RoastEvidences(listOf(card)), fallback, rules).toList().single().line

        assertTrue(line.startsWith("포폴") || line.startsWith("모의면접"), line)
        assertTrue(rules.isWornIn("아뇨아뇨아뇨, 바지만 살짝 걸렸음.") && rules.isWornIn("티~원, 선물 싣고 출발함."))
        assertTrue(fallback.allBandTexts().none(rules::isWornIn), fallback.allBandTexts().toString())
        assertTrue(fallback.allTexts().none { text -> "덩치" in text })
    }

    @Test
    fun `횟수 적은 칩은 깎인 말 대체 카드로 쓰지 않는다`() {
        val few = briefOf(COAL, listOf(phrase("heol", "헐", "3번"), metric(KIND, 16.0, 99.0)), listOf("헐 대박 진짜", "고마워 수고했어"), RoastSlots(0, 1, 1),
            kinds = TestRoasts.dossier.kinds, transcript = true)

        assertTrue(few.fallbackEvidence(fallback).toList().none { card -> card.kind == EvidenceKind.CUT && card.chipKey == "phrase_heol" })
    }

    private fun responseOf(
        verdicts: List<String> = listOf("약봉투 챙긴 화이팅, 선물 확정."),
        lines: List<String> = listOf("첫마디부터 화이팅 보내고 시작했음. 받는 쪽 할 일이 응원 답장 쓰느라 밀림."),
    ): String = mapper.writeValueAsString(
        mapOf(
            "verdict_line_options" to verdicts,
            "evidence" to listOf(
                mapOf("kind" to REASON, "line_id" to 2, "chip_key" to "phrase_hwaiting", "label_options" to listOf("응원배송상"), "line_options" to lines),
            ),
            "conclusion" to mapOf(
                "title_options" to listOf("응원 배송러"), "hero_line_id" to 3, "hero_chip_key" to "phrase_gomawo",
                "final_line_options" to listOf("약봉투까지 챙긴 응원단, 선물 확정."), "santa_memo_options" to listOf("화이팅 배달은 산타가 수첩에 따로 적어 둠."),
            ),
        ),
    )

    companion object {
        private const val GIFT = 7600
        private const val COAL = 4200
        private const val KIND = "kind_words_density"
        private const val LAUGH = "laugh_density"
        private const val REASON = "reason"
        private val NOON: LocalDateTime = LocalDateTime.of(2026, 3, 4, 12, 0)
    }
}
