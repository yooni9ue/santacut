package com.santacut.application.roast.result

import com.santacut.TestDossiers
import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.Archetype
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.Assessments
import com.santacut.domain.analysis.model.DataSource
import com.santacut.domain.analysis.model.GiftGrade
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.ranking.model.ResultPopulation
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.dossier.model.RoomBuckets
import com.santacut.domain.dossier.model.MessageStyle
import com.santacut.domain.dossier.model.RoomStats
import com.santacut.domain.ranking.model.ResultSnapshot
import com.santacut.domain.share.model.RecapDeckKind
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatKind
import com.santacut.domain.roast.model.RoastChip
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.roast.model.RoastSource
import com.santacut.domain.roast.model.RoastText
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 리캡 덱 순서와 장수, 모든 카드의 상단 바. */
class RecapResultTest {
    private val fallback = TestRoasts.catalog.fallback

    @Test
    fun `선물 판정과 배송 순서는 순위와 별도로 싣는다`() {
        val tied = ResultSnapshot("s", "me", "me", 2, 3, AT, AT)
        val gift = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = tied)
        val pending = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = null)
        val coal = resultOf(COAL, "[40,40,40,70]", emptyList(), snapshot = tied)

        assertTrue(gift.giftEligible)
        assertEquals(2, gift.top.rank)
        assertEquals(3, gift.deliverySequence)
        assertNull(pending.deliverySequence)
        assertEquals(false, coal.giftEligible)
        assertNull(coal.deliverySequence)
    }

    @Test
    fun `헤비 선물 덱은 숫자, 기록 셋, 착한 짓 넷, 나쁜 짓 셋, 캐릭터, 판정, 결론으로 열네 장이다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 4) + cards(EvidenceKind.CUT, 3), numbers = NUMBERS, stats = HEAVY)

        assertEquals(
            listOf("NUMBERS", "STAT", "STAT", "STAT", "REASON", "REASON", "REASON", "REASON", "CUT", "CUT", "CUT", "PERSONA", "VERDICT", "CONCLUSION"),
            result.cards.values.map { card -> card.kind.name },
        )
        assertEquals(listOf("TIME", "HABIT", "DAYS"), result.cards.values.filterIsInstance<RecapStatCard>().map(RecapStatCard::stat))
        assertEquals((0 until HEAVY_DECK).toList(), result.cards.values.map(RecapCard::index))
    }

    @Test
    fun `16차 리뷰 H2 - 기록 재료가 넉넉한 헤비 덱도 기록 카드는 네 장이고 서로 다른 지표다`() {
        val rich = TestRecapStats.builderOf(TestRecapStats.heavy.copy(style = MessageStyle(RICH_AVG, RICH_SHORT, RICH_BURST_AVG, RICH_BURST, RICH_QUESTION, RICH_EXCLAIM, RICH_LONGEST)))
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 2), numbers = NUMBERS, stats = rich)
        val stats = result.cards.values.filterIsInstance<RecapStatCard>()

        assertTrue(result.cards.values.size <= RecapCards.MAX_DECK_CARDS, result.cards.values.map { card -> card.kind.name }.toString())
        assertEquals(RecapCards.MAX_STAT_CARDS, stats.size, stats.map(RecapStatCard::metricKey).toString())
        assertEquals(stats.size, stats.map(RecapStatCard::metricKey).toSet().size, "기록 카드는 서로 다른 지표다")
    }

    @Test
    fun `헤비 컷 아래 덱은 숫자, 기록 셋, 착한 짓(살아남은 말) 둘, 나쁜 짓(깎인 말) 셋, 캐릭터, 판정, 결론이다`() {
        val result = resultOf(COAL, "[40,40,40,70]", cards(EvidenceKind.CUT, 3) + cards(EvidenceKind.KEEP, 2), numbers = NUMBERS, stats = HEAVY)

        assertEquals(
            listOf("NUMBERS", "STAT", "STAT", "STAT", "KEEP", "KEEP", "CUT", "CUT", "CUT", "PERSONA", "VERDICT", "CONCLUSION"),
            result.cards.values.map { card -> card.kind.name },
        )
    }

    @Test
    fun `말수 적은 사람은 착한 짓·나쁜 짓이 여덟 장이면 기록 카드를 두 장까지만 실어 덱이 열네 장을 넘지 않는다`() {
        val stats = TestRecapStats.builderOf(TestRecapStats.quiet)
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 4) + cards(EvidenceKind.CUT, 4), numbers = QUIET, stats = stats)

        assertTrue(stats.cards(null, 0, RecapCards.MAX_STAT_CARDS).size() >= 2)
        assertEquals(
            listOf("NUMBERS", "STAT", "STAT") + List(4) { "REASON" } + List(4) { "CUT" } + listOf("PERSONA", "VERDICT", "CONCLUSION"),
            result.cards.values.map { card -> card.kind.name },
            "2026-12-15: 착한 짓·나쁜 짓 여덟 장을 싣고 말수 적은 덱 상한을 열네 장으로 늘렸다",
        )
        assertEquals(RecapCards.MAX_QUIET_DECK_CARDS, result.cards.values.size)
        assertEquals(listOf("TIME", "HABIT"), result.cards.values.filterIsInstance<RecapStatCard>().map(RecapStatCard::stat).take(2), "15차: 말풍선 124개도 시간대 카드를 받는다")
        assertTrue(result.cards.values.filterIsInstance<RecapPersonaCard>().single().traits.size in 2..3, "18차: 사실 문장과 겹친 특징은 사실 되풀이 상한이 덜어 낸다")
    }

    @Test
    fun `조서 집계가 없는 결과는 숫자·기록·캐릭터 카드 없이 근거, 판정, 결론이다`() {
        val gift = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 2))
        val coal = resultOf(COAL, "[40,40,40,70]", cards(EvidenceKind.CUT, 3) + cards(EvidenceKind.KEEP, 1))

        assertEquals(listOf("REASON", "REASON", "REASON", "CUT", "CUT", "VERDICT", "CONCLUSION"), gift.cards.values.map { card -> card.kind.name })
        assertEquals(listOf("KEEP", "CUT", "CUT", "CUT", "VERDICT", "CONCLUSION"), coal.cards.values.map { card -> card.kind.name })
    }

    @Test
    fun `작가 프롬프트 4판 이전 옛 결과도 항목 점수 카드와 대체 결론으로 올바른 덱이 된다`() {
        val legacy = RoastContent("gift", RoastText("옛 판정 한 줄.", RoastSource.AI))
        val result = resultOf(GIFT, "[90,80,70,50]", emptyList(), numbers = NUMBERS, stats = HEAVY, base = legacy)

        assertEquals(
            listOf("NUMBERS", "STAT", "STAT", "STAT", "REASON", "PERSONA", "VERDICT", "CONCLUSION"),
            result.cards.values.map { card -> card.kind.name },
        )
        result.cards.values.filterIsInstance<RecapPersonaCard>().single().personaLine?.let { line ->
            assertTrue(FACT.containsMatchIn(line), "18차: 작가 한 줄이 없으면 덱 값을 엮은 서버 한 줄이거나 null이다: $line")
        }
        assertTrue(result.cards.values.filterIsInstance<RecapConclusionCard>().single().title.isNotBlank())
    }

    @Test
    fun `덱은 두 장에서 열다섯 장이고 판정과 결론으로 끝나며 컷 표 카드는 없고 착한 짓·나쁜 짓은 다섯 장 이하다`() {
        val inputs = listOf(null to null, NUMBERS to null, NUMBERS to HEAVY, QUIET to TestRecapStats.builderOf(TestRecapStats.quiet))
        val evidences = listOf(emptyList(), cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 3) + cards(EvidenceKind.KEEP, 2))
        val decks = listOf(GIFT, COAL).flatMap { score ->
            inputs.flatMap { (numbers, stats) -> evidences.map { evidence -> resultOf(score, "[60,60,60,60]", evidence, numbers = numbers, stats = stats) } }
        }

        decks.forEach { result ->
            val kinds = result.cards.values.map { card -> card.kind }
            assertTrue(kinds.size in MIN_DECK..MAX_DECK, kinds.toString())
            assertEquals(listOf(RecapCardKind.VERDICT, RecapCardKind.CONCLUSION), kinds.takeLast(2))
            assertTrue(result.cards.values.count { card -> card is RecapEvidenceCard } <= RoastEvidences.RECAP_CARDS, kinds.toString())
            assertTrue(kinds.count { kind -> kind == RecapCardKind.CUT } <= 3, kinds.toString())
            val quiet = (result.cards.values.first() as? RecapNumbersCard)?.let { card -> card.messageCount < RecapNumbers.QUIET_MESSAGES } == true
            assertTrue(!quiet || kinds.size <= RecapCards.MAX_QUIET_DECK_CARDS, kinds.toString())
            assertTrue(result.toDeck().cards.convertEach { card -> card.kind }.none { kind -> kind == RecapDeckKind.CUTLINE })
        }
    }

    @Test
    fun `조서 숫자가 있으면 맨 앞에 숫자 카드를 두고 순위를 싣는다`() {
        val numbers = RecapNumbers(3_412, null, 23)
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1), numbers = numbers)

        val card = result.cards.values.first() as RecapNumbersCard
        assertEquals(listOf("NUMBERS", "REASON", "PERSONA"), result.cards.values.take(3).map { found -> found.kind.name }, "18차: 깎인 말 항목 점수 카드는 싣지 않는다")
        assertEquals((0 until result.cards.values.size).toList(), result.cards.values.map(RecapCard::index))
        assertEquals("3,412개", card.bigValue)
        assertEquals("최장 23일 연속 단톡 출근", card.streakLine)
        val deckCard = result.toDeck().cards.convertEach { found -> found }.first()
        assertEquals(RecapDeckKind.NUMBERS, deckCard.kind)
        assertEquals(RANK, deckCard.rank)
        assertEquals("3,412개", deckCard.bigValue)
    }

    @Test
    fun `기록 카드 재료가 없으면 기록 카드가 없고 고정 마지막 한 줄은 말풍선 수와 최장 연속 사실 문장이 된다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1), numbers = NUMBERS)

        assertTrue(result.cards.values.none { card -> card is RecapStatCard })
        assertTrue(result.cards.values.filterIsInstance<RecapPersonaCard>().single().traits.all { trait -> trait == "최장 23일 연속" })
        val finalLine = result.cards.values.filterIsInstance<RecapConclusionCard>().single().finalLine
        assertTrue("3,412개" in finalLine && "23일" in finalLine, finalLine)
    }

    @Test
    fun `캐릭터 카드는 결론의 칭호·유형·대표 말과 작가의 캐릭터 한 줄, 기록 카드에 없는 사실 세 줄을 싣는다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 2), numbers = NUMBERS, stats = HEAVY, personaLine = PERSONA_LINE)
        val persona = result.cards.values.filterIsInstance<RecapPersonaCard>().single()
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()
        val pair = resultOf(GIFT, "[90,80,70,50]", emptyList(), numbers = NUMBERS, groupChat = false)

        assertEquals("올해의 단톡 캐릭터", persona.kicker)
        assertEquals(PERSONA_LINE, persona.personaLine)
        assertEquals(HEAVY_TRAITS, persona.traits)
        assertEquals(conclusion.title, persona.title)
        assertEquals(conclusion.archetypeCode, persona.archetypeCode)
        assertEquals(conclusion.heroQuote, persona.heroQuote)
        assertEquals("올해의 갠톡 캐릭터", pair.cards.values.filterIsInstance<RecapPersonaCard>().single().kicker)
    }

    @Test
    fun `15차 - 대표 칩이 기록 카드에 이미 나왔으면 캐릭터 카드는 칩을 싣지 않고 결론 카드는 다른 사실을 싣는다`() {
        val habit = HEAVY.cards(true, 0, RecapStatKind.entries.size).toList().first { stat -> stat.kind == RecapStatKind.HABIT }
        val hero = RoastChip("'ㄱㄱ'", habit.value)
        val base = currentContent(GiftVerdict(GIFT), cards(EvidenceKind.REASON, 1) + cards(EvidenceKind.CUT, 1), null, null, null)
        val content = base.copy(conclusion = base.conclusion?.copy(heroChipKey = habit.metricKey, heroChip = hero))
        val result = resultOf(GIFT, "[90,80,70,50]", emptyList(), numbers = NUMBERS, stats = HEAVY, base = content)
        val persona = result.cards.values.filterIsInstance<RecapPersonaCard>().single()
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertNull(persona.heroChipText)
        assertNull(conclusion.heroChipText, "헤비 덱은 남은 사실이 모두 이미 두 장에 나와 대표 칩 자리를 비운다")
    }

    @Test
    fun `15차 - 숫자 카드가 보여 주는 최장 연속은 요약 칸에만 한 번 더 싣고 캐릭터 특징에는 싣지 않는다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 2), numbers = NUMBERS, stats = HEAVY)
        val persona = result.cards.values.filterIsInstance<RecapPersonaCard>().single()
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertTrue(persona.traits.none { trait -> "연속" in trait }, persona.traits.toString())
        assertTrue(conclusion.highlights.values.any { item -> item.label == "최장 연속" })
    }

    @Test
    fun `판정 카드는 첫 박자와 미니 컷 표를 싣고 컷 아래 덱만 배송 한 줄을 싣는다`() {
        val gift = resultOf(GIFT, "[90,80,70,50]", emptyList()).cards.values.filterIsInstance<RecapVerdictCard>().single()
        val coal = resultOf(COAL, "[40,40,40,70]", emptyList()).cards.values.filterIsInstance<RecapVerdictCard>().single()

        assertEquals("착한 짓과 나쁜 짓을 달아 봤어요", gift.teaser)
        assertEquals(GIFT_GRADES, gift.bands.values.size)
        assertNull(gift.deliveryNote)
        assertEquals("선물은 내년 크리스마스로 예약됨", coal.deliveryNote)
        val cards = GRADE_SCORES.map { score -> RecapVerdictCard.of(GiftVerdict(score), "한 줄.", null) }
        assertEquals(GiftGrade.entries.map(GiftGrade::name), cards.map(RecapVerdictCard::gradeCode))
        cards.forEach { card ->
            assertEquals(card.gradeCode, card.bands.values[card.bandPosition].code)
            assertEquals(listOf(card.bandPosition), card.bands.values.indices.filter { index -> card.bands.values[index].current })
        }
    }

    @Test
    fun `결론 카드는 말풍선 수, 최장 연속, 기록 카드에 없는 사실로 요약 칸 넷을 싣고 조서 집계가 없으면 비운다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 3) + cards(EvidenceKind.CUT, 2), numbers = NUMBERS, stats = HEAVY)
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()
        val legacy = resultOf(GIFT, "[90,80,70,50]", emptyList())

        assertEquals(
            listOf(
                RecapHighlightResult("말풍선", "3,412개"), RecapHighlightResult("최장 연속", "23일"), RecapHighlightResult("올해 ㅋㅎ", "4,210개"),
                RecapHighlightResult("최고 연타", "17연타"), RecapHighlightResult("불탄 날", "하루 214개"),
            ),
            conclusion.highlights.values,
            "16차: 다섯째 칸부터는 특징에도 없는 사실로 채우고, 한 사실이 두 장을 넘지 않으면 다섯 칸에서 멈춘다",
        )
        assertTrue(legacy.cards.values.filterIsInstance<RecapConclusionCard>().single().highlights.values.isEmpty())
        assertTrue(legacy.toDeck().cards.convertEach { card -> card.highlights }.all { highlights -> highlights == null })
    }

    @Test
    fun `회귀 13차 - 1대1 덱의 공유 스냅숏에는 상대와 견준 값이 어느 칸에도 없고 본인 화면에는 있다`() {
        val room = RoomStats(PAIR_ROOM_MESSAGES, 2, 1, PAIR_OTHERS, RoomBuckets(PAIR_OTHERS, 0, 0, 0, 0), mapOf("gogo" to 0))
        val numbers = RecapNumbers(NUMBERS.messageCount, null, 23, room)
        val noted = cards(EvidenceKind.REASON, 2).map { card -> card.copy(chip = card.chip?.copy(note = "상대의 2배")) }
        val result = resultOf(GIFT, "[90,80,70,50]", noted + cards(EvidenceKind.CUT, 1), numbers = numbers,
            stats = TestRecapStats.builderOf(TestRecapStats.heavy.copy(room = room)), groupChat = true)

        val shared = TestDossiers.mapper.writeValueAsString(result.toDeck())
        val own = TestDossiers.mapper.writeValueAsString(result.cards.values)

        assertTrue(listOf("상대", "내 말").none { word -> word in shared }, shared)
        assertTrue("대화의" in own && "상대" in own, "본인 화면 리캡은 그대로 싣는다")
    }

    @Test
    fun `리캡 2판 덱의 공유 스냅숏은 캐릭터·판정·결론의 새 값을 그대로 싣는다`() {
        val result = resultOf(COAL, "[40,40,40,70]", cards(EvidenceKind.CUT, 2) + cards(EvidenceKind.KEEP, 1), numbers = NUMBERS, stats = HEAVY, personaLine = PERSONA_LINE)
        val shared = result.toDeck().cards.convertEach { card -> card }

        assertEquals(result.cards.values.map { card -> card.kind.name }, shared.map { card -> card.kind.name })
        val persona = shared.single { card -> card.kind == RecapDeckKind.PERSONA }
        assertEquals(PERSONA_LINE, persona.personaLine)
        assertEquals("올해의 단톡 캐릭터", persona.kicker)
        assertEquals(HEAVY_TRAITS, persona.traits)
        val verdict = shared.single { card -> card.kind == RecapDeckKind.VERDICT }
        assertEquals("선물은 내년 크리스마스로 예약됨", verdict.deliveryNote)
        assertEquals(GiftVerdict(COAL).grade().ordinal, verdict.bandPosition)
        assertEquals(GIFT_GRADES, verdict.bands?.convertEach { band -> band }?.size)
        assertEquals("착한 짓과 나쁜 짓을 달아 봤어요", verdict.teaser)
        val conclusion = shared.single { card -> card.kind == RecapDeckKind.CONCLUSION }
        assertEquals(HEAVY_HIGHLIGHTS, conclusion.highlights?.convertEach { highlight -> highlight }?.size)
    }

    @Test
    fun `근거가 없는 저활동 사용자는 이유 항목 점수 카드만 싣고 깎인 말·살아남은 말 항목 점수 카드는 싣지 않는다`() {
        val gift = resultOf(GIFT, "[90,80,70,50]", emptyList())
        val coal = resultOf(COAL, "[40,40,40,70]", emptyList())

        assertEquals(listOf("REASON", "VERDICT", "CONCLUSION"), gift.cards.values.map { card -> card.kind.name })
        assertEquals(listOf("VERDICT", "CONCLUSION"), coal.cards.values.map { card -> card.kind.name }, "18차: 못 한 것을 짚는 카드는 싣지 않는다")
        val statCard = gift.cards.values.filterIsInstance<RecapEvidenceCard>().first()
        assertNull(statCard.quote)
        assertEquals("공감 점수 90점", statCard.chipText)
        assertNull(statCard.dimTag)
    }

    @Test
    fun `회귀 - 참가자가 넷뿐인 4등은 상위 100퍼센트 대신 순위만 모든 공유 카드에 싣는다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = snapshot(4), participants = 4)

        assertEquals(RecapTopResult(4, null, 4, false), result.top)
        result.cards.toDeckCards(result.top, result.scoreText).convertEach { card ->
            assertEquals(4, card.rank)
            assertNull(card.topPercent)
        }
    }

    @Test
    fun `참가자가 백 명 이상이면 상위 비율을 싣는다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = snapshot(2), participants = 200)

        assertEquals(RecapTopResult(2, 1, 200, false), result.top)
    }

    @Test
    fun `근거 카드는 쪽 키커를 싣고 점수 장부인 영역 태그는 싣지 않는다`() {
        val thanks = RoastEvidence(EvidenceKind.CUT, null, "thanks_count", RoastChip("'고마워'", "0번"), null, "고마움실종상", "고맙다는 말이 실종됐다.",
            RoastSource.AI, ScoreDimension.RESPECTFUL_COMMUNICATION.key)
        val coal = resultOf(COAL, "[40,50,60,70]", listOf(thanks) + cards(EvidenceKind.KEEP, 1)).cards.values.filterIsInstance<RecapEvidenceCard>()
        val gift = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1)).cards.values.filterIsInstance<RecapEvidenceCard>()
        val shared = resultOf(COAL, "[40,50,60,70]", listOf(thanks)).toDeck().cards.convertEach { card -> card }.filter { card -> card.kind == RecapDeckKind.CUT }

        assertEquals(listOf("착한 짓"), coal.map(RecapEvidenceCard::kicker), "18차: '고마워' 0번 카드는 싣지 않는다")
        assertEquals("착한 짓", gift.first().kicker)
        assertTrue((coal + gift).all { card -> card.dimTag == null })
        assertEquals(emptyList(), shared.map { card -> card.kicker })
        assertTrue(shared.all { card -> card.dimTag == null })
    }

    @Test
    fun `회귀 - 석탄 덱은 호들갑 원탑 같은 신나는 유형 대신 같은 항목의 차분한 유형을 싣는다`() {
        assertEquals(Archetype.TREE_TOP_STAR, Archetype.CAROL_LEADER.forCoal())
        assertEquals(Archetype.GRINCH_APPRENTICE, Archetype.SANTA_CANDIDATE.forCoal())
        assertEquals(Archetype.FIREPLACE_KEEPER, Archetype.FIREPLACE_KEEPER.forCoal())
        val conclusion = resultOf(COAL, "[40,50,60,70]", emptyList()).cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertEquals(Archetype.ofName(conclusion.archetypeCode)?.forCoal(), Archetype.ofName(conclusion.archetypeCode))
    }

    @Test
    fun `최신 결과가 아직 순위에 오르지 않았으면 순위 없이 대기다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = null, participants = 0)

        assertEquals(RecapTopResult(null, null, null, true), result.top)
    }

    @Test
    fun `근거 카드는 쪽 안 순번을 갖고 영역 태그가 없으며 결론은 친구 소환 고정문과 해시태그 낱말을 싣는다`() {
        val result = resultOf(COAL, "[40,50,60,70]", cards(EvidenceKind.CUT, 2) + cards(EvidenceKind.KEEP, 1))
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()

        assertEquals(listOf(1, 1, 2), evidence.map(RecapEvidenceCard::ordinal))
        assertEquals(listOf(null, null, null), evidence.map(RecapEvidenceCard::dimTag))
        assertTrue(conclusion.friendCall in GiftVerdict.friendCallsOf(false, null), conclusion.friendCall)
        assertEquals(GiftVerdict(COAL).grade().tag, conclusion.bandTag)
    }

    @Test
    fun `판정 카드는 도장 문구와 서울 시각 도착 표시를 싣고 순위 표시는 상위 비율이 있을 때만 붙인다`() {
        val result = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 3))
        val verdict = result.cards.values.filterIsInstance<RecapVerdictCard>().single()

        assertEquals(GiftVerdict(GIFT).stamp(), verdict.stamp)
        assertEquals(AT, verdict.deliveryEta)
        assertEquals("11월 1일 오전 9:00", verdict.deliveryLabel)
        assertEquals("참가자 ${result.top.total}명 중 3등", result.top.rankLabel())
        assertEquals("참가자 4명 중 2등", RecapTopResult(2, null, 4L, false).rankLabel())
        assertEquals("참가자 중 3등", RecapTopResult(RANK, null, null, false).rankLabel())
        assertEquals("참가자 100명 중 3등 · 상위 12%", RecapTopResult(RANK, 12, 100L, false).rankLabel())
        assertEquals("참가자 126,000명 중 48,213등 · 상위 38%", RecapTopResult(48_213, 38, 126_000L, false).rankLabel(), "모집단(점수를 받은 산타컷 참가자 수)을 늘 밝힌다")
        assertNull(RecapTopResult(null, null, null, true).rankLabel())
    }

    @Test
    fun `모든 카드 종류의 공유 카드에 순위 표시를 싣고 순위 반영 전이면 곧 나올 등수다`() {
        val numbers = RecapNumbers(3_412, null, 23)
        val gift = resultOf(
            GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 2) + cards(EvidenceKind.CUT, 1), numbers = numbers,
            stats = TestRecapStats.builderOf(TestRecapStats.heavy),
        )
        val coal = resultOf(COAL, "[40,40,40,70]", cards(EvidenceKind.CUT, 2) + cards(EvidenceKind.KEEP, 1), numbers = numbers)
        val pending = resultOf(GIFT, "[90,80,70,50]", cards(EvidenceKind.REASON, 1), snapshot = null, participants = 0, numbers = numbers)

        val ranked = (gift.toDeck().cards.convertEach { card -> card } + coal.toDeck().cards.convertEach { card -> card })
        assertEquals(RecapDeckKind.entries.toSet() - RecapDeckKind.CUTLINE - JUDGMENT_DECK_KINDS, ranked.map { card -> card.kind }.toSet())
        assertTrue(ranked.all { card -> card.rankLabel == "참가자 ${PARTICIPANTS}명 중 ${RANK}등" }, ranked.toString())
        assertTrue(pending.toDeck().cards.convertEach { card -> card.rankLabel }.all { label -> label == RecapTopResult.PENDING_RANK })
        assertEquals(RecapTopResult.PENDING_RANK, RecapTopResult(null, null, null, true).cardLabel())
        assertEquals("참가자 100명 중 3등 · 상위 12%", RecapTopResult(RANK, 12, 100L, false).cardLabel())
    }

    @Test
    fun `석탄 판정 카드는 도착 시각과 표시가 없어도 도장 문구는 있다`() {
        val verdict = resultOf(COAL, "[40,40,40,70]", cards(EvidenceKind.CUT, 3)).cards.values.filterIsInstance<RecapVerdictCard>().single()

        assertNull(verdict.deliveryEta)
        assertNull(verdict.deliveryLabel)
        assertEquals(GiftVerdict(COAL).stamp(), verdict.stamp)
    }

    @Test
    fun `근거 카드는 칩 비교 문구를 싣고 결론 카드는 산타의 한마디를 늘 싣는다`() {
        val noted = cards(EvidenceKind.REASON, 3).mapIndexed { index, card -> if (index == 0) card.copy(chip = RoastChip("칩", "1번", "상위 8%급")) else card }
        val result = resultOf(GIFT, "[90,80,70,50]", noted)
        val evidence = result.cards.values.filterIsInstance<RecapEvidenceCard>()

        assertEquals("상위 8%급", evidence.first().chipNote)
        assertNull(evidence[1].chipNote)
        assertEquals(listOf("상위 8%급"), result.toDeck().cards.convertEach { card -> card.chipNote }.filterNotNull())
        val conclusion = result.cards.values.filterIsInstance<RecapConclusionCard>().single()
        assertTrue(conclusion.santaMemo?.isNotBlank() != false, "18차: 서버 대체 한마디는 빼고(null) 빈 글로 두지 않는다")
    }

    @Test
    fun `결론 마지막 한 줄의 순위 자리는 상단 순위 표시와 같은 꼴로 채우고 공유 카드에도 그대로 싣는다`() {
        val small = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = snapshot(2), participants = 4, finalLine = RANKED_FINAL)
        val large = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = snapshot(2), participants = 200, finalLine = RANKED_FINAL)
        val pending = resultOf(GIFT, "[90,80,70,50]", emptyList(), snapshot = null, finalLine = RANKED_FINAL)

        assertEquals("참가자 4명 중 2등", small.top.rankLabel())
        assertEquals("'고마워' 남발로 참가자 4명 중 2등 확정.", finalLineOf(small))
        assertEquals("'고마워' 남발로 참가자 중 2등 확정.", finalLineOf(large), "참가자가 많으면 마지막 한 줄 길이 안에 들게 수를 뺀다")
        assertEquals("'고마워' 남발로 곧 나올 등수 확정.", finalLineOf(pending))
        listOf(small, large, pending).forEach { result ->
            val shared = result.toDeck().cards.convertEach { card -> card.finalLine }.filterNotNull()
            assertEquals(listOf(finalLineOf(result)), shared)
            assertTrue((shared + finalLineOf(result)).none { line -> "{rank}" in line })
        }
    }

    private fun finalLineOf(result: RecapResult): String = result.cards.values.filterIsInstance<RecapConclusionCard>().single().finalLine

    private fun resultOf(
        hundredths: Int,
        components: String,
        evidence: List<RoastEvidence>,
        snapshot: ResultSnapshot? = snapshot(RANK),
        participants: Long = PARTICIPANTS,
        finalLine: String? = null,
        numbers: RecapNumbers? = null,
        stats: RecapStatBuilder? = null,
        personaLine: String? = null,
        groupChat: Boolean? = null,
        base: RoastContent? = null,
    ): RecapResult {
        val assessment = Assessment("me", "me", DataSource.KAKAO, hundredths, "판정", "한마디", components, AT, 6, null, 50, 2, null, null)
        val gift = GiftVerdict(hundredths)
        val profile = ResultProfile.of(assessment, snapshot, ResultPopulation.of(Assessments(listOf(assessment))), participants)
        val stored = base ?: currentContent(gift, evidence, finalLine, personaLine, groupChat)
        val content = stored.forDeck(gift, assessment.dimensionScores(), fallback)
        return assertNotNull(RecapResult.of(assessment, snapshot, profile, content, numbers, stats))
    }

    private fun currentContent(gift: GiftVerdict, evidence: List<RoastEvidence>, finalLine: String?, personaLine: String?, groupChat: Boolean?): RoastContent {
        val base = RoastContent.fallbackOf(gift, fallback)
        val conclusion = base.conclusion?.let { found ->
            found.copy(
                finalLine = finalLine?.let { line -> RoastText(line, RoastSource.AI) } ?: found.finalLine,
                personaLine = personaLine?.let { line -> RoastText(line, RoastSource.AI) },
            )
        }
        return base.copy(evidence = RoastEvidences(evidence), conclusion = conclusion, groupChat = groupChat)
    }

    private fun cards(kind: EvidenceKind, count: Int): List<RoastEvidence> = List(count) { index ->
        RoastEvidence(kind, index + 1, "${kind.key}_$index", RoastChip("칩", "${index + 1}번"), "말풍선 $index", "산타인정상", "산타도 인정한다.", RoastSource.AI)
    }

    private fun snapshot(rank: Int): ResultSnapshot = ResultSnapshot("s", "me", "me", rank, rank, AT, AT)

    companion object {
        /** 심판 덱(3판) 카드 종류. 덱 2판 결과에는 없다. */
        private val JUDGMENT_DECK_KINDS = RecapDeckKind.entries.dropWhile { kind -> kind != RecapDeckKind.JUDGMENT }.toSet()

        private const val GIFT = 7373
        private const val RANKED_FINAL = "'고마워' 남발로 {rank} 확정."
        private const val COAL = 4200
        private const val RANK = 3
        private const val PARTICIPANTS = 10L
        private const val MIN_DECK = 2
        private val FACT = Regex("[0-9]|'[^']+'")
        private const val MAX_DECK = 15
        private const val HEAVY_DECK = 14
        private const val RICH_AVG = 40.0
        private const val RICH_SHORT = 0.05
        private const val RICH_BURST_AVG = 6.0
        private const val RICH_BURST = 40
        private const val RICH_QUESTION = 0.45
        private const val RICH_EXCLAIM = 0.35
        private const val RICH_LONGEST = 900
        private const val HEAVY_HIGHLIGHTS = 5
        private const val GIFT_GRADES = 6
        private val GRADE_SCORES = listOf(9500, 8000, 7000, 6000, 5200, 4000)
        private val HEAVY_TRAITS = listOf("평균 11자", "밤 11시 출몰", "'ㄱㄱ' 141번")
        private const val PERSONA_LINE = "새벽 두 시에 혼자 '빨리'를 외치는 사람."
        private val NUMBERS = RecapNumbers(3_412, null, 23)
        private const val PAIR_OTHERS = 3_000
        private const val PAIR_ROOM_MESSAGES = 6_412
        private val QUIET = RecapNumbers(124, null, 2)
        private val HEAVY: RecapStatBuilder by lazy { TestRecapStats.builderOf(TestRecapStats.heavy) }
        private val AT: Instant = Instant.parse("2026-11-01T00:00:00Z")
    }
}
