package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.COAL
import com.santacut.TestRecapFacts.PUSHER_LINES
import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.pusherFacts
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 리캡 6차 심사 지적 6: 라벨과 칭호. 5차 실측에서 같은 뜻 말 둘을 겹친 라벨(재촉독촉상, 새벽심야상)과 곳·추상 명사 칭호(다정왕국, 다정한 일상)가 나왔다.
 * 칭호는 사람을 부르는 말이고 대표 버릇이나 입버릇과 낱말을 나눠야 한다. 서버 대체 칭호도 같은 규칙을 지킨다.
 */
class RecapLabelTitleTest {
    private val catalog = TestRoasts.catalog
    private val rules = catalog.rules
    private val pusher = briefOf(COAL, pusherFacts(), PUSHER_LINES)

    @Test
    fun `회귀 - 같은 뜻 말 둘을 겹친 라벨은 떨어진다`() {
        assertTrue(labelProblems("재촉독촉상").any { reason -> reason.startsWith("라벨이 같은 뜻 말을 겹쳤다(재촉·독촉") }, labelProblems("재촉독촉상").toString())
        assertTrue(labelProblems("새벽심야상").any { reason -> reason.startsWith("라벨이 같은 뜻 말을 겹쳤다(새벽·심야") })
        assertFalse(labelProblems("재촉연사상").any { reason -> reason.startsWith("라벨이 같은 뜻 말") })
    }

    @Test
    fun `회귀 - 곳·추상 명사로 끝나는 칭호는 떨어진다`() {
        listOf("다정왕국" to "왕국", "다정한 일상" to "일상").forEach { (title, ending) ->
            val problems = TextProblems.of(title, RoastTextKind.TITLE, pusher, rules).toList()
            assertTrue(problems.contains("칭호가 곳·추상 명사로 끝난다($ending, 사람을 부르는 말로 쓴다)"), problems.toString())
        }
        assertFalse(TextProblems.of("빨리 독촉꾼", RoastTextKind.TITLE, pusher, rules).toList().any { reason -> reason.startsWith("칭호가 곳") })
    }

    @Test
    fun `칭호는 대표 버릇이나 입버릇과 낱말을 나눠야 한다`() {
        val ungrounded = ConclusionDraft("눈사람 선수", 2, PhraseFactSpec.KEY_PREFIX + "ppalri", "빨리 소리 때문에 명단 퇴사할게여.").check(pusher, rules)
        val grounded = ConclusionDraft("빨리 독촉꾼", 2, PhraseFactSpec.KEY_PREFIX + "ppalri", "빨리 소리 때문에 명단 퇴사할게여.").check(pusher, rules)

        assertTrue(ungrounded.reasons.any { reason -> reason.startsWith(UNGROUNDED) }, ungrounded.reasons.toString())
        assertFalse(grounded.reasons.any { reason -> reason.startsWith(UNGROUNDED) }, grounded.reasons.toString())
    }

    @Test
    fun `서버 대체 칭호는 모든 칩에서 칭호 검사를 통과한다`() {
        val titles = catalog.fallback.chips.toList().flatMap { copy -> copy.titles.toList() + copy.lowTitles.toList() }
            .flatMap { title -> SAMPLE_PHRASES.map { phrase -> title.replace(CopyTemplates.PHRASE, phrase) } }.distinct()

        assertTrue(titles.size > MIN_TITLES, titles.size.toString())
        titles.filter { title -> RoastTextKind.TITLE.lengthProblemOf(title) == null }.forEach { title ->
            val problems = TextProblems.of(title, RoastTextKind.TITLE, pusher, rules).toList().filterNot { reason -> reason.startsWith(OWN_PHRASE_QUOTE) }
            assertEquals(emptyList(), problems, title)
        }
    }

    private fun labelProblems(label: String): List<String> = TextProblems.of(label, RoastTextKind.LABEL, pusher, rules).toList()

    companion object {
        private const val UNGROUNDED = "title: 칭호가 이 사람의 버릇·말풍선과 겹치는 낱말이 없다"
        private const val OWN_PHRASE_QUOTE = "목록 밖 인용"
        private const val MIN_TITLES = 50
        private val SAMPLE_PHRASES = listOf("빨리", "노답", "ㄱ?")
    }
}
