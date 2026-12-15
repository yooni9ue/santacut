package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.roast.model.ConclusionDraft
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.PhraseFactSpec
import com.santacut.domain.roast.model.RecapDetailFacts
import com.santacut.domain.roast.model.RecapDetails
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatKind
import com.santacut.domain.roast.model.RecapStats
import com.santacut.domain.roast.model.RecapSummary
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.roast.model.RoastSource
import com.santacut.domain.roast.model.RoastText
import com.santacut.domain.share.model.RecapDeckCards
import java.time.Instant

/**
 * 리캡 카드 덱의 순서. 카드 종류 순서를 정하는 유일한 곳이다. 덱의 뼈대는 착한 짓 → 나쁜 짓 → 산타 판정이고, 숫자와 기록은 그 앞의 도입부다(리캡 덱 설계, 2026-12-15).
 * 숫자 카드, 기록 카드(입버릇, 시간대, 날짜, 스타일 가운데 데이터가 받쳐 주는 것), 착한 짓 카드(선물 덱은 이유, 컷 아래 덱은 살아남은 말),
 * 나쁜 짓 카드(깎인 말, [RoastEvidences.forRecap]), 캐릭터 카드, 판정(미니 컷 표를 싣는다), 결론(요약) 순이다.
 * 조서 집계가 없으면 숫자·기록 카드가 빠지고, 특징도 캐릭터 한 줄도 없으면 캐릭터 카드가 빠진다.
 * 덱은 [MAX_DECK_CARDS]장을 넘지 않고(2026-12-15 오너 요구 "국밥처럼 채워"로 11장에서, "착한 짓 나쁜 짓 항목 더"로 15장에서 늘렸다), 말수 적은 사람([RecapNumbers.isQuiet])은 [MAX_QUIET_DECK_CARDS]장을 넘지 않는다.
 * 착한 짓·나쁜 짓 카드가 먼저 자리를 잡고, 남는 자리만큼 기록 카드를 많아야 [MAX_STAT_CARDS]장, 우선순위(입버릇, 시간대, 날짜, 스타일)로 싣는다.
 * 헤비 사용자는 숫자 1 + 기록 4 + 착한 짓 4·나쁜 짓 4 + 캐릭터·판정·결론 3 = 16장이다.
 * 기록 카드는 데이터가 받쳐 줄 때만 생기고(큰 값과 설명 한 줄이 없으면 뺀다, [RecapStat.isShowable]) 상한보다 적을 수 있다.
 * 숫자·기록 카드에는 보조 사실을 두세 줄씩 나눠 싣고([RecapDetails]), 덱 되풀이 상한([RecapRepeatBudget])으로 대표 입버릇이 두 장 넘게 나오지 않게 한 뒤,
 * 그래도 넘치면 그 입버릇이 든 카드를 뒤에서부터 뺀다(쪽의 하나뿐인 근거 카드는 기록 카드보다 늦게 뺀다). 말풍선도 칩도 없는 근거 카드는 뺀다.
 * 조서 집계가 있으면 착한 짓·나쁜 짓 쪽마다 [RoastEvidences.MAX_PER_SIDE]장이 안 되는 자리를 서버 카드 후보([RoastContent.spares], 서버가 센 칩과 대체 문장)로 채운다.
 * 후보가 모자라면 그만큼 적게 싣는다(숫자를 지어내지 않는다).
 * 마지막으로 쪽 키커(착한 짓 1)를 매기고 결론 카드의 착한 짓·나쁜 짓 칸과 요약 목록(쪽마다 많아야 [TOP_PICKS]개)을 덱의 카드로 채운다([withSides]). 결론 카드에는 판정 카드의 선물 도착 표시도 옮긴다.
 * 로그인 사용자 리캡 응답과 공유 링크 카드 스냅숏([toDeckCards])이 모두 이 목록을 따른다.
 */
data class RecapCards(val values: List<RecapCard>, val pair: Boolean = false) {
    /**
     * 공유 링크에 저장할 카드 목록. 순서와 index는 그대로이고 모든 카드에 상단 바 [top]과 그 순위 표시([RecapTopResult.cardLabel])를 싣는다.
     * 둘이 나눈 대화([pair])면 상대 말에서 나온 비교를 뺀다([RecapPartnerNotes]).
     */
    fun toDeckCards(top: RecapTopResult, scoreText: String): RecapDeckCards =
        RecapDeckCards(values.map { card -> card.toDeckCard(top, scoreText).let { deck -> if (pair) RecapPartnerNotes.publicOf(deck) else deck } })

    /**
     * 작가 문장을 기다리는 동안 보여 줄 앞부분. 서버 집계로만 만든 숫자·기록 카드만 남겨, 대체 문장이 완성본처럼 보이지 않게 한다.
     * 숫자·기록 카드가 하나도 없으면(조서 집계 없음) 빈 덱 대신 점수와 컷 표를 싣는 판정 카드 한 장을 남긴다. index는 0부터 다시 매긴다.
     */
    fun pendingPart(): RecapCards {
        val head = values.filter { card -> card.kind in SERVER_KINDS }.ifEmpty { values.filter { card -> card.kind == RecapCardKind.VERDICT } }
        return RecapCards(head.mapIndexed { index, card -> card.at(index) }, pair)
    }

    companion object {
        /** 작가 문장 없이 서버 집계로만 만드는 카드 종류. 심판 덱(3판)은 착한 짓·나쁜 짓 대표 카드만 작가 문장을 기다린다. */
        private val SERVER_KINDS = setOf(
            RecapCardKind.NUMBERS, RecapCardKind.STAT, RecapCardKind.JUDGMENT, RecapCardKind.SCORE_BREAKDOWN, RecapCardKind.ROOM_TITLES, RecapCardKind.SCENE_OF_YEAR,
            RecapCardKind.ACTIVITY, RecapCardKind.RELATION, RecapCardKind.GIFT_SENTENCE, RecapCardKind.SHARE_SUMMARY, RecapCardKind.GROUP_TABLE,
        )

        /** 덱 장수 상한. 기록 카드는 이 안에 남는 자리만큼만 싣는다. */
        const val MAX_DECK_CARDS = 18

        /** 말수 적은 사람의 덱 장수 상한. 착한 짓·나쁜 짓이 여덟 장이면 기록 카드는 두 장까지다. */
        const val MAX_QUIET_DECK_CARDS = 14

        /** 결론 카드의 착한 짓·나쁜 짓 요약 목록(top_nice, top_naughty)에 싣는 쪽마다의 카드 수 상한. */
        const val TOP_PICKS = 3

        /** 기록 카드 뒤에 늘 붙는 캐릭터·판정·결론 카드 수. 캐릭터 카드가 빠지는 옛 결과는 한 자리가 남지만 기록 카드도 없다. */
        private const val TAIL_CARDS = 3

        /** 기록 카드 장수 상한. Wrapped처럼 한 장에 기록 하나를 싣는다. */
        const val MAX_STAT_CARDS = 4

        /**
         * 판정 [gift], 덱에 맞춘 팩폭 내용 [content], 꾸밈 값 [profile], 선물 도착 예정 시각 [eta]로 덱을 만든다. [seed]는 참가자마다 다른 값으로,
         * 친구 소환 문구([GiftVerdict.friendCall])와 숫자·기록 카드 문구를 고른다. 조서 숫자 [numbers]가 없으면(조서 집계 없음) 숫자 카드를 빼고,
         * 기록 카드 재료 [stats]가 없으면 기록 카드를 뺀다. [rank]는 결론 마지막 한 줄의 순위 자리를 채울 순위 말([RecapTopResult.rankWording])이다.
         * 캐릭터 특징과 결론 요약 칸은 덱의 기록 카드가 보여 준 사실을 되도록 피해 고른다([RecapSummary]). 근거 카드는 대표 버릇이 아닌 카드를 먼저 고른다.
         * 대표 칩이 기록 카드나 근거 카드에 이미 나왔으면 캐릭터 카드에는 대표 칩을 싣지 않고, 결론 카드에는 아직 덜 쓴 다른 사실을 대표 칩 자리에 싣는다
         * ([RecapSummary.spareHeroFact], 15차: '뭐임' 38번이 세 장에 찍혔다). 칭호와 대표 말풍선은 그대로 둔다.
         * 대화 종류는 여기서 한 번 정해 모든 카드에 넘긴다: 방 집계가 있으면 사람 수로, 없으면 저장한 값으로([RecapNumbers.groupChatOf]).
         * 숫자·기록 카드의 보조 사실은 덱의 다른 자리가 쓴 사실을 세어 한 사실이 두 장을 넘지 않게 나누고([RecapDetails]), 마지막에 대표 입버릇 되풀이를 [replacements]로 줄인다.
         */
        fun of(
            gift: GiftVerdict,
            content: RoastContent,
            profile: ResultProfile,
            eta: Instant?,
            seed: Int,
            rank: String,
            numbers: RecapNumbers?,
            stats: RecapStatBuilder? = null,
            replacements: RecapReplacements = RecapReplacements.NONE,
        ): RecapCards {
            val groupChat = numbers?.groupChatOf(content.groupChat) ?: content.groupChat
            val allStats = stats?.cards(groupChat, seed, Int.MAX_VALUE)?.showable() ?: RecapStats.EMPTY
            val spares = content.spares?.toList().orEmpty()
            val picked = content.evidence.forRecap(gift.passed, content.conclusion?.heroChipKey).toList().filterNot(::isMissedHabit)
            val evidence = withSpareSides(picked, spares.filter { card -> RoastEvidences.limitOf(card.kind, gift.passed) > 0 }, heroWordsOf(allStats, content))
            val shown = allStats.limitedTo(statRoomOf(numbers, (if (numbers == null) 0 else 1) + evidence.size))
            val summary = RecapSummary(
                shown, allStats.except(shown), numbers, stats?.extraFacts().orEmpty(), evidence.map(RoastEvidence::chipKey).toSet(), content.conclusion?.heroChipKey,
            )
            val conclusion = conclusionOf(gift, content, profile, Ending(groupChat, seed, rank, numbers?.organizerLike(groupChat) ?: (groupChat != false)), summary)
            val heroWords = heroWordsOf(shown, content)
            val persona = conclusion?.let { card ->
                RecapPersonaCard.of(
                    card, content.conclusion?.personaLine?.text, summary.traits(), groupChat, card.heroChipText.takeUnless { summary.repeatsHero() },
                    habitPhrasesOf(shown) - heroWords.toSet(), profile.participantCount,
                )
            }
            val details = RecapDetails(stats?.detailFacts().orEmpty(), usedKeysOf(shown, summary, evidence), heroWords.toSet())
            val head = listOfNotNull(numbers?.let { found -> RecapNumbersCard.of(found, groupChat, seed, details.next(null, NUMBERS_KEYS)) })
            val statCards = shown.toList().map { stat -> RecapStatCard.of(stat, details.next(stat.kind, stat.coveredKeys())) }
            val verdict = RecapVerdictCard.of(gift, content.verdictLine.text, eta)
            val tail = evidence.mapIndexed { position, item -> evidenceCard(item, evidence.take(position)) } +
                listOfNotNull(persona, verdict, conclusion?.copy(deliveryLabel = verdict.deliveryLabel))
            val serverMade = replacements.plus(serverTextsOf(content, rank))
            val budgeted = RecapRepeatBudget(heroWords, serverMade, groupChat == false, sceneWordsOf(evidence, heroWords)).applyTo(head + statCards + tail)
            val cards = RecapFactBudget.applyTo(RecapPlainLines(serverMade, seed, stats?.let { builder -> builder::accepts } ?: { true }).applyTo(budgeted))
            val deckLimit = if (numbers?.isQuiet() == true) MAX_QUIET_DECK_CARDS else MAX_DECK_CARDS
            return RecapCards(withSides(cards, heroWords, spares, deckLimit).mapIndexed { index, card -> card.at(index) }, groupChat == false)
        }

        /**
         * 착한 짓·나쁜 짓 쪽마다 [evidence]가 [RoastEvidences.MAX_PER_SIDE]장이 안 되면 서버 카드 후보 [spares]에서 그 쪽 카드를 차례로 더한 목록
         * (2026-12-15 운영 피드백: 나쁜 짓 0장 덱, 오너 요구 "착한 짓 나쁜 짓 항목 더"). 후보는 서버가 센 칩(0번·보통보다 적은 쪽 칩은 없다)이라 숫자를 지어내지 않는다.
         * 덱 카드가 이미 쓴 칩(같은 key나 같은 칩 글자), 못 한 것을 짚는 카드([isMissedHabit]), 대표 말 [heroWords]가 든 후보는 건너뛴다.
         * 덱 순서(착한 짓 다음 나쁜 짓, 쪽 안에서는 작가 카드 다음 후보)를 지킨다. 맞는 후보가 모자라면 그만큼 적게 싣는다.
         */
        private fun withSpareSides(evidence: List<RoastEvidence>, spares: List<RoastEvidence>, heroWords: List<String>): List<RoastEvidence> =
            RecapSide.entries.fold(evidence) { cards, side ->
                val room = RoastEvidences.MAX_PER_SIDE - cards.count { card -> RecapSide.of(card.kind) == side }
                val fills = spares.filter { card -> RecapSide.of(card.kind) == side && !isMissedHabit(card) && !mentionsAny(spareTexts(card), heroWords) }
                    .fold(emptyList<RoastEvidence>()) { picked, card -> if (picked.size < room && isFresh(card, cards + picked)) picked + card else picked }
                (cards + fills).sortedBy { card -> if (card.kind.isNice()) 0 else 1 }
            }

        /** 후보 [card]의 칩이 덱 카드 [cards]가 아직 쓰지 않은 칩인지(같은 key도 같은 칩 글자도 없다). */
        private fun isFresh(card: RoastEvidence, cards: List<RoastEvidence>): Boolean =
            cards.none { other -> other.chipKey == card.chipKey || (card.chip != null && other.chip?.text() == card.chip.text()) }

        private fun spareTexts(card: RoastEvidence): List<String> = listOfNotNull(card.quote, card.chip?.text(), card.label, card.line)

        private fun mentionsAny(texts: List<String>, words: List<String>): Boolean =
            texts.any { text -> words.any { word -> RecapRepeatBudget.mentionsWord(text, word) } }

        /**
         * 착한 짓·나쁜 짓 카드를 마무리한 덱. 말풍선도 칩도 없는 근거 카드를 빼고, 대표 말 [heroWords]가 여전히 [RecapRepeatBudget.MAX_CARDS]장 넘게 나오면
         * 그 말이 든 카드를 뺀다([withinHeroBudget]). 한쪽이 비면 서버 카드 후보로 다시 채운다([withLateSpares]). 남은 카드에 쪽 안 순번과 키커(착한 짓 1, 쪽에 한 장이면 착한 짓)를 매기고,
         * 결론 카드의 착한 짓·나쁜 짓 칸에 덱의 첫 착한 짓·나쁜 짓 카드 값을 옮긴다(없는 쪽은 null). 칸도 되풀이 상한에 들어간다([withSide]).
         */
        private fun withSides(cards: List<RecapCard>, heroWords: List<String>, spares: List<RoastEvidence>, deckLimit: Int): List<RecapCard> {
            val present = cards.filterNot { card -> card is RecapEvidenceCard && card.isEmpty() }
            val trimmed = withLateSpares(heroWords.fold(present, ::withinHeroBudget), spares, heroWords, deckLimit)
            val totals = trimmed.filterIsInstance<RecapEvidenceCard>().groupingBy(RecapEvidenceCard::side).eachCount()
            val numbered = trimmed.mapIndexed { index, card ->
                if (card !is RecapEvidenceCard) {
                    card
                } else {
                    val ordinal = trimmed.take(index).count { previous -> previous is RecapEvidenceCard && previous.side == card.side } + 1
                    card.numbered(ordinal, totals[card.side] ?: 1)
                }
            }
            val sided = withSide(withSide(numbered, RecapSide.NICE, heroWords), RecapSide.NAUGHTY, heroWords)
            return withTop(withTop(sided, RecapSide.NICE, heroWords), RecapSide.NAUGHTY, heroWords)
        }

        /**
         * 결론 카드의 [side] 요약 목록(top_nice·top_naughty)을 그 쪽 카드 값으로 덱 순서대로 많아야 [TOP_PICKS]개 채운 덱(2026-12-15 오너 요구 "착한 짓 나쁜 짓 항목 더").
         * 한 값을 더해 대표 말 [heroWords]가 든 카드가 [RecapRepeatBudget.MAX_CARDS]장(이미 넘었으면 지금 장수)을 넘게 되면 그 값은 건너뛴다.
         */
        private fun withTop(cards: List<RecapCard>, side: RecapSide, heroWords: List<String>): List<RecapCard> {
            val picks = cards.filterIsInstance<RecapEvidenceCard>().filter { card -> card.side == side }.map(RecapEvidenceCard::toPick)
            val withinBudget = { deck: List<RecapCard> -> heroWords.all { word -> heroCount(deck, word) <= maxOf(RecapRepeatBudget.MAX_CARDS, heroCount(cards, word)) } }
            val top = picks.fold(emptyList<RecapSidePick>()) { chosen, pick ->
                if (chosen.size < TOP_PICKS && withinBudget(withTopPicks(cards, side, chosen + pick))) chosen + pick else chosen
            }
            return withTopPicks(cards, side, top)
        }

        private fun withTopPicks(cards: List<RecapCard>, side: RecapSide, picks: List<RecapSidePick>): List<RecapCard> = cards.map { card ->
            when {
                card !is RecapConclusionCard -> card
                side == RecapSide.NICE -> card.copy(topNice = picks)
                else -> card.copy(topNaughty = picks)
            }
        }

        /**
         * 결론 카드의 [side] 칸을 그 쪽 첫 카드 값으로 채운 덱. 칸을 채워 대표 말 [heroWords]가 든 카드가 [RecapRepeatBudget.MAX_CARDS]장을 넘게 되면
         * 말풍선·칩에 대표 말이 없는 그 쪽 첫 카드를 싣고, 그런 카드가 없으면 칸을 비운다(null).
         */
        private fun withSide(cards: List<RecapCard>, side: RecapSide, heroWords: List<String>): List<RecapCard> {
            val picks = cards.filterIsInstance<RecapEvidenceCard>().filter { card -> card.side == side }.map(RecapEvidenceCard::toPick)
            val first = withPick(cards, side, picks.firstOrNull())
            val overBudget = heroWords.any { word -> heroCount(first, word) > maxOf(RecapRepeatBudget.MAX_CARDS, heroCount(cards, word)) }
            if (!overBudget) return first
            val clean = picks.firstOrNull { pick -> listOfNotNull(pick.quote, pick.chipText).none { text -> heroWords.any { word -> RecapRepeatBudget.mentionsWord(text, word) } } }
            return withPick(cards, side, clean)
        }

        private fun withPick(cards: List<RecapCard>, side: RecapSide, pick: RecapSidePick?): List<RecapCard> = cards.map { card ->
            when {
                card !is RecapConclusionCard -> card
                side == RecapSide.NICE -> card.copy(bestNice = pick)
                else -> card.copy(worstNaughty = pick)
            }
        }

        /** 대표 말 [word]가 보이는 글에 든 카드 수. */
        private fun heroCount(cards: List<RecapCard>, word: String): Int =
            cards.count { card -> RecapCardTexts.of(card).any { text -> RecapRepeatBudget.mentionsWord(text, word) } }

        /**
         * 대표 말 [word]가 든 카드가 [RecapRepeatBudget.MAX_CARDS]장 안이 될 때까지 그 말이 든 카드를 뒤에서부터 뺀 덱. 쪽에 한 장 넘게 남는 근거 카드를 먼저 빼고,
         * 그 말이 든 근거 카드가 쪽의 하나뿐인 카드만 남았으면 기록 카드를 먼저 빼고, 그래도 넘치면 그 카드를 뺀다(2026-12-15: 하나뿐인 나쁜 짓 카드가 빠져 나쁜 짓이 0장이 됐다).
         * 그 말이 든 근거 카드가 없으면 그대로다.
         */
        private tailrec fun withinHeroBudget(cards: List<RecapCard>, word: String): List<RecapCard> {
            val mentions = { card: RecapCard -> RecapCardTexts.of(card).any { text -> RecapRepeatBudget.mentionsWord(text, word) } }
            if (cards.count(mentions) <= RecapRepeatBudget.MAX_CARDS) return cards
            val sideCount = { card: RecapEvidenceCard -> cards.count { other -> other is RecapEvidenceCard && other.side == card.side } }
            val sole = cards.lastOrNull { card -> card is RecapEvidenceCard && mentions(card) } ?: return cards
            val last = cards.lastOrNull { card -> card is RecapEvidenceCard && sideCount(card) > 1 && mentions(card) }
                ?: cards.lastOrNull { card -> card is RecapStatCard && mentions(card) } ?: sole
            return withinHeroBudget(cards.filterNot { card -> card === last }, word)
        }

        /**
         * 대표 말 상한이 한쪽의 하나뿐인 근거 카드를 뺐으면 대표 말 [heroWords]가 없는 서버 카드 후보 [spares]로 그 쪽을 다시 채운 덱. 덱이 [deckLimit]장을 넘으면
         * 마지막 기록 카드를 뺀다. 착한 짓은 첫 나쁜 짓 카드 앞(없으면 캐릭터·판정·결론 앞), 나쁜 짓은 캐릭터·판정·결론 앞에 넣는다.
         */
        private fun withLateSpares(cards: List<RecapCard>, spares: List<RoastEvidence>, heroWords: List<String>, deckLimit: Int): List<RecapCard> {
            val evidence = cards.filterIsInstance<RecapEvidenceCard>()
            val shownChips = evidence.map(RecapEvidenceCard::chipText).toSet()
            return RecapSide.entries.fold(cards) { deck, side ->
                if (deck.any { card -> card is RecapEvidenceCard && card.side == side }) return@fold deck
                val spare = spares.firstOrNull { card ->
                    RecapSide.of(card.kind) == side && card.chip?.text() !in shownChips && !mentionsAny(spareTexts(card), heroWords)
                } ?: return@fold deck
                withinDeckLimit(inserted(deck, RecapEvidenceCard.of(spare, 1)), deckLimit)
            }
        }

        private fun inserted(cards: List<RecapCard>, card: RecapEvidenceCard): List<RecapCard> {
            val tailAt = cards.indexOfFirst { other -> other.kind in TAIL_KINDS }.takeIf { at -> at >= 0 } ?: cards.size
            val at = if (card.side == RecapSide.NICE) cards.indexOfFirst { other -> other.kind == RecapCardKind.CUT }.takeIf { found -> found in 0 until tailAt } ?: tailAt else tailAt
            return cards.take(at) + card + cards.drop(at)
        }

        private tailrec fun withinDeckLimit(cards: List<RecapCard>, deckLimit: Int): List<RecapCard> {
            if (cards.size <= deckLimit) return cards
            val last = cards.lastOrNull { card -> card is RecapStatCard } ?: return cards
            return withinDeckLimit(cards.filterNot { card -> card === last }, deckLimit)
        }

        /** 근거 카드 뒤에 오는 카드 종류. 늦게 채우는 착한 짓·나쁜 짓 카드는 이 앞에 넣는다. */
        private val TAIL_KINDS = setOf(RecapCardKind.PERSONA, RecapCardKind.VERDICT, RecapCardKind.CONCLUSION)

        /**
         * 못 한 것을 짚는 근거 카드인지(18차, 축하 덱이라 싣지 않는다). 0번 칩('고마워' 0번)과 말풍선 없는 깎인 말·살아남은 말 항목 점수 카드('협력 점수 44점')다.
         * 이유 카드의 항목 점수('공감 점수 90점')는 잘한 것이라 남긴다.
         * 18차 심사: '고맙다는 말을 끝내 아꼈음', '협력 점수는 끝내 살아남았음' 카드가 덱을 성적표처럼 만들었다.
         */
        private fun isMissedHabit(evidence: RoastEvidence): Boolean =
            (evidence.isDimensionFiller() && evidence.kind != EvidenceKind.REASON) || evidence.chip?.count() == 0

        /**
         * 저장한 서버 대체 문장(출처가 FALLBACK인 판정 한 줄, 칭호, 마지막 한 줄, 산타의 한마디, 캐릭터 한 줄, 근거 한 줄). 대체 문장은 입버릇 한 자리만 채운 틀이라
         * 여러 덱에 같은 꼴로 찍힌다(18차). 조회 때 고정 문장처럼 보고 덱 값 사실 문장으로 바꾸거나 뺀다([RecapPlainLines]). 마지막 한 줄은 순위 [rank]를 채운 꼴로 센다.
         */
        private fun serverTextsOf(content: RoastContent, rank: String): List<String> {
            val conclusion = content.conclusion
            val texts = listOfNotNull(content.verdictLine, conclusion?.title, conclusion?.santaMemo, conclusion?.personaLine)
                .filter { text -> text.source == RoastSource.FALLBACK }.map(RoastText::text)
            val finalLine = conclusion?.finalLine?.takeIf { text -> text.source == RoastSource.FALLBACK }?.let { text -> ConclusionDraft.withRank(text.text, rank) }
            val lines = content.evidence.toList().filter { evidence -> evidence.source == RoastSource.FALLBACK }.map(RoastEvidence::line)
            return texts + listOfNotNull(finalLine) + lines
        }

        /** 숫자 카드가 보여 주는 사실 key(말풍선 수, 최장 연속, 방 지분·순위). 숫자 카드 보조 사실에서 뺀다. */
        private val NUMBERS_KEYS = setOf(
            DossierMetric.MESSAGE_COUNT.key, RecapDetailFacts.STREAK_KEY, RecapNumbers.ROOM_SHARE_KEY, RecapDetailFacts.ROOM_RANK_KEY,
        )

        /** 덱에서 보조 사실 말고 이미 사실을 보여 준 자리의 key(기록 카드마다, 요약 칸·특징, 근거 칩, 숫자 카드). 카드마다 한 번씩 센다. */
        private fun usedKeysOf(shown: RecapStats, summary: RecapSummary, evidence: List<RoastEvidence>): List<String> =
            shown.toList().flatMap { stat -> stat.coveredKeys() } + summary.usedKeys() + evidence.map(RoastEvidence::chipKey) + NUMBERS_KEYS

        /**
         * 덱 되풀이 상한이 세는 대표 말. 입버릇 기록 카드의 입버릇과 결론 대표 칩의 입버릇(입버릇 칩이 아니면 칩 이름, 예: ㅋ 밀도)이다.
         */
        private fun heroWordsOf(shown: RecapStats, content: RoastContent): List<String> {
            val habit = shown.toList().firstOrNull { stat -> stat.kind == RecapStatKind.HABIT && stat.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX) }
                ?.let { stat -> QUOTED.find(stat.bigValue)?.groupValues?.get(1) }
            val chip = content.conclusion?.heroChip?.let { found -> found.quotedPhrase() ?: found.label.takeIf { label -> label.length >= MIN_LABEL_WORD } }
            return listOfNotNull(habit, chip).distinct()
        }

        private val QUOTED = Regex("'([^']+)'")

        /** 입버릇 기록 카드 순위 줄(없으면 큰 값)의 입버릇. 캐릭터 서버 한 줄에 엮는다. */
        private fun habitPhrasesOf(shown: RecapStats): List<String> {
            val habit = shown.toList().firstOrNull { stat -> stat.kind == RecapStatKind.HABIT && stat.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX) } ?: return emptyList()
            return (habit.ranking.ifEmpty { listOf(habit.bigValue) }).mapNotNull { text -> QUOTED.find(text)?.groupValues?.get(1) }
        }

        /**
         * 근거 카드 말풍선의 장면 낱말(한글 두 글자 이상, 끝 조사 한 글자는 뗀다). 덱 되풀이 상한이 대표 말처럼 두 장까지만 둔다(17차).
         * '진짜'·'그냥'처럼 어디에나 붙는 말은 [COMMON_WORDS]로 뺀다. 대표 말 [heroWords]와 겹치는 낱말은 대표 말 상한이 따로 세므로 뺀다
         * (18차: '빨리'를 장면 낱말로도 세어 '빨리독촉꾼' 칭호까지 고정 칭호로 바꿨다).
         */
        private fun sceneWordsOf(evidence: List<RoastEvidence>, heroWords: List<String>): List<String> =
            evidence.mapNotNull(RoastEvidence::quote)
                .flatMap { quote -> SCENE_WORD.findAll(quote).map { match -> stemOf(match.value) } }
                .filter { word -> word.length >= MIN_SCENE_WORD && word !in COMMON_WORDS }
                .filterNot { word -> heroWords.any { hero -> word.startsWith(hero) || hero.startsWith(word) } }
                .distinct()

        private fun stemOf(word: String): String = if (word.length > MIN_SCENE_WORD && word.last() in PARTICLE_ENDS) word.dropLast(1) else word

        private val SCENE_WORD = Regex("[가-힣]{2,}")
        private const val MIN_SCENE_WORD = 2
        private const val PARTICLE_ENDS = "은는이가을를에도만로의와과랑"
        private val COMMON_WORDS = setOf(
            "진짜", "그냥", "근데", "나도", "너무", "완전", "오늘", "내일", "우리", "이거", "그거", "저거", "아니", "그래", "그럼", "다들", "산타", "올해", "정말", "약간",
        )

        /** 대표 말로 세는 칩 이름의 최소 길이. 'ㅋ'처럼 짧은 이름은 다른 글에 흔히 섞인다. */
        private const val MIN_LABEL_WORD = 3

        /** 기록 카드 자리. 덱 상한(말수 적은 사람은 [MAX_QUIET_DECK_CARDS])에서 앞뒤 카드 [others]장과 캐릭터·판정·결론을 뺀 만큼, 많아야 [MAX_STAT_CARDS]장이다. */
        private fun statRoomOf(numbers: RecapNumbers?, others: Int): Int {
            val deckLimit = if (numbers?.isQuiet() == true) MAX_QUIET_DECK_CARDS else MAX_DECK_CARDS
            return (deckLimit - others - TAIL_CARDS).coerceAtMost(MAX_STAT_CARDS)
        }

        /**
         * 결론 카드. 대표 칩이 덱의 다른 카드에 이미 나왔으면 대표 칩 자리에 덜 쓴 다른 사실을 싣는다([RecapSummary.spareHeroFact]). 저장한 결론이 없으면 null이다.
         * 보통보다 적은 쪽이거나 0번인 대표 칩('물음표 살포율 2%')은 못 한 것을 짚는 칩이라 싣지 않는다(18차).
         */
        private fun conclusionOf(gift: GiftVerdict, content: RoastContent, profile: ResultProfile, ending: Ending, summary: RecapSummary): RecapConclusionCard? =
            content.conclusion?.let { found ->
                RecapConclusionCard.of(
                    gift, profile, found, content.isShortReplier(), ending.groupChat, ending.seed, ending.rank, RecapHighlightResults.of(summary.highlights()),
                    ending.organizer,
                    if (summary.repeatsHero()) summary.spareHeroFact() else found.heroChip?.takeUnless { chip -> chip.isLowSide() || chip.count() == 0 }?.text(),
                )
            }

        /** 결론 카드를 꾸미는 값: 대화 종류 [groupChat], 덱 시드 [seed], 순위 말 [rank], 방을 이끈 흔적 [organizer]. */
        private class Ending(val groupChat: Boolean?, val seed: Int, val rank: String, val organizer: Boolean)

        private fun evidenceCard(evidence: RoastEvidence, before: List<RoastEvidence>): RecapEvidenceCard =
            RecapEvidenceCard.of(evidence, before.count { previous -> previous.kind.isNice() == evidence.kind.isNice() } + 1)
    }
}
