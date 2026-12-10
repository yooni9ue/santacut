package com.santacut.domain.analysis.model

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.global.model.SeoulTime
import java.time.Instant
import java.time.LocalDate

/**
 * 원본 파일 가운데 실제로 분석한 범위. 결과 화면 맨 위에 '2026년 대화만 분석했어요 · 분석 메시지 880개(전체 10,909개 중)'처럼 밝히는 데 쓴다.
 * 원본 파일 제출을 정규화할 때 분석 기간으로 거르기 전에 세어 조서 집계([com.santacut.domain.dossier.model.DossierStats.scope])에 함께 저장한다.
 * 개수와 날짜(한국 시각)만 담고 원문·이름은 담지 않는다. 메시지 수는 본문이 있는 메시지만 센다(빈 메시지는 처음부터 이벤트가 되지 않는다).
 *
 * @property fileMessageCount 원본 파일에서 읽은 메시지 수(본인과 상대 모두)
 * @property fileFirstDate 원본 파일의 첫 메시지 날짜
 * @property fileLastDate 원본 파일의 마지막 메시지 날짜
 * @property periodStart 분석 기간 첫날(올해 1월 1일, [AnalysisEvent.periodStart])
 * @property periodEnd 분석 기간 마지막 날(파일을 정규화한 날)
 * @property analyzedMessageCount 분석 기간 안 메시지 수(본인과 상대 모두). 조서 숫자는 이 메시지로 센다.
 * @property analyzedSelfCount 분석 기간 안 본인 메시지 수
 * @property sampled 제출 한도(본인 [AnalysisEvents.MAX_EVENTS]개, 전체 [AnalysisEvents.MAX_TOTAL_EVENTS]개, 글자 수)에 맞춰 일부만 골라 채점했는지
 * @property sampledMessageCount 채점에 넘긴 메시지 수(본인과 상대 모두). 고르지 않았으면 [analyzedMessageCount]와 같다.
 * @property sampledSelfCount 채점에 넘긴 본인 메시지 수
 */
data class AnalysisScope(
    @JsonProperty("file_message_count") val fileMessageCount: Int,
    @JsonProperty("file_first_date") val fileFirstDate: LocalDate?,
    @JsonProperty("file_last_date") val fileLastDate: LocalDate?,
    @JsonProperty("period_start") val periodStart: LocalDate,
    @JsonProperty("period_end") val periodEnd: LocalDate,
    @JsonProperty("analyzed_message_count") val analyzedMessageCount: Int,
    @JsonProperty("analyzed_self_count") val analyzedSelfCount: Int,
    @JsonProperty("sampled") val sampled: Boolean,
    @JsonProperty("sampled_message_count") val sampledMessageCount: Int,
    @JsonProperty("sampled_self_count") val sampledSelfCount: Int,
) {
    companion object {
        /**
         * 원본 파일의 이벤트 전체 [file], 그 가운데 분석 기간 이벤트 [analyzed], 채점에 넘긴 표본 [sampled]로 [now] 기준 분석 범위를 만든다.
         */
        fun of(file: AnalysisEvents, analyzed: AnalysisEvents, sampled: AnalysisEvents, now: Instant): AnalysisScope = AnalysisScope(
            file.size(), file.firstAt()?.let(::dateOf), file.lastAt()?.let(::dateOf),
            dateOf(AnalysisEvent.periodStart(now)), dateOf(now),
            analyzed.size(), analyzed.selfCount(),
            sampled.size() < analyzed.size(), sampled.size(), sampled.selfCount(),
        )

        private fun dateOf(instant: Instant): LocalDate = instant.atZone(SeoulTime.ZONE).toLocalDate()
    }
}
