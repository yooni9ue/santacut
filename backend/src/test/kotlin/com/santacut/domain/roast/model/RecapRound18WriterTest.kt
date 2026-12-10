package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoringMessage
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리캡 18차(작가 프롬프트 23판, 편집 7판): 자기모순 짝 찾기, 다른 사람이 먼저 꺼낸 일을 본인 제안으로 쓴 줄 막기, 빈 틀 펀치, 장면 밖 펀치,
 * 적은 버릇 부풀리기, 결론 필드끼리 같은 장면 되풀이. 예문은 이 테스트를 위해 새로 지은 합성 문장이다.
 */
class RecapRound18WriterTest {
    private val rules = TestRoasts.catalog.rules
    private val mapper = TestRoasts.mapper

    /**
     * 합성 '야식' 대화: 본인이 야식을 안 먹는다고 버티고, 다른 사람이 놀리고, 본인이 '근데'로 스스로 무른다. 다음 날 본인이 갈 곳을 묻고 다른 사람이 '망원시장?'을 먼저 꺼낸다.
     * '빨리'를 매일 쳐 넉넉한 입버릇 칩이 된다. 적은 버릇은 '빨리'를 몇 번만 친 다른 대화([RARE])로 본다.
     */
    private val chat = listOf(
        message(0, "빨리 자야 돼서 야식 안 먹음"), message(1, "그 말 몇 번째냐", PARTNER), message(2, "근데 떡볶이는 분식이라 괜찮음"),
        message(MINUTES_PER_DAY / 2, "빨리 정하자 주말에 어디 갈래"), message(MINUTES_PER_DAY / 2 + 1, "망원시장?", PARTNER),
        message(MINUTES_PER_DAY / 2 + 2, "ㅇㅇ 망원시장 ㄱ"),
    ) + (1..LINES).map { day -> message(day * MINUTES_PER_DAY, "빨리 와 빨리 진짜 오늘도 늦음 $day") }

    private val brief = TestRoasts.brief(chat)
    private val key = checkNotNull(brief.facts.keys().firstOrNull { candidate -> brief.phraseOf(candidate) == "빨리" })

    @Test
    fun `본인 말을 창 안의 본인 다음 말이 스스로 무르면 자기모순 표시와 짝 글을 싣고 꼭 쓸 재료 맨 앞에 둔다`() {
        val hooks = LineContexts.hooksOf(chat, rules.hookMarks)
        assertTrue(HookFlag.SELF_CONTRADICTION in hooks.flagsOf(SAID_LINE), hooks.flagsOf(SAID_LINE).toString())
        assertEquals(listOf(SAID_LINE), hooks.linesWith(HookFlag.SELF_CONTRADICTION))
        assertEquals("지금 [본인] 03-09 21:00|빨리 자야 돼서 야식 안 먹음 → 뒤2 [본인] 03-09 21:02 +2분|근데 떡볶이는 분식이라 괜찮음", brief.contradictions()[SAID_LINE.toString()])
        assertEquals(SAID_LINE, brief.mustUse().first(), brief.mustUse().toString())
        assertTrue(SAID_LINE in brief.mustFlips(), brief.mustFlips().toString())
        val json = mapper.writeValueAsString(brief.input())
        assertTrue("\"contradictions\"" in json && "\"self_contradiction\"" in json, json)
        assertTrue(rules.hookMarks.contradicts("내가 또 해야됨?", "예약 7시"), "바로 실행한 말도 무른 것으로 본다")
        assertFalse(rules.hookMarks.contradicts("오늘 저녁 뭐 먹지", "근데 비 옴"), "버틴 말이 없으면 자기모순이 아니다")
    }

    @Test
    fun `다른 사람이 먼저 꺼낸 일을 본인이 제안했다고 쓰면 떨어지고 받은 말로 쓰면 통과한다`() {
        assertEquals("망원", brief.partnerActIn("주말 갈 곳부터 물어봄. 망원시장 제안을 바로 던짐.", rules, ASKED_LINE, key))
        assertNull(brief.partnerActIn("주말 갈 곳부터 물어봄. 망원시장이냐는 물음에 바로 올라탐.", rules, ASKED_LINE, key))
        assertNull(brief.partnerActIn("주말 갈 곳부터 물어봄. 망원시장으로 바로 정함.", rules, ASKED_LINE, key), "먼저 꺼냈다는 행동 말이 없으면 이 검사는 보지 않는다")
        assertTrue(rules.actsFirst("망원시장 제안을 바로 던짐."))
        assertFalse(rules.actsFirst("놀러 가자는 제안을 받음."), "받은 제안은 본인이 꺼낸 일이 아니다")
    }

    @Test
    fun `빈 틀 펀치는 떨어지고 장면 밖 펀치는 무거운 벌점이다`() {
        val empty = EvidenceDraft("reason", SAID_LINE, key, "야식금지상", "빨리 자야 한다며 야식부터 끊음. 장부에 별표가 붙음.").problems(brief, rules)
        assertTrue(RoastSeverity.hardOf(empty).any { reason -> EvidenceDraft.FILLER in reason }, empty.toString())
        val sceneless = EvidenceDraft("reason", SAID_LINE, key, "야식금지상", "빨리 자야 한다며 야식부터 끊음. 리액션은 확실히 챙겼음.").problems(brief, rules)
        val reason = sceneless.first { found -> "둘째 박자가 장면 밖" in found }
        assertEquals(HEAVY, RoastSeverity.penaltyOf(listOf(reason)))
        val scene = EvidenceDraft("reason", SAID_LINE, key, "야식금지상", "빨리 자야 한다며 야식부터 끊음. 정작 떡볶이는 분식이라며 예외를 둠.").problems(brief, rules)
        assertTrue(scene.none { found -> "둘째 박자가 장면 밖" in found }, scene.toString())
    }

    @Test
    fun `적은 버릇을 언제나로 부풀린 결론 문장은 떨어지고 편집이 고칠 기계적 사유다`() {
        val sparse = TestRoasts.brief((1..RARE).map { day -> message(day * MINUTES_PER_DAY + NIGHT, "빨리 자 오늘 일정 $day") } + chat.take(SCENE_MESSAGES))
        val rare = sparse.facts.toList().firstOrNull { fact -> fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) && (fact.chip.count() ?: 0) in 1 until RARE_LIMIT }
        assertNotNull(rare, sparse.facts.toList().map { fact -> fact.chip.label + fact.chip.value }.toString())
        val phrase = checkNotNull(rare.chip.quotedPhrase())
        val inflated = TextProblems.of("언제나 '$phrase' 건네며 {rank}.", RoastTextKind.FINAL_LINE, sparse, rules).toList()
        val hard = RoastSeverity.hardOf(inflated).filter { found -> TextProblems.INFLATED_HABIT in found }
        assertTrue(hard.isNotEmpty(), inflated.toString())
        assertTrue(CandidateText(0, "가", hard).repairs().isNotEmpty(), "편집에 고쳐 쓰기로 넘긴다")
        assertNull(brief.inflatedHabitIn("언제나 '빨리' 외치며 {rank}.", rules), "열 번 넘게 친 버릇은 잦다고 말해도 된다")
        assertNull(sparse.inflatedHabitIn("'$phrase' 몇 번으로 {rank} 닫음.", rules))
        assertEquals("입이 무거", rules.idiomMisuseIn("고맙다는 말은 끝내 아낌. 입이 무거움."), "뜻이 다른 관용구는 작가 문장에서 번역투 낌새로 민다")
    }

    @Test
    fun `산타의 한마디와 캐릭터 한 줄이 판정 한 줄과 같은 장면을 되풀이하면 무거운 벌점이다`() {
        val verdict = "야식 안 먹는다더니 떡볶이 예외 만든 해."
        val draft = ConclusionDraft("빨리왕", null, key, "{rank}까지 '빨리' 외침.", "야식 안 먹는다더니 떡볶이부터 찾음.", "야식 안 먹는다더니 떡볶이 찾는 사람.")
        val context = ConclusionContext(verdictLine = verdict)
        val memo = draft.memoCheck(brief, rules, context).reasons.filter { reason -> ConclusionDraft.SCENE_REPEAT in reason }
        val persona = draft.personaCheck(brief, rules, context).reasons.filter { reason -> ConclusionDraft.SCENE_REPEAT in reason }
        assertEquals(HEAVY, RoastSeverity.penaltyOf(memo), memo.toString())
        assertEquals(HEAVY, RoastSeverity.penaltyOf(persona), persona.toString())
        val fresh = ConclusionDraft("빨리왕", null, key, "{rank}까지 '빨리' 외침.", "망원시장 소리에 빨리부터 외침.", "빨리 오라면서 본인이 늘 늦는 사람.")
        assertTrue(fresh.memoCheck(brief, rules, context).reasons.none { reason -> ConclusionDraft.SCENE_REPEAT in reason })
    }

    @Test
    fun `쓰지 말 틀을 품은 마지막 한 줄 꼴은 작가 입력에 싣지 않는다`() {
        val shape = brief.input().finalShape
        assertTrue(shape == null || "트로피에" !in shape, shape.toString())
    }

    private fun message(minute: Long, text: String, speaker: String = ScoringMessage.SELF): ScoringMessage =
        ScoringMessage(LocalDateTime.of(2026, 3, 9, 21, 0).plusMinutes(minute), text, speaker)

    companion object {
        private const val PARTNER = "다른사람"
        private const val LINES = 30
        private const val RARE = 6
        private const val SCENE_MESSAGES = 6
        private const val RARE_LIMIT = 10
        private const val NIGHT = 120L
        private const val MINUTES_PER_DAY = 24L * 60
        private const val HEAVY = 5
        private const val SAID_LINE = 1
        private const val ASKED_LINE = 3
    }
}
