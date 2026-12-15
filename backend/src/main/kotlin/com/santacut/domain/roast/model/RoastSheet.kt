package com.santacut.domain.roast.model

/**
 * 작가 호출을 거듭하며 모은, 검증을 통과한 덱 문장. 판정 한 줄은 처음 통과한 것을 지키고, 결론은 칭호·대표·마지막 한 줄·산타의 한마디를 조각마다([ConclusionParts])
 * 처음 통과한 것을 지킨다. 빠진 묶음·조각만 다음 응답에서 채운다.
 * 근거 카드는 카드 단위로 지킨다. 통과한 카드는 남기고 kind별 슬롯이 다 찰 때까지 다음 응답에서 떨어진 자리만 채운다.
 * 무언가를 더할 때 덱 전체 허용 유행어가 상한([RoastSlang.maxPerDeck])을 넘으면 그것은 받지 않는다. 펀치·밈 틀 되풀이는 벌점 규칙([RoastSeverity.SOFT])이라 받는다.
 * 검증은 통과했지만 이렇게 받지 않은 묶음·카드는 사유([rejections])를 남겨 다시 쓰기 요청에 싣는다. 작가가 같은 실수를 되풀이하지 않게 한다.
 *
 * @property evidence 지금까지 통과한 근거 카드
 * @property evidenceFilled 근거 카드가 kind별 슬롯 수만큼 다 찼는지
 * @property rejections 마지막으로 받은 응답에서 검증은 통과했지만 받아 둔 문장과 겹쳐 받지 않은 사유
 * @property conclusion 지금까지 통과한 결론 조각. 빈 조각은 대체 문장으로 채운다.
 * @property memoWanted 편집이 산타의 한마디를 장면 오독으로 막아(21판, [RoastPreferences.vetoOf]) 고쳐 쓰기 호출에 맡겨야 하는지. 산타의 한마디는 평소 빈 묶음으로 세지 않고 대체 문장을 쓰지만,
 * 편집 프롬프트(5판)가 drop이면 작가가 다시 쓴다고 알리므로 이때만 빈 묶음으로 센다.
 */
class RoastSheet(
    private val verdictLine: String?,
    private val evidence: EvidenceDrafts,
    private val evidenceFilled: Boolean,
    private val conclusion: ConclusionParts = ConclusionParts(),
    private val rejections: List<String> = emptyList(),
    private val memoWanted: Boolean = false,
) {
    /** 응답 [review]에서 통과한 묶음과 근거 카드로 빈칸을 채운다. 근거 카드 슬롯 수는 [brief]를 따른다. 읽을 수 없는 응답이면 그대로다. */
    fun absorb(review: RoastReview, brief: RoastBrief, rules: RoastRules): RoastSheet {
        val output = review.output ?: return this
        val checks = review.checks
        val start = copy(rejections = emptyList())
        val newVerdict = output.verdictLine.takeIf { verdictLine == null && checks.passed(RoastChecks.VERDICT_LINE_FIELD) }
        val withVerdict = start.copy(verdictLine = verdictLine ?: newVerdict).orIfRejected(start, rules, RoastChecks.VERDICT_LINE_FIELD)
        val withEvidence = withVerdict.withEvidenceFrom(output.evidence, checks, brief, rules).orIfRejected(withVerdict, rules, EvidenceDrafts.FIELD)
        val vetoedMemo = checks.reasonsFor(listOf(ConclusionDraft.MEMO_FIELD)).any { reason -> RoastPreferences.VETOED in reason }
        val asked = if (vetoedMemo) withEvidence.copy(memoWanted = true) else withEvidence
        return ConclusionParts.FIELDS.fold(asked) { sheet, field ->
            if (sheet.conclusion.has(field) || !checks.passed(field)) {
                sheet
            } else {
                sheet.copy(conclusion = sheet.conclusion.with(field, output.conclusion)).orIfRejected(sheet, rules, field, brief)
            }
        }
    }

    /** 아직 채우지 못한 묶음·조각 이름(다시 쓰기 대상). 근거 카드는 한 장이라도 비면 빈 묶음이고, 결론은 칭호·대표·마지막 한 줄을 따로 센다. */
    fun missingFields(): List<String> = listOfNotNull(
        RoastChecks.VERDICT_LINE_FIELD.takeIf { verdictLine == null },
        EvidenceDrafts.FIELD.takeUnless { evidenceFilled },
    ) + conclusion.missingFields() + listOfNotNull(ConclusionDraft.MEMO_FIELD.takeIf { memoWanted && !conclusion.has(ConclusionDraft.MEMO_FIELD) })

    fun isComplete(): Boolean = missingFields().isEmpty()

    /**
     * 고쳐 쓰기 호출을 부를 만큼 빈 필드가 남았는지. 판정 한 줄·근거 카드·칭호·마지막 한 줄([REPAIR_WORTHY]) 가운데 하나라도 비었을 때만 참이다.
     * 대표와 산타의 한마디만 비었으면 서버 대체(본인 말풍선 대표, 구간 고정 문장)로 채워도 덱이 무너지지 않아 호출 하나(리캡 지연)를 아낀다.
     */
    fun needsRepair(): Boolean = missingFields().any { field -> field in REPAIR_WORTHY }

    /** 지금까지 받아 둔 근거 카드. 다시 쓰기 응답의 결론 검사가 대표 사실 칩을 이미 쓴 카드로 볼 때 쓴다. */
    fun keptEvidence(): EvidenceDrafts = evidence

    /** 지금까지 받아 둔 판정 한 줄. 없으면 null이다. 다시 쓰기 응답의 근거 카드가 실릴 판정 한 줄과 같은 밈 틀을 쓰는지 볼 때 쓴다. */
    fun keptVerdict(): String? = verdictLine

    /** 지금까지 받아 둔 결론 조각. 다시 쓰기 응답의 결론 조각이 실릴 대표·칭호·마지막 한 줄과 맞는지 볼 때 쓴다. */
    fun keptConclusion(): ConclusionParts = conclusion

    /**
     * 빠진 묶음과 직전 응답 [review]의 사유로 다시 쓰기 요청을 만든다. 검증은 통과했지만 받아 둔 문장과 겹쳐 받지 않은 사유([rejections])도 싣고,
     * 받아 둔 판정 한 줄·근거 카드·마지막 한 줄·칭호·대표([RoastKept])를 함께 보내 작가가 그것과 맞춰 쓰게 한다.
     */
    fun rewriteFor(review: RoastReview): RoastRewrite {
        val missing = missingFields()
        val reasons = review.checks.reasonsFor(missing + RoastChecks.JSON_FIELD + RoastChecks.DECK_FIELD) + rejections
        return RoastRewrite(missing, reasons, kept())
    }

    /**
     * 빈 필드만 맡기는 좁은 고쳐 쓰기 요청([RoastRepair]). 빈 필드마다 그 필드가 직전 응답 [review]에서 떨어진 사유(받지 않은 사유 포함, 떨어뜨린 사유를 먼저 [MAX_REPAIR_REASONS]개)를 싣고,
     * 근거 카드는 빈 종류마다 더 채울 수와 그 종류에 쓸 수 있는 칩·맞는 줄(받아 둔 칩·줄 제외)을, 대표는 대표로 쓸 수 있는 칩·맞는 줄을 싣는다.
     */
    fun repairFor(review: RoastReview, brief: RoastBrief): RoastRepair {
        val parts = missingFields().flatMap { field -> repairFieldsOf(field, review, brief) }
        return brief.repair(parts.map(RepairPart::field), parts.flatMap(RepairPart::chips).distinctBy(RepairChip::chipKey), kept())
    }

    private fun repairFieldsOf(field: String, review: RoastReview, brief: RoastBrief): List<RepairPart> {
        val failed = (review.checks.reasonsFor(listOf(field)) + rejections.filter { reason -> reason.startsWith(field) })
            .sortedBy { reason -> !RoastSeverity.isHard(reason) }.take(MAX_REPAIR_REASONS)
        val usedLines = evidence.lineIds() + setOfNotNull(conclusion.hero?.heroLineId)
        return when (field) {
            EvidenceDrafts.FIELD -> EvidenceKind.entries.mapNotNull { kind ->
                val gap = brief.slots.countOf(kind) - evidence.countOf(kind)
                RepairPart.of(RepairField(field, kind.key, gap, failed), repairChipsOf(kind, gap, brief, usedLines)).takeIf { gap > 0 }
            }
            ConclusionDraft.HERO_FIELD -> listOf(RepairPart.of(RepairField(field, failed = failed), brief.repairChips(null, emptySet(), evidence.lineIds())))
            else -> listOf(RepairPart(RepairField(field, failed = failed), emptyList()))
        }
    }

    /** 고쳐 쓰기 빈 필드 하나와 그 필드가 쓸 칩. 칩은 요청 맨 위에 모아 한 번만 싣고 필드는 key로 가리킨다. */
    private class RepairPart(val field: RepairField, val chips: List<RepairChip>) {
        companion object {
            fun of(field: RepairField, chips: List<RepairChip>): RepairPart = RepairPart(field.copy(chipKeys = chips.map(RepairChip::chipKey)), chips)
        }
    }

    /**
     * [kind] 빈자리 [gap]장에 맡길 칩. 마지막 깎인 말 자리가 본인 말 입버릇 칩([RoastBrief.quoteCutKey]) 몫으로 남았으면 그 칩만 준다(받을 때 같은 규칙으로 막는다).
     */
    private fun repairChipsOf(kind: EvidenceKind, gap: Int, brief: RoastBrief, usedLines: Set<Int>): List<RepairChip> {
        val chips = brief.repairChips(kind, evidence.chipKeys(), usedLines)
        val quoteCut = brief.quoteCutKey()?.takeIf { key -> kind == EvidenceKind.CUT && gap == 1 && key !in evidence.chipKeys() && evidence.toList().none(EvidenceDraft::isQuotedPhraseCut) }
        return quoteCut?.let { key -> chips.filter { chip -> chip.chipKey == key }.ifEmpty { chips } } ?: chips
    }

    /** 다시 쓰기·고쳐 쓰기 입력에 싣는 받아 둔 판정 한 줄·근거 카드·마지막 한 줄·칭호·대표. */
    private fun kept(): RoastKept {
        val hero = conclusion.hero
        return RoastKept(verdictLine, evidence.toKept(), conclusion.finalLine, conclusion.title, hero?.heroLineId, hero?.heroChipKey?.takeUnless(String::isBlank))
    }

    /**
     * 빈칸을 서버 대체 문장으로 채워 저장할 내용을 만든다. 판정 한 줄은 이 사람에게 정해 준 판정 틀의 대체 문장이다.
     * 근거 카드는 통과한 작가 카드를 쓰고, 빈 슬롯은 칩 후보로 만든 통계 카드(입버릇·튀는 지표 칩)로 채운다.
     * 슬롯이 다 찼어도 근거 카드가 [RoastEvidences.MIN_CARDS]장 아래면 같은 통계 카드로 그 수까지 채운다. 항목 점수 카드는 덱에 실을 때([RoastContent.forDeck])만 쓴다.
     * 작가 문장과 합쳐 덱 전체 유행어가 상한을 넘으면 유행어 없는 고정 문장을 쓴다. 결론은 조각마다 채운다: 받아 둔 칭호·대표·마지막 한 줄·산타의 한마디는 작가 것을 쓰고,
     * 빈 조각만 대체한다. 대체 대표는 본인 말풍선 카드를 먼저 고르고([RoastEvidences.hero]), 대체 칭호는 대표 칩의 칭호 후보([RoastFallback.titleOf]),
     * 대체 마지막 한 줄은 먼저 덱에 정해 준 마지막 한 줄 꼴을 대표 칩으로 채운 순위 자리 문장([RoastBrief.shapedFinal], 13차)이고, 쓸 수 없으면
     * 이 사람의 펀치 틀 후보(시드 순서)에서 판정 한 줄과 펀치가 겹치지 않는 첫 틀의 빈칸을 그 버릇 이름으로 채운 문장이다([RoastBrief.punchFallback]).
     * 채울 수 없으면 그 틀의 고정 문장, 후보가 없으면 구간 고정 문장이다. 받아 둔 산타의 한마디는 마지막 한 줄과 펀치가 겹쳐도 그대로 쓴다(펀치 되풀이는 벌점 규칙이다).
     * 캐릭터 한 줄(19판)은 받아 둔 작가 문장만 싣는다. 없으면 비우고, 캐릭터 카드가 특징으로 엮은 서버 한 줄을 쓴다([com.santacut.application.roast.result.RecapPersonaCard.fallbackLineOf]).
     * 받아 둔 대표 말 줄은 대체 근거 카드 말풍선으로 다시 쓰지 않고, 대체 대표는 근거 카드에 쓰지 않은 같은 칩의 본인 줄이 있으면 그 줄을 띄운다([RoastBrief.freshHeroLine]).
     * 항목 점수를 알면 근거 카드를 덱에 실을 꼴([RoastEvidences.completedFor])로 미리 채워 저장한다. 저장한 내용과 리캡이 보여 주는 내용이 어긋나지 않게 한다
     * (예전에는 선물 덱의 빈 깎인 말 자리를 조회 때만 항목 점수 카드로 채워 저장본에는 없는 카드가 떴다).
     * 저장할 내용에는 'ㅇㅇ만 치는 애' 유형의 근거([RoastBrief.shortReplier])와 대화 종류([RoastBrief.isGroupChat])를 싣는다.
     * 말풍선 없는 항목 점수 깎인 말을 뺀 선물 덱이면 그 표시([RoastContent.cutDropped])도 싣는다.
     * 말풍선이 있는 근거 카드에는 그 줄을 보낸 한국 시각([RoastEvidence.sentAt])을 싣는다(리캡 덱 착한 짓·나쁜 짓 카드의 날짜).
     * 덱 카드가 쓰지 않은 칩으로 착한 짓·나쁜 짓 서버 카드 후보([RoastBrief.sideSpares])도 만들어 둔다. 조회 때 한쪽이 비면 덱이 이 후보로 채운다.
     */
    fun toContent(brief: RoastBrief, fallback: RoastFallback, rules: RoastRules): RoastContent {
        val grade = brief.verdict.grade()
        val band = fallback.bandOf(grade)
        val kept = evidence.toEvidences(brief)
        val written = conclusion.hero
        val stats = brief.fallbackEvidence(fallback, kept, setOfNotNull(written?.heroLineId))
        val joined = kept.plus(stats, if (evidenceFilled) RoastEvidences.MIN_CARDS - kept.size() else stats.size())
        val completed = brief.dimensions?.let { scores -> joined.completedFor(brief.verdict.passed, scores, fallback, brief.avoidsRoom(), brief.seed) } ?: joined
        val cards = brief.withQuoteWords(brief.finishedDeck(completed, fallback, written?.heroLineId, written?.heroChipKey), fallback, rules)
            .withSentAt(brief::reportSentAtOf)
        val hero = cards.hero(brief.heroKey())?.let { card ->
            brief.freshHeroLine(card.chipKey, cards.lineIds(), rules)?.let { line -> card.copy(lineId = line, quote = brief.quoteOf(line)) } ?: card
        }
        val habit = if (written == null) signatureHabit(brief, fallback, hero?.chipKey, hero?.chip) else signatureHabit(brief, fallback, written.heroChipKey, null)
        val plain = isPlain(brief, band, rules, habit)
        val verdictText = verdictLine ?: fallbackVerdict(brief, band, plain, rules, habit)
        val title = conclusion.title ?: habit?.title
        val clashText = (listOf(verdictText) + cards.toList().map(RoastEvidence::line)).joinToString(SPACE)
        val finalText = conclusion.finalLine ?: brief.shapedFinal(written?.heroChipKey ?: hero?.chipKey, rules)
            ?: brief.punchFallback(clashText, plain, rules, habit?.habit, habit?.phrase, title) ?: band.finalLine(plain)
        val base = written?.let { draft -> fallback.conclusionOf(grade, null, finalText).withHero(draft, brief) } ?: fallback.conclusionOf(grade, hero, finalText)
        val memo = conclusion.memo
        return RoastContent(
            brief.verdict.key(),
            RoastText.of(verdictLine, verdictText),
            cards,
            base.copy(
                title = RoastText.of(conclusion.title, title ?: band.title),
                finalLine = RoastText.of(conclusion.finalLine, finalText),
                santaMemo = RoastText.of(memo, habit?.memo ?: fallback.memoOf(null, null, brief.seed, emptyList())),
                personaLine = conclusion.persona?.let { line -> RoastText(line, RoastSource.AI) },
            ),
            shortReplier = brief.shortReplier.takeIf { replier -> replier },
            groupChat = brief.isGroupChat(),
            cutDropped = true.takeIf { brief.verdict.passed && completed.countOf(EvidenceKind.CUT) > 0 && cards.countOf(EvidenceKind.CUT) == 0 },
            phraseFirsts = brief.phraseFirsts.takeUnless(PhraseFirstQuotes::isEmpty),
            spares = brief.sideSpares(fallback, cards),
        )
    }

    /**
     * 대체 결론을 만들 대표 버릇. 대표 칩 [chipKey](고마워 칩이 아닐 때, 칩 값 [chip]), 없으면 대표 사실 칩([RoastBrief.signatureKey])이다.
     * 칩별 문구가 없는 칩이면 null이고, 이때는 구간 고정 칭호와 틀의 고정 문장을 쓴다. 대체 산타의 한마디도 이 버릇으로 만든다.
     */
    private fun signatureHabit(brief: RoastBrief, fallback: RoastFallback, chipKey: String?, chip: RoastChip?): SignatureHabit? {
        val key = chipKey?.takeUnless { key -> key.isBlank() || key == ThanksFactSpec.KEY } ?: brief.signatureKey() ?: return null
        val shown = chip?.takeIf { chipKey == key } ?: brief.chipOf(key) ?: return null
        val title = fallback.titleOf(key, shown, brief.seed) ?: return null
        val memo = fallback.memoOf(key, shown, brief.seed, brief.chipTextsOf(key).ifEmpty { listOf(shown.label) })
        return SignatureHabit(title, fallback.habitOf(key, shown, brief.seed), shown.quotedPhrase(), memo)
    }

    /** 작가 문장과 대체 문장을 합쳐 덱 전체 유행어가 상한을 넘으면 유행어 없는 대체 문장을 쓴다. */
    private fun isPlain(brief: RoastBrief, band: RoastBandCopy, rules: RoastRules, habit: SignatureHabit?): Boolean {
        val verdictText = verdictLine ?: assignedVerdict(brief, band, rules, habit)
        val finalText = conclusion.finalLine ?: brief.punchFallback(verdictText, false, rules, habit?.habit, habit?.phrase, habit?.title) ?: band.finalLine
        val fallbackSlang = (if (verdictLine == null) rules.slangCountIn(verdictText) else 0) +
            (if (conclusion.finalLine == null) rules.slangCountIn(finalText) else 0)
        return slangCount(rules) + fallbackSlang > rules.slang.maxPerDeck
    }

    /**
     * 이 사람에게 정해 준 판정 틀의 대체 문장. 틀의 빈칸을 대표 버릇 [habit]으로 채워 판정 한 줄 상한 안이면 그 문장이고('올해 너는 겨우 통과야~'처럼
     * 구간만 되읽는 문장 대신 버릇을 찌른다), 채울 수 없으면 틀의 고정 문장, 정해 준 틀이 없으면 구간 고정 문장이다. 닳은 끝말 틀([PunchTemplate.isWorn])이면 유행어 없는 구간 틀에 버릇을 넣은 문장이다. 판정 한 줄도 사람마다 다른 유행어 가족을 쓴다.
     */
    private fun assignedVerdict(brief: RoastBrief, band: RoastBandCopy, rules: RoastRules, habit: SignatureHabit?): String {
        val punch = brief.verdictPunch ?: return band.verdictLine
        if (punch.isWorn(rules)) return band.plainVerdictLine(habit?.habit)
        val filled = punch.filledWith(habit?.habit, habit?.phrase, habit?.title)
        return filled?.takeIf { text -> RoastTextKind.VERDICT_LINE.lengthProblemOf(text) == null } ?: punch.fallback
    }

    /**
     * 대체 판정 한 줄. [plain]이면 유행어 없는 구간 틀에 대표 버릇을 넣은 문장([RoastBandCopy.plainVerdictLine]), 아니면 정해 준 판정 틀의 대체 문장이다.
     * 작가 결론 마지막 한 줄과 펀치 표지가 겹치면 유행어 없는 판정 한 줄을 쓴다.
     */
    private fun fallbackVerdict(brief: RoastBrief, band: RoastBandCopy, plain: Boolean, rules: RoastRules, habit: SignatureHabit?): String {
        val plainLine = band.plainVerdictLine(habit?.habit)
        val text = if (plain) plainLine else assignedVerdict(brief, band, rules, habit)
        val clashes = conclusion.finalLine?.let { written -> rules.punchClashIn(text, written) } != null
        return if (clashes) plainLine else text
    }

    /** 응답 근거 카드 [drafts] 가운데 통과한 카드로 빈 슬롯을 채운 시트. 받지 않은 카드의 사유를 남긴다. 이미 다 찼으면 그대로다. */
    private fun withEvidenceFrom(drafts: EvidenceDrafts, checks: RoastChecks, brief: RoastBrief, rules: RoastRules): RoastSheet {
        if (evidenceFilled) return this
        val intake = evidence.absorbed(drafts, checks, brief, rules, conclusion.hero?.heroLineId, listOfNotNull(verdictLine) + conclusion.texts())
        return copy(evidence = intake.kept, evidenceFilled = intake.kept.fills(brief.slots), rejections = rejections + intake.reasons)
    }

    private fun copy(
        verdictLine: String? = this.verdictLine,
        evidence: EvidenceDrafts = this.evidence,
        evidenceFilled: Boolean = this.evidenceFilled,
        conclusion: ConclusionParts = this.conclusion,
        rejections: List<String> = this.rejections,
        memoWanted: Boolean = this.memoWanted,
    ): RoastSheet = RoastSheet(verdictLine, evidence, evidenceFilled, conclusion, rejections, memoWanted)

    private fun slangCount(rules: RoastRules): Int =
        (verdictLine?.let(rules::slangCountIn) ?: 0) + evidence.slangCount(rules) + conclusion.slangCount(rules)

    /**
     * 덱 전체 유행어가 상한을 넘거나 결론 조각끼리 어긋나면([ConclusionParts.pairProblem]) [previous]에 [field]를 받지 않은 사유를 더해 돌려준다.
     * 판정 한 줄과 마지막 한 줄의 펀치 되풀이, 밈 틀 되풀이, 산타의 한마디 펀치 되풀이는 벌점 규칙([RoastSeverity.SOFT])이라 받지 않을 까닭이 아니다.
     * 더한 것이 없으면(이미 있던 묶음) 그대로다.
     */
    private fun orIfRejected(previous: RoastSheet, rules: RoastRules, field: String, brief: RoastBrief? = null): RoastSheet {
        val count = slangCount(rules)
        val pair = brief?.let { input -> conclusion.pairProblem(input, rules) }?.takeIf(RoastSeverity::isHard)
        val reason = when {
            pair != null -> "$field $pair"
            count > rules.slang.maxPerDeck -> "$field 받아 둔 문장과 합쳐 덱 전체 유행어가 ${rules.slang.maxPerDeck}개를 넘어(${count}개) 받지 않았다"
            else -> null
        }
        return if (reason == null) this else previous.copy(rejections = rejections + reason)
    }

    companion object {
        /** 아무것도 통과하지 못한 처음 상태. 작가를 부르지 않으면 이대로 대체 문장만 쓴다. */
        val EMPTY = RoastSheet(null, EvidenceDrafts.EMPTY, false)
        private const val SPACE = " "

        /** 고쳐 쓰기 요청에서 필드마다 싣는 떨어진 사유 수 상한(입력 토큰 상한). */
        private const val MAX_REPAIR_REASONS = 4

        /** 비면 고쳐 쓰기 호출을 부르는 필드. 이 밖의 빈 필드(대표, 산타의 한마디)는 서버 대체로 채운다. */
        private val REPAIR_WORTHY = setOf(
            RoastChecks.VERDICT_LINE_FIELD, EvidenceDrafts.FIELD, ConclusionDraft.TITLE_FIELD, ConclusionDraft.FINAL_LINE_FIELD,
        )
    }
}
