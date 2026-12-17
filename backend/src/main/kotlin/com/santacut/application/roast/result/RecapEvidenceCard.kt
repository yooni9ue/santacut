package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.QuoteText
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 근거 카드(선물 받는 이유, 점수 깎인 말, 살아남은 말). 착한 짓·나쁜 짓 카드로 쪽 키커, 본인 말풍선과 서버 칩, 상 이름 라벨, 한 줄, 보낸 날짜를 싣는다.
 * 말풍선이 없으면([quote] null) 칩을 크게 찍는 통계 카드다.
 *
 * @property ordinal 같은 쪽 안 순번(1부터). 키커("착한 짓 1")의 순번이다.
 * @property quote 본인 말풍선(이름 가림, 20자 이하). 통계 카드면 null이다.
 * @property chipText 서버 칩 글자(예: `'고마워' 0번`)
 * @property chipNote 칩 아래 비교 문구(예: "상위 8%급"). 견줄 근거가 없으면 null이다.
 * @property label 상 이름 라벨(예: 답장독촉상)
 * @property line 한 줄(숫자 없음). 서버 고정 문장이었거나 민감한 글이면 null이다(18차).
 * @property chipText 서버 칩 글자. 말풍선과 맞지 않는 칩을 뺐으면 빈 글이다(18차, [RecapRepeatBudget.chipFits]).
 * @property dimTag 영역 태그. 점수 장부라 리캡 덱(2판)에는 싣지 않아 늘 null이다. 응답 필드는 남겨 둔다.
 * @property kicker 쪽 키커(서버 상수, `착한 짓 {n}`·`나쁜 짓 {n}`, 쪽에 한 장뿐이면 번호 없이 `착한 짓`). [RecapCards]가 덱을 다 고른 뒤 매긴다.
 * @property sentAt 말풍선 줄을 보낸 한국 시각(`yyyy-MM-dd HH:mm`). 통계 카드이거나 이 필드 전에 저장한 결과면 null이다.
 * @property dimension 칩이 가리키는 항목 점수([RoastEvidence.dimension], 항목 점수 대체 카드면 칩 key의 항목). 심판 덱 착한 짓·나쁜 짓 카드의 이유([RecapSideTopCard.reason])에 쓰고 응답에는 싣지 않는다.
 *   이어 볼 항목이 없거나 이 필드 전에 저장한 결과면 null이다.
 */
data class RecapEvidenceCard(
    override val index: Int,
    override val kind: RecapCardKind,
    val ordinal: Int,
    val quote: String?,
    val chipText: String,
    val chipNote: String?,
    val label: String,
    val line: String?,
    val dimTag: String?,
    val kicker: String,
    val sentAt: String? = null,
    val dimension: ScoreDimension? = null,
) : RecapCard {
    /** 착한 짓·나쁜 짓 쪽. 종류에서 바로 나온다. */
    val side: RecapSide get() = RecapSide.of(kind) ?: RecapSide.NICE

    /** 말풍선도 칩도 없어 보여 줄 증거가 없는 카드인지. 덱에서 뺀다. */
    fun isEmpty(): Boolean = quote.isNullOrBlank() && chipText.isBlank()

    /** 쪽 안 [ordinal]번째, 쪽 전체 [total]장 가운데 한 장으로 키커를 매긴 카드. 말풍선이 빠졌으면 날짜도 뺀다. */
    fun numbered(ordinal: Int, total: Int): RecapEvidenceCard =
        copy(ordinal = ordinal, kicker = side.kickerOf(ordinal, total), sentAt = sentAt.takeIf { quote != null })

    /** 요약 카드의 착한 짓·나쁜 짓 칸에 옮길 값. */
    fun toPick(): RecapSidePick = RecapSidePick(label, quote, chipText.ifBlank { null })

    override fun at(index: Int): RecapCard = copy(index = index)

    /** 말풍선에서 이름을 ○○로 가렸는지([QuoteText.isMasked]). 통계 카드(말풍선 없음)면 거짓이다. */
    fun quoteMasked(): Boolean = quote?.let(QuoteText::isMasked) == true

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.valueOf(kind.name), scoreText, top.rank, top.topPercent, top.cardLabel(), ordinal = ordinal, quote = quote, chipText = chipText, chipNote = chipNote,
        label = label, line = line, dimTag = dimTag, kicker = kicker, side = side.name, sentAt = sentAt,
    )

    companion object {
        /** 저장한 근거 [evidence]를 쪽 안 [ordinal]번째 카드로 만든다. 영역 태그는 싣지 않는다. 키커는 쪽 장수를 알고 나서 [numbered]로 다시 매긴다. */
        fun of(evidence: RoastEvidence, ordinal: Int): RecapEvidenceCard = RecapEvidenceCard(
            0, kindOf(evidence.kind), ordinal, evidence.quote, evidence.chip?.text().orEmpty(), evidence.chip?.note, evidence.label, evidence.line, null,
            RecapSide.of(evidence.kind).kickerOf(ordinal, ordinal), evidence.sentAt.takeIf { evidence.quote != null },
            ScoreDimension.ofKey(evidence.dimension) ?: ScoreDimension.ofKey(evidence.chipKey.removePrefix(RoastEvidences.DIMENSION_KEY_PREFIX)),
        )

        private fun kindOf(kind: EvidenceKind): RecapCardKind = when (kind) {
            EvidenceKind.REASON -> RecapCardKind.REASON
            EvidenceKind.CUT -> RecapCardKind.CUT
            EvidenceKind.KEEP -> RecapCardKind.KEEP
        }
    }
}
