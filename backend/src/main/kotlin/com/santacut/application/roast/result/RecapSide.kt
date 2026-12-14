package com.santacut.application.roast.result

import com.santacut.domain.roast.model.EvidenceKind

/**
 * 리캡 덱 근거 카드의 쪽. 선물 받는 이유(REASON)·살아남은 말(KEEP)은 착한 짓, 점수 깎인 말(CUT)은 나쁜 짓이다. 종류에서 바로 나와 저장하지 않는다.
 * '나쁜'은 행동(짓)에만 붙이고 사람 판정(내년 유망주)에는 붙이지 않는다.
 *
 * @property kicker 쪽 키커 머리말. 쪽에 카드가 둘 이상이면 뒤에 순번을 붙인다(착한 짓 1, 나쁜 짓 2).
 */
enum class RecapSide(val kicker: String) {
    NICE("착한 짓"),
    NAUGHTY("나쁜 짓"),
    ;

    /** 쪽 안 [ordinal]번째 카드의 키커. 쪽에 한 장뿐([total] 1)이면 순번을 붙이지 않는다. */
    fun kickerOf(ordinal: Int, total: Int): String = if (total <= 1) kicker else "$kicker $ordinal"

    companion object {
        fun of(kind: EvidenceKind): RecapSide = if (kind.isNice()) NICE else NAUGHTY

        fun of(kind: RecapCardKind): RecapSide? = when (kind) {
            RecapCardKind.REASON, RecapCardKind.KEEP -> NICE
            RecapCardKind.CUT -> NAUGHTY
            else -> null
        }
    }
}
