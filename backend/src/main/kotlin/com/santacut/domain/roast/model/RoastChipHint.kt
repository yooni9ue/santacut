package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 작가 입력의 칩 후보 하나. 작가는 근거 카드마다 [chipKey] 하나를 고른다. [value]는 참고용이고 문장에 옮기면 숫자 검사에서 떨어진다.
 * 칩 글자는 서버가 [label]과 [value]로 만든다.
 *
 * @property quote 이 칩 카드에 붙여도 되는 말풍선 조건([QuoteRule.hintWith]). 조건에 맞지 않는 말풍선은 서버가 떨어뜨린다.
 * @property kinds 이 칩을 쓸 수 있는 근거 종류 key(칩 방향 [ChipDirection.kindKeys]). null이면 모든 종류에 쓸 수 있다.
 * 좋은 쪽은 `["reason","keep"]`, 나쁜 쪽(고마워 칩 포함)은 `["cut"]`, 중립은 빈 목록이라 근거 카드에 쓰지 않고 결론 대표 칩으로만 쓴다.
 * @property lines 이 칩 카드에 붙여도 되는 본인 줄 번호(칩 말풍선 조건에 맞는 줄, [RoastBrief.fittingLines]). 작가는 이 가운데서만 line_id를 고른다.
 * 말풍선 없이 쓰는 칩이면 싣지 않는다. 9차 실측에서 칩과 맞지 않는 말풍선을 붙여 떨어진 카드가 많아 맞는 줄을 미리 좁혀 준다.
 * @property lowCount 횟수가 적은 칩([RoastChip.isLowCount])이면 true다. 이런 칩에는 연발·남발·인플레 같은 잦음 말을 쓰지 않는다. 아니면 싣지 않는다.
 * @property onStatCard 이 칩의 지표가 기록 카드(stat_cards)에 이미 크게 찍히면 true다(19판). 작가는 근거 카드에 다른 칩을 먼저 쓴다. 아니면 싣지 않는다.
 */
data class RoastChipHint(
    @JsonProperty("chip_key") val chipKey: String,
    val label: String,
    val value: String,
    val quote: String,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val kinds: List<String>? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val lines: List<Int>? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("low_count") val lowCount: Boolean? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("on_stat_card") val onStatCard: Boolean? = null,
)
