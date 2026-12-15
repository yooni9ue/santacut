package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 심판 덱 2·3번 착한 짓·나쁜 짓 대표 카드. 덱 2판의 첫 착한 짓·나쁜 짓 근거 카드에서 옮긴다. 인용문은 실제 보낸 시각이 있는 본인 말풍선만 싣는다.
 *
 * @property kind [RecapCardKind.NICE_TOP] 또는 [RecapCardKind.NAUGHTY_TOP]
 * @property label 상 이름
 * @property quote 본인 말풍선(이름 가림). 보낸 시각을 모르면 싣지 않는다(null).
 * @property sentAt 말풍선을 보낸 한국 시각(`yyyy-MM-dd HH:mm`). [quote]가 있을 때만 있다.
 * @property speaker 화자 표시(본인). [quote]가 있을 때만 있다.
 * @property chipText 서버가 센 칩 글자(그 근거의 횟수). 칩이 없으면 null이다.
 * @property line 한 줄(두 톤). 매운맛은 저장한 작가 문장이고, 칩에 없는 숫자가 들어 있으면 서버 틀로 바꾼다.
 */
data class RecapSideTopCard(
    override val index: Int,
    override val kind: RecapCardKind,
    val label: String,
    val quote: String?,
    val sentAt: String?,
    val speaker: String?,
    val chipText: String?,
    val line: RecapToneLine,
) : RecapCard {
    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, if (kind == RecapCardKind.NICE_TOP) RecapDeckKind.NICE_TOP else RecapDeckKind.NAUGHTY_TOP, scoreText, top.rank, null, top.judgmentLabel(),
        quote = quote, chipText = chipText, label = label, line = line.spicy, sentAt = sentAt, title = label,
    )
}
