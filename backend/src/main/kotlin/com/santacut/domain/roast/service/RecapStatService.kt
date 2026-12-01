package com.santacut.domain.roast.service

import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatCopy
import com.santacut.domain.roast.model.RoastCatalog
import org.springframework.stereotype.Service

/**
 * 리캡 기록 카드(STAT)의 재료. 조서 집계를 지금 입버릇 사전으로 다시 읽고 기준 분포(metrics.json)로 지표를 읽어 [RecapStatBuilder]를 만든다. AI를 부르지 않는다.
 * 나쁜 쪽 입버릇(roast/facts.json의 phrase.negative)은 기록 카드 큰 값에 내세우지 않는다.
 */
@Service
class RecapStatService(
    private val dossierCatalog: DossierCatalog,
    private val roastCatalog: RoastCatalog,
    private val copy: RecapStatCopy,
) {
    /** 조서 집계 [stats]의 기록 카드 재료. 집계가 없으면(조서 없음) null이라 기록 카드를 싣지 않는다. */
    fun builderOf(stats: DossierStats?): RecapStatBuilder? = stats?.refreshedBy(dossierCatalog.phrases)?.let { refreshed ->
        RecapStatBuilder(refreshed, dossierCatalog.metrics.readings(refreshed), dossierCatalog.phrases, roastCatalog.phrase.negative.toSet(), copy)
    }
}
