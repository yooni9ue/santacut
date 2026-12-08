package com.santacut.domain.roast.model

/**
 * 리캡 조회 때 한 번 읽는 팩폭 결과의 진행 상태.
 *
 * @property pending 작가 문장(카드)을 아직 기다리는 중인지([Roast.isPendingAt])
 * @property reportPending 장문 보고서를 아직 기다리는 중인지([Roast.isReportPendingAt])
 * @property report 저장한 장문 보고서. 없거나 읽지 못하면 null이다.
 */
data class RecapProgress(val pending: Boolean, val reportPending: Boolean, val report: RoastReport?) {
    companion object {
        val NONE = RecapProgress(false, false, null)
    }
}
