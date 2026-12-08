package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.analysis.model.GiftVerdict

/**
 * 장문 보고서 입력의 판정(종합 판정 절의 재료). 숫자는 모두 결과 화면에 찍히는 서버 값이다.
 *
 * @property result gift 또는 coal
 * @property label 판정 큰 글자(착한 아이, 내년 유망주)
 * @property score 총점 표시
 * @property cut 선물 컷(점)
 * @property cutDistance 컷 거리 표시(+8.73, -3.20)
 * @property grade 구간 이름
 * @property gradeDetail 구간 고정 문구
 */
data class ReportVerdict(
    val result: String,
    val label: String,
    val score: String,
    val cut: Int,
    @JsonProperty("cut_distance") val cutDistance: String,
    val grade: String,
    @JsonProperty("grade_detail") val gradeDetail: String,
) {
    companion object {
        fun of(verdict: GiftVerdict): ReportVerdict = ReportVerdict(
            verdict.key(), verdict.childLabel(), verdict.scoreText(), GiftVerdict.CUT_POINTS, verdict.cutDistanceText(), verdict.grade().label, verdict.grade().detail,
        )
    }
}
