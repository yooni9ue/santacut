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
     * 상단 바·판정 카드에 그대로 찍는 순위 표시. 순위는 천 단위 쉼표를 붙이고, 상위 비율이 있으면 `전국 48,213등 · 상위 38%`다.
     * 상위 비율이 없으면(참가자 100명 아래) 네 명 가운데 2등을 '전국 2등'이라 부르면 우스우니 참가자 수를 함께 `참가자 4명 중 2등`으로 쓰고, 참가자 수도 모르면 `전국 3등`이다.
     * '참가자'를 붙여 둘이 나눈 대화에서도 대화 인원이 아니라 산타컷 참가자 사이 순위로 읽히게 한다.
     * 순위가 없으면 null이다.
     */
    fun rankLabel(): String? = rank?.let { value ->
        val place = DossierFormat.amount(value.toDouble(), RANK_UNIT)
        when {
            topPercent != null -> NATIONAL + place + TOP_SEPARATOR + topPercent + PERCENT
            total != null -> PARTICIPANTS + DossierFormat.amount(total.toDouble(), PEOPLE_UNIT) + AMONG + place
            else -> NATIONAL + place
        }
    }

    /**
     * 결론 마지막 한 줄의 순위 자리([com.santacut.domain.roast.model.ConclusionDraft.RANK_SLOT])에 넣는 순위 말. 순위 표시는 [rankLabel]이 기준이라 같은 꼴로 쓴다:
     * 참가자 100명 아래면 `참가자 4명 중 2등`, 상위 비율이 있으면 상위 비율을 뺀 `전국 3등`, 참가자 수를 모르면 `전국 3등`이다.
     * 순위가 아직 없으면(재업로드 직후) [PENDING_RANK]다.
     */
    fun rankWording(): String = rankLabel()?.substringBefore(TOP_SEPARATOR) ?: PENDING_RANK

    /**
     * 모든 카드 상단 바에 찍는 순위 표시. 순위는 늘 보인다(오너 규칙). 순위가 있으면 [rankLabel], 순위 반영 전이면 [PENDING_RANK]라 null이 없다.
     * 다시 조회해 순위가 들어오면 바뀐다.
     */
    fun cardLabel(): String = rankLabel() ?: PENDING_RANK

    companion object {
        /** 순위가 아직 없을 때 순위 자리에 넣는 말('곧 나올 등수 확정'). 순위가 들어오면 다시 조회해 채운다. */
        const val PENDING_RANK = "곧 나올 등수"
        private const val NATIONAL = "전국 "
        private const val RANK_UNIT = "등"
        private const val TOP_SEPARATOR = " · 상위 "
        private const val PERCENT = "%"
        private const val PEOPLE_UNIT = "명"
        private const val PARTICIPANTS = "참가자 "
        private const val AMONG = " 중 "
    }
}
