package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 11차 리뷰 고침: 값이 끼어도 무게가 바뀌지 않는 사유 분류, 다른 말풍선 엮기 사유의 로그 가리기, 똑같은 문장 되풀이, 받아 둔 카드와 견준 후보 고르기,
 * 섞인 후보 필드 읽기, 고쳐 쓰기 응답이 받아 둔 필드를 덮지 못하는 것, 고쳐 쓰기 요청 크기, 시각 말의 시 맞추기.
 */
class RecapRound10ReviewTest {
    private val rules = TestRoasts.catalog.rules
    private val mapper = TestRoasts.mapper

    private val sweet = briefOf(
        GIFT, listOf(metric(KIND, 33.0, 99.0), phrase("hwaiting", "화이팅", "18번"), phrase("gomawo", "고마워", "53번")),
        listOf("고마워 자기 진짜 최고야", "자기도 오늘 하루 화이팅이야", "포폴부터 모의면접까지 다 고마워 진심으로", "새벽에 약봉투 챙겨 줘서 고마워", "오늘도 화이팅 점심 꼭 먹어"),
        RoastSlots(2, 0, 0), quotes = listOf("화이팅", "고마워"), kinds = TestRoasts.dossier.kinds, transcript = true, partners = 1,
        times = listOf(NOON, NOON, NOON, LocalDateTime.of(2026, 5, 2, 2, 10), NOON),
    )

    @Test
    fun `사유 값에 벌점 표지가 끼어도 떨어뜨리는 사유는 그대로 떨어뜨린다`() {
        listOf(
            "line: 말풍선 베낌(냥 일반론 아니냐)",
            "목록 밖 인용('일반론')",
            "말풍선을 거의 그대로 옮겼다(일반론 같음, 산타 말로 새로 쓴다)",
            "없는 chip_key(일반론)",
            "모르는 kind(같은 밈 틀)",
            "앞 근거와 같은 chip_key(칭찬 평가)",
            "line: 말풍선 베낌(냥 (일반론",
            "title: 칭호 틀 마지막 한 줄은 실릴 칭호를 그대로 품어야 한다(칭호가 이 사람의 버릇)",
        ).forEach { reason -> assertEquals(RoastSeverity.HARD, RoastSeverity.of(reason), reason) }
        assertEquals("line: 말풍선 베낌", RoastSeverity.templateOf("line: 말풍선 베낌(냥 일반론 아니냐)"))
    }

    @Test
    fun `다른 말풍선 엮기 사유의 대화 낱말은 로그에 남지 않는다`() {
        val checks = RoastChecks(
            listOf(RoastCheck("evidence[0]", listOf("line: 숫자 표현(세 번)", "line: ${EvidenceDraft.JOINED}(모의면접·약봉투, 고른 말풍선 하나의 일만 쓴다)"))),
        )

        val logged = checks.loggedReasons(sweet)

        assertTrue(logged.none { reason -> "모의면접" in reason || "약봉투" in reason }, logged.toString())
        assertTrue(logged.any { reason -> EvidenceDraft.JOINED in reason }, logged.toString())
    }

    @Test
    fun `카드끼리 똑같은 라벨·한 줄과 판정 한 줄·마지막 한 줄·한마디끼리 똑같은 문장은 떨어진다`() {
        val first = EvidenceDraft(REASON, 2, "phrase_hwaiting", "응원배송상", LINE)
        val sameLabel = EvidenceDraft(REASON, 1, KIND, "응원 배송상", "자기 최고야를 인사처럼 건넸음. 듣는 쪽 답장이 길어지는 중.")
        val sameLine = EvidenceDraft(REASON, 1, KIND, "칭찬배송상", LINE.replace(" ", "  "))

        val labelReasons = EvidenceDrafts(listOf(first)).problemsOf(sameLabel, sweet, rules, "", null, emptyList())
        val lineReasons = EvidenceDrafts(listOf(first)).problemsOf(sameLine, sweet, rules, "", null, emptyList())

        assertTrue(labelReasons.any { reason -> "똑같은 라벨" in reason && RoastSeverity.isHard(reason) }, labelReasons.toString())
        assertTrue(lineReasons.any { reason -> "똑같은 한 줄" in reason && RoastSeverity.isHard(reason) }, lineReasons.toString())
        val echo = "약봉투 챙긴 화이팅, 선물 확정."
        val checks = RoastChecks.of(RoastOutput(echo, EvidenceDrafts.EMPTY, ConclusionDraft("응원 배송러", 3, "phrase_gomawo", echo, echo)), sweet, rules)
        assertFalse(checks.passed(ConclusionDraft.FINAL_LINE_FIELD), checks.toList().toString())
        assertFalse(checks.passed(ConclusionDraft.MEMO_FIELD), checks.toList().toString())
    }

    @Test
    fun `받아 둔 카드와 같은 낱말을 쓰는 후보보다 겹치지 않는 후보를 고른다`() {
        val kept = EvidenceDrafts(listOf(EvidenceDraft(REASON, 1, KIND, "칭찬배송상", "자기 최고야를 인사처럼 건넸음. 듣는 쪽 응원답장이 길어지는 중.")))
        val response = """{"verdict_line_options":[],"evidence":[{"kind":"reason","line_id":2,"chip_key":"phrase_hwaiting","label_options":["응원배송상"],""" +
            """"line_options":["첫마디부터 화이팅 보내고 시작했음. 받는 쪽 응원답장이 밀리는 중.","$LINE"]}],""" +
            """"conclusion":{"title_options":[],"hero_line_id":null,"hero_chip_key":"","final_line_options":[],"santa_memo_options":[]}}"""

        val review = RoastReview.of(response, sweet, rules, mapper, kept)

        assertEquals(LINE, checkNotNull(review.output).evidence.toList().single().line)
    }

    @Test
    fun `후보 배열과 한 문자열을 함께 읽고 문자열이 아닌 항목은 버린다`() {
        val node = mapper.readTree("""{"line_options":["가",3,null,{"x":"나"},"다"],"line":"라"}""")

        assertEquals(listOf("가", "다", "라"), RoastJson.textsOf(node, "line"))
        assertEquals("가", RoastJson.textOf(node, "line"))
        assertEquals(listOf("라"), RoastJson.textsOf(mapper.readTree("""{"line":["라",7]}"""), "line"))
    }

    @Test
    fun `고쳐 쓰기 응답이 받아 둔 필드를 다른 문장으로 내도 받아 둔 문장을 지킨다`() {
        val kept = "약봉투 챙긴 화이팅, 선물 확정."
        val sheet = RoastSheet(kept, EvidenceDrafts.EMPTY, false)
        val response = """{"verdict_line_options":["모의면접 챙긴 화이팅, 선물 확정."],"evidence":[],""" +
            """"conclusion":{"title_options":[],"hero_line_id":null,"hero_chip_key":"","final_line_options":[],"santa_memo_options":[]}}"""

        val after = sheet.absorb(RoastReview.of(response, sweet, rules, mapper, keptVerdict = kept), sweet, rules)

        assertEquals(kept, after.keptVerdict())
    }

    @Test
    fun `같은 응답의 두 카드가 같은 줄을 고르면 뒤 카드가 떨어진다`() {
        val response = """{"verdict_line_options":["약봉투 챙긴 화이팅, 선물 확정."],"evidence":[""" +
            """{"kind":"reason","line_id":2,"chip_key":"phrase_hwaiting","label_options":["응원배송상"],"line_options":["$LINE"]},""" +
            """{"kind":"reason","line_id":2,"chip_key":"$KIND","label_options":["칭찬배송상"],"line_options":["자기도 하루 시작부터 응원을 보냄. 듣는 쪽 답장이 길어지는 중."]}],""" +
            """"conclusion":{"title_options":[],"hero_line_id":null,"hero_chip_key":"","final_line_options":[],"santa_memo_options":[]}}"""

        val checks = RoastReview.of(response, sweet, rules, mapper).checks

        assertFalse(checks.passed(EvidenceDrafts.fieldOf(1)))
        assertTrue(checks.reasonsFor(listOf(EvidenceDrafts.FIELD)).any { reason -> "앞 근거와 같은 line_id(2)" in reason })
    }

    @Test
    fun `근거 카드·대표·판정 한 줄·결론이 모두 비어도 고쳐 쓰기 요청은 첫 입력보다 짧고 칩·줄은 한 번만 싣는다`() {
        val coal = briefOf(
            COAL, listOf(phrase("ppalri", "빨리", "41번"), phrase("gogo", "ㄱㄱ", "23번"), metric(KIND, 16.0, 99.0), metric("night_ratio", 0.41, 99.0)),
            listOf(
                "빨리 와 몸풀어야 됨", "빨리빨리 다들 어디임", "오늘 피시방 ㄱㄱ 하실 분", "고마워 수고했어 다들", "저녁에 ㄱㄱ 치킨 내가 쏜다",
                "구장비 빨리 보내라 주말 전에", "내일 풋살 ㄱㄱ 몇 명 됨", "새벽 경기 봤냐 미쳤던데", "고기 먹으러 ㄱㄱ 할 사람", "빨리 정해 장소 내가 잡음",
            ),
            RoastSlots(0, 2, 1), quotes = listOf("빨리", "ㄱㄱ"), kinds = TestRoasts.dossier.kinds, transcript = true, partners = 4,
        )
        val review = RoastReview.of("{}", coal, rules, mapper)
        val sheet = RoastSheet.EMPTY.absorb(review, coal, rules)

        val repair = sheet.repairFor(review, coal)
        val text = mapper.writeValueAsString(repair)
        println("고쳐 쓰기 요청 ${text.length}자 / 첫 입력 ${coal.inputText(mapper).length}자")

        assertTrue(listOf(RoastChecks.VERDICT_LINE_FIELD, EvidenceDrafts.FIELD, ConclusionDraft.HERO_FIELD).all { field -> repair.fields.any { it.field == field } })
        assertTrue(text.length < coal.inputText(mapper).length, "${text.length} >= ${coal.inputText(mapper).length}")
        assertEquals(repair.chips.size, repair.chips.map(RepairChip::chipKey).toSet().size)
        assertEquals(repair.lines.size, repair.lines.map(RepairLine::lineId).toSet().size)
        assertFalse("\"transcript\"" in text)
    }

    @Test
    fun `시각 말은 보낸 시와 같은 시일 때만 숫자로 보지 않는다`() {
        val same = EvidenceDraft(REASON, 4, KIND, "약봉투배달상", "새벽 두 시에 약봉투 챙겨 준 고마움 전함. 잠은 산타가 대신 자는 중.").problems(sweet, rules)
        val other = EvidenceDraft(REASON, 4, KIND, "약봉투배달상", "새벽 세 시에 약봉투 챙겨 준 고마움 전함. 잠은 산타가 대신 자는 중.").problems(sweet, rules)

        assertFalse(same.any { reason -> "숫자 표현" in reason }, same.toString())
        assertTrue(other.any { reason -> "숫자 표현" in reason }, other.toString())
    }

    companion object {
        private const val GIFT = 7600
        private const val COAL = 4200
        private const val KIND = "kind_words_density"
        private const val REASON = "reason"
        private const val LINE = "첫마디부터 화이팅 보내고 시작했음. 받는 쪽 할 일이 응원 답장 쓰느라 밀림."
        private val NOON: LocalDateTime = LocalDateTime.of(2026, 3, 4, 12, 0)
    }
}
