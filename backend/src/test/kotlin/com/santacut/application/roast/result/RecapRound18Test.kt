package com.santacut.application.roast.result

import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.Assessments
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.dossier.model.BusiestDay
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.PhraseTallies
import com.santacut.domain.dossier.model.PhraseTally
import com.santacut.domain.dossier.model.Slots
import com.santacut.domain.dossier.model.VolumeStats
import com.santacut.domain.ranking.model.ResultPopulation
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.ranking.model.ResultSnapshot
import com.santacut.domain.roast.model.DeckFacts
import com.santacut.domain.roast.model.DirectionWord
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RoastChip
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.roast.model.RoastSource
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 18차: 서버 문장은 덱 값 사실 문장만, 조회 때 바꾸기보다 빼기, 빈 슬롯, 같은 말 두 셈, 칭호 방향, 칩과 말풍선, 못 한 것 카드. 예문은 테스트용 합성 문장이다. */
class RecapRound18Test {
    private val fallback = TestRoasts.catalog.fallback

    @Test
    fun `합성 프로필 다섯 덱은 서버가 만든 문장을 서로 겹쳐 쓰지 않고 모든 서버 문장이 숫자나 따옴표 든 말을 품는다`() {
        val decks = PROFILES.map { profile -> deckOf(profile) }
        val sentences = decks.map(::serverSentencesOf)

        sentences.forEachIndexed { at, texts ->
            texts.forEach { text -> assertTrue(FACT.containsMatchIn(text), "덱 ${PROFILES[at].name}의 서버 문장에 덱 값이 없다: $text / ${decks[at].map(RecapCardTexts::of)}") }
            texts.forEach { text -> assertFalse(BROKEN_SLOT.containsMatchIn(text) || "{" in text, "빈 슬롯이 남았다: $text") }
        }
        val owners = sentences.withIndex().flatMap { (at, texts) -> texts.distinct().map { text -> text to PROFILES[at].name } }.groupBy({ it.first }, { it.second })
        val shared = owners.filterValues { names -> names.size > 1 }
        assertTrue(shared.isEmpty(), "여러 덱에 같은 서버 문장: $shared")
        decks.forEach { deck ->
            val verdict = deck.filterIsInstance<RecapVerdictCard>().single().verdictLine
            val conclusion = deck.filterIsInstance<RecapConclusionCard>().single()
            assertNotEquals(verdict, conclusion.finalLine, "판정 한 줄과 마지막 한 줄이 같은 문장이다")
        }
    }

    @Test
    fun `서버 대체 한마디·캐릭터 한 줄·근거 한 줄은 고정 문장으로 채우지 않고 뺀다`() {
        val deck = deckOf(PROFILES.first())

        assertNull(deck.filterIsInstance<RecapConclusionCard>().single().santaMemo)
        deck.filterIsInstance<RecapEvidenceCard>().forEach { card -> assertNull(card.line, card.toString()) }
        val persona = deck.filterIsInstance<RecapPersonaCard>().singleOrNull()
        persona?.personaLine?.let { line -> assertTrue(FACT.containsMatchIn(line), line) }
    }

    @Test
    fun `대표 말이 세 장 넘게 나오면 한마디와 캐릭터 한 줄을 먼저 빼고 작가 판정·칭호는 그대로 둔다`() {
        val cards = listOf(
            stat("HABIT", "phrase_ppalri", "'빨리' 41번"),
            evidence("빨리 확인해 숙소 다 찬다", "'빨리' 내 최다 입버릇", "숙소 마감된다며 확인부터 독촉함."),
            RecapPersonaCard(0, "올해의 단톡 캐릭터", "빨리독촉꾼", "무엇이든 빨리 정하라며 독촉하는 사람.", emptyList(), "A", "읽씹 안 하는 애", null, null, null),
            verdict("밤마다 빨리들 오라며 방 조종함."),
            conclusion("빨리독촉꾼", "트로피에 '빨리' 새김.", "'빨리' 소리 덕에 산타 수첩 한 페이지가 꽉 참."),
        )

        val budgeted = RecapRepeatBudget(listOf("빨리"), RecapReplacements(null, "고정 마지막 한 줄.", "고정 판정.", "고정 칭호"), sceneWords = listOf("확인해", "숙소")).applyTo(cards)

        val conclusion = budgeted.filterIsInstance<RecapConclusionCard>().single()
        val persona = budgeted.filterIsInstance<RecapPersonaCard>().single()
        assertNull(conclusion.santaMemo, "한마디는 빼는 자리다")
        assertNull(persona.personaLine, "캐릭터 한 줄은 빼는 자리다")
        assertEquals("빨리독촉꾼", persona.title, "18차: 장면 낱말 셈이 대표 말 '빨리'로 칭호를 바꾸지 않는다")
        assertEquals("밤마다 빨리들 오라며 방 조종함.", budgeted.filterIsInstance<RecapVerdictCard>().single().verdictLine)
    }

    @Test
    fun `여럿 표시 슬롯이 빈 값이면 뒤 글의 조사를 고치지 않는다`() {
        assertEquals("이 말 들리면 다들 나인 줄 앎", Slots.of("crowd" to "").fill("{crowd}이 말 들리면 다들 나인 줄 앎"))
        assertEquals("'빨리'가 먼저", Slots.of("phrase" to "빨리").fill("'{phrase}'이 먼저"))
    }

    @Test
    fun `입버릇 카드가 고마워를 보여 주면 고맙다는 말풍선 수를 다른 셈으로 다시 싣지 않는다`() {
        val sweet = TestRecapStats.average.copy(
            words = TestRecapStats.average.words.copy(phrasesFrequent = PhraseTallies(listOf(PhraseTally("gomawo", "고마워", "polite", 44))), thanksCount = 52),
        )
        val stats = TestRecapStats.builderOf(sweet).cards(true, SEED, MAX_STATS).toList()
        val habit = assertNotNull(stats.firstOrNull { stat -> stat.metricKey == "phrase_gomawo" }, stats.map { it.metricKey }.toString())

        assertTrue(stats.none { stat -> stat.secondaryLine?.contains("고맙다는") == true }, stats.map { it.secondaryLine }.toString())
        assertTrue("thanks_count" in habit.coveredKeys())
    }

    @Test
    fun `칭호가 이 사람 숫자와 거꾸로인 물음표·새벽 말이면 방향 말 표가 막는다`() {
        assertNotNull(DirectionWord.contradictionOf("물음표살포기", DeckFacts(questionLow = true)))
        assertNull(DirectionWord.contradictionOf("물음표살포기", DeckFacts(questionLow = false)))
        assertNotNull(DirectionWord.contradictionOf("밤 출몰러", DeckFacts(nightLow = true)))
        assertNull(DirectionWord.contradictionOf("새벽 1시에 제일 많이 침", DeckFacts(nightLow = true)), "시각을 적은 사실은 보지 않는다")

        val cards = listOf(stat("HABIT", "phrase_jinjja", "'진짜' 40번"), conclusion("물음표살포기", "작가 마지막 한 줄.", null))
        val titled = RecapPlainLines(RecapReplacements.NONE, SEED) { text -> "물음표" !in text }.applyTo(cards)
        val title = titled.filterIsInstance<RecapConclusionCard>().single().title
        assertTrue(title in setOf("'진짜' 장인", "'진짜' 단골"), title)
    }

    @Test
    fun `근거 칩은 말풍선이 보여 주는 지표여야 하고 아니면 맞바꾸거나 뺀다`() {
        assertFalse(RecapRepeatBudget.chipFits("그럼 끝나고 와 우리가 자리 맡아 둠", "'와' 방 평균의 8배"), "동사 '와'")
        assertTrue(RecapRepeatBudget.chipFits("와 이건 레전드다", "'와' 방 평균의 8배"))
        assertFalse(RecapRepeatBudget.chipFits("점심 뭐 먹음", "ㅋ 밀도 143번에 1번"))
        assertFalse(RecapRepeatBudget.chipFits("저 한우 신청함", "짧은 말풍선 51%"))
        assertTrue(RecapRepeatBudget.chipFits("하나면 괜찮음", "'괜찮' 2번"))
        assertTrue(RecapRepeatBudget.chipFits("소고기 ㄱ? 다들 괜찮아?", "'ㄱ?' 방 평균의 10배 이상"))

        val swapped = RecapRepeatBudget(emptyList(), RecapReplacements.NONE).applyTo(
            listOf(evidence("점심 ㅋㅋ 뭐 먹음", "'빨리' 41번", "한 줄."), evidence("빨리 와", "ㅋ 밀도 3번에 1번", "한 줄.")),
        ).filterIsInstance<RecapEvidenceCard>()
        assertEquals(listOf("ㅋ 밀도 3번에 1번", "'빨리' 41번"), swapped.map(RecapEvidenceCard::chipText))
        val cleared = RecapRepeatBudget(emptyList(), RecapReplacements.NONE).applyTo(listOf(evidence("점심 뭐 먹음", "ㅋ 밀도 143번에 1번", "한 줄.")))
        assertEquals("", (cleared.single() as RecapEvidenceCard).chipText)
    }

    @Test
    fun `0번 칩과 항목 점수 카드처럼 못 한 것을 짚는 근거 카드는 덱에 싣지 않는다`() {
        val missed = listOf(
            RoastEvidence(EvidenceKind.CUT, null, "thanks", RoastChip("'고마워'", "0번"), null, "감사품절상", "고맙다는 말을 끝내 아꼈음.", RoastSource.FALLBACK),
            RoastEvidence(EvidenceKind.KEEP, null, "dimension_cooperation", RoastChip("협력 점수", "44점"), null, "협력생존상", "협력 점수는 끝내 살아남았음.", RoastSource.FALLBACK),
        )
        val deck = deckOf(PROFILES.last(), missed)

        assertTrue(deck.none { card -> card is RecapEvidenceCard }, deck.map(RecapCard::kind).toString())
    }

    private fun deckOf(profile: Profile, evidence: List<RoastEvidence> = evidenceOf(profile)): List<RecapCard> {
        val assessment = Assessment(profile.name, profile.name, DataSource.KAKAO, profile.hundredths, "판정", "한마디", "[80,70,60,50]", AT, 6, null, 50, 2, null, null)
        val gift = GiftVerdict(profile.hundredths)
        val snapshot = ResultSnapshot("s", profile.name, profile.name, RANK, RANK, AT, AT)
        val result = ResultProfile.of(assessment, snapshot, ResultPopulation.of(Assessments(listOf(assessment))), PARTICIPANTS)
        val content = RoastContent.fallbackOf(gift, fallback).copy(evidence = RoastEvidences(evidence), groupChat = true)
            .forDeck(gift, assessment.dimensionScores(), fallback)
        val numbers = RecapNumbers(profile.stats.messageCount(), null, profile.streak)
        return RecapResult.of(
            assessment, snapshot, result, content, numbers, TestRecapStats.builderOf(profile.stats), fallback, TestRoasts.catalog.punch.fallbackTexts(),
        ).cards.values
    }

    /** 근거 두 장. 한 줄은 서버 대체 문장(근거 칩 입버릇 틀)이라 조회 때 빠져야 한다. */
    private fun evidenceOf(profile: Profile): List<RoastEvidence> {
        val (phrase, count) = profile.phrase
        val line = "$phrase 얘기에서 산타 눈썹이 올라감. 장부에 별표 쳐짐."
        return listOf(
            RoastEvidence(EvidenceKind.REASON, 1, "phrase_x", RoastChip("'$phrase'", "${count}번"), "$phrase 하자 오늘", "${phrase}인정상", line, RoastSource.FALLBACK),
            RoastEvidence(EvidenceKind.CUT, 2, "laugh_density", RoastChip("ㅋ 밀도", "${count}번에 1번"), "오늘 뭐 먹음", "점심재촉상", line, RoastSource.FALLBACK),
        )
    }

    /** 덱에서 서버가 만든 문장 자리: 기록·숫자 카드 한 줄·혼잣말, 판정 한 줄, 칭호, 마지막 한 줄, 한마디, 캐릭터 한 줄, 근거 한 줄. 모두 서버 대체 내용이라 서버 문장이다. */
    private fun serverSentencesOf(deck: List<RecapCard>): List<String> = deck.flatMap { card ->
        when (card) {
            is RecapStatCard -> listOfNotNull(card.caption, card.santaAside)
            is RecapNumbersCard -> listOf(card.santaAside)
            is RecapVerdictCard -> listOf(card.verdictLine)
            is RecapConclusionCard -> listOfNotNull(card.title, card.finalLine, card.santaMemo)
            is RecapPersonaCard -> listOfNotNull(card.personaLine)
            is RecapEvidenceCard -> listOfNotNull(card.line)
            else -> emptyList()
        }
    }

    private fun stat(kind: String, key: String, big: String): RecapStatCard = RecapStatCard(0, kind, key, "첫 박자", big, null, null, null, "혼잣말 $big", null, "FLIP")

    private fun evidence(quote: String, chip: String, line: String): RecapEvidenceCard =
        RecapEvidenceCard(0, RecapCardKind.CUT, 1, quote, chip, null, "재촉상", line, null, "산타 픽")

    private fun verdict(line: String): RecapVerdictCard = RecapVerdictCard.of(GiftVerdict(GIFT), line, null)

    private fun conclusion(title: String, finalLine: String, memo: String?): RecapConclusionCard = RecapConclusionCard(
        0, "착한 아이", true, "굴뚝에 걸쳐서 통과", "SCRAPED_THROUGH", "걸쳐서통과", 2, title, "A", "읽씹 안 하는 애", null, null, null, finalLine, memo, "+7.18",
        "단톡 착한 순위 매겨 볼 사람", RecapHighlightResults.EMPTY,
    )

    /** 합성 프로필. [phrase]는 근거 칩에 쓸 입버릇과 횟수다. */
    private class Profile(val name: String, val hundredths: Int, val stats: DossierStats, val streak: Int, val phrase: Pair<String, Int>)

    companion object {
        private const val SEED = 7
        private const val GIFT = 7218
        private const val RANK = 3
        private const val PARTICIPANTS = 10L
        private const val MAX_STATS = 5
        private val AT: Instant = Instant.parse("2026-11-01T00:00:00Z")
        private val FACT = Regex("[0-9]|'[^']+'")
        private val BROKEN_SLOT = Regex("^[이가을를은는]\\s|''")

        private fun shifted(stats: DossierStats, hour: Int, phrases: List<PhraseTally>): DossierStats {
            val hourly = stats.clock.hourly
            val peak = hourly.indexOf(hourly.max())
            val rotated = hourly.indices.map { at -> hourly[(at + peak - hour).mod(hourly.size)] }
            return stats.copy(
                clock = stats.clock.copy(hourly = rotated, peakHour = hour),
                words = stats.words.copy(phrasesFrequent = PhraseTallies(phrases)),
            )
        }

        private val PROFILES: List<Profile> by lazy {
            listOf(
                Profile("heavy", 7373, TestRecapStats.heavy, 23, "ㄱㄱ" to 141),
                Profile("average", 6810, TestRecapStats.average, 6, "진짜" to 40),
                Profile(
                    "pusher", 7218,
                    shifted(TestRecapStats.heavy.copy(volume = VolumeStats(592, 580, 6_500, 141, BusiestDay(14, 3), 3)), 22, listOf(PhraseTally("ppalri", "빨리", "urge", 41), PhraseTally("gogo", "ㄱㄱ", "agree", 23), PhraseTally("oo_2", "ㅇㅇ", "agree", 14))),
                    3, "빨리" to 41,
                ),
                Profile(
                    "roaster", 7640,
                    shifted(TestRecapStats.average.copy(volume = VolumeStats(1_104, 1_050, 12_000, 110, BusiestDay(13, 7), 9)), 21, listOf(PhraseTally("mwoim", "뭐임", "question", 38), PhraseTally("nodap", "노답", "reaction", 27), PhraseTally("jinjja", "진짜", "reaction", 20))),
                    9, "뭐임" to 38,
                ),
                Profile("quiet", 4200, TestRecapStats.quiet, 2, "축하해" to 4),
            )
        }
    }
}
