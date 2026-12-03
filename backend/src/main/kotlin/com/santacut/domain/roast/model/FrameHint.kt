package com.santacut.domain.roast.model

/**
 * 덱 하나에 정해 주는 요즘 밈 틀 힌트(작가 프롬프트 16판). 10차 실측에서 덱마다 같은 틀(← 이 부분 진짜 감동)에 몰려, 틀과 그 틀을 쓸 자리를 시드로 나눠 준다.
 * 17판부터 덱마다 지금 도는 틀([isCurrent]) 세 개를 서로 다른 자리에 하나씩 정해 준다([RoastAngles]).
 *
 * @property frame slang.json에 든 틀 표기(와졌어, 어차피 오늘 울려고 했음 등)
 * @property slot 틀을 쓸 필드 종류(final_line, evidence, santa_memo)
 * @property tier 유행 단계(trend-memes 조사의 A: 지금 뜨거움, B: 아직 돎, C: 한물감). C 틀은 정해 주지 않는다.
 */
data class FrameHint(val frame: String, val slot: String, val tier: String = CURRENT_TIERS.first()) {
    /** 덱에 정해 줄 만큼 지금 도는 틀(Tier A·B)인지. */
    fun isCurrent(): Boolean = tier in CURRENT_TIERS

    companion object {
        private val CURRENT_TIERS = listOf("A", "B")
    }
}
