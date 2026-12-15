package com.santacut.domain.analysis.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.domain.global.model.SeoulTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * 원본 파일 가운데 실제로 분석한 범위. 결과 화면 맨 위에 '2026년 대화만 분석했어요 · 분석 메시지 880개(전체 10,909개 중)'처럼 밝히는 데 쓴다.
 * 원본 파일 제출을 정규화할 때 분석 기간으로 거르기 전에 세어 조서 집계([com.santacut.domain.dossier.model.DossierStats.scope])에 함께 저장한다.
 * 개수와 날짜(한국 시각)만 담고 원문·이름은 담지 않는다.
 *
 * 메시지 수는 말풍선 수다. 이름이 붙은 메시지 줄 하나가 하나이고, 사진·동영상·이모티콘·삭제 안내만 있는 말풍선도 센다(이슈 #217 전에는 파서가 이런 말풍선을 버려
 * 실제보다 적게 셌다). 본문이 빈 메시지(`이름 : `)도 센다(이슈 #226). 날짜 구분선, 입장·퇴장 같은 이름 없는 시스템 줄은 메시지가 아니다. 여러 줄로 이어진 메시지는 하나로 센다.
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
 * @property speakerCounts 분석 기간 안 화자별 메시지 수(본인과 상대, 화자 표시만). 합은 [analyzedMessageCount]와 같다. 이 값을 세기 전에 저장한 범위는 null이다.
 * @property firstMessageAt 분석 기간 첫 메시지를 보낸 때(한국 시각, 본인과 상대 모두). 사용자가 '2026년 첫 메시지 1월 16일'을 대조하게 한다(이슈 #226).
 *   분석 기간 메시지가 없거나 이 값을 세기 전에 저장한 범위는 null이다.
 * @property lastMessageAt 분석 기간 마지막 메시지를 보낸 때(한국 시각). [firstMessageAt]과 같은 규칙이다.
 * @property firstMessageSpeaker 분석 기간 첫 메시지를 보낸 사람의 화자 표시([SpeakerCounts]와 같은 `본인`·`상대1`). 이슈 #260: 화면이 첫 메시지를 본인 것처럼 읽히게 찍었다.
 *   이 값을 세기 전에 저장한 범위는 null이다.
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
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("speaker_counts") val speakerCounts: SpeakerCounts? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("first_message_at") val firstMessageAt: LocalDateTime? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("last_message_at") val lastMessageAt: LocalDateTime? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("first_message_speaker") val firstMessageSpeaker: String? = null,
) {
    companion object {
        /**
         * 원본 파일의 이벤트 전체 [file], 그 가운데 분석 기간 이벤트 [analyzed], 채점에 넘긴 표본 [sampled]로 [now] 기준 분석 범위를 만든다.
         */
        fun of(file: AnalysisEvents, analyzed: AnalysisEvents, sampled: AnalysisEvents, now: Instant): AnalysisScope = AnalysisScope(
            file.size(), file.firstAt()?.let(::dateOf), file.lastAt()?.let(::dateOf),
            dateOf(AnalysisEvent.periodStart(now)), dateOf(now),
            analyzed.size(), analyzed.selfCount(),
            sampled.size() < analyzed.size(), sampled.size(), sampled.selfCount(), analyzed.speakerCounts(),
            analyzed.firstAt()?.let(::minuteOf), analyzed.lastAt()?.let(::minuteOf), analyzed.firstSpeaker(),
        )

        private fun dateOf(instant: Instant): LocalDate = instant.atZone(SeoulTime.ZONE).toLocalDate()

        private fun minuteOf(instant: Instant): LocalDateTime = LocalDateTime.ofInstant(instant, SeoulTime.ZONE).truncatedTo(ChronoUnit.MINUTES)
    }
}
