package com.santacut.domain.roast.service

import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatCopy
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * 리캡 기록 카드(STAT)의 재료. 조서 집계를 지금 입버릇 사전으로 다시 읽고 기준 분포(metrics.json)로 지표를 읽어 [RecapStatBuilder]를 만든다. AI를 부르지 않는다.
 * 기록 카드는 덱의 덤이라, 옛 집계의 빈 값 등으로 만들다 실패하면 리캡 전체를 막지 않고 기록 카드 없이 둔다. 로그에는 예외 종류만 남기고 집계 값은 남기지 않는다.
 */
@Service
class RecapStatService(
    private val dossierCatalog: DossierCatalog,
    private val copy: RecapStatCopy,
) {
    private val logger = LoggerFactory.getLogger(RecapStatService::class.java)

    /**
     * 조서 집계 [stats]의 기록 카드 재료. 집계가 없으면(조서 없음) null이라 기록 카드를 싣지 않는다.
     * 돌려주기 전에 한 번 만들어 보고([RecapStatBuilder.cards]) 실패하면 null이다. 실패는 집계 값에서 나오고 대화 종류·시드와는 상관없다.
     */
    fun builderOf(stats: DossierStats?): RecapStatBuilder? {
        val refreshed = stats?.refreshedBy(dossierCatalog.phrases) ?: return null
        val builder = RecapStatBuilder(refreshed, dossierCatalog.metrics.readings(refreshed), dossierCatalog.phrases, copy)
        return try {
            builder.also { found -> found.cards(null, PROBE_SEED, PROBE_LIMIT) }
        } catch (exception: RuntimeException) {
            logger.warn("리캡 기록 카드를 만들지 못해 기록 카드 없이 둔다: {}", exception.javaClass.simpleName)
            null
        }
    }

    companion object {
        private const val PROBE_SEED = 0
        private const val PROBE_LIMIT = Int.MAX_VALUE
    }
}
