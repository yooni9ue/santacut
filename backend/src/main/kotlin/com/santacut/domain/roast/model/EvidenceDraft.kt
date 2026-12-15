package com.santacut.domain.roast.model

/**
 * 작가 응답의 근거 카드 하나. 빠진 문자열은 빈 문자열, 빠졌거나 정수가 아닌 줄 번호는 null로 읽어 검증에서 떨어지게 한다.
 *
 * @property kindKey 근거 종류 글자(reason, cut, keep)
 * @property lineId 고른 본인 줄 번호. 점수 깎인 말만 null이어도 된다.
 * @property chipKey 고른 칩 후보 key
 */
data class EvidenceDraft(val kindKey: String, val lineId: Int?, val chipKey: String, val label: String, val line: String) {
    fun kind(): EvidenceKind? = EvidenceKind.ofKey(kindKey)

    /** 본인 말풍선을 붙인 입버릇 칩 깎인 말 카드인지. 깎인 말 가운데 한 장은 이런 카드여야 한다([RoastBrief.quoteCutKey]). */
    fun isQuotedPhraseCut(): Boolean = kind() == EvidenceKind.CUT && lineId != null && chipKey.startsWith(PhraseFactSpec.KEY_PREFIX)

    /** 깎인 말이면 참, 이유·살아남은 말이면 거짓. 모르는 종류면 null이다. 같은 버릇을 반대편 카드에 함께 쓰는지 견줄 때 쓴다. */
    fun isCut(): Boolean? = kind()?.let { kind -> kind == EvidenceKind.CUT }

    /**
     * 문장 검증과 본인 줄·칩 후보 확인. 칩은 방향이 맞는 종류에만 쓴다([ChipDirection.allows]): 이유·살아남은 말은 좋은 쪽, 깎인 말은 나쁜 쪽(고마워 칩 포함),
     * 중립 칩(달별 기복, 근무시간 비율 등)은 어느 근거에도 못 쓴다. 한 줄은 고른 말풍선이나 칩(이름, 뜻 풀이, 버릇 낱말)과 낱말이 겹쳐야 하고([TextProblems.grounding]),
     * 지표 칩 이름을 그대로 옮기거나([TextProblems.restated]) 칩·말풍선(보낸 때 포함)에 없는 시간대를 말하거나([TextProblems.timeClaims]),
     * 칩 횟수가 받쳐 주지 않는 잦음 낱말(마다, 매일, 남발)을 쓰면([TextProblems.frequencyClaims]) 떨어진다.
     * 한 줄은 관찰과 펀치의 두 박자여야 하고([TextProblems.beatsOf]), 펀치 박자가 칩·말풍선 낱말만 되읽어도([TextProblems.echoedPunch]) 떨어진다.
     * 말풍선으로 보여 줄 수 없는 지표 칩([QuoteRule.NONE])은 어느 종류 카드든 말풍선 없이(line_id null) 칩만 크게 띄운다.
     * 앞 카드와 겹치는지는 [EvidenceDrafts]가 본다. 말풍선 검사는 [quoteProblems]다.
     */
    fun problems(brief: RoastBrief, rules: RoastRules): List<String> {
        val kind = kind()
        val quoteless = brief.quoteRuleOf(chipKey) == QuoteRule.NONE
        val quote = lineId?.let(brief::quoteOf)
        return quoteProblems(brief, rules) + listOfNotNull(
            "모르는 kind($kindKey)".takeIf { kind == null },
            "line_id가 없다".takeIf { lineId == null && kind?.lineOptional == false && !quoteless },
            "보낸 본인 줄이 아닌 line_id($lineId)".takeIf { lineId != null && quote == null },
            "없는 chip_key($chipKey)".takeUnless { brief.hasFact(chipKey) },
            directionProblem(brief, kind),
            "이 칩($chipKey)은 말풍선 없이 쓴다(line_id를 null로)".takeIf { quoteless && lineId != null && brief.hasFact(chipKey) },
            shortLineProblem(),
            evaluativeProblem(rules),
            lazyPunchProblem(rules),
            cutPraiseProblem(rules),
            restatedQuoteProblem(rules, quote),
            brief.joinedFactsIn(line, rules, quote, brief.contextTextsOf(lineId))?.let { pair -> "$LINE: $JOINED($pair, 고른 말풍선 하나의 일만 쓴다)" },
            inventedProblem(brief, rules),
            deniedFeelingProblem(brief, rules, quote),
            negativeJudgementProblem(brief, rules, quote),
            brief.silenceClaimIn(line, rules, lineId)?.let { word -> "$LINE: $SILENCE($word)" },
            orderClaimProblem(brief, rules, quote),
            brief.partnerActIn(line, rules, lineId, chipKey)?.let { stem -> "$LINE: $PARTNER_ACT($stem, $PARTNER_ACT_HINT)" },
            flatPunchProblem(rules),
            scenelessPunchProblem(brief, rules, quote),
            (rules.fillerPunchIn(line) ?: rules.emptyFrameIn(line))?.let { filler -> "$LINE: $FILLER($filler, $FILLER_HINT)" },
            rules.idiomMisuseIn(line)?.let { idiom -> "$LINE: ${TextProblems.TRANSLATIONESE_SOFT}($idiom, $IDIOM_HINT)" },
            missedFlipProblem(brief, rules),
            brief.restatedStatNumberIn(line, lineId, chipKey)?.let { number -> "$LINE: $RESTATED_STAT($number, 기록 카드에 없는 다른 사실로 쓴다)" },
            brief.inventedLabelHeadIn(label, rules.labelSuffix, rules, lineId)?.let { stem -> "$LABEL: $INVENTED($stem, 말풍선 낱말 + 행동 + 상으로 짓는다)" },
        ) + TextProblems.of(label, RoastTextKind.LABEL, brief, rules).labeled(LABEL) +
            TextProblems.copiedExample(label, brief).labeled(LABEL) + TextProblems.copiedExample(line, brief).labeled(LINE) +
            TextProblems.copiedExampleRun(line, brief, rules).labeled(LINE) +
            TextProblems.copiedLabel(label, rules.labelSuffix, quote).labeled(LABEL) +
            TextProblems.of(
                line, RoastTextKind.EVIDENCE_LINE, brief, rules, brief.hourOfLine(lineId), numberSources(brief, quote), brief.ownSceneOf(lineId), brief.partnerSceneOf(lineId),
                brief.sceneDaysOf(lineId),
            )
                .labeled(LINE) +
            TextProblems.grounding(line, quote, brief.chipTextsOf(chipKey)).labeled(LINE) +
            TextProblems.echoedPunch(line, quote, brief.chipTextsOf(chipKey), rules).labeled(LINE) +
            TextProblems.restated(line, brief.chipOf(chipKey)?.label?.takeIf { brief.isRestatable(chipKey) }).labeled(LINE) +
            TextProblems.timeClaims(line, rules, timeSourcesOf(brief) + brief.contextTextsOf(lineId), quote, brief.timeWordsOfLine(lineId)).labeled(LINE) +
            TextProblems.frequencyClaims(line, rules, brief.chipOf(chipKey), habitsOf(brief), brief.chipTimeTextsOf(chipKey)).labeled(LINE) +
            TextProblems.lazyBeat(line, rules, habitsOf(brief)).labeled(LINE)
    }

    /**
     * 대화에 없는 낱말([RoastBrief.inventedNounIn]) 사유. 첫 문장(관찰)은 이 사람에 대한 사실이라 떨어진다(10차 '자물쇠 멘트').
     * 관찰이 깨끗하면 둘째 문장(펀치)의 비유 낱말 하나는 받는다(13차: '감사 인사인 줄 알았는데 고지서였음'). 펀치에 지어낸 낱말이 둘이면 무거운 벌점이다('새벽 자취 요리').
     */
    private fun inventedProblem(brief: RoastBrief, rules: RoastRules): String? {
        val beats = TextProblems.beatsOf(line, rules)
        val observation = beats.firstOrNull() ?: line
        brief.inventedNounIn(observation, rules, lineId)?.let { noun -> return "$LINE: $INVENTED($noun, $INVENTED_HINT)" }
        val punch = beats.drop(1).joinToString(SPACE)
        val metaphor = brief.inventedNounIn(punch, rules, lineId) ?: return null
        return brief.inventedNounIn(punch.replace(metaphor, SPACE), rules, lineId)
            ?.let { noun -> "$LINE: $INVENTED_SCENE($noun, 비유 낱말은 펀치에 하나까지, 대화에 나온 물건·일로 찌른다)" }
    }

    /**
     * 부인 꼬리표가 이 사람이 실제로 느낀 마음을 부인한 사유(떨어진다, 작가 프롬프트 17판). 고른 말풍선 [quote]나 그 앞뒤 본인 메시지에 마음이 드러났는데([RoastRules.hasAffect])
     * '감동받은 건 아님'처럼 본인 마음([RoastRules.deniedFeelingIn])을 부인하면 장면과 거꾸로다. 산타나 보는 사람의 태도를 부인하는 꼬리표는 받는다.
     * 11차 실측: 퇴근길 마중에 '고마워 자기 진짜 최고야'를 보낸 장면에 '감동받은 건 아님'.
     */
    private fun deniedFeelingProblem(brief: RoastBrief, rules: RoastRules, quote: String?): String? {
        val denial = rules.deniedFeelingIn(line) ?: return null
        val scene = listOfNotNull(quote) + brief.contextTextsOf(lineId, selfOnly = true)
        return "$LINE: 본인이 느낀 마음을 부인했다($denial, 부인 꼬리표는 산타나 보는 사람의 태도에만 붙인다)".takeIf { scene.any(rules::hasAffect) }
    }

    /**
     * '무시함', '말 안 들음' 같은 부정 판단([RoastRules.negativeJudgementIn])을 고른 말풍선 [quote]와 그 앞뒤 메시지에 그런 꼴이 없는데 쓴 사유(떨어진다, 작가 프롬프트 17판).
     * 11차 실측 '상대 의견 무시함', '벚꽃 얘기 들어주지도 않고'는 창 어디에도 근거가 없었다.
     */
    private fun negativeJudgementProblem(brief: RoastBrief, rules: RoastRules, quote: String?): String? {
        val judgement = rules.negativeJudgementIn(line) ?: return null
        val scene = listOfNotNull(quote) + brief.contextTextsOf(lineId)
        return "$LINE: 근거 없는 부정 판단($judgement, 앞뒤 메시지에 그런 일이 있을 때만 쓴다)".takeIf { scene.none(rules::hasNegativeJudgement) }
    }

    /**
     * 순서 단정([RoastRules.orderClaimIn]: 오기도 전에)을 고른 말풍선 [quote]와 앞뒤 본인 메시지가 받쳐 주지 않는 사유(떨어진다, 20판).
     * 14차 심사에서 '답장 오기도 전에 주소부터'가 창의 순서(다른 사람이 먼저 메뉴를 답했다)와 거꾸로였다. 장면이 순서를 말했으면([RoastRules.saysOrder]) 받는다.
     */
    private fun orderClaimProblem(brief: RoastBrief, rules: RoastRules, quote: String?): String? {
        val claim = rules.orderClaimIn(line) ?: return null
        val scene = listOfNotNull(quote) + brief.contextTextsOf(lineId, selfOnly = true)
        return "$LINE: 창에 없는 순서 단정($claim, 앞뒤 메시지에 나온 순서로만 쓴다)".takeUnless { rules.saysOrder(scene) }
    }

    /**
     * 고른 말풍선에 반전 글([RoastBrief.flipOf])이 있는데 펀치 박자가 그 뒤 창(다음 답, 본인 다음 말)의 낱말도 제 칩 값도 쓰지 않은 사유(벌점, 20판).
     * 14차 심사의 높은 점수 카드는 둘째 문장이 바로 다음 답을 뒤집었다('아직'을 놓치지 않음). 반전을 쓴 후보를 앞세운다.
     */
    private fun missedFlipProblem(brief: RoastBrief, rules: RoastRules): String? {
        brief.flipOf(lineId) ?: return null
        val punch = TextProblems.beatsOf(line, rules).drop(1).joinToString(SPACE).ifBlank { return null }
        val chipValue = brief.chipOf(chipKey)?.value
        if (chipValue != null && chipValue in punch) return null
        val stems = brief.contextTextsAfter(lineId).flatMap(TextProblems::contentStemsOf).toSet()
        val used = TextProblems.contentStemsOf(punch).any(stems::contains)
        return "$LINE: $MISSED_FLIP(다음 답이나 본인 다음 말을 둘째 문장에 네 말로 푼다)".takeUnless { used }
    }

    /**
     * 근거 한 줄이 뒤집지 않고 일만 이어 말한 사유(무거운 벌점, 22판). 둘째 박자가 서술 꼴([RoastRules.narrates]: 뒤이어 ~, ~답이 돌아옴, ~나섬)이고
     * 한 줄 어디에도 뒤집는 표지([RoastRules.twistIn]: 정작, 알고 보니, ~더니, 대신)가 없으며 둘째 박자에 숫자·따옴표 인용·허용 유행어도 없으면 걸린다.
     * 16차 심사 REASON·CUT 줄이 '~전함. ~나섬.', '~밝힘. ~답이 돌아옴.'처럼 요약에 그쳤다. 서술 꼴이 아닌 둘째 박자는 보지 않는다(멀쩡한 결과 박자를 벌주지 않는다).
     */
    private fun flatPunchProblem(rules: RoastRules): String? {
        val punch = TextProblems.beatsOf(line, rules).takeIf { beats -> beats.size >= MIN_BEATS }?.drop(1)?.joinToString(SPACE) ?: return null
        val twisted = rules.twistIn(line) != null || DIGIT.containsMatchIn(punch) || TextProblems.QUOTE.containsMatchIn(punch) || rules.slangCountIn(punch) > 0
        return "$LINE: $FLAT_PUNCH".takeIf { !twisted && rules.narrates(punch) }
    }

    /**
     * 둘째 박자(펀치)가 고른 말풍선 [quote], 그 앞뒤 창, 칩 글 어디의 낱말도 쓰지 않은 사유(무거운 벌점, 23판). 숫자·따옴표 인용이 있으면 칩 숫자나 말로 찌른 것이라 보지 않는다.
     * 17차 심사에서 근거 카드 웃음 점수가 9~15/20에 머물렀다. 펀치가 창에 있는 반응·다음 말 대신 '어차피 오늘 울려고 했음', '리액션은 챙겼음'처럼 장면 밖 말로 맺었다.
     * 창이 없는 줄은 보지 않는다(말풍선 하나와 칩 숫자로만 쓰는 줄이다).
     */
    private fun scenelessPunchProblem(brief: RoastBrief, rules: RoastRules, quote: String?): String? {
        val window = brief.contextTextsOf(lineId).ifEmpty { return null }
        val punch = TextProblems.beatsOf(line, rules).takeIf { beats -> beats.size >= MIN_BEATS }?.drop(1)?.joinToString(SPACE) ?: return null
        if (DIGIT.containsMatchIn(punch) || TextProblems.QUOTE.containsMatchIn(punch)) return null
        val scene = (window + listOfNotNull(quote) + brief.chipTextsOf(chipKey)).flatMap(TextProblems::contentStemsOf).toSet()
        return "$LINE: $SCENELESS_PUNCH".takeIf { TextProblems.contentStemsOf(punch).none(scene::contains) }
    }

    /** 숫자를 지어낸 것으로 보지 않는 근거 글: 칩 값, 고른 말풍선 [quote], 그 앞뒤 창의 메시지(13차부터 다른 사람이 받아친 말의 수도 장면의 사실로 친다). */
    private fun numberSources(brief: RoastBrief, quote: String?): List<String> =
        listOfNotNull(brief.chipOf(chipKey)?.value, quote) + brief.contextTextsOf(lineId)


    /**
     * 시간대 낱말의 칩 근거. 말풍선을 붙인 카드는 칩이 아니라 그 말풍선을 실제로 보낸 시간대([RoastBrief.timeWordsOfLine])와 말풍선 글로만 잰다(12차).
     * 말풍선이 없거나 보낸 때를 모르면 칩 글(이름, 값, 버릇 낱말)로 잰다.
     */
    private fun timeSourcesOf(brief: RoastBrief): List<String> = if (brief.timeWordsOfLine(lineId).isEmpty()) brief.chipTimeTextsOf(chipKey) else emptyList()

    /**
     * 둘째 박자(펀치)가 버릇 묘사 끝말([RoastRules.lazyBeatEndings]: 연발함, 남발함, 외침)로 끝나는 사유(무거운 벌점). '고맙다는 말만 연발함'은 칩을 한 번 더 말할 뿐 펀치가 아니다.
     */
    private fun lazyPunchProblem(rules: RoastRules): String? {
        val punch = TextProblems.beatsOf(line, rules).takeIf { beats -> beats.size >= MIN_BEATS }?.lastOrNull() ?: return null
        val last = TRAILING.replace(punch.trim(), "").substringAfterLast(SPACE)
        return LAZY_PUNCH.takeIf { rules.lazyBeatEndings.any { ending -> last == ending || last.endsWith(ending) } }
    }

    /**
     * 깎인 말 카드의 둘째 박자가 칭찬([RoastRules.sincerePraiseIn]: 끌어올림, 든든, 다정)인 사유. 깎인 말은 점수를 깎은 까닭이라 펀치에서 칭찬하면 카드가 뒤집힌다(10차 실측 '모두의 템포를 끌어올림').
     * '핑계 하나는 완벽함'처럼 범위를 좁힌 비꼼과 유행어·밈 틀이 든 박자는 칭찬으로 보지 않는다.
     */
    private fun cutPraiseProblem(rules: RoastRules): String? {
        if (kind() != EvidenceKind.CUT) return null
        val punch = TextProblems.beatsOf(line, rules).takeIf { beats -> beats.size >= MIN_BEATS }?.lastOrNull() ?: return null
        return rules.sincerePraiseIn(punch)?.let { word -> "$LINE: 깎인 말 둘째 박자가 칭찬이다($word, 놀림이나 그래서 벌어진 일로 깎는다)" }
    }

    /**
     * 첫 문장이 고른 말풍선 [quote]의 낱말을 거의 그대로 다시 말하는 사유(벌점). 카드에 말풍선이 이미 떠 있어 첫 문장은 그 말이 나온 장면·대상·결과를 짚어야 한다.
     * 첫 문장 내용 낱말(두 음절 이상) 가운데 절반 이상이 말풍선 낱말과 앞 두 글자가 같으면 되읽은 것이다. 낱말이 둘보다 적으면 보지 않는다.
     */
    private fun restatedQuoteProblem(rules: RoastRules, quote: String?): String? {
        quote ?: return null
        val first = TextProblems.beatsOf(line, rules).takeIf { beats -> beats.size >= MIN_BEATS }?.first() ?: return null
        val words = HANGUL_RUN.findAll(TextProblems.QUOTE.replace(first, SPACE)).map { match -> match.value }.toList()
        if (words.size < MIN_RESTATED_WORDS) return null
        val stems = HANGUL_RUN.findAll(quote).map { match -> match.value.take(STEM) }.toSet()
        val shared = words.count { word -> word.take(STEM) in stems }
        return RESTATED_QUOTE.takeIf { shared * 2 >= words.size && shared >= MIN_RESTATED_WORDS }
    }

    /**
     * 작가가 쓴 한 줄이 [MIN_WRITTEN_LINE]자보다 짧은 사유. 관찰(누가·무엇·언제·어떤 물건)과 펀치를 두 문장으로 꽉 채워 30~50자로 쓰게 한다.
     * 글자 수 상한을 넘은 줄은 공통 검사([RoastTextKind.EVIDENCE_LINE])가 따로 떨어뜨린다.
     */
    private fun shortLineProblem(): String? {
        val length = line.codePointCount(0, line.length)
        return "line: 한 줄이 짧다(${length}자, 관찰과 펀치 두 문장을 ${MIN_WRITTEN_LINE}자 이상으로 채운다)".takeIf { length in 1 until MIN_WRITTEN_LINE }
    }

    /**
     * 이유·살아남은 말 카드의 둘째 박자가 칭찬만 하는 사유(무거운 벌점, [RoastSeverity.penaltyOf]). 칭찬 평가 끝말([RoastRules.evaluativeCloserIn]: 대단함, 매끄러움, 에너지가 됨)로 끝나거나
     * 칭찬 낱말([RoastRules.sincerePraiseIn]: 따뜻함 폭발함, 진심임)로 칭찬하면 걸린다. 반전·부인 꼬리표('감격한 건 아님')·밈 틀이 든 박자는 놀림이라 보지 않는다.
     * 깎인 말의 칭찬은 [cutPraiseProblem]이 떨어뜨린다. 12차: 10차 실측 사유 카드 둘째 박자가 '따뜻함 폭발함', '일정 잡기에 아주 진심임'처럼 칭찬으로 끝났다.
     */
    private fun evaluativeProblem(rules: RoastRules): String? {
        if (kind() != EvidenceKind.REASON && kind() != EvidenceKind.KEEP) return null
        val punch = TextProblems.beatsOf(line, rules).takeIf { beats -> beats.size >= MIN_BEATS }?.lastOrNull() ?: return null
        val praise = rules.evaluativeCloserIn(punch) ?: rules.sincerePraiseIn(punch)
        return praise?.let { "$LINE: ${TextProblems.EVALUATIVE_PUNCH}" }
    }

    /** 이 카드 칩의 버릇 낱말(칩 이름, 버릇 낱말, 입버릇 표기). 첫 박자가 칩을 되읽는지 볼 때 쓴다. */
    private fun habitsOf(brief: RoastBrief): List<String> =
        listOfNotNull(brief.chipOf(chipKey)?.label, brief.phraseOf(chipKey)) + brief.facts.find(chipKey)?.topics.orEmpty()

    /** 칩 방향이 이 카드 종류와 맞지 않는 사유. 칩 후보가 아니거나 종류를 모르면 보지 않는다. */
    private fun directionProblem(brief: RoastBrief, kind: EvidenceKind?): String? {
        val direction = brief.directionOf(chipKey) ?: return null
        if (kind == null || direction.allows(kind)) return null
        val allowed = direction.kindKeys().orEmpty()
        return "이 칩($chipKey)은 ${kind.key}에 쓰지 않는다(쓸 수 있는 kind: ${allowed.ifEmpty { listOf(NO_KIND) }.joinToString(", ")})"
    }

    /**
     * 고른 말풍선 검사. ㅇㅇ·ㅋㅋ 같은 반응이나 한글이 세 음절 이하인 단답([QuoteText.isSubstantial])은 버릇을 보여 주지 못해 떨어진다.
     * 짧은 말풍선 칩([QuoteRule.SHORT]) 카드는 짧게 끊은 답 자체가 버릇이라 한 음절 이상 보이는 짧은 줄([QuoteText.isShowable])도 받는다(13차).
     * 말풍선은 칩의 말풍선 조건([RoastBrief.quoteFits])에 맞아야 한다. 입버릇 칩이면 그 입버릇이 있어야 하고(칩 횟수와 같은 표면형),
     * 물음표 칩이면 물음표가, 따뜻한 말 칩이면 따뜻한 말이 든 줄이어야 한다. 칩과 말풍선이 다른 이야기를 하지 않게 한다('언제 가능?'에 피크타임 칩).
     * 선물 받는 이유·살아남은 말에는 칭찬을 뒤집는 말('수고했다 근데 별로임'의 근데)이 든 말풍선을 쓰지 않는다.
     */
    private fun quoteProblems(brief: RoastBrief, rules: RoastRules): List<String> {
        val quote = lineId?.let(brief::quoteOf) ?: return emptyList()
        val praising = kind() == EvidenceKind.REASON || kind() == EvidenceKind.KEEP
        val rule = brief.quoteRuleOf(chipKey)
        val phrase = brief.phraseOf(chipKey)
        val mismatched = brief.hasFact(chipKey) && rule != QuoteRule.NONE && !brief.quoteFits(chipKey, lineId)
        return listOfNotNull(
            "말풍선이 너무 짧다(한글 ${QuoteText.MIN_SYLLABLES}음절 이상인 줄만 고른다)".takeUnless { QuoteText.isSubstantial(quote) || (rule == QuoteRule.SHORT && QuoteText.isShowable(quote)) },
            "말풍선에 칩 입버릇('$phrase')이 없다".takeIf { phrase != null && mismatched },
            "말풍선이 칩과 맞지 않는다(${rule.hint})".takeIf { phrase == null && mismatched },
            rules.flipIn(quote)?.takeIf { praising }?.let { flip -> "칭찬을 뒤집는 말풍선($flip)은 reason·keep 근거로 쓰지 않는다" },
        )
    }

    /** 다시 쓰기 입력에 싣는 받아 둔 카드. */
    fun toKept(): KeptCard = KeptCard(kindKey, lineId, chipKey, label, line)

    /**
     * 한 줄에서 대화에 없는 낱말 [word]가 든 꾸밈 어절('요트처럼', '요트급', '요트 같은'의 요트 같은 꼴, [MODIFIER_TAILS])을 뺀 카드(13차, 서버가 카드를 지우지 않고 고쳐 살릴 때).
     * 주어·목적어 어절은 빼면 문장이 깨지므로 빼지 않는다. 뺀 뒤 한 줄이 [MIN_WRITTEN_LINE]자보다 짧거나 꾸밈 어절을 찾지 못하면 null이다. 뺀 문장도 모든 검증을 다시 거친다([RoastCandidates]).
     */
    fun withoutWord(word: String): EvidenceDraft? {
        val tokens = line.split(SPACE)
        val index = tokens.indexOfFirst { token -> token.startsWith(word) && token.removePrefix(word) in MODIFIER_TAILS }.takeIf { found -> found >= 0 } ?: return null
        val trimmed = (tokens.take(index) + tokens.drop(index + 1)).joinToString(SPACE)
        return copy(line = trimmed).takeIf { trimmed.codePointCount(0, trimmed.length) >= MIN_WRITTEN_LINE }
    }

    /** 검증을 통과한 이 카드를 저장할 근거로 바꾼다. 말풍선과 칩은 [brief]에서 서버가 채운다. */
    fun toEvidence(brief: RoastBrief): RoastEvidence? {
        val kind = kind() ?: return null
        return RoastEvidence(
            kind, lineId, chipKey, brief.chipOf(chipKey), lineId?.let(brief::quoteOf), RoastEvidence.labelOf(label), line, RoastSource.AI,
            brief.dimensionOf(chipKey, kind),
        )
    }

    companion object {
        /** 작가가 쓴 근거 한 줄의 글자 수 하한. 프롬프트는 30~50자를 바라고, 검증은 조금 짧은 줄까지 받아 대체 문장으로 너무 자주 넘어가지 않게 한다. */
        const val MIN_WRITTEN_LINE = 24
        private const val LABEL = "label"
        private const val LINE = "line"
        private const val NO_KIND = "없음, hero_chip_key로만"
        private const val MIN_BEATS = 2

        /** 서로 다른 말풍선의 구체 낱말을 한 장면으로 엮은 사유(벌점, [RoastBrief.joinedFactsIn]). */
        const val JOINED = "다른 말풍선의 일을 한 장면에 엮었다"

        /** 다른 사람이 답했는데 아무도 답하지 않았다고 쓴 사유(떨어진다, 13차, [RoastBrief.silenceClaimIn]). */
        const val SILENCE = "다른 사람이 답한 장면을 조용하다고 했다"

        /** 대화·앞뒤 창·칩 어디에도 없는 낱말을 쓴 사유(떨어진다, [RoastBrief.inventedNounIn]). */
        const val INVENTED = "대화에 없는 낱말"

        /** 대화에 없는 낱말 사유의 고침 힌트. 상대 반응은 써도 되지만 짧게 산타 말로 옮긴다. */
        private const val INVENTED_HINT = "고른 말풍선과 그 앞뒤 메시지에 나온 것만 쓴다. 다른 사람 반응은 짧게 네 말로, 다른 사람 말 8자 이상 그대로 옮기지 않는다"

        /** 펀치·마지막 한 줄·산타의 한마디에 대화에 없는 낱말을 쓴 사유(무거운 벌점). 비유일 수 있어 떨어뜨리지 않는다. */
        const val INVENTED_SCENE = "지어낸 장면 낱말"

        /**
         * 근거 카드 한 줄이 숫자·기록 카드에 이미 찍힌 수를 되읽은 사유(떨어진다, 19판). 13차 심사에서 같은 대표 숫자가 카드 서너 장에 되풀이됐다.
         * 고른 말풍선과 앞뒤 창에 그대로 있는 수는 장면의 사실이라 걸리지 않는다([RoastBrief.restatedStatNumberIn]).
         */
        const val RESTATED_STAT = "기록 카드에 찍힌 숫자를 되읽었다"

        /** 누구에게나 붙는 채움말 펀치를 쓴 사유(떨어진다, 20판, [RoastRules.fillerPunchIn]). 23판부터 근거 한 줄의 빈 틀([RoastRules.emptyFrameIn]: 장부에, 밑줄, 빨간 줄)도 이 사유다. */
        const val FILLER = "채움말 펀치"

        /** 뜻과 다르게 쓰기 쉬운 관용구 사유의 풀이(벌점, 23판). 17차 심사 '입이 무거움'(고맙다는 말을 아꼈다는 뜻으로 씀). */
        const val IDIOM_HINT = "관용구 뜻대로만 쓴다. 입이 무겁다는 비밀을 지킨다는 말이다"
        private const val FILLER_HINT = "다음 답이나 본인 다음 말, 칩 숫자로 뒤집는다"

        /** 반전 글이 있는 말풍선인데 펀치가 그 반전을 쓰지 않은 사유(벌점, 20판). */
        const val MISSED_FLIP = "반전을 놓쳤다"

        /** 다른 사람이 한 말·일을 이 사람의 일로 쓴 사유의 틀 머리(떨어진다, 편집이 고쳐 쓴다, 22판). */
        const val PARTNER_ACT = "다른 사람이 한 일을 본인 일로 썼다"
        private const val PARTNER_ACT_HINT = "다른 사람 말에만 나온 일은 '~라는 답', '~냐는 물음'처럼 이 사람이 받은 말로 쓴다"

        /** 근거 한 줄이 뒤집지 않고 일만 이어 말한 사유(무거운 벌점, 22판). */
        const val FLAT_PUNCH = "둘째 박자가 서술만 한다(정작·알고 보니·~더니처럼 뒤집거나 칩 숫자·과장된 결과로 찌른다)"

        /** 둘째 박자가 말풍선·창·칩 어디의 낱말도 쓰지 않은 사유(무거운 벌점, 23판). */
        const val SCENELESS_PUNCH = "둘째 박자가 장면 밖이다(창에 있는 다음 답·본인 다음 말이나 칩 숫자로 뒤집는다)"

        private val DIGIT = Regex("[0-9]")
        private const val LAZY_PUNCH = "line: 둘째 박자가 버릇 묘사로 끝난다(연발함·외침 대신 반전, '~한 건 아님' 꼬리표, 과장된 결과로 맺는다)"
        private const val RESTATED_QUOTE = "line: 첫 문장이 말풍선을 다시 말한다(카드에 말풍선이 이미 뜬다. 그 말이 나온 장면·대상·결과를 짚는다)"
        private const val MIN_RESTATED_WORDS = 2
        private const val STEM = 2
        private const val SPACE = " "

        /** 꾸밈 어절로 보고 뺄 수 있는 낱말 뒤 꼬리('처럼', '같은', '급', '의'). */
        private val MODIFIER_TAILS = setOf("처럼", "같은", "같이", "급", "풍", "의")
        private val HANGUL_RUN = Regex("[가-힣]{2,}")
        private val TRAILING = Regex("[\\s.,~…?!'\"‘’“”]+$")
    }
}
