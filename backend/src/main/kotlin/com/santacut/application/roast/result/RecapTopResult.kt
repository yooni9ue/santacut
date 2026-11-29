package com.santacut.application.roast.result

import com.santacut.domain.dossier.model.DossierFormat

/**
 * 모든 리캡 카드 상단 바 값(`전국 {rank}등 · 상위 {topPercent}%`, 상위 비율이 없으면 `전국 {rank}등`). 순위는 순위 계산이 끝나면 참가자 수와 상관없이 늘 싣는다.
 *
 * @property rank 전국 순위. 최신 평가가 아직 순위에 오르지 않았으면(재업로드 직후) null이다.
 * @property topPercent 상위 비율(올림, 1~100). 순위와 그 순위 계산의 참가자 수로 내고, 순위가 없거나 참가자가 100명 아래면 null이다.
 * @property total 그 순위 계산의 참가자 수. 순위가 없으면 null이다.
 * @property rankingPending 최신 평가가 아직 순위에 반영되지 않았는지. 참이면 순위를 다시 조회한다.
 */
data class RecapTopResult(val rank: Int?, val topPercent: Int?, val total: Long?, val rankingPending: Boolean) {
    /**
     * 상단 바·판정 카드에 그대로 찍는 순위 표시. 순위는 천 단위 쉼표를 붙이고, 상위 비율이 있으면 `전국 48,213등 · 상위 38%`, 없으면 `전국 3등`이다.
     * 순위가 없으면 null이다.
     */
    fun rankLabel(): String? = rank?.let { value ->
        NATIONAL + DossierFormat.amount(value.toDouble(), RANK_UNIT) + (topPercent?.let { percent -> TOP_SEPARATOR + percent + PERCENT }.orEmpty())
    }

    companion object {
        private const val NATIONAL = "전국 "
        private const val RANK_UNIT = "등"
        private const val TOP_SEPARATOR = " · 상위 "
        private const val PERCENT = "%"
    }
}
