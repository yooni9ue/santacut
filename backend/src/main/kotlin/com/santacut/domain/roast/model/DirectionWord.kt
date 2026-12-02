package com.santacut.domain.roast.model

/**
 * 숫자의 방향을 말하는 낱말 표(16차). 낱말마다 그 말이 거짓이 되는 덱 숫자([DeckFacts]) 조건을 함께 둔다.
 * 서버 문구는 이 조건에 걸리는 후보를 고르지 않고, 작가 문장은 걸리면 떨어진다([DirectionWords]).
 * 16차 판정의 실측: 569개에 '조용한 한 해', 출석 67일에 '조용한 날이 손에 꼽히는', 5.3배에 '한 뼘 더', 지분 43%에 '대부분이 내 거', 짧은 말 10%에 '단답'.
 * 따옴표 인용 안의 말(본인이 실제로 친 말), 바로 뒤에서 부정한 말('조용한 한 해는 아님'), 방을 꾸미는 말('방이 조용한 날')은 이 사람 숫자를 말한 것이 아니라 보지 않는다.
 *
 * @property pattern 방향 낱말
 * @property contradicts 이 낱말이 덱 숫자와 거꾸로 말하는지. 모르는 값(null)에는 거짓이다.
 */
enum class DirectionWord(val pattern: Regex, private val contradicts: (DeckFacts) -> Boolean) {
    /** 말수가 적다는 말. 방 평균 이상(방 집계가 없으면 말풍선 300개 이상) 보냈으면 거짓이다. */
    QUIET(
        Regex("조용한 (한 )?해|조용히 (지나|보낸|불탄)|조용한 편|과묵|말수[는가]? ?(적|없)|말은 아껴|말이 없는|말 없는 편|묵언|희귀템처럼"),
        { facts -> facts.messageCount != null && facts.isTalkative() },
    ),

    /** 거의 날마다 왔다는 말. 대화 기간 대비 출석 비율([DeckFacts.attendanceRatio])이 [DAILY_RATIO] 아래면 거짓이다. */
    DAILY(
        Regex("조용한 날이 (손에 꼽|거의 없|별로 없)|안 온 날 (세는|이 거의)|결석.{0,6}손에 꼽|빈칸이 (별로|거의) 없|하루도 (안 빠|빠짐없)|매일 출석|개근"),
        { facts -> facts.attendanceRatio()?.let { ratio -> ratio < DAILY_RATIO } == true },
    ),

    /** 평소보다 조금 더 했다는 말. 가장 바쁜 날이 평소의 [BIG_MULTIPLE]배 이상이면 거짓이다. */
    SLIGHT(
        Regex("한 뼘 더|살짝 더 떠든|조금 더 떠든|평소보다 (살짝|조금|약간)"),
        { facts -> facts.busiestMultiple?.let { multiple -> multiple >= BIG_MULTIPLE } == true },
    ),

    /** 방 말의 대부분이 내 것이라는 말. 지분이 [MAJORITY_PERCENT]% 아래면 거짓이다. */
    MOST(
        Regex("대부분이 내|지분 대부분|거의 다 내 (거|말)|알림 (지분|목록).{0,4}(독점|대부분)|혼자 다 떠|방을 독점"),
        { facts -> facts.sharePercent?.let { share -> share < MAJORITY_PERCENT } == true },
    ),

    /** 짧게 답한다는 말. 짧은 말 비율이 보통보다 많은 쪽도, 'ㅇㅇ' 같은 짧은 답 근거([RoastBrief.shortReplier])도 아니면 거짓이다. */
    SHORT_REPLY(
        Regex("단답|단타로 답|한 글자 답|짧게만 답"),
        { facts -> facts.shortReplyHigh == false },
    ),

    /**
     * 짧게 끊어 말한다는 말. 평균 말풍선 길이가 보통 이상([DeckFacts.longWriter])이고 짧은 말이 많은 쪽([DeckFacts.shortReplyHigh])도 아니면 거짓이다
     * (17차: 평균 20.2자에 '짧고 굵게가 철칙', 짧은 말풍선 2%에 '할 말만 딱').
     */
    BRIEF(
        Regex("짧고 굵|할 말만 딱|딱딱 끊|군더더기 없|한두 마디로"),
        { facts -> facts.longWriter == true && facts.shortReplyHigh != true },
    ),

    /** 모임을 이끈다는 말. 단톡에서 방을 이끈 흔적([DeckFacts.organizer])이 없으면 거짓이다(17차: 지분 18%인 사람에게 '점심 회의 소집함'). */
    ORGANIZER(
        Regex("회의 소집|소집(함|했|하는)|총대|판을? 깔|모임을? (잡|주도)|약속을? 다 잡|진두지휘"),
        { facts -> facts.organizer == false },
    ),

    /** 물음표를 많이 친다는 말. 물음표 비율이 적은 쪽([DeckFacts.questionLow])이면 거짓이다(18차: 물음표 2%인 사람의 칭호 '물음표살포기'). */
    QUESTION(
        Regex("물음표|질문(왕|봇|러|폭격|담당|공장|요정)|궁금증 ?(대장|폭발|왕)"),
        { facts -> facts.questionLow == true },
    ),

    /** 밤·새벽에 산다는 말. 새벽 비율이 적은 쪽([DeckFacts.nightLow])이면 거짓이다(18차: 새벽 2%인 사람의 칭호 '밤 출몰러'). 시각을 적은 사실('새벽 1시')은 보지 않는다. */
    NIGHT(
        Regex("새벽(형|파|러|족|반|감성|출몰|담당|마다)|야행성|올빼미|밤 ?출몰|밤샘|밤마다|밤의 (지배자|제왕|주인)"),
        { facts -> facts.nightLow == true },
    ),
    ;

    /** [text]가 이 낱말을 덱 숫자 [facts]와 거꾸로 쓰면 그 낱말. 아니면 null이다. 따옴표 인용, 바로 뒤 부정, 방을 꾸미는 말은 보지 않는다. */
    fun contradictionIn(text: String, facts: DeckFacts): String? {
        if (!contradicts(facts)) return null
        val bare = TextProblems.QUOTE.replace(text, " ")
        return pattern.findAll(bare).firstOrNull { match -> !isExempt(bare, match.range) }?.value
    }

    /** [range] 자리의 낱말이 바로 뒤에서 부정되거나('아님', '않음'), 바로 앞이 방을 가리키는 주어('방이', '단톡은')인지. */
    private fun isExempt(text: String, range: IntRange): Boolean {
        val after = text.substring(range.last + 1).take(NEGATION_WINDOW)
        val before = text.substring(0, range.first).takeLast(ROOM_WINDOW)
        return NEGATION.containsMatchIn(after) || ROOM_SUBJECT.containsMatchIn(before)
    }

    companion object {
        /** [text]에 덱 숫자 [facts]와 거꾸로인 방향 낱말이 하나라도 있으면 그 낱말. 없으면 null이다. */
        fun contradictionOf(text: String, facts: DeckFacts): String? =
            entries.firstNotNullOfOrNull { word -> word.contradictionIn(text, facts) } ?: frequencyClaimIn(text, facts) ?: topClaimIn(text, facts)

        /**
         * '매번·늘·항상·말끝마다' 같은 잦음 말이 바로 뒤 입버릇(첫 두 글자 줄기로 찾는다, '고마워' → '고마움')을 꾸미는데 그 입버릇을 [FREQUENT_MIN]번도 안 쳤으면 그 말.
         * 17차: '고마워' 4번인 사람에게 '매번 고마움을 먼저 챙기는 사람'. 덱에 그 입버릇 횟수가 없으면 막지 않는다.
         */
        private fun frequencyClaimIn(text: String, facts: DeckFacts): String? {
            val match = FREQUENT.find(text) ?: return null
            val window = text.substring(match.range.last + 1).take(FREQUENT_WINDOW)
            val rare = facts.phraseCounts.entries.firstOrNull { (phrase, count) -> count < FREQUENT_MIN && stemOf(phrase)?.let(window::contains) == true }
            return rare?.let { match.value + " " + it.key }
        }

        /** '최다 입버릇'·'제일 많이 친' 말에 따옴표로 든 입버릇이 가장 많이 친 입버릇(공동 1위 포함)이 아니면 그 입버릇(17차: 'ㅇㅋ' 4번이 1위인데 '괜찮' 2번을 최다 입버릇이라 함). */
        private fun topClaimIn(text: String, facts: DeckFacts): String? {
            if (!TOP_CLAIM.containsMatchIn(text)) return null
            val top = facts.topPhraseCount() ?: return null
            val quoted = TextProblems.QUOTE.findAll(text)
                .mapNotNull { match -> match.groupValues.drop(1).firstOrNull(String::isNotEmpty) }
                .filter(facts.phraseCounts::containsKey).toList()
            if (quoted.isEmpty() || quoted.any { phrase -> facts.phraseCounts[phrase] == top }) return null
            return quoted.first()
        }

        private fun stemOf(phrase: String): String? = HANGUL_STEM.find(phrase)?.value

        private val FREQUENT = Regex("(?<![가-힣])(매번|늘|항상)(?![가-힣])|말끝마다|입에 달고|틈만 나면")
        private val TOP_CLAIM = Regex("최다 입버릇|제일 많이 (친|쓴|한)|가장 많이 (친|쓴|한)|입버릇 1위")
        private val HANGUL_STEM = Regex("[가-힣]{2}")
        private const val FREQUENT_MIN = 10
        private const val FREQUENT_WINDOW = 10

        /** 서버 문구 후보 고르기에 쓰는 판정. 덱 숫자 [facts]와 거꾸로인 방향 말이 없는 후보만 받는다. */
        fun acceptor(facts: DeckFacts): (String) -> Boolean = { text -> contradictionOf(text, facts) == null }

        /** 대화 기간 가운데 이 비율 이상 나와야 '거의 날마다'다. */
        private const val DAILY_RATIO = 0.8
        private const val NEGATION_WINDOW = 8
        private const val ROOM_WINDOW = 5
        private val NEGATION = Regex("아님|아니|않|안 ")
        private val ROOM_SUBJECT = Regex("(방|단톡|갠톡|단톡방)[이은도가]? ?$")
        private const val BIG_MULTIPLE = 2.0
        private const val MAJORITY_PERCENT = 50
    }
}
