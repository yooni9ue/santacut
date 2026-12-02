package com.santacut.domain.roast.model

/**
 * 덱 숫자·안전·칭호 꼴로 작가 문장을 떨어뜨리는 16차 검사. [TextProblems.of]가 모든 작가 문장에 붙인다. 사유는 모두 떨어뜨리는 사유다([RoastSeverity.HARD]).
 *
 * - 방향 말([DirectionWord])이 덱 숫자([RoastBrief.deckFacts])와 거꾸로다: 569개에 '조용한 한 해', 지분 43%에 '대부분이 내 거'.
 * - 건강·병·약이나 돈 사정·잃은 돈([SensitiveText])을 말한다: 상대의 비염·독감, '고스톱 만원 잃고'(F5 자동 실패 경계).
 * - 꼴찌를 짚는 순위 말('4명 중 4등 자리에 옴', '꼴찌', 'N등에 도달'): 순위는 늘 보이지만 축하하는 자리다.
 * - 칭호·라벨이 지표 이름이나 자모 토막, 입버릇 줄기 토막을 붙인 꼴('낮은ㅋ밀도왕', '내년ㄱ상', '하나괜찮상'). 한 글자 감탄사를 머리에 붙인 꼴('헉수영상')은 자연스러운 상 이름과 가를 수 없어 보지 않는다.
 * - 판정 한 줄·마지막 한 줄·산타의 한마디·캐릭터 한 줄이 지표 이름(칩 이름)을 그대로 말한다('산타 기록엔 ㅋ 밀도.', 'ㅋ 밀도 낮추고'). 숫자 이름은 칩이 보여 주고 문장은 장면으로 쓴다.
 *
 * 사유 값은 작가 문장 조각이라 로그에서는 가린다([RoastChecks.loggedReasons]).
 */
object DeckWordProblems {
    const val DIRECTION = "덱 숫자와 거꾸로 말한다"
    const val SENSITIVE = "건강·돈 사정을 공유 카드에 실었다"
    const val LAST_PLACE = "꼴찌를 짚는 순위 말"
    const val GLUED_TITLE = "지표 이름·자모 토막을 붙인 칭호"
    const val METRIC_NAME = "지표 이름을 문장에 그대로 썼다"

    /** 꼴찌를 짚는 말. 순위 자리 뒤 '자리에 옴', '에 도달', '에서 살아남음'과 꼴찌·꼴등·최하위. 1등·1위·첫 자리를 말한 것은 축하라 뺀다([isTopRank]). */
    private val LAST_PLACE_WORDS = Regex(
        "꼴찌|꼴등|최하위|맨 꼴|(등|위|등수)\\s?(자리에 (옴|왔|앉)|에 도달|에 안착|까지 (옴|왔)|에서 (살아남|버텨|버팀)|으로 (밀려|떨어))",
    )

    /** 순위 말 앞의 1등·1위·첫. 이 말에 붙은 '자리에 옴'은 꼴찌가 아니다. */
    private val TOP_RANK = Regex("(1|일|첫)\\s?$")

    /** 자모 토막을 상·왕 앞이나 낱말 사이에 붙인 꼴('내년ㄱ상', '낮은ㅋ밀도왕'). */
    private val GLUED_JAMO = Regex("[가-힣][ㄱ-ㅎㅏ-ㅣ]+[?!~]*[가-힣]|[ㄱ-ㅎㅏ-ㅣ][?!~]*(상|왕)$")

    /** 상·왕 앞에 붙으면 동사·형용사 줄기 토막이 되는 끝 글자('괜찮상', '싶왕'). */
    private val STEM_ENDINGS = setOf('찮', '않', '같', '싶', '겠', '었', '았', '했')

    /** 칭호·라벨에 그대로 붙이면 안 되는 지표 이름(칩 이름, 띄어쓰기 없이 비교). */
    private val METRIC_NAMES = listOf(
        "ㅋ밀도", "이모지밀도", "새벽출몰률", "달별기복", "평균길이", "짧은말풍선", "물음표살포율", "느낌표말풍선", "답장간격", "주말출몰률", "아침출몰률",
        "근무시간출몰률", "피크타임몰빵률", "하루폭주배수", "말풍선살포량", "협력점수", "밀도",
    )

    /**
     * 맺음 문장에 쓰면 안 되는 지표 이름(띄어쓰기 없이 비교). 말로도 자연스러운 '답장 간격', '짧은 말풍선', '평균 길이'는 문장에서 받는다.
     * '밀도'는 앞이 한글이 아닐 때만('ㅋ 밀도', 'ㅋ밀도') 지표 이름으로 본다('인구밀도'는 아니다).
     */
    private val SENTENCE_METRICS = listOf(
        Regex("(?<![가-힣])밀도"), Regex("새벽출몰률"), Regex("달별기복"), Regex("물음표살포율"), Regex("느낌표말풍선"), Regex("주말출몰률"),
        Regex("아침출몰률"), Regex("근무시간출몰률"), Regex("피크타임몰빵률"), Regex("하루폭주배수"), Regex("말풍선살포량"), Regex("협력점수"),
    )

    private val GLUED_KINDS = setOf(RoastTextKind.TITLE, RoastTextKind.LABEL)

    /** 지표 이름을 말하면 안 되는 맺음 문장. 근거 카드 한 줄은 칩 옆에 놓여 칩 이름을 짚어도 된다. */
    private val SENTENCE_KINDS = setOf(RoastTextKind.VERDICT_LINE, RoastTextKind.FINAL_LINE, RoastTextKind.SANTA_MEMO, RoastTextKind.PERSONA_LINE)

    /** [text]([kind])의 16차 사유. 없으면 빈 목록이다. */
    fun of(text: String, kind: RoastTextKind, brief: RoastBrief): List<String> {
        val bare = TextProblems.QUOTE.replace(text, " ")
        return listOfNotNull(
            DirectionWord.contradictionOf(text, brief.deckFacts)?.let { found -> "$DIRECTION($found)" },
            "$SENSITIVE(건강·돈)".takeIf { SensitiveText.revealsInSentence(bare) },
            LAST_PLACE_WORDS.findAll(bare).firstOrNull { match -> !isTopRank(bare, match) }?.let { found -> "$LAST_PLACE(${found.value}, 순위는 축하하는 말로만 쓴다)" },
            gluedTitleIn(text, brief.phraseTokens())?.takeIf { kind in GLUED_KINDS }?.let { found -> "$GLUED_TITLE($found, 사람을 부르는 자연스러운 말로 쓴다)" },
            metricNameIn(text)?.takeIf { kind in SENTENCE_KINDS }?.let { found -> "$METRIC_NAME($found, 숫자 이름은 칩에 맡기고 장면으로 쓴다)" },
        )
    }

    /** 따옴표 인용 밖에서 [text]가 말하는 지표 이름([SENTENCE_METRICS], 띄어쓰기 없이 견준다). 없으면 null이다. 조회 때 저장 문장을 바꾸는 데도 쓴다. */
    fun metricNameIn(text: String): String? {
        val compact = TextProblems.QUOTE.replace(text, " ").replace(" ", "")
        return SENTENCE_METRICS.firstNotNullOfOrNull { pattern -> pattern.find(compact)?.value }
    }

    /** [match]가 순위 말(등·위로 시작)이고 그 바로 앞이 1등·1위·첫인지. */
    private fun isTopRank(text: String, match: MatchResult): Boolean = match.value.first() in RANK_HEADS && TOP_RANK.containsMatchIn(text.substring(0, match.range.first))

    private const val RANK_HEADS = "등위"

    /**
     * 칭호·라벨 [text]가 지표 이름을 붙였거나, 자모 토막을 붙였거나, 입버릇 [phrases]를 상·왕 앞 줄기 토막으로 붙인 꼴이면 그 조각. 아니면 null이다.
     * 따옴표로 감싼 입버릇(''ㄱ?' 감별사')은 붙인 꼴이 아니다.
     */
    fun gluedTitleIn(text: String, phrases: Collection<String>): String? {
        val compact = TextProblems.QUOTE.replace(text, " ").replace(" ", "")
        METRIC_NAMES.firstOrNull(compact::contains)?.let { name -> return name }
        GLUED_JAMO.find(compact)?.let { found -> return found.value }
        return phrases.filter { phrase -> phrase.isNotBlank() && phrase in compact }.firstOrNull { phrase -> isGluedPhrase(compact, phrase) }
    }

    /** 입버릇 [phrase]가 [compact] 안에서 상·왕 바로 앞의 동사·형용사 줄기 토막인지('하나괜찮상'). */
    private fun isGluedPhrase(compact: String, phrase: String): Boolean {
        val after = compact.getOrNull(compact.indexOf(phrase) + phrase.length)
        return phrase.last() in STEM_ENDINGS && (after == '상' || after == '왕')
    }
}
