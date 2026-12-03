package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 작가 입력의 기록 카드 사실 하나(stat_cards, 작가 프롬프트 19판). 근거 카드보다 앞에 숫자 카드·기록 카드로 이미 크게 찍히는 서버 값이다.
 * 작가는 근거 카드·마지막 한 줄·산타의 한마디에서 이 숫자를 되풀이하지 않고 다른 사실을 더한다.
 *
 * @property stat 카드 종류(NUMBERS, TIME, HABIT, DAYS, STYLE)
 * @property metricKey 카드가 말하는 지표 key. 입버릇이면 칩 key와 같은 `phrase_<key>`다.
 * @property bigValue 카드에 크게 찍히는 값(예: 525개, '레전드' 34번)
 * @property comparison 비교 문구(예: 남들의 2.9배). 없으면 싣지 않는다.
 * @property detail 덧붙는 사실 한 줄(예: 최장 4일 연속 단톡 출근). 없으면 싣지 않는다.
 * @property coveredKeys 이 카드가 큰 값이나 덧붙는 사실로 이미 보여 주는 지표 key. 칩에 기록 카드 표시를 붙일 때 쓰고 작가에게 보내지 않는다.
 */
data class StatCardHint(
    val stat: String,
    @JsonProperty("metric_key") val metricKey: String,
    @JsonProperty("big_value") val bigValue: String,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val comparison: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val detail: String? = null,
    @get:JsonIgnore val coveredKeys: Set<String> = setOf(metricKey),
) {
    /** 카드에 찍히는 글(큰 값, 비교, 덧붙는 사실). 숫자와 근거 낱말을 볼 때 쓴다. */
    fun texts(): List<String> = listOfNotNull(bigValue, comparison, detail)
}
