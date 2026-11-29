package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 구간(선물 판정 등급) 하나의 고정 대체 문장(roast/fallback.json의 bands). 작가 문장이 검증을 끝내 통과하지 못하면 쓴다.
 * 유행어가 든 문장과 유행어 없는 문장([plainVerdictLine], [plainFinalLine])을 함께 두고, 덱 전체 유행어 상한을 넘을 때 유행어 없는 쪽을 쓴다.
 *
 * @property verdictLine 판정 카드 한 줄(24자 이하)
 * @property title 결론 칭호(8자 이하)
 * @property finalLine 결론 마지막 한 줄(22자 이하)
 * @property plainVerdictTemplate 유행어 없는 판정 한 줄 틀. [HABIT] 자리에 대표 버릇 이름을 넣어 구간만 되읽는 판정 한 줄을 막는다. 없으면 빈 문자열이다.
 */
data class RoastBandCopy(
    @JsonProperty("verdict_line") val verdictLine: String,
    @JsonProperty("plain_verdict_line") val plainVerdictLine: String,
    val title: String,
    @JsonProperty("final_line") val finalLine: String,
    @JsonProperty("plain_final_line") val plainFinalLine: String,
    @JsonProperty("plain_verdict_template") val plainVerdictTemplate: String = "",
) {
    fun verdictLine(plain: Boolean): String = if (plain) plainVerdictLine else verdictLine

    /**
     * 유행어 없는 판정 한 줄. 버릇 이름 [habit]을 틀에 넣어 판정 한 줄 상한 안이면 그 문장, 아니면(버릇을 모르거나 틀이 없거나 너무 길면) 구간 고정 문장이다.
     */
    fun plainVerdictLine(habit: String?): String {
        if (habit == null || HABIT !in plainVerdictTemplate) return plainVerdictLine
        val filled = plainVerdictTemplate.replace(HABIT, habit)
        return if (RoastTextKind.VERDICT_LINE.lengthProblemOf(filled) == null) filled else plainVerdictLine
    }

    fun finalLine(plain: Boolean): String = if (plain) plainFinalLine else finalLine

    /** 모든 문장. 배포 전에 검증 규칙을 통과하는지 테스트가 확인한다. */
    fun all(): List<String> = listOf(verdictLine, plainVerdictLine, title, finalLine, plainFinalLine)

    companion object {
        /** 유행어 없는 판정 한 줄 틀의 버릇 이름 자리. */
        const val HABIT = "{habit}"
    }
}
