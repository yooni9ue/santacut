package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckSidePick

/**
 * 요약 카드(CONCLUSION)의 착한 짓·나쁜 짓 칸. 덱의 첫 착한 짓·나쁜 짓 카드에서 옮긴 값이라 새로 고르거나 지어내지 않는다.
 *
 * @property label 상 이름(8자 이하)
 * @property quote 본인 말풍선(이름 가림, 20자 이하). 통계 카드면 null이다.
 * @property chipText 서버 칩 글자. 칩을 뺀 카드면 null이다. [quote]와 [chipText] 가운데 하나는 늘 있다.
 */
data class RecapSidePick(val label: String, val quote: String?, val chipText: String?) {
    fun toDeck(): RecapDeckSidePick = RecapDeckSidePick(label, quote, chipText)
}
