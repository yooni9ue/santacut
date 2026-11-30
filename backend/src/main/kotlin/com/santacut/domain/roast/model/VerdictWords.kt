package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.analysis.model.GiftVerdict

/**
 * 결론 마지막 한 줄이 판결에 묶을 이 사람의 판정 말(작가 프롬프트 16판). 구간 이름, 컷 표 구간 문구, 컷 거리 말, 선물 도착 말을 숫자 없이 싣는다.
 * 10차 실측에서 마지막 한 줄 여섯 개가 모두 '~ 자루행'으로 끝나고 구간·컷·도착 시각을 하나도 쓰지 않았다. 순위와 도착 시각 숫자는 작가를 부를 때 아직 정해지지 않아 싣지 않는다.
 *
 * @property band 구간 이름(굴뚝에 걸쳐서 통과)
 * @property bandDetail 컷 표에 찍히는 구간 문구(바지 걸렸는데 통과)
 * @property cut 컷 거리 말(컷 위로 아슬아슬)
 * @property delivery 선물 도착 말(크리스마스 선물 배송, 크리스마스 석탄 특송). 시간대 낱말은 넣지 않는다(도착 시각은 순위 계산 뒤 정해지고, 시간대 검사와 부딪힌다).
 */
data class VerdictWords(
    val band: String,
    @JsonProperty("band_detail") val bandDetail: String,
    val cut: String,
    val delivery: String,
) {
    companion object {
        private const val GIFT_DELIVERY = "크리스마스 선물 배송"
        private const val COAL_DELIVERY = "크리스마스 석탄 특송"
        private const val ABOVE = "컷 위로 "
        private const val BELOW = "컷 아래로 "

        fun of(verdict: GiftVerdict): VerdictWords {
            val grade = verdict.grade()
            val cut = (if (verdict.passed) ABOVE else BELOW) + verdict.margin().word
            return VerdictWords(grade.label, grade.detail, cut, if (verdict.passed) GIFT_DELIVERY else COAL_DELIVERY)
        }
    }
}
