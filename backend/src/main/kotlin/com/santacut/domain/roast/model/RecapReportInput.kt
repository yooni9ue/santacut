package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 장문 보고서 작가(recap-report 프롬프트)에게 보내는 사용자 메시지 JSON. 팩폭 작가와 같은 가린 재료([RoastBrief])에 항목 점수와 덱이 싣지 않은 덧붙는 사실을 더한다.
 * 상대 말풍선은 앞뒤 창([contexts])에 가린 채로만 들어가고, 인용할 수 있는 줄은 본인 줄([transcript]) 번호뿐이다.
 *
 * @property verdict 판정(총점, 컷, 구간)
 * @property dimensions 항목 점수 전부
 * @property facts 서버가 센 사실(뜻과 수준)
 * @property chips 사실마다 서버 값과 그 사실에 맞는 본인 줄 번호
 * @property statCards 숫자·기록 카드에 찍히는 값 전부
 * @property extraFacts 덱 카드에 다 싣지 못한 덧붙는 사실(이름 값)
 * @property quotable 작은따옴표로 인용해도 되는 입버릇
 * @property topics 막별 화제 후보
 * @property transcript 막별 본인 말풍선(줄번호|월-일 요일 시:분|본문, 13판부터 분까지). quotes의 line_id는 이 줄 번호다.
 * @property contexts 일부 줄의 앞뒤 메시지(가린 뒤, 13판부터 보낸 때 `월-일 시:분`을 붙인다)
 * @property contradictions 자기모순 짝. 없으면 싣지 않는다.
 * @property chatType 대화 종류(1:1, group). 모르면 싣지 않는다.
 * @property participantCount 본인을 포함한 대화 참여자 수. 모르면 싣지 않는다.
 * @property writeSections 이번 호출에서 쓸 절 key(7판부터). 묶음으로 나눠 부르면 그 묶음의 절이고, 한 번에 부르면 여섯 절 모두다. ruling이 있을 때만 제목과 요약 줄도 쓴다.
 *   비었으면 싣지 않는다(6판까지의 입력).
 * @property slangPool 이번 호출에서 쓸 수 있는 유행어(9판부터). 묶음으로 나눠 부르면 그 묶음 몫([ReportSectionGroup.slangPool])이라 묶음끼리 겹치지 않고,
 *   한 번에 부르면 팔레트 전부([ReportSectionGroup.SLANG_PALETTE])다. 비었으면 싣지 않는다.
 * @property sceneFacts [contexts]가 있는 줄마다의 서버 장면 사실([SceneFact], 13판부터). 시간 간격·순서·연달아 여부·장면 구분은 이 값만 쓰게 한다. 비었으면 싣지 않는다.
 * @property sceneDateRule 장면 날짜 규칙([SceneDate.RULE], 이슈 #226). [sceneFacts]에 날짜 표현(mentioned_dates)이 있을 때만 싣는다.
 * @property scheduleScenes 날짜를 말하며 일정을 맞춘 장면의 인용할 수 있는 본인 줄 번호([RoastBrief.reportScheduleLineIds], 이슈 #232). 없으면 싣지 않는다.
 * @property scheduleSceneRule 일정 장면 규칙([SceneDate.SCHEDULE_RULE], 이슈 #232). [scheduleScenes]가 있을 때만 싣는다.
 * @property countFacts 분석 기간 전체로 센 메시지 수·화자별 수·물음표·입버릇 횟수와 셈 규칙([ReportCounts], 이슈 #217). 서버 사실이라 [withoutChat]에도 남는다. 조서 집계가 없으면 싣지 않는다.
 */
data class RecapReportInput(
    val verdict: ReportVerdict,
    val dimensions: List<ReportDimension>,
    val facts: RoastFacts,
    val chips: RoastChipHints,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("stat_cards") val statCards: StatCardHints,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("extra_facts") val extraFacts: List<String>,
    val quotable: RoastQuotes,
    val topics: RoastTopics,
    val transcript: List<RoastTranscriptAct>,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val contexts: Map<String, List<String>>,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val contradictions: Map<String, String>,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("chat_type") val chatType: String?,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("participant_count") val participantCount: Int?,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("write_sections") val writeSections: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("slang_pool") val slangPool: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("scene_facts") val sceneFacts: Map<String, SceneFact> = emptyMap(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("count_facts") val countFacts: ReportCounts? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("scene_date_rule") val sceneDateRule: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("schedule_scenes") val scheduleScenes: List<Int> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("schedule_scene_rule") val scheduleSceneRule: String? = null,
) {
    /**
     * 대화 글(입버릇, 화제, 말풍선, 앞뒤 창, 자기모순, 장면 사실, 일정 장면 줄 번호)을 뺀 서버 사실만의 입력. 보고서 검증이 날짜·비교 말을 서버 사실에서만 찾게 할 때 쓴다
     * ([ReportGrounds.factText]). 대화 글 속 '3월 16일' 같은 말이 사실 근거가 되지 않게 한다.
     */
    fun withoutChat(): RecapReportInput = copy(
        quotable = RoastQuotes.EMPTY, topics = RoastTopics.EMPTY, transcript = emptyList(), contexts = emptyMap(), contradictions = emptyMap(), sceneFacts = emptyMap(),
        scheduleScenes = emptyList(),
    )

    /** 절 [keys]만 쓰고 유행어는 [slangPool]에서만 고르게 한 입력. */
    fun writing(keys: List<String>, slangPool: List<String>): RecapReportInput = copy(writeSections = keys, slangPool = slangPool)
}
