package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnore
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
    /** [text]에 든 판정 말(구간 이름·구간 문구의 두 글자 이상 낱말, 컷·순위·배송 낱말). 마지막 한 줄이 판결에 묶였는지 볼 때 쓴다. 없으면 null이다. */
    fun anchorIn(text: String): String? {
        val bare = TextProblems.QUOTE.replace(text, " ")
        return anchors().firstOrNull { anchor -> anchor in bare }
    }

    /** 판정 말 낱말. 구간 이름·구간 문구의 두 글자 이상 낱말과 늘 쓰는 컷·순위·배송 낱말([GENERAL_ANCHORS])이다. */
    @JsonIgnore
    fun anchors(): List<String> =
        (listOf(band, bandDetail, delivery).flatMap { words -> HANGUL_RUN.findAll(words).map { match -> match.value.take(STEM) }.toList() } + GENERAL_ANCHORS)
            .filterNot(WEAK_ANCHORS::contains).distinct()

    companion object {
        private val HANGUL_RUN = Regex("[가-힣]{2,}")
        private const val STEM = 2

        /** 구간과 상관없이 판결에 묶는 낱말: 컷 거리, 순위, 선물 도착. */
        private val GENERAL_ANCHORS = listOf("컷", "커트라인", "순위", "등수", "배송", "도착", "이브", "크리스마스", "특송", "굴뚝", "짐칸", "명단")

        /** 구간 문구에 있어도 판결 말로 치지 않는 흔한 낱말 앞 두 글자. */
        private val WEAK_ANCHORS = setOf("통과", "선물", "산타", "이름", "보임", "걸렸", "문을", "열어", "출발", "실었")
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
