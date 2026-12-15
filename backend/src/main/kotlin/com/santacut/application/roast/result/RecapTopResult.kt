package com.santacut.application.roast.result

import com.santacut.domain.dossier.model.DossierFormat

/**
 * 모든 리캡 카드 상단 바 값. 순위는 순위 계산이 끝나면 참가자 수와 상관없이 늘 싣는다.
 * 순위의 모집단은 그 순위 계산 시각에 점수를 받은 산타컷 참가자 전체라, 표시에 '전국' 대신 모집단(`참가자 48,213명 중 3등`)을 밝힌다(2026-12-10).
 *
 * @property rank 산타컷 참가자 사이 순위. 최신 평가가 아직 순위에 오르지 않았으면(재업로드 직후) null이다.
 * @property topPercent 상위 비율(올림, 1~100). 순위와 그 순위 계산의 참가자 수로 내고, 순위가 없거나 참가자가 100명 아래면 null이다.
 * @property total 그 순위 계산의 참가자 수. 순위가 없으면 null이다.
 * @property rankingPending 최신 평가가 아직 순위에 반영되지 않았는지. 참이면 순위를 다시 조회한다.
 */
data class RecapTopResult(val rank: Int?, val topPercent: Int?, val total: Long?, val rankingPending: Boolean) {
    /**
     * 상단 바·판정 카드에 그대로 찍는 순위 표시. 순위와 참가자 수는 천 단위 쉼표를 붙이고, 모집단을 늘 밝힌다:
     * 상위 비율이 있으면 `참가자 48,213명 중 3등 · 상위 1%`, 없으면(참가자 100명 아래) `참가자 4명 중 2등`, 참가자 수도 모르면 `참가자 중 3등`이다.
     * '참가자'는 대화 인원이 아니라 산타컷에서 점수를 받은 사람이다(방 순위는 '이 방 참여자'로 따로 쓴다). 순위가 없으면 null이다.
     */
    fun rankLabel(): String? = rank?.let { value ->
        val place = DossierFormat.amount(value.toDouble(), RANK_UNIT)
        val population = total?.let { count -> PARTICIPANTS + DossierFormat.amount(count.toDouble(), PEOPLE_UNIT) + AMONG } ?: PARTICIPANTS_AMONG
        if (topPercent != null) population + place + TOP_SEPARATOR + topPercent + PERCENT else population + place
    }

    /**
     * 결론 마지막 한 줄의 순위 자리([com.santacut.domain.roast.model.ConclusionDraft.RANK_SLOT])에 넣는 순위 말. 마지막 한 줄 길이 상한(30자 안팎) 안에 들게 짧게 쓴다:
     * 참가자 100명 아래면 상단 바와 같은 `참가자 4명 중 2등`, 상위 비율이 있으면(참가자가 많음) 수를 뺀 `참가자 중 3등`, 참가자 수를 모르면 `참가자 중 3등`이다.
     * 순위가 아직 없으면(재업로드 직후) [PENDING_RANK]다.
     */
    fun rankWording(): String {
        val value = rank ?: return PENDING_RANK
        val place = DossierFormat.amount(value.toDouble(), RANK_UNIT)
        return if (topPercent == null && total != null) PARTICIPANTS + DossierFormat.amount(total.toDouble(), PEOPLE_UNIT) + AMONG + place
        else PARTICIPANTS_AMONG + place
    }

    /**
     * 모든 카드 상단 바에 찍는 순위 표시. 순위는 늘 보인다(오너 규칙). 순위가 있으면 [rankLabel], 순위 반영 전이면 [PENDING_RANK]라 null이 없다.
     * 다시 조회해 순위가 들어오면 바뀐다.
     */
    fun cardLabel(): String = rankLabel() ?: PENDING_RANK

    /**
     * 심판 덱(리캡 덱 3판) 카드에 찍는 순위 표시. 전역 비율 표현을 쓰지 않으려고 상위 비율 없이 모집단과 순위만 쓴다(`참가자 48,213명 중 3등`).
     * 순위 반영 전이면 [PENDING_RANK]라 null이 없다.
     */
    fun judgmentLabel(): String = rank?.let { value ->
        val place = DossierFormat.amount(value.toDouble(), RANK_UNIT)
        (total?.let { count -> PARTICIPANTS + DossierFormat.amount(count.toDouble(), PEOPLE_UNIT) + AMONG } ?: PARTICIPANTS_AMONG) + place
    } ?: PENDING_RANK

    companion object {
        /** 순위가 아직 없을 때 순위 자리에 넣는 말('곧 나올 등수 확정'). 순위가 들어오면 다시 조회해 채운다. */
        const val PENDING_RANK = "곧 나올 등수"
        private const val RANK_UNIT = "등"
        private const val TOP_SEPARATOR = " · 상위 "
        private const val PERCENT = "%"
        private const val PEOPLE_UNIT = "명"
        private const val PARTICIPANTS = "참가자 "
        private const val AMONG = " 중 "
        private const val PARTICIPANTS_AMONG = "참가자 중 "
    }
}
