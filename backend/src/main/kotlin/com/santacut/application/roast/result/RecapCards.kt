package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.share.model.RecapDeckCards
import java.time.Instant

/**
 * 리캡 카드 덱의 순서. 카드 종류 순서를 정하는 유일한 곳이다.
 * 선물 덱은 판정, 컷 표, 선물 받는 이유(최대 셋), 점수 깎인 말(최대 둘), 결론이고, 컷 아래 덱(스킨 COAL)은 판정, 컷 표, 점수 깎인 말(최대 셋), 살아남은 말 하나, 결론이다.
 * 조서 집계가 있으면 두 덱 모두 맨 앞에 숫자 카드를 두고, 그 뒤 판정 앞에 기록 카드(시간대, 입버릇, 날짜, 스타일)를 많아야 [MAX_STAT_CARDS]장 둔다.
 * 기록 카드는 덱이 [MAX_DECK_CARDS]장을 넘지 않는 만큼만 싣는다(오너 결정 2026-12-02, 덱 모양은 다음 단계에서 다시 짠다). 덱은 다섯 장에서 아홉 장이다. 근거 카드 수와 최소 장수는 도메인([RoastContent.forDeck])이 맞춰 넘긴다.
 * 로그인 사용자 리캡 응답과 공유 링크 카드 스냅숏([toDeckCards])이 모두 이 목록을 따른다.
 */
data class RecapCards(val values: List<RecapCard>) {
    /** 공유 링크에 저장할 카드 목록. 순서와 index는 그대로이고 모든 카드에 상단 바 [top]과 그 순위 표시([RecapTopResult.cardLabel])를 싣는다. */
    fun toDeckCards(top: RecapTopResult, scoreText: String): RecapDeckCards =
        RecapDeckCards(values.map { card -> card.toDeckCard(top, scoreText) })

    companion object {
        private const val PLUS = " +"
        private const val MINUS = " −"

        /** 덱 장수 상한. 기록 카드는 이 안에 남는 자리만큼만 싣는다. */
        const val MAX_DECK_CARDS = 9

        /** 기록 카드 장수 상한. */
        const val MAX_STAT_CARDS = 3

        /**
         * 판정 [gift], 덱에 맞춘 팩폭 내용 [content], 꾸밈 값 [profile], 선물 도착 예정 시각 [eta]로 덱을 만든다. [seed]는 참가자마다 다른 값으로,
         * 친구 소환 문구([GiftVerdict.friendCall])와 숫자 카드의 산타 혼잣말을 고른다. 조서 숫자 [numbers]가 없으면(조서 집계 없음) 숫자 카드를 빼고,
         * 기록 카드 재료 [stats]가 없으면 기록 카드를 뺀다. 기록 카드 문구도 [seed]로 고른다. [rank]는 결론 마지막 한 줄의 순위 자리를 채울 순위 말([RecapTopResult.rankWording])이다.
         * 근거 카드의 영역 태그는 그 카드의 칩 방향이 가리키는 항목([RoastEvidence.dimension])으로 단다. 항목 점수 칩은 그 항목, 지표 칩은
         * facts.json이 이어 둔 항목(고마워 칩은 존중, 물음표는 협력, 입버릇은 칭찬이면 응원·깎인 말이면 존중 등)이다. 선물 받는 이유·살아남은 말이면 "+",
         * 점수 깎인 말이면 "−"이고, 이어 둔 항목이 없는 칩이나 옛 결과는 null이다. 카드 순서로 항목을 짐작하지 않는다.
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
            val evidence = content.evidence.toList()
            val head = listOfNotNull(numbers?.let { found -> RecapNumbersCard.of(found, content.groupChat, seed) })
            val tail = listOf(RecapVerdictCard.of(gift, content.verdictLine.text, eta), RecapCutlineCard.of(gift.grade())) +
                evidence.mapIndexed { position, item -> evidenceCard(item, evidence.take(position)) } +
                listOfNotNull(
                    content.conclusion?.let { conclusion ->
                        RecapConclusionCard.of(gift, profile, conclusion, content.isShortReplier(), content.groupChat, seed, rank)
                    },
                )
            val statLimit = (MAX_DECK_CARDS - head.size - tail.size).coerceAtMost(MAX_STAT_CARDS)
            val statCards = stats?.cards(content.groupChat, seed, statLimit)?.toList().orEmpty().map(RecapStatCard::of)
            return RecapCards((head + statCards + tail).mapIndexed { index, card -> card.at(index) })
        }

        private fun evidenceCard(evidence: RoastEvidence, before: List<RoastEvidence>): RecapEvidenceCard {
            val ordinal = before.count { previous -> previous.kind == evidence.kind }
            return RecapEvidenceCard.of(evidence, ordinal + 1, dimTagOf(evidence))
        }

        private fun dimTagOf(evidence: RoastEvidence): String? {
            val sign = if (evidence.kind == EvidenceKind.CUT) MINUS else PLUS
            val dimension = ScoreDimension.ofKey(evidence.dimension) ?: dimensionOfChip(evidence.chipKey)
            return dimension?.let { found -> found.label + sign }
        }

        /** 항목 점수 칩(dimension_으로 시작)의 항목. 영역 키를 싣기 전에 저장한 항목 점수 카드도 태그를 달게 한다. */
        private fun dimensionOfChip(chipKey: String): ScoreDimension? =
            ScoreDimension.ofKey(chipKey.removePrefix(RoastEvidences.DIMENSION_KEY_PREFIX).takeIf { chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) })
    }
}
