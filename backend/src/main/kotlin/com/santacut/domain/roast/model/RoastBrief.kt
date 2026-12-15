package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.GiftGrade
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.LowConfidenceDimensions
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoringMessage
import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.KindWords
import com.santacut.domain.dossier.model.PhraseEntries
import tools.jackson.databind.ObjectMapper
import java.time.LocalDateTime
import java.time.MonthDay
import kotlin.math.abs
import kotlin.math.ceil

/**
 * 팩폭 작가 호출 하나의 서버 조립 입력. 판정, 사실(칩 후보), 인용 후보, 화제 후보, 가린 본인 말풍선, 근거 카드 슬롯 수와 그 요청의 차단 목록,
 * 근거로 고를 수 있는 본인 줄의 말풍선 표시를 함께 쥔다. 차단 목록과 말풍선 표시는 검증과 저장할 근거 카드에만 쓰고 작가에게 보내지 않는다.
 *
 * @property slots 서버가 정한 근거 카드 수(항목 점수로 정하고 재료로 줄인 것)
 * @property statSlots 칩 통계 카드로 채울 때의 근거 카드 수. 말풍선이 필요 없어 칩 후보 수로만 줄인다.
 * @property phrases 입버릇 사전. 입버릇 칩을 고른 말풍선에 그 입버릇이 있는지 셀 때 쓴다(집계와 같은 표면형으로 센다).
 * @property kinds 따뜻한 말 사전. 따뜻한 말 칩을 고른 말풍선에 따뜻한 말이 있는지 볼 때 쓴다([QuoteRule.KIND]).
 * @property peakHour 본인 말풍선이 가장 많이 몰린 시. 피크타임 칩의 말풍선 조건([QuoteRule.PEAK_HOUR])이다. 모르면 null이다.
 * @property punches 대체 마지막 한 줄 펀치 틀 후보(시드 순서, 닳은 끝말 틀 제외, [RoastPunch.fallbackCandidatesFor]). 작가 추천은 [suggestedPunches]다.
 * @property suggestedPunches 작가에게 정해 준 펀치 틀. 마지막 한 줄은 이 가운데 하나를 써야 한다. 비었으면 따지지 않는다.
 * @property verdictPunch 작가에게 정해 준 판정 한 줄 틀(유행어 가족). 판정 한 줄은 이 틀의 표지를 써야 한다. null이면 따지지 않는다.
 * @property foreignMarks 이 사람의 구간이 쓸 수 없는 다른 구간의 표현(구간 이름, 구간 밈)
 * @property examples 그대로 베끼면 떨어지는 예시 문장(프롬프트 예시, 대체 문장)
 * @property thanksWords 고맙다는 말의 줄기. 고마워 칩이 있으면 판정 한 줄에 쓰지 못한다.
 * @property thanksZero 고맙다는 말이 올해 한 번도 없는지. 다른 깎인 말 칩이 넉넉해 고마워 칩을 빼도([RoastFacts.withoutSpareThanks]) 판정 한 줄은 고맙다는 말로 이끌지 못한다.
 * @property seed 사실·펀치 틀을 고른 시드. 대체 문구와 대체 칭호도 이 시드로 골라 덱마다 같은 꼴이 찍히지 않게 한다.
 * @property shortReplier 짧은 답(5자 이하 말풍선)이 남들보다 크게 잦거나 말풍선 절반 이상이거나 'ㅇㅇ'이 넉넉히 많은지. 'ㅇㅇ만 치는 애' 유형은 이 근거가 있을 때만 붙인다.
 * @property partners 대화에 함께 있던 다른 사람 수. 1이면 둘이 나눈 대화(1:1)라 단톡·방·다들을 쓰지 못한다([isOneOnOne]). 모르면 null이다.
 * @property quiet 말수 적은 사람인지(본인 글 메시지가 적다). 칩이 얇아 근거 카드를 줄이고, 대체 문구도 방을 움직였다는 말을 빼고 고른다.
 * @property dimensions 항목 점수. 저장할 근거 카드를 덱에 실을 꼴로 미리 채울 때 쓴다([RoastEvidences.completedFor]). 저장한 내용과 보여 줄 내용이 어긋나지 않게 한다. 모르면 null이다.
 * @property contexts 보낸 본인 줄마다의 앞뒤 메시지(본인·상대, 가린 뒤). 작가 입력에 일부를 싣고, 숫자·지어낸 낱말·다른 말풍선 엮기 검사의 근거로 쓴다.
 * @property frames 이 덱에 시드로 돌려 둔 지금 도는 밈 틀 후보([RoastRules.currentFramesFor]). 앞 세 개를 필드 자리마다 하나씩 정해 준다([angles]).
 * @property hidesVerdictTemplate 정해 준 판정 틀이 닳은 밈(티~원, 딸깍 등)을 써 작가에게 판정 틀을 보내지 않는지. 대체 판정 한 줄은 그대로 그 틀로 만든다.
 * @property hooks 본인 줄마다의 훅 표시([LineHooks], 13차). 칩마다 표시 붙은 줄을 앞세우고 작가·편집 입력에 표시를 싣는다.
 * @property finalShapes 이 덱에 정해 준 마지막 한 줄 꼴부터 돌린 꼴 전부([RoastRules.finalShapesFor], 13차). 작가 첫 후보는 첫 꼴을 쓰고, 서버 대체 마지막 한 줄은 첫 꼴부터 차례로 채워 본다.
 * @property statCards 숫자·기록 카드에 이미 찍힐 사실([StatCardHints], 19판). 작가 입력에 싣고, 근거 카드·결론이 그 숫자를 되풀이하는지 본다. 조서 집계가 없으면 비었다.
 * @property deckFacts 방향 말 검사([DirectionWord])가 기대는 덱 숫자(16차). 조서 집계가 없으면 비었고, 그때는 방향 말을 막지 않는다.
 * @property avoidFrames 작가가 쓰지 말 틀(은퇴한 밈 틀과 덱마다 되풀이된 틀, 22판). 작가 입력 avoid_frames로 싣고, 이 틀을 품은 판정·펀치 틀 힌트는 싣지 않는다.
 * @property phraseFirsts 입버릇마다 처음 쓴 본인 말풍선 표시([PhraseFirstQuotes], 이슈 #232). 저장하는 팩폭 결과에 실어 결과 화면 '입버릇 기록'에 보인다.
 */
class RoastBrief(
    val verdict: GiftVerdict,
    val facts: RoastFacts,
    private val quotes: RoastQuotes,
    private val topics: RoastTopics,
    private val lines: RoastLines,
    private val blocked: BlockedWords,
    private val slang: SlangWords = SlangWords.EMPTY,
    val slots: RoastSlots = RoastSlots.NONE,
    private val lineQuotes: LineQuotes = LineQuotes.EMPTY,
    private val statSlots: RoastSlots = slots,
    private val phrases: PhraseEntries = PhraseEntries.EMPTY,
    private val kinds: KindWords? = null,
    private val peakHour: Int? = null,
    private val punches: PunchTemplates = PunchTemplates.EMPTY,
    val suggestedPunches: PunchTemplates = PunchTemplates.EMPTY,
    val verdictPunch: PunchTemplate? = null,
    private val foreignMarks: ForeignMarks = ForeignMarks.EMPTY,
    private val examples: ExampleLines = ExampleLines.EMPTY,
    private val thanksWords: List<String> = emptyList(),
    private val thanksZero: Boolean = false,
    val seed: Int = 0,
    val shortReplier: Boolean = false,
    private val partners: Int? = null,
    val dimensions: ScoreComponents? = null,
    private val quiet: Boolean = false,
    private val contexts: LineContexts = LineContexts.EMPTY,
    private val frames: List<FrameHint> = emptyList(),
    private val hidesVerdictTemplate: Boolean = false,
    private val hooks: LineHooks = LineHooks.EMPTY,
    private val finalShapes: List<FinalShape> = emptyList(),
    private val statCards: StatCardHints = StatCardHints.EMPTY,
    val deckFacts: DeckFacts = DeckFacts.EMPTY,
    private val avoidFrames: List<String> = emptyList(),
    val phraseFirsts: PhraseFirstQuotes = PhraseFirstQuotes.EMPTY,
) {
    /** 작가 입력. 다시 쓰기면 [rewrite]를 싣는다. 구간 이름·구간 문구를 품은 판정·펀치 틀은 싣지 않는다(작가 문장이 옮기면 떨어진다, [bandLabelIn]). */
    fun input(rewrite: RoastRewrite? = null): RoastInput =
        RoastInput(
            verdict.key(), verdict.margin().word, verdict.grade().name, verdict.grade().temperature, facts, facts.chipHints(peakHour).withLines(::quoteLinesOf).withStatCards(statCards), slots,
            quotes, topics, lines.toActs(), slang.hints(), rewrite, suggestedPunches.hints().filter { hint -> bandLabelIn(hint) == null && !avoids(hint) },
            verdictPunch?.template?.takeUnless { template -> hidesVerdictTemplate || bandLabelIn(template) != null || avoids(template) }, nearMiss(),
            signatureKey(), foreignMarks.toList(), quoteCutKey(), heroKey(), chatType(), partners?.takeIf { count -> count >= 1 }?.plus(1),
            contexts.sceneInput(sceneLineIds()), verdictWords(), angles(), hookLines().toInput(hintedLineIds() + sceneLineIds(), sceneLineIds().toSet()), angles().frameMenu(),
            finalShapeTemplate(), quietFlag(), statCards, minQuotedCards(), flips(), contexts.glossesFor(sceneLineIds()), mustFlips(), mustUse(), avoidFrames, contradictions(),
        )

    /**
     * 장문 보고서 작가 입력([RecapReportInput]). 팩폭 작가와 같은 가린 재료(사실, 칩, 기록 카드 사실, 본인 말풍선, 앞뒤 창)에 항목 점수와 판정 값,
     * 덱이 싣지 못한 덧붙는 사실 [extraFacts]와 분석 기간 전체로 센 숫자 [counts](이슈 #217)를 더한다. 근거 부족 항목 [lowConfidence]는 항목 점수에 표시해 작가가 근거 있는 평가처럼 쓰지 않게 한다. 앞뒤 창은 장면 줄과 칩 후보 줄 모두의 것이고, 같은 줄마다 장면 사실(scene_facts, 13판)을 싣는다.
     */
    fun reportInput(
        extraFacts: List<String>,
        lowConfidence: LowConfidenceDimensions = LowConfidenceDimensions.NONE,
        counts: ReportCounts? = null,
    ): RecapReportInput {
        val writer = input()
        val windowed = reportScheduleCandidates() + sceneLineIds() + hintedLineIds()
        val sceneFacts = contexts.sceneFactsFor(windowed)
        val scheduled = reportScheduleLineIds()
        return RecapReportInput(
            ReportVerdict.of(verdict), ReportDimension.allOf(dimensions, lowConfidence), facts, writer.chips, statCards, extraFacts, quotes, topics, writer.transcript,
            contexts.sceneInput(windowed), writer.contradictions, writer.chatType, writer.participantCount, sceneFacts = sceneFacts, countFacts = counts,
            sceneDateRule = SceneDate.RULE.takeIf { sceneFacts.values.any { fact -> fact.mentionedDates.isNotEmpty() } },
            scheduleScenes = scheduled, scheduleSceneRule = SceneDate.SCHEDULE_RULE.takeIf { scheduled.isNotEmpty() },
        )
    }

    /**
     * 장문 보고서 재료로 앞뒤 창과 장면 사실을 싣는 일정 장면 줄(이슈 #232, [LineContexts.scheduleLineIds]). 장면마다 하나씩 많아야 [MAX_SCHEDULE_SCENES]줄이다.
     * 칩 후보 줄 창만 싣던 때 날짜를 주고받은 장면이 칩에 맞지 않으면 보고서 재료에서 통째로 빠졌다.
     */
    fun reportScheduleCandidates(): List<Int> = contexts.scheduleLineIds().take(MAX_SCHEDULE_SCENES)

    /** 일정 장면 줄([reportScheduleCandidates]) 가운데 보고서가 인용할 수 있는 줄([reportQuoteOf]). 작가에게 주요 장면으로 하나를 고르게 한다(schedule_scenes). */
    fun reportScheduleLineIds(): List<Int> = reportScheduleCandidates().filter { lineId -> reportQuoteOf(lineId) != null }

    /** 장문 보고서 검증이 줄 번호 [lineId]의 시각·장면·연달아 묶음을 볼 장면 사실(recap-report 13판). 창을 만들지 않은 줄이면 null이다. */
    fun reportSceneOf(lineId: Int): SceneFact? = contexts.sceneOf(lineId)

    /** 분석한 메시지가 하나라도 있는 날([LineContexts.messageDays]). 보고서의 날짜 검사가 대화 없는 날을 가리키는 문장을 뺄 때 쓴다(이슈 #217). 모르면 비었다. */
    fun reportMessageDays(): Set<MonthDay> = contexts.messageDays()

    /**
     * 장문 보고서 문장 [text]에 든 사람 이름 꼴 낱말(성으로 시작하는 세 글자, [RoastRules.bareFullNamesIn]) 가운데 본인 말·칩·덱 공용 낱말에 없는 첫 낱말.
     * 작가는 실제 이름을 받지 않으므로(상대는 '상대'로만 받는다) 이런 낱말은 지어낸 이름이거나 상대 이름이다(이슈 #217: 파일에 없는 '김윤아', '최지원'을 화자로 썼다).
     * 상대 메시지에 나온 이름 꼴은 카드 검사([partnerNameIn])처럼 바로 잡고, 상대 메시지에 없는 이름 꼴은 사람을 가리키는 자리에 쓴 것만 잡는다:
     * 바로 뒤에 셈이 붙어 화자처럼 쓰였거나(`김윤아 113개`) 호칭이 붙은 것(`최지원님`, [PERSON_MARKERS]). '공감이 82점', '장부에는'처럼 성으로 시작하는 흔한 말을 이름으로 보지 않으려는 것이다. 없으면 null이다.
     */
    fun reportNameIn(text: String, rules: RoastRules): String? {
        partnerNameIn(text, rules)?.let { name -> return name }
        val bare = TextProblems.QUOTE.replace(text, SPACE)
        val own = groundsFor(rules)
        return rules.bareFullNamesIn(bare) { stem -> stem in own }.firstOrNull { stem -> Regex(Regex.escape(stem) + PERSON_MARKERS).containsMatchIn(bare) }
    }

    /** 줄 번호 [lineId] 창에서 다른 사람이 본인보다 먼저 꺼낸 낱말 줄기([LineContexts.partnerFirstStems]). 보고서의 제안 말 검사(13판)에 쓴다. */
    fun reportPartnerFirstStemsOf(lineId: Int): Set<String> = contexts.partnerFirstStems(lineId)

    /**
     * 장문 보고서가 줄 번호 [lineId]로 고른 인용의 말풍선 표시(근거 카드와 같은 규칙으로 가린 덜 자른 글, [LineQuote.fullText]).
     * 보여 줄 수 없는 줄이거나 건강·돈 사정이 드러나면 null이다.
     */
    fun reportQuoteOf(lineId: Int): String? =
        lineQuotes.lineOf(lineId)?.fullText?.takeIf { text -> QuoteText.isShowable(text) && !SensitiveText.reveals(text) }

    /** 장문 보고서 인용 줄 [lineId]를 보낸 한국 시각. 모르면 null이다(이슈 #231). */
    fun reportSentAtOf(lineId: Int): LocalDateTime? = lineQuotes.lineOf(lineId)?.localTime

    /**
     * 장문 보고서를 부를 재료가 있는지. 보낸 본인 줄이 [MIN_REPORT_LINES]개 이상이고, 인용할 수 있는([reportQuoteOf]) 근거 줄([LineQuotes.usableIds])이
     * 주요 장면 최소 인용 수([ReportAnswer.MIN_SCENES]) 이상이어야 한다. 모자라면 보고서가 검증에서 떨어질 게 뻔해 호출하지 않는다.
     */
    fun hasReportMaterial(): Boolean =
        lines.size() >= MIN_REPORT_LINES && lineQuotes.usableIds().count { lineId -> reportQuoteOf(lineId) != null } >= ReportAnswer.MIN_SCENES

    /**
     * 장문 보고서 문장 [text]가 다른 사람 말(앞뒤 창의 상대 메시지)을 [COPIED_LENGTH]자 이상 그대로 옮긴 첫 구간. 카드의 베낌 검사([copiedIn])와 같은 방법으로
     * 띄어쓰기 그대로 한 번, 띄어쓰기·문장 부호 없이 한 번 견주되 본인 말은 따지지 않는다. 없으면 null이다.
     */
    fun partnerCopyIn(text: String): String? {
        val stripped = QUOTE_MARKS.replace(text, "")
        return contexts.sharedRun(stripped, COPIED_LENGTH, partnersOnly = true) ?: contexts.sharedBareRun(stripped, COPIED_LENGTH, partnersOnly = true)
    }

    /** 판정·펀치 틀 힌트 [hint]가 쓰지 말 틀([avoidFrames])을 품었는지(22판). 16차 '산타가 라우럴.'은 이 힌트를 그대로 따라 썼다. */
    private fun avoids(hint: String): Boolean = avoidFrames.any(hint::contains)

    /**
     * 작가·편집 입력에 싣는 마지막 한 줄 꼴. 결론 대표 칩([heroKey], 없으면 대표 사실 칩)이 입버릇 칩이면 입버릇 꼴이다. 꼴이 없으면 null이다.
     * 23판부터 쓰지 말 틀([avoidFrames])을 품은 꼴은 건너뛴다. 17차 덱 셋이 정해 준 꼴 '{rank} 트로피에 '{habit}' 새김.'을 그대로 따라 되풀이 틀 벌점을 받았다.
     */
    private fun finalShapeTemplate(): String? {
        val key = heroKey() ?: signatureKey()
        val quoted = key?.let(::phraseOf) != null
        return shapesFor(key).map { shape -> shape.templateFor(quoted) }.firstOrNull { template -> !avoids(template) }
    }

    /**
     * 대표 칩 [key]로 쓸 마지막 한 줄 꼴. 대표 칩 숫자가 숫자·기록 카드에 이미 찍혔으면(19판) 칩 값 자리를 쓰는 꼴을 뺀다(남는 꼴이 없으면 그대로).
     * 13차 심사에서 같은 대표 숫자가 카드 서너 장에 되풀이됐다.
     */
    private fun shapesFor(key: String?): List<FinalShape> =
        if (key != null && isOnStatCard(key)) finalShapes.filterNot(FinalShape::usesValue).ifEmpty { finalShapes } else finalShapes

    /**
     * 대표 칩 [key](없으면 [heroKey], 대표 사실 칩)로 꼴을 채운 대체 마지막 한 줄(13차). 입버릇 칩이면 입버릇과 칩 값, 아니면 칩 이름과 칩 값으로 채운다.
     * 정해 준 꼴부터 차례로 채워, 가장 긴 순위 말로 채워도 [ConclusionDraft]의 상한 안이고 떨어뜨리는 검증 사유가 없는 첫 문장을 쓴다. 대체 마지막 한 줄도 순위를 품게 한다. 없으면 null이다.
     */
    fun shapedFinal(key: String?, rules: RoastRules): String? {
        val chipKey = key?.takeIf(::hasFact) ?: heroKey() ?: signatureKey() ?: return null
        val chip = chipOf(chipKey) ?: return null
        val phrase = phraseOf(chipKey)
        return shapesFor(chipKey).asSequence()
            .map { shape -> shape.filledWith(phrase ?: chip.label, chip.value, phrase != null) }
            .firstOrNull { line -> ConclusionDraft.isShapedFinalSafe(line, this, rules) }
    }

    /** 필드마다 정해 준 후보 각도와 밈 틀([RoastAngles]). 근거 카드 수는 지금 슬롯 수를 따른다. 편집 호출([RoastEditRequest])도 같은 각도를 본다. */
    fun angles(): RoastAngles = RoastAngles.of(frames, slots.total())

    /** 작가 입력 칩 후보에 실린 줄 번호(칩마다 앞 [RoastChipHints.MAX_LINES]줄). 훅 표시를 이 줄에만 싣는다. */
    private fun hintedLineIds(): List<Int> = facts.keys().flatMap { key -> quoteLinesOf(key).take(RoastChipHints.MAX_LINES) }.distinct()

    /**
     * 훅 표시에 칩 숫자 표시를 더한 것. 횟수가 [STRONG_CHIP_COUNT]번 이상인 입버릇 칩에 맞는 줄은 칩 숫자를 펀치로 쓸 수 있다([HookFlag.CHIP_NUMBER]).
     * 그 칩 숫자가 기록 카드에 이미 찍혔으면(19판) 표시하지 않는다. 근거 카드가 그 숫자를 되읽으면 떨어진다.
     */
    private fun hookLines(): LineHooks = hookCache ?: hooks.withChipNumbers(strongChipLines()).also { built -> hookCache = built }

    @Volatile
    private var hookCache: LineHooks? = null

    private fun strongChipLines(): Set<Int> = facts.toList()
        .filter { fact -> fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) && (fact.chip.count() ?: 0) >= STRONG_CHIP_COUNT && !isOnStatCard(fact.key) }
        .flatMap { fact -> fittingLines(fact.key) }.toSet()

    /**
     * 작가 입력에 싣는 반전 글(20판): 앞뒤 창을 싣는 칩 후보 줄 가운데 반전을 낸 메시지(다른 사람 답, 본인 다음 말)가 있는 줄마다 그 메시지의 가린 창 글.
     * 14차 심사에서 작가가 창에 있던 반전('그 미드 너 아님?')을 놓치고 장면을 지어냈다. 반전 글을 따로 짚어 근거 카드 둘째 문장의 재료로 준다.
     */
    private fun flips(): Map<String, String> = sceneLineIds().mapNotNull { id -> flipOf(id)?.let { flip -> id.toString() to flip } }.toMap()

    /**
     * 작가 입력에 앞뒤 창을 싣는 줄(23판): 칩 후보 줄([contextLineIds])에 근거 카드 자리에 놓을 수 있는 자기모순 줄([placeableContradictions])을 더한다.
     * 자기모순 줄이 칩 후보 앞 몇 줄 밖에 있어도 작가가 그 장면을 창째 읽게 한다.
     */
    private fun sceneLineIds(): List<Int> = (contextLineIds() + placeableContradictions()).distinct()

    /** 근거 카드 자리([hasSlotFor])에 놓을 수 있는 칩의 줄 번호. */
    private fun placeableLines(): Set<Int> = facts.keys().filter(::hasSlotFor).flatMap(::fittingLines).toSet()

    /** 자기모순 짝([contradictions])이 있는 줄 가운데 근거 카드 자리에 놓을 수 있는 줄(23판). */
    private fun placeableContradictions(): List<Int> = contradictionLines().filter(placeableLines()::contains)

    /**
     * 자기모순 표시([HookFlag.SELF_CONTRADICTION])가 붙고 짝 글을 만들 수 있는 줄(23판). 근거 카드 자리에 놓을 수 있는 줄, 다른 사람 반응 점수가 큰 줄이 앞이고 [MAX_CONTRADICTIONS]줄까지다.
     */
    private fun contradictionLines(): List<Int> {
        val placeable = placeableLines()
        return hookLines().linesWith(HookFlag.SELF_CONTRADICTION)
            .filter { id -> pairOf(id) != null }
            .sortedWith(compareByDescending<Int> { id -> id in placeable }.thenByDescending { id -> hookLines().reactionOf(id) })
            .take(MAX_CONTRADICTIONS)
    }

    /** [lineId]번 줄 말풍선과 그 말을 스스로 무른 본인 다음 말의 짝 글(23판, [LineContexts.pairOf]). 자기모순 표시가 없거나 창이 없으면 null이다. */
    private fun pairOf(lineId: Int): String? = hookLines().triggerOf(lineId)?.let { offset -> contexts.pairOf(lineId, offset) }

    /**
     * 이 덱의 자기모순 짝(23판): 줄번호 → `지금 [본인]|본문 → 뒤2 [본인] +1분|본문`. 17차 심사에서 점수를 가장 많이 받은 문장('양심상 랭은 안 돌린다더니 펜타킬부터 올림',
     * '한우 신청하고 존댓말 수호함')이 모두 본인 말을 본인 다음 말이 뒤집는 장면이었다. 근거 카드 재료(must_use 맨 앞)이고, 근거 카드가 쓰지 않은 짝은 판정 한 줄·마지막 한 줄 재료다.
     */
    fun contradictions(): Map<String, String> = contradictionLines().mapNotNull { id -> pairOf(id)?.let { pair -> id.toString() to pair } }.toMap()

    /**
     * 이 덱에서 꼭 쓸 반전 줄(21판): 반전 글이 있는 줄 가운데 다른 사람이 뒤집었거나(reply_flip) 본인 앞뒤 말이 어긋난(self_flip) 줄을 훅 무게 순서로 [MUST_FLIPS]줄까지.
     * 15차 심사에서 창에 또렷한 반전('그 미드 너 아님?' 뒤 실토, '축하할땐 존댓말이 국룰')이 있는데 덱이 놓치고 범용 채움말을 썼다. 작가는 reason이나 cut 한 장을 이 가운데 한 줄로 쓴다.
     * 이 덱 근거 카드 자리([hasSlotFor])에 놓을 수 있는 칩의 줄만 고른다(놓을 수 없는 줄을 꼭 쓰라 하면 작가가 칩을 억지로 붙인다).
     * 둘이 나눈 대화(1:1)에서는 상대 답장이 뒤집은 줄(reply_flip)을 빼고 본인 앞뒤 말이 어긋난 줄만 고른다(오너 결정, 1:1 상대 말을 덱의 주인공으로 세우지 않는다).
     * 23판부터 본인 다음 말이 스스로 무른 자기모순 줄([HookFlag.SELF_CONTRADICTION])도 고르고, 창을 싣는 줄은 [sceneLineIds]다.
     */
    fun mustFlips(): List<Int> {
        val flips = if (isOneOnOne()) setOf(HookFlag.SELF_FLIP, HookFlag.SELF_CONTRADICTION) else setOf(HookFlag.REPLY_FLIP, HookFlag.SELF_FLIP, HookFlag.SELF_CONTRADICTION)
        val placeable = placeableLines()
        return sceneLineIds()
            .filter { id -> id in placeable && flipOf(id) != null && hookLines().flagsOf(id).any(flips::contains) }
            .sortedByDescending { id -> hookLines().weightOf(id) }
            .take(MUST_FLIPS)
    }

    /**
     * 이 덱에서 꼭 쓸 재료 줄(22판): 근거 카드 자리에 놓을 수 있고 앞뒤 창을 싣는 줄 가운데 뒤 창 다른 사람 답의 반응 점수([LineHooks.reactionOf]: 'ㅋ' 수, 미쳤·레전드 같은 반응 말)와
     * 훅 무게를 더한 점수가 [MIN_MUST_USE_SCORE] 이상인 줄을 점수 순으로 [MUST_USE]줄까지. 16차 심사에서 덱이 방이 가장 크게 웃은 장면('25분 걸려서 두글자')을 두고 밋밋한 줄을 골랐다.
     * 둘이 나눈 대화(1:1)에서는 상대 답장 반전(reply_flip) 무게를 빼고 센다([mustFlips]와 같은 오너 결정).
     * 23판부터 근거 카드 자리에 놓을 수 있는 자기모순 줄([placeableContradictions])을 맨 앞에 둔다(17차 심사 최고 점수 문장이 모두 자기모순 장면이었다).
     */
    fun mustUse(): List<Int> {
        val placeable = placeableLines()
        val contradictions = placeableContradictions()
        val scored = contextLineIds().filter(placeable::contains)
            .map { id -> id to hookLines().reactionOf(id) + hookLines().flagsOf(id).filterNot { flag -> isOneOnOne() && flag == HookFlag.REPLY_FLIP }.sumOf(HookFlag::weight) }
            .filter { (_, score) -> score >= MIN_MUST_USE_SCORE }
            .sortedByDescending { (_, score) -> score }
            .map { (id, _) -> id }
        return (contradictions + scored).distinct().take(MUST_USE)
    }

    /**
     * 근거 한 줄 [text]의 박자 가운데 고른 줄 [lineId] 창의 다른 사람 말에만 나온 낱말을 받은 말 표지([RoastRules.receives]: 라는, 냐는, 답, 물음) 없이 쓴 낱말(22판).
     * 16차 심사 '듣는 사람 출근 스케줄까지 새벽반으로 만듦'은 다른 사람이 '내일 출근 아니라서'라며 거절한 일을 이 사람이 한 일처럼 썼다.
     * 말풍선·창의 본인 메시지·칩 글에 함께 나온 낱말은 이 사람의 일이기도 해 보지 않는다. 창이 없거나 그런 낱말이 없으면 null이다.
     */
    fun partnerActIn(text: String, rules: RoastRules, lineId: Int?, chipKey: String): String? {
        val partner = contexts.partnerTextsOf(lineId).flatMap(TextProblems::contentStemsOf).toSet().ifEmpty { return null }
        val own = (ownSceneOf(lineId) + chipTextsOf(chipKey)).flatMap(TextProblems::contentStemsOf).toSet()
        val beats = TextProblems.beatsOf(text, rules)
        return beats.filterNot(rules::receives).firstNotNullOfOrNull { beat ->
            TextProblems.contentStemsOf(beat).firstOrNull { stem -> stem in partner && stem !in own && stem !in rules.sharedAdverbs }
        } ?: partnerFirstActIn(beats, rules, lineId, chipKey)
    }

    /**
     * 박자 [beats] 가운데 무엇을 먼저 꺼냈다는 행동 말([RoastRules.actsFirst]: 제안, 던짐, 꺼냄)을 쓴 박자가 창에서 다른 사람이 먼저 꺼낸 낱말([LineContexts.partnerFirstStems])을 품었으면 그 낱말(23판).
     * 본인도 뒤에 같은 낱말을 썼어도 처음 꺼낸 사람은 다른 사람이다. 17차 심사 '가평 제안을 바로 던져 버림'(다른 사람이 '가평?'이라 먼저 물었다). 칩 글의 낱말은 이 사람의 버릇이라,
     * 카드에 뜬 말풍선의 낱말은 이 사람이 그 말로 직접 띄운 일이라('소고기 ㄱ?') 보지 않는다.
     */
    private fun partnerFirstActIn(beats: List<String>, rules: RoastRules, lineId: Int?, chipKey: String): String? {
        val own = (chipTextsOf(chipKey) + listOfNotNull(lineId?.let(::quoteOf))).flatMap(TextProblems::contentStemsOf).toSet()
        val first = contexts.partnerFirstStems(lineId).ifEmpty { return null } - own
        return beats.filter(rules::actsFirst).firstNotNullOfOrNull { beat ->
            TextProblems.contentStemsOf(beat).firstOrNull { stem -> stem in first && stem !in rules.sharedAdverbs }
        }
    }

    /**
     * [text](판정 한 줄, 마지막 한 줄, 산타의 한마디, 캐릭터 한 줄)가 잦음 말([RoastRules.frequencyWordIn]: 언제나, 달고 살, 입에 붙, 매번, 늘)로 부풀린 입버릇 칩의 횟수가
     * [RARE_HABIT_COUNT]번 아래일 때 `잦음 말, 칩 이름 칩 값`(23판). 17차 심사 '축하' 4번에 '언제나 '축하해' 건네며'. 문장에 그 입버릇이 없거나 넉넉하면 null이다.
     */
    fun inflatedHabitIn(text: String, rules: RoastRules): String? {
        val word = rules.frequencyWordIn(text) ?: return null
        return facts.toList().filter { fact -> fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) }.firstOrNull { fact ->
            val count = fact.chip.count() ?: 0
            fact.chip.quotedPhrase()?.let(text::contains) == true && count in 1 until RARE_HABIT_COUNT
        }?.let { fact -> "$word, ${fact.chip.label} ${fact.chip.value}" }
    }

    /** [lineId]번 줄에서 반전을 낸 메시지의 가린 창 글(`[다른 사람] +1분|본문`, 20판). 반전 표시가 없거나 그 줄의 창이 없으면 null이다. */
    fun flipOf(lineId: Int?): String? = hookLines().triggerOf(lineId)?.let { offset -> contexts.lineAt(lineId, offset) }

    /** [lineId]번 줄의 훅 표시(무게 큰 것부터, 칩 숫자 표시 포함). 편집 입력에 싣는다. 없으면 빈 목록이다. */
    fun hooksOf(lineId: Int?): List<HookFlag> = hookLines().flagsOf(lineId)

    /** 마지막 한 줄이 판결에 묶을 판정 말(구간 이름, 구간 문구, 컷 거리 말, 선물 도착 말). */
    fun verdictWords(): VerdictWords = VerdictWords.of(verdict)

    /**
     * 작가 입력에 앞뒤 창을 싣는 줄. 칩마다 붙일 수 있는 줄 가운데 앞 [CONTEXT_LINES_PER_CHIP]줄씩, 모두 [MAX_CONTEXT_LINES]줄까지다(입력 토큰 상한).
     * 말수 적은 사람([quiet])은 본인 말이 적어 다른 사람 답이 재료라 칩마다 [QUIET_CONTEXT_LINES_PER_CHIP]줄, 모두 [QUIET_MAX_CONTEXT_LINES]줄까지 싣는다(13차).
     */
    private fun contextLineIds(): List<Int> {
        val perChip = if (quiet) QUIET_CONTEXT_LINES_PER_CHIP else CONTEXT_LINES_PER_CHIP
        return facts.keys().flatMap { key -> quoteLinesOf(key).take(perChip) }.distinct().take(if (quiet) QUIET_MAX_CONTEXT_LINES else MAX_CONTEXT_LINES)
    }

    /** [lineId]번 줄 앞 [LineContexts.RADIUS]개, 뒤 [LineContexts.FORWARD_RADIUS]개 메시지 본문(가린 뒤, [selfOnly]면 본인 메시지만). 다른 말풍선 엮기는 창 전체, 숫자 근거는 본인 메시지만 본다. */
    fun contextTextsOf(lineId: Int?, selfOnly: Boolean = false): List<String> = contexts.textsOf(lineId, selfOnly)

    /** [lineId]번 줄 뒤 창(다음 답, 본인 다음 말)의 메시지 본문(가린 뒤, 20판). 근거 카드 펀치가 반전을 썼는지 볼 때 쓴다. */
    fun contextTextsAfter(lineId: Int?): List<String> = contexts.textsAfter(lineId)

    /**
     * [text](근거 한 줄, 칭호, 마지막 한 줄, 산타의 한마디)에 든, 대화 어디에도 없는 내용 명사. 10차 실측에서 작가가 말풍선 하나만 보고 '장부', '자취', '자물쇠 멘트'를 지어냈다.
     * 따옴표 인용 밖의 두 음절 이상 명사꼴([nounsIn])이 보낸 본인 줄, 앞뒤 창의 본인 메시지, 고른 말풍선 [lineId] 창의 상대 메시지(상대 반응은 웃음 재료다), 칩(이름, 뜻 풀이, 버릇 낱말),
     * 인용 후보, 허용 유행어, 판정 말, 숫자·기록 카드 글(20판), 덱 공용 낱말([RoastRules.deckWords])
     * 어디에도 없으면 그 낱말이다. 세 음절 이상이면 끝 한 음절을 뗀 꼴('풋살장'의 풋살)이 있어도 받는다. 대화가 없는 입력(대체 문장만 쓰는 덱)은 보지 않는다. 없으면 null이다.
     */
    fun inventedNounIn(text: String, rules: RoastRules, lineId: Int? = null): String? =
        inventedNounWith(text, rules, listOfNotNull(lineId), contexts.partnerTextsOf(lineId))

    /**
     * [inventedNounIn]과 같되 상대 메시지는 덱이 고른 장면 [sceneLines](근거 카드 말풍선과 대표 말풍선의 줄 번호)의 창에서 받는다(20판, 판정 한 줄과 산타의 한마디만).
     * 줄 번호가 없는 필드가 다른 사람 반응의 낱말('공범')을 쓰면 떨어졌다(14차 사유 1위). 둘이 나눈 대화(1:1)에서는 장면을 넓히지 않는다.
     * 상대 한 사람의 말이 공유되는 문장에 옮겨질 수 있어서다. 칭호·마지막 한 줄·캐릭터 한 줄은 공유 카드 맨 앞에 크게 찍혀 넓히지 않는다([inventedNounIn]).
     */
    fun inventedSceneNounIn(text: String, rules: RoastRules, sceneLines: Collection<Int>): String? {
        val scenes = if (isOneOnOne()) emptyList() else sceneLines.distinct()
        return inventedNounWith(text, rules, scenes, scenes.flatMap(contexts::partnerTextsOf))
    }

    /**
     * 근거 글에 장면 창의 상대 메시지 [partnerTexts]를 더해 [text]의 지어낸 명사를 찾는다. 털어놓음 낱말([RoastRules.revealNouns]: 실토, 폭로, 자백, 선언)은
     * 장면 [scenes] 가운데 반전 훅(되물음, 본인 말 어긋남, 바로 실행)이 붙은 줄이 있을 때만 받는다(20판 리뷰: 그런 반전이 없는 장면에 '실토'를 붙이면 지어낸 장면이다).
     */
    private fun inventedNounWith(text: String, rules: RoastRules, scenes: List<Int>, partnerTexts: List<String>): String? {
        if (lines.size() == 0) return null
        val grounds = groundsFor(rules) + LINE_BREAK + partnerTexts.joinToString(LINE_BREAK)
        val flipped = scenes.any { lineId -> hooksOf(lineId).any { flag -> flag != HookFlag.CHIP_NUMBER } }
        return nounsIn(text).firstOrNull { noun -> !isGrounded(noun, grounds, rules) && !(flipped && rules.isRevealNoun(noun)) }
    }

    /**
     * 라벨 [label]의 첫 낱말(상 이름 꼬리 [suffix]를 뗀 줄기의 앞 세 글자나 두 글자)이 대화 어디에도 없을 때 그 줄기. 라벨은 '말풍선 낱말 + 행동 + 상'으로 짓는다.
     * 근거는 [inventedNounIn]과 같고(고른 말풍선 [lineId] 창의 상대 메시지 포함), 덱 공용 낱말·평가 낱말도 받는다. 11차 실측 '자취요리망상', '조폭파관전상', '발두덩위로상'을 막는다.
     * 대화가 없는 입력이면 보지 않는다. 없으면 null이다.
     */
    fun inventedLabelHeadIn(label: String, suffix: String, rules: RoastRules, lineId: Int? = null): String? {
        if (lines.size() == 0) return null
        val stem = label.replace(SPACE, "").removeSuffix(suffix)
        if (stem.length < STEM || !LABEL_STEM.matches(stem)) return null
        val grounds = groundsFor(rules) + LINE_BREAK + contexts.partnerTextsOf(lineId).joinToString(LINE_BREAK)
        val heads = listOf(stem.take(STEM + 1), stem.take(STEM)).filter { head -> head.length >= STEM }
        return stem.takeIf { heads.none { head -> isGrounded(head, grounds, rules) } && !opensWithSceneWord(stem, lineId) }
    }

    /**
     * 라벨 줄기 [stem]이 고른 말풍선 [lineId]나 그 앞뒤 창에 낱말째로 나온 한 글자 말('헐', '또', '편')로 시작하는지(13차). '헐홍삼상', '또잠판정상'처럼
     * 한 글자 입버릇이나 말풍선 낱말로 여는 라벨은 첫 두 글자가 대화에 없어도 지어낸 것이 아니다.
     */
    private fun opensWithSceneWord(stem: String, lineId: Int?): Boolean {
        val whole = Regex("(?<![가-힣])" + Regex.escape(stem.take(1)) + "(?![가-힣])")
        return (listOfNotNull(lineId?.let(::quoteOf)) + contexts.textsOf(lineId)).any(whole::containsMatchIn)
    }

    /** 서버 칩 값 전부('41번', '51%'). 칩 값에 든 수는 어느 문장에 써도 지어낸 수가 아니다(13차, [TextProblems.of]). */
    fun chipValues(): List<String> = facts.toList().map { fact -> fact.chip.value }

    /**
     * [quote]가 본인 말풍선에서 따온 짧은 조각인지(13차). 베낌 길이([COPIED_LENGTH])보다 짧고 보낸 본인 줄 어딘가에 글자 그대로 있으면 작은따옴표로 들어도 된다
     * ('폰 꺼', 'ㅇㅋ'). 본인이 실제로 친 말이라 사실과 맞고, 길게 옮기면 베낌 검사가 따로 떨어뜨린다.
     */
    fun isOwnFragment(quote: String): Boolean = quote.isNotBlank() && quote.length < COPIED_LENGTH && lines.containsText(quote)

    /**
     * [text]에 든, 상대 메시지에서만 나온 이름 꼴 낱말(성으로 시작하는 세 글자, [RoastRules.bareFullNamesIn]. 창에서 이미 가린 것 포함, [LineContexts.hidesName]). 본인 말·칩·덱 공용 낱말에 없는 이런 낱말은 상대 이름일 수 있어
     * 근거 한 줄·칭호·마지막 한 줄·산타의 한마디 어디에도 쓰지 않는다. 없으면 null이다.
     */
    fun partnerNameIn(text: String, rules: RoastRules): String? {
        val partner = contexts.partnerTexts().joinToString(LINE_BREAK)
        if (partner.isEmpty()) return null
        val own = groundsFor(rules)
        return rules.bareFullNamesIn(TextProblems.QUOTE.replace(text, SPACE)) { stem -> stem in own }.firstOrNull { stem -> stem in partner || contexts.hidesName(stem) }
    }

    /**
     * [noun]이 근거 글 [grounds]나 덱 공용 낱말에 있는지. 세 음절 이상이면 끝 한 음절을 뗀 꼴도 보고, 사람을 부르는 꼬리([PERSON_SUFFIXES]: 왕, 요정, 담당)를 떼고 남은 낱말도 본다.
     * 시간대 낱말과 잦음 낱말(남발, 연발)은 다른 검사가 따로 본다.
     */
    private fun isGrounded(noun: String, grounds: String, rules: RoastRules): Boolean {
        if (noun in grounds || (noun.length > STEM && noun.dropLast(1) in grounds) || noun in rules.timeWords || rules.frequencyWordIn(noun) != null) return true
        if (rules.deckWords.any { word -> if (word.length >= STEM) noun.startsWith(word) || word.removePrefix(noun) in NOUN_PARTICLES else noun == word }) return true
        val rest = PERSON_SUFFIXES.firstOrNull { suffix -> noun.endsWith(suffix) && noun.length - suffix.length >= STEM }?.let { suffix -> noun.dropLast(suffix.length) }
        return rest != null && isGrounded(rest, grounds, rules)
    }

    /**
     * 지어낸 낱말을 볼 근거 글: 보낸 본인 줄, 말풍선 표시, 앞뒤 창의 본인 메시지, 칩 글(이름, 값, 뜻 풀이, 버릇 낱말), 화제 후보, 인용 후보, 허용 유행어 표기, 펀치 표지,
     * 정해 준 판정·펀치 틀, 판정 말, 숫자·기록 카드 글(큰 값·비교·덧붙는 사실, 20판)을 줄바꿈으로 이은 것. 상대 메시지는 이 글에 넣지 않는다(상대 말의 낱말·이름이 카드에 실리지 않게 한다).
     * 상대 메시지는 부르는 쪽이 장면을 정해 따로 더한다: 근거 카드는 고른 말풍선의 창([inventedNounIn]), 단체방의 판정 한 줄·산타의 한마디는 덱이 고른 장면의 창([inventedSceneNounIn])이다.
     * 입력 하나에 한 번만 만든다(규칙은 앱에 하나다).
     */
    private fun groundsFor(rules: RoastRules): String = groundsCache ?: buildGrounds(rules).also { built -> groundsCache = built }

    private fun buildGrounds(rules: RoastRules): String {
        val words = verdictWords()
        val chips = facts.toList().flatMap { fact -> listOf(fact.chip.label, fact.chip.value, fact.meaning) + fact.topics }
        val templates = listOfNotNull(verdictPunch?.template) + suggestedPunches.hints()
        return (lines.texts() + lineQuotes.texts() + contexts.selfTexts() + chips + topics.toList().flatMap(RoastTopic::candidates) + quotes.toList() +
            slang.toList().map(SlangWord::word) + rules.slang.punchMarkers + templates + listOf(words.band, words.bandDetail, words.cut, words.delivery) + statCards.texts())
            .joinToString(LINE_BREAK)
    }

    /** [groundsFor]가 만든 근거 글. 입력 하나를 팩폭 작가와 장문 보고서 스레드가 함께 읽으므로 @Volatile로 둔다(같은 값을 두 번 만들어도 결과는 같다). */
    @Volatile
    private var groundsCache: String? = null

    /**
     * [text]에 그대로 옮긴 구간 이름·구간 문구('썰매 탑승 완료', '썰매 짐칸 예약됨'). 판정 칸과 컷 표에 이미 크게 찍히는 말이라 판정 한 줄·마지막 한 줄이 되읽으면 떨어진다.
     * 띄어쓰기를 빼고 견준다. 없으면 null이다. 11차 실측 덱 여섯 개 가운데 셋이 이 말로 판정 한 줄이나 마지막 한 줄을 맺었다.
     */
    fun bandLabelIn(text: String): String? {
        val bare = text.replace(SPACE, "")
        return GiftGrade.entries.flatMap { grade -> listOf(grade.label, grade.detail) }.firstOrNull { label -> label.replace(SPACE, "") in bare }
    }

    /** 대체 문구에서 방 효과(방을 굴렸다, 다들 따라왔다)를 빼야 하는지. 둘이 나눈 대화이거나 말수 적은 사람이면 참이다. */
    fun avoidsRoom(): Boolean = isOneOnOne() || quiet

    /** 둘이 나눈 대화(1:1)인지. 함께 있던 다른 사람이 한 명뿐이면 참이다. */
    fun isOneOnOne(): Boolean = partners == 1

    /** 여럿이 나눈 대화면 true, 둘이 나눈 대화면 false, 모르면(대화 상대가 없거나 대화 없이 만든 입력) null이다. 저장할 내용에 싣는다. */
    fun isGroupChat(): Boolean? = when {
        partners == null || partners < 1 -> null
        else -> partners > 1
    }

    /** 작가 입력의 대화 종류. 1:1이면 [ONE_ON_ONE], 여럿이면 [GROUP], 모르면 null이다([isGroupChat], [isOneOnOne]과 같은 기준). */
    private fun chatType(): String? = isGroupChat()?.let { group -> if (group) GROUP else ONE_ON_ONE }

    /**
     * [text]에 든 이 사람 대화의 구체 낱말(물건·일·장소: 회비, 크래미 샐러드, 프레임). 낱말 끝 조사를 뗀 두 음절 이상 명사꼴(끝이 동사 어미 [VERB_ENDINGS]가 아님)이
     * 보낸 본인 줄에 낱말째로(뒤에 조사만 붙은 꼴 포함)있고, 칩 이름·뜻 풀이·버릇 낱말·입버릇(버릇 자체), 가린 표기, 시간대 낱말, 어느 대화에나 있는 말([CONCRETE_GENERIC], 채움말, 펀치 말)이
     * 아닌 첫 낱말이다. '볼까'(동사꼴), '사람'(흔한 말)은 구체 낱말이 아니다. 따옴표 인용은 보지 않는다. 없으면 null이다.
     * 틀 끝말로 맺는 판정 한 줄·마지막 한 줄이 이 사람만의 대상을 하나 짚게 한다([RoastRules.templateTails]).
     */
    fun concreteWordIn(text: String, rules: RoastRules): String? = concreteWordsIn(text, rules).firstOrNull()

    /** [text]에 든 이 사람 대화의 구체 낱말 전부(나온 순서, 겹침 없음). 뽑는 기준은 [concreteWordIn]과 같다. */
    fun concreteWordsIn(text: String, rules: RoastRules): List<String> {
        val habit = (facts.toList().flatMap { fact -> listOf(fact.chip.label, fact.meaning) + fact.topics } + phraseTokens())
            .flatMap { source -> HANGUL_RUN.findAll(source).map { match -> match.value.take(STEM) }.toList() }.toSet()
        val generic = CONCRETE_GENERIC + rules.cutFillerWords + rules.timeWords +
            rules.slang.punchMarkers.flatMap { marker -> HANGUL_RUN.findAll(marker).map { match -> match.value }.toList() }
        return HANGUL_RUN.findAll(TextProblems.QUOTE.replace(text, SPACE)).map { match -> nounOf(match.value) }
            .filter { noun ->
                noun.length >= STEM && noun.last() !in VERB_ENDINGS && noun !in generic && noun.take(STEM) !in habit &&
                    lines.containsWord(noun, NOUN_PARTICLES)
            }.distinct().toList()
    }

    /**
     * [text]가 서로 다른 말풍선의 구체 낱말을 한 장면으로 엮었을 때 그 낱말 짝('고기국수·축하'). 말풍선 [quote]를 붙였으면 그 말풍선에 없는 구체 낱말이 섞인 것이고,
     * 말풍선이 없으면 구체 낱말 둘 이상이 한 줄에 함께 나온 적이 없는 것이다. 9차 실측에서 고기국수 성공과 축하 자리를 한 장면으로 지어낸 문장을 벌점으로 낮춘다.
     * 고른 말풍선의 앞뒤 창 [window]([contextTextsOf])에 나온 낱말은 같은 장면이라 엮어도 된다(12차: 상대가 받아친 말까지 한 장면이다).
     * 엮지 않았으면 null이다.
     */
    fun joinedFactsIn(text: String, rules: RoastRules, quote: String? = null, window: List<String> = emptyList()): String? {
        val words = concreteWordsIn(text, rules)
        if (quote != null) {
            val bare = quote.replace(SPACE, "")
            val near = window.joinToString(LINE_BREAK).replace(SPACE, "")
            val inQuote = words.filter { word -> word in bare }
            val outside = words.firstOrNull { word -> word !in bare && word !in near }
            return outside?.let { word -> (inQuote.take(1) + word).joinToString(JOINED_SEPARATOR) }?.takeIf { inQuote.isNotEmpty() }
        }
        if (words.size < 2 || lines.sameLineHas(words, NOUN_PARTICLES)) return null
        return words.take(2).joinToString(JOINED_SEPARATOR)
    }

    /**
     * [lineId]번 본인 줄을 보낸 때를 말하는 시간대 낱말(새벽 0~4시, 아침 5~8시, 오전·근무 9~11시, 점심·낮 12~13시, 오후 14~17시, 저녁·퇴근 18~20시, 밤 21시~4시, 주말·평일).
     * 근거 한 줄의 시간대 낱말은 칩 글이나 고른 말풍선을 보낸 때가 받쳐 줄 때만 쓴다([TextProblems.timeClaims]). 보낸 시각을 모르면 빈 목록이다.
     */
    fun timeWordsOfLine(lineId: Int?): List<String> {
        val time = lineId?.let(lineQuotes::lineOf)?.localTime ?: return emptyList()
        val day = if (time.dayOfWeek.value >= SATURDAY) WEEKEND_WORD else WEEKDAY_WORD
        return TIME_BUCKETS.filter { (hours, _) -> time.hour in hours }.flatMap { (_, words) -> words } + day
    }

    /** [lineId]번 본인 줄을 보낸 시(0~23, 한국 시각). 보낸 시각을 모르면 null이다. 근거 한 줄의 시각 말을 받쳐 줄 때 쓴다([ClockPhrase]). */
    fun hourOfLine(lineId: Int?): Int? = lineId?.let(lineQuotes::lineOf)?.localTime?.hour

    /** [lineId]번 줄과 그 앞뒤 창 메시지를 보낸 날(이슈 #260). 근거 한 줄의 `N월 N일`은 이 날만 쓸 수 있다. 줄이 없으면 빈 집합이다. */
    fun sceneDaysOf(lineId: Int?): Set<MonthDay> =
        listOfNotNull(lineId?.let(lineQuotes::lineOf)?.localTime?.let(MonthDay::from)).toSet() + contexts.daysOf(lineId)

    /**
     * 떨어진 근거 카드 [draft]를 지우지 않고 바꿔 끼울 칩 key(13차). 그 카드 종류에 쓸 수 있고, 같은 말풍선(없으면 말풍선 없이 쓰는 칩)에 맞고,
     * 덱이 이미 쓴 칩 [used]가 아니며, 고마워 칩·횟수 적은 칩이 아닌 칩이다. 입버릇 칩을 먼저 본다.
     * 12차 실측에서 '깎인 말과 이유가 같은 버릇' 한 사유로 카드가 통째로 대체 문장이 됐다.
     */
    fun reassignableChips(draft: EvidenceDraft, used: Set<String>): List<String> {
        val kind = draft.kind() ?: return emptyList()
        return facts.toList()
            .filter { fact -> fact.key != draft.chipKey && fact.key !in used && fact.key != ThanksFactSpec.KEY && fact.direction.allows(kind) && !fact.chip.isFewTimes() }
            .filter { fact -> draft.lineId?.let { id -> quoteRuleOf(fact.key) != QuoteRule.NONE && quoteFits(fact.key, id) } ?: (quoteRuleOf(fact.key) == QuoteRule.NONE) }
            .sortedBy { fact -> !fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) }
            .map(RoastFact::key)
    }

    /** 근거 카드가 쓴 줄 [taken] 밖에서 [key] 칩의 말풍선 조건에 맞는 본인 줄. 대표 말이 근거 카드 말풍선을 되풀이하지 않게 할 때 쓴다. 없으면 null이다. */
    fun freshHeroLine(key: String?, taken: Set<Int>, rules: RoastRules? = null): Int? =
        key?.takeIf { chip -> hasFact(chip) && quoteRuleOf(chip) != QuoteRule.NONE }?.let { chip ->
            fittingLines(chip).filter { id -> id !in taken }.minByOrNull { id -> heroRankOf(id, rules) }
        }

    /** 대표 말 줄 [lineId]의 앞세움 순위(작을수록 앞): 밋밋한 인사말([RoastRules.isBlandGreeting])은 뒤로, 긴 말풍선은 짧은 말풍선 뒤로 민다. 같으면 앞 줄이다. */
    private fun heroRankOf(lineId: Int, rules: RoastRules?): Int {
        val quote = quoteOf(lineId).orEmpty()
        val bland = if (rules?.isBlandGreeting(quote) == true) BLAND_HERO_RANK else 0
        return bland + if (quote.length > SHORT_HERO_LENGTH) 1 else 0
    }

    /**
     * 말풍선을 붙여 실제로 놓을 수 있는 칩으로 센 방향별 칩 수. 이유·살아남은 말은 말풍선이 있어야 하므로 좋은 쪽 칩은 말풍선 없이 쓰는 칩이거나 맞는 본인 줄이 있을 때만,
     * 좋은 쪽·나쁜 쪽·어느 쪽이든 같은 버릇 묶음([RoastFact.topic])은 한 번만 센다(같은 편 카드끼리 같은 이야기를 막는 검사와 같은 기준). 어느 쪽으로도 쓰는 칩이 이유에 놓일 수 없으면
     * 깎인 말(말풍선 없어도 된다) 몫으로 세고, 이미 센 묶음의 어느 쪽 칩은 더 세지 않는다.
     * 슬롯을 이 수로 줄여 작가가 같은 chip_key나 같은 버릇을 두 번 고르게 몰리지 않게 한다.
     */
    fun placeableSupply(): ChipSupply {
        val evidence = facts.toList().filter { fact -> fact.direction.isEvidence() }
        val placeable = { fact: RoastFact -> quoteRuleOf(fact.key) == QuoteRule.NONE || fittingLines(fact.key).isNotEmpty() }
        val good = evidence.filter { fact -> fact.direction == ChipDirection.GOOD && placeable(fact) }.map(RoastFact::topic).toSet()
        val (open, cutOnly) = evidence.filter { fact -> fact.direction == ChipDirection.EITHER }.partition(placeable)
        val bad = (evidence.filter { fact -> fact.direction == ChipDirection.BAD } + cutOnly).map(RoastFact::topic).toSet()
        val either = open.map(RoastFact::topic).toSet() - good - bad
        return ChipSupply(good.size, bad.size, either.size)
    }

    /**
     * 컷과 1점 안으로 붙었을 때 작가에게 주는 말("컷 바로 위 0.13점 차"). 아슬아슬함을 판정 한 줄·결론에 살리게 한다. 1점 이상 떨어졌으면 null이다.
     */
    fun nearMiss(): String? {
        val distance = verdict.cutDistanceHundredths()
        if (abs(distance) >= NEAR_MISS_HUNDREDTHS) return null
        val side = if (verdict.passed) NEAR_ABOVE else NEAR_BELOW
        return side + verdict.cutDistanceText().drop(1) + NEAR_SUFFIX
    }

    /** [text]에 쓴 다른 구간의 표현. 없으면 null이다. */
    fun foreignMarkIn(text: String): String? = foreignMarks.foundIn(text)

    /** [text]가 그대로 베낀 예시 문장인지. */
    fun isExample(text: String): Boolean = text in examples

    /** [text]가 컷과 [CLOSE_HUNDREDTHS] 안으로 붙은 사람만 쓸 수 있는 아슬아슬하다는 말(턱걸이 등)을 썼는데 점수가 그만큼 붙지 않았을 때 그 말. 없으면 null이다. */
    fun farNearMissIn(text: String, rules: RoastRules): String? =
        rules.nearMissWordIn(text)?.takeIf { abs(verdict.cutDistanceHundredths()) >= CLOSE_HUNDREDTHS }

    /** 칭호 [title]에 쓴 이 사람 구간의 이름('명단 실종자'의 명단 실종). 없으면 null이다. */
    fun bandNameIn(title: String): String? = foreignMarks.ownNameIn(title)

    /** 고마워 칩이 있거나 고맙다는 말이 한 번도 없을 때 [text]에 쓴 고맙다는 말. 고마워 0번이 판정 한 줄을 이끌지 못하게 한다. 그렇지 않거나 말이 없으면 null이다. */
    fun thanksWordIn(text: String): String? {
        if (!hasFact(ThanksFactSpec.KEY) && !thanksZero) return null
        val bare = TextProblems.QUOTE.replace(text, "")
        return thanksWords.firstOrNull { word -> word in bare }
    }

    /** 입버릇 낱말(칩 입버릇과 인용 후보). 판정 한 줄의 판정 자리를 입버릇 하나로 채웠는지 볼 때 쓴다. */
    fun phraseTokens(): Set<String> = (facts.phrases() + quotes.toList()).toSet()

    /** [key] 칩 후보의 방향. 칩 후보가 아니면 null이다. */
    fun directionOf(key: String): ChipDirection? = facts.find(key)?.direction

    /** [key] 칩 후보를 [kind] 근거 카드로 쓸 때의 영역 태그용 항목 점수 key([RoastFact.dimensionFor]). 없으면 null이다. */
    fun dimensionOf(key: String, kind: EvidenceKind): String? = facts.find(key)?.dimensionFor(kind)

    /** [key] 칩이 말하는 버릇([RoastFact.topic]). 칩 후보가 아니면 key 그대로다. 깎인 말과 살아남은 말이 같은 버릇을 쓰는지 견줄 때 쓴다. */
    fun topicOf(key: String): String = facts.find(key)?.topic() ?: key

    /**
     * 본인 말풍선을 붙여 깎인 말로 써야 하는 입버릇 칩 key. 깎인 말 자리가 있을 때, 깎인 말에 쓸 수 있는 입버릇 칩(나쁜 쪽 먼저, 다음은 어느 쪽으로도 쓰는 것) 가운데
     * 그 입버릇이 든 본인 줄이 있는 첫 칩이다. 깎인 말 가운데 한 장은 이 칩처럼 본인 말을 띄워야 한다('빨리 대답좀'에 '빨리' 칩). 없으면 null이다.
     * 몇 번 안 친 입버릇([RoastChip.isFewTimes])은 깎으면 억울한 놀림이라 고르지 않는다(9차 실측 ''헐' 아껴 썼는데 그게 걸림').
     */
    fun quoteCutKey(): String? {
        if (slots.cut == 0) return null
        return facts.toList()
            .filter { fact -> fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) && fact.direction.allows(EvidenceKind.CUT) && !fact.chip.isFewTimes() }
            .sortedBy { fact -> fact.direction != ChipDirection.BAD }
            .firstOrNull { fact -> lineQuotes.usableIds().any { lineId -> quoteFits(fact.key, lineId) } }?.key
    }

    /**
     * 대표 사실 칩 key. 근거 카드나 결론 대표 칩 가운데 한 곳에 써야 한다. 남들보다 가장 크게 튀는 입버릇([RoastFacts.topPhrase], '노답' 남들의 34배)을 먼저,
     * 놓을 수 없으면 가장 튀는 근거용 사실([RoastFacts.signature])을 대표로 정한다. 선물·석탄 덱 모두 이 사람을 가장 잘 말하는 본인 말을 잃지 않게 한다.
     * 작가가 실제로 놓을 수 있는 칩일 때만 대표다([isPlaceable]). 놓을 수 없으면 작가가 통과할 길이 없어 null이다.
     */
    fun signatureKey(): String? =
        (listOfNotNull(facts.topPhrase(), facts.signature())).firstOrNull(::isPlaceable)?.key

    /**
     * [fact]를 작가가 근거 카드나 대표로 놓을 수 있는지: 말풍선 없이 쓰는 칩이거나, 그 칩의 말풍선 조건에 맞는 본인 줄이 있거나, 깎인 말에 쓸 수 있고 쓸 수 있는 깎인 말 자리가 남는 칩이다.
     * 본인 말 입버릇 칩([quoteCutKey])이 있으면 마지막 깎인 말 자리는 그 칩 몫이라, 깎인 말이 두 장 이상이거나 바로 그 칩일 때만 깎인 말로 놓을 수 있다.
     */
    private fun isPlaceable(fact: RoastFact): Boolean {
        val quoteless = quoteRuleOf(fact.key) == QuoteRule.NONE
        val fitting = lineQuotes.usableIds().any { lineId -> quoteFits(fact.key, lineId) }
        val cuttable = fact.direction.allows(EvidenceKind.CUT) && hasCutSlotFor(fact.key)
        return quoteless || fitting || cuttable
    }

    /** [key] 칩을 근거 카드로 놓을 자리가 있는지. 칩 방향이 허용하는 종류의 슬롯이 하나라도 있어야 한다. */
    fun hasSlotFor(key: String): Boolean {
        val direction = directionOf(key) ?: return false
        return EvidenceKind.entries.any { kind -> slots.countOf(kind) > 0 && direction.allows(kind) }
    }

    /** [key] 칩이 쓸 수 있는 깎인 말 자리가 있는지. 본인 말 입버릇 칩이 마지막 자리를 맡으면 그 칩이거나 자리가 둘 이상이어야 한다. */
    private fun hasCutSlotFor(key: String): Boolean {
        val quoteCut = quoteCutKey()
        return if (quoteCut == null || quoteCut == key) slots.cut > 0 else slots.cut > 1
    }

    /**
     * 결론 대표로 띄울 본인 말 칩. 덱에 본인 말풍선이 있으면 대표는 통계가 아니라 가장 센 본인 말과 그 칩이어야 한다.
     * 짧은 답이 잦은 사람([shortReplier])이나 말수 적은 사람([quiet])은 짧은 말풍선 칩을 먼저 본다(12차: quietish의 대표가 네 번뿐인 '축하'였다). 횟수 적은 칩([RoastChip.isFewTimes])은 대표가 되지 않는다.
     * 그다음 후보 순서는 대표 사실 칩([signatureKey], 작가 입력의 signature_chip_key와 같은 칩), 가장 튀는 근거용 사실, 판정 쪽(선물이면 이유, 석탄이면 깎인 말)에 쓸 수 있는 입버릇 칩(횟수 많은 순), 나머지 입버릇 칩, 말풍선 조건이 있는 지표 칩이다.
     * 그 칩의 말풍선 조건에 맞는 본인 줄이 있는 첫 칩이고, 고마워 칩은 빼며, 그런 칩이 없으면 null이다(이때만 통계 칩 대표를 허용한다).
     * 대표 사실 칩에 맞는 줄이 있으면 hero_quote_chip_key와 signature_chip_key가 같은 칩이라, 대표를 그 칩으로 고르면 두 요구를 함께 지킨다.
     * 9차 실측에서 둘이 다른 칩('노답'과 '뭐임')을 가리켜 대표가 세 번 다 떨어졌다.
     */
    fun heroKey(): String? {
        val side = if (verdict.passed) EvidenceKind.REASON else EvidenceKind.CUT
        val phrases = facts.toList().filter { fact -> fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) }.sortedByDescending { fact -> fact.chip.count() ?: 0 }
        val shortFirst = listOfNotNull(facts.find(SHORT_RATIO_KEY)?.takeIf { shortReplier || quiet })
        val ordered = shortFirst + listOfNotNull(signatureKey()?.let(facts::find), facts.signature()) + phrases.filter { fact -> fact.direction.allows(side) } + phrases + facts.toList()
        return ordered.asSequence().filterNot { fact -> fact.chip.isFewTimes() }.map(RoastFact::key).distinct()
            .filter { key -> key != ThanksFactSpec.KEY && quoteRuleOf(key) != QuoteRule.NONE }
            .firstOrNull { key -> lineQuotes.usableIds().any { lineId -> quoteFits(key, lineId) } }
    }

    /**
     * 근거 카드가 쓴 줄 [taken] 밖에 대표로 쓸 수 있는 본인 줄이 남았는지. 대표로 쓸 수 있는 칩은 말풍선 조건이 있고 고마워 칩이 아닌 칩이며,
     * 본인 말 대표 칩([heroKey])이 입버릇 칩이면 입버릇 칩만이다(대표는 입버릇 칩이어야 하므로). 그 칩의 말풍선 조건에 맞는 다른 줄이 없으면 거짓이라,
     * 짧은 덱이 하나뿐인 입버릇 줄을 근거 카드와 대표에 함께 써도 된다. 대표를 고를 수 없어 결론이 끝내 떨어지던 막힘을 막는다.
     */
    fun hasFreeHeroLine(taken: Set<Int>): Boolean {
        val phraseOnly = heroKey()?.startsWith(PhraseFactSpec.KEY_PREFIX) == true
        val keys = facts.keys().filter { key ->
            key != ThanksFactSpec.KEY && quoteRuleOf(key) != QuoteRule.NONE && (!phraseOnly || key.startsWith(PhraseFactSpec.KEY_PREFIX))
        }
        return lineQuotes.usableIds().any { lineId -> lineId !in taken && keys.any { key -> quoteFits(key, lineId) } }
    }

    /**
     * 카드 하나(칩 [key], 말풍선 [quote])와 반대편 카드(칩 [otherKey], 말풍선 [otherQuote])가 같은 버릇을 말하는지.
     * 같은 버릇([topicOf])이거나, 한쪽 입버릇 칩의 입버릇이 다른 쪽 말풍선에 들어 있으면 같은 버릇이다.
     * '언제 가능?'을 이유로 칭찬하고 '가능' 칩을 깎인 말로 쓰는 것처럼 한 버릇을 칭찬하고 깎지 않게 한다.
     */
    fun sharesHabit(key: String, quote: String?, otherKey: String, otherQuote: String?): Boolean =
        topicOf(key) == topicOf(otherKey) ||
            (otherQuote != null && phraseOf(key) != null && quoteHasPhrase(key, otherQuote)) ||
            (quote != null && phraseOf(otherKey) != null && quoteHasPhrase(otherKey, quote))

    /** 작가 사용자 메시지 본문(JSON 한 줄). 테스트·실측 도구에서도 이 함수로 입력을 만든다. */
    fun inputText(objectMapper: ObjectMapper, rewrite: RoastRewrite? = null): String = objectMapper.writeValueAsString(input(rewrite))

    fun hasFact(key: String): Boolean = facts.find(key) != null

    /**
     * [key] 칩 후보의 칩 이름, 뜻 풀이, 버릇 낱말([RoastFact.topics]). 일반론 검사의 근거로 쓴다(고마워 칩 뜻 풀이는 고맙다·감사 같은 변형을 든다).
     * 버릇 낱말이 있어 한 줄이 칩 글자를 그대로 옮기지 않고 뜻으로 말해도 통과한다. 없으면 빈 목록이다.
     */
    fun chipTextsOf(key: String): List<String> = facts.find(key)?.let { fact -> listOf(fact.chip.label, fact.meaning) + fact.topics }.orEmpty()

    /**
     * [key] 칩이 말하는 시간대 글(칩 이름, 칩 값, 버릇 낱말). 근거 한 줄의 시간대 낱말은 이 글이나 고른 말풍선에 있어야 한다.
     * 칩 후보가 아니면 빈 목록이다.
     */
    fun chipTimeTextsOf(key: String): List<String> = facts.find(key)?.let { fact -> listOf(fact.chip.label, fact.chip.value) + fact.topics }.orEmpty()

    /** [key] 칩이 칩 이름을 그대로 옮기면 칩 되풀이가 되는 지표 칩인지(입버릇·고마워 칩이 아니고, 이름이 버릇 낱말에 들지 않는다). */
    fun isRestatable(key: String): Boolean {
        val fact = facts.find(key) ?: return false
        return !key.startsWith(PhraseFactSpec.KEY_PREFIX) && key != ThanksFactSpec.KEY && fact.chip.label !in fact.topics
    }

    /** [key]가 입버릇 칩 후보면 그 입버릇 표기. 입버릇 칩이 아니거나 후보가 없으면 null이다. */
    fun phraseOf(key: String): String? = chipOf(key)?.takeIf { key.startsWith(PhraseFactSpec.KEY_PREFIX) }?.quotedPhrase()

    /**
     * 말풍선 표시 [quote]에 [key] 입버릇 칩의 입버릇이 있는지. 칩에 찍힌 표기(끝 물음표·물결표·마침표와 띄어쓰기는 뗀다)가 말풍선에 글자 그대로 보여야 한다.
     * '했어?' 칩에 '이거 누가 했냐'처럼 같은 사전 묶음의 다른 꼴만 든 말풍선은 칩과 말풍선이 다른 글자를 보여 줘 맞지 않는 것으로 본다.
     * 사전에 있는 입버릇이면 칩 횟수를 센 사전 표면형으로도 한 번 이상 세져야 한다. 입버릇 칩이 아니면 참이다.
     */
    fun quoteHasPhrase(key: String, quote: String): Boolean {
        val display = phraseOf(key) ?: return true
        val shown = PHRASE_TAIL.replace(display, "").replace(SPACE, "")
        val visible = (shown.ifEmpty { display.replace(SPACE, "") }) in quote.replace(SPACE, "")
        if (visible && isTrailingVerb(shown, quote)) return false
        val entry = phrases.find(key.removePrefix(PhraseFactSpec.KEY_PREFIX)) ?: return visible
        return visible && entry.countIn(quote) > 0
    }

    /**
     * [key] 칩 후보의 말풍선 조건. 칩 후보가 아니면 말풍선 없이 쓰는 [QuoteRule.NONE]이다.
     * 피크타임 조건인데 가장 바쁜 시를 모르면(조서 집계 없음) 맞는 말풍선을 가릴 수 없어 [QuoteRule.NONE]으로 본다.
     * 새벽·짧은 말풍선 칩([OPTIONAL_QUOTE_RULES])은 조건에 맞는 본인 줄이 하나도 없으면 예전처럼 말풍선 없이 칩만 쓴다([QuoteRule.NONE]).
     */
    fun quoteRuleOf(key: String): QuoteRule {
        val rule = facts.find(key)?.quoteRule ?: return QuoteRule.NONE
        val unfit = rule in OPTIONAL_QUOTE_RULES && candidateIdsFor(rule).none { lineId -> lineQuotes.lineOf(lineId)?.let { line -> fitsRule(key, rule, line) } == true }
        return if ((rule == QuoteRule.PEAK_HOUR && peakHour == null) || unfit) QuoteRule.NONE else rule
    }

    /**
     * [lineId]번 말풍선이 [key] 칩의 말풍선 조건([QuoteRule])에 맞는지. 입버릇 칩은 [quoteHasPhrase]로 본다.
     * 보낸 본인 줄이 아니면 거짓이다. 칩과 말풍선이 다른 이야기를 하지 않게 한다('언제 가능?'에 피크타임 칩).
     */
    fun quoteFits(key: String, lineId: Int): Boolean {
        val quote = lineQuotes.lineOf(lineId) ?: return false
        val rule = quoteRuleOf(key)
        return if (rule == QuoteRule.PHRASE) quoteHasPhrase(key, quote.text) else fitsRule(key, rule, quote)
    }

    /** [key] 칩이 적은 쪽이면 적은 쪽 조건([QuoteRule.acceptsLow], 16차), 아니면 [QuoteRule.accepts]로 [quote]를 본다. */
    private fun fitsRule(key: String, rule: QuoteRule, quote: LineQuote): Boolean =
        if (facts.find(key)?.low == true) rule.acceptsLow(quote, peakHour, kinds) else rule.accepts(quote, peakHour, kinds)

    /** [key] 칩의 말풍선 조건에 맞는 근거로 쓸 만한 본인 줄 번호(보낸 순서). 대표 말을 맞는 줄로 바꿔 끼울 때 쓴다. */
    fun fittingLines(key: String): List<Int> = candidateIdsFor(quoteRuleOf(key)).filter { lineId -> quoteFits(key, lineId) }

    /**
     * 말풍선 조건 [rule]의 칩에 붙일 수 있는 줄 후보. 짧은 말풍선 칩([QuoteRule.SHORT])은 짧게 끊은 답 자체가 버릇이라 한글 네 음절보다 짧은 줄([LineQuotes.shortIds])도 본다(13차).
     * 그 밖의 칩은 근거로 쓸 만한 줄([LineQuotes.usableIds])이다.
     */
    private fun candidateIdsFor(rule: QuoteRule): List<Int> =
        if (rule == QuoteRule.SHORT) (lineQuotes.usableIds() + lineQuotes.shortIds()).sorted() else lineQuotes.usableIds()

    /**
     * 말풍선(line_id)을 붙여 써야 하는 근거 카드 수(19판). 근거 카드에 쓸 수 있고 맞는 본인 줄이 있는 칩의 버릇 묶음 수, 근거 카드 수, [MIN_QUOTED_CARDS] 가운데 작은 값이다.
     * 13차 실측에서 말수 적은 사람과 컷 아래 덱이 말풍선 없는 통계 칩만 골라 인용 카드가 0장이었고 대체 문장이 많았다. 하나도 없으면 null이라 싣지 않는다.
     */
    fun minQuotedCards(): Int? {
        val quotable = facts.toList()
            .filter { fact -> fact.direction.isEvidence() && quoteRuleOf(fact.key) != QuoteRule.NONE && fittingLines(fact.key).isNotEmpty() }
            .map(RoastFact::topic).toSet().size
        return minOf(MIN_QUOTED_CARDS, slots.total(), quotable).takeIf { count -> count > 0 }
    }

    /**
     * [text]가 숫자·기록 카드에 이미 찍힌 수를 되풀이하면 그 수(19판, [StatCardHints.restatedNumberIn]). 고른 줄 [lineId]의 말풍선과 앞뒤 창에 그대로 있는 수,
     * 근거 카드 제 칩 [chipKey]가 기록 카드에 없는 칩이면 그 칩 값은 장면의 사실이라 보지 않는다.
     */
    fun restatedStatNumberIn(text: String, lineId: Int? = null, chipKey: String? = null): String? {
        val ownChip = chipKey?.takeUnless(::isOnStatCard)?.let(::chipOf)?.value
        return statCards.restatedNumberIn(text, listOfNotNull(lineId?.let(::quoteOf), ownChip) + contexts.textsOf(lineId))
    }

    /** 칩 [key]의 지표(또는 칩 글자)가 숫자·기록 카드에 이미 찍혔는지([StatCardHints.covers], 19판). */
    fun isOnStatCard(key: String): Boolean = statCards.covers(key, chipOf(key))

    /** 숫자·기록 카드에 찍힐 글. 캐릭터 한 줄의 숫자·근거 낱말 근거다(19판). */
    fun statTexts(): List<String> = statCards.texts()

    /** 말수 적은 사람인지(본인 글 메시지가 적다). 작가 입력에 싣는다(13차). */
    private fun quietFlag(): Boolean? = true.takeIf { quiet }

    /**
     * 첫 응답의 필드별 후보 [candidates]로 만든 편집 요청([RoastEditRequest], 17판). 필드마다 편집에 넘길 만한 후보([FieldCandidates.editable])만 싣고, 그런 후보가 없는 필드는 뺀다.
     * 21판부터 기계적 사유로만 떨어진 후보도 그 사유([EditOption.repair])와 함께 싣고, 근거 카드에는 헷갈리는 짧은 말 풀이(glosses)를 싣는다.
     * 작가가 캐릭터 한 줄을 비워 왔으면 후보 없이 fill 표시로 실어 편집이 새로 쓰게 한다.
     * 근거 카드는 칩 이름, 가린 말풍선, 그 앞뒤 창을, 결론은 대표 칩 이름과 대표 말풍선(응답 [conclusion]의 것)을 싣는다. 대화 전문은 싣지 않는다.
     * 맡길 필드가 하나도 없으면 null이다(편집을 부르지 않는다).
     */
    fun editRequest(candidates: List<FieldCandidates>, conclusion: ConclusionDraft): RoastEditRequest? {
        val angles = angles()
        val fields = candidates.mapNotNull { field ->
            val options = field.editable().mapIndexed { index, candidate ->
                EditOption(
                    index, RoastEditRequest.angleOf(candidate.position, angles.of(field.field) != null), candidate.text, candidate.softHeads(), candidate.fixWord(),
                    candidate.repairs().takeUnless { candidate.passes() }.orEmpty(),
                )
            }
            val fill = field.field == ConclusionDraft.PERSONA_FIELD && field.candidates.isEmpty()
            options.takeIf { listed -> listed.isNotEmpty() || fill }?.let {
                EditField(
                    field.field, field.chipKey?.let(::chipOf)?.label, field.lineId?.let(::quoteOf),
                    field.lineId?.let { id -> contexts.sceneInput(listOf(id))[id.toString()] }.orEmpty(), angles.frameOf(field.field), options, hooksOf(field.lineId),
                    flipOf(field.lineId), contexts.glossesOf(field.lineId), true.takeIf { fill },
                )
            }
        }
        if (fields.isEmpty()) return null
        val heroChip = conclusion.heroChipKey?.takeIf(::hasFact)?.let(::chipOf)?.label
        return RoastEditRequest(
            RoastEditRequest.TASK, verdict.key(), verdictWords(), chatType(), heroChip, conclusion.heroLineId?.let(::quoteOf), ConclusionDraft.RANK_SLOT, fields,
            finalShapeTemplate(), contradictions(),
        )
    }

    /**
     * 빈 필드 [fields]만 맡기는 좁은 고쳐 쓰기 요청([RoastRepair]). 필드들이 쓸 칩 [chips]와 그 칩에 맞는 줄 본문을 한 번만 싣고, 받아 둔 문장 [kept]를 싣고, 결론·판정 한 줄이 짚을 장면으로 받아 둔 카드와 대표 칩의 말풍선을 [MAX_SCENES]개까지 싣는다.
     * 첫 호출과 같은 앞뒤 창(칩에 맞는 줄, [MAX_CONTEXT_LINES]줄까지), 판정 말, 이 덱의 밈 틀 힌트도 싣는다(12차: 고쳐 쓰기 응답이 창 없이 장면을 지어내지 않게 한다).
     */
    fun repair(fields: List<RepairField>, chips: List<RepairChip>, kept: RoastKept): RoastRepair = RoastRepair(
        REPAIR_TASK, verdict.key(), verdict.grade().name, verdict.grade().temperature, foreignMarks.toList(), quotes, fields, chips,
        chips.flatMap(RepairChip::lineIds).distinct().mapNotNull { id -> quoteOf(id)?.let { text -> RepairLine(id, text) } }, kept,
        scenesFor(kept), facts.habitTexts().distinct(), chatType(), signatureKey(), heroKey(), slang.hints().keys.toList(),
        contexts.sceneInput(chips.flatMap(RepairChip::lineIds).distinct().take(MAX_CONTEXT_LINES)), verdictWords(), angles(),
    )

    /**
     * 고쳐 쓰기 요청의 칩 후보. [kind]가 있으면 그 종류에 쓸 수 있는 칩, 없으면(대표) 고마워 칩을 뺀 칩이다. 받아 둔 칩 [usedChips]는 빼고,
     * 칩마다 그 칩 말풍선 조건에 맞으면서 받아 둔 줄 [usedLines]가 아닌 본인 줄만 싣는다. 말풍선이 필요한 칩인데 맞는 줄이 없으면 뺀다.
     */
    fun repairChips(kind: EvidenceKind?, usedChips: Set<String>, usedLines: Set<Int>): List<RepairChip> = facts.toList()
        .filter { fact -> fact.key !in usedChips && (if (kind == null) fact.key != ThanksFactSpec.KEY else fact.direction.allows(kind)) }
        .map { fact ->
            val lines = quoteLinesOf(fact.key).filterNot(usedLines::contains).take(MAX_REPAIR_LINES)
            RepairChip(fact.key, fact.chip.label, fact.direction.kindKeys() ?: EvidenceKind.entries.map(EvidenceKind::key), lines, true.takeIf { fact.chip.isLowCount() })
        }
        .filter { chip -> chip.lineIds.isNotEmpty() || quoteRuleOf(chip.chipKey) == QuoteRule.NONE }

    /** 고쳐 쓰기 요청에 싣는 장면: 받아 둔 카드·대표 말풍선, 모자라면 대표 칩([heroKey], 없으면 대표 사실 칩)의 맞는 줄. */
    private fun scenesFor(kept: RoastKept): List<String> {
        val keptLines = kept.evidence.mapNotNull(KeptCard::lineId) + listOfNotNull(kept.heroLineId)
        val heroLines = (heroKey() ?: signatureKey())?.let(::quoteLinesOf).orEmpty()
        return (keptLines + heroLines).distinct().take(MAX_SCENES).mapNotNull(::quoteOf)
    }

    /**
     * [key] 칩 카드에 붙여도 되는 본인 줄 번호. 훅 표시 무게(13차)와 다른 사람 반응 점수(22판, [LineHooks.reactionOf])를 더한 값이 큰 줄을 앞세우고, 같으면 보낸 순서다.
     * 말풍선 없이 쓰는 칩이면 빈 목록이다. 작가 입력 칩 후보에 싣는다([RoastChipHints.withLines]).
     */
    fun quoteLinesOf(key: String): List<Int> =
        if (quoteRuleOf(key) == QuoteRule.NONE) emptyList() else fittingLines(key).sortedByDescending { id -> hookLines().weightOf(id) + hookLines().reactionOf(id) }

    /** 근거로 고를 수 있는(말풍선이 넉넉한) 본인 줄 수. */
    fun usableLineCount(): Int = lineQuotes.usableCount()

    /**
     * 판정 한 줄 [verdictLine]과 펀치가 겹치지 않는 대체 마지막 한 줄. [plain]이면 유행어 없는 문장만 고른다. 틀 빈칸은 이 사람 버릇 이름 [habit],
     * 입버릇 표기 [phrase], 칭호 [title]로 채운다([PunchTemplates.fallbackFor]). 후보가 없으면 null이다.
     */
    fun punchFallback(verdictLine: String, plain: Boolean, rules: RoastRules, habit: String? = null, phrase: String? = null, title: String? = null): String? =
        punches.fallbackFor(verdictLine, plain, rules, habit, phrase, title)

    /** [key] 칩 후보의 서버 칩 값. 없으면 null이다. */
    fun chipOf(key: String): RoastChip? = facts.find(key)?.chip

    /** [lineId]번 본인 줄의 말풍선 표시. 작가에게 보낸 본인 줄이 아니면 null이다. 상대 줄은 보내지 않으므로 늘 null이다. */
    fun quoteOf(lineId: Int): String? = lineQuotes.find(lineId)

    /**
     * 칩 후보로 만든 대체 카드. 작가 근거가 검증을 끝내 통과하지 못한 자리에 쓴다. 이미 받은 근거 [kept]가 있으면
     * 통계 카드 슬롯 수에서 그 수를 뺀 만큼만, [kept]가 쓰지 않은 칩으로 만든다. 고마워 칩은 다른 깎인 말 칩이 모자랄 때만 맨 뒤에 쓴다.
     * 짧은 덱이면 받아 둔 결론 대표 말 줄 [heroLines]도 쓴 줄로 본다(대표 말풍선이 근거 카드에 다시 뜨지 않게 한다).
     * 본인 말풍선을 붙일 수 있는 칩(좋은 버릇의 본인 말 등)을 통계 칩보다 먼저 쓰고, 그런 카드에는 아직 쓰지 않은 본인 말풍선을 붙인다
     * ('고마워' 75번만 띄우지 않고 고맙다는 본인 말을 함께 띄운다). 다른 카드가 이미 말한 버릇은 다시 쓰지 않고, 반대편 카드와 버릇이 겹치는 칩·말풍선도 쓰지 않는다.
     * 입버릇 칩인데 붙일 본인 말풍선이 남지 않았으면 그 카드는 싣지 않는다([isBareQuotableChip]). ''ㄱㄱ' 입버릇이 방을 데웠다'처럼 말풍선 없는 입버릇 카드는 근거가 얇다.
     */
    fun fallbackEvidence(fallback: RoastFallback, kept: RoastEvidences = RoastEvidences.EMPTY, heroLines: Set<Int> = emptySet()): RoastEvidences {
        val reserved = heroLines.takeIf { slots.total() <= RoastEvidences.MIN_CARDS }.orEmpty()
        val quoted = quotedCutFallback(fallback, kept, reserved)
        val taken = if (quoted == null) kept else RoastEvidences(kept.toList() + quoted)
        val quotable = facts.keys().filter { key -> key != ThanksFactSpec.KEY && freeLineFor(key, taken.toList(), reserved = reserved) != null }.toSet()
        val stats = facts.chipFacts().fallbackEvidence(statSlots.remainingAfter(taken), fallback, taken, seed, quotable, avoidsRoom()) { fact, card ->
            sharesHabit(fact.key, null, card.chipKey, card.quote)
        }
        val withQuotes = stats.toList().fold(emptyList<RoastEvidence>()) { cards, card ->
            val lineId = freeLineFor(card.chipKey, taken.toList() + cards, card.kind, reserved)
            when {
                lineId != null -> cards + card.copy(lineId = lineId, quote = quoteOf(lineId))
                isBareQuotableChip(card.chipKey) -> cards
                else -> cards + card
            }
        }
        return if (quoted == null) RoastEvidences(withQuotes) else RoastEvidences(withQuotes).withFirst(quoted)
    }

    /**
     * 착한 짓·나쁜 짓 한쪽이 덱에서 비면 채울 서버 카드 후보([RoastChipFacts.sideSpares]). 덱 카드 [taken]이 쓰지 않은 칩으로 만들고,
     * 칩에 맞는 아직 쓰지 않은 본인 줄이 있으면 말풍선과 보낸 시각을 붙인다(없으면 말풍선 없이 칩만이다).
     */
    fun sideSpares(fallback: RoastFallback, taken: RoastEvidences): RoastEvidences {
        val quotable = facts.keys().filter { key -> key != ThanksFactSpec.KEY && freeLineFor(key, taken.toList()) != null }.toSet()
        val spares = facts.chipFacts().sideSpares(verdict.passed, fallback, taken, seed, quotable, avoidsRoom()) { fact, card ->
            sharesHabit(fact.key, null, card.chipKey, card.quote)
        }
        val quotedCards = spares.toList().fold(emptyList<RoastEvidence>()) { cards, card ->
            val lineId = freeLineFor(card.chipKey, taken.toList() + cards, card.kind)
            cards + (lineId?.let { found -> card.copy(lineId = found, quote = quoteOf(found)) } ?: card)
        }
        return RoastEvidences(quotedCards).withSentAt(::reportSentAtOf)
    }

    /**
     * 말풍선을 붙인 대체 카드의 한 줄을 그 말풍선의 구체 낱말로 쓴 덱([RoastFallback.quotedLineOf]). 구체 낱말이 없거나 맞는 틀이 없으면 그 카드는 그대로다.
     * 작가 카드와 말풍선 없는 카드는 건드리지 않는다. 낱말과 틀 자리가 사람마다 달라 덱끼리 같은 대체 문장이 덜 찍힌다.
     * 낱말을 넣은 문장은 떨어뜨리는 검증 사유가 없을 때만 쓴다([isSafeLine]).
     */
    fun withQuoteWords(cards: RoastEvidences, fallback: RoastFallback, rules: RoastRules): RoastEvidences {
        val all = cards.toList()
        return RoastEvidences(
            all.mapIndexed { index, card ->
                val word = card.quote?.takeIf { card.source == RoastSource.FALLBACK }?.let { quote -> quoteWordOf(quote, rules) }
                val others = all.filterIndexed { other, _ -> other != index }.map(RoastEvidence::line)
                word?.let { found -> fallback.quotedLineOf(card.kind, found, seed + index, others) { line -> isSafeLine(line, rules) } }
                    ?.let { line -> card.copy(line = line) } ?: card
            },
        )
    }

    /** 대체 근거 한 줄 [line]에 떨어뜨리는 검증 사유([RoastSeverity.HARD], 숫자·이름·가린 낱말·말풍선 베끼기 등)가 없는지. 말풍선 낱말을 넣은 대체 문장을 싣기 전에 본다. */
    private fun isSafeLine(line: String, rules: RoastRules): Boolean = TextProblems.of(line, RoastTextKind.EVIDENCE_LINE, this, rules).toList().none(RoastSeverity::isHard)

    /** 말풍선 표시 [quote]의 첫 구체 낱말 가운데 틀 빈칸에 넣을 수 있는 깨끗한 명사([RoastFallback.isCleanSlotWord]). 말줄임표로 잘린 끝 낱말은 보지 않는다. 없으면 null이다. */
    private fun quoteWordOf(quote: String, rules: RoastRules): String? {
        val whole = if (quote.endsWith(ELLIPSIS)) quote.removeSuffix(ELLIPSIS).substringBeforeLast(SPACE, "") else quote
        return concreteWordsIn(whole, rules).firstOrNull { word -> word.length <= MAX_QUOTE_WORD && RoastFallback.isCleanSlotWord(word) }
    }

    /**
     * 덱에 실을 근거 카드 [cards]를 마무리한다. 선물 덱의 깎인 말이 항목 점수 카드뿐이면 입버릇 칩 카드로 바꾸고([withPhraseCut]),
     * 대표 입버릇([signatureKey])이 근거 카드에도 작가 대표 칩 [heroChip]에도 없으면 대체 카드 한 장을 그 칩 카드로 바꾸며([withSignature]),
     * 말풍선 없는 카드에 칩 조건에 맞는 아직 안 쓴 본인 줄을 붙인다([withQuotes]). 작가 대표 말 줄 [heroLine]은 되도록 쓰지 않는다.
     * 선물 덱의 깎인 말이 말풍선 없는 항목 점수 카드뿐이면 다른 버릇 칩 카드로 바꾸거나 뺀다([withoutBareDimensionCut]).
     * 8차 실측에서 '노답'(남들의 34배)이 덱에서 빠지고, 두 덱에 같은 항목 점수 깎인 말이 찍히고, 근거 카드 넷이 말풍선 없이 나간 것을 고친다.
     */
    fun finishedDeck(cards: RoastEvidences, fallback: RoastFallback, heroLine: Int? = null, heroChip: String? = null): RoastEvidences {
        val reserved = setOfNotNull(heroLine)
        val deck = withQuotes(withSignature(withoutBareDimensionCut(withPhraseCut(cards, fallback, reserved), fallback, reserved), fallback, reserved, heroChip), reserved)
        return withNitpickCut(deck, fallback, reserved)
    }

    /**
     * 깎인 말이 한 장도 없는 선물 덱에 '굳이 하나 꼽자면' 깎인 말([nitpickCard]) 한 장을 더한 덱(13차). 근거로 놓을 수 있는 버릇 묶음이 [NITPICK_MIN_TOPICS]개 이상일 때만 더하고,
     * 붙일 칩·줄이 없으면 그대로다. 12차 실측 선물 덱 둘이 이유 카드 두 장으로만 나가 놀림이 하나도 없었다.
     */
    private fun withNitpickCut(cards: RoastEvidences, fallback: RoastFallback, reserved: Set<Int>): RoastEvidences {
        if (!verdict.passed || cards.countOf(EvidenceKind.CUT) > 0 || placeableTopicCount() < NITPICK_MIN_TOPICS) return cards
        val nitpick = nitpickCard(cards, null, fallback, reserved) ?: return cards
        return RoastEvidences(cards.toList() + nitpick).inDeckOrder()
    }

    /** 근거 카드로 놓을 수 있는 버릇 묶음 수: 고마워 칩·횟수 적은 칩을 빼고, 말풍선 없이 쓰거나 맞는 본인 줄이 있는 칩의 버릇([RoastFact.topic]) 수다. */
    private fun placeableTopicCount(): Int = facts.toList()
        .filter { fact -> fact.key != ThanksFactSpec.KEY && !fact.chip.isFewTimes() && (quoteRuleOf(fact.key) == QuoteRule.NONE || fittingLines(fact.key).isNotEmpty()) }
        .map(RoastFact::topic).distinct().size

    /**
     * 선물 덱의 깎인 말이 말풍선 없는 항목 점수 카드뿐이면 깎인 말에 쓸 수 있는 다른 버릇 칩(입버릇·지표, 고마워 칩과 횟수 적은 칩 제외)에 말풍선을 붙인 카드로 바꾸고,
     * 바꿀 칩이 없으면 아직 안 쓴 버릇 칩으로 '굳이 하나 꼽자면' 카드를 만들고([nitpickCard]), 그것도 없으면 그 카드를 뺀 덱. 근거 카드가 [RoastEvidences.MIN_CARDS]장 아래로 내려가면 그대로 둔다.
     * 10차까지 세 번 연달아 '존중 점수가 꼴찌 줄에 섰음'처럼 말풍선 없는 점수 문장이 깎인 말로 실렸다.
     */
    private fun withoutBareDimensionCut(cards: RoastEvidences, fallback: RoastFallback, reserved: Set<Int>): RoastEvidences {
        if (!verdict.passed) return cards
        val cuts = cards.toList().filter { card -> card.kind == EvidenceKind.CUT }
        val bare = cuts.singleOrNull()?.takeIf { card -> card.chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) && card.quote == null } ?: return cards
        val replacement = facts.toList().asSequence()
            .filter { fact -> fact.key != ThanksFactSpec.KEY && fact.direction.allows(EvidenceKind.CUT) && !fact.chip.isFewTimes() && fact.key !in cards.chipKeys() }
            .filterNot { fact -> clashes(fact.key, cards, bare) }
            .firstNotNullOfOrNull { fact -> phraseCard(EvidenceKind.CUT, fact.key, cards, bare, fallback, reserved) }
        if (replacement != null) return cards.replaced(bare, replacement)
        nitpickCard(cards, bare, fallback, reserved)?.let { nitpick -> return cards.replaced(bare, nitpick) }
        val rest = cards.toList().filter { card -> card != bare }
        return if (rest.size >= RoastEvidences.MIN_CARDS) RoastEvidences(rest) else cards
    }

    /**
     * 깎인 말에 쓸 나쁜 버릇 칩이 없는 선물 덱의 '굳이 하나 꼽자면' 깎인 말(작가 프롬프트 17판). 덱에 아직 안 쓴 버릇 칩(고마워 칩·횟수 적은 칩 제외, 버릇 칩이 없으면 13차부터 중립 칩도)에 맞는 본인 말풍선을 붙이고,
     * 한 줄과 라벨은 트집 문구([RoastFallback.nitpick])로 쓴다. 11차 실측 sweet 덱은 깎인 말이 빠져 놀림이 하나도 없었다. 붙일 칩·줄이 없으면 null이다.
     */
    private fun nitpickCard(cards: RoastEvidences, bare: RoastEvidence?, fallback: RoastFallback, reserved: Set<Int>): RoastEvidence? {
        val copy = fallback.nitpick ?: return null
        val base = facts.toList().sortedBy { fact -> !fact.direction.isEvidence() }.asSequence()
            .filter { fact -> fact.key != ThanksFactSpec.KEY && !fact.chip.isFewTimes() && fact.key !in cards.chipKeys() }
            .firstNotNullOfOrNull { fact -> phraseCard(EvidenceKind.CUT, fact.key, cards, bare, fallback, reserved) ?: quotelessCut(fact, cards, bare, fallback) }
            ?: return null
        val phrase = base.chip?.quotedPhrase()
        val deckLines = cards.toList().filter { card -> card != bare }.map(RoastEvidence::line)
        return base.copy(label = RoastEvidence.labelOf(copy.labelAt(seed, phrase)), line = copy.lineAt(seed, phrase, seed, deckLines))
    }

    /**
     * 덱에 더할 '굳이 하나 꼽자면' 카드([replacing]이 null일 때)를 말풍선 없이 쓰는 칩([QuoteRule.NONE]) [fact]로 만든 것(13차). 붙일 말풍선이 있는 칩이 모두 반대편 카드와 버릇이 겹쳐도
     * 깎인 말 한 장은 남기게 한다. 말풍선 없는 항목 점수 카드를 바꾸는 자리([replacing]이 있을 때)나 말풍선이 필요한 칩이면 null이다.
     */
    private fun quotelessCut(fact: RoastFact, cards: RoastEvidences, replacing: RoastEvidence?, fallback: RoastFallback): RoastEvidence? {
        if (replacing != null || quoteRuleOf(fact.key) != QuoteRule.NONE) return null
        val chipFact = facts.chipFacts().find(fact.key) ?: return null
        val others = cards.toList()
        return fallback.evidenceOf(EvidenceKind.CUT, others.count { card -> card.kind == EvidenceKind.CUT }, chipFact, seed = seed, deckLines = others.map(RoastEvidence::line), avoidRoom = avoidsRoom())
    }

    /** 선물 덱의 깎인 말이 항목 점수 카드뿐일 때 그 카드를 깎인 말에 쓸 수 있는 입버릇 칩 카드로 바꾼 덱. 바꿀 칩이 없으면 그대로다. */
    private fun withPhraseCut(cards: RoastEvidences, fallback: RoastFallback, reserved: Set<Int>): RoastEvidences {
        val cuts = cards.toList().filter { card -> card.kind == EvidenceKind.CUT }
        val dimensionCut = cuts.singleOrNull()?.takeIf { card -> verdict.passed && card.chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) } ?: return cards
        val fact = phraseFactsFor(EvidenceKind.CUT).firstOrNull { candidate ->
            candidate.key !in cards.chipKeys() && !clashes(candidate.key, cards, dimensionCut)
        } ?: return cards
        return phraseCard(EvidenceKind.CUT, fact.key, cards, dimensionCut, fallback, reserved)?.let { card -> cards.replaced(dimensionCut, card) } ?: cards
    }

    /** 대표 입버릇이 덱에 없으면 그 칩 방향이 허용하는 대체 카드(항목 점수 카드 먼저) 한 장을 그 칩 카드로 바꾼 덱. 바꿀 카드가 없으면 그대로다. */
    private fun withSignature(cards: RoastEvidences, fallback: RoastFallback, reserved: Set<Int>, heroChip: String?): RoastEvidences {
        val key = signatureKey()?.takeIf { key -> key.startsWith(PhraseFactSpec.KEY_PREFIX) && key !in cards.chipKeys() && key != heroChip } ?: return cards
        val fact = facts.chipFacts().find(key) ?: return cards
        val target = cards.toList()
            .filter { card -> card.source == RoastSource.FALLBACK && fact.fallsBackAs(card.kind) }
            .sortedBy { card -> !card.chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX) }
            .firstOrNull { card -> !clashes(key, cards, card) } ?: return cards
        return phraseCard(target.kind, key, cards, target, fallback, reserved)?.let { card -> cards.replaced(target, card) } ?: cards
    }

    /** [kind] 자리에 쓸 수 있는 입버릇 칩(고마워 칩 제외). 대표 입버릇, 나쁜 쪽, 횟수 많은 순이다. */
    private fun phraseFactsFor(kind: EvidenceKind): List<RoastFact> {
        val signature = signatureKey()
        return facts.toList()
            .filter { fact -> fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) && fact.key != ThanksFactSpec.KEY && fact.direction.allows(kind) }
            .sortedWith(compareBy({ fact -> fact.key != signature }, { fact -> fact.direction != ChipDirection.BAD }, { fact -> -(fact.chip.count() ?: 0) }))
    }

    /** [key] 칩이 덱 [cards]에서 [replacing]을 뺀 다른 카드와 같은 버릇을 말하는지([sharesHabit]). */
    private fun clashes(key: String, cards: RoastEvidences, replacing: RoastEvidence): Boolean =
        cards.toList().filter { card -> card != replacing }.any { card -> sharesHabit(key, null, card.chipKey, card.quote) }

    /**
     * [replacing] 자리에 넣을 [key] 칩의 [kind] 대체 카드([replacing]이 null이면 덱에 더할 카드). 아직 쓰지 않은 그 칩 조건의 본인 줄(대표 말 줄 [reserved] 밖)을 붙인다.
     * 붙일 줄이 없으면 말풍선 없는 입버릇 카드가 근거로 얇으니 null이다(바꾸지 않는다).
     */
    private fun phraseCard(kind: EvidenceKind, key: String, cards: RoastEvidences, replacing: RoastEvidence?, fallback: RoastFallback, reserved: Set<Int>): RoastEvidence? {
        val fact = facts.chipFacts().find(key) ?: return null
        val others = cards.toList().filter { card -> card != replacing }
        val lineId = freeLineFor(key, others, kind, reserved) ?: return null
        val index = others.count { other -> other.kind == kind }
        val card = fallback.evidenceOf(kind, index, fact, seed = seed, deckLines = others.map(RoastEvidence::line), avoidRoom = avoidsRoom())
        return card.copy(lineId = lineId, quote = quoteOf(lineId))
    }

    /**
     * 말풍선 없는 카드마다 붙일 수 있는 아직 안 쓴 본인 줄을 붙인 덱. 그 카드 칩의 말풍선 조건에 맞는 줄만 붙인다(새벽 출몰률은 새벽에 보낸 줄, 짧은 말풍선은 짧게 끊은 줄).
     * 말풍선 조건이 없는 칩(항목 점수 카드 등)은 그대로 둔다. 대표 말 줄 [reserved]는 쓰지 않는다.
     */
    private fun withQuotes(cards: RoastEvidences, reserved: Set<Int>): RoastEvidences {
        val all = cards.toList()
        return RoastEvidences(
            all.foldIndexed(emptyList()) { index, done, card ->
                val lineId = if (card.lineId == null) lineForBare(card, done + all.drop(index + 1), reserved) else null
                done + (if (lineId == null) card else card.copy(lineId = lineId, quote = quoteOf(lineId)))
            },
        )
    }

    /** 말풍선 없는 카드 [card]에 붙일 본인 줄. 그 칩의 말풍선 조건에 맞는 아직 안 쓴 줄이다. 없으면 null이다. */
    private fun lineForBare(card: RoastEvidence, others: List<RoastEvidence>, reserved: Set<Int>): Int? = freeLineFor(card.chipKey, others, card.kind, reserved)

    /**
     * [key] 칩에 붙일 수 있는 아직 쓰지 않은 본인 줄 번호. 칩의 말풍선 조건에 맞고, 덱 [cards]가 이미 쓴 줄이 아니며,
     * [kind] 쪽의 반대편 카드와 버릇이 겹치지 않는 첫 줄이다([kind]가 null이면 반대편은 보지 않는다). 대표 말로 잡아 둔 줄 [reserved]도 쓰지 않는다. 말풍선 없이 쓰는 칩이거나 맞는 줄이 없으면 null이다.
     */
    private fun freeLineFor(key: String, cards: List<RoastEvidence>, kind: EvidenceKind? = null, reserved: Set<Int> = emptySet()): Int? {
        if (quoteRuleOf(key) == QuoteRule.NONE) return null
        val used = cards.mapNotNull(RoastEvidence::lineId).toSet() + reserved
        val opposite = cards.filter { card -> kind != null && (card.kind == EvidenceKind.CUT) != (kind == EvidenceKind.CUT) }
        return lineQuotes.usableIds().firstOrNull { lineId ->
            lineId !in used && quoteFits(key, lineId) && opposite.none { card -> sharesHabit(key, quoteOf(lineId), card.chipKey, card.quote) }
        }
    }

    /**
     * [key]가 본인 말풍선으로 보여 줘야 힘이 있는 입버릇 칩인지. 그 입버릇이 든 본인 줄이 대화에 있으면(말풍선 표시가 짧아 근거로 못 쓰는 줄 포함) 참이다.
     * 이런 칩의 대체 카드는 붙일 말풍선이 남지 않으면 말풍선 없이 싣지 않고 뺀다.
     */
    private fun isBareQuotableChip(key: String): Boolean {
        val phrase = phraseOf(key) ?: return false
        return quoteRuleOf(key) == QuoteRule.PHRASE && lines.containsText(PHRASE_TAIL.replace(phrase, "").ifEmpty { phrase })
    }

    /**
     * 깎인 말 자리가 남았는데 받아 둔 카드 [kept]에 본인 말을 붙인 입버릇 깎인 말이 없으면 [quoteCutKey] 칩으로 만든 대체 카드.
     * 말풍선은 그 입버릇이 든 본인 줄 가운데 아직 쓰지 않은 첫 줄이다. 만들 수 없으면 null이다.
     */
    private fun quotedCutFallback(fallback: RoastFallback, kept: RoastEvidences, reserved: Set<Int>): RoastEvidence? {
        if (statSlots.remainingAfter(kept).cut == 0 || kept.hasQuotedPhraseCut()) return null
        val key = quoteCutKey()?.takeIf { key -> key !in kept.chipKeys() } ?: return null
        val fact = facts.chipFacts().find(key) ?: return null
        val lineId = freeLineFor(key, kept.toList(), EvidenceKind.CUT, reserved) ?: return null
        return fallback.evidenceOf(
            EvidenceKind.CUT, kept.countOf(EvidenceKind.CUT), fact, seed = seed, deckLines = kept.toList().map(RoastEvidence::line), avoidRoom = avoidsRoom(),
        )
            .copy(lineId = lineId, quote = quoteOf(lineId))
    }

    /**
     * 작은따옴표로 인용해도 되는지. 인용 후보 목록에 있거나, 목록 밖이라도 웃음·울음 자모 표기([RoastQuotes.isLaughOrCry])가
     * 본인 말풍선에 글자 그대로 있으면 된다. 작가가 목록에 없는 'ㅋㅋㅋ'를 자주 써 다시 쓰기만 늘렸고, 본인이 실제로 친 표기라 사실과도 맞다.
     */
    fun isQuotable(quote: String): Boolean = quote in quotes || (RoastQuotes.isLaughOrCry(quote) && lines.containsText(quote))

    /**
     * [text]가 본인 말풍선(가린 뒤)에서 [COPIED_LENGTH]자 이상 그대로 베낀 첫 구간. 따옴표 없이 옮겨 쓴 인용을 막는다. 없으면 null이다.
     * 따옴표 안의 [SHORT_QUOTE]자 이하 조각(입버릇 인용, '○○' ← 이 부분 진짜 감동)은 베낀 글자로 세지 않는다(12차: 밈 틀이 말풍선 베낌으로 떨어졌다).
     * 따옴표 밖에서 입버릇을 품은 채 말풍선을 이어 옮긴 구간은 그대로 베낌이다. 앞뒤 창의 메시지(상대 말 포함)를 옮긴 구간도 베낌이다(상대 말이 저장되는 카드에 실리지 않게 한다).
     * 앞뒤 창은 따옴표 글자만 지운 문장을 띄어쓰기 그대로 한 번([LineContexts.sharedRun]), 띄어쓰기·문장 부호 없이 한 번([LineContexts.sharedBareRun]) 견준다(13차).
     * 따옴표로 쪼개거나 띄어쓰기를 바꿔 상대 말을 8자 넘게 옮기는 길을 막는다.
     */
    fun copiedIn(text: String): String? {
        val bare = TextProblems.QUOTE.replace(text) { match ->
            val inner = match.groupValues.drop(1).firstOrNull(String::isNotEmpty).orEmpty()
            if (inner.length <= SHORT_QUOTE) COPY_FILL.repeat(match.value.length) else match.value
        }
        val stripped = QUOTE_MARKS.replace(text, "")
        return lines.sharedRun(bare, COPIED_LENGTH) ?: contexts.sharedRun(stripped, COPIED_LENGTH) ?: contexts.sharedBareRun(stripped, COPIED_LENGTH)
    }

    /** [lineId]번 줄 앞뒤 창의 본인 메시지. 작은따옴표로 짧게 들 수 있는 본인 장면이다(13차). */
    fun ownSceneOf(lineId: Int?): List<String> = listOfNotNull(lineId?.let(::quoteOf)) + contexts.textsOf(lineId, selfOnly = true)

    /** [lineId]번 줄 앞뒤 창의 다른 사람 메시지. 이 말은 한 어절 [PARTNER_QUOTE_MAX]자까지만 작은따옴표로 들 수 있다(13차). */
    fun partnerSceneOf(lineId: Int?): List<String> = contexts.partnerTextsOf(lineId)

    /**
     * 칭호 [title]에 든 횟수 적은 칩([RoastChip.isFewTimes])의 낱말(칩 이름·입버릇의 앞 두 글자). 10차 실측 quietish 칭호 '축하 릴레이 왕'이 네 번뿐인 '축하' 칩으로 지어졌다. 없으면 null이다.
     */
    fun fewTimesWordIn(title: String): String? = facts.toList().filter { fact -> fact.chip.isFewTimes() }
        .flatMap { fact -> HANGUL_RUN.findAll(fact.chip.label).map { match -> match.value.take(STEM) }.toList() }
        .firstOrNull { stem -> stem in title }

    /**
     * [text]가 본인 말(보낸 줄, 말풍선 표시)이나 앞뒤 창 메시지(상대 말 포함)에 띄어쓰기를 빼고 그대로 있거나 차단 낱말을 품는지. 로그에 남길 검증 사유에서 대화 원문을 가릴 때 쓴다.
     */
    fun echoesChat(text: String): Boolean = lines.containsBare(text) || lineQuotes.containsText(text) || contexts.containsBare(text) || blocked.foundIn(text) != null ||
        blocked.foundIn(text.replace(WHITESPACE, "")) != null

    /**
     * [text]가 아무도 답하지 않았다고 말하는데(조용, 아무도 답, 읽씹 등) 대화가 그렇지 않을 때 그 말(13차). 말풍선 [lineId]가 있으면 그 줄 뒤 창에 다른 사람 답이 있을 때,
     * 없으면(판정 한 줄·결론) 뒤 창이 있는 줄의 절반 넘게 다른 사람이 답했을 때다. 12차 실측 '구장비 재촉에 단톡 조용함'은 11분 안에 세 명이 답한 장면이었다. 없으면 null이다.
     */
    fun silenceClaimIn(text: String, rules: RoastRules, lineId: Int? = null): String? {
        val word = rules.silenceWordIn(text) ?: return null
        val answered = if (lineId != null) contexts.repliedAfter(lineId) else contexts.replyShare() > HALF
        return word.takeIf { answered }
    }

    /**
     * [text]가 서로 다른 날 보낸 본인 말풍선의 구체 낱말을 한 장면으로 엮었을 때 그 낱말 짝(13차, 산타의 한마디). 구체 낱말([concreteWordsIn])이 둘 넘는데
     * 모두 나오는 날이 없으면 그 짝이다. 없으면 null이다.
     */
    fun crossDayFactsIn(text: String, rules: RoastRules): String? {
        val words = concreteWordsIn(text, rules)
        if (words.size < 2 || lines.sameDayHas(words, NOUN_PARTICLES)) return null
        return words.take(2).joinToString(JOINED_SEPARATOR)
    }

    /**
     * 결론 칭호 [title]이 대표 칩 [heroChip](없으면 [heroKey], 대표 사실 칩)의 버릇 낱말이나 대표 말풍선 [heroQuote]와 낱말을 하나도 나누지 않는지(13차).
     * 12차 실측 칭호 '정산왕'은 대표 칩('빨리')과 상관없었다. 대표 칩을 모르면 보지 않는다.
     */
    fun titleMissesHero(title: String, heroChip: String?, heroQuote: String?): Boolean {
        val key = heroChip?.takeIf(::hasFact) ?: heroKey() ?: signatureKey() ?: return false
        val phrase = phraseOf(key)
        if (phrase != null && phrase.replace(SPACE, "") in title.replace(SPACE, "")) return false
        val texts = chipTextsOf(key) + listOfNotNull(phrase, heroQuote)
        return TextProblems.grounding(title, null, texts).toList().isNotEmpty() && !TextProblems.sharesStem(title, texts)
    }

    /** 한글만 남긴 구간 [run]이 본인 줄이나 앞뒤 창 메시지에 그대로 있는지. 예시 문장과 겹친 구간이 이 사람 대화의 말이면 베낀 것이 아니다(13차). */
    fun sharesChatRun(run: String): Boolean = lines.containsBare(run) || contexts.containsBare(run)

    /** [word]를 본인이 말풍선에서 실제로 쓴 적이 있는지. 외모 단정어처럼 본인 말에 있을 때만 쓰는 낱말을 볼 때 쓴다. */
    fun saidInChat(word: String): Boolean = lines.containsText(word)

    /**
     * 판정 한 줄·마지막 한 줄 [text]가 본인 말풍선을 거의 그대로 옮긴 구간. 따옴표 인용을 빼고 한글·자모만 남긴 글의 [NEAR_COPY_SHARE] 이상(적어도 [NEAR_COPY_MIN]자)이
     * 한 줄에 이어져 있으면 그 구간이다. 산타의 말이어야 할 자리에 본인 말을 옮기지 않게 한다. 없으면 null이다.
     */
    fun nearCopyIn(text: String): String? {
        val bare = NOT_HANGUL.replace(TextProblems.QUOTE.replace(text, ""), "")
        if (bare.length < NEAR_COPY_MIN) return null
        return lines.sharedBareRun(bare, maxOf(NEAR_COPY_MIN, ceil(bare.length * NEAR_COPY_SHARE).toInt()))
    }

    /** [text]에 나온 차단 낱말(입력에서 가린 사람 이름·사는 곳 이름·영문). 없으면 null이다. */
    fun blockedIn(text: String): String? = blocked.foundIn(text)

    /**
     * 항목 점수로 정한 슬롯 [base]를 본인 말 [lineCount]줄과 실제로 놓을 수 있는 칩 수([placeableSupply])로 다시 줄인 입력. 말수 적은 사람([lowVolume])이면
     * 근거 카드를 [LOW_VOLUME_CARDS]장까지만 둔다(얇은 칩으로 억지 카드를 찍지 않는다). 통계 카드 슬롯은 말풍선이 필요 없어 칩 수로만 줄인다.
     */
    /** 앞뒤 창 [windows]를 단 입력. 창에서 가린 낱말 [masked]는 출력 차단 목록에 더한다. */
    private fun withContexts(windows: LineContexts, masked: List<String>): RoastBrief = RoastBrief(
        verdict, facts, quotes, topics, lines, blocked.plus(masked), slang, slots, lineQuotes, statSlots, phrases, kinds, peakHour, punches, suggestedPunches,
        verdictPunch, foreignMarks, examples, thanksWords, thanksZero, seed, shortReplier, partners, dimensions, quiet, windows, frames, hidesVerdictTemplate, hooks,
        finalShapes, statCards, deckFacts, avoidFrames, phraseFirsts,
    )

    private fun withSlots(base: RoastSlots, lineCount: Int, lowVolume: Boolean): RoastBrief {
        val cap = if (lowVolume) LOW_VOLUME_CARDS else RoastSlots.MAX_CARDS
        val written = base.limitedTo(lineCount, placeableSupply()).cappedAt(cap)
        val stats = base.limitedTo(Int.MAX_VALUE, facts.supply()).cappedAt(cap)
        return RoastBrief(
            verdict, facts, quotes, topics, lines, blocked, slang, written, lineQuotes, stats, phrases, kinds, peakHour, punches, suggestedPunches,
            verdictPunch, foreignMarks, examples, thanksWords, thanksZero, seed, shortReplier, partners, dimensions, lowVolume, contexts, frames,
            hidesVerdictTemplate, hooks, finalShapes, statCards, deckFacts, avoidFrames, phraseFirsts,
        )
    }

    /** 작가에게 보내는 줄 수. 로그에는 이 수만 남긴다. */
    fun lineCount(): Int = lines.size()

    companion object {
        /** 입버릇 칩 표기 끝에서 떼고 보는 문장 부호. '했어?'는 '했어'가 말풍선에 보이면 된다. */
        private val PHRASE_TAIL = Regex("[?~.!…]+$")
        private val WORD_GAP = Regex("\\s+")
        private val SYLLABLE = Regex("[가-힣]")

        /**
         * 한 음절 입버릇 [shown]이 말풍선 [quote]에서 다른 낱말 뒤 문장 끝에만 나오는지('만들어 와', '먹어 봐'). 그런 자리의 '와'·'봐'는 감탄사가 아니라
         * 오라는·보라는 말(용언)이라 입버릇 칩의 장면이 아니다(17차: '와' 방 평균의 8배 칩이 '만들어 와'에 붙었다, rules.json glosses와 같은 자리).
         */
        fun isTrailingVerb(shown: String, quote: String): Boolean {
            if (shown.length != 1 || !SYLLABLE.matches(shown)) return false
            val words = quote.trim().split(WORD_GAP).map { word -> PHRASE_TAIL.replace(word, "") }
            val hits = words.indices.filter { index -> words[index] == shown }
            return hits.isNotEmpty() && hits.all { index -> index > 0 && index == words.lastIndex }
        }
        private const val SPACE = " "

        /**
         * 이름 꼴 낱말 뒤에서 사람을 가리킨다고 보는 자리(보고서 이름 검사, 이슈 #217): 바로 뒤에 셈이 붙어 화자처럼 쓴 자리(`김윤아 113개`, `최지원 63번`)나
         * 호칭(님, 씨)이 붙은 자리. 조사만 붙은 꼴('공감이 82점', '장부에는')은 흔한 말일 때가 많아 보지 않는다.
         */
        private const val PERSON_MARKERS = "(?:\\s*\\d[\\d,]*(?:\\.\\d+)?\\s*(?:개|번|회|%)|님|씨)"

        /** 짧은 답 비율의 백분위가 이 이상이면 짧은 답이 남들보다 크게 잦다. */
        private const val SHORT_REPLY_PERCENTILE = 80.0

        /** 짧은 답 비율이 이 이상이면(말풍선 절반 이상이 다섯 글자 이하) 백분위와 상관없이 짧은 답이 잦다. */
        private const val SHORT_REPLY_SHARE = 0.5

        /** 본인 글 메시지가 이보다 적으면 말수 적은 사람이다. 칩 횟수가 얇아 근거 카드를 [LOW_VOLUME_CARDS]장까지만 쓴다. */
        private const val LOW_VOLUME_TEXTS = 80
        private const val LOW_VOLUME_CARDS = 3

        /** 작가 입력에 꼭 쓸 반전 줄로 싣는 수(21판). */
        private const val MUST_FLIPS = 2

        /** 잦음 말로 부를 수 있는 입버릇 횟수 하한(23판, [inflatedHabitIn]). 근거 한 줄의 잦음 기준([TextProblems.frequencyClaims])과 같다. */
        private const val RARE_HABIT_COUNT = 10

        /** 작가·편집 입력에 싣는 자기모순 짝 수(23판, [contradictions]). */
        private const val MAX_CONTRADICTIONS = 3

        /** 꼭 쓸 재료 줄 수(22판, [mustUse]). */
        private const val MUST_USE = 3

        /** 꼭 쓸 재료 줄로 치는 반응·훅 점수 하한(22판). 'ㅋ' 세 개나 반응 말 하나쯤이다. */
        private const val MIN_MUST_USE_SCORE = 3
        private const val ONE_ON_ONE = "1:1"
        private const val GROUP = "group"
        private const val STEM = 2
        private const val JOINED_SEPARATOR = "·"
        private const val REPAIR_TASK = "repair"
        private const val ELLIPSIS = "…"

        /** 대체 카드 한 줄에 넣는 말풍선 낱말의 글자 수 상한. 길면 한 줄 상한을 넘기 쉽다. */
        private const val MAX_QUOTE_WORD = 6

        /** 대표 말을 고를 때 밋밋한 인사말을 미는 순위 몫. 긴 말풍선 몫(1)보다 크다. */
        private const val BLAND_HERO_RANK = 2

        /** 대표 말로 앞세우는 짧은 말풍선의 글자 수 상한. */
        private const val SHORT_HERO_LENGTH = 20

        /** 라벨 줄기로 첫 낱말을 볼 꼴(한글만). 따옴표·숫자가 든 라벨은 다른 검사가 본다. */
        private val LABEL_STEM = Regex("[가-힣]+")

        /** 고쳐 쓰기 요청에서 칩마다 싣는 맞는 줄 수 상한과 장면 수 상한(입력 토큰 상한). */
        private const val MAX_REPAIR_LINES = 6
        private const val MAX_SCENES = 4

        /** 작가 입력에 앞뒤 창을 싣는 줄 수: 칩마다 앞 몇 줄, 모두 몇 줄까지(입력 토큰 상한). */
        private const val CONTEXT_LINES_PER_CHIP = 3

        /** 말수 적은 사람의 칩마다 앞뒤 창을 싣는 줄 수와 전체 상한(13차). */
        private const val QUIET_CONTEXT_LINES_PER_CHIP = 6
        private const val QUIET_MAX_CONTEXT_LINES = 24
        private const val HALF = 0.5

        /** 칩 숫자 표시([HookFlag.CHIP_NUMBER])를 붙이는 입버릇 칩 횟수 하한. 이만큼 친 말은 칩 숫자 자체가 펀치가 된다('그 한마디를 올해 18번 함'). */
        private const val STRONG_CHIP_COUNT = 10
        private const val MAX_CONTEXT_LINES = 15

        /**
         * 근거로 쓸 말풍선이 [RICH_LINES]줄 이상인 사람에게 맡기는 근거 카드 최소 수(놓을 칩이 모자라면 [RoastSlots.limitedTo]가 다시 줄인다).
         * 10차 실측 nightowl(말풍선 535개)이 근거 카드 두 장으로 끝났다. 말풍선이 적은 사람은 항목 점수로 정한 수 그대로다.
         * 2026-12-15 오너 요구("착한 짓 나쁜 짓 항목 더")로 세 장에서 여섯 장(쪽마다 세 장 안팎)으로 늘렸다.
         */
        private const val MIN_WRITTEN_CARDS = 6

        /** '굳이 하나 꼽자면' 깎인 말을 더하는 데 필요한 놓을 수 있는 버릇 묶음 수([withNitpickCut], 13차). 근거 카드 최소 수를 늘리기 전 값(3) 그대로다. */
        private const val NITPICK_MIN_TOPICS = 3

        /**
         * 근거로 쓸 말풍선이 [HEAVY_LINES]줄 이상인 사람에게 맡기는 근거 카드 최소 수(21판). 15차 오너 리뷰가 리캡이 부실하다고 봤다.
         * 말풍선이 넉넉하면 착한 짓·나쁜 짓을 [RoastEvidences.MAX_PER_SIDE]장씩 여덟 장까지 맡긴다(2026-12-15, 놓을 칩·줄이 모자라면 [RoastSlots.limitedTo]가 다시 줄인다).
         */
        private const val HEAVY_WRITTEN_CARDS = RoastSlots.MAX_CARDS
        private const val HEAVY_LINES = 60

        /** 말풍선을 붙일 칩이 넉넉할 때 말풍선(line_id)을 붙여 써야 하는 근거 카드 수(19판, [minQuotedCards]). */
        private const val MIN_QUOTED_CARDS = 2

        /** 앞뒤 창에서 배운 이름으로 다시 조립하는 횟수 상한(첫 조립 포함). */
        private const val MAX_NAME_PASSES = 3
        private const val RICH_LINES = 20
        private const val LINE_BREAK = "\n"

        /** 조사를 뗀 뒤 더 떼는 명사 뒤 꼬리('장부째로'의 째). */
        private val NOUN_TAILS = listOf("째")

        /** 조사를 뗀 뒤 이 음절로 끝나면 서술어 줄기로 본다(남발하는의 남발하). */
        private val VERB_STEM_ENDINGS = setOf('하', '되', '시', '었', '았', '겠', '같', '지', '없', '있')

        /** 조사 없이 이 음절로 끝나는 낱말은 서술어·부사꼴로 보고 명사로 치지 않는다(남발함, 붙임, 과한, 신나서, 했다). */
        private val PREDICATE_ENDINGS = setOf(
            '다', '함', '임', '음', '됨', '짐', '김', '림', '침', '냄', '줌', '봄', '씀', '둠', '옴', '춤', '켬', '앎', '듦', '한', '할', '했', '해', '고', '게', '서', '며',
            '면', '지', '니', '요', '냐', '던', '는', '은', '운', '인', '린', '진', '된', '낸', '친', '긴', '난', '간', '겠', '네', '죠', '까', '라', '러', '려', '도', '나',
            '듯', '셈', '데', '중', '각', '걸', '건', '갈', '줘', '져', '쳐', '워', '와', '봐', '야', '어', '아', '여', '써', '내', '래', '대', '든', '랑', '께', '히', '이',
            '리', '르', '로', '만', '럼', '자', '저', '번', '등', '쯤', '뿐', '급', '격', '감', '준', '갔', '왔', '봤', '났', '줬', '렸', '켰', '쳤', '졌', '웠', '혔',
            '꿈', '름', '잼', '않', '없', '있', '같', '싶', '좋', '많', '쁨', '움', '기', '남', '듦', '꾸',
        )

        /**
         * 받침 ㄴ으로 끝나 명사처럼 보이는 지난 관형형(20판: 안 나온, 들킨, 맞선). 14차 리플레이에서 대화에 없는 낱말로 떨어졌다.
         * 끝 음절만 보면 치킨·정산 같은 명사도 빠지므로 낱말째로 둔다.
         */
        private val ADNOMINAL_WORDS = setOf(
            "나온", "들어온", "돌아온", "따라온", "넘어온", "몰려온", "나선", "맞선", "들어선", "들킨", "건넨", "꺼낸", "쳐다본", "알아본", "해본", "써본",
        )
        private const val SATURDAY = 6
        private const val WEEKEND_WORD = "주말"
        private const val WEEKDAY_WORD = "평일"
        private val HANGUL_RUN = Regex("[가-힣]{2,}")
        private val NOT_HANGUL = Regex("[^가-힣ㄱ-ㅎㅏ-ㅣ]")

        /** 맞는 본인 줄이 없으면 말풍선 없이 쓰는 지표 칩 조건(새벽에 보낸 줄, 짧게 끊은 줄). */
        private val OPTIONAL_QUOTE_RULES = setOf(QuoteRule.NIGHT, QuoteRule.SHORT)

        /** 판정 한 줄·마지막 한 줄이 본인 말풍선과 이만큼(한글 글자 비율) 이어서 같으면 거의 옮긴 것으로 본다. */
        private const val NEAR_COPY_SHARE = 0.7
        private const val NEAR_COPY_MIN = 6

        /** 시간대 낱말과 그 시간대의 시(0~23). */
        private val TIME_BUCKETS = listOf(
            (0..4) to listOf("새벽", "밤", "심야"),
            (5..8) to listOf("아침", "출근"),
            (9..11) to listOf("오전", "근무", "업무"),
            (12..13) to listOf("점심", "낮", "근무", "업무"),
            (14..17) to listOf("오후", "낮", "근무", "업무"),
            (18..20) to listOf("저녁", "퇴근"),
            (21..23) to listOf("밤", "심야"),
        )

        /** 어느 대화에나 있는 말과 덱 공용 말의 앞 두 글자, 가린 표기. 구체 낱말로 치지 않는다. */
        private val CONCRETE_GENERIC = setOf(
            "진짜", "오늘", "어제", "그냥", "다들", "우리", "이번", "하루", "완전", "그럼", "이거", "그거", "저거", "나도", "너도", "언제", "어디",
            "지금", "이제", "근데", "그래", "아니", "정말", "너무", "많이", "같이", "먼저", "바로", "산타", "올해", "내년", "선물", "석탄", "굴뚝", "장부",
            "명단", "썰매", "통과", "겨우", "출발", "탑승", "등극", "싣고", "들고", "숫자", "이름", "영문", "링크", "문제", "버릇", "말풍선", "입버릇",
            "사람", "생각", "시간", "하는", "있는", "없는", "되는", "그때", "요즘", "다음", "자기", "얘기", "정도", "하나", "모두", "친구", "상대", "대화",
            "말투", "한마디", "소리", "느낌", "기분", "마음", "때문", "이유", "결과", "나중", "잠깐", "계속", "다시", "조금", "제일", "가장", "그거",
        )

        /**
         * 명사꼴로 보지 않는 끝 음절. 명사로는 거의 쓰지 않는 어미(~까, ~요, ~죠, ~냐, 관형형 ~는·~던)만 둔다.
         * 피자·라면·과자·편지·광고·가게·노래처럼 ~다·~고·~면·~지·~게·~래로 끝나는 명사는 대화에 낱말째로 있으면([RoastLines.containsWord]) 구체 낱말로 받는다.
         */
        private val VERB_ENDINGS = setOf('까', '요', '죠', '냐', '는', '던')

        /** 구체 낱말 뒤에서 떼는 조사(긴 꼴부터). */
        private val NOUN_PARTICLES = listOf(
            "에서는", "에서도", "까지도", "이랑", "에서", "까지", "부터", "처럼", "보다", "으로", "에도", "에는", "한테", "이나", "에게",
            "은", "는", "이", "가", "을", "를", "에", "도", "만", "로", "랑", "과", "와", "의", "나", "엔",
        )

        /**
         * [text]의 따옴표 인용 밖 명사꼴 낱말. 조사 없이 서술어·부사 끝 음절([PREDICATE_ENDINGS])이나 음슴체 끝([TextProblems.isNominalizedPredicate], 20판)으로 끝나지 않는 두 음절 이상 낱말이거나,
         * 조사([NOUN_PARTICLES])를 뗀 두 음절 이상 낱말이다.
         * 형태소 분석 없이 어림한 것이라 관형형과 겹치는 조사(은·는: 칼같은, 빠지는)를 뗀 꼴, 조사를 떼면 한 음절만 남는 낱말(전부터), 서술어 줄기(남발하)는 뺀다.
         */
        private fun nounsIn(text: String): List<String> = HANGUL_RUN.findAll(TextProblems.QUOTE.replace(text, SPACE)).map { match -> match.value }
            .mapNotNull(::nounCandidateOf).distinct().toList()

        private fun nounCandidateOf(token: String): String? {
            val particle = NOUN_PARTICLES.firstOrNull(token::endsWith)
            if (particle == null) return token.takeUnless { token.last() in PREDICATE_ENDINGS || token.last() in VERB_STEM_ENDINGS || token in ADNOMINAL_WORDS || TextProblems.isNominalizedPredicate(token) }
            val stripped = token.dropLast(particle.length)
            if (stripped.length < STEM || particle in ADNOMINAL_PARTICLES || stripped.last() in CONNECTIVE_ENDINGS) return null
            val noun = NOUN_TAILS.firstOrNull { tail -> stripped.endsWith(tail) && stripped.length - tail.length >= STEM }?.let { tail -> stripped.dropLast(tail.length) } ?: stripped
            return noun.takeUnless { noun.last() in VERB_STEM_ENDINGS || noun in NOMINAL_KI_WORDS }
        }

        /** 동사를 명사꼴로 만든 낱말(하기엔·보기엔·되기엔의 줄기, 20판). 조사를 뗀 낱말이 이 꼴이면 명사로 치지 않는다. 고기·얘기 같은 명사는 그대로 본다. */
        private val NOMINAL_KI_WORDS = setOf("하기", "보기", "되기")

        /** 칭호처럼 사람을 부르는 꼬리. 떼고 남은 낱말이 대화에 있으면 지어낸 낱말로 치지 않는다('재촉왕'의 재촉). */
        private val PERSON_SUFFIXES = listOf("요정", "장인", "담당", "대장", "반장", "요원", "머신", "전문", "왕", "사", "러", "꾼", "봇", "님", "러버")

        /** 조사처럼 보이는 글자 앞이 이 음절이면 서술어 연결꼴로 본다(짧아도, 해서도의 짧아·해, 차렸다가의 차렸다). */
        private val CONNECTIVE_ENDINGS = setOf('아', '어', '해', '워', '러', '져', '쳐', '게', '고', '지', '서', '면', '니', '려', '다')

        /** 관형형 어미와 글자가 같아 떼지 않는 조사. 이 조사로 끝나는 낱말은 명사로 치지 않는다. */
        private val ADNOMINAL_PARTICLES = setOf("은", "는")

        /** [word]에서 끝 조사([NOUN_PARTICLES])를 하나 뗀 꼴. 떼고 나서 두 음절보다 짧아지면 그대로다. */
        private fun nounOf(word: String): String =
            NOUN_PARTICLES.firstOrNull { particle -> word.endsWith(particle) && word.length - particle.length >= STEM }?.let { particle -> word.dropLast(particle.length) } ?: word

        /** 본인 글 메시지 가운데 'ㅇㅇ'이 이 비율 이상이면 ㅇㅇ이 넉넉히 많다. */
        private const val OO_SHARE = 0.05
        private const val SHORT_RATIO_KEY = "short_ratio"
        private const val OO_PHRASE_KEY = "oo_2"

        /** 막 하나에 보내는 본인 말풍선 글자 수 상한. 세 막 합이 약 6천 자(입력 약 4~5천 토큰)다. */
        const val CHARS_PER_ACT = 2_000

        private val WHITESPACE = Regex("\\s+")

        /** 이만큼 이어진 글자가 본인 말풍선과 같으면 베낀 것으로 본다. */
        const val COPIED_LENGTH = 8

        /** 장문 보고서 재료로 싣는 일정 장면 수 상한(이슈 #232, 입력 토큰 상한). */
        private const val MAX_SCHEDULE_SCENES = 2

        /** 막마다 글자 수로 줄여도 늘 작가에게 보내는 일정 말 본인 줄 수 상한(이슈 #232, [LineContexts.scheduleNumbersOf]). */
        private const val MAX_SCHEDULE_LINES = 6

        /** 장문 보고서를 부르는 보낸 본인 줄 수 하한([hasReportMaterial]). 이보다 적으면 일곱 절을 채울 재료가 없다. */
        const val MIN_REPORT_LINES = 6

        /** 베낌을 셀 때 빼는 따옴표 안 조각의 글자 수 상한과 그 자리를 채우는 글자(말풍선에 없는 글자). */
        private const val SHORT_QUOTE = 6
        private const val COPY_FILL = "□"

        /** 베낌을 견줄 때 지우는 따옴표 글자. */
        private val QUOTE_MARKS = Regex("['\"‘’“”「」『』]")

        /** 다른 사람 말에서 작은따옴표로 들 수 있는 조각의 최대 글자 수(한 어절, 13차). */
        const val PARTNER_QUOTE_MAX = 4

        /** 컷과 이만큼(100분의 1점) 안으로 붙어야 칭호에 턱걸이 같은 아슬아슬하다는 말을 쓸 수 있다. 작가에게 near_miss를 주는 거리와 같다. 컷 +8점에 턱걸이를 붙이지 않게 한다. */
        const val CLOSE_HUNDREDTHS = 100

        /** 컷과 이만큼(100분의 1점) 안으로 붙으면 아슬아슬하다는 말을 작가에게 준다. */
        private const val NEAR_MISS_HUNDREDTHS = 100
        private const val NEAR_ABOVE = "컷 바로 위 "
        private const val NEAR_BELOW = "컷 바로 아래 "
        private const val NEAR_SUFFIX = "점 차"

        /**
         * 메시지 [messages](본인과 상대, 시각순, 한국 시각)와 조서 집계 [stats], 선물 판정 [verdict], 항목 점수 [dimensions]로 입력을 조립한다.
         * 본인 줄만 쓰고, 사람 이름·사는 곳 이름·숫자·영문·링크는 가린다. 지명·가게·행사 이름은 그대로 둔다. [stats]가 없으면(조서 집계 실패) 사실·인용·화제 없이 보낸다.
         * 입버릇은 지금 사전으로 다시 읽은 집계를 쓴다. 테스트·실측 도구에서도 이 함수로 입력을 만든다.
         * 대화 참여자 이름 [participants](원본 파일 제출만 있음)는 모든 줄에서 가리고 차단 목록에 넣는다.
         * 근거 카드 슬롯 수는 항목 점수로 정하고, 말풍선 표시가 남는 본인 줄 수와 방향별 칩 수로 줄인다([RoastSlots.limitedTo]).
         * 판정 한 줄 틀과 마지막 한 줄 틀은 [seed]로 하나씩 정해 준다([RoastPunch]).
         * [speakerCount]는 제출 파일의 대화 참여자 수(본인 포함)로, 있으면 대화 종류(1:1·여럿)를 이것으로 정하고 없으면 메시지의 말한 사람으로 정한다.
         * [seed]는 사실 고르기와 펀치 틀 추천의 시드다([RoastFacts.of], [RoastPunch.candidatesFor]). 같은 참가자·같은 해면 같은 값을 넘겨
         * 재시도에도 같은 사실·같은 추천 펀치가 나오게 하고, 다른 사람에게는 다른 펀치를 추천한다.
         */
        fun compose(
            messages: List<ScoringMessage>,
            stats: DossierStats?,
            verdict: GiftVerdict,
            dimensions: ScoreComponents,
            catalog: RoastCatalog,
            dossier: DossierCatalog,
            participants: ParticipantNames = ParticipantNames.EMPTY,
            seed: Int = 0,
            speakerCount: Int? = null,
            statCards: StatCardHints = StatCardHints.EMPTY,
        ): RoastBrief = composeWith(messages, stats, verdict, dimensions, catalog, dossier, participants, seed, speakerCount, statCards, pass = 1)

        /**
         * [compose]의 몸통. 앞뒤 창은 근거로 쓸 만한 본인 줄 전부에 만들어 가린다(13차: 검증이 작가가 고른 어느 줄의 장면이든 보게 한다). 작가 입력에는 [contextLineIds]만 싣는다. 창에서 새 이름 줄기(호칭으로 부른 '승우형'의 승우, 호칭 없는 '박승우')를 배우면
         * 그 이름을 참여자 이름에 더해 다시 조립한다(새 이름이 없을 때까지, 많아야 [MAX_NAME_PASSES]번, [pass]는 몇 번째 조립인지). 본인 줄·말풍선 표시·다른 창에 같은 이름이 호칭 없이 나와도 가리게 하려는 것이다(RoastLines.of의 두 번 가리기와 같은 뜻).
         */
        private fun composeWith(
            messages: List<ScoringMessage>,
            stats: DossierStats?,
            verdict: GiftVerdict,
            dimensions: ScoreComponents,
            catalog: RoastCatalog,
            dossier: DossierCatalog,
            participants: ParticipantNames,
            seed: Int,
            speakerCount: Int?,
            statCards: StatCardHints,
            pass: Int,
        ): RoastBrief {
            val all = RoastLines.of(messages, catalog.rules, participants)
            val hooks = LineContexts.hooksOf(messages, catalog.rules.hookMarks)
            val sent = all.trimmed(CHARS_PER_ACT, hooks.flagged()).withLinesOf(all, LineContexts.scheduleNumbersOf(messages).take(MAX_SCHEDULE_LINES))
            val quotePattern = catalog.rules.quotePattern(all.quoteWords() + participants.toList())
            val lineQuotes = sent.quotes(quotePattern)
            val verdictPunch = catalog.punch.verdictFor(verdict, seed, catalog.rules)
            val refreshed = stats?.refreshedBy(dossier.phrases)
            val drawnFacts = refreshed?.let { stats -> RoastFacts.of(stats, dossier, catalog, seed) } ?: RoastFacts.EMPTY
            val scored = RoastSlots.of(verdict, dimensions)
            val usable = lineQuotes.usableCount()
            val slots = when {
                usable >= HEAVY_LINES -> scored.raisedTo(HEAVY_WRITTEN_CARDS)
                usable >= RICH_LINES -> scored.raisedTo(MIN_WRITTEN_CARDS)
                else -> scored
            }
            val shown = drawnFacts.shownAs({ key -> dossier.phrases.find(key)?.let(all::mostFrequentForm) }, catalog.phrase, catalog.rules)
            val facts = shown.withoutSpareThanks(slots, lineQuotes.usableCount())
            val punches = catalog.punch.candidatesFor(verdict, seed)
            val supply = facts.supply()
            val partners = speakerCount?.takeIf { count -> count > 0 }?.minus(1)
                ?: messages.filterNot(ScoringMessage::isSelf).map(ScoringMessage::speaker).distinct().size.takeIf { messages.isNotEmpty() }
            val lowVolume = refreshed?.let { counted -> counted.textCount() < LOW_VOLUME_TEXTS } == true
            val draft = RoastBrief(
                verdict,
                facts,
                refreshed?.let { counted -> RoastQuotes.of(counted, catalog.rules) } ?: RoastQuotes.EMPTY,
                refreshed?.let { counted -> RoastTopics.of(counted, dossier.topics, catalog.rules.excludedTopics) } ?: RoastTopics.EMPTY,
                sent,
                all.blockedWords().plus(participants.toList()),
                catalog.rules.slang.allowed.without(catalog.rules.retiredFrames),
                slots.limitedTo(lineQuotes.usableCount(), supply),
                lineQuotes,
                slots.limitedTo(Int.MAX_VALUE, supply),
                dossier.phrases,
                dossier.kinds,
                refreshed?.let { counted -> counted.clock.peakHour },
                catalog.punch.fallbackCandidatesFor(verdict, seed, catalog.rules),
                punches.take(catalog.punch.suggestions),
                verdictPunch,
                catalog.punch.foreignMarksFor(verdict.grade()),
                catalog.examples,
                catalog.thanks.words,
                drawnFacts.find(ThanksFactSpec.KEY) != null,
                seed,
                refreshed?.let { counted -> isShortReplier(counted, dossier) } ?: false,
                partners,
                dimensions,
                frames = catalog.rules.currentFramesFor(seed),
                hidesVerdictTemplate = verdictPunch?.let { punch -> punch.isWorn(catalog.rules) || catalog.rules.verdictBannedIn(punch.template) != null } == true,
                hooks = hooks,
                finalShapes = catalog.rules.finalShapesFor(seed),
                statCards = statCards,
                deckFacts = refreshed?.let { counted -> DeckFacts.of(counted, dossier.metrics.readings(counted), isShortReplier(counted, dossier)) } ?: DeckFacts.EMPTY,
                avoidFrames = catalog.rules.retiredFrames + catalog.rules.staleFrames + catalog.rules.avoidOnlyFrames,
                phraseFirsts = PhraseFirstQuotes.of(refreshed?.words?.phrasesCounted, all.quotes(quotePattern)),
            ).withSlots(slots, lineQuotes.usableCount(), lowVolume)
            val masked = mutableListOf<String>()
            val learned = mutableListOf<String>()
            val names = catalog.rules.namePattern(all.quoteWords() + participants.toList())
            val windowed = lineQuotes.usableIds().toSet() + lineQuotes.shortIds() + draft.contextLineIds()
            val contexts = LineContexts.of(messages, windowed, catalog.rules, names, all.texts().joinToString(LINE_BREAK), masked, learned)
            val fresh = learned.distinct().filterNot(participants.toList()::contains)
            if (fresh.isNotEmpty() && pass < MAX_NAME_PASSES) {
                return composeWith(messages, stats, verdict, dimensions, catalog, dossier, ParticipantNames(participants.toList() + fresh), seed, speakerCount, statCards, pass + 1)
            }
            return draft.withContexts(contexts, masked)
        }

        /** 짧은 답 비율 백분위가 [SHORT_REPLY_PERCENTILE] 이상이거나 'ㅇㅇ'이 본인 글 메시지의 [OO_SHARE] 이상인지. 'ㅇㅇ만 치는 애' 유형의 근거다. */
        private fun isShortReplier(stats: DossierStats, dossier: DossierCatalog): Boolean {
            val shortPercentile = dossier.metrics.readings(stats).find(SHORT_RATIO_KEY)?.percentileRank() ?: 0.0
            val oo = (stats.words.phrasesDistinct.toList() + stats.words.phrasesFrequent.toList()).firstOrNull { tally -> tally.key == OO_PHRASE_KEY }?.count ?: 0
            val texts = stats.textCount()
            val shortShare = dossier.metrics.readings(stats).find(SHORT_RATIO_KEY)?.rawValue() ?: 0.0
            return shortPercentile >= SHORT_REPLY_PERCENTILE || shortShare >= SHORT_REPLY_SHARE || (texts > 0 && oo.toDouble() / texts >= OO_SHARE)
        }
    }
}
