package com.santacut.application.roast.result

import com.santacut.application.ranking.result.ScoreFormulaResult
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.ranking.model.ResultSnapshot
import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.RecapDefinitions
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapTiming
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastFallback
import com.santacut.domain.roast.model.RoastReport
import com.santacut.domain.share.model.RecapDeck
import java.math.BigDecimal

/**
 * 리캡 카드 덱에 실을 값. 최신 평가와 그 평가의 순위 스냅숏, 꾸밈 값, 덱에 맞춘 팩폭 내용으로 만든다.
 *
 * @property skin 카드 스킨(GIFT, COAL)
 * @property score 총점(점, 소수 둘째 자리)
 * @property scoreText 총점 표시("73.73")
 * @property shareText 서버가 고정한 공유 문구. 등급마다 다르고 총점 표시가 들어간다. 둘이 나눈 대화면 단톡방 대신 갠톡이라 쓴다.
 * @property top 모든 카드 상단 바 값(순위, 상위 비율)
 * @property cards 카드 덱(순서 고정, index는 0부터). 작가 문장을 기다리는 동안([recapPending])은 심판 덱이면 판정 카드 한 장, 덱 2판이면 숫자·기록 카드만이다([RecapCards.pendingPart]).
 * @property recapPending 작가 문장(카드)을 기다리는 중인지. 참이면 덱이 아직 앞부분뿐이라 다시 조회한다.
 * @property report 장문 보고서. 아직 쓰는 중이거나, 보고서 호출이 꺼졌거나 실패·탈락했거나, 이 기능 전 결과면 null이다(카드로 보여 준다).
 * @property reportPending 장문 보고서를 기다리는 중인지([com.santacut.domain.roast.model.Roast.RECAP_WAIT] 안에서만 참). 덱은 줄이지 않고 다시 조회만 하게 한다.
 * @property reportSectionsPending 아직 쓰는 중인 보고서 절 key(보고서 순서). 판결 묶음이 끝나 [report]가 보여도 다른 절은 쓰는 중일 수 있다. 다 썼으면 비었다.
 * @property scope 원본 파일 가운데 실제로 분석한 범위. 원본 파일 제출이 아니거나 이 값을 세기 전 결과면 null이다.
 * @property definitions 결과 화면 '점수와 지표 기준'에 싣는 정의 목록
 * @property scoreFormula 총점을 낸 공식과 바꾼 전후 값
 * @property timing 서버가 잰 생성 시간. 받은 시각을 모르는 옛 결과면 null이다.
 * @property phraseFacts 본인 입버릇 기록(횟수와 처음 쓴 때, 이슈 #226). 조서 집계가 없거나 이 값을 세기 전 결과면 빈 목록이다.
 * @property deckVersion 카드 덱 판. 조서 집계에 심판 덱 재료([com.santacut.domain.dossier.model.DossierStats.judgment])가 있으면 심판 덱([RecapJudgmentDeck.VERSION], 3판)이고, 재료가 없는 옛 결과(이 기능 전 조서, 이벤트 JSON 제출)는 덱 2판([LEGACY_DECK_VERSION])을 그대로 보여 준다.
 */
data class RecapResult(
    val assessmentId: String,
    val skin: String,
    val score: BigDecimal,
    val scoreText: String,
    val shareText: String,
    val top: RecapTopResult,
    val cards: RecapCards,
    val recapPending: Boolean = false,
    val report: RecapReport? = null,
    val reportPending: Boolean = false,
    val reportSectionsPending: List<String> = emptyList(),
    val scope: RecapScopeResult?,
    val definitions: RecapDefinitionResults,
    val scoreFormula: ScoreFormulaResult,
    val timing: RecapTimingResult? = null,
    val phraseFacts: RecapPhraseFactResults = RecapPhraseFactResults.EMPTY,
    val giftEligible: Boolean = false,
    val deliverySequence: Int? = null,
    val deckVersion: Int = LEGACY_DECK_VERSION,
) {
    /**
     * 다시 조회해야 하는지. 순위가 아직이거나 작가 문장이나 장문 보고서를 기다리는 중이면 참이다. 지금 프론트는 이 값(`ranking_pending`)이 참인 동안만 다시 부르므로,
     * 보고서만 남았을 때도 참으로 두어 보고서를 받아 가게 한다(보고서 대기는 [com.santacut.domain.roast.model.Roast.RECAP_WAIT]가 상한).
     */
    fun refetchNeeded(): Boolean = top.rankingPending || recapPending || reportPending

    /** 공유 링크에 고정할 카드 덱. [cards] 순서 그대로다. */
    fun toDeck(): RecapDeck = RecapDeck.of(skin, cards.toDeckCards(top, scoreText))

    companion object {
        private const val HUNDREDTHS_SCALE = 2

        /** 심판 덱 전의 카드 덱 판(숫자·기록·근거·캐릭터·판정·결론 덱, [RecapCards.of]). */
        const val LEGACY_DECK_VERSION = 2

        /** 덱 되풀이 상한의 대체 글([RecapReplacements]). 구간 [gift]의 유행어 없는 고정 문장과 버릇 없이 쓰는 고정 산타의 한마디다. 대체 문장이 없으면 바꾸지 않는다. */
        private fun replacementsOf(gift: GiftVerdict, fallback: RoastFallback?, punchFallbacks: Collection<String>): RecapReplacements {
            fallback ?: return RecapReplacements.NONE
            val band = fallback.bandOf(gift.grade())
            val evidence = EvidenceKind.entries.mapNotNull { kind ->
                val copy = fallback.evidence[kind.key] ?: return@mapNotNull null
                val label = copy.labels.plainTexts().firstOrNull() ?: return@mapNotNull null
                val line = copy.lines.plainTexts().firstOrNull() ?: return@mapNotNull null
                RecapEvidenceReplacement(RecapCardKind.valueOf(kind.name), label, line)
            }
            return RecapReplacements(
                fallback.memoOf(null, null, 0, emptyList()), band.plainFinalLine, band.plainVerdictLine, band.title, evidence,
                (fallback.genericTexts() + punchFallbacks).toSet(), fallback.genericTemplates(),
            )
        }
        private const val SEED_SEPARATOR = ":"

        /**
         * 최신 평가 [latest]와 그 평가의 순위 스냅숏 [snapshot](아직 순위에 오르지 않았으면 null), 꾸밈 값 [profile],
         * 덱에 맞춘 팩폭 내용 [content]([com.santacut.domain.roast.model.RoastContent.forDeck]), 조서 숫자 [numbers](조서 집계가 없으면 null이라 숫자 카드를 뺀다),
         * 기록 카드 재료 [stats](없으면 기록 카드를 뺀다), 덱 되풀이 상한이 쓸 서버 대체 문장 [fallback](없으면 작가 문장을 바꾸지 않는다), 조회 때 덱 값 문장으로 바꿀 펀치 틀 대체 문장 [punchFallbacks]로 만든다.
         * 작가 문장을 기다리는 중이면([recapPending]) 덱을 숫자·기록 카드만으로 줄인다([RecapCards.pendingPart]). 저장한 장문 보고서 [report]가 있으면 싣는다.
         * 장문 보고서만 기다리는 중이면([reportPending]) 다 쓴 덱은 그대로 싣고 다시 조회만 하게 한다. 아직 쓰는 보고서 절 [reportSectionsPending]도 싣는다.
         * 순위는 순위 계산이 끝나면 참가자 수와 상관없이 늘 싣고, 최신 평가가 아직 순위에 반영되지 않았을 때만 null이다.
         * 조서 집계 [dossier]에 심판 덱 재료(judgment)가 있으면 카드 덱은 심판 덱([RecapJudgmentDeck], 3판)이고 덱 2판은 그 대표 근거·도착 표시 재료로만 쓴다. 없으면 덱 2판을 그대로 싣는다.
         * 생성 시간 [timing]이 있으면 싣는다. 조서 집계 [dossier]가 있으면 분석 범위([RecapScopeResult]), 입버릇 기록([RecapPhraseFactResults]), 방 정의를 싣는다. 정의 목록과 총점 공식은 늘 싣는다([RecapDefinitions]).
         * 상위 비율은 참가자가 [ResultProfile.MIN_PARTICIPANTS_FOR_TOP_PERCENT]명 아래면 null이다(작은 모집단의 '상위 100%'는 꼴찌로 읽힌다).
         * 결론 마지막 한 줄의 순위 자리는 상단 순위 표시와 같은 순위로 채운다([RecapTopResult.rankWording]). 덱 시드는 참가자와 총점으로 만들어 친구 소환 문구와 숫자·기록 카드 문구를 고르는 데만 쓴다. 도착 시각은 순위 스냅숏 값을 그대로 싣는다(조서·내 결과·공유 카드와 같은 분).
         */
        fun of(
            latest: Assessment,
            snapshot: ResultSnapshot?,
            profile: ResultProfile,
            content: RoastContent,
            numbers: RecapNumbers?,
            stats: RecapStatBuilder? = null,
            fallback: RoastFallback? = null,
            punchFallbacks: Collection<String> = emptyList(),
            recapPending: Boolean = false,
            report: RoastReport? = null,
            reportPending: Boolean = false,
            reportSectionsPending: List<String> = emptyList(),
            dossier: DossierStats? = null,
            timing: RecapTiming? = null,
        ): RecapResult {
            val gift = GiftVerdict(latest.scoreHundredths)
            val rank = snapshot?.rank
            val top = RecapTopResult(rank, profile.topPercent, profile.participantCount.takeIf { rank != null }, snapshot == null)
            val legacy = RecapCards.of(gift, content, profile, snapshot?.eta, "${latest.userId}$SEED_SEPARATOR${latest.scoreHundredths}".hashCode(), top.rankWording(),
                numbers, stats, replacementsOf(gift, fallback, punchFallbacks),
            )
            val cards = dossier?.takeIf { found -> found.judgment != null }?.let { found -> RecapJudgmentDeck.of(gift, latest, found, legacy, top) } ?: legacy
            return RecapResult(
                latest.id, gift.skin(), BigDecimal.valueOf(latest.scoreHundredths.toLong(), HUNDREDTHS_SCALE), gift.scoreText(), gift.shareText(content.groupChat),
                top, if (recapPending) cards.pendingPart() else cards, recapPending, report?.let(RecapReport::from), reportPending,
                reportSectionsPending, dossier?.scope?.let(RecapScopeResult::from),
                RecapDefinitionResults.from(RecapDefinitions.of(latest.scoreFormula(), dossier?.room, top.total, snapshot?.computedAt)),
                ScoreFormulaResult.from(latest.scoreFormula()), timing?.let(RecapTimingResult::from), RecapPhraseFactResults.from(dossier, content.phraseFirsts),
                gift.passed, snapshot?.deliverySequence?.takeIf { gift.passed }, if (dossier?.judgment != null) RecapJudgmentDeck.VERSION else LEGACY_DECK_VERSION,
            )
        }
    }
}
