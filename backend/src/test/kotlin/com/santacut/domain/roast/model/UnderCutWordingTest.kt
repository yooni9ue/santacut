package com.santacut.domain.roast.model

import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.GiftGrade
import com.santacut.domain.analysis.model.GiftVerdict
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 리캡 서버 문구는 못 받았다는 말이나 감시당하는 느낌에 기대지 않는다(오너 지시 2026-12-02 "석탄 노잼, 리캡 느낌").
 * 모든 등급의 큰 글자·등급 이름·도장·컷 표 문구·해시태그·공유 문구·친구 소환·판정 말과 펀치 틀·대체 문장 어디에도 석탄·탈락 계열 낱말이 없어야 한다.
 * 점수·컷·등급 경계와 스킨 코드는 그대로다.
 */
class UnderCutWordingTest {
    private val catalog = TestRoasts.catalog

    @Test
    fun `모든 등급의 서버 문구에는 석탄·반품·나쁜 아이·블랙리스트·탈락·감시 같은 말이 없다`() {
        GiftGrade.entries.forEach { grade ->
            val found = displayStringsOf(GiftVerdict(scoreOf(grade))).flatMap { text -> BANNED.filter(text::contains).map { word -> "$word ← $text" } }
            assertEquals(emptyList(), found, grade.name)
        }
    }

    @Test
    fun `판정 말에는 숫자가 없고 컷 아래 덱의 큰 글자는 내년 유망주이며 스킨과 경계는 그대로다`() {
        GiftGrade.entries.forEach { grade ->
            val words = VerdictWords.of(GiftVerdict(scoreOf(grade)))
            listOf(words.band, words.bandDetail, words.cut, words.delivery).forEach { word -> assertTrue(word.none(Char::isDigit), "${grade.name} $word") }
        }
        assertEquals(listOf(GiftGrade.ONE_STEP_SHORT, GiftGrade.OFF_LIST, GiftGrade.COAL), UNDER_CUT_SCORES.map { hundredths -> GiftVerdict(hundredths).grade() })
        UNDER_CUT_SCORES.forEach { hundredths ->
            val verdict = GiftVerdict(hundredths)
            assertEquals(false, verdict.passed)
            assertEquals("내년 유망주", verdict.childLabel())
            assertEquals("COAL", verdict.skin())
        }
        assertEquals("내년 예약 배송", VerdictWords.of(GiftVerdict(GiftVerdict.CUT_HUNDREDTHS - 1)).delivery)
    }

    private fun displayStringsOf(verdict: GiftVerdict): List<String> {
        val grade = verdict.grade()
        val words = VerdictWords.of(verdict)
        val band = catalog.fallback.bandOf(grade)
        val templates = catalog.punch.poolOf(verdict).toList() + catalog.punch.verdicts.of(grade.name).toList()
        return listOf(
            verdict.childLabel(), verdict.stamp(), verdict.stampMild(), verdict.headline(), verdict.mildHeadline(),
            grade.label, grade.detail, grade.tag, grade.temperature, words.band, words.bandDetail, words.cut, words.delivery,
        ) + CHATS.map(verdict::shareText) + CHATS.flatMap { chat -> GiftVerdict.friendCallsOf(verdict.passed, chat) } +
            band.all() + band.plainVerdictTemplate + templates.flatMap { template -> listOf(template.template, template.fallback) }
    }

    private fun scoreOf(grade: GiftGrade): Int = (0..MAX_HUNDREDTHS step SCORE_STEP).first { hundredths -> GiftGrade.of(hundredths) == grade }

    companion object {
        private const val MAX_HUNDREDTHS = 10_000
        private const val SCORE_STEP = 100

        /** 컷 아래 세 등급(55~64, 50~54, 49 이하)의 대표 점수. */
        private val UNDER_CUT_SCORES = listOf(6000, 5200, 3000)

        /** 대화 종류: 모름, 여럿, 둘. */
        private val CHATS = listOf(null, true, false)

        /** 서버 문구에 쓰지 않는 말. 결과를 '못 받음'이나 벌, 감시로 읽히게 하는 낱말이다. */
        private val BANNED = listOf(
            "석탄", "반품", "나쁜 아이", "블랙리스트", "탈락", "불합격", "못 받", "읽씹", "유턴", "명단에 없", "완패", "끊김",
            "명단 퇴사", "착한 아이 명단", "관찰", "지켜보는", "찜", "등극", "즐겨찾기", "이름 외",
        )
    }
}
