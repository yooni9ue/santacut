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
    @field:JsonProperty("gift_eligible")
    @field:Schema(description = "올해 선물을 받는 착한 아이면 true, 받지 못하면 false입니다.")
    val giftEligible: Boolean,
    @field:JsonProperty("delivery_sequence")
    @field:Schema(description = "선물을 받는 순서. 선물을 받지 못하거나 최신 결과의 순위가 아직 계산되지 않았으면 null입니다. 동점자의 공동 순위(rank)와 다를 수 있습니다.", nullable = true)
    val deliverySequence: Int?,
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
    @field:Schema(
        description = "다시 불러야 하면 true입니다. 최신 결과가 아직 순위에 반영되지 않았거나, 리캡 카드 문장(recap_pending)이나 장문 보고서(report_pending)를 아직 쓰는 중이면 true입니다. " +
            "이때는 이 API를 다시 불러 순위와 나머지 카드, 보고서가 들어올 때까지 기다립니다. 리캡을 쓰는 중에는 순위가 이미 있어도(rank가 있어도) true입니다. " +
            "보고서만 기다리는 동안에도 true이지만 채점 뒤 길어야 약 100초 안에 false가 됩니다.",
    )
    val rankingPending: Boolean,
    @field:JsonProperty("recap_pending")
    @field:Schema(
        description = "리캡 카드 문장을 아직 쓰는 중이면 true입니다(장문 보고서 대기는 report_pending). 이때 deck_version 3은 cards가 JUDGMENT 한 장뿐이고(덱 대신 쓰는 중 자리를 보여 줍니다), deck_version 2는 서버 집계로 만든 앞부분(NUMBERS, STAT)뿐입니다(집계가 없으면 VERDICT 한 장). " +
            "문장이 저장되면 같은 assessment_id로 나머지 카드가 붙은 완성 덱이 옵니다. 채점 뒤 길어야 약 100초 안에 false가 됩니다.",
    )
    val recapPending: Boolean,
    @field:JsonProperty("report_pending")
    @field:Schema(
        description = "장문 보고서(report)를 아직 쓰는 중이면 true입니다(2026-12-08 추가). cards는 recap_pending에 따라 완성 덱일 수 있습니다. " +
            "2026-12-09부터 보고서는 세 묶음으로 나눠 쓰고 끝난 절부터 보내므로, 판결 묶음(ruling, scores와 제목·요약)이 끝나면 report_pending이 true여도 report가 오고 " +
            "아직 쓰는 절은 report_sections_pending에 있습니다. 판결 묶음 전에는 report가 null입니다. " +
            "ranking_pending도 함께 true라 다시 부르면 나머지 절이 옵니다. 채점 뒤 길어야 약 100초 안에 false가 되고, 그때도 report가 null이면 카드만 보여 줍니다.",
    )
    val reportPending: Boolean,
    @field:JsonProperty("report_sections_pending")
    @field:ArraySchema(
        arraySchema = Schema(
            description = "아직 쓰는 중인 보고서 절 key(2026-12-09 추가, 보고서 순서: ruling, nice, naughty, scenes, scores, advice 가운데). report_pending이 true일 때만 차 있고, " +
                "보고서를 다 썼거나 기다리지 않으면 빈 배열입니다. report.sections에 없는 절이 여기 있으면 그 자리에 쓰는 중 표시를 둡니다. " +
                "report_pending이 false가 됐는데 report.sections에 없는 절은 쓰지 못한 절이니 빼고 보여 줍니다.",
        ),
        schema = Schema(type = "string", example = "nice"),
    )
    val reportSectionsPending: List<String>,
    @field:ArraySchema(
        arraySchema = Schema(
            description = "카드 목록(순서 고정, 모두 1080x1920). deck_version이 3이면 심판 덱 카드(docs/design/recap-judgment-deck.md 순서)이고, " +
                "recap_pending 동안은 판정 패널 재료인 JUDGMENT 한 장만 옵니다(2026-12-18부터, 카드 대신 쓰는 중 자리를 보여 주세요). 아래는 deck_version 2(심판 덱 재료가 없는 옛 결과) 설명입니다. 조서 집계가 있으면 맨 앞에 NUMBERS, 그 뒤에 STAT(최대 5)이 붙습니다. " +
                "선물 덱: (NUMBERS), (STAT…), REASON(1), CUT(1), (PERSONA), VERDICT, CONCLUSION. 컷 아래 덱: (NUMBERS), (STAT…), CUT(1), KEEP(1), (PERSONA), VERDICT, CONCLUSION. " +
                "근거 카드는 늘 두 장입니다. STAT은 덱이 11장(말풍선 300개 아래면 9장)을 넘지 않는 만큼만 붙습니다(입버릇, 시간대, 날짜, 스타일 순으로 남김). CUTLINE은 더 보내지 않고 표는 VERDICT의 bands로 옮겼습니다. " +
                "recap_pending이 true면 앞부분 NUMBERS·STAT만(집계가 없으면 VERDICT 한 장) 오고, 완성 덱도 이 앞부분과 같은 순서로 시작합니다.",
        ),
        schema = Schema(
            oneOf = [
                NumbersCardResponse::class, StatCardResponse::class, ReasonCardResponse::class, CutCardResponse::class, KeepCardResponse::class,
                PersonaCardResponse::class, VerdictCardResponse::class, ConclusionCardResponse::class, JudgmentCardResponse::class, SideTopCardResponse::class,
                RoomTitlesCardResponse::class, SceneCardResponse::class, ActivityCardResponse::class, RelationCardResponse::class,
                GiftSentenceCardResponse::class, ShareSummaryCardResponse::class, GroupTableCardResponse::class,
            ],
        ),
    )
    val cards: RecapCardResponses,
    @field:Schema(
        description = "장문 보고서(2026-12-08 추가). sections는 다 쓴 절만 보고서 순서로 싣습니다(쓰는 중인 절은 report_sections_pending). 산타 분석관이 브리핑하는 분석 보고서 형태의 긴 글로(요약 줄, 절마다 한 줄 판정·근거 칩·문단), 카드가 다 담지 못한 숫자·장면·항목 점수를 풀어 설명합니다. " +
            "채점 뒤 카드 문장과 나란히 쓰며, 쓰는 동안은 null이고 report_pending·ranking_pending이 true입니다. 보고서 호출이 꺼졌거나 실패·검증 탈락했거나 기능 전 결과면 " +
            "report_pending이 false여도 null이니 그때는 카드를 보여 줍니다. 공유 링크에는 싣지 않습니다(공유는 카드 그대로).",
        nullable = true,
    )
    val report: ReportResponse?,
    @field:Schema(
        description = "올린 파일 가운데 실제로 분석한 범위(2026-12-10 추가). 결과 화면 맨 위에 '2026년 대화만 분석했어요 · 분석 메시지 880개(전체 10,909개 중) · " +
            "파일 기간 2019.04.01~2026.12.07'처럼 밝히는 데 씁니다. 원본 파일로 올린 결과만 있고, 이벤트 JSON 제출이나 이 기능 전 결과면 필드가 없습니다(null).",
        nullable = true,
    )
    val scope: ScopeResponse?,
    @field:Schema(description = "점수와 지표 기준(2026-12-10 추가). 결과 화면의 접는 '점수와 지표 기준' 칸에 그대로 찍습니다.")
    val definitions: DefinitionsResponse,
    @field:Schema(
        description = "서버가 잰 생성 시간(2026-12-10 추가). 분석 작업을 받은 때부터 점수(scored_ms)와 장문 보고서 완성(report_ms, 2026-12-11 #231부터 카드 문장 시간 제외)까지의 밀리초입니다. " +
            "결과 화면에 '리포트 생성 48.21초'처럼 초 단위(소수 둘째 자리)로 보여 줄 때 씁니다. 이 기능 전 결과면 null입니다.",
        nullable = true,
    )
    val timing: TimingResponse?,
    @field:JsonProperty("phrase_facts")
    @field:ArraySchema(
        arraySchema = Schema(
            description = "본인 입버릇 기록(2026-12-10 추가, 이슈 #226). 분석 기간 본인 말풍선 전부로 센 입버릇과 처음 쓴 때를 실제로 친 꼴의 횟수가 많은 순으로 10개까지 싣습니다. " +
                "결과 화면 '입버릇 기록'에서 원본과 대조하게 합니다. 조서 집계가 없거나 이 기능 전 결과면 빈 배열입니다.",
        ),
        schema = Schema(implementation = PhraseFactResponse::class),
    )
    val phraseFacts: PhraseFactResponses,
    @field:JsonProperty("deck_version")
    @field:Schema(
        description = "카드 덱 판(2026-12-15 추가). 3이면 심판 덱(NICE_TOP 2장, NAUGHTY_TOP 2장, JUDGMENT, ROOM_TITLES, SCENE_OF_YEAR, ACTIVITY, RELATION, " +
            "GIFT_SENTENCE, SHARE_SUMMARY, GROUP_TABLE 순, 재료가 없는 카드는 빠짐, SCORE_BREAKDOWN은 2026-12-18부터 보내지 않음)이고, 심판 덱 재료가 없는 옛 결과(이 기능 전 조서, 이벤트 JSON 제출)는 2(덱 2판 카드)입니다. 계약: docs/design/recap-judgment-deck.md",
        allowableValues = ["2", "3"],
    )
    val deckVersion: Int,
) {
    companion object {
        fun from(result: RecapResult): RecapResponse = RecapResponse(
            result.assessmentId, result.skin, result.score, result.scoreText, result.giftEligible, result.deliverySequence,
            result.shareText, result.top.rank, result.top.topPercent,
            result.refetchNeeded(), result.recapPending, result.reportPending, result.reportSectionsPending, RecapCardResponses.from(result),
            result.report?.let(ReportResponse::from), result.scope?.let(ScopeResponse::from), DefinitionsResponse.from(result),
            result.timing?.let(TimingResponse::from), PhraseFactResponses.from(result.phraseFacts), result.deckVersion,
        )
    }
}
