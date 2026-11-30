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

    /** [fields](verdict_line, evidence 같은 묶음 이름) 가운데 떨어진 필드의 사유. `evidence[2] line: 숫자 표현(세 번)`처럼 필드 이름을 앞에 붙인다. */
    fun reasonsFor(fields: List<String>): List<String> = values
        .filter { check -> !check.passed && fields.any { field -> isIn(check, field) } }
        .flatMap { check -> check.reasons.map { reason -> "${check.field} $reason" } }

    /**
     * 로그에 남길 떨어진 필드의 사유. 사유는 검증 문구와 작가 문장 조각이지만, 괄호·따옴표 안에 본인 말이나 차단 낱말([RoastBrief.echoesChat])이
     * 든 조각은 [MASK]로 가리고, 사유 하나는 [MAX_LOGGED_REASON]자에서 자른다. 대화 원문이 로그에 남지 않게 한다.
     */
    fun loggedReasons(brief: RoastBrief): List<String> = reasonsFor(failedFields()).map { reason -> maskedReason(reason, brief) }

    private fun isIn(check: RoastCheck, field: String): Boolean =
        check.field == field || check.field.startsWith("$field[") || check.field.startsWith("$field$PART_SEPARATOR")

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
        private val EMBEDDED = Regex("\\(([^()]*)\\)|'([^']*)'|\"([^\"]*)\"|‘([^’]*)’|“([^”]*)”")

        /** 값이 늘 대화 원문이나 사람 이름에서 온 사유(다른 말풍선 엮기는 대화 속 구체 낱말 짝이다). 이 사유의 조각은 본인 말과 견주지 않고 늘 가린다. */
        private val ALWAYS_MASKED = listOf("이름 의심", "가린 낱말", "말풍선 베낌", "목록 밖 인용", "라벨이 말풍선을 그대로 옮겼다", "거의 그대로", EvidenceDraft.JOINED)

        /** 괄호 안에서 값 뒤에 붙는 고침 힌트와 가르는 자리('(값, 산타 말로 새로 쓴다)'). 값만 견주고 가린다. */
        private const val HINT_SEPARATOR = ", "
        private val WRAPPING = Regex("^['\"‘’“”]+|['\"‘’“”]+$")

        /**
         * [reason]의 괄호·따옴표 조각 가운데 본인 말을 옮긴 것(띄어쓰기를 빼고 견준다)을 가리고 [MAX_LOGGED_REASON]자에서 자른다.
         * 값이 늘 원문이나 이름에서 오는 사유([ALWAYS_MASKED])는 조각 전체를 늘 가린다(값 안의 쉼표에서 가르지 않는다).
         * 그 밖의 사유는 조각 전체가 본인 말이면 전체를 가리고, 아니면 마지막 쉼표([HINT_SEPARATOR]) 뒤 고침 힌트를 뗀 앞 값이 본인 말일 때 그 값만 가린다.
         */
        private fun maskedReason(reason: String, brief: RoastBrief): String {
            val always = ALWAYS_MASKED.any(reason::contains)
            val masked = EMBEDDED.replace(reason) { match ->
                val raw = match.groupValues.drop(1).firstOrNull(String::isNotEmpty).orEmpty()
                maskedPartOf(raw, always, brief)?.let { part -> match.value.replace(part, MASK) } ?: match.value
            }
            return if (masked.length <= MAX_LOGGED_REASON) masked else masked.take(MAX_LOGGED_REASON) + ELLIPSIS
        }

        /** 조각 [raw]에서 가릴 부분. 늘 가리는 사유거나 조각 전체가 본인 말이면 전체, 힌트를 뗀 앞 값만 본인 말이면 그 값이고, 가릴 것이 없으면 null이다. */
        private fun maskedPartOf(raw: String, always: Boolean, brief: RoastBrief): String? {
            val whole = WRAPPING.replace(raw, "")
            if (whole.isBlank()) return null
            if (always || brief.echoesChat(whole)) return raw
            val head = raw.substringBeforeLast(HINT_SEPARATOR, "")
            return head.takeIf { value -> WRAPPING.replace(value, "").isNotBlank() && brief.echoesChat(WRAPPING.replace(value, "")) }
        }

        /** JSON으로 읽을 수 없는 응답의 검증 결과. */
        fun unreadable(): RoastChecks = RoastChecks(listOf(RoastCheck(JSON_FIELD, listOf(UNREADABLE))))

        /**
         * 응답 [output]의 모든 필드를 입력 [brief] 기준으로 검사한다. 근거 카드는 kind별 개수가 서버 슬롯 수와 같아야 하고,
         * 덱 전체 허용 유행어는 [RoastSlang.maxPerDeck]개까지다(필드 deck). 결론은 판정 한 줄·근거 카드와 함께 본다(펀치 되풀이, 다섯 장 덱의 대표 말 되풀이),
         * 근거 카드 라벨은 판정 한 줄을 옮기면 떨어진다. 결론은 칭호·대표·마지막 한 줄로 나눠([ConclusionDraft.checks]), 산타의 한마디(필드 santa_memo)는 따로 검사한다.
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
            val verdictProblems = verdictProblemsOf(output.verdictLine, brief, rules)
            val shippedVerdict = keptVerdict ?: output.verdictLine.takeIf { verdictProblems.none(RoastSeverity::isHard) }
            val frameTexts = listOfNotNull(shippedVerdict) + keptConclusion.texts()
            val cards = output.evidence.checks(brief, rules, output.verdictLine, keptConclusion.hero?.heroLineId, frameTexts)
            val context = ConclusionContext(output.verdictLine, output.evidence, output.evidence.passing(cards), kept, keptConclusion)
            return RoastChecks(
                listOf(
                    RoastCheck(VERDICT_LINE_FIELD, verdictProblems),
                    output.evidence.countCheck(brief),
                    output.conclusion.memoCheck(brief, rules, context),
                    deckCheck(output, rules),
                ) + output.conclusion.checks(brief, rules, context) + cards,
            )
        }

        /** 판정 한 줄 [text]의 검증 사유(공통 문장 검사, 예시 베끼기, 틀 끝말). 후보 고르기([RoastCandidates])도 이 사유로 잰다. */
        fun verdictProblemsOf(text: String, brief: RoastBrief, rules: RoastRules): List<String> =
            TextProblems.of(text, RoastTextKind.VERDICT_LINE, brief, rules).toList() +
                TextProblems.copiedExample(text, brief).toList() + TextProblems.templateTail(text, brief, rules).toList()

        private fun deckCheck(output: RoastOutput, rules: RoastRules): RoastCheck {
            val count = output.slangCount(rules)
            val limit = rules.slang.maxPerDeck
            return RoastCheck(DECK_FIELD, listOfNotNull("유행어는 덱 전체에 ${limit}개까지(${count}개)".takeIf { count > limit }))
        }
    }
}
