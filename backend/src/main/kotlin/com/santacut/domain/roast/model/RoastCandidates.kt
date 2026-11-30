package com.santacut.domain.roast.model

/**
 * 작가가 필드마다 낸 문장 후보([RoastOptions]) 가운데 실을 문장을 고르는 규칙(작가 프롬프트 15판).
 * 후보마다 실제 검증 사유를 재서 떨어뜨리는 사유([RoastSeverity.HARD])가 없는 것 가운데 벌점([RoastSeverity.penaltyOf])이 가장 적은 것을 고르고,
 * 같으면 앞 후보를 고른다. 모두 떨어지면 벌점이 가장 적은 후보를 남겨 검증이 그 필드를 떨어뜨리게 한다(사유가 다시 쓰기 요청에 실린다).
 * 필드끼리 걸린 검사가 있어 판정 한 줄 → 근거 카드(앞 카드부터) → 칭호 → 마지막 한 줄 → 산타의 한마디 순서로, 앞에서 고른 문장을 문맥으로 삼아 고른다.
 * 14판처럼 후보가 하나뿐이면 그 문장 그대로다.
 *
 * 17판부터 편집 호출([RoastEditRequest])이 필드마다 고른 후보와 다듬은 문장을 [RoastPreferences]로 넘긴다. 그 필드는 떨어지지 않는 후보 가운데
 * 편집이 앞세운 문장을 벌점보다 먼저 고르고, 다듬은 문장도 다른 후보와 똑같이 모든 검증을 거친다(떨어지면 편집이 고른 후보, 그것도 떨어지면 벌점 순서다).
 * 편집에 넘길 후보 목록([choose])도 같은 순서·같은 문맥으로 잰다.
 */
object RoastCandidates {
    /**
     * 응답 [output](대표 말을 바꿔 끼운 것)의 문장을 후보 [options]에서 고른 응답. 줄 번호·칩·대표는 [output] 것을 그대로 둔다.
     * [kept]는 다시 쓰기 때 앞 응답에서 받아 둔 문장이다. 검증([RoastChecks.of])이 보는 문맥과 같게 맞춘다. [preferences]는 편집이 앞세운 문장이다.
     */
    fun pick(
        output: RoastOutput,
        options: RoastOptions,
        brief: RoastBrief,
        rules: RoastRules,
        kept: Kept = Kept(),
        preferences: RoastPreferences = RoastPreferences.NONE,
    ): RoastOutput = choose(output, options, brief, rules, kept, preferences).output

    /**
     * [pick]과 같이 고른 응답과, 편집 호출에 넘길 필드별 후보·검증 사유([CandidatePick.fields]). 근거 카드는 한 줄 후보마다 가장 덜 걸린 라벨과 짝지은 것을 한 줄 후보로 본다.
     */
    fun choose(
        output: RoastOutput,
        options: RoastOptions,
        brief: RoastBrief,
        rules: RoastRules,
        kept: Kept = Kept(),
        preferences: RoastPreferences = RoastPreferences.NONE,
    ): CandidatePick {
        val fields = mutableListOf<FieldCandidates>()
        val verdictField = RoastChecks.VERDICT_LINE_FIELD
        val verdict = best(preferences.ordered(verdictField, options.verdictLines.ifEmpty { listOf(output.verdictLine) }), { text -> preferences.rankOf(verdictField, text) }) { text ->
            RoastChecks.verdictProblemsOf(text, brief, rules)
        }
        fields += FieldCandidates.of(verdictField, textsOf(verdict))
        val shippedVerdict = kept.verdict ?: verdict.chosen.value.takeIf { verdict.chosen.passes }
        val frame = Frame(verdict.chosen.value, kept.conclusion.hero?.heroLineId, listOfNotNull(shippedVerdict) + kept.conclusion.texts())
        val evidence = pickEvidence(output.evidence, options, brief, rules, frame, kept.evidence, preferences, fields)
        val passing = evidence.passing(evidence.checks(brief, rules, frame.verdictLine, frame.heroLineId, frame.texts))
        val context = ConclusionContext(verdict.chosen.value, evidence, passing, kept.evidence, kept.conclusion, kept.verdict)
        val conclusion = pickConclusion(output.conclusion, options, brief, rules, context, preferences, fields)
        return CandidatePick(RoastOutput(verdict.chosen.value, evidence, conclusion), fields)
    }

    /**
     * 근거 카드마다 라벨·한 줄 후보 짝 가운데 고른다. 앞 카드와의 겹침은 앞 응답에서 받아 둔 카드 [kept]와, 앞에서 고른 카드 가운데 제 검증을 통과한 것과 견준다.
     * 고쳐 쓰기 응답의 카드가 받아 둔 카드와 같은 낱말·라벨 첫머리를 쓰는 후보보다 겹치지 않는 후보를 앞세우게 한다.
     */
    private fun pickEvidence(
        drafts: EvidenceDrafts,
        options: RoastOptions,
        brief: RoastBrief,
        rules: RoastRules,
        frame: Frame,
        kept: EvidenceDrafts,
        preferences: RoastPreferences,
        fields: MutableList<FieldCandidates>,
    ): EvidenceDrafts {
        val chosen = mutableListOf<EvidenceDraft>()
        val passing = kept.toList().toMutableList()
        drafts.toList().forEachIndexed { index, draft ->
            val field = EvidenceDrafts.fieldOf(index)
            val cardOptions = options.cardAt(index)
            val candidates = cardOptions.copy(lines = preferences.ordered(field, cardOptions.lines.ifEmpty { listOf(draft.line) })).draftsFor(draft)
            val card = best(candidates, { candidate -> preferences.rankOf(field, candidate.line) }) { candidate ->
                EvidenceDrafts(passing.toList()).problemsOf(candidate, brief, rules, frame.verdictLine, frame.heroLineId, frame.texts)
            }
            fields += FieldCandidates.ofCards(field, draft.chipKey, draft.lineId, card.all.mapIndexed { position, scored -> CandidateText(position, scored.value.line, scored.reasons) })
            chosen += card.chosen.value
            if (card.chosen.passes) passing += card.chosen.value
        }
        return EvidenceDrafts(chosen)
    }

    /** 칭호, 마지막 한 줄(고른 칭호와 함께), 산타의 한마디(고른 칭호·마지막 한 줄과 함께) 순서로 고른다. */
    private fun pickConclusion(
        draft: ConclusionDraft,
        options: RoastOptions,
        brief: RoastBrief,
        rules: RoastRules,
        context: ConclusionContext,
        preferences: RoastPreferences,
        fields: MutableList<FieldCandidates>,
    ): ConclusionDraft {
        val titleField = ConclusionDraft.TITLE_FIELD
        val title = best(preferences.ordered(titleField, options.titles.ifEmpty { listOf(draft.title) }), { text -> preferences.rankOf(titleField, text) }) { text ->
            reasonsOf(draft.copy(title = text).checks(brief, rules, context), titleField)
        }
        fields += FieldCandidates.of(titleField, textsOf(title))
        val finalField = ConclusionDraft.FINAL_LINE_FIELD
        val finalLine = best(preferences.ordered(finalField, options.finalLines.ifEmpty { listOf(draft.finalLine) }), { text -> preferences.rankOf(finalField, text) }) { text ->
            reasonsOf(draft.copy(title = title.chosen.value, finalLine = text).checks(brief, rules, context), finalField)
        }
        fields += FieldCandidates.of(finalField, textsOf(finalLine))
        val memoField = ConclusionDraft.MEMO_FIELD
        val memo = best(preferences.ordered(memoField, options.memos.ifEmpty { listOf(draft.santaMemo) }), { text -> preferences.rankOf(memoField, text) }) { text ->
            draft.copy(title = title.chosen.value, finalLine = finalLine.chosen.value, santaMemo = text).memoCheck(brief, rules, context).reasons
        }
        fields += FieldCandidates.of(memoField, textsOf(memo))
        return draft.copy(title = title.chosen.value, finalLine = finalLine.chosen.value, santaMemo = memo.chosen.value)
    }

    private fun textsOf(ranked: Ranked<String>): List<CandidateText> = ranked.all.mapIndexed { position, scored -> CandidateText(position, scored.value, scored.reasons) }

    private fun reasonsOf(checks: List<RoastCheck>, field: String): List<String> = checks.filter { check -> check.field == field }.flatMap(RoastCheck::reasons)

    /**
     * 후보 [candidates] 가운데 떨어지지 않는 것을 먼저, 그다음 편집이 앞세운 순위([rankOf], 편집이 없으면 모두 같다), 그다음 벌점이 적은 것, 그다음 앞 후보를 고른다.
     * 후보가 비면 쓰지 않는다(늘 하나 이상 넘긴다).
     */
    private fun <T> best(candidates: List<T>, rankOf: (T) -> Int, problems: (T) -> List<String>): Ranked<T> {
        val scored = candidates.map { candidate -> Scored(candidate, problems(candidate)) }
        val chosen = scored.withIndex()
            .minWith(compareBy({ (_, item) -> !item.passes }, { (_, item) -> rankOf(item.value) }, { (_, item) -> item.penalty }, { (index, _) -> index }))
            .value
        return Ranked(scored, chosen)
    }

    /** 다시 쓰기 때 앞 응답에서 받아 둔 근거 카드 [evidence], 결론 조각 [conclusion], 판정 한 줄 [verdict]. */
    data class Kept(
        val evidence: EvidenceDrafts = EvidenceDrafts.EMPTY,
        val conclusion: ConclusionParts = ConclusionParts(),
        val verdict: String? = null,
    )

    /** 근거 카드 검사의 문맥: 이 응답 판정 한 줄 [verdictLine], 받아 둔 대표 말 줄 [heroLineId], 밈 틀 되풀이를 견줄 실릴 덱 문장 [texts]. */
    private data class Frame(val verdictLine: String, val heroLineId: Int?, val texts: List<String>)

    /** 후보 하나와 그 검증 사유. */
    private class Scored<T>(val value: T, val reasons: List<String>) {
        val passes: Boolean = reasons.none(RoastSeverity::isHard)
        val penalty: Int = RoastSeverity.penaltyOf(reasons)
    }

    /** 잰 후보 전부 [all]와 고른 후보 [chosen]. */
    private class Ranked<T>(val all: List<Scored<T>>, val chosen: Scored<T>)
}
