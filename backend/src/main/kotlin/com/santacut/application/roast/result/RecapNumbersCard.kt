package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 숫자 카드. 덱 맨 앞에서 올해의 숫자를 두 박자로 보인다. 첫 박자 [teaser] 다음에 큰 숫자 [bigValue]가 터지고,
 * 비교 [comparison](방 집계가 있으면 같은 방과), 최장 연속 한 줄 [streakLine], 산타 혼잣말 [santaAside]가 따라온다. 값은 모두 서버 것이고 AI를 부르지 않는다.
 *
 * @property messageCount 올해 보낸 말풍선 수
 * @property bigValue 큰 숫자 표시(천 단위 쉼표, 예: 3,412개)
 * @property comparison 비교 한 줄(방 집계가 있으면 "방 평균의 2.4배 · 이 방 5명 중 1위", "대화의 58%가 내 말", 없으면 "보통 사람의 2.3배"). 견줄 근거가 없으면 null이다.
 * @property roomMemberCount 방 사람 수(본인 포함). 방 집계가 없으면 null이다.
 * @property roomRank 말풍선 수로 본 방 안 본인 순위(1부터). 방 집계가 없으면 null이다.
 * @property roomSharePercent 방 전체 말풍선 가운데 본인 몫(%, 반올림해 1~99로 자름). 방 집계가 없으면 null이다.
 * @property publicComparison 공유 링크 스냅숏에 싣는 비교([RecapNumbers.publicComparison]). 1:1이면 상대 말에서 나온 지분 대신 보통 사람과 견준 값이다.
 * @property longestStreakDays 최장 연속 일수. 이 값을 세기 전 집계면 null이다.
 * @property streakLine 최장 연속 한 줄(20자 이하). [longestStreakDays]가 없으면 null이다.
 * @property santaAside 말풍선 수 구간별 산타 혼잣말(22자 이하). 말풍선 수·방 순위·지분·최장 연속 가운데 덱 값을 하나 이상 짚는다(16차).
 * @property details 보조 사실 줄(16차, 많아야 세 줄, 예: 이 방 5명 중 1위). 덱에서 한 사실은 두 장을 넘지 않는다.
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
    val roomMemberCount: Int? = null,
    val roomRank: Int? = null,
    val roomSharePercent: Int? = null,
    val publicComparison: String? = comparison,
    val details: List<String> = emptyList(),
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.NUMBERS

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.NUMBERS, scoreText, top.rank, top.topPercent, top.cardLabel(), teaser = teaser, bigValue = bigValue, comparison = publicComparison,
        streakLine = streakLine, santaAside = santaAside, details = details.ifEmpty { null },
    )

    companion object {
        /** 숫자 [numbers]와 대화 종류 [groupChat](둘이면 false), 덱 시드 [seed](혼잣말 고르기), 보조 사실 줄 [details]로 만든다. */
        fun of(numbers: RecapNumbers, groupChat: Boolean?, seed: Int, details: List<String> = emptyList()): RecapNumbersCard = RecapNumbersCard(
            0, numbers.teaser(groupChat), numbers.messageCount, numbers.bigValue(), numbers.comparison(), numbers.longestStreakDays,
            numbers.streakLine(groupChat), numbers.santaAside(seed), numbers.room?.memberCount, numbers.room?.selfRank, numbers.sharePercent(),
            numbers.publicComparison(), details,
        )
    }
}
