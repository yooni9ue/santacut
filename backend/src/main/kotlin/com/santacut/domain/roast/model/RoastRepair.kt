package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 첫 호출 뒤에도 빈 필드만 맡기는 좁은 고쳐 쓰기 요청(작가 프롬프트 15판의 repair 입력). 대화 전문을 다시 보내지 않고 빈 필드마다 그 필드의 문맥
 * ([RepairField]: 쓸 수 있는 칩 key, 떨어진 사유)과 판정·구간, 받아 둔 문장만 싣는다. 칩([chips])과 맞는 줄([lines])은 필드마다 되풀이하지 않고 맨 위에 한 번만 싣는다. 작가는 같은 응답 스키마로 맡은 필드에만 후보 세 개를 쓰고 나머지는 빈 배열로 둔다.
 * 9차 실측에서 스키마 전체를 다시 쓰게 하자 다시 쓸 때마다 다른 규칙을 새로 어겨, 빈 필드만 좁게 맡긴다.
 *
 * @property task 늘 "repair"다. 프롬프트가 이 값으로 고쳐 쓰기 입력을 알아본다.
 * @property chips 빈 필드들이 쓸 수 있는 칩(겹침 없음). 필드는 [RepairField.chipKeys]로 가리킨다.
 * @property lines 칩에 붙여도 되는 본인 줄 본문(겹침 없음, 이름을 가린 말풍선 표시)
 * @property scenes 결론·판정 한 줄이 짚을 이 사람 대화 장면(받아 둔 근거 카드와 대표 칩의 말풍선 표시)
 * @property habits 버릇 낱말(칩 이름, 버릇 낱말). 판정 한 줄·칭호가 이 사람 버릇을 부를 때 쓴다.
 * @property slang 써도 되는 유행어 표기. 목록 밖 유행어를 지어내지 않게 첫 호출과 같은 표기를 싣되, 뜻풀이는 첫 호출에 있어 표기만 싣는다.
 * @property contexts 칩에 붙일 줄([lines])의 앞뒤 메시지(본인·상대, 가린 뒤). 첫 호출과 같은 꼴이다. 없으면 싣지 않는다.
 * @property verdictWords 마지막 한 줄이 판결에 묶을 판정 말
 * @property angles 필드마다 정해 준 후보 각도와 밈 틀([RoastAngles], 17판). 비면 싣지 않는다.
 */
data class RoastRepair(
    val task: String,
    val verdict: String,
    @JsonProperty("grade_code") val gradeCode: String,
    val temperature: String,
    @JsonProperty("banned_marks") val bannedMarks: List<String>,
    val quotable: RoastQuotes,
    val fields: List<RepairField>,
    val chips: List<RepairChip>,
    val lines: List<RepairLine>,
    val kept: RoastKept,
    val scenes: List<String>,
    val habits: List<String>,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("chat_type") val chatType: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("signature_chip_key") val signatureChipKey: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("hero_quote_chip_key") val heroQuoteChipKey: String? = null,
    val slang: List<String> = emptyList(),
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val contexts: Map<String, List<String>> = emptyMap(),
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("verdict_words") val verdictWords: VerdictWords? = null,
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val angles: RoastAngles = RoastAngles(emptyList()),
)
