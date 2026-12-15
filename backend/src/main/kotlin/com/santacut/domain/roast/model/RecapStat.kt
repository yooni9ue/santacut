package com.santacut.domain.roast.model

/**
 * 리캡 기록 카드(STAT) 한 장의 서버 값. 조서 집계에서 바로 만들고 AI를 부르지 않는다. 문구는 recap/stats.json 후보를 참가자 시드로 고른 것이다.
 * 첫 박자 [teaser] 다음에 큰 값 [bigValue]가 터지고, 한 줄 [caption], 비교 [comparison], 덧붙는 사실 [secondaryLine], 산타 혼잣말 [santaAside]가 따라온다.
 * 한 줄은 덱 값을 품은 후보가 없으면 null이다(18차: 값 없는 고정 한 줄이 여러 덱에 똑같이 찍혔다).
 *
 * @property kind 기록 종류(TIME, HABIT, DAYS, STYLE)
 * @property metricKey 카드가 말하는 지표 key(metrics.json key, 입버릇이면 `phrase_<key>`). 분석과 중복 막기에 쓴다.
 * @property comparison 같은 방 사람들(분모를 밝혀서)이나 내 평소와의 비교. 정직하게 말할 거리가 없으면 null이다(손으로 정한 기준 분포와는 견주지 않는다).
 * @property secondaryLine 숫자가 든 사실 한 줄. 없으면 null이다.
 * @property santaAside 산타 혼잣말. 16차부터 이 덱의 값(시각, 입버릇, 횟수, 달 등)을 슬롯으로 하나 이상 짚어 숫자가 들 수 있다(틀에는 숫자를 직접 쓰지 않는다).
 * @property chart 막대 그래프. 없는 종류면 null이다.
 * @property label 요약 칸 이름(예: 출몰, 입버릇). 결론 카드 요약(highlights)에서 [bigValue]와 짝을 이룬다.
 * @property trait 캐릭터 카드 특징 한 줄(12자 이하, 예: 밤 11시 출몰, '빨리' 141번)
 * @property value 요약 칸 값(10자 이하, 숫자가 든 값). 보통 [bigValue]와 같다.
 * @property secondaryMetricKey 덧붙는 사실이 말하는 다른 지표 key(시간대 카드의 새벽 비율 등). 없으면 null이다. 분석과 중복 막기에 쓴다.
 * @property alsoShows 덧붙는 사실 줄에 함께 적힐 수 있는 다른 사실 key([RecapStatDraft.alsoShows]).
 * @property ranking 입버릇 카드의 TOP 5 순위 줄(16차, 예: '빨리' 41번). 입버릇이 [RecapStatBuilder.MIN_RANKING]개 이상일 때만 있고 다른 카드는 비었다.
 * @property rankingKeys [ranking]에 든 입버릇 사실 key. 요약 칸·보조 사실이 같은 입버릇을 되풀이하지 않게 한다.
 */
data class RecapStat(
    val kind: RecapStatKind,
    val metricKey: String,
    val teaser: String,
    val bigValue: String,
    val caption: String?,
    val comparison: String?,
    val secondaryLine: String?,
    val santaAside: String,
    val chart: RecapStatChart?,
    val label: String,
    val trait: String,
    val value: String,
    val secondaryMetricKey: String? = null,
    val alsoShows: Set<String> = emptySet(),
    val ranking: List<String> = emptyList(),
    val rankingKeys: Set<String> = emptySet(),
) {
    /** 큰 값을 드러내는 연출 힌트. 종류마다 정해져 있다. */
    fun reveal(): RecapReveal = kind.reveal

    /**
     * 덱에 실을 수 있는 카드인지. 기록 카드는 큰 값 하나와 그 값을 설명하는 한 줄(한 줄, 비교, 덧붙는 사실, 산타 혼잣말 가운데 하나)이 있어야 한다.
     * 큰 값이 비었거나 설명할 줄이 하나도 없으면(깨진 집계) 싣지 않는다.
     */
    fun isShowable(): Boolean = bigValue.isNotBlank() && listOfNotNull(caption, comparison, secondaryLine, santaAside).any(String::isNotBlank)

    /** 캐릭터 특징과 요약 칸에 쓰는 사실. */
    fun fact(): RecapFact = RecapFact(metricKey, label, value, trait)

    /** 이 카드가 큰 값이나 덧붙는 사실로 이미 보여 주는 지표 key([secondaryMetricKey] 포함). 날짜 카드는 출석 일수와 단골 요일도 덧붙는 사실로 말한다. */
    fun coveredKeys(): Set<String> = setOfNotNull(metricKey, secondaryMetricKey) + kind.alsoCovers + alsoShows + rankingKeys

    companion object {
        const val MAX_TEASER_LENGTH = 20
        const val MAX_BIG_VALUE_LENGTH = 10
        const val MAX_CAPTION_LENGTH = 22
        /** 비교 글자 수 상한. 분모를 밝힌 "나를 뺀 12명 평균의 10배 이상"(19자)이 들어가게 2026-12-10에 14자에서 늘렸다. */
        const val MAX_COMPARISON_LENGTH = 20
        const val MAX_SECONDARY_LENGTH = 24
        const val MAX_ASIDE_LENGTH = 22
        const val MAX_TRAIT_LENGTH = 12
        const val MAX_LABEL_LENGTH = 6
    }
}
