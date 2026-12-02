package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.MetricReadings
import com.santacut.domain.dossier.model.PhraseEntries
import com.santacut.domain.dossier.model.TemplateSeed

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

    private fun build(context: RecapStatContext, root: TemplateSeed): RecapStats {
        val templates = copy.templates
        val time = RecapTimeRule.draftsOf(context, copy.timeRatios).firstRendered(templates, root)
        val habit = RecapHabitRule.draftsOf(context).firstRendered(templates, root)
        val days = RecapDaysRule.draftsOf(context).firstRendered(templates, root)
        val used = RecapStats(listOfNotNull(time, habit, days)).metricKeys().toSet()
        val style = RecapStyleRule.draftsOf(context, templates, used).firstRendered(templates, root)
        return RecapStats(listOfNotNull(time, habit, days, style))
    }

    /** 기록 카드에 싣지 않은 덧붙는 사실([RecapExtraFacts]). */
    fun extraFacts(): List<RecapFact> = RecapExtraFacts.of(stats, copy.habitUnheadlined.toSet())

    companion object {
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
