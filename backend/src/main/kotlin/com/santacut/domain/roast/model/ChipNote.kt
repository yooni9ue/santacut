package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierFormat
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 근거 카드 칩 아래에 붙는 남들과의 비교 문구(chip_note)를 만드는 규칙. 숫자는 늘 서버가 기준 분포와 견줘 낸 값이다.
 * 예: "전국 상위 8%", "남들의 2.4배", "하위 5%", "단톡방 1위 입버릇", "말풍선 10개 중 1개꼴". 견줄 근거가 없으면 null이다.
 */
object ChipNote {
    private const val MIDDLE = 50.0
    private const val MAX_PERCENTILE = 100.0
    private const val MIN_SHOWN = 1.0

    /** 상위·하위 비율이 이 이하면 '전국'을 붙여 세게 말한다. */
    private const val NATIONAL_PERCENT = 10.0

    /** 중앙값의 이 배수 이상이면 '남들의 N배'로 말한다. */
    private const val MULTIPLE_MIN = 1.5

    /** 중앙값의 이 배수 이하이면 '남들의 N분의 1'로 말한다. */
    private const val FRACTION_MAX = 0.5

    /** 배수가 이 이상이면 소수점을 떼고 정수로 찍는다(남들의 12배). */
    private const val WHOLE_MULTIPLE = 10.0

    /** 입버릇이 보통의 이 배수 이상이면 '남들의 N배'로 말한다. */
    private const val PHRASE_MULTIPLE_MIN = 2.0

    /** 말풍선 몇 개 중 하나꼴인지가 이 이하일 때만 '말풍선 N개 중 1개꼴'로 말한다. 그보다 드물면 와닿지 않는다. */
    private const val MAX_EVERY = 50
    private const val MIN_EVERY = 2
    private const val PER_HUNDRED = 100.0

    private const val NATIONAL = "전국 "
    private const val TOP = "상위 "
    private const val BOTTOM = "하위 "
    private const val OTHERS = "남들의 "
    private const val TIMES = "배"
    private const val FRACTION = "분의 1"
    private const val TOP_PHRASE = "단톡방 1위 입버릇"
    private const val EVERY_PREFIX = "말풍선 "
    private const val EVERY_SUFFIX = "개 중 1개꼴"
    private const val NONE_SUFFIX = "개 중 0번"

    /**
     * 지표 칩의 비교 문구. 백분위 [percentile]이 50 이상이면 상위 비율(올림, 1% 이상), 아래면 하위 비율로 말한다.
     * 비율이 [NATIONAL_PERCENT]% 이하면 '전국 상위 N%'로 세게 말하고, 그렇지 않으면 중앙값 대비 배수 [multiple]가 넉넉히 클 때(작을 때) '남들의 N배'('남들의 N분의 1')로,
     * 그것도 아니면 '상위 N%'·'하위 N%'로 말한다. 배수를 낼 수 없는 지표(시각 등)는 [multiple]이 null이다.
     */
    fun ofPercentile(percentile: Double, multiple: Double?): String {
        val high = percentile >= MIDDLE
        val percent = ceil(if (high) MAX_PERCENTILE - percentile else percentile).coerceAtLeast(MIN_SHOWN)
        val side = if (high) TOP else BOTTOM
        if (percent <= NATIONAL_PERCENT) return NATIONAL + side + DossierFormat.percent(percent)
        return multipleText(high, multiple) ?: (side + DossierFormat.percent(percent))
    }

    /**
     * 입버릇 칩의 비교 문구. 본인이 가장 많이 친 입버릇이면([top]) '단톡방 1위 입버릇'이다. 아니면 본인 메시지 [messageCount]개에서 [count]번 친 빈도가
     * 보통 사람 100개당 [baselinePer100]번의 [PHRASE_MULTIPLE_MIN]배 이상일 때 '남들의 N배', 그것도 아니면 말풍선 몇 개 중 하나꼴인지로 말한다. 견줄 수 없으면 null이다.
     */
    fun ofPhrase(top: Boolean, count: Int, messageCount: Int, baselinePer100: Double): String? {
        if (top) return TOP_PHRASE
        if (count <= 0 || messageCount <= 0) return null
        val multiple = if (baselinePer100 > 0.0) count * PER_HUNDRED / messageCount / baselinePer100 else null
        if (multiple != null && multiple >= PHRASE_MULTIPLE_MIN) return OTHERS + multipleOf(multiple)
        val every = (messageCount.toDouble() / count).roundToInt()
        return (EVERY_PREFIX + every + EVERY_SUFFIX).takeIf { every in MIN_EVERY..MAX_EVERY }
    }

    /** 고마워 칩(한 번도 없음)의 비교 문구. 본인 글 메시지 [textCount]개 동안 한 번도 없었다는 말이다. 예: "말풍선 1,234개 중 0번" */
    fun ofThanks(textCount: Int): String =
        EVERY_PREFIX + DossierFormat.amount(textCount.toDouble(), NONE_SUFFIX)

    private fun multipleText(high: Boolean, multiple: Double?): String? = when {
        multiple == null || multiple <= 0.0 -> null
        high && multiple >= MULTIPLE_MIN -> OTHERS + multipleOf(multiple)
        !high && multiple <= FRACTION_MAX -> OTHERS + (1.0 / multiple).roundToInt() + FRACTION
        else -> null
    }

    private fun multipleOf(multiple: Double): String =
        if (multiple >= WHOLE_MULTIPLE) DossierFormat.amount(multiple, TIMES) else DossierFormat.decimal(multiple, TIMES)
}
