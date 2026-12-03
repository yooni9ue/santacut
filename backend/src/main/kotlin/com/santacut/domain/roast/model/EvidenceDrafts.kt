package com.santacut.domain.roast.model

import tools.jackson.databind.JsonNode

/** 작가 응답의 근거 카드 목록(evidence), 또는 여러 응답에서 통과해 모은 근거 카드. 배열이 아니면 빈 목록이다. */
class EvidenceDrafts(private val values: List<EvidenceDraft>) {
    fun size(): Int = values.size

    fun toList(): List<EvidenceDraft> = values.toList()

    /**
     * 이 카드들(앞서 고른, 제 검증을 통과한 카드) 뒤에 [draft]를 놓을 때의 검증 사유. 카드 제 검증([EvidenceDraft.problems])과 앞 카드와의 겹침([checks]와 같은 기준)이다.
     * 후보 고르기([RoastCandidates])가 카드 후보마다 이 사유로 떨어지는지와 벌점을 잰다.
     */
    fun problemsOf(draft: EvidenceDraft, brief: RoastBrief, rules: RoastRules, verdictLine: String, heroLineId: Int?, frameTexts: List<String>): List<String> =
        draft.problems(brief, rules) + duplicatesOf(draft, brief, rules, verdictLine, heroLineId, frameTexts)

    /** 고른 본인 줄 번호(말풍선 없는 카드는 뺀다). */
    fun lineIds(): Set<Int> = values.mapNotNull(EvidenceDraft::lineId).toSet()

    /**
     * kind별 개수가 서버 슬롯 수([RoastBrief.slots])와 같은지, 본인 말 입버릇 칩([RoastBrief.quoteCutKey])이 있으면 깎인 말 한 장이
     * 그 칩에 본인 말풍선을 붙였는지 본 검증(필드 evidence). 본인 말 깎인 말이 없으면 첫 응답부터 다시 쓰기 사유로 알린다.
     */
    fun countCheck(brief: RoastBrief): RoastCheck = RoastCheck(
        FIELD,
        EvidenceKind.entries.mapNotNull { kind ->
            val actual = values.count { draft -> draft.kind() == kind }
            "${kind.key} ${actual}개(${brief.slots.countOf(kind)}개여야 한다)".takeUnless { actual == brief.slots.countOf(kind) }
        } + listOfNotNull("모르는 kind가 있다".takeIf { values.any { draft -> draft.kind() == null } }, quoteCutMissing(brief)),
    )

    /** 본인 말 입버릇 칩이 있는데 그 칩을 쓴 카드도, 본인 말을 붙인 입버릇 깎인 말도 없을 때의 사유. 없으면 null이다. */
    private fun quoteCutMissing(brief: RoastBrief): String? {
        val key = brief.quoteCutKey() ?: return null
        if (key in chipKeys() || values.any(EvidenceDraft::isQuotedPhraseCut)) return null
        return "cut 한 장은 본인 말풍선을 붙인 입버릇 칩($key, line_id 필수)으로 쓴다"
    }

    /**
     * 카드마다의 검증(필드 evidence[0]~). 앞 카드와 같은 line_id·chip_key를 다시 쓰거나, 앞 카드 한 줄의 낱말을 되풀이하거나,
     * 라벨 첫머리가 앞 라벨과 같거나 판정 한 줄 [verdictLine]을 옮긴 라벨이면 떨어진다. 짧은 덱에서는 받아 둔 대표 말 줄 [heroLineId]도 다시 쓰지 않는다.
     * 앞 카드는 제 검증([EvidenceDraft.problems])을 통과한 카드만 견준다. 떨어질 카드 때문에 멀쩡한 뒤 카드까지 떨어지지 않게 한다.
     * 밈 틀 되풀이는 앞 카드와 실릴 덱 문장 [frameTexts](실릴 판정 한 줄, 받아 둔 결론 조각)에만 견준다.
     */
    fun checks(brief: RoastBrief, rules: RoastRules, verdictLine: String = "", heroLineId: Int? = null, frameTexts: List<String> = emptyList()): List<RoastCheck> {
        val problems = values.map { draft -> draft.problems(brief, rules) }
        return values.mapIndexed { index, draft ->
            val previous = values.take(index).filterIndexed { earlier, _ -> problems[earlier].none(RoastSeverity::isHard) }
            RoastCheck(fieldOf(index), problems[index] + EvidenceDrafts(previous).duplicatesOf(draft, brief, rules, verdictLine, heroLineId, frameTexts))
        }
    }

    /** kind별 개수가 슬롯 수 [slots]와 모두 같은지. */
    fun fills(slots: RoastSlots): Boolean = EvidenceKind.entries.all { kind -> countOf(kind) == slots.countOf(kind) }

    /**
     * 이 카드들에 응답 근거 카드 [response] 가운데 카드 검증 [checks]를 통과한 것을 더한다. 한 장이 떨어져도 나머지는 남긴다.
     * kind별 슬롯 수([RoastBrief.slots])를 넘거나 이미 받은 카드와 line_id·chip_key·문장이 겹치는 카드는 더하지 않고, 그 사유를 결과에 남긴다.
     * 다시 쓰기 응답이 이미 받은 카드를 그대로 다시 내면 사유 없이 건너뛰고, 떨어졌던 자리만 새 카드로 찬다.
     */
    fun absorbed(
        response: EvidenceDrafts,
        checks: RoastChecks,
        brief: RoastBrief,
        rules: RoastRules,
        heroLineId: Int? = null,
        deckTexts: List<String> = emptyList(),
    ): EvidenceIntake =
        response.values.withIndex()
            .filter { (index, _) -> checks.passed(fieldOf(index)) }
            .sortedBy { (_, draft) -> draft.chipKey == ThanksFactSpec.KEY }
            .fold(EvidenceIntake(this, emptyList())) { intake, (index, draft) ->
                val reasons = RoastSeverity.hardOf(intake.kept.rejectionsOf(draft, brief, rules, heroLineId, deckTexts))
                when {
                    reasons.isEmpty() -> EvidenceIntake(EvidenceDrafts(intake.kept.values + draft), intake.reasons)
                    draft in intake.kept.values -> intake
                    else -> EvidenceIntake(intake.kept, intake.reasons + reasons.map { reason -> "${fieldOf(index)} $KEPT_PREFIX$reason" })
                }
            }

    /** 카드 라벨. 결론 칭호가 라벨과 같은 줄기를 되풀이하는지 볼 때 쓴다. */
    fun labels(): List<String> = values.map(EvidenceDraft::label)

    /** 카드 한 줄. 칭호가 실릴 카드의 낱말을 받아 쓰는지 볼 때 쓴다. */
    fun lines(): List<String> = values.map(EvidenceDraft::line)

    /** 카드마다의 검증 [checks]를 통과한 카드. 결론 조각의 근거로 실릴 카드만 쓸 때 쓴다. */
    fun passing(checks: List<RoastCheck>): EvidenceDrafts =
        EvidenceDrafts(values.filterIndexed { index, _ -> checks.any { check -> check.field == fieldOf(index) && check.passed } })

    /** 쓴 칩 key. 대표 사실 칩을 썼는지 볼 때 쓴다. */
    fun chipKeys(): Set<String> = values.map(EvidenceDraft::chipKey).toSet()

    /** 다시 쓰기 입력에 싣는 받아 둔 카드. */
    fun toKept(): List<KeptCard> = values.map(EvidenceDraft::toKept)

    /** 문장에 쓴 허용 유행어 수. */
    fun slangCount(rules: RoastRules): Int = values.sumOf { draft -> rules.slangCountIn(draft.label) + rules.slangCountIn(draft.line) }

    /** 검증을 통과한 카드를 저장할 근거로 바꾼다. 덱 순서(이유, 깎인 말, 살아남은 말, 같은 종류 안에서는 고마워 칩을 맨 뒤)로 줄 세운다. */
    fun toEvidences(brief: RoastBrief): RoastEvidences = RoastEvidences(values.mapNotNull { draft -> draft.toEvidence(brief) }).inDeckOrder()

    /**
     * [draft]를 받지 않는 사유. 슬롯이 찼거나, 이미 받은 카드와 line_id·chip_key·문장이 겹치거나, 본인 말 입버릇 카드 몫으로 남긴 마지막 깎인 말 자리를
     * 다른 카드로 채우려 하면 그 사유이고, 받을 수 있으면 빈 목록이다.
     */
    private fun rejectionsOf(draft: EvidenceDraft, brief: RoastBrief, rules: RoastRules, heroLineId: Int?, deckTexts: List<String>): List<String> {
        val kind = draft.kind() ?: return listOf("모르는 kind(${draft.kindKey})")
        val full = "${kind.key} 슬롯이 이미 찼다".takeUnless { countOf(kind) < brief.slots.countOf(kind) }
        return listOfNotNull(full, quoteCutProblem(draft, kind, brief)) + duplicatesOf(draft, brief, rules, "", heroLineId, deckTexts)
    }

    /**
     * 마지막 깎인 말 자리를 본인 말 입버릇 카드([RoastBrief.quoteCutKey])가 아닌 카드로 채우려 하는 사유. 받아 둔 깎인 말에 그런 카드가 이미 있거나,
     * 그 입버릇 칩을 다른 카드가 이미 썼거나, 깎인 말이 아니면 보지 않는다. 석탄 덱 깎인 말 세 장이 모두 말풍선 없는 지표 칩으로 차던 문제를 막는다.
     */
    private fun quoteCutProblem(draft: EvidenceDraft, kind: EvidenceKind, brief: RoastBrief): String? {
        if (kind != EvidenceKind.CUT || draft.isQuotedPhraseCut() || values.any(EvidenceDraft::isQuotedPhraseCut)) return null
        if (countOf(EvidenceKind.CUT) + 1 < brief.slots.cut) return null
        val key = brief.quoteCutKey()?.takeIf { key -> key !in chipKeys() } ?: return null
        return "마지막 cut 자리는 본인 말풍선을 붙인 입버릇 칩($key, line_id 필수)으로 채운다"
    }

    /**
     * [draft]가 이 카드들과 겹치는 사유(같은 line_id·chip_key, 깎인 말과 이유·살아남은 말이 같은 버릇, 같은 편 카드와 같은 이야기, 방 낱말로 연 둘째 박자 되풀이, 칭찬만 한 칭찬 카드,
     * 낱말 되풀이, 라벨 첫머리, 라벨 되풀이 줄기, 판정 한 줄을 옮긴 라벨). 없으면 빈 목록이다.
     */
    private fun duplicatesOf(
        draft: EvidenceDraft,
        brief: RoastBrief,
        rules: RoastRules,
        verdictLine: String,
        heroLineId: Int?,
        deckTexts: List<String> = emptyList(),
    ): List<String> =
        listOfNotNull(
            "앞 근거와 같은 line_id(${draft.lineId})".takeIf { draft.lineId != null && values.any { kept -> kept.lineId == draft.lineId } },
            "짧은 덱이라 받아 둔 대표 말과 같은 line_id(${draft.lineId})는 쓰지 않는다".takeIf {
                heroLineId != null && draft.lineId == heroLineId && brief.slots.total() <= RoastEvidences.MIN_CARDS
            },
            "앞 근거와 같은 chip_key(${draft.chipKey})".takeIf { values.any { kept -> kept.chipKey == draft.chipKey } },
            "$LABEL: 앞 카드와 똑같은 라벨을 다시 썼다".takeIf { values.any { kept -> TextProblems.sameText(draft.label, kept.label) } },
            "$LINE: 앞 카드와 똑같은 한 줄을 다시 썼다".takeIf { values.any { kept -> TextProblems.sameText(draft.line, kept.line) } },
            oppositeTopicProblem(draft, brief),
            sameThemeProblem(draft, brief),
            roomPunchProblem(draft, rules),
            undercutProblem(draft, brief, rules),
            frameProblem(draft, rules, deckTexts),
            denialRepeatProblem(draft, rules, deckTexts),
        ) + TextProblems.repeated(draft.line, values.map(EvidenceDraft::line), brief.chipTextsOf(draft.chipKey)).labeled(LINE) +
            TextProblems.sharedLabel(draft.label, values.map(EvidenceDraft::label), verdictLine, rules.labelSuffix).labeled(LABEL) +
            TextProblems.repeatedStem(draft.label, values.map(EvidenceDraft::label), rules).labeled(LABEL)

    fun countOf(kind: EvidenceKind): Int = values.count { draft -> draft.kind() == kind }

    /**
     * [draft]가 같은 편 카드(이유끼리, 깎인 말끼리)와 같은 이야기를 하는 사유([RoastBrief.sharesHabit]). 같은 버릇 묶음('고마워' 칩과 따뜻한 말 칩)이거나
     * 한쪽 입버릇이 다른 쪽 말풍선에 든 경우('확인' 칩과 '입금 확인했어 고마워')다. 고맙다는 카드 세 장처럼 한 덱이 한 이야기만 되풀이하지 않게 한다.
     */
    private fun sameThemeProblem(draft: EvidenceDraft, brief: RoastBrief): String? {
        val cut = draft.isCut() ?: return null
        val quote = draft.lineId?.let(brief::quoteOf)
        val twin = values.firstOrNull { kept ->
            kept.chipKey != draft.chipKey && kept.isCut() == cut && brief.sharesHabit(draft.chipKey, quote, kept.chipKey, kept.lineId?.let(brief::quoteOf))
        } ?: return null
        return "앞 카드와 같은 이야기(${twin.chipKey})를 되풀이한다(다른 버릇을 고른다)"
    }

    /**
     * [draft]가 덱의 마지막 칭찬 카드(이유·살아남은 말 자리를 다 채우는 카드)인데 이 카드와 앞 칭찬 카드의 펀치 박자가 모두 칭찬 평가 낱말([RoastRules.praiseIn])을 쓰는 사유.
     * 덱마다 칭찬 카드 한 장은 칭찬을 놀림으로 비틀어야 한다('고마워 적립 중. 이 정도면 고마움 연체료 받아야 함.'). 칭찬 자리가 없거나 깎인 말이면 보지 않는다.
     */
    private fun undercutProblem(draft: EvidenceDraft, brief: RoastBrief, rules: RoastRules): String? {
        if (draft.isCut() != false) return null
        val praised = values.filter { kept -> kept.isCut() == false }
        val praiseSlots = brief.slots.reason + brief.slots.keep
        if (praiseSlots < MIN_PRAISE_SLOTS || praised.size + 1 != praiseSlots) return null
        return PRAISE_ONLY.takeIf { allPraise((praised + draft).map(EvidenceDraft::line), rules) }
    }

    /**
     * [draft]가 앞 카드나 덱의 다른 문장 [deckTexts](판정 한 줄, 받아 둔 결론)와 같은 허용 유행어·밈 틀을 다시 쓰는 사유. 틀마다 덱에 한 번만 쓴다.
     * 덱에 정해 주는 밈 틀([RoastRules.isFrameStem])을 두 번 쓰면 떨어지고(13차), 다른 유행어 되풀이는 벌점이다.
     */
    private fun frameProblem(draft: EvidenceDraft, rules: RoastRules, deckTexts: List<String>): String? {
        val used = (values.flatMap { kept -> listOf(kept.label, kept.line) } + deckTexts).flatMap(rules::slangStemsIn).toSet()
        val frame = (rules.slangStemsIn(draft.label) + rules.slangStemsIn(draft.line)).firstOrNull(used::contains) ?: return null
        if (rules.isFrameStem(frame)) return "덱에서 밈 틀($frame)을 두 번 썼다(밈 틀은 덱에 한 번만 쓴다)"
        return "덱에서 같은 밈 틀($frame)을 다시 썼다(틀마다 덱에 한 번만 쓴다)"
    }

    /**
     * [draft]가 부인 꼬리표('~한 건 아님')를 쓰는데 앞 카드나 덱의 다른 문장 [deckTexts]도 이미 쓴 사유(벌점, 작가 프롬프트 17판). 11차 실측에서 네 덱이 일곱 번 썼다. 덱에 한 번까지다.
     */
    private fun denialRepeatProblem(draft: EvidenceDraft, rules: RoastRules, deckTexts: List<String>): String? {
        if (!rules.hasDenialTag(draft.line)) return null
        val earlier = (values.map(EvidenceDraft::line) + deckTexts).any(rules::hasDenialTag)
        return "덱에서 부인 꼬리표를 또 썼다(덱에 한 번까지, 다른 펀치로 맺는다)".takeIf { earlier }
    }

    /** [draft]의 둘째 박자가 앞 카드처럼 방 낱말(방, 단톡, 분위기, 공기)로 열리는 사유([RoastRules.opensWithRoom]). 한 덱에서 '방 공기 ~해짐' 꼴은 한 장까지다. */
    private fun roomPunchProblem(draft: EvidenceDraft, rules: RoastRules): String? {
        val punch = TextProblems.beatsOf(draft.line, rules).drop(1).lastOrNull() ?: return null
        if (!rules.opensWithRoom(punch)) return null
        val earlier = values.any { kept -> TextProblems.beatsOf(kept.line, rules).drop(1).lastOrNull()?.let(rules::opensWithRoom) == true }
        return "둘째 박자를 또 방·단톡·분위기·공기로 열었다(덱에서 한 장만, 나머지는 사람이나 물건이 주어인 펀치로 쓴다)".takeIf { earlier }
    }

    /**
     * [draft]가 반대편 카드(깎인 말 ↔ 이유·살아남은 말)와 같은 버릇을 말하는 사유([RoastBrief.sharesHabit]). 같은 버릇 묶음이거나,
     * 한쪽 입버릇 칩의 입버릇이 다른 쪽 말풍선에 든 경우다. 깎은 버릇을 살아남은 말로 다시 띄우거나, '언제 가능?'을 칭찬하고 '가능'을 깎지 않게 한다.
     */
    private fun oppositeTopicProblem(draft: EvidenceDraft, brief: RoastBrief): String? {
        val cut = draft.isCut() ?: return null
        val quote = draft.lineId?.let(brief::quoteOf)
        val clash = values.firstOrNull { kept ->
            kept.isCut()?.let { keptCut -> keptCut != cut } == true &&
                brief.sharesHabit(draft.chipKey, quote, kept.chipKey, kept.lineId?.let(brief::quoteOf))
        } ?: return null
        return "깎인 말과 이유·살아남은 말이 같은 버릇(${brief.topicOf(draft.chipKey).takeUnless { clash.chipKey == draft.chipKey } ?: draft.chipKey})을 쓴다"
    }

    companion object {
        val EMPTY = EvidenceDrafts(emptyList())
        const val FIELD = "evidence"
        private const val KIND = "kind"
        private const val LINE_ID = "line_id"
        private const val CHIP_KEY = "chip_key"
        private const val LABEL = "label"
        private const val LINE = "line"

        /** 칭찬만 하는 덱 규칙을 보는 칭찬 자리 수 하한. 칭찬 카드가 한 장뿐이면 그 장을 꼭 비틀게 하지 않는다. */
        private const val MIN_PRAISE_SLOTS = 2
        private const val PRAISE_ONLY = "칭찬 카드가 모두 칭찬으로 끝난다(한 장은 둘째 박자에서 칭찬을 놀림·반전으로 비튼다)"

        /** 칭찬 카드 한 줄 [lines]가 모두 칭찬 평가 낱말로 끝나는지([RoastRules.praisesIn]). 카드가 없으면 거짓이다. 실측 도구도 이 함수로 덱을 가른다. */
        fun allPraise(lines: List<String>, rules: RoastRules): Boolean = lines.isNotEmpty() && lines.all(rules::praisesIn)

        /** 받아 둔 카드와 겹쳐 받지 않은 카드 사유의 머리말. */
        private const val KEPT_PREFIX = "이미 받은 카드와 겹쳐 받지 않았다: "

        fun fieldOf(index: Int): String = "$FIELD[$index]"

        fun from(node: JsonNode): EvidenceDrafts = EvidenceDrafts(
            node.values().map { item ->
                EvidenceDraft(
                    RoastJson.textOf(item, KIND), RoastJson.intOf(item, LINE_ID), RoastJson.textOf(item, CHIP_KEY),
                    RoastJson.textOf(item, LABEL), RoastJson.textOf(item, LINE),
                )
            },
        )
    }
}
