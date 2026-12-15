package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapScopeResult
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema
import java.time.format.DateTimeFormatter

data class ScopeResponse(
    @field:JsonProperty("file_message_count")
    @field:Schema(description = "올린 파일에서 읽은 메시지(말풍선) 수. 본인과 상대 모두, 사진·이모티콘·삭제 안내·본문이 빈 말풍선 포함, 날짜 줄·입장/퇴장 같은 시스템 줄 제외. 여러 줄 메시지는 하나로 셉니다.", example = "10909")
    val fileMessageCount: Int,
    @field:JsonProperty("file_first_date")
    @field:Schema(description = "파일 첫 메시지 날짜(한국 시각). 메시지가 없으면 null입니다.", format = "date", nullable = true, example = "2019-04-01")
    val fileFirstDate: String?,
    @field:JsonProperty("file_last_date")
    @field:Schema(description = "파일 마지막 메시지 날짜(한국 시각). 메시지가 없으면 null입니다.", format = "date", nullable = true, example = "2026-12-07")
    val fileLastDate: String?,
    @field:JsonProperty("period_start")
    @field:Schema(description = "분석 기간 첫날(올해 1월 1일, 한국 시각). 이 날보다 앞선 대화는 분석하지 않았습니다.", format = "date", example = "2026-01-01")
    val periodStart: String,
    @field:JsonProperty("period_end")
    @field:Schema(description = "분석 기간 마지막 날(파일을 분석한 날, 한국 시각)", format = "date", example = "2026-12-07")
    val periodEnd: String,
    @field:JsonProperty("analyzed_message_count")
    @field:Schema(description = "분석 기간 안 메시지 수(본인과 상대 모두). 숫자·기록 카드는 이 메시지로 셉니다.", example = "880")
    val analyzedMessageCount: Int,
    @field:JsonProperty("analyzed_self_count")
    @field:Schema(description = "분석 기간 안 본인 메시지 수", example = "412")
    val analyzedSelfCount: Int,
    @field:Schema(description = "메시지가 많아 제출 한도(본인 2,000개, 전체 6,000개, 글자 수)에 맞춰 일부만 골라 채점했으면 true입니다. 달마다 고르게 고릅니다.")
    val sampled: Boolean,
    @field:JsonProperty("sampled_message_count")
    @field:Schema(description = "채점에 넘긴 메시지 수(본인과 상대 모두). sampled가 false면 analyzed_message_count와 같습니다.", example = "880")
    val sampledMessageCount: Int,
    @field:JsonProperty("sampled_self_count")
    @field:Schema(description = "채점에 넘긴 본인 메시지 수", example = "412")
    val sampledSelfCount: Int,
    @field:JsonProperty("speaker_counts")
    @field:ArraySchema(
        arraySchema = Schema(
            description = "분석 기간 안 화자별 메시지 수. 본인이 맨 앞이고, 모든 값의 합은 analyzed_message_count와 같습니다. " +
                "이 값을 세기 전(2026-12-10 이전) 결과는 null입니다.",
            nullable = true,
        ),
        schema = Schema(implementation = SpeakerCountResponse::class),
    )
    val speakerCounts: SpeakerCountResponses?,
    @field:JsonProperty("first_message_at")
    @field:Schema(
        description = "분석 기간 첫 메시지를 보낸 때(한국 시각, yyyy-MM-dd HH:mm, 본인과 상대 모두). 이 값을 세기 전(2026-12-10 이전) 결과는 null입니다.",
        nullable = true, example = "2026-01-16 21:13",
    )
    val firstMessageAt: String?,
    @field:JsonProperty("last_message_at")
    @field:Schema(
        description = "분석 기간 마지막 메시지를 보낸 때(한국 시각, yyyy-MM-dd HH:mm). 이 값을 세기 전(2026-12-10 이전) 결과는 null입니다.",
        nullable = true, example = "2026-12-07 14:38",
    )
    val lastMessageAt: String?,
    @field:JsonProperty("first_message_speaker")
    @field:Schema(
        description = "분석 기간 첫 메시지를 보낸 사람의 화자 표시(speaker_counts의 speaker와 같은 '본인', '상대1' 등). 실제 이름은 싣지 않습니다. " +
            "이 값을 세기 전(2026-12-15 이전) 결과는 null입니다.",
        nullable = true, example = "상대1",
    )
    val firstMessageSpeaker: String?,
) {
    companion object {
        fun from(result: RecapScopeResult): ScopeResponse = ScopeResponse(
            result.fileMessageCount, result.fileFirstDate?.toString(), result.fileLastDate?.toString(), result.periodStart.toString(),
            result.periodEnd.toString(), result.analyzedMessageCount, result.analyzedSelfCount, result.sampled, result.sampledMessageCount,
            result.sampledSelfCount, result.speakerCounts?.let(SpeakerCountResponses::from),
            result.firstMessageAt?.format(MINUTE), result.lastMessageAt?.format(MINUTE), result.firstMessageSpeaker,
        )

        private val MINUTE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }
}
