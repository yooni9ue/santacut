package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonProperty
import com.santacut.application.roast.result.RecapResult
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

data class RecapResponse(
    @field:JsonProperty("assessment_id")
    @field:Schema(description = "카드를 만든 결과(평가) ID. 최신 평가입니다.")
    val assessmentId: String,
    @field:Schema(description = "카드 스킨. 선물이면 GIFT, 컷 아래면 COAL입니다(밤하늘 톤 스킨).", allowableValues = ["GIFT", "COAL"])
    val skin: String,
    @field:Schema(description = "총점(점, 소수 둘째 자리)", example = "73.73")
    val score: BigDecimal,
    @field:JsonProperty("score_text")
    @field:Schema(description = "총점 표시", example = "73.73")
    val scoreText: String,
    @field:JsonProperty("share_text")
    @field:Schema(
        description = "서버가 고정한 공유 문구. 등급마다 다르고 총점 표시(score_text)가 들어가며, 끝에 #산타컷 #구간 태그 해시태그가 붙습니다. 둘이 나눈 대화(group_chat false)면 단톡방 대신 갠톡이라 씁니다.",
        example = "산타가 내 단톡방 다 읽음. 73.73점, 굴뚝에 걸쳐서 겨우 통과. 넌 넘냐? #산타컷 #걸쳐서통과",
    )
    val shareText: String,
    @field:Schema(description = "전국 순위. 카드마다 같은 값이 있습니다. 순위 계산이 끝나면 참가자 수와 상관없이 늘 있고, 최신 결과가 아직 순위에 반영되지 않았으면 null입니다.", nullable = true)
    val rank: Int?,
    @field:JsonProperty("top_percent")
    @field:Schema(description = "상위 비율(%, 1~100). 순위와 그 순위 계산의 참가자 수로 냅니다. 순위가 없거나 참가자가 100명 아래면 null입니다.", nullable = true)
    val topPercent: Int?,
    @field:JsonProperty("ranking_pending")
    @field:Schema(description = "최신 결과가 아직 순위에 반영되지 않았으면 true입니다. 이때는 이 API를 다시 불러 순위가 들어올 때까지 기다립니다.")
    val rankingPending: Boolean,
    @field:ArraySchema(
        arraySchema = Schema(
            description = "카드 목록(순서 고정, 4~9장, 모두 1080x1920). 조서 집계가 있으면 맨 앞에 NUMBERS, 그 뒤에 STAT(최대 4)이 붙습니다. " +
                "선물 덱: (NUMBERS), (STAT…), REASON(최대 2), CUT(1), (PERSONA), VERDICT, CONCLUSION. 컷 아래 덱: (NUMBERS), (STAT…), CUT(최대 2), KEEP(1), (PERSONA), VERDICT, CONCLUSION. " +
                "말풍선 300개 아래면 근거 카드는 종류마다 한 장씩 두 장입니다. STAT은 덱이 9장을 넘지 않는 만큼만 붙습니다(입버릇, 시간대, 날짜, 스타일 순으로 남김). CUTLINE은 더 보내지 않고 표는 VERDICT의 bands로 옮겼습니다.",
        ),
        schema = Schema(
            oneOf = [
                NumbersCardResponse::class, StatCardResponse::class, ReasonCardResponse::class, CutCardResponse::class, KeepCardResponse::class,
                PersonaCardResponse::class, VerdictCardResponse::class, ConclusionCardResponse::class,
            ],
        ),
    )
    val cards: RecapCardResponses,
) {
    companion object {
        fun from(result: RecapResult): RecapResponse = RecapResponse(
            result.assessmentId, result.skin, result.score, result.scoreText, result.shareText, result.top.rank, result.top.topPercent,
            result.top.rankingPending, RecapCardResponses.from(result),
        )
    }
}
