package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.AnalysisScope
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 원본 파일 가운데 실제로 분석한 범위([AnalysisScope]). 날짜는 한국 시각 날짜다.
 *
 * @property fileMessageCount 원본 파일에서 읽은 메시지 수(본인과 상대)
 * @property fileFirstDate 원본 파일 첫 메시지 날짜
 * @property fileLastDate 원본 파일 마지막 메시지 날짜
 * @property periodStart 분석 기간 첫날
 * @property periodEnd 분석 기간 마지막 날(파일을 분석한 날)
 * @property analyzedMessageCount 분석 기간 안 메시지 수(본인과 상대)
 * @property analyzedSelfCount 분석 기간 안 본인 메시지 수
 * @property sampled 제출 한도에 맞춰 일부만 골라 채점했는지
 * @property sampledMessageCount 채점에 넘긴 메시지 수
 * @property sampledSelfCount 채점에 넘긴 본인 메시지 수
 * @property speakerCounts 분석 기간 안 화자별 메시지 수(합은 [analyzedMessageCount]). 이 값을 세기 전 결과는 null이다.
 * @property firstMessageAt 분석 기간 첫 메시지를 보낸 때(한국 시각, 분 단위). 이 값을 세기 전 결과는 null이다.
 * @property lastMessageAt 분석 기간 마지막 메시지를 보낸 때(한국 시각, 분 단위). 이 값을 세기 전 결과는 null이다.
 * @property firstMessageSpeaker 분석 기간 첫 메시지를 보낸 사람의 화자 표시(본인, 상대1 등). 이 값을 세기 전 결과는 null이다.
 */
data class RecapScopeResult(
    val fileMessageCount: Int,
    val fileFirstDate: LocalDate?,
    val fileLastDate: LocalDate?,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val analyzedMessageCount: Int,
    val analyzedSelfCount: Int,
    val sampled: Boolean,
    val sampledMessageCount: Int,
    val sampledSelfCount: Int,
    val speakerCounts: RecapSpeakerCountResults? = null,
    val firstMessageAt: LocalDateTime? = null,
    val lastMessageAt: LocalDateTime? = null,
    val firstMessageSpeaker: String? = null,
) {
    companion object {
        fun from(scope: AnalysisScope): RecapScopeResult = RecapScopeResult(
            scope.fileMessageCount, scope.fileFirstDate, scope.fileLastDate, scope.periodStart, scope.periodEnd,
            scope.analyzedMessageCount, scope.analyzedSelfCount, scope.sampled, scope.sampledMessageCount, scope.sampledSelfCount,
            scope.speakerCounts?.let(RecapSpeakerCountResults::from), scope.firstMessageAt, scope.lastMessageAt,
            scope.firstMessageSpeaker,
        )
    }
}
