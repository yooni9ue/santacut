package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 극값 후보 지표 하나와 그 시드 기준 분포(metrics.json). 백분위는 p10·p50·p90 사이를 선형으로 잇고 0~100으로 자른다.
 *
 * @property unit 값을 글로 바꾸는 단위. per100(100개당 N개), ratio(0~1을 N%), ratio_tenth(0~1을 N.N%), count(N개), chars(N자), minutes(N분대), hour(밤 N시대),
 * days(N일), times(N배) 중 하나다.
 * @property minMessages 이 지표가 극값 후보가 되려면 필요한 본인 메시지 수
 * @property mockable 거짓이면 놀림 문구 대신 중립 문구를 쓴다(ㅠ 밀도 등)
 * @property lowRemarkable 거짓이면 중앙값 아래 값을 모두 백분위 50(보통)으로 본다. 0에 붙은 비율(심야·느낌표처럼 대부분이 거의 안 하는 버릇)은
 * 아래쪽 꼬리가 짧아 보통 사람이 '훨씬 적음'으로 튀는데, 적게 하는 것은 놀릴 거리가 아니어서다. 0은 [MetricReading.isZero]가 따로 뺀다.
 * @property note 기준값의 근거 메모. 엔진은 읽지 않는다.
 */
data class MetricSpec(
    val key: String,
    val label: String,
    val unit: String,
    val p10: Double,
    val p50: Double,
    val p90: Double,
    @JsonProperty("min_messages") val minMessages: Int,
    val mockable: Boolean,
    @JsonProperty("low_remarkable") val lowRemarkable: Boolean = true,
    val note: String? = null,
) {
    fun violations(): List<String> = listOfNotNull(
        "metrics.$key: 엔진이 계산하지 않는 지표다".takeIf { DossierMetric.ofKey(key) == null },
        "metrics.$key: p10 < p50 < p90이어야 한다".takeUnless { p10 < p50 && p50 < p90 },
        "metrics.$key: label이 비었다".takeIf { label.isBlank() },
        "metrics.$key: min_messages는 0 이상이다".takeIf { minMessages < 0 },
        "metrics.$key: 모르는 unit $unit".takeUnless { unit in UNITS },
    )

    /** [value]를 [unit]에 맞춰 단위까지 붙인 글. */
    fun format(value: Double): String = when (unit) {
        PER_HUNDRED -> PER_HUNDRED_PREFIX + DossierFormat.decimal(value, PIECES)
        RATIO -> DossierFormat.percent(value * PERCENT)
        RATIO_TENTH -> DossierFormat.percentTenth(value * PERCENT)
        CHARACTERS -> DossierFormat.decimal(value, CHARACTERS_UNIT)
        MINUTES -> DossierFormat.minutes(value.toInt())
        HOUR -> DossierFormat.hour(value.toInt())
        DAYS -> DossierFormat.amount(value, DAYS_UNIT)
        TIMES -> DossierFormat.decimal(value, TIMES_UNIT)
        else -> DossierFormat.decimal(value, PIECES)
    }

    /**
     * 카드 칩에 찍는 [value]. 100개당 값은 '따뜻한 말 100개당 26.6개'처럼 읽기 어려워, [EVERY_LIMIT] 아래면 'N번에 1번'(100 ÷ 값을 반올림, 2 이상),
     * 그 이상이면 '한 번에 N개'(값 ÷ 100, 소수 첫째 자리: 0.7개, 2개)로 바꾼다. 67~99를 '1번에 1번'으로 뭉개지 않으려는 것이다. 다른 단위는 [format]과 같다.
     */
    fun chipFormat(value: Double): String {
        if (unit != PER_HUNDRED || value <= 0.0) return format(value)
        if (value >= EVERY_LIMIT) return ONCE_PREFIX + DossierFormat.decimal(value / PER_HUNDRED_BASE, PIECES)
        return DossierFormat.amount(PER_HUNDRED_BASE / value, EVERY_SUFFIX)
    }

    /** [value]의 백분위(0~100). p10 아래와 p90 위는 가까운 구간의 기울기로 늘린 뒤 자른다. [lowRemarkable]이 거짓이면 중앙값 아래는 50이다. */
    fun percentileOf(value: Double): Double {
        if (!lowRemarkable && value < p50) return MIDDLE
        val raw = if (value <= p50) {
            LOW_ANCHOR + (value - p10) * SPAN / (p50 - p10)
        } else {
            MIDDLE + (value - p50) * SPAN / (p90 - p50)
        }
        return raw.coerceIn(0.0, MAX_PERCENTILE)
    }

    /**
     * [value]가 중앙값([p50])의 몇 배인지. 양을 세는 단위(100개당, 비율, 개수, 글자, 분, 일)일 때만 뜻이 있어, 시각(hour)·배수(times) 단위이거나
     * 중앙값이 0 이하면 null이다. 칩 아래 비교 문구('남들의 2.4배')에 쓴다.
     */
    fun multipleOf(value: Double): Double? = (value / p50).takeIf { unit in PROPORTIONAL_UNITS && p50 > 0.0 }

    /** [stats]에서 이 지표를 읽는다. 엔진이 모르는 지표이거나 메시지가 모자라거나 값이 없으면 null이다. */
    fun readingOf(stats: DossierStats): MetricReading? {
        val metric = DossierMetric.ofKey(key) ?: return null
        if (stats.messageCount() < minMessages) return null
        val value = metric.valueIn(stats) ?: return null
        return MetricReading(metric, this, value, percentileOf(value), metric.countIn(stats))
    }

    companion object {
        private const val LOW_ANCHOR = 10.0
        private const val MIDDLE = 50.0
        private const val SPAN = 40.0
        private const val MAX_PERCENTILE = 100.0
        private const val PERCENT = 100.0
        private const val PER_HUNDRED = "per100"
        private const val RATIO = "ratio"

        /** 0~1을 소수 첫째 자리 %로 쓰는 비율(물음표 비율, 이슈 #226). */
        private const val RATIO_TENTH = "ratio_tenth"
        private const val COUNT = "count"
        private const val CHARACTERS = "chars"
        private const val MINUTES = "minutes"
        private const val HOUR = "hour"
        private const val DAYS = "days"
        private const val TIMES = "times"
        private val UNITS = setOf(PER_HUNDRED, RATIO, RATIO_TENTH, COUNT, CHARACTERS, MINUTES, HOUR, DAYS, TIMES)

        /** 중앙값 대비 배수를 말할 수 있는 단위. 시각(hour)과 이미 배수인 times는 뺀다. */
        private val PROPORTIONAL_UNITS = setOf(PER_HUNDRED, RATIO, RATIO_TENTH, COUNT, CHARACTERS, MINUTES, DAYS)
        private const val PER_HUNDRED_PREFIX = "100개당 "
        private const val PER_HUNDRED_BASE = 100.0

        /** 100개당 값이 이 아래면 'N번에 1번'으로 찍는다. 이상이면 N이 2보다 작아져 '한 번에 0.N개'로 찍는다. */
        private const val EVERY_LIMIT = 50.0
        private const val ONCE_PREFIX = "한 번에 "
        private const val EVERY_SUFFIX = "번에 1번"
        private const val PIECES = "개"
        private const val CHARACTERS_UNIT = "자"
        private const val DAYS_UNIT = "일"
        private const val TIMES_UNIT = "배"
    }
}
