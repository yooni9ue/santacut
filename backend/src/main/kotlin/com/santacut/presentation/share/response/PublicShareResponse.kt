package com.santacut.presentation.share.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonRawValue
import com.santacut.application.share.result.PublicShareResult
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "링크를 받은 사람이 보는 공개 결과. 공유 링크를 만든 순간 고정한 값이라 지금 순위와 다를 수 있습니다.")
data class PublicShareResponse(
    @field:Schema(description = "공유한 참가자 닉네임", example = "루돌프인턴")
    val nickname: String,
    @field:JsonProperty("score_text")
    @field:Schema(description = "총점 표시(소수 둘째 자리)", example = "82.45")
    val scoreText: String,
    @field:Schema(description = "공유 당시 순위", example = "12")
    val rank: Int,
    @field:Schema(description = "공유 당시 공동 순위였는지")
    val tied: Boolean,
    @field:Schema(description = "공유 당시 판정 제목")
    val verdict: String,
    @field:Schema(description = "공유 당시 판정 한 줄")
    val comment: String,
    @field:JsonProperty("eta_date")
    @field:Schema(description = "선물 도착 예정일(서울 날짜). 이전 클라이언트 호환용입니다.", format = "date", example = "2026-12-25")
    val etaDate: String,
    @field:Schema(description = "공유 당시 선물 도착 예정 시각(UTC, ISO-8601)", format = "date-time")
    val eta: String,
    @field:JsonProperty("participant_count")
    @field:Schema(description = "공유 당시 전체 참가자 수. 이전 링크에는 없습니다.", nullable = true)
    val participantCount: Long?,
    @field:Schema(description = "공유 당시 순위 상태", allowableValues = ["PREVIEW", "FINAL"])
    val stage: String,
    @field:JsonProperty("archetype_name")
    @field:Schema(description = "산타 유형 이름. 예전 링크면 없습니다.", nullable = true)
    val archetypeName: String?,
    @field:JsonProperty("top_percent")
    @field:Schema(description = "공유 당시 상위 몇 %. 참가자 100명 미만이었으면 없습니다.", nullable = true)
    val topPercent: Int?,
    @field:Schema(description = "본인이 싣기로 고른 한마디. 공유할 때 include_quote=false였으면 없습니다.", nullable = true)
    val quote: String?,
    @field:JsonProperty("shared_at")
    @field:Schema(description = "공유 링크를 만든 시각(UTC)", format = "date-time")
    val sharedAt: String,
    @field:Schema(description = "카드 덱 스킨. 카드 덱이 없으면 없습니다.", allowableValues = ["GIFT", "COAL"], nullable = true)
    val skin: String?,
    @field:JsonRawValue
    @field:ArraySchema(
        arraySchema = Schema(
            description = "공유 당시 카드 덱(저장 순서 그대로). 카드마다 kind, index, score_text, rank, top_percent, rank_label과 그 종류가 쓰는 필드가 있고 GET /v1/me/recap의 cards와 같은 snake_case 이름을 씁니다. " +
                "심판 덱 카드(JUDGMENT 등)는 저장한 제목(title)·판정 글자(verdict)·한 줄(line)·표시 줄(details)과 카드 내용 21판부터의 구조 값(items, titles, lines, months, hours, rows 등)을 싣습니다. " +
                "선물 도착은 delivery_label에 날짜만 싣고 delivery_eta는 싣지 않습니다. 카드 덱이 없거나 읽을 수 없으면 없습니다.",
            nullable = true,
        ),
        schema = Schema(type = "object", description = "카드 한 장"),
    )
    val cards: String?,
    @field:Schema(description = "공개 결과 페이지 주소", format = "uri")
    val url: String,
    @field:JsonProperty("image_url")
    @field:Schema(description = "1200×630 미리보기 PNG 주소(Open Graph 이미지)", format = "uri")
    val imageUrl: String,
) {
    companion object {
        fun from(result: PublicShareResult): PublicShareResponse = PublicShareResponse(
            result.nickname, result.scoreText, result.rank, result.tied, result.verdict, result.comment, result.etaDate, result.eta, result.participantCount, result.stage,
            result.archetypeName, result.topPercent, result.quote, result.sharedAt, result.skin, result.cardsJson, result.url, result.imageUrl,
        )
    }
}
