package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 팩폭 작가에게 보내는 사용자 메시지 JSON. 숫자 값은 칩 후보의 참고 값([chips])에만 담는다.
 *
 * @property verdict gift 또는 coal
 * @property margin 컷과의 거리 말(넉넉, 아슬아슬, 한참). 등급 경계를 따른다.
 * @property gradeCode 등급 코드([com.santacut.domain.analysis.model.GiftGrade] 이름). 판정 한 줄의 구간 템플릿을 고른다.
 * @property temperature 등급 온도(넉넉한 통과, 아슬아슬 통과, 내년 유망주, 내년 다크호스, 애정 어린 놀림)
 * @property facts 서버가 센 사실 목록. key가 곧 chip_key다.
 * @property chips 근거 카드에 고를 수 있는 칩 후보와 서버 값(참고용)
 * @property slots 서버가 정한 근거 카드 수. kind별로 정확히 이만큼 쓴다.
 * @property quotable 작은따옴표로 인용해도 되는 입버릇
 * @property topics 막별 화제 후보
 * @property transcript 막별 본인 말풍선(가린 뒤). 줄 앞 번호가 line_id다. 상대 말풍선은 넣지 않는다.
 * @property slang 써도 되는 유행어 표기 → 뜻(roast/slang.json). 목록 밖 유행어는 쓰지 않게 한다.
 * @property rewrite 다시 쓰기 요청. 첫 호출이면 싣지 않는다.
 * @property punchTemplates 이 사람에게 정해 준 결론 마지막 한 줄 펀치 틀(참가자·해 시드로 구간 풀을 돌린 자리). final_line은 이 틀을 쓴다.
 * @property verdictTemplate 이 사람에게 정해 준 판정 한 줄 틀(이 구간 풀에서 시드로 고른 것). 다른 구간의 틀은 보내지 않는다.
 * @property nearMiss 컷과 1점 안일 때의 말("컷 바로 위 0.13점 차"). 아니면 싣지 않는다.
 * @property signatureChipKey 이 사람을 가장 잘 말하는 대표 사실 칩. 근거 카드나 hero_chip_key 가운데 한 곳에 꼭 쓴다. 작가가 놓을 수 없는 칩이면 싣지 않는다.
 * @property bannedMarks 이 사람의 구간이 쓸 수 없는 다른 구간의 이름·밈. 판정 한 줄, title, final_line에 쓰면 떨어진다.
 * @property quoteCutChipKey 본인 말풍선을 붙여 깎인 말 한 장에 꼭 쓸 입버릇 칩([RoastBrief.quoteCutKey]). 없으면 싣지 않는다.
 * @property heroQuoteChipKey 결론 대표로 고를 본인 말 칩([RoastBrief.heroKey]). 있으면 대표는 이 칩(또는 다른 입버릇 칩)과 그 입버릇이 든 본인 말풍선이어야 하고
 * 통계 칩만 대표로 띄우면 떨어진다. 본인 말풍선을 붙일 칩이 없으면 싣지 않는다.
 * @property chatType 대화 종류("1:1" 둘이 나눈 대화, "group" 여럿). 1:1이면 단톡·방·다들을 쓰지 않는다. 모르면 싣지 않는다.
 * @property participantCount 본인을 포함한 대화 참여자 수. 모르면 싣지 않는다.
 * @property contexts 칩에 붙일 수 있는 줄 가운데 일부의 앞뒤 메시지(본인·상대, 가린 뒤, [LineContexts.sceneInput]). 줄 번호 → `뒤1 [다른 사람] +26분|본문` 목록이고 22판부터 가운데 말풍선(`지금 [본인]|본문`)도 순서대로 낀다. 없으면 싣지 않는다.
 * @property verdictWords 마지막 한 줄이 판결에 묶을 판정 말(구간 이름, 구간 문구, 컷 거리 말, 선물 도착 말)
 * @property angles 필드마다 정해 준 후보 각도와 밈 틀([RoastAngles], 17판). 비면 싣지 않는다.
 * @property hooks 칩 후보 줄 가운데 훅 표시([HookFlag])가 붙은 줄의 표시(13차, 줄 번호 → 표시 목록). 비면 싣지 않는다.
 * @property frameMenu 이 덱에서 쓸 수 있는 밈 틀 메뉴([RoastAngles.frameMenu], 13차). 장면에 맞는 틀만 덱에 한 번 쓴다. 비면 싣지 않는다.
 * @property finalShape 이 덱에 정해 준 마지막 한 줄 꼴([FinalShape], 13차). 첫 후보를 이 꼴로 쓴다. 없으면 싣지 않는다.
 * @property quiet 말수 적은 사람이면 true(13차). 짧은 답과 그 뒤 다른 사람 답을 재료로 쓰게 한다. 아니면 싣지 않는다.
 * @property statCards 근거 카드보다 앞에 숫자·기록 카드로 이미 찍힌 사실([StatCardHints], 19판). 근거 카드·결론은 이 숫자를 되풀이하지 않고 다른 사실을 더한다. 비면 싣지 않는다.
 * @property minQuotedCards 말풍선(line_id)을 붙여 써야 하는 근거 카드 수(19판, [RoastBrief.minQuotedCards]). 말풍선을 붙일 칩이 모자라면 싣지 않는다.
 * @property glosses 앞뒤 창을 싣는 줄마다 헷갈리는 짧은 말 풀이(21판, 줄 번호 → `말풍선: 문장 끝 '와'는 오라는 말` 목록). 비면 싣지 않는다.
 * @property mustFlips 이 덱에서 가장 센 반전 줄(21판, [RoastBrief.mustFlips], 많아야 두 줄). reason이나 cut 카드 한 장은 이 가운데 한 줄로 쓴다. 비면 싣지 않는다.
 * @property mustUse 이 덱에서 꼭 쓸 재료 줄(22판, [RoastBrief.mustUse], 많아야 세 줄). 23판부터 자기모순 줄이 맨 앞이고 다른 사람이 가장 크게 웃거나 놀란 줄이 뒤따른다. 근거 카드는 이 줄부터 쓴다. 비면 싣지 않는다.
 * @property contradictions 이 덱의 자기모순 짝(23판, [RoastBrief.contradictions], 줄번호 → `지금 [본인]|본문 → 뒤2 [본인] +1분|본문`, 많아야 세 줄). 근거 카드가 쓰지 않은 짝은 판정 한 줄·마지막 한 줄 재료다. 비면 싣지 않는다.
 * @property avoidFrames 쓰지 말 틀(은퇴한 밈 틀과 덱마다 되풀이된 틀, 22판). 비면 싣지 않는다.
 * @property sideRule 착한 짓·나쁜 짓 칩 쪽 규칙([SIDE_RULE], 2026-12-15 운영 피드백). 칩 후보 kinds를 어긴 카드는 서버가 버린다는 것을 문장으로 한 번 더 알린다.
 * @property flips 훅 표시 붙은 줄마다 반전을 낸 메시지의 가린 창 글(20판, 줄 번호 → `[다른 사람] +1분|본문`). 근거 카드 둘째 문장의 재료다. 비면 싣지 않는다.
 */
data class RoastInput(
    val verdict: String,
    val margin: String,
    @JsonProperty("grade_code") val gradeCode: String,
    val temperature: String,
    val facts: RoastFacts,
    val chips: RoastChipHints,
    val slots: RoastSlots,
    val quotable: RoastQuotes,
    val topics: RoastTopics,
    val transcript: List<RoastTranscriptAct>,
    val slang: Map<String, String> = emptyMap(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val rewrite: RoastRewrite? = null,
    @JsonProperty("punch_templates") val punchTemplates: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("verdict_template") val verdictTemplate: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("near_miss") val nearMiss: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("signature_chip_key") val signatureChipKey: String? = null,
    @JsonProperty("banned_marks") val bannedMarks: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("quote_cut_chip_key") val quoteCutChipKey: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("hero_quote_chip_key") val heroQuoteChipKey: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("chat_type") val chatType: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("participant_count") val participantCount: Int? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val contexts: Map<String, List<String>> = emptyMap(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("verdict_words") val verdictWords: VerdictWords? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val angles: RoastAngles = RoastAngles(emptyList()),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val hooks: Map<String, List<HookFlag>> = emptyMap(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("frame_menu") val frameMenu: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("final_shape") val finalShape: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val quiet: Boolean? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("stat_cards") val statCards: StatCardHints = StatCardHints.EMPTY,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("min_quoted_cards") val minQuotedCards: Int? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val flips: Map<String, String> = emptyMap(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val glosses: Map<String, List<String>> = emptyMap(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("must_flips") val mustFlips: List<Int> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("must_use") val mustUse: List<Int> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("avoid_frames") val avoidFrames: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val contradictions: Map<String, String> = emptyMap(),
    @JsonProperty("side_rule") val sideRule: String = SIDE_RULE,
) {
    companion object {
        /**
         * 착한 짓·나쁜 짓 칩 쪽 규칙. 운영 덱에서 작가가 짧은 말풍선 칩을 reason에 써 카드가 버려졌고(나쁜 짓 0장), 물음표 살포율이 착한 짓에 찍혔다(2026-12-15).
         * 칩 후보 kinds가 정답이고 이 문장은 그 뜻을 풀어 준다.
         */
        const val SIDE_RULE = "착한 짓(reason·keep) 카드에는 좋은 신호 칩(따뜻한 말, 칭찬·응원·수긍 입버릇, 도와주기, 빠른 답장)만, " +
            "나쁜 짓(cut) 카드에는 놀림 신호 칩(물음표 살포, 짧은 답, 재촉, 새벽 출몰, 연타, 늦은 답장, 고마워 0번)만 쓴다. chips의 kinds에 없는 종류로 쓴 카드는 서버가 버린다."
    }
}
