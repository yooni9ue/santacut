package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatKind
import com.santacut.domain.roast.model.RecapStats
import com.santacut.domain.roast.model.RecapSummary
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.share.model.RecapDeckCards
import java.time.Instant

/**
 * 리캡 카드 덱의 순서. 카드 종류 순서를 정하는 유일한 곳이다. 덱은 "올해의 단톡 리캡"이라 숫자로 시작해 판정은 뒤에 가볍게 둔다(리캡 2판).
 * 숫자 카드, 기록 카드(시간대, 입버릇, 날짜, 스타일), "산타 픽" 근거 카드 두 장(선물 덱은 이유·깎인 말, 컷 아래 덱은 깎인 말·살아남은 말,
 * [RoastEvidences.forRecap]), 캐릭터 카드, 판정(미니 컷 표를 싣는다), 결론 순이다. 컷 표 카드는 따로 두지 않는다.
 * 조서 집계가 없으면 숫자·기록 카드가 빠지고, 특징도 캐릭터 한 줄도 없으면 캐릭터 카드가 빠진다.
 * 덱은 [MAX_DECK_CARDS]장을 넘지 않고(오너 결정 2026-12-02), 말수 적은 사람([RecapNumbers.isQuiet])은 [MAX_QUIET_DECK_CARDS]장을 넘지 않는다.
 * 남는 자리만큼 기록 카드를 많아야 [MAX_STAT_CARDS]장, 우선순위(입버릇, 시간대, 날짜, 스타일)로 싣는다. 헤비 사용자는 숫자 1 + 기록 3 + 근거 2 + 캐릭터·판정·결론 3 = 9장이다.
 * 로그인 사용자 리캡 응답과 공유 링크 카드 스냅숏([toDeckCards])이 모두 이 목록을 따른다.
 */
data class RecapCards(val values: List<RecapCard>, val pair: Boolean = false) {
    /**
     * 공유 링크에 저장할 카드 목록. 순서와 index는 그대로이고 모든 카드에 상단 바 [top]과 그 순위 표시([RecapTopResult.cardLabel])를 싣는다.
     * 둘이 나눈 대화([pair])면 상대 말에서 나온 비교를 뺀다([RecapPartnerNotes]).
     */
    fun toDeckCards(top: RecapTopResult, scoreText: String): RecapDeckCards =
        RecapDeckCards(values.map { card -> card.toDeckCard(top, scoreText).let { deck -> if (pair) RecapPartnerNotes.publicOf(deck) else deck } })

    companion object {
        /** 덱 장수 상한. 기록 카드는 이 안에 남는 자리만큼만 싣는다. */
        const val MAX_DECK_CARDS = 9

        /** 말수 적은 사람의 덱 장수 상한. 근거가 두 장이면 기록 카드는 두 장까지다. */
        const val MAX_QUIET_DECK_CARDS = 8

        /** 기록 카드 뒤에 늘 붙는 캐릭터·판정·결론 카드 수. 캐릭터 카드가 빠지는 옛 결과는 한 자리가 남지만 기록 카드도 없다. */
        private const val TAIL_CARDS = 3

        /** 기록 카드 장수 상한. */
        const val MAX_STAT_CARDS = 3

        /**
         * 판정 [gift], 덱에 맞춘 팩폭 내용 [content], 꾸밈 값 [profile], 선물 도착 예정 시각 [eta]로 덱을 만든다. [seed]는 참가자마다 다른 값으로,
         * 친구 소환 문구([GiftVerdict.friendCall])와 숫자·기록 카드 문구를 고른다. 조서 숫자 [numbers]가 없으면(조서 집계 없음) 숫자 카드를 빼고,
         * 기록 카드 재료 [stats]가 없으면 기록 카드를 뺀다. [rank]는 결론 마지막 한 줄의 순위 자리를 채울 순위 말([RecapTopResult.rankWording])이다.
         * 캐릭터 특징과 결론 요약 칸은 덱의 기록 카드가 보여 준 사실을 되도록 피해 고른다([RecapSummary]). 근거 카드는 대표 버릇이 아닌 카드를 먼저 고른다.
         * 대표 칩이 기록 카드나 근거 카드에 이미 나왔으면 캐릭터 카드에는 대표 칩을 싣지 않고, 결론 카드에는 아직 덜 쓴 다른 사실을 대표 칩 자리에 싣는다
         * ([RecapSummary.spareHeroFact], 15차: '뭐임' 38번이 세 장에 찍혔다). 칭호와 대표 말풍선은 그대로 둔다.
         * 대화 종류는 여기서 한 번 정해 모든 카드에 넘긴다: 방 집계가 있으면 사람 수로, 없으면 저장한 값으로([RecapNumbers.groupChatOf]).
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
        ): RecapCards {
            val groupChat = numbers?.groupChatOf(content.groupChat) ?: content.groupChat
            val allStats = stats?.cards(groupChat, seed, RecapStatKind.entries.size) ?: RecapStats.EMPTY
            val evidence = content.evidence.forRecap(gift.passed, content.conclusion?.heroChipKey).toList()
            val head = listOfNotNull(numbers?.let { found -> RecapNumbersCard.of(found, groupChat, seed) })
            val shown = allStats.limitedTo(statRoomOf(numbers, head.size + evidence.size))
            val summary = RecapSummary(
                shown, allStats.except(shown), numbers, stats?.extraFacts().orEmpty(), evidence.map(RoastEvidence::chipKey).toSet(), content.conclusion?.heroChipKey,
            )
            val conclusion = conclusionOf(gift, content, profile, Ending(groupChat, seed, rank, numbers?.organizerLike(groupChat) ?: (groupChat != false)), summary)
            val persona = conclusion?.let { card ->
                RecapPersonaCard.of(card, content.conclusion?.personaLine?.text, summary.traits(), groupChat, card.heroChipText.takeUnless { summary.repeatsHero() })
            }
            val tail = evidence.mapIndexed { position, item -> evidenceCard(item, evidence.take(position)) } +
                listOfNotNull(persona, RecapVerdictCard.of(gift, content.verdictLine.text, eta), conclusion)
            return RecapCards((head + shown.toList().map(RecapStatCard::of) + tail).mapIndexed { index, card -> card.at(index) }, groupChat == false)
        }

        /** 기록 카드 자리. 덱 상한(말수 적은 사람은 [MAX_QUIET_DECK_CARDS])에서 앞뒤 카드 [others]장과 캐릭터·판정·결론을 뺀 만큼, 많아야 [MAX_STAT_CARDS]장이다. */
        private fun statRoomOf(numbers: RecapNumbers?, others: Int): Int {
            val deckLimit = if (numbers?.isQuiet() == true) MAX_QUIET_DECK_CARDS else MAX_DECK_CARDS
            return (deckLimit - others - TAIL_CARDS).coerceAtMost(MAX_STAT_CARDS)
        }

        /** 결론 카드. 대표 칩이 덱의 다른 카드에 이미 나왔으면 대표 칩 자리에 덜 쓴 다른 사실을 싣는다([RecapSummary.spareHeroFact]). 저장한 결론이 없으면 null이다. */
        private fun conclusionOf(gift: GiftVerdict, content: RoastContent, profile: ResultProfile, ending: Ending, summary: RecapSummary): RecapConclusionCard? =
            content.conclusion?.let { found ->
                RecapConclusionCard.of(
                    gift, profile, found, content.isShortReplier(), ending.groupChat, ending.seed, ending.rank, RecapHighlightResults.of(summary.highlights()),
                    ending.organizer, if (summary.repeatsHero()) summary.spareHeroFact() else found.heroChip?.text(),
                )
            }

        /** 결론 카드를 꾸미는 값: 대화 종류 [groupChat], 덱 시드 [seed], 순위 말 [rank], 방을 이끈 흔적 [organizer]. */
        private class Ending(val groupChat: Boolean?, val seed: Int, val rank: String, val organizer: Boolean)

        private fun evidenceCard(evidence: RoastEvidence, before: List<RoastEvidence>): RecapEvidenceCard =
            RecapEvidenceCard.of(evidence, before.count { previous -> previous.kind == evidence.kind } + 1)
    }
}
