package com.santacut.application.roast.result

import com.santacut.domain.roast.model.PhraseFactSpec
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStat
import com.santacut.domain.roast.model.RecapStatKind
import com.santacut.domain.roast.model.RecapStats
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 숫자 카드(덱 도입부). 덱 맨 앞에서 올해의 숫자를 두 박자로 보인다. 첫 박자 [teaser] 다음에 큰 숫자 [bigValue]가 터지고,
 * 비교 [comparison](방 집계가 있으면 같은 방과), 최장 연속 한 줄 [streakLine], 산타 혼잣말 [santaAside]가 따라온다. 값은 모두 서버 것이고 AI를 부르지 않는다.
 * 2026-12-15 오너 요구("가장 불탔던 하루, 말풍선 평균 길이 빼고 그 앞 세 장을 하나로")로 입버릇 기록의 TOP 5 [ranking]과 시간대 기록의 한 줄 [peakLine]·막대 [chart]를 이 카드에 함께 싣는다.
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
 * @property details 보조 사실 줄(16차, 예: 이 방 5명 중 1위). 도입부를 한 장으로 합친 뒤로 많아야 [MAX_DETAILS]줄이고, 덱에서 한 사실은 두 장을 넘지 않는다.
 * @property ranking 입버릇 기록의 TOP 5 순위 줄(예: 'ㄱㄱ' 24번). 입버릇이 세 개가 안 되면 큰 값 한 줄이고, 입버릇 기록이 없으면 비었다.
 * @property peakValue 시간대 기록의 큰 값(예: 새벽 2시). 시간대 기록이 없으면 null이다.
 * @property peakLine 시간대 한 줄(큰 값과 설명, 예: 새벽 2시 · 남들 잘 때 제일 말 많았음). 시간대 기록이 없으면 null이다.
 * @property chart 시간대 막대 그래프(bar24). 시간대 기록이 없으면 null이다.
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
    val ranking: List<String> = emptyList(),
    val peakValue: String? = null,
    val peakLine: String? = null,
    val chart: RecapStatChartResult? = null,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.NUMBERS

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.NUMBERS, scoreText, top.rank, top.topPercent, top.cardLabel(), teaser = teaser, bigValue = bigValue, comparison = publicComparison,
        streakLine = streakLine, santaAside = santaAside, details = details.ifEmpty { null }, ranking = ranking.ifEmpty { null }, peakLine = peakLine,
    )

    companion object {
        /** 도입부 카드에 싣는 보조 사실 줄 수 상한. 입버릇 순위와 시간대까지 한 장에 담으므로 작은 화면에서 넘치지 않게 줄인다. */
        const val MAX_DETAILS = 2

        /**
         * 숫자 [numbers]와 대화 종류 [groupChat](둘이면 false), 덱 시드 [seed](혼잣말 고르기), 보조 사실 줄 [details](앞 [MAX_DETAILS]줄만 싣는다),
         * 도입부에 합칠 기록 [intro](입버릇·시간대)로 만든다. 기록이 없으면 순위·시간대 칸이 빈 옛 숫자 카드다.
         */
        fun of(
            numbers: RecapNumbers,
            groupChat: Boolean?,
            seed: Int,
            details: List<String> = emptyList(),
            intro: RecapStats = RecapStats.EMPTY,
        ): RecapNumbersCard {
            val habit = intro.toList().firstOrNull { stat -> stat.kind == RecapStatKind.HABIT }
            val time = intro.toList().firstOrNull { stat -> stat.kind == RecapStatKind.TIME }
            return RecapNumbersCard(
                0, numbers.teaser(groupChat), numbers.messageCount, numbers.bigValue(), numbers.comparison(), numbers.longestStreakDays,
                numbers.streakLine(groupChat), numbers.santaAside(seed), numbers.room?.memberCount, numbers.room?.selfRank, numbers.sharePercent(),
                numbers.publicComparison(), details.take(MAX_DETAILS), habit?.let(::rankingOf).orEmpty(), time?.bigValue, time?.let(::peakLineOf),
                time?.chart?.let(RecapStatChartResult::from),
            )
        }

        /**
         * 입버릇 기록의 순위 줄. 입버릇이 세 개가 안 돼 순위가 비면 큰 값('뭐임' 38번) 한 줄을 싣는다. 입버릇이 아닌 기록(ㅋ 밀도 등)이면 비운다.
         * 옛 입버릇 기록 카드의 큰 값이 덱에서 빠지지 않게 하려는 것이다(서버 한 줄이 이 입버릇을 엮는다, [RecapPlainLines]).
         */
        private fun rankingOf(habit: RecapStat): List<String> =
            habit.ranking.ifEmpty { listOfNotNull(habit.bigValue.takeIf { habit.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX) }) }

        /** 시간대 기록의 큰 값과 설명을 잇는 한 줄. 설명이 없으면 큰 값만 쓴다. */
        private fun peakLineOf(time: RecapStat): String = listOfNotNull(time.bigValue, time.caption?.takeIf(String::isNotBlank)).joinToString(PEAK_SEPARATOR)

        private const val PEAK_SEPARATOR = " · "
    }
}
