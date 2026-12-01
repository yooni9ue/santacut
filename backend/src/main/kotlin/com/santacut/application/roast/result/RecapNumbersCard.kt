package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 숫자 카드. 덱 맨 앞에서 판정보다 먼저 올해의 숫자를 두 박자로 보인다. 첫 박자 [teaser] 다음에 큰 숫자 [bigValue]가 터지고,
 * 보통 사람과의 비교 [comparison], 최장 연속 한 줄 [streakLine], 산타 혼잣말 [santaAside]가 따라온다. 값은 모두 서버 것이고 AI를 부르지 않는다.
 *
 * @property messageCount 올해 보낸 말풍선 수
 * @property bigValue 큰 숫자 표시(천 단위 쉼표, 예: 3,412개)
 * @property comparison 보통 사람과의 비교(예: 남들의 2.3배). 견줄 근거가 없으면 null이다.
 * @property longestStreakDays 최장 연속 일수. 이 값을 세기 전 집계면 null이다.
 * @property streakLine 최장 연속 한 줄(20자 이하). [longestStreakDays]가 없으면 null이다.
 * @property santaAside 말풍선 수 구간별 산타 혼잣말(22자 이하, 숫자 없음)
 */
data class RecapNumbersCard(
    override val index: Int,
    val teaser: String,
    val messageCount: Int,
    val bigValue: String,
    val comparison: String?,
    val longestStreakDays: Int?,
    val streakLine: String?,
    val santaAside: String,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.NUMBERS

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.NUMBERS, scoreText, top.rank, top.topPercent, top.cardLabel(), teaser = teaser, bigValue = bigValue, comparison = comparison,
        streakLine = streakLine, santaAside = santaAside,
    )

    companion object {
        /** 숫자 [numbers]와 대화 종류 [groupChat](둘이면 false), 덱 시드 [seed](혼잣말 고르기)로 만든다. */
        fun of(numbers: RecapNumbers, groupChat: Boolean?, seed: Int): RecapNumbersCard = RecapNumbersCard(
            0, numbers.teaser(groupChat), numbers.messageCount, numbers.bigValue(), numbers.comparison(), numbers.longestStreakDays,
            numbers.streakLine(groupChat), numbers.santaAside(seed),
        )
    }
}
