package com.santacut.domain.roast.model

import tools.jackson.databind.JsonNode

/**
 * 작가 응답의 결론 카드(conclusion). 빠진 문자열은 빈 문자열, 빠진 번호·key는 null로 읽는다.
 * 대표 말과 칩은 근거 카드에서 쓴 것을 다시 써도 된다. [personaLine]은 캐릭터 카드 한 줄(작가 프롬프트 19판)이고, 그 전 판 응답에는 없어 빈 문자열이다.
 */
data class ConclusionDraft(
    val title: String,
    val heroLineId: Int?,
    val heroChipKey: String?,
    val finalLine: String,
    val santaMemo: String = "",
    val personaLine: String = "",
) {
    /**
     * 결론 검증을 칭호(필드 conclusion.title), 대표(conclusion.hero: 대표 말·대표 칩), 마지막 한 줄(conclusion.final_line)로 나눠 한 장씩 낸다.
     * 나눈 필드는 따로 받는다: 칭호만 떨어지면 칭호만 대체 문장이고, 대표와 마지막 한 줄은 작가 것을 쓴다. 필드끼리 걸린 규칙은 실제로 어긋난 필드만 떨어뜨린다.
     *
     * 대표: 대표 줄은 보낸 본인 줄이어야 하고 대표 칩은 고마워 칩이 아닌 칩 후보여야 한다. 보낸 줄·후보가 없을 때만 비워도 된다. 대표 말풍선은 대표 칩의 말풍선 조건에 맞아야 하고,
     * 말풍선으로 보여 줄 수 없는 칩([QuoteRule.NONE])을 대표 칩으로 고르면 대표 말 없이(hero_line_id null) 칩만 크게 띄운다. 본인 말풍선을 붙일 칩([RoastBrief.heroKey])이
     * 있으면 대표는 통계 칩만 띄우지 않고 본인 말풍선을 붙여야 한다. 근거 카드가 [RoastEvidences.MIN_CARDS]장뿐인 짧은 덱은 대표 말을 근거 카드 말과 다른 줄로 골라야 하지만
     * 서버가 먼저 맞는 다른 줄로 바꿔 끼운다([resolved]). 대표 사실 칩([RoastBrief.signatureKey])은 근거 카드나 대표 칩 가운데 한 곳에 써야 한다.
     *
     * 칭호: 공통 문장 검사와 예시 베끼기, 근거 카드 라벨과 덱 되풀이 금지 줄기를 함께 쓰는지, 대표 버릇(대표 칩·대표 말풍선, 대표 사실 칩, 근거 카드 칩·말풍선)과
     * 낱말이 겹치는지([titleGroundingProblem]) 본다.
     *
     * 마지막 한 줄: 공통 문장 검사, 예시 베끼기, 판정 한 줄 [verdictLine]과 같은 펀치, 대표 칩·대표 말풍선에 없는 시간대, 칭호·입버릇 뒤 조사([TextProblems.particles]),
     * 판정 말이 없음·닳은 판결 끝말·대화에 없는 낱말(모두 벌점, 대화에 없는 낱말과 닳은 끝말은 무거운 벌점),
     * 근거 겹침([finalGrounding])을 본다. 근거는 대표 말풍선·대표 칩과 근거 카드 칩·말풍선(이 응답 [evidence]와 받아 둔 [kept])이다. 대표만 떨어져 대체 대표가 들어와도
     * 마지막 한 줄이 덱의 버릇을 말하면 받는다.
     */
    fun checks(brief: RoastBrief, rules: RoastRules, context: ConclusionContext = ConclusionContext()): List<RoastCheck> {
        val heroProblems = heroProblems(brief, rules, context)
        val hero = shippedHero(context, heroProblems)
        val titleProblems = titleProblems(brief, rules, context, hero)
        val title = context.keptConclusion.title ?: title.takeIf { titleProblems.none(RoastSeverity::isHard) }
        return listOf(
            RoastCheck(TITLE_FIELD, titleProblems),
            RoastCheck(HERO_FIELD, heroProblems),
            RoastCheck(FINAL_LINE_FIELD, rankSlotProblems() + withRankStandIn().finalLineProblems(brief, rules, context, hero, title)),
        )
    }

    /**
     * 순위 자리([RANK_SLOT])를 검사용 대신 말([RANK_STAND_IN])로 바꾼 결론. 순위는 작가가 쓴 뒤 순위 계산에서 정해져 조회 때 채운다
     * ([withRank], [com.santacut.application.roast.result.RecapConclusionCard]). 검사는 순위 자리를 순위 말로 보고 잰다.
     */
    private fun withRankStandIn(): ConclusionDraft = copy(finalLine = finalLine.replace(RANK_SLOT, RANK_STAND_IN))

    /**
     * 순위 자리([RANK_SLOT])를 채운 뒤 말이 깨지는 사유(떨어진다, 작가 프롬프트 17판). 자리 바로 앞에 순위 말('전국', 'N명 중')을 쓰면 '전국 전국 3등'이 되고,
     * 자리 바로 뒤에 한글(등, 위, 조사)을 붙이면 '참가자 4명 중 2등등', '…2등로'가 된다. 자리는 한 번만 쓴다.
     * 가장 긴 순위 말([LONGEST_RANK])로 채운 길이가 [MAX_RANKED_LENGTH]자를 넘어도 떨어진다(프론트는 순위를 채운 마지막 한 줄을 30자까지 두 줄로 찍는다). 순위 자리가 없으면 비었다.
     */
    /** 순위 자리를 가장 긴 순위 말([LONGEST_RANK])로 채운 글자 수. */
    private fun filledLength(): Int = finalLine.replace(RANK_SLOT, LONGEST_RANK).let { filled -> filled.codePointCount(0, filled.length) }

    private fun rankSlotProblems(): List<String> {
        if (finalLine.isBlank()) return emptyList()
        if (RANK_SLOT !in finalLine) return listOf(NO_RANK)
        return listOfNotNull(
            "$FINAL_LINE: 순위 자리를 두 번 넘게 썼다(${RANK_SLOT}은 한 번만 쓴다)".takeIf { finalLine.split(RANK_SLOT).size > 2 },
            "$FINAL_LINE: 순위 자리 앞에 순위 말을 붙였다(전국·몇 명 중은 서버가 채운다)".takeIf { RANK_PREFIX.containsMatchIn(finalLine) },
            "$FINAL_LINE: 순위 자리 뒤에 한글을 바로 붙였다(띄어 쓰거나 도·까지·에서처럼 받침과 상관없는 조사만 붙인다)".takeIf { RANK_SUFFIX.containsMatchIn(finalLine) },
            filledLength().takeIf { length -> length > MAX_RANKED_LENGTH }?.let { length -> "$FINAL_LINE: 순위를 채우면 글자 수 ${length}자(${MAX_RANKED_LENGTH}자까지)" },
        )
    }

    /** 나눈 결론 검증([checks])을 한 장(필드 conclusion)으로 합친 것. 결론 전체가 통과하는지 한눈에 볼 때 쓴다. */
    fun check(
        brief: RoastBrief,
        rules: RoastRules,
        verdictLine: String = "",
        evidence: EvidenceDrafts = EvidenceDrafts.EMPTY,
        kept: EvidenceDrafts = EvidenceDrafts.EMPTY,
    ): RoastCheck = RoastCheck(FIELD, checks(brief, rules, ConclusionContext(verdictLine, evidence, evidence, kept)).flatMap(RoastCheck::reasons))

    /**
     * 실릴 대표. 앞 응답에서 받아 둔 대표가 있으면 그것, 없으면 이 응답의 대표가 제 검사([heroProblems])를 통과했을 때만 이 응답의 것이다.
     * 둘 다 아니면 null이고, 이때는 대체 대표가 실려 근거 카드와 대표 사실 칩으로만 잰다.
     */
    private fun shippedHero(context: ConclusionContext, heroProblems: List<String>): ConclusionDraft? =
        context.keptConclusion.hero ?: this.takeIf { heroProblems.none(RoastSeverity::isHard) }

    private fun heroProblems(brief: RoastBrief, rules: RoastRules, context: ConclusionContext): List<String> = listOfNotNull(
        heroLineProblem(brief),
        heroLineId?.let(brief::quoteOf)?.takeIf(rules::isBlandGreeting)?.let { "대표 말이 밋밋한 인사말이다(짧고 이 사람다운 말풍선을 고른다)" },
        heroChipProblem(brief),
        heroRepeatProblem(brief, context.evidence, context.kept),
        heroFitProblem(brief),
        statHeroProblem(brief),
        signatureProblem(brief, context.evidence, context.kept),
    )

    private fun titleProblems(brief: RoastBrief, rules: RoastRules, context: ConclusionContext, hero: ConclusionDraft?): List<String> =
        listOfNotNull(
            titleGroundingProblem(brief, context, hero),
            titlePairProblem(brief, rules, context),
            brief.fewTimesWordIn(title)?.let { word -> "$TITLE: 횟수 적은 칩 낱말($word)은 칭호에 쓰지 않는다" },
            brief.inventedNounIn(title, rules)?.let { noun -> "$TITLE: ${EvidenceDraft.INVENTED_SCENE}($noun, 대화·칩에 나온 버릇 낱말로 부른다)" },
            TITLE_WITHOUT_HERO.takeIf { hero != null && title.isNotBlank() && brief.titleMissesHero(title, hero.heroChipKey, hero.heroLineId?.let(brief::quoteOf)) },
        ) +
            TextProblems.repeatedStem(title, context.evidence.labels() + context.kept.labels(), rules).labeled(TITLE) +
            TextProblems.copiedExample(title, brief).labeled(TITLE) +
            TextProblems.of(title, RoastTextKind.TITLE, brief, rules).labeled(TITLE)

    /** 앞 응답에서 받아 둔 마지막 한 줄이 칭호 틀((칭호))로 칭호를 품었는데 이 칭호가 그 칭호가 아닌 사유. 칭호와 마지막 한 줄이 어긋나 실리지 않게 한다. */
    private fun titlePairProblem(brief: RoastBrief, rules: RoastRules, context: ConclusionContext): String? {
        val keptFinal = context.keptConclusion.finalLine ?: return null
        if (!brief.suggestedPunches.titleTemplateUsedIn(keptFinal, rules) || title in keptFinal) return null
        return "$TITLE: 받아 둔 마지막 한 줄이 품은 칭호와 다르다(칭호 틀은 칭호와 마지막 한 줄을 짝으로 쓴다)"
    }

    private fun finalLineProblems(brief: RoastBrief, rules: RoastRules, context: ConclusionContext, hero: ConclusionDraft?, shippedTitle: String?): List<String> {
        val quote = hero?.heroLineId?.let(brief::quoteOf)
        return listOfNotNull(
            rules.punchClashIn(context.shippedVerdict(), finalLine)?.let { mark -> "$FINAL_LINE: 판정 한 줄과 같은 펀치($mark)를 되풀이했다" },
            titleTemplateProblem(brief, rules, shippedTitle),
            brief.joinedFactsIn(finalLine, rules)?.let { pair -> "$FINAL_LINE: ${EvidenceDraft.JOINED}($pair, 한 말풍선의 일만 쓴다)" },
            "$FINAL_LINE: 판정 한 줄과 똑같은 문장이다".takeIf { context.verdicts().any { verdict -> TextProblems.sameText(finalLine, verdict) } },
            rules.bannedFinalEndingIn(finalLine)?.let { ending -> "$FINAL_LINE: 닳은 결론 끝말($ending, 순위 자리를 문장의 다른 곳에 두거나 버릇 낱말로 맺는다)" },
            RoastChecks.bandLabelProblem(finalLine, brief)?.let { reason -> "$FINAL_LINE: $reason" },
            heroWordProblem(brief, hero, quote),
            sharedVerdictWords(context.shippedVerdict(), heroStems(brief, hero, quote))?.let { shared -> "$FINAL_LINE: $SHARED_WITH_VERDICT($shared, 판정 한 줄과 다른 낱말로 맺는다)" },
            rules.verdictTailIn(finalLine)?.let { tail -> "$FINAL_LINE: 닳은 판결 끝말($tail, 덱마다 찍힌 끝말 대신 순위나 선물 도착 말로 맺는다)" },
            brief.inventedNounIn(finalLine, rules)?.let { noun -> "$FINAL_LINE: ${EvidenceDraft.INVENTED}($noun, 본인 말풍선·칩 낱말로 맺는다)" },
            brief.silenceClaimIn(finalLine, rules)?.let { word -> "$FINAL_LINE: ${EvidenceDraft.SILENCE}($word)" },
            brief.restatedStatNumberIn(finalLine)?.let { number -> "$FINAL_LINE: $RESTATED_STAT($number, 순위와 버릇 낱말로 맺는다)" },
        ) +
            TextProblems.copiedExample(finalLine, brief).labeled(FINAL_LINE) +
            TextProblems.copiedExampleRun(finalLine.replace(RANK_STAND_IN, SPACE), brief, rules).labeled(FINAL_LINE) +
            TextProblems.templateTail(finalLine, brief, rules).labeled(FINAL_LINE) +
            TextProblems.timeClaims(finalLine, rules, timeSources(brief, context, hero), quote).labeled(FINAL_LINE) +
            TextProblems.of(finalLine, RoastTextKind.FINAL_LINE, brief, rules, numberSources = brief.statTexts()).labeled(FINAL_LINE) +
            TextProblems.particles(finalLine, listOfNotNull(title, context.keptConclusion.title)).labeled(FINAL_LINE) +
            finalGrounding(brief, rules, context, hero, quote).labeled(FINAL_LINE)
    }

    /**
     * 마지막 한 줄에 대표 버릇 낱말이 없는 사유(무거운 벌점, 작가 프롬프트 17판). 실릴 대표 칩(대표가 대체되면 대체 대표가 될 칩)의 글이나 대표 말풍선 [quote]와 낱말이 하나는 겹쳐야 한다.
     * 대표 칩을 모르면 보지 않는다.
     */
    private fun heroWordProblem(brief: RoastBrief, hero: ConclusionDraft?, quote: String?): String? {
        if (finalLine.isBlank()) return null
        val chip = (if (hero == null) fallbackHeroKey(brief) else hero.heroChipKey?.takeUnless(String::isBlank)) ?: return null
        val grounded = TextProblems.grounding(finalLine, quote, brief.chipTextsOf(chip)).toList().isEmpty()
        return "$FINAL_LINE: 대표 버릇 낱말이 빠졌다(대표 칩이나 대표 말풍선의 낱말을 하나 넣는다)".takeUnless { grounded }
    }

    /**
     * 마지막 한 줄이 실릴 판정 한 줄 [verdictLine]과 함께 쓴 내용 낱말(앞 두 글자, 산타 낱말·기능어·흔한 부사([SHARED_EXEMPT_STEMS]), 대표 버릇 낱말 [heroStems], 따옴표 인용 제외)이 [MAX_SHARED_WITH_VERDICT]개를 넘으면 그 낱말들.
     * 11차 실측 '구장비 재촉하다 굴뚝에 바지 걸림.' 뒤 '구장비 재촉하며 컷 위로 아슬아슬.'처럼 덱을 같은 말로 두 번 닫았다. 아니면 null이다.
     */
    private fun sharedVerdictWords(verdictLine: String?, heroStems: Set<String>): String? {
        if (verdictLine.isNullOrBlank() || finalLine.isBlank()) return null
        val shared = contentStemsOf(finalLine).intersect(contentStemsOf(verdictLine)) - heroStems
        return shared.takeIf { stems -> stems.size > MAX_SHARED_WITH_VERDICT }?.joinToString(MIDDLE_DOT)
    }

    /** 대표 칩 글과 대표 말풍선 [quote]의 낱말 앞 두 글자. 마지막 한 줄은 대표 버릇 낱말을 품어야 하므로 판정 한 줄과 겹쳐도 세지 않는다. */
    private fun heroStems(brief: RoastBrief, hero: ConclusionDraft?, quote: String?): Set<String> {
        val chip = (if (hero == null) fallbackHeroKey(brief) else hero.heroChipKey?.takeUnless(String::isBlank))
        val texts = chip?.let(brief::chipTextsOf).orEmpty() + listOfNotNull(quote) + listOfNotNull(chip?.let(brief::phraseOf))
        return texts.flatMap { text -> HANGUL_RUN.findAll(text).map { match -> match.value.take(STEM) }.toList() }.toSet()
    }

    private fun contentStemsOf(text: String): Set<String> =
        HANGUL_RUN.findAll(TextProblems.QUOTE.replace(text, SPACE)).map { match -> match.value.take(STEM) }
            .filterNot { stem -> stem in SHARED_EXEMPT_STEMS }
            .toSet()

    /**
     * 마지막 한 줄의 근거 겹침. 이 사람 대화의 구체 낱말([RoastBrief.concreteWordIn]: 약봉투, 고기국수, 파티룸)을 짚었으면 덱 칩·말풍선과 낱말이 겹치지 않아도 받는다.
     * 마지막 한 줄은 덱에 안 뜬 대화 속 물건으로 찌르라고 시키는데, 덱 칩·말풍선 낱말만 근거로 쳐 구체적인 마지막 한 줄이 일반론으로 떨어지던 것을 고친다(8차 실측 1위 사유).
     */
    private fun finalGrounding(brief: RoastBrief, rules: RoastRules, context: ConclusionContext, hero: ConclusionDraft?, quote: String?): TextProblems =
        if (brief.concreteWordIn(finalLine, rules) != null) TextProblems(emptyList()) else TextProblems.grounding(finalLine, quote, deckTexts(brief, context, hero))

    /**
     * 칭호 틀((칭호))로 쓴 마지막 한 줄이 실릴 칭호([shippedTitle]: 받아 둔 칭호, 아니면 이 응답에서 통과한 칭호)를 그대로 품지 않은 사유.
     * 칭호가 떨어졌는데 마지막 한 줄에만 그 칭호('ㄱㄱ 소집왕')가 남아 실리는 일을 막는다.
     */
    private fun titleTemplateProblem(brief: RoastBrief, rules: RoastRules, shippedTitle: String?): String? {
        if (!brief.suggestedPunches.titleTemplateUsedIn(finalLine, rules)) return null
        if (shippedTitle != null && shippedTitle in finalLine) return null
        return "$FINAL_LINE: 칭호 틀 마지막 한 줄은 실릴 칭호를 그대로 품어야 한다(${shippedTitle ?: "칭호가 떨어졌다"})"
    }

    /** 마지막 한 줄의 시간대 낱말 근거. 실릴 대표 칩의 글, 대표가 대체될 때는 대체 대표가 될 칩과 실릴 근거 카드 칩의 글이다. */
    private fun timeSources(brief: RoastBrief, context: ConclusionContext, hero: ConclusionDraft?): List<String> =
        hero?.heroChipKey?.takeUnless(String::isBlank)?.let(brief::chipTimeTextsOf)
            ?: (listOfNotNull(fallbackHeroKey(brief)) + context.passing.chipKeys() + context.kept.chipKeys()).distinct().flatMap(brief::chipTimeTextsOf)

    /**
     * 실릴 대표 칩(대표가 대체되면 대체 대표가 될 칩)과 실릴 근거 카드 칩의 글, 근거 카드 말풍선. 칭호·마지막 한 줄·산타의 한마디가 덱의 버릇을 말하는지 볼 근거다.
     * 떨어진 대표의 칩이나 실리지 않을 대표 사실 칩으로는 재지 않는다.
     */
    private fun deckTexts(brief: RoastBrief, context: ConclusionContext, hero: ConclusionDraft?): List<String> {
        val heroChip = if (hero == null) fallbackHeroKey(brief) else hero.heroChipKey?.takeUnless(String::isBlank)
        return (listOfNotNull(heroChip) + context.passing.chipKeys() + context.kept.chipKeys()).distinct().flatMap(brief::chipTextsOf) +
            listOfNotNull(hero?.heroLineId).plus(context.passing.lineIds()).plus(context.kept.lineIds()).mapNotNull(brief::quoteOf)
    }

    /** 대표가 대체될 때 실릴 대표 칩. 본인 말풍선을 붙일 칩([RoastBrief.heroKey])이 먼저고, 없으면 대표 사실 칩이다. */
    private fun fallbackHeroKey(brief: RoastBrief): String? = brief.heroKey() ?: brief.signatureKey()

    /**
     * 대표 말이 근거 카드 말과 같거나(덱 길이와 상관없이, 대표 칩에 맞는 남은 줄이 있을 때) 대표 말풍선이 대표 칩과 맞지 않을 때, 대표 칩의 말풍선 조건에 맞는 다른 본인 줄로 바꿔 끼운 결론.
     * 결론 카드가 근거 카드 말풍선을 그대로 다시 띄우지 않게 한다.
     * 근거 카드([evidence]와 받아 둔 [kept])가 쓰지 않은 줄을 먼저 고르고, 맞는 줄이 없으면 그대로 둔다(검증이 대표만 떨어뜨린다).
     * 모델은 대표 칩에 가장 센 말을 붙이느라 근거 카드 말을 다시 고르기 쉽다. 그 하나 때문에 대표를 대체 문장으로 바꾸지 않으려는 것이다.
     */
    fun resolved(brief: RoastBrief, evidence: EvidenceDrafts, kept: EvidenceDrafts = EvidenceDrafts.EMPTY): ConclusionDraft {
        val chip = heroChipKey?.takeIf { key -> brief.hasFact(key) && brief.quoteRuleOf(key) != QuoteRule.NONE } ?: return this
        val line = heroLineId?.takeIf { id -> brief.quoteOf(id) != null } ?: return this
        val taken = evidence.lineIds() + kept.lineIds()
        brief.freshHeroLine(chip, taken)?.takeIf { line in taken }?.let { fresh -> return copy(heroLineId = fresh) }
        val repeated = brief.slots.total() <= RoastEvidences.MIN_CARDS && line in taken && brief.hasFreeHeroLine(taken)
        if (!repeated && brief.quoteFits(chip, line)) return this
        val fitting = brief.fittingLines(chip)
        val swap = fitting.firstOrNull { id -> id !in taken } ?: fitting.firstOrNull().takeUnless { repeated } ?: return this
        return copy(heroLineId = swap)
    }

    fun slangCount(rules: RoastRules): Int = rules.slangCountIn(title) + rules.slangCountIn(finalLine)

    /**
     * 산타의 한마디 검증(필드 santa_memo). 결론 조각과 따로 본다: 한마디만 떨어지면 나머지는 받고 한마디만 대표 버릇 대체 문장으로 채운다.
     * 글자 수·숫자·말투·유행어 상한·칭찬 뒤집기 말 같은 공통 문장 검사([TextProblems.of])를 지키고, 실릴 대표 말풍선이나 대표 칩·대표 사실 칩·실릴 근거 카드 칩(이름, 뜻 풀이, 버릇 낱말),
     * 근거 카드 말풍선 가운데 하나와 낱말이 겹쳐야 한다(겹치지 않으면 일반론 벌점). 실릴 마지막 한 줄(받아 둔 것, 아니면 이 응답에서 통과한 것)과 같은 펀치 표지를 되풀이하면 벌점이고,
     * 판정 한 줄(이 응답의 것과 받아 둔 것)이나 마지막 한 줄과 똑같은 문장이면 떨어진다. 예시 문장을 그대로 옮기면 떨어지고, 대화에 없는 낱말([RoastBrief.inventedNounIn])은 무거운 벌점이다.
     * 20판부터 숫자·기록 카드의 수는 지어낸 수가 아니라 되풀이 벌점으로만 밀고, 단체방이면 덱이 고른 장면 창의 다른 사람 반응 낱말도 받으며([RoastBrief.inventedSceneNounIn]), 채움말 펀치([RoastRules.fillerPunchIn])는 떨어진다.
     */
    fun memoCheck(brief: RoastBrief, rules: RoastRules, context: ConclusionContext = ConclusionContext()): RoastCheck {
        val parts = checks(brief, rules, context)
        val hero = context.keptConclusion.hero ?: this.takeIf { parts.any { check -> check.field == HERO_FIELD && check.passed } }
        val final = context.keptConclusion.finalLine ?: finalLine.takeIf { parts.any { check -> check.field == FINAL_LINE_FIELD && check.passed } }
        return RoastCheck(
            MEMO_FIELD,
            TextProblems.of(santaMemo, RoastTextKind.SANTA_MEMO, brief, rules, numberSources = brief.statTexts()).toList() +
                TextProblems.copiedExample(santaMemo, brief).toList() + TextProblems.copiedExampleRun(santaMemo, brief, rules).toList() +
                TextProblems.grounding(santaMemo, hero?.heroLineId?.let(brief::quoteOf), deckTexts(brief, context, hero)).toList() +
                listOfNotNull(
                    final?.let { line -> rules.punchClashIn(line, santaMemo) }?.let { mark -> "마지막 한 줄과 같은 펀치($mark)를 되풀이했다" },
                    "판정 한 줄이나 마지막 한 줄과 똑같은 문장이다".takeIf {
                        TextProblems.sameText(santaMemo, final) || context.verdicts().any { verdict -> TextProblems.sameText(santaMemo, verdict) }
                    },
                    memoInventedProblem(brief, rules, context.sceneLines(heroLineId)),
                    brief.silenceClaimIn(santaMemo, rules)?.let { word -> "${EvidenceDraft.SILENCE}($word)" },
                    brief.crossDayFactsIn(santaMemo, rules)?.let { pair -> "$CROSS_DAY($pair, 한 장면만 쓴다)" },
                    rules.fillerPunchIn(santaMemo)?.let { filler -> "${EvidenceDraft.FILLER}($filler, 대표 버릇이 낳은 한 장면으로 쓴다)" },
                    brief.restatedStatNumberIn(santaMemo)?.let { number -> "$RESTATED_STAT($number, 기록 카드에 없는 장면으로 쓴다)" },
                    rules.idiomMisuseIn(santaMemo)?.let { idiom -> "${TextProblems.TRANSLATIONESE_SOFT}($idiom, ${EvidenceDraft.IDIOM_HINT})" },
                    repeatedSceneIn(santaMemo, context.verdicts())?.let { shared -> "$SCENE_REPEAT($shared, 판정 한 줄과 다른 사실이나 장면으로 쓴다)" },
                ),
        )
    }

    /**
     * 캐릭터 한 줄 검증(필드 persona_line, 작가 프롬프트 19판). 결론 조각과 따로 보고, 떨어지면 대체 문장 없이 비운다(캐릭터 카드는 칭호와 특징만 그린다).
     * 공통 문장 검사([TextProblems.of], 숫자는 칩 값과 숫자·기록 카드 글에 있는 수만), 예시 베끼기, 대화에 없는 낱말(기록 카드 글의 낱말은 받는다),
     * 조용함 단정, 다른 날 장면 엮기를 본다. 칭호처럼 이 사람의 버릇에 묶여야 한다: 실릴 대표 말풍선·대표 칩·근거 카드(칩·말풍선·라벨)나 기록 카드 글과
     * 낱말 하나는 겹쳐야 한다(칭호는 8자 아래라 글자 수 하한이 칭호를 그대로 옮긴 한 줄을 막는다). 기록 카드 숫자를 다시 쓰면 벌점이다.
     */
    fun personaCheck(brief: RoastBrief, rules: RoastRules, context: ConclusionContext = ConclusionContext()): RoastCheck {
        val parts = checks(brief, rules, context)
        val hero = context.keptConclusion.hero ?: this.takeIf { parts.any { check -> check.field == HERO_FIELD && check.passed } }
        val statTexts = brief.statTexts()
        val grounds = deckTexts(brief, context, hero) + context.passing.labels() + context.kept.labels() + statTexts
        val grounded = TextProblems.grounding(personaLine, hero?.heroLineId?.let(brief::quoteOf), grounds).toList().isEmpty()
        return RoastCheck(
            PERSONA_FIELD,
            TextProblems.of(personaLine, RoastTextKind.PERSONA_LINE, brief, rules, numberSources = statTexts).toList() +
                TextProblems.copiedExample(personaLine, brief).toList() + TextProblems.copiedExampleRun(personaLine, brief, rules).toList() +
                listOfNotNull(
                    PERSONA_UNGROUNDED.takeUnless { grounded || personaLine.isBlank() },
                    brief.inventedNounIn(withoutStatWords(personaLine, statTexts), rules)?.let { noun -> "${EvidenceDraft.INVENTED}($noun, 칩·기록 카드에 나온 버릇으로 쓴다)" },
                    brief.silenceClaimIn(personaLine, rules)?.let { word -> "${EvidenceDraft.SILENCE}($word)" },
                    brief.crossDayFactsIn(personaLine, rules)?.let { pair -> "$CROSS_DAY($pair, 한 장면만 쓴다)" },
                    brief.restatedStatNumberIn(personaLine)?.let { number -> "$PERSONA_RESTATED($number)" },
                    rules.idiomMisuseIn(personaLine)?.let { idiom -> "${TextProblems.TRANSLATIONESE_SOFT}($idiom, ${EvidenceDraft.IDIOM_HINT})" },
                    repeatedSceneIn(personaLine, context.verdicts() + listOf(santaMemo))?.let { shared -> "$SCENE_REPEAT($shared, 판정 한 줄·산타의 한마디와 다른 버릇으로 부른다)" },
                ),
        )
    }

    /**
     * [text]가 다른 결론 필드 [others](판정 한 줄, 산타의 한마디) 가운데 하나와 함께 쓴 내용 낱말(앞 두 글자, 따옴표 인용과 흔한 낱말 제외)이 [MIN_SCENE_REPEAT]개 이상이면 그 낱말들(23판).
     * 17차 심사에서 한 덱이 '괜찮다는 말에 별로였다며'를 판정 한 줄·산타의 한마디·캐릭터 한 줄에 세 번 되풀이했다. 아니면 null이다.
     */
    private fun repeatedSceneIn(text: String, others: List<String>): String? {
        if (text.isBlank()) return null
        val stems = contentStemsOf(text)
        return others.filter(String::isNotBlank).map { other -> stems.intersect(contentStemsOf(other)) }
            .firstOrNull { shared -> shared.size >= MIN_SCENE_REPEAT }?.joinToString(MIDDLE_DOT)
    }

    /**
     * [text]에서 기록 카드 글 [statTexts]의 낱말로 시작하는 어절을 뺀 것. 기록 카드가 찍는 말('금요일마다', '출석')은 대화에 없어도 지어낸 낱말이 아니다.
     * 어절째 빼야 조사·어미 조각('마다')이 낱말로 남지 않는다.
     */
    private fun withoutStatWords(text: String, statTexts: List<String>): String {
        val words = statTexts.flatMap { stat -> HANGUL_RUN.findAll(stat).map { match -> match.value }.toList() }.toSet()
        return text.split(SPACE).filterNot { eojeol ->
            val bare = HANGUL_RUN.find(eojeol)?.value
            bare != null && words.any(bare::startsWith)
        }.joinToString(SPACE)
    }

    /**
     * 산타의 한마디의 대화에 없는 낱말 사유(13차). 첫 문장에 지어낸 낱말이 있으면 떨어지고, 둘째 문장은 비유 낱말 하나를 받으며 둘째부터 무거운 벌점이다(근거 카드와 같은 기준).
     * 12차 실측 한마디가 남의 덱 예시에서 '정산 독촉'을 끌어왔다.
     */
    private fun memoInventedProblem(brief: RoastBrief, rules: RoastRules, sceneLines: List<Int>): String? {
        val beats = TextProblems.beatsOf(santaMemo, rules)
        brief.inventedSceneNounIn(beats.firstOrNull() ?: santaMemo, rules, sceneLines)?.let { noun -> return "${EvidenceDraft.INVENTED}($noun, 이 사람 말풍선·칩에 나온 일로 쓴다)" }
        val rest = beats.drop(1).joinToString(SPACE)
        val metaphor = brief.inventedSceneNounIn(rest, rules, sceneLines) ?: return null
        return brief.inventedSceneNounIn(rest.replace(metaphor, SPACE), rules, sceneLines)?.let { noun -> "${EvidenceDraft.INVENTED_SCENE}($noun, 비유 낱말은 하나까지)" }
    }

    /** 산타의 한마디 유행어 수. 한마디를 받을 때만 덱 전체 유행어에 센다. */
    fun memoSlangCount(rules: RoastRules): Int = rules.slangCountIn(santaMemo)

    private fun heroLineProblem(brief: RoastBrief): String? = when {
        heroLineId == null -> "hero_line_id가 없다".takeIf { brief.lineCount() > 0 && !isQuotelessHero(brief) }
        brief.quoteOf(heroLineId) == null -> "보낸 본인 줄이 아닌 hero_line_id($heroLineId)"
        else -> null
    }

    /**
     * 대표 말풍선과 대표 칩은 결론 카드에 나란히 뜨므로 칩의 말풍선 조건([RoastBrief.quoteFits])에 맞아야 한다.
     * 말풍선 없이 쓰는 칩([QuoteRule.NONE])이면 대표 말을 비워야 한다.
     */
    private fun heroFitProblem(brief: RoastBrief): String? {
        if (heroLineId == null || heroChipKey == null || brief.quoteOf(heroLineId) == null || !brief.hasFact(heroChipKey)) return null
        if (isQuotelessHero(brief)) return "말풍선 없이 쓰는 대표 칩($heroChipKey)이면 hero_line_id를 null로 둔다"
        val rule = brief.quoteRuleOf(heroChipKey)
        return "대표 말풍선이 대표 칩과 맞지 않는다(${rule.hint})".takeUnless { brief.quoteFits(heroChipKey, heroLineId) }
    }

    /**
     * 본인 말풍선을 붙일 대표 칩([RoastBrief.heroKey])이 있는데 대표를 말풍선 없이 통계로만 띄운 사유. '빨리 대답좀'이 있는 덱에 새벽 출몰률을 대표로 띄우지 않게 한다.
     * 대표 말이 있으면 칩은 그 말풍선 조건에 맞는 어느 칩이든 된다([heroFitProblem]). 따뜻한 말이 든 본인 말에 따뜻한 말 칩을 대표로 고른 덱을
     * 입버릇 칩이 아니라는 이유로 떨어뜨리지 않는다. 그런 칩이 없으면 보지 않는다.
     */
    private fun statHeroProblem(brief: RoastBrief): String? {
        val key = brief.heroKey() ?: return null
        return "본인 말풍선이 있는 덱이라 대표는 본인 말과 그 칩으로 고른다(hero_quote_chip_key $key)".takeIf { heroLineId == null }
    }

    /**
     * 칭호가 이 사람의 대표 버릇을 말하지 않는 사유. 칭호가 실릴 대표 칩·대표 말풍선, 대표 사실 칩, 실릴 근거 카드(이 응답에서 통과한 카드와 받아 둔 카드)의
     * 칩 글·말풍선([deckTexts])·라벨과 낱말 하나도 겹치지 않으면 떨어진다('다정한 일상'). 라벨은 제 칩·말풍선을 부르는 상 이름이라
     * 라벨이 버릇을 부른 낱말('축하선착상')을 칭호가 받아 써도 버릇을 말한 것이다. 실릴 카드 한 줄의 낱말은 앞 두 글자가 같을 때만 받아 쓴 것으로 본다
     * ([TextProblems.sharesStem], '박수 담당'). 떨어진 카드는 근거로 치지 않는다. 근거가 하나도 없으면 보지 않는다.
     */
    private fun titleGroundingProblem(brief: RoastBrief, context: ConclusionContext, hero: ConclusionDraft?): String? {
        val texts = deckTexts(brief, context, hero) + context.passing.labels() + context.kept.labels()
        val grounded = TextProblems.grounding(title, hero?.heroLineId?.let(brief::quoteOf), texts).toList().isEmpty() ||
            TextProblems.sharesStem(title, context.passing.lines() + context.kept.lines())
        return TITLE_UNGROUNDED.takeUnless { grounded }
    }

    /** 대표 칩이 말풍선으로 보여 줄 수 없는 칩 후보인지. 고마워 칩은 대표 칩이 될 수 없어 빼고 본다. */
    private fun isQuotelessHero(brief: RoastBrief): Boolean =
        heroChipKey != null && heroChipKey != ThanksFactSpec.KEY && brief.hasFact(heroChipKey) && brief.quoteRuleOf(heroChipKey) == QuoteRule.NONE

    private fun heroRepeatProblem(brief: RoastBrief, evidence: EvidenceDrafts, kept: EvidenceDrafts): String? {
        val lineIds = evidence.lineIds() + kept.lineIds()
        val short = brief.slots.total() <= RoastEvidences.MIN_CARDS && brief.hasFreeHeroLine(lineIds)
        return "다섯 장 덱이라 hero_line_id($heroLineId)는 근거 카드와 다른 줄로 고른다".takeIf { short && heroLineId != null && heroLineId in lineIds }
    }

    /**
     * 대표 사실 칩을 이 응답의 근거 카드 [evidence], 앞 응답에서 받아 둔 근거 카드 [kept], 대표 칩 어디에도 쓰지 않은 사유. 대표 사실이 없으면 보지 않는다.
     * 다시 쓰기 응답이 결론만 고쳐 낼 때 받아 둔 카드가 대표 사실을 이미 썼으면 통과한다. 대표는 본인 말이어야 하는 덱([RoastBrief.heroKey])에서
     * 말풍선 없이 쓰는 대표 사실 칩은 대표가 될 수 없으므로, 그 칩을 놓을 근거 카드 자리도 없으면 보지 않는다.
     */
    private fun signatureProblem(brief: RoastBrief, evidence: EvidenceDrafts, kept: EvidenceDrafts): String? {
        val signature = brief.signatureKey() ?: return null
        if (signature == heroChipKey || signature in evidence.chipKeys() || signature in kept.chipKeys()) return null
        if (brief.heroKey() != null && brief.quoteRuleOf(signature) == QuoteRule.NONE && !brief.hasSlotFor(signature)) return null
        return "대표 사실 칩($signature)을 근거 카드나 hero_chip_key 가운데 한 곳에 쓴다"
    }

    private fun heroChipProblem(brief: RoastBrief): String? = when {
        heroChipKey == null -> "hero_chip_key가 없다".takeIf { brief.facts.size() > 0 }
        !brief.hasFact(heroChipKey) -> "없는 hero_chip_key($heroChipKey)"
        heroChipKey == ThanksFactSpec.KEY -> "고마워 칩(${ThanksFactSpec.KEY})은 hero_chip_key로 쓰지 않는다"
        brief.chipOf(heroChipKey)?.isFewTimes() == true -> "횟수 적은 칩($heroChipKey)은 hero_chip_key로 쓰지 않는다"
        else -> null
    }

    companion object {
        const val FIELD = "conclusion"

        /** 결론 칭호 검증 필드. */
        const val TITLE_FIELD = "conclusion.title"

        /** 결론 대표(대표 말·대표 칩) 검증 필드. */
        const val HERO_FIELD = "conclusion.hero"

        /** 결론 마지막 한 줄 검증 필드. */
        const val FINAL_LINE_FIELD = "conclusion.final_line"

        /** 결론을 나눈 필드. 다시 쓰기와 빈 필드 목록에 쓴다. */
        val PART_FIELDS = listOf(TITLE_FIELD, HERO_FIELD, FINAL_LINE_FIELD)

        /** 산타의 한마디 검증 필드. 결론 묶음과 따로 본다. */
        const val MEMO_FIELD = "santa_memo"

        /** 캐릭터 한 줄 검증 필드(19판). 결론 묶음과 따로 보고, 떨어지면 대체 문장 없이 비운다. */
        const val PERSONA_FIELD = "persona_line"

        /** 숫자·기록 카드에 이미 찍힌 수를 마지막 한 줄·산타의 한마디가 되풀이한 사유(무거운 벌점, 19판). */
        const val RESTATED_STAT = "기록 카드 숫자를 되풀이했다"

        /** 캐릭터 한 줄이 기록 카드 수를 다시 쓴 사유(벌점, 19판). 캐릭터 카드 특징 칸이 이미 그 수를 찍는다. */
        const val PERSONA_RESTATED = "캐릭터 한 줄이 기록 카드 숫자를 다시 씀"

        /** 캐릭터 한 줄이 이 사람의 버릇·기록과 낱말 하나도 겹치지 않는 사유(떨어진다, 19판). */
        private const val PERSONA_UNGROUNDED = "캐릭터 한 줄이 이 사람의 버릇·기록과 겹치는 낱말이 없다(대표 버릇이나 기록 카드의 일을 엮어 부른다)"
        private const val TITLE = "title"
        private const val HERO_LINE_ID = "hero_line_id"
        private const val HERO_CHIP_KEY = "hero_chip_key"
        private const val FINAL_LINE = "final_line"
        private const val SANTA_MEMO = "santa_memo"
        private const val PERSONA_LINE = "persona_line"

        /**
         * 마지막 한 줄에 쓰는 순위 자리. 작가가 쓸 때는 순위를 모르고(순위는 작가 뒤에 계산한다), 조회 때 서버가 `참가자 4명 중 2등`·`전국 3등`처럼
         * 상단 순위 표시(rank_label)와 같은 순위로 채운다([withRank]). 작가 프롬프트 17판(12차)에서 더했다.
         */
        const val RANK_SLOT = "{rank}"

        /** 검사할 때 순위 자리 대신 넣는 말. 순위 말([RANK_OR_DELIVERY]의 등수)로 치이고 숫자·알파벳 검사에 걸리지 않는다. */
        private const val RANK_STAND_IN = "전국 등수"

        /** 순위 자리를 채울 수 있는 가장 긴 순위 말 꼴(참가자 100명 아래). 채운 마지막 한 줄 길이를 이것으로 잰다. */
        private const val LONGEST_RANK = "참가자 99명 중 99등"

        /** 순위를 채운 마지막 한 줄의 글자 수 상한(API 가이드의 final_line 30자 안팎). */
        private const val MAX_RANKED_LENGTH = 30

        /** 순위 자리 바로 앞의 순위 말('전국', '참가자', '4명 중'). */
        private val RANK_PREFIX = Regex("(?:전국|참가자|명\\s*중)\\s*\\{rank}")

        /**
         * 순위 자리 바로 뒤에 붙인 한글(등, 위, 조사)이나 띄어 쓴 '등'·'위'('{rank} 등'). 순위 말은 '4등'(받침 있음)과 '곧 나올 등수'(받침 없음) 둘 다라
         * 받침과 상관없는 조사(도, 까지, 에서, 에도, 에, 부터, 만)만 붙여도 된다(13차: '{rank}도'는 '4명 중 4등도', '곧 나올 등수도' 모두 맞다).
         */
        private val RANK_SUFFIX = Regex("\\{rank}(?!(?:도|까지|에서|에도|에|부터|만)(?![가-힣]))(?:[가-힣]|\\s+(?:등|위)(?![가-힣]))")

        /**
         * 마지막 한 줄에 순위 자리([RANK_SLOT])가 없는 사유(떨어진다, 작가 프롬프트 18판). 17판은 순위 자리나 선물 도착 말 가운데 하나를 받아
         * 12차 실측 마지막 한 줄이 '선물 배송 접수.'로 순위 없이 닫혔다. 13차부터 마지막 한 줄은 늘 순위를 품는다.
         */
        private const val NO_RANK = "$FINAL_LINE: 순위 자리가 빠졌다($RANK_SLOT 자리를 한 번 쓰고 대표 버릇 낱말을 함께 쓴다)"

        /** 판정 한 줄과 마지막 한 줄이 함께 써도 되는 내용 낱말 수. 이보다 많으면 떨어진다. */
        private const val MAX_SHARED_WITH_VERDICT = 1

        /** 결론 필드끼리 같은 장면으로 보는 함께 쓴 내용 낱말 수(23판, [repeatedSceneIn]). */
        private const val MIN_SCENE_REPEAT = 3

        /** 산타의 한마디·캐릭터 한 줄이 다른 결론 필드와 같은 장면을 되풀이한 사유의 틀 머리(무거운 벌점, 23판). */
        const val SCENE_REPEAT = "다른 결론 필드와 같은 장면"

        /** 판정 한 줄과 낱말을 많이 겹친 마지막 한 줄 사유. 값이 대화 낱말이라 로그에서 늘 가린다([RoastChecks]). */
        const val SHARED_WITH_VERDICT = "판정 한 줄과 낱말 둘 이상이 겹친다"
        private val HANGUL_RUN = Regex("[가-힣]{2,}")
        private const val STEM = 2
        private const val SPACE = " "
        private const val MIDDLE_DOT = "·"

        /** 판정 한 줄과 마지막 한 줄이 함께 써도 겹친 것으로 치지 않는 낱말 앞 두 글자: 산타·판정 낱말과 기능어. */
        private val SHARED_EXEMPT_STEMS = setOf(
            "산타", "선물", "석탄", "굴뚝", "썰매", "배송", "특송", "도착", "크리", "명단", "장부", "확정", "통과", "등수", "전국", "올해", "덕에", "덕분", "때문", "하다", "하며", "하고",
            "진짜", "정말", "계속", "맨날", "매일", "매번", "바로", "다시", "결국", "완전", "너무", "아주", "또다", "자꾸", "남발", "연발", "폭탄", "연타", "마다",
        )

        /**
         * 저장한 마지막 한 줄 [finalLine]의 순위 자리([RANK_SLOT])를 순위 말 [rank]로 채운 문장. 순위 자리가 없으면 그대로다.
         * 조회 때 순위 계산 결과로 채워 결론 카드 순위가 상단 순위 표시와 늘 같게 한다.
         */
        fun withRank(finalLine: String, rank: String): String = finalLine.replace(RANK_SLOT, rank)

        /**
         * 서버가 꼴로 채운 대체 마지막 한 줄 [line]을 써도 되는지(13차). 가장 긴 순위 말로 채운 길이가 상한 안이고, 순위 자리 검사와 공통 문장 검사에서 떨어뜨리는 사유가 없어야 한다.
         */
        fun isShapedFinalSafe(line: String, brief: RoastBrief, rules: RoastRules): Boolean {
            val draft = ConclusionDraft("", null, null, line)
            val reasons = draft.rankSlotProblems() + TextProblems.of(draft.withRankStandIn().finalLine, RoastTextKind.FINAL_LINE, brief, rules).toList()
            return reasons.none(RoastSeverity::isHard)
        }
        private const val TITLE_UNGROUNDED = "title: 칭호가 이 사람의 버릇·말풍선과 겹치는 낱말이 없다(대표 버릇이나 입버릇을 부르는 사람 이름으로 쓴다)"

        /** 산타의 한마디가 다른 날 장면을 엮은 사유(떨어진다, 13차). 값이 대화 낱말이라 로그에서 늘 가린다([RoastChecks]). */
        const val CROSS_DAY = "다른 날 장면을 한마디에 엮었다"

        /** 칭호에 대표 칩 버릇 낱말이 없는 사유(떨어진다, 13차, [RoastBrief.titleMissesHero]). */
        private const val TITLE_WITHOUT_HERO = "title: 칭호에 대표 버릇 낱말이 없다(대표 칩이나 대표 말풍선의 낱말을 넣어 부른다)"

        fun from(node: JsonNode): ConclusionDraft = ConclusionDraft(
            RoastJson.textOf(node, TITLE), RoastJson.intOf(node, HERO_LINE_ID),
            RoastJson.textOf(node, HERO_CHIP_KEY).ifEmpty { null }, RoastJson.textOf(node, FINAL_LINE), RoastJson.textOf(node, SANTA_MEMO),
            RoastJson.textOf(node, PERSONA_LINE),
        )
    }
}
