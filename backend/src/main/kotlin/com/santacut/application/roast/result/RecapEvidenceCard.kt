package com.santacut.application.roast.result

import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.QuoteText
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 근거 카드(선물 받는 이유, 점수 깎인 말, 살아남은 말). "산타 픽" 상 카드로 키커, 본인 말풍선과 서버 칩, 상 이름 라벨, 한 줄을 싣는다.
 * 말풍선이 없으면([quote] null) 칩을 크게 찍는 통계 카드다.
 *
 * @property ordinal 같은 종류 안 순번(1부터). 키커("선물 받는 이유 1")에 쓴다.
 * @property quote 본인 말풍선(이름 가림, 20자 이하). 통계 카드면 null이다.
 * @property chipText 서버 칩 글자(예: `'고마워' 0번`)
 * @property chipNote 칩 아래 비교 문구(예: "상위 8%급"). 견줄 근거가 없으면 null이다.
 * @property label 상 이름 라벨(예: 답장독촉상)
 * @property line 한 줄(숫자 없음). 서버 고정 문장이었거나 민감한 글이면 null이다(18차).
 * @property chipText 서버 칩 글자. 말풍선과 맞지 않는 칩을 뺐으면 빈 글이다(18차, [RecapRepeatBudget.chipFits]).
 * @property dimTag 영역 태그. 점수 장부라 리캡 덱(2판)에는 싣지 않아 늘 null이다. 응답 필드는 남겨 둔다.
 * @property kicker 상 부문 키커(서버 상수, 예: 산타 픽 · 인정 부문). 점수 깎인 말도 애정 섞인 놀림으로 부른다.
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
) : RecapCard {
    override fun at(index: Int): RecapCard = copy(index = index)

    /** 말풍선에서 이름을 ○○로 가렸는지([QuoteText.isMasked]). 통계 카드(말풍선 없음)면 거짓이다. */
    fun quoteMasked(): Boolean = quote?.let(QuoteText::isMasked) == true

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.valueOf(kind.name), scoreText, top.rank, top.topPercent, top.cardLabel(), ordinal = ordinal, quote = quote, chipText = chipText, chipNote = chipNote,
        label = label, line = line, dimTag = dimTag, kicker = kicker,
    )

    companion object {
        private const val REASON_KICKER = "산타 픽 · 인정 부문"
        /** 깎인 말 키커. 장면이 뻔뻔하지 않은 덱이 많아(16차: '뻔뻔 부문' 아래 위로·감사 장면) 놀림 방향을 정하지 않는 말로 부른다. */
        private const val CUT_KICKER = "산타 픽 · 명장면 부문"
        private const val KEEP_KICKER = "산타 픽 · 의외 부문"

        /** 저장한 근거 [evidence]를 같은 종류 안 [ordinal]번째 카드로 만든다. 영역 태그는 싣지 않는다. */
        fun of(evidence: RoastEvidence, ordinal: Int): RecapEvidenceCard = RecapEvidenceCard(
            0, kindOf(evidence.kind), ordinal, evidence.quote, evidence.chip?.text().orEmpty(), evidence.chip?.note, evidence.label, evidence.line, null,
            kickerOf(evidence.kind),
        )

        private fun kindOf(kind: EvidenceKind): RecapCardKind = when (kind) {
            EvidenceKind.REASON -> RecapCardKind.REASON
            EvidenceKind.CUT -> RecapCardKind.CUT
            EvidenceKind.KEEP -> RecapCardKind.KEEP
        }

        private fun kickerOf(kind: EvidenceKind): String = when (kind) {
            EvidenceKind.REASON -> REASON_KICKER
            EvidenceKind.CUT -> CUT_KICKER
            EvidenceKind.KEEP -> KEEP_KICKER
        }
    }
}
