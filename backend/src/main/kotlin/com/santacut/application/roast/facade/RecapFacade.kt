package com.santacut.application.roast.facade

import com.santacut.application.global.Facade
import com.santacut.application.roast.command.MyRecapCommand
import com.santacut.application.roast.result.RecapResult
import com.santacut.domain.dossier.service.DossierService
import com.santacut.domain.ranking.service.RankingService
import com.santacut.domain.roast.model.RecapTiming
import com.santacut.domain.roast.service.RecapStatService
import com.santacut.domain.roast.service.RoastService
import org.springframework.transaction.annotation.Transactional

/**
 * 「팩폭 산타」 리캡 카드 덱 조회. 참가자의 최신 평가와 그 평가의 팩폭 문장, 순위, 꾸밈 값을 묶는다.
 * 재업로드 직후 순위 다시 계산 전에도 새 평가의 카드를 보여 주고, 그동안 순위는 비워 둔다.
 * 채점 직후 작가 문장을 기다리는 동안에는 숫자·기록 카드만 보여 주고, 작가 문장이 저장되면(또는 대기 시간이 지나면) 완성 덱을 보여 준다.
 */
@Facade
class RecapFacade(
    private val rankingService: RankingService,
    private val roastService: RoastService,
    private val dossierService: DossierService,
    private val recapStatService: RecapStatService,
) {
    /**
     * 최신 결과 찾기 → 그 결과의 덱 내용 찾기(칩 비교 문구는 조서 집계로 채운다) → 조서 숫자·기록 카드 재료 읽기 → 순위·꾸밈 값과 함께 카드 값 만들기(분석 범위와 점수·지표 기준도 함께). 서버가 잰 생성 시간(받은 때부터 채점·리캡 완성까지)도 싣는다. 결과가 없으면 RESULT_NOT_FOUND, 팩폭 문장이 없으면 RECAP_NOT_FOUND다.
     * 옛 작가 프롬프트로 쓴 결과도 통계 카드로 바꿔 보여 준다. 작가 문장을 기다리는 중이면 덱을 숫자·기록 카드만으로 줄인다. 장문 보고서만 기다리는 중이면 덱은 그대로 두고 다시 조회만 하게 한다. 저장한 장문 보고서가 있으면(판결 묶음이 끝났으면 끝난 절까지) 함께 싣고, 아직 쓰는 절 key도 싣는다.
     */
    @Transactional(readOnly = true)
    fun getMyRecap(command: MyRecapCommand): RecapResult {
        val result = rankingService.findLatestResult(command.participantId)
        val stats = dossierService.findStats(result.latest.id)
        val content = roastService.get(result.latest, stats)
        val snapshot = result.latestSnapshot()
        val progress = roastService.progressOf(result.latest.id)
        return RecapResult.of(
            result.latest, snapshot, rankingService.findProfile(result.latest, snapshot), content, roastService.numbersOf(stats),
            recapStatService.builderOf(stats), roastService.fallback(), roastService.punchFallbacks(), progress.pending, progress.report, progress.reportPending,
            progress.reportSectionsPending, stats, RecapTiming.of(result.latest, progress.settledAt, progress.reportSettledAt, progress.report != null),
        )
    }
}
