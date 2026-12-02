package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 16차(작가 프롬프트 21판, 편집 5판): 장면 사실 확인(편집의 keep·fix·drop), 기계적 사유로 떨어진 후보를 편집이 고쳐 쓰기, 창의 순서 표시와 헷갈리는 짧은 말 풀이,
 * 꼭 쓸 반전 줄, 번역투·틀린 활용 막기, 비어 온 캐릭터 한 줄 채우기. 예문은 이 테스트를 위해 새로 지은 합성 문장이다(합성 평가 대화와 골드 덱 문장을 옮기지 않는다).
 */
class RecapRound16Test {
    private val rules = TestRoasts.catalog.rules
    private val mapper = TestRoasts.mapper

    private val lines = listOf("내일 아침 수영 가자 일곱 시 반", "헉 수영복 놓고 옴 그냥 가자", "수영 먼저 가고 밥은 나중에 가자")
    private val swim = briefOf(GIFT, listOf(phrase("gaja", "가자", "27번"), phrase("heok", "헉", "12번")), lines, RoastSlots(2, 1, 0), quotes = listOf("가자", "헉"), transcript = true)

    /** 합성 '텐트 나눔' 대화: 본인이 나눔을 띄우고, 다른 사람이 사양하고, 본인이 오라고 부른다. '빨리'를 매일 쳐 칩이 된다. */
    private val tent = listOf(
        message(0, "텐트 하나 남는데 빨리 가져갈 사람"), message(1, "아니 마음만 받을게", PARTNER), message(2, "그럼 주말에 우리 집 와"),
        message(3, "고기는 내가 삼", PARTNER),
    ) + (1..LINES).map { day -> message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day") }

    @Test
    fun `번역투와 틀린 활용은 어느 필드든 떨어지고 편집이 고칠 기계적 사유다`() {
        listOf("수영 얘기에 대해 답변을 받음. 감사가 반감된다고 덧붙임.", "수영복 놓고 와도 감기 낫았다며 판부터 깔음.").forEach { text ->
            val reasons = TextProblems.of(text, RoastTextKind.EVIDENCE_LINE, swim, rules).labeled("line")
            val hard = RoastSeverity.hardOf(reasons)
            assertTrue(hard.any { reason -> TextProblems.TRANSLATIONESE in reason || TextProblems.MISSPELLING in reason }, "$text $reasons")
            assertTrue(CandidateText(0, text, hard).repairs().isNotEmpty(), "편집에 고쳐 쓰기로 넘긴다 $hard")
        }
        assertEquals("낫았→나았", rules.misspellingIn("비염이 낫았다는 답이 옴."))
        assertEquals("깔음→깖", rules.misspellingIn("판부터 깔음."))
        assertNull(rules.misspellingIn("판부터 깔았음."))
        assertNull(rules.misspellingIn("'깔음' 한마디만 침."), "따옴표 인용은 보지 않는다")
        assertNull(rules.misspellingIn("팔음식 이야기만 함."), "'음' 꼴은 뒤에 한글이 붙으면 보지 않는다")
        assertNull(rules.translationeseIn("수영 얘기에 답이 옴."))
    }

    @Test
    fun `산타 눈썹과 수첩 별표는 채움말 펀치라 떨어진다`() {
        val text = "수영 가자고 아침부터 부름. 산타 눈썹이 올라감. 수첩에 별표 쳐짐."
        assertTrue(rules.fillerPunchIn(text) != null)
    }

    @Test
    fun `라벨이나 칩 자리 사유가 섞인 후보는 편집 고쳐 쓰기로 넘기지 않는다`() {
        val mixed = CandidateText(0, "가", listOf("line: 글자 수 53자(12~50자)", "앞 근거와 같은 chip_key(phrase_gaja)"))
        assertTrue(mixed.repairs().isEmpty())
        assertFalse(mixed.isEditable())
        val label = CandidateText(0, "가", listOf("label: ${EvidenceDraft.INVENTED}(수영)"))
        assertFalse(label.isEditable())
        val length = CandidateText(0, "가", listOf("line: 글자 수 53자(12~50자)", "line: 말풍선 베낌(수영복 놓고 옴)"))
        assertEquals(2, length.repairs().size)
        assertTrue(length.isEditable())
    }

    @Test
    fun `앞뒤 창 줄은 순서 표시를 달고 헷갈리는 짧은 말 풀이를 작가와 편집 입력에 싣는다`() {
        val brief = TestRoasts.brief(tent)
        val input = mapper.writeValueAsString(brief.input())
        assertTrue("\"뒤1 [다른 사람] +1분|" in input, input.substringAfter("\"contexts\"", "contexts 없음").take(200))
        val glosses = brief.input().glosses.getValue("1")
        assertTrue(glosses.any { note -> note.startsWith("뒤1: ") && "사양" in note }, glosses.toString())
        assertTrue(glosses.any { note -> note.startsWith("뒤2: ") && "오라는 말" in note }, glosses.toString())
        val key = checkNotNull(brief.facts.keys().firstOrNull { candidate -> brief.phraseOf(candidate) == "빨리" })
        val field = FieldCandidates("evidence[0]", listOf(CandidateText(0, "텐트 나눔을 띄움. 곧장 다 받겠다는 답이 옴.", emptyList())), key, 1)
        val edit = checkNotNull(brief.editRequest(listOf(field), ConclusionDraft("", null, null, "")))
        assertTrue(edit.fields.single().glosses.any { note -> "사양" in note }, edit.toString())
    }

    @Test
    fun `반전 줄을 꼭 쓸 줄로 싣는다`() {
        val brief = TestRoasts.brief(tent)
        assertEquals(listOf(1), brief.mustFlips())
        assertTrue("\"must_flips\":[1]" in mapper.writeValueAsString(brief.input()))
    }

    @Test
    fun `편집이 fix로 막은 원래 후보는 쓰지 않고 다듬은 문장을 쓴다`() {
        val request = editRequestOf("verdict_line", listOf("텐트 다 받겠다는 답만 쌓인 한 해.", "텐트 나눔 띄우다 사양만 받은 한 해."))
        val fixed = RoastEdit.from("""{"picks":[{"field":"verdict_line","index":0,"rewrite":"텐트 나눔에 사양만 돌아온 한 해.","check":"fix"}]}""", mapper)
            .toPreferences(request)
        assertEquals(listOf(RoastPreferences.VETOED), fixed.vetoOf("verdict_line", "텐트 다 받겠다는 답만 쌓인 한 해."))
        assertTrue(fixed.vetoOf("verdict_line", "텐트 나눔 띄우다 사양만 받은 한 해.").isEmpty(), "고르지 않은 후보는 막지 않는다")
        assertEquals(listOf("텐트 나눔에 사양만 돌아온 한 해.", "x"), fixed.ordered("verdict_line", listOf("x")))
        assertEquals(setOf("verdict_line"), fixed.vetoedFields())
        assertTrue(RoastSeverity.isHard(RoastPreferences.VETOED))
    }

    @Test
    fun `편집이 drop하면 그 필드의 원래 후보를 모두 막고 확인 값이 없으면 keep이다`() {
        val request = editRequestOf("santa_memo", listOf("한 장면.", "다른 장면."))
        val dropped = RoastEdit.from("""{"picks":[{"field":"santa_memo","index":1,"rewrite":"","check":"drop"}]}""", mapper).toPreferences(request)
        assertTrue(dropped.vetoOf("santa_memo", "한 장면.").isNotEmpty() && dropped.vetoOf("santa_memo", "다른 장면.").isNotEmpty())
        assertEquals(0, dropped.size(), "앞세울 문장이 없다")
        val kept = RoastEdit.from("""{"picks":[{"field":"santa_memo","index":1,"rewrite":""}]}""", mapper).toPreferences(request)
        assertTrue(kept.vetoedFields().isEmpty())
        assertEquals(EditCheck.KEEP, EditCheck.of("모름"))
    }

    @Test
    fun `작가가 캐릭터 한 줄을 비워 오면 편집에 fill로 맡기고 편집이 쓴 문장을 받는다`() {
        val brief = TestRoasts.brief(tent)
        val persona = FieldCandidates(ConclusionDraft.PERSONA_FIELD, emptyList())
        val request = checkNotNull(brief.editRequest(listOf(persona), ConclusionDraft("", null, null, "")))
        val field = request.fields.single()
        assertEquals(true, field.fill)
        assertTrue(field.options.isEmpty())
        val preferences = RoastEdit.from("""{"picks":[{"field":"persona_line","index":null,"rewrite":"나눔 띄우고 빨리 오라 부르는 사람."}]}""", mapper)
            .toPreferences(request)
        assertEquals(listOf("나눔 띄우고 빨리 오라 부르는 사람.", ""), preferences.ordered(ConclusionDraft.PERSONA_FIELD, listOf("")))
    }

    @Test
    fun `기계적 사유로만 떨어진 후보는 그 사유와 함께 편집 요청에 실린다`() {
        val brief = TestRoasts.brief(tent)
        val text = "텐트 나눔부터 띄움. 마음만 받겠다는 사양이 돌아오자 주말에 집으로 오라고 바로 부르기까지 함."
        val field = FieldCandidates("verdict_line", listOf(CandidateText(0, text, listOf("글자 수 51자(6~28자)"))))
        val option = checkNotNull(brief.editRequest(listOf(field), ConclusionDraft("", null, null, ""))).fields.single().options.single()
        assertEquals(listOf("글자 수 51자(6~28자)"), option.repair)
    }

    private fun editRequestOf(field: String, texts: List<String>): RoastEditRequest = RoastEditRequest(
        RoastEditRequest.TASK, "gift", VerdictWords("", "", "", ""), null, null, null, ConclusionDraft.RANK_SLOT,
        listOf(EditField(field, options = texts.mapIndexed { index, text -> EditOption(index, null, text) })),
    )

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 6, 12, 7, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val PARTNER = "다른사람"
        private const val GIFT = 8120
        private const val LINES = 30
        private const val MINUTES_PER_DAY = 24L * 60
    }
}
