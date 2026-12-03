package com.santacut.domain.roast.model

/**
 * 작가 응답 하나의 필드별 검증 결과. 필드 이름은 [RoastCheck.field]를 따른다.
 */
class RoastChecks(private val values: List<RoastCheck>) {
    fun toList(): List<RoastCheck> = values.toList()

    /**
     * [field]의 검증이 있고 통과했는지. 나눈 필드의 묶음 이름(conclusion)이면 그 아래 필드(conclusion.title 등)가 모두 통과했는지 본다.
     */
    fun passed(field: String): Boolean {
        val exact = values.filter { check -> check.field == field }
        if (exact.isNotEmpty()) return exact.any(RoastCheck::passed)
        val parts = values.filter { check -> check.field.startsWith("$field$PART_SEPARATOR") }
        return parts.isNotEmpty() && parts.all(RoastCheck::passed)
    }

    /** 떨어진 필드 이름. 로그에 이 이름과 수를 남긴다. */
    fun failedFields(): List<String> = values.filterNot(RoastCheck::passed).map(RoastCheck::field)

    /**
     * 맡긴 묶음 [requested](고쳐 쓰기 요청의 빈 필드) 안에서 떨어진 필드 이름. null이면(첫 호출) 모두다. JSON 꼴과 덱 전체(유행어 상한) 사유는 늘 남긴다. 고쳐 쓰기 응답은 맡지 않은 필드를 비워 내므로
     * 그 필드는 떨어진 것으로 로그에 남기지 않는다(10차 실측 로그가 빈 판정 한 줄·칭호를 떨어진 필드로 셌다).
     */
    fun failedFieldsIn(requested: List<String>?): List<String> = failedFields().filter { field ->
        requested == null || field in ALWAYS_LOGGED || requested.any { wanted -> isIn(field, wanted) }
    }

    /** [fields](verdict_line, evidence 같은 묶음 이름) 가운데 떨어진 필드의 사유. `evidence[2] line: 숫자 표현(세 번)`처럼 필드 이름을 앞에 붙인다. */
    fun reasonsFor(fields: List<String>): List<String> = values
        .filter { check -> !check.passed && fields.any { field -> isIn(check, field) } }
        .flatMap { check -> check.reasons.map { reason -> "${check.field} $reason" } }

    /**
     * 로그에 남길 떨어진 필드의 사유. 사유는 검증 문구와 작가 문장 조각이지만, 괄호·따옴표 안에 본인 말이나 차단 낱말([RoastBrief.echoesChat])이
     * 든 조각은 [MASK]로 가리고, 사유 하나는 [MAX_LOGGED_REASON]자에서 자른다. 대화 원문이 로그에 남지 않게 한다.
     */
    fun loggedReasons(brief: RoastBrief, requested: List<String>? = null, rules: RoastRules? = null): List<String> =
        reasonsFor(failedFieldsIn(requested)).map { reason -> maskedReason(reason, brief, rules) }

    private fun isIn(check: RoastCheck, field: String): Boolean = isIn(check.field, field)

    private fun isIn(name: String, field: String): Boolean =
        name == field || name.startsWith("$field[") || name.startsWith("$field$PART_SEPARATOR")

    companion object {
        const val JSON_FIELD = "json"
        const val DECK_FIELD = "deck"
        const val VERDICT_LINE_FIELD = "verdict_line"
        private const val UNREADABLE = "JSON으로 읽을 수 없다"

        /** 묶음 이름과 나눈 필드 이름 사이 표시(conclusion.title). */
        private const val PART_SEPARATOR = "."

        /** 로그에 남기는 사유 하나의 글자 수 상한. */
        const val MAX_LOGGED_REASON = 160
        private const val MASK = "○○"
        private const val ELLIPSIS = "…"

        /** 사유 안에서 값을 감싸는 괄호·따옴표 조각(작은·큰따옴표, 둥근 따옴표). 이 안의 글이 본인 말이면 가린다. */
        private val EMBEDDED = Regex("\\(((?:[^()]|\\([^()]*\\))*)\\)|'([^']*)'|\"([^\"]*)\"|‘([^’]*)’|“([^”]*)”")

        /** 값이 늘 대화 원문이나 사람 이름에서 온 사유(다른 말풍선 엮기는 대화 속 구체 낱말 짝이다). 이 사유의 조각은 본인 말과 견주지 않고 늘 가린다. */
        private val ALWAYS_MASKED = listOf("이름 의심", "가린 낱말", "말풍선 베낌", "목록 밖 인용", "라벨이 말풍선을 그대로 옮겼다", "거의 그대로", EvidenceDraft.JOINED, EvidenceDraft.INVENTED, EvidenceDraft.INVENTED_SCENE, ConclusionDraft.SHARED_WITH_VERDICT, ConclusionDraft.CROSS_DAY, DeckWordProblems.GLUED_TITLE)

        /** 괄호 안에서 값 뒤에 붙는 고침 힌트와 가르는 자리('(값, 산타 말로 새로 쓴다)'). 값만 견주고 가린다. */
        private const val HINT_SEPARATOR = ", "
        private const val OPEN_PAREN = '('
        private const val CLOSE_PAREN = ')'

        /** 고쳐 쓰기 호출에서도 늘 로그에 남기는 필드(JSON 꼴, 덱 전체 유행어 상한). */
        private val ALWAYS_LOGGED = setOf(JSON_FIELD, DECK_FIELD)
        private val WRAPPING = Regex("^['\"‘’“”]+|['\"‘’“”]+$")

        /**
         * [reason]의 괄호·따옴표 조각 가운데 본인 말을 옮긴 것(띄어쓰기를 빼고 견준다)을 가리고 [MAX_LOGGED_REASON]자에서 자른다.
         * 값이 늘 원문이나 이름에서 오는 사유([ALWAYS_MASKED])는 조각 전체를 늘 가린다(값 안의 쉼표에서 가르지 않는다).
         * 그 밖의 사유는 조각 전체가 본인 말이면 전체를 가리고, 아니면 마지막 쉼표([HINT_SEPARATOR]) 뒤 고침 힌트를 뗀 앞 값이 본인 말일 때 그 값만 가린다.
         */
        private fun maskedReason(reason: String, brief: RoastBrief, rules: RoastRules?): String {
            val always = ALWAYS_MASKED.any(reason::contains)
            if (always) return clipped(wholeValueMasked(reason))
            val masked = EMBEDDED.replace(reason) { match ->
                val raw = match.groupValues.drop(1).firstOrNull(String::isNotEmpty).orEmpty()
                maskedPartOf(raw, always, brief, rules)?.let { part -> match.value.replace(part, MASK) } ?: match.value
            }
            return clipped(masked)
        }

        private fun clipped(text: String): String = if (text.length <= MAX_LOGGED_REASON) text else text.take(MAX_LOGGED_REASON) + ELLIPSIS

        /**
         * 늘 가리는 사유([ALWAYS_MASKED])의 값 전체를 가린 사유. 첫 여는 괄호부터 마지막 닫는 괄호까지를 '(○○)'로 바꾼다. 값 안에 가린 표기('(숫자)', '(이름)')가 겹쳐 있어도
         * 원문 조각이 새지 않게 한다(12차 리뷰: '말풍선 베낌((숫자)분 만에 답 안)'). 괄호가 없으면 따옴표 조각을 가린다.
         */
        private fun wholeValueMasked(reason: String): String {
            val open = reason.indexOf(OPEN_PAREN)
            val close = reason.lastIndexOf(CLOSE_PAREN)
            if (open < 0 || close <= open) return EMBEDDED.replace(reason) { match -> match.value.first() + MASK + match.value.last() }
            return reason.substring(0, open) + OPEN_PAREN + MASK + CLOSE_PAREN + reason.substring(close + 1)
        }

        /**
         * 조각 [raw]에서 가릴 부분. 늘 가리는 사유거나 조각 전체가 대화 말(본인 말, 앞뒤 창의 상대 말)이면 전체, 힌트를 뗀 앞 값만 대화 말이면 그 값이고, 가릴 것이 없으면 null이다.
         * 규칙 [rules]를 주면(운영 로그) 대화 말과 겹치지 않아도 규칙 목록에 없는 한글 값은 모두 가린다([RoastRules.isLogSafe]). 대화 낱말이 작가 문장을 거쳐 로그에 새지 않게 한다.
         */
        private fun maskedPartOf(raw: String, always: Boolean, brief: RoastBrief, rules: RoastRules?): String? {
            val whole = WRAPPING.replace(raw, "")
            if (whole.isBlank()) return null
            if (always || brief.echoesChat(whole)) return raw
            val head = raw.substringBeforeLast(HINT_SEPARATOR, "")
            val value = WRAPPING.replace(head.ifEmpty { raw }, "")
            val unsafe = value.isNotBlank() && (brief.echoesChat(value) || (rules != null && !rules.isLogSafe(value)))
            return head.ifEmpty { raw }.takeIf { unsafe }
        }

        /** JSON으로 읽을 수 없는 응답의 검증 결과. */
        fun unreadable(): RoastChecks = RoastChecks(listOf(RoastCheck(JSON_FIELD, listOf(UNREADABLE))))

        /**
         * 응답 [output]의 모든 필드를 입력 [brief] 기준으로 검사한다. 근거 카드는 kind별 개수가 서버 슬롯 수와 같아야 하고,
         * 덱 전체 허용 유행어는 [RoastSlang.maxPerDeck]개까지다(필드 deck). 결론은 판정 한 줄·근거 카드와 함께 본다(펀치 되풀이, 다섯 장 덱의 대표 말 되풀이),
         * 근거 카드 라벨은 판정 한 줄을 옮기면 떨어진다. 결론은 칭호·대표·마지막 한 줄로 나눠([ConclusionDraft.checks]), 산타의 한마디(필드 santa_memo)는 따로 검사한다.
         * 캐릭터 한 줄(필드 persona_line, 19판)은 응답에 있을 때만 따로 검사한다. 18판까지의 응답에는 없어 검사도 없고 받지도 않는다.
         * 대표 사실 칩과 덱 근거 겹침은 앞 응답에서 받아 둔 근거 카드 [kept]도 본다. 결론 조각끼리 걸린 검사는 받아 둔 결론 조각 [keptConclusion]과
         * 이 응답에서 통과한 조각·카드처럼 실제로 실릴 것만 본다([ConclusionContext]). 근거 카드의 밈 틀 되풀이는 실릴 판정 한 줄(받아 둔 [keptVerdict],
         * 없으면 이 응답에서 통과한 판정 한 줄)과 받아 둔 결론 조각에만 견준다.
         */
        fun of(
            output: RoastOutput,
            brief: RoastBrief,
            rules: RoastRules,
            kept: EvidenceDrafts = EvidenceDrafts.EMPTY,
            keptConclusion: ConclusionParts = ConclusionParts(),
            keptVerdict: String? = null,
        ): RoastChecks {
            val verdictProblems = verdictProblemsOf(output.verdictLine, brief, rules, sceneLinesOf(output, kept, keptConclusion))
            val shippedVerdict = keptVerdict ?: output.verdictLine.takeIf { verdictProblems.none(RoastSeverity::isHard) }
            val frameTexts = listOfNotNull(shippedVerdict) + keptConclusion.texts()
            val cards = output.evidence.checks(brief, rules, output.verdictLine, keptConclusion.hero?.heroLineId, frameTexts)
            val context = ConclusionContext(output.verdictLine, output.evidence, output.evidence.passing(cards), kept, keptConclusion, keptVerdict)
            return RoastChecks(
                listOf(
                    RoastCheck(VERDICT_LINE_FIELD, verdictProblems),
                    output.evidence.countCheck(brief),
                    output.conclusion.memoCheck(brief, rules, context),
                    deckCheck(output, rules),
                ) + listOfNotNull(output.conclusion.takeIf { draft -> draft.personaLine.isNotBlank() }?.personaCheck(brief, rules, context)) +
                    output.conclusion.checks(brief, rules, context) + cards,
            )
        }

        /**
         * 판정 한 줄이 짚어도 되는 장면의 줄 번호(20판): 응답 [output]과 받아 둔 근거 카드 [kept]의 말풍선, 응답과 받아 둔 결론 [keptConclusion]의 대표 말풍선.
         * 그 창의 다른 사람 반응 낱말은 지어낸 낱말로 치지 않는다. 후보 고르기([RoastCandidates])도 같은 장면으로 잰다.
         */
        fun sceneLinesOf(output: RoastOutput, kept: EvidenceDrafts, keptConclusion: ConclusionParts): List<Int> =
            ConclusionContext(evidence = output.evidence, kept = kept, keptConclusion = keptConclusion).sceneLines(output.conclusion.heroLineId)

        /** 판정 한 줄 [text]의 검증 사유(공통 문장 검사, 예시 베끼기, 틀 끝말, 닳은 밈 티~원·딸깍·통과야~·아뇨아뇨아뇨와 구간 문구 되읽기는 떨어지고, 기록 카드 숫자 되풀이는 19판부터 무거운 벌점이다). 후보 고르기([RoastCandidates])도 이 사유로 잰다. */
        fun verdictProblemsOf(text: String, brief: RoastBrief, rules: RoastRules, sceneLines: List<Int> = emptyList()): List<String> =
            TextProblems.of(text, RoastTextKind.VERDICT_LINE, brief, rules, numberSources = brief.statTexts()).toList() +
                TextProblems.copiedExample(text, brief).toList() + TextProblems.copiedExampleRun(text, brief, rules).toList() +
                TextProblems.templateTail(text, brief, rules).toList() +
                listOfNotNull(
                    rules.verdictBannedIn(text)?.let { mark -> "판정 한 줄에 닳은 밈($mark, 이 사람 버릇 낱말로 찌른다)" },
                    bandLabelProblem(text, brief),
                    brief.inventedSceneNounIn(text, rules, sceneLines)?.let { noun -> "${EvidenceDraft.INVENTED}($noun, 판정 한 줄도 이 사람 말풍선·칩에 나온 일로 찌른다)" },
                    brief.silenceClaimIn(text, rules)?.let { word -> "${EvidenceDraft.SILENCE}($word)" },
                    brief.restatedStatNumberIn(text)?.let { number -> "판정 한 줄: ${ConclusionDraft.RESTATED_STAT}($number, 올해 한 줄 평은 숫자 없이 쓴다)" },
                )

        /**
         * 작가가 쓴 판정 한 줄·마지막 한 줄이 구간 이름·구간 문구('썰매 탑승 완료')를 그대로 옮긴 사유(떨어진다, 작가 프롬프트 17판, [RoastBrief.bandLabelIn]).
         * 판정 칸과 컷 표에 이미 크게 찍히는 말이다. 서버 대체 문장은 구간 고정 문장이라 보지 않는다. 없으면 null이다.
         */
        fun bandLabelProblem(text: String, brief: RoastBrief): String? =
            brief.bandLabelIn(text)?.let { found -> "판정 칸 구간 문구를 그대로 옮겼다($found, 판정 칸에 이미 찍힌다. 이 사람 버릇으로 새로 쓴다)" }

        private fun deckCheck(output: RoastOutput, rules: RoastRules): RoastCheck {
            val count = output.slangCount(rules)
            val limit = rules.slang.maxPerDeck
            return RoastCheck(DECK_FIELD, listOfNotNull("유행어는 덱 전체에 ${limit}개까지(${count}개)".takeIf { count > limit }))
        }
    }
}
