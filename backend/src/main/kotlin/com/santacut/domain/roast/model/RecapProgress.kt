package com.santacut.domain.roast.model

import java.time.Instant

/**
 * 리캡 조회 때 한 번 읽는 팩폭 결과의 진행 상태.
 *
 * @property pending 작가 문장(카드)을 아직 기다리는 중인지([Roast.isPendingAt])
 * @property reportPending 장문 보고서를 아직 기다리는 중인지([Roast.isReportPendingAt])
 * @property report 보여 줄 장문 보고서(판결 묶음이 끝났으면 그때까지 끝난 절). 없거나 읽지 못하면 null이다.
 * @property reportSectionsPending 아직 쓰는 중인 보고서 절 key(보고서 순서, [Roast.pendingReportSectionsAt]). 다 썼거나 보고서를 기다리지 않으면 비었다.
 * @property settledAt 리캡(카드 문장과 장문 보고서)이 완성된 시각([Roast.settledAt]). 아직이거나 대기 시간이 지나 끝났으면 null이다.
 * @property reportSettledAt 장문 보고서를 더 기다리지 않게 된 시각([Roast.reportSettledAt]). 아직이거나 보고서 대기 시간이 지나 끝났으면 null이다.
 */
data class RecapProgress(
    val pending: Boolean,
    val reportPending: Boolean,
    val report: RoastReport?,
    val reportSectionsPending: List<String> = emptyList(),
    val settledAt: Instant? = null,
    val reportSettledAt: Instant? = null,
) {
    companion object {
        val NONE = RecapProgress(false, false, null)
    }
}
