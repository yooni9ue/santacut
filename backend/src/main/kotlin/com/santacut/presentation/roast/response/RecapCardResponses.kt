package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.application.roast.result.RecapActivityCard
import com.santacut.application.roast.result.RecapCard
import com.santacut.application.roast.result.RecapCardKind
import com.santacut.application.roast.result.RecapConclusionCard
import com.santacut.application.roast.result.RecapEvidenceCard
import com.santacut.application.roast.result.RecapGiftSentenceCard
import com.santacut.application.roast.result.RecapGroupTableCard
import com.santacut.application.roast.result.RecapJudgmentCard
import com.santacut.application.roast.result.RecapNumbersCard
import com.santacut.application.roast.result.RecapPersonaCard
import com.santacut.application.roast.result.RecapRelationCard
import com.santacut.application.roast.result.RecapResult
import com.santacut.application.roast.result.RecapRoomTitlesCard
import com.santacut.application.roast.result.RecapSceneCard
import com.santacut.application.roast.result.RecapScoreBreakdownCard
import com.santacut.application.roast.result.RecapShareSummaryCard
import com.santacut.application.roast.result.RecapSideTopCard
import com.santacut.application.roast.result.RecapStatCard
import com.santacut.application.roast.result.RecapVerdictCard

/**
 * 리캡 카드 덱. 순서는 [RecapResult.cards]([com.santacut.application.roast.result.RecapCards])를 그대로 따른다.
 * 조서 집계가 있으면 심판 덱(3판: 판정, 착한 짓·나쁜 짓 대표, 점수 내역, 방 칭호, 장면, 활동, 단짝, 선고, 요약, 단체 판정표)이고,
 * 없는 옛 결과는 덱 2판(숫자, 기록, 착한 짓, 나쁜 짓, 캐릭터, 판정, 결론)이다.
 * JSON에서는 카드 배열 하나로 나간다.
 */
class RecapCardResponses(@field:JsonValue private val values: List<RecapCardResponse>) {
    companion object {
        fun from(result: RecapResult): RecapCardResponses = RecapCardResponses(result.cards.values.map { card -> responseOf(card, result) })

        private fun responseOf(card: RecapCard, result: RecapResult): RecapCardResponse = when (card) {
            is RecapNumbersCard -> NumbersCardResponse.from(card, result.top, result.scoreText)
            is RecapStatCard -> StatCardResponse.from(card, result.top, result.scoreText)
            is RecapVerdictCard -> VerdictCardResponse.from(card, result.top, result.scoreText)
            is RecapPersonaCard -> PersonaCardResponse.from(card, result.top, result.scoreText)
            is RecapEvidenceCard -> evidenceOf(card, result)
            is RecapConclusionCard -> ConclusionCardResponse.from(card, result.top, result.scoreText)
            is RecapJudgmentCard -> JudgmentCardResponse.from(card, result.top, result.scoreText)
            is RecapSideTopCard -> SideTopCardResponse.from(card, result.top, result.scoreText)
            is RecapScoreBreakdownCard -> ScoreBreakdownCardResponse.from(card, result.top, result.scoreText)
            is RecapRoomTitlesCard -> RoomTitlesCardResponse.from(card, result.top, result.scoreText)
            is RecapSceneCard -> SceneCardResponse.from(card, result.top, result.scoreText)
            is RecapActivityCard -> ActivityCardResponse.from(card, result.top, result.scoreText)
            is RecapRelationCard -> RelationCardResponse.from(card, result.top, result.scoreText)
            is RecapGiftSentenceCard -> GiftSentenceCardResponse.from(card, result.top, result.scoreText)
            is RecapShareSummaryCard -> ShareSummaryCardResponse.from(card, result.top, result.scoreText)
            is RecapGroupTableCard -> GroupTableCardResponse.from(card, result.top, result.scoreText)
        }

        private fun evidenceOf(card: RecapEvidenceCard, result: RecapResult): RecapCardResponse = when (card.kind) {
            RecapCardKind.CUT -> CutCardResponse.from(card, result.top, result.scoreText)
            RecapCardKind.KEEP -> KeepCardResponse.from(card, result.top, result.scoreText)
            else -> ReasonCardResponse.from(card, result.top, result.scoreText)
        }
    }
}
