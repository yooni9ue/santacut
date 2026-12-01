package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.MetricReadings
import com.santacut.domain.dossier.model.PhraseEntries
import com.santacut.domain.dossier.model.TemplateSeed

/**
 * 한 사람의 리캡 기록 카드(STAT)를 만든다. 조서 집계 [stats](입버릇은 지금 사전으로 다시 읽은 것)와 그 지표 읽기 [readings], 입버릇 사전 [phrases],
 * 큰 값에 내세우지 않는 입버릇 key [unheadlined], 문구 [copy]만 쓰고 AI를 부르지 않는다. 조회할 때 만들어 옛 결과에도 같은 카드가 붙는다.
 * 같은 지표 key는 카드 한 장에만 나오도록 스타일 카드는 다른 카드가 쓴 지표(덧붙는 사실의 지표 포함)를 빼고 고른다. 혼잣말 후보는 변형마다 따로라 한 덱 안에서 겹치지 않는다.
 */
class RecapStatBuilder(
    private val stats: DossierStats,
    private val readings: MetricReadings,
    private val phrases: PhraseEntries,
    private val unheadlined: Set<String>,
    private val copy: RecapStatCopy,
) {
    /**
     * 대화 종류 [groupChat]에 맞춰 만들고, 참가자 시드 [seed]로 문구를 고르며, 많아야 [limit]장을 남긴다([RecapStats.limitedTo]).
     * 기록 카드는 덱의 덤이라, 옛 집계의 빈 값 등으로 만들다 실패하면 리캡 전체를 막지 않고 기록 카드 없이 둔다.
     */
    fun cards(groupChat: Boolean?, seed: Int, limit: Int): RecapStats = try {
        build(RecapStatContext(stats, readings, phrases, unheadlined, groupChat), TemplateSeed(seed.toString())).limitedTo(limit)
    } catch (exception: RuntimeException) {
        RecapStats.EMPTY
    }

    private fun build(context: RecapStatContext, root: TemplateSeed): RecapStats {
        val templates = copy.templates
        val time = RecapTimeRule.draftsOf(context, copy.timeRatios).firstRendered(templates, root)
        val habit = RecapHabitRule.draftsOf(context).firstRendered(templates, root)
        val days = RecapDaysRule.draftsOf(context).firstRendered(templates, root)
        val used = RecapStats(listOfNotNull(time, habit, days)).metricKeys().toSet()
        val style = RecapStyleRule.draftsOf(context, templates, used).firstRendered(templates, root)
        return RecapStats(listOfNotNull(time, habit, days, style))
    }
}
