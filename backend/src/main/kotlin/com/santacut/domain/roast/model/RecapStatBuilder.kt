package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.MetricReadings
import com.santacut.domain.dossier.model.PhraseEntries
import com.santacut.domain.dossier.model.TemplateSeed
import com.santacut.domain.dossier.model.WordCounter

/**
 * 한 사람의 리캡 기록 카드(STAT)를 만든다. 조서 집계 [stats](입버릇은 지금 사전으로 다시 읽은 것)와 그 지표 읽기 [readings], 입버릇 사전 [phrases],
 * 문구 [copy](큰 값에 내세우지 않는 입버릇 목록 포함)만 쓰고 AI를 부르지 않는다. 조회할 때 만들어 옛 결과에도 같은 카드가 붙는다.
 * 같은 지표 key는 카드 한 장에만 나오도록 스타일 카드는 다른 카드가 쓴 지표(덧붙는 사실의 지표 포함)를 빼고 고른다. 혼잣말 후보는 변형마다 따로라 한 덱 안에서 겹치지 않는다.
 */
class RecapStatBuilder(
    private val stats: DossierStats,
    private val readings: MetricReadings,
    private val phrases: PhraseEntries,
    private val copy: RecapStatCopy,
) {
    /** 대화 종류 [groupChat]에 맞춰 만들고, 참가자 시드 [seed]로 문구를 고르며, 많아야 [limit]장을 남긴다([RecapStats.limitedTo]). */
    fun cards(groupChat: Boolean?, seed: Int, limit: Int): RecapStats =
        build(RecapStatContext(stats, readings, phrases, copy.habitUnheadlined.toSet(), groupChat), TemplateSeed(seed.toString())).limitedTo(limit)

    /**
     * 시간대·입버릇·날짜·스타일 카드에, 데이터가 받쳐 주면 다른 계열 지표의 스타일 카드 한 장을 더 만든다(16차: 덱을 꽉 채운다, 17차: 같은 계열 두 장 금지). 한 줄·혼잣말은 덱 숫자와 거꾸로인 방향 말
     * ([DirectionWord])을 고르지 않는다.
     */
    private fun build(context: RecapStatContext, root: TemplateSeed): RecapStats {
        val templates = copy.templates
        val accepts = DirectionWord.acceptor(DeckFacts.of(stats, readings))
        val time = RecapTimeRule.draftsOf(context, copy.timeRatios).firstRendered(templates, root, accepts)
        val habit = RecapHabitRule.draftsOf(context).firstRendered(templates, root, accepts)?.let(::withRanking)?.let(::withThanksCovered)
        val days = RecapDaysRule.draftsOf(context).firstRendered(templates, root, accepts)
        val used = RecapStats(listOfNotNull(time, habit, days)).metricKeys().toSet() + habit?.alsoShows.orEmpty().filter { key -> key == RecapDetailFacts.THANKS_KEY }
        val style = RecapStyleRule.draftsOf(context, templates, used).firstRendered(templates, root, accepts)
        val spare = style?.let { first ->
            RecapStyleRule.draftsOf(context, templates, used + first.coveredKeys() + RecapStyleRule.familyKeysOf(first.metricKey)).firstRendered(templates, root, accepts)
        }
        return RecapStats(listOfNotNull(time, habit, days, style, spare))
    }

    /**
     * 입버릇 카드에 TOP 5 순위 줄을 붙인 카드(16차, 오너 요구 'TOP 5 입버릇'). 많이 친 입버릇([MIN_RANKING_COUNT]번 이상, 내세우지 않는 말 제외)이
     * [MIN_RANKING]개 이상이고 카드가 입버릇 순위 변형(지표 key가 입버릇)일 때만 붙인다. 웃음·이모지 카드는 그대로다.
     */
    private fun withRanking(stat: RecapStat): RecapStat {
        if (!stat.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX)) return stat
        val unheadlined = copy.habitUnheadlined.toSet()
        val top = stats.words.phrasesFrequent.byShownCount().toList()
            .filter { tally -> tally.key !in unheadlined && tally.shownCount() >= MIN_RANKING_COUNT }
            .take(MAX_RANKING)
        if (top.size < MIN_RANKING) return stat
        return stat.copy(
            ranking = top.map { tally -> QUOTE + tally.shownPhrase() + QUOTE + SPACE + DossierFormat.times(tally.shownCount()) },
            rankingKeys = top.map { tally -> PhraseFactSpec.KEY_PREFIX + tally.key }.toSet(),
        )
    }

    /**
     * 입버릇 카드가 고맙다는 말('고마워', '감사')을 입버릇 횟수로 보여 주면 고맙다는 말풍선 수([RecapDetailFacts.THANKS_KEY])도 이 카드가 보여 준 사실로 친다(18차).
     * 18차 심사: 한 덱에 '고마워' 55번(입버릇 셈)과 '고맙다는 말풍선 70개'(말풍선 셈)가 함께 찍혀 같은 말이 두 숫자로 읽혔다. 보조 사실과 스타일 카드 덧붙는 사실이 그 셈을 다시 싣지 않는다.
     */
    private fun withThanksCovered(stat: RecapStat): RecapStat {
        val phrases = (stat.ranking + stat.bigValue).mapNotNull { text -> QUOTED.find(text)?.groupValues?.get(1) }
        if (phrases.none { phrase -> WordCounter.THANKS.containsMatchIn(phrase) }) return stat
        return stat.copy(alsoShows = stat.alsoShows + RecapDetailFacts.THANKS_KEY)
    }

    /** [text]에 이 사람 숫자와 거꾸로인 방향 말([DirectionWord])이 없는지. 조회 때 칭호를 덱 숫자와 견줄 때 쓴다(18차: 물음표 2%에 '물음표살포기'). */
    fun accepts(text: String): Boolean = DirectionWord.contradictionOf(text, DeckFacts.of(stats, readings)) == null

    /** 숫자·기록 카드의 보조 사실 후보([RecapDetailFacts]). */
    fun detailFacts(): List<RecapDetail> = RecapDetailFacts.of(stats, copy.habitUnheadlined.toSet())

    /** 기록 카드에 싣지 않은 덧붙는 사실([RecapExtraFacts]). */
    fun extraFacts(): List<RecapFact> = RecapExtraFacts.of(stats, copy.habitUnheadlined.toSet())

    companion object {
        /** 입버릇 순위 줄을 붙이는 데 필요한 입버릇 수. */
        const val MIN_RANKING = 3

        /** 입버릇 순위 줄에 싣는 최소 횟수. 몇 번 안 친 말은 입버릇이 아니다. */
        const val MIN_RANKING_COUNT = 3

        /** 입버릇 순위 줄 상한(TOP 5). */
        const val MAX_RANKING = 5
        private const val QUOTE = "'"
        private val QUOTED = Regex("'([^']+)'")
        private const val SPACE = " "

        /**
         * 조서 집계 [stats]를 지금 입버릇 사전으로 다시 읽고 기준 분포로 지표를 읽어 만든다. 리캡 조회([com.santacut.domain.roast.service.RecapStatService])와
         * 작가 입력(기록 카드 사실, [StatCardHints])이 같은 규칙으로 만들게 한 곳에 둔다.
         */
        fun of(stats: DossierStats, dossier: DossierCatalog, copy: RecapStatCopy): RecapStatBuilder {
            val refreshed = stats.refreshedBy(dossier.phrases)
            return RecapStatBuilder(refreshed, dossier.metrics.readings(refreshed), dossier.phrases, copy)
        }
    }
}
