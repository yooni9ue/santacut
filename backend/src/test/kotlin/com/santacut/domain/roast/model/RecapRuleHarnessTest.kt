package com.santacut.domain.roast.model

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRoasts
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 리캡 10차(작가 프롬프트 14판)는 8차 실측 덱 여섯 개에서 작가가 실제로 쓴 문장([REAL_R8])을 진짜 표본으로 더해, 14판 규칙(칭찬 평가 펀치, 칭찬만 한 덱,
 * 산타 말투가 아닌 판정·마지막 한 줄, 순위 자랑, 지어낸 합성어, 외모 단정어)이 그 문장을 어떻게 가르는지 표로 찍는다. 문장 검사만 본다(실측 대화와 합성 표본의 말풍선이 달라 근거 겹침은 보지 않는다).
 * 리캡 9차(작가 프롬프트 13판) 검증 규칙 실측 도구. 13판은 틀 끝말 대신 이 사람 대화의 구체 낱말로 찌르고, 근거 한 줄을 30~45자 두 문장으로 채운다.
 * 아래 12판 설명은 그때의 표본(CASUAL, FORMAL)에 대한 것이고, 그 표본은 이제 13판 규칙이 더 많이 떨어뜨리는지 견주는 데 쓴다.
 * 리캡 8차(작가 프롬프트 12판) 검증 규칙 실측 도구. 판정 한 줄은 12판 판정 틀('(버릇)이 문제냐고? 아뇨아뇨아뇨.')을 따른다. v11 실측 덱 여섯 개(합성 대화 organizer·pusher·quietish·roaster·sweet·nightowl)의 칩과 말풍선으로
 * 입력을 만들고, 모델이 낼 법한 응답(v11 실측처럼 분석조로 쓴 응답과 12판이 노리는 반말 밈 말투 응답)을 실제 검증에 돌려
 * 어느 규칙이 몇 번 떨어뜨리는지 표로 찍는다. 필드 단위(판정 한 줄, 근거 카드, 칭호, 대표, 마지막 한 줄, 산타의 한마디)로 대체 문장 비율을 센다.
 * 말풍선은 합성 대화의 본인 말을 옮긴 것이고 실제 대화는 쓰지 않는다.
 */
class RecapRuleHarnessTest {
    private val rules = TestRoasts.catalog.rules

    @Test
    fun `13판 꼴로 쓴 그럴듯한 응답은 필드 대부분이 통과해 대체 문장이 15퍼센트 아래다`() {
        val report = reportOf(V13)
        println(report.table("13판 목표(구체 낱말, 꽉 찬 두 문장)"))

        assertTrue(report.fallbackRate() < MAX_FALLBACK_RATE, report.table("13판 목표(구체 낱말, 꽉 찬 두 문장)"))
    }

    @Test
    fun `12판 실측 꼴(틀 끝말 되풀이, 짧은 한 줄, 쉼표 박자)은 13판 규칙에 더 많이 떨어진다`() {
        val v12 = reportOf(CASUAL)
        val formal = reportOf(FORMAL)
        val v13 = reportOf(V13)
        println(v12.table("12판 반말 밈 말투(13판 규칙으로 잼)"))
        println(formal.table("분석조(v11 실측 말투, 13판 규칙으로 잼)"))

        assertTrue(v12.fallbackRate() > v13.fallbackRate(), v12.table("12판 반말 밈 말투"))
        assertTrue(formal.fallbackRate() > v13.fallbackRate(), formal.table("분석조"))
    }

    @Test
    fun `낱장으로 쓴 그럴듯한 13판 두 문장 근거 한 줄도 대부분 통과한다`() {
        val report = Report(
            LOOSE_LINES.map { sample ->
                val persona = PERSONAS.getValue(sample.persona)
                val draft = EvidenceDraft(sample.kind, sample.lineId, sample.chipKey, sample.label, sample.line)
                Unit("${sample.persona} ${sample.line}", draft.problems(persona.brief, rules))
            },
        )
        println(report.table("낱장 근거 한 줄"))

        assertTrue(report.fallbackRate() < MAX_FALLBACK_RATE, report.table("낱장 근거 한 줄"))
    }

    @Test
    fun `완화한 뒤에도 숫자·칩에 없는 시간대·목록 밖 인용·13판 금지 꼴을 쓴 근거 한 줄은 그 사유로 떨어진다`() {
        INTENT_LINES.forEach { sample ->
            val persona = PERSONAS.getValue(sample.persona)
            val reasons = EvidenceDraft(sample.kind, sample.lineId, sample.chipKey, sample.label, sample.line).problems(persona.brief, rules)
            assertTrue(reasons.any { reason -> sample.expected in reason }, "${sample.line} → $reasons")
        }
    }

    @Test
    fun `13판 꼴로 쓴 그럴듯한 결론 조각도 대부분 통과한다`() {
        val samples = LOOSE_CONCLUSIONS.map { loose ->
            val base = V13.first { sample -> sample.persona == loose.persona }
            base.copy(title = loose.title, heroLineId = loose.heroLineId, heroChipKey = loose.heroChipKey, finalLine = loose.finalLine, memo = loose.memo)
        }
        val report = Report(samples.flatMap(::unitsOf).filterNot { unit -> unit.name.contains("evidence[") || unit.name.endsWith("verdict_line") })
        println(report.table("결론 조각"))

        assertTrue(report.fallbackRate() < MAX_FALLBACK_RATE, report.table("결론 조각"))
    }

    @Test
    fun `틀 끝말만 붙인 판정 한 줄·마지막 한 줄과 덱 되풀이 꼴은 13판 규칙에 떨어진다`() {
        INTENT_DECKS.forEach { (sample, expected) ->
            val reasons = unitsOf(sample).flatMap(Unit::reasons)
            assertTrue(reasons.any { reason -> expected in reason }, "$expected → $reasons")
        }
    }

    @Test
    fun `8차 실측 작가 문장을 14판 규칙으로 가르면 판정관이 짚은 문장만 새 규칙에 걸린다`() {
        val units = REAL_R8.map { real ->
            Unit("${real.persona} ${real.kind.name.lowercase()} ${real.text}", realProblems(real))
        }
        val decks = REAL_R8.groupBy(Real::persona).mapValues { (_, fields) -> allPraise(fields) }
        val server = R8_SERVER.associateWith { text -> listOfNotNull(rules.templateTailIn(text), rules.rankClaimIn(text)) }
        println(Report(units).table("8차 실측 작가 문장(14판 규칙, 문장 검사)"))
        println("새 규칙에 걸린 문장 ${units.count { unit -> unit.reasons.any { reason -> ROUND9_RULES.any(reason::contains) } }}개 / ${units.size}개")
        println("칭찬만 한 덱(칭찬 카드 펀치가 모두 칭찬 낱말): ${decks.filterValues { praised -> praised }.keys} / ${decks.size}개 덱")
        println("8차 대체 문장(틀 끝말·순위 자랑): $server")

        REAL_R8.filter { real -> real.flagged != null }.forEach { real ->
            val reasons = units.first { unit -> unit.name.endsWith(real.text) }.reasons
            assertTrue(reasons.any { reason -> checkNotNull(real.flagged) in reason }, "${real.text} → $reasons")
        }
        R8_GOOD.forEach { text -> assertTrue(units.first { unit -> unit.name.endsWith(text) }.reasons.none { reason -> ROUND9_RULES.any(reason::contains) }, text) }
        assertEquals(setOf(SWEET), decks.filterValues { praised -> praised }.keys)
        assertTrue(server.values.all(List<String>::isNotEmpty))
    }

    @Test
    fun `9차 실측에서 떨어진 필드를 15판 후보로 다시 돌리면 떨어지는 필드가 줄고 지어낸 수·말풍선 베끼기는 그대로 떨어진다`() {
        val units = R9_REPLAY.map { replay -> replay to replay.candidates.map { text -> replayProblems(replay, text) } }
        val single = units.count { (_, reasons) -> reasons.first().isNotEmpty() }
        val firstHard = units.count { (_, reasons) -> reasons.first().any(RoastSeverity::isHard) }
        val candidates = units.count { (_, reasons) -> reasons.all { candidate -> candidate.any(RoastSeverity::isHard) } }
        println("\n## 9차 실측 떨어진 필드 다시 돌리기: 필드 ${units.size}개")
        println("| 정책 | 떨어진 필드 | 비율 |\n|---|---|---|")
        println("| 14판(후보 하나, 모든 사유가 떨어뜨림) | $single | ${rate(single, units.size)} |")
        println("| 나눔만(후보 하나, 사실·안전 사유만 떨어뜨림) | $firstHard | ${rate(firstHard, units.size)} |")
        println("| 15판(후보 셋, 사실·안전 사유만 떨어뜨림) | $candidates | ${rate(candidates, units.size)} |")
        units.filter { (_, reasons) -> reasons.all { candidate -> candidate.any(RoastSeverity::isHard) } }
            .forEach { (replay, reasons) -> println("  - ${replay.persona} ${replay.field}: ${reasons.map(RoastSeverity::hardOf)}") }

        assertTrue(candidates < firstHard && firstHard < single, "$single → $firstHard → $candidates")
        R9_HARD.forEach { replay ->
            val reasons = replayProblems(replay, replay.candidates.first())
            assertTrue(reasons.any { reason -> RoastSeverity.isHard(reason) && checkNotNull(replay.expected) in reason }, "${replay.candidates.first()} → $reasons")
        }
    }

    @Test
    fun `8차 실측 작가 문장은 사실·안전 사유로만 가르면 떨어지는 비율이 줄고 판정관 좋은 예는 그대로 통과한다`() {
        val reasons = REAL_R8.map { real -> real to realProblems(real) }
        val any = reasons.count { (_, found) -> found.isNotEmpty() }
        val hard = reasons.count { (_, found) -> found.any(RoastSeverity::isHard) }
        println("\n## 8차 실측 작가 문장 ${reasons.size}개: 모든 사유 ${any}개(${rate(any, reasons.size)}) → 사실·안전 사유 ${hard}개(${rate(hard, reasons.size)})")
        reasons.filter { (_, found) -> found.any(RoastSeverity::isHard) }.forEach { (real, found) -> println("  - ${real.persona} ${real.text}: ${RoastSeverity.hardOf(found)}") }

        assertTrue(hard < any, "$any → $hard")
        R8_GOOD.forEach { text -> assertTrue(reasons.first { (real, _) -> real.text == text }.second.none(RoastSeverity::isHard), text) }
    }

    /** 다시 돌린 필드 후보 [text]의 검증 사유. 근거 카드는 카드 검사, 결론은 문장 검사와 예시 베끼기, 판정 한 줄은 판정 한 줄 검사([RoastChecks.verdictProblemsOf])다. */
    private fun replayProblems(replay: Replay, text: String): List<String> {
        val brief = PERSONAS.getValue(replay.persona).brief
        return when (replay.kind) {
            LINE -> EvidenceDraft(replay.cardKind, replay.lineId, replay.chipKey, replay.label, text).problems(brief, rules)
            LABEL -> EvidenceDraft(replay.cardKind, replay.lineId, replay.chipKey, text, replay.line).problems(brief, rules).filter { reason -> reason.startsWith("label") }
            VERDICT -> RoastChecks.verdictProblemsOf(text, brief, rules)
            else -> TextProblems.of(text, replay.kind, brief, rules).toList() + TextProblems.copiedExample(text, brief).toList()
        }
    }

    private fun rate(count: Int, total: Int): String = "%.1f%%".format(count * PERCENT / total)

    /** 실측 문장의 문장 검사 사유. 칭찬 카드 한 줄은 근거 카드 검사처럼 둘째 박자의 칭찬 평가 끝말도 본다. */
    private fun realProblems(real: Real): List<String> =
        TextProblems.of(real.text, real.kind, PERSONAS.getValue(real.persona).brief, rules).toList() + listOfNotNull(
            TextProblems.EVALUATIVE_PUNCH.takeIf { real.praise && TextProblems.beatsOf(real.text, rules).lastOrNull()?.let(rules::evaluativeCloserIn) != null },
        )

    /** 덱의 이유·살아남은 말 펀치가 모두 칭찬 평가 낱말을 쓰는지([EvidenceDrafts.allPraise], 근거 카드 검사와 같은 함수). */
    private fun allPraise(fields: List<Real>): Boolean = EvidenceDrafts.allPraise(fields.filter(Real::praise).map(Real::text), rules)

    private fun reportOf(samples: List<Sample>): Report = Report(samples.flatMap(::unitsOf))

    /** 응답 하나를 실제 검증에 돌려 필드 단위 결과로 나눈다. 결론 묶음 사유는 머리말(title:, final_line:)로, 나머지는 대표로 나눈다. */
    private fun unitsOf(sample: Sample): List<Unit> {
        val persona = PERSONAS.getValue(sample.persona)
        val checks = RoastChecks.of(sample.output().resolved(persona.brief), persona.brief, rules).toList()
        val evidence = checks.filter { check -> check.field.startsWith(EvidenceDrafts.FIELD + "[") }
            .map { check -> Unit("${sample.persona} ${check.field}", check.reasons) }
        val conclusion = checks.filter { check -> check.field in CONCLUSION_FIELDS }.flatMap(RoastCheck::reasons)
        val parts = conclusion.groupBy { reason -> CONCLUSION_PARTS.firstOrNull { part -> reason.startsWith("$part:") } ?: HERO }
        return evidence + listOf(
            Unit("${sample.persona} verdict_line", checks.reasonsOf(RoastChecks.VERDICT_LINE_FIELD)),
            Unit("${sample.persona} santa_memo", checks.reasonsOf(ConclusionDraft.MEMO_FIELD)),
        ) + (CONCLUSION_PARTS + HERO).map { part -> Unit("${sample.persona} $part", parts[part].orEmpty()) }
    }

    private fun List<RoastCheck>.reasonsOf(field: String): List<String> = filter { check -> check.field == field }.flatMap(RoastCheck::reasons)

    /** 8차 실측 작가 문장 하나. [praise]면 이유·살아남은 말 한 줄이고, [flagged]가 있으면 14판 규칙이 그 사유로 떨어뜨려야 하는 판정관 지적 문장이다. */
    private data class Real(val persona: String, val kind: RoastTextKind, val text: String, val praise: Boolean = false, val flagged: String? = null)

    /**
     * 9차 실측(작가 프롬프트 14판)에서 떨어진 필드 하나를 15판처럼 후보 셋으로 다시 쓴 것. 첫 후보는 실측 로그(r9-writer.log)의 사유를 그대로 일으키게 지은 문장이고,
     * 둘째·셋째는 15판이 바라는 다른 각도의 후보다. 실측 원문은 남기지 않아 합성 대화 말풍선으로 지었다. [expected]가 있으면 첫 후보가 그 사유로 늘 떨어져야 한다.
     */
    private data class Replay(
        val persona: String,
        val field: String,
        val kind: RoastTextKind,
        val candidates: List<String>,
        val cardKind: String = REASON,
        val lineId: Int? = null,
        val chipKey: String = "",
        val label: String = "",
        val line: String = "",
        val expected: String? = null,
    )

    /** 필드 하나의 검증 결과. */
    private data class Unit(val name: String, val reasons: List<String>)

    /** 필드 단위 결과 묶음. 규칙별 적중 수와 대체 문장 비율을 낸다. */
    private class Report(private val units: List<Unit>) {
        /** 대체 문장 비율. 리캡 11차(15판)부터 벌점 사유는 떨어뜨리지 않으므로 떨어뜨리는 사유([RoastSeverity.HARD])가 있는 필드만 센다. */
        fun fallbackRate(): Double = units.count { unit -> unit.reasons.any(RoastSeverity::isHard) }.toDouble() / units.size

        fun table(title: String): String {
            val hits = units.flatMap { unit -> unit.reasons.map(::ruleOf).distinct() }.groupingBy { rule -> rule }.eachCount()
            val rows = hits.entries.sortedByDescending { entry -> entry.value }
                .joinToString("\n") { (rule, count) -> "| $rule | $count | ${percent(count)} |" }
            val failures = units.filter { unit -> unit.reasons.isNotEmpty() }
                .joinToString("\n") { unit -> "  - ${unit.name}: ${unit.reasons.joinToString(" / ")}" }
            val hard = units.count { unit -> unit.reasons.any(RoastSeverity::isHard) }
            return "\n## $title: 필드 ${units.size}개, 대체 ${hard}개(${percent(hard)}), 사유 있는 필드 ${units.count { it.reasons.isNotEmpty() }}개\n" +
                "| 규칙 | 적중 | 비율 |\n|---|---|---|\n$rows\n$failures"
        }

        private fun percent(count: Int): String = "%.1f%%".format(count * PERCENT / units.size)
    }

    /** 페르소나 하나의 작가 입력. */
    private data class Persona(val brief: RoastBrief)

    /** 근거 카드 하나의 응답. */
    private data class Card(val kind: String, val lineId: Int?, val chipKey: String, val label: String, val line: String)

    /** 응답 하나. */
    private data class Sample(
        val persona: String,
        val verdict: String,
        val cards: List<Card>,
        val title: String,
        val heroLineId: Int?,
        val heroChipKey: String?,
        val finalLine: String,
        val memo: String,
    ) {
        fun output(): RoastOutput = RoastOutput(
            verdict,
            EvidenceDrafts(cards.map { card -> EvidenceDraft(card.kind, card.lineId, card.chipKey, card.label, card.line) }),
            ConclusionDraft(title, heroLineId, heroChipKey, finalLine, memo),
        )
    }

    /** 결론 조각 하나의 응답. 근거 카드와 판정 한 줄은 같은 페르소나의 반말 밈 응답 것을 쓴다. */
    private data class LooseConclusion(
        val persona: String,
        val title: String,
        val heroLineId: Int?,
        val heroChipKey: String?,
        val finalLine: String,
        val memo: String,
    )

    /** 낱장 근거 한 줄. */
    private data class LooseLine(
        val persona: String,
        val kind: String,
        val lineId: Int?,
        val chipKey: String,
        val label: String,
        val line: String,
        val expected: String = "",
    )

    companion object {
        private const val MAX_FALLBACK_RATE = 0.15
        private const val PERCENT = 100.0
        private const val HERO = "hero"
        private val CONCLUSION_PARTS = listOf("title", "final_line")
        private val CONCLUSION_FIELDS = setOf(ConclusionDraft.FIELD) + ConclusionDraft.PART_FIELDS

        private const val ORGANIZER = "organizer"
        private const val PUSHER = "pusher"
        private const val QUIETISH = "quietish"
        private const val ROASTER = "roaster"
        private const val SWEET = "sweet"
        private const val NIGHTOWL = "nightowl"
        private const val KIND = "kind_words_density"
        private const val QUESTION = "question_ratio"
        private const val NIGHT = "night_ratio"
        private const val SHORT = "short_ratio"
        private const val LAUGH = "laugh_density"
        private const val REASON = "reason"
        private const val CUT = "cut"
        private val NOON: LocalDateTime = LocalDateTime.of(2026, 3, 4, 12, 0)

        /** 사유를 규칙 이름으로 묶는다. 표의 행이다. */
        private val RULES = listOf(
            "한 박자 묘사" to "two-beat(한 박자)",
            "첫 박자 끝이 밋밋" to "flat first beat",
            "두 번째 박자가 칩·말풍선을 되읽는다" to "echoed punch",
            "끝이 밋밋하다" to "flat ending",
            "앞 카드와 같은 낱말" to "line repeat(cards)",
            "같은 줄기" to "stem repeat",
            "칭호가 이 사람의 버릇" to "title grounding(overlap)",
            "칭호 끝말 금지" to "title banned ending",
            "곳·추상 명사" to "title place ending",
            "칭호가 서술형" to "title descriptive",
            "칭호 금지어" to "title banned word",
            "hero_quote_chip_key" to "hero_quote_chip_key",
            "대표 말풍선이 대표 칩과 맞지" to "heroFit",
            "다섯 장 덱이라" to "heroRepeat",
            "대표 사실 칩" to "signature chip",
            "조사가 받침" to "particles",
            "다른 구간의 표현" to "band mark(foreign)",
            "판정과 어긋남" to "verdict direction",
            "일반론" to "grounding",
            "금지 말투" to "tone",
            "글자 수" to "length",
            "숫자 표현" to "number",
            "밈 펀치가 아니다" to "final not punch",
            "추천 펀치 틀" to "punch template",
            "같은 펀치" to "punch clash",
            "칭찬 뒤집기" to "flip word",
            "칩 이름을 그대로" to "restated chip",
            "시간대" to "time claim",
            "지어낸 유행어" to "invented slang",
            "판정 틀" to "verdict template",
            "구간·판정만 되읽는다" to "habitless verdict",
            "판정 한 줄이 판정 틀보다" to "verdict overflow",
            "말풍선에 칩 입버릇" to "quote fit",
            "말풍선이 칩과 맞지" to "quote fit",
            "목록 밖 인용" to "quote list",
            "라벨" to "label rules",
            "유행어" to "slang cap",
            "인격 단정어" to "personality",
            "예시" to "copied example",
            "틀 끝말만" to "template tail",
            "쉼표로 이었다" to "comma join",
            "한 줄이 짧다" to "short line",
            "입버릇 +" to "lazy first beat",
            "단톡·방·다들" to "one-on-one group word",
            "잦음 낱말" to "frequency claim",
            "같은 이야기" to "same theme",
            "방·단톡·분위기·공기로 열었다" to "room punch repeat",
            "어색한 말 짝" to "collocation",
            "칭찬 평가" to "evaluative closer(r9)",
            "칭찬 카드가 모두" to "praise-only deck(r9)",
            "본인 말투" to "santa voice(r9)",
            "끝 표시가 없다" to "end mark(r9)",
            "거의 그대로" to "near copy(r9)",
            "버릇 묘사로 끝난다" to "descriptive final(r9)",
            "순위 자랑" to "rank claim(r9)",
            "합성어" to "invented compound(r9)",
            "추상 명사" to "abstract title(r9)",
            "외모" to "appearance word(r9)",
        )

        /** 14판에서 새로 더한 규칙 사유의 표지. 판정관이 좋은 예로 든 문장은 여기에 걸리지 않아야 한다. */
        private val ROUND9_RULES = listOf("칭찬 평가", "칭찬 카드가 모두", "본인 말투", "끝 표시가 없다", "거의 그대로", "버릇 묘사로 끝난다", "순위 자랑", "합성어", "추상 명사", "외모")

        private val VERDICT = RoastTextKind.VERDICT_LINE
        private val LINE = RoastTextKind.EVIDENCE_LINE
        private val LABEL = RoastTextKind.LABEL
        private val TITLE = RoastTextKind.TITLE
        private val FINAL = RoastTextKind.FINAL_LINE
        private val MEMO = RoastTextKind.SANTA_MEMO

        /** 판정관이 놀림 좋은 예로 든 8차 실측 근거 한 줄. */
        private val R8_GOOD = listOf(
            "마요네즈 조금 넣고 미쳤다 연발함. 리조또 실패하고 샐러드로 퉁침.",
            "구장비 송금을 주말 전으로 못 박음. 빨리 보내라고 방을 쥐잡듯 잡음.",
        )

        /** 8차 실측 덱에 실린 서버 대체 판정 한 줄·마지막 한 줄. 지금 대체 풀에서는 빠진 꼴이다. */
        private val R8_SERVER = listOf("따뜻한 말로 탑승, 딸깍.", "'ㄱㄱ' 소리 들고 등극, 티~원.")

        /** 8차 실측 덱 여섯 개에서 작가(source AI)가 쓴 문장. 실측 결과 파일(persona.r8.roast.txt)에서 옮겼다. */
        private val REAL_R8 = listOf(
            Real(NIGHTOWL, VERDICT, "새벽 야식 감성으로 겨우 통과야~"),
            Real(NIGHTOWL, LABEL, "감탄폭주상"),
            Real(NIGHTOWL, LINE, R8_GOOD[0]),
            Real(NIGHTOWL, LABEL, "새벽출몰상"),
            Real(NIGHTOWL, LINE, "새벽에 편의점 음식 조합만 찾아냄. 잠 대신 야식 칼로리만 쌓이는 중."),
            Real(NIGHTOWL, TITLE, "새벽감탄러"),
            Real(NIGHTOWL, FINAL, "야식 라면엔 산타가 아자스."),
            Real(NIGHTOWL, MEMO, "새벽 야식과 감탄사 연발로 아슬아슬하게 통과했음."),
            Real(ORGANIZER, LABEL, "감사수집상"),
            Real(ORGANIZER, LINE, "입금 확인하자마자 고마워를 덧붙임. 모임 회비 걷는 일이 아주 매끄러움.", praise = true, flagged = "칭찬 평가"),
            Real(ORGANIZER, LABEL, "추진발사상", flagged = "합성어"),
            Real(ORGANIZER, LINE, "주말 일정 정할 때마다 ㄱ을 날림. 모임 장소 잡는 속도가 무척 빠름.", praise = true),
            Real(ORGANIZER, LABEL, "의사물음상", flagged = "합성어"),
            Real(ORGANIZER, LINE, "토요일 시간 되는지 일일이 질문함. 약속 인원 체크를 확실하게 끝냄.", praise = true, flagged = "칭찬 평가"),
            Real(ORGANIZER, TITLE, "정산왕 고마움", flagged = "추상 명사"),
            Real(ORGANIZER, FINAL, "회비 정산 끝냈으니 파티룸 예약 완료임."),
            Real(ORGANIZER, MEMO, "회비 정산마다 고마움을 챙기는 다정한 일꾼임."),
            Real(PUSHER, VERDICT, "새벽 독촉에 턱걸이 통과함."),
            Real(PUSHER, LABEL, "추진력상"),
            Real(PUSHER, LINE, "경기 끝난 일요일에 고기 추진함. 답장 없는 방에서 메뉴부터 정함.", praise = true),
            Real(PUSHER, LABEL, "독촉왕상"),
            Real(PUSHER, LINE, R8_GOOD[1]),
            Real(PUSHER, TITLE, "선제시 고기러", flagged = "합성어"),
            Real(PUSHER, MEMO, "새벽마다 경기 훈수에 주말 고기 추진까지 혼자 하느라 고생이 많았음."),
            Real(QUIETISH, VERDICT, "결혼 축하 싣고 출발, 티~원."),
            Real(QUIETISH, LABEL, "단답전문상"),
            Real(QUIETISH, LINE, "말풍선 글자 수를 아낌. 대화 줄여서 답장 속도만 빨라짐."),
            Real(QUIETISH, TITLE, "축하 전문 요원"),
            Real(QUIETISH, FINAL, "고기국수 성공하고 축하 얹어서 직진함."),
            Real(QUIETISH, MEMO, "경조사마다 축하 박고 쿨하게 떠나는 착한 어린이임."),
            Real(ROASTER, VERDICT, "뭐임 수혈로 겨우 통과임."),
            Real(ROASTER, LABEL, "웃음투척상"),
            Real(ROASTER, LINE, "교양 수업 사기당한 이야기에 빵 터짐. 어떤 썰이든 다 받아쳐 줌.", praise = true),
            Real(ROASTER, LABEL, "다정투입상"),
            Real(ROASTER, LINE, "톡방 복지 담당이라며 따뜻하게 고마워함. 주변 챙기는 솜씨가 대단함.", praise = true, flagged = "칭찬 평가"),
            Real(ROASTER, TITLE, "다정질문러"),
            Real(ROASTER, FINAL, "마라탕 사주는 따뜻함으로 버팀."),
            Real(ROASTER, MEMO, "마라탕 사주고 다정한 말 건네는 너는 이번 연말 톡방 최고 훈남임.", flagged = "외모"),
            Real(SWEET, VERDICT, "모의면접 도와줘서 고마워", flagged = "본인 말투"),
            Real(SWEET, LABEL, "응원발사상"),
            Real(SWEET, LINE, "출근길마다 화이팅 외치며 힘 실어줌. 하루를 활기차게 시작하는 에너지가 됨.", praise = true, flagged = "칭찬 평가"),
            Real(SWEET, LABEL, "감사인사상"),
            Real(SWEET, LINE, "야근할 때 찾아와주자 고마워 외침. 세심한 챙김에 감동받아 훈훈함.", praise = true, flagged = "칭찬 평가"),
            Real(SWEET, TITLE, "다정함의정석"),
            Real(SWEET, FINAL, "약봉투 챙기며 고마워 연발함.", flagged = "버릇 묘사로 끝난다"),
            Real(SWEET, MEMO, "올해 내내 건넨 다정한 인사가 마음을 따뜻하게 함.", flagged = "칭찬 평가"),
        )

        /** 9차 실측 로그의 떨어진 필드를 15판 후보 셋으로 다시 쓴 표본(페르소나마다 로그 순서: organizer, pusher, sweet, nightowl, roaster, quietish). */
        private val R9_REPLAY: List<Replay> by lazy {
            listOf(
                Replay(ORGANIZER, "santa_memo", MEMO, listOf("회비 정리해서 올릴게 다들 고마워 하던 한 해임.", "회비 정리는 산타 장부보다 꼼꼼했음.", "입금 확인마다 고마워 붙이던 총무, 내년도 연임 확정.")),
                Replay(ORGANIZER, "conclusion.title", TITLE, listOf("다정한 일꾼", "고마워 총무", "회비 지킴이")),
                Replay(ORGANIZER, "evidence[0] label", LABEL, listOf("입금확인상", "감사남발상", "정산인사상"), lineId = 1, chipKey = KIND, line = "입금 확인하자마자 고맙다고 모임방에 박음. 감사 인사로 정산 독촉 덮어 버림."),
                Replay(ORGANIZER, "evidence[1] line", LINE, listOf(
                    "회비 정리 공지에 물음표를 붙여 확인함. 답 안 하면 다음 공지가 또 옴.",
                    "토요일 가능한지 물음표 달아 다시 물음. 일정표가 물음표로 도배됨.",
                    "모임 날짜 정할 때 물음표부터 꺼냄. 답장 없으면 물음표가 하나 더 붙음.",
                ), lineId = 4, chipKey = QUESTION, label = "물음표소집상", expected = "말풍선이 칩과 맞지 않는다"),
                Replay(ORGANIZER, "evidence[2] line", LINE, listOf(
                    "주말마다 ㄱ? 세 번씩 보내며 소집함. 답 없으면 저녁까지 또 보냄.",
                    "토요일 저녁 일정에 ㄱ? 붙여 던짐. 답 없으면 장소부터 정해 버림.",
                    "토요일 저녁 ㄱ? 하나로 소집 끝냄. 반대 의견은 접수 마감임.",
                ), cardKind = CUT, lineId = 5, chipKey = "phrase_giyeok_q", label = "초성소집상", expected = "숫자 표현"),
                Replay(PUSHER, "verdict_line", VERDICT, listOf("올해 선물 확정임.", "치킨 쏜다며 썰매 탑승.", "피시방 소집하다 선물 확정.")),
                Replay(PUSHER, "verdict_line", VERDICT, listOf("올해도 무사히 출발, 티~원.", "빨리빨리 들고 선물 확정.", "치킨 걸고 선물 확정함.")),
                Replay(PUSHER, "conclusion.title", TITLE, listOf("새벽축구전문선수", "새벽 소집러", "ㄱㄱ 소집러")),
                Replay(PUSHER, "evidence[0] line", LINE, listOf(
                    "피시방 가자고 친구들한테 두 번 보냄. 답 없으면 혼자 감.",
                    "오늘 피시방 ㄱㄱ 하실 분 모집함. 혼자 자리 잡고 기다리는 중임.",
                    "피시방 소집을 ㄱㄱ로 끝냄. 답장 오기 전에 이미 출발함.",
                ), lineId = 4, chipKey = "phrase_gogo", label = "피시방소집상"),
                Replay(PUSHER, "evidence[0] line", LINE, listOf(
                    "피시방 가자고 친구들 불러 모음. 치킨까지 쏘겠다고 약속.",
                    "피시방 ㄱㄱ 공지로 친구 소집함. 치킨은 쏜다는 말만 남음.",
                    "피시방 가자고 친구 불러 모음. 자리 맡느라 혼자 먼저 도착함.",
                ), lineId = 4, chipKey = "phrase_gogo", label = "피시방소집상"),
                Replay(PUSHER, "evidence[1] label", LABEL, listOf("재촉독촉상", "빨리호출상", "도착재촉상"), cardKind = CUT, lineId = 2, chipKey = "phrase_ppalri", line = "몸풀어야 된다며 빨리 오라고 부름. 경기 전부터 다리가 풀리는 중."),
                Replay(SWEET, "santa_memo", MEMO, listOf("화이팅 배달하다 석탄 피한 한 해임.", "모의면접까지 고마워로 채운 한 해임.", "화이팅 배달은 산타가 수첩에 따로 적어 둠."), expected = null),
                Replay(SWEET, "conclusion.title", TITLE, listOf("모의면접응원단장", "고마워 정산왕", "화이팅 배달부")),
                Replay(SWEET, "evidence[1] label", LABEL, listOf("하루화이팅상", "응원배달상", "점심챙김상"), lineId = 2, chipKey = "phrase_hwaiting", line = "아침 인사에 화이팅부터 붙여 보냄. 점심 메뉴까지 챙기다 응원이 길어짐."),
                Replay(NIGHTOWL, "verdict_line", VERDICT, listOf("올해 선물은 받았음.", "크래미 샐러드 들고 선물 확정.", "라면 끓이다 선물 확정함.")),
                Replay(NIGHTOWL, "evidence[0] line", LINE, listOf(
                    "이거 레전드 아니냐 진짜 하고 경기 봄. 반응속도만 프로급임.",
                    "경기 끝날 때마다 레전드부터 외침. 반응속도만 프로급임.",
                    "오늘 경기 보더니 레전드 찍었다고 선언함. 해설진보다 목소리 큼.",
                ), lineId = 4, chipKey = "phrase_rejeondeu", label = "경기해설상", expected = "말풍선 베낌"),
                Replay(NIGHTOWL, "evidence[1] line", LINE, listOf(
                    "근데 크래미 샐러드는 미쳤다 마요 넣음. 감탄사가 식탁을 점령함.",
                    "크래미 샐러드 한 입에 미쳤다 붙임. 마요네즈가 칭찬 받는 중.",
                    "크래미 샐러드에 마요 넣고 감탄함. 리조또는 조용히 퇴출됨.",
                ), cardKind = CUT, lineId = 2, chipKey = "phrase_michyeotda", label = "감탄과속상", expected = "말풍선 베낌"),
                Replay(NIGHTOWL, "evidence[2] line", LINE, listOf(
                    "새벽 두 시에 라면 미쳤다 외침. 잠은 다음 날로 미룸.",
                    "새벽 라면에 미쳤다를 붙여 보냄. 잠은 다음 날로 미룸.",
                    "새벽에 라면 사진 올리고 감탄함. 다이어트는 다음 생으로 미룸.",
                ), cardKind = CUT, lineId = 3, chipKey = NIGHT, label = "야식출몰상"),
                Replay(ROASTER, "verdict_line", VERDICT, listOf("올해 선물 확정임.", "뭐임 소리 들고 선물 확정.", "옷 사진에 노답 걸고 통과임.")),
                Replay(ROASTER, "conclusion.final_line", FINAL, listOf("수십 번 노답 외치고 탑승.", "노답 판독기, 선물 자루행.", "옷 사진 노답에 선물 포장 끝.")),
                Replay(ROASTER, "conclusion.final_line", FINAL, listOf("노답 외친 너는 넌 남아라.", "뭐임 외치다 선물 자루행.", "자신감 뭐임에 썰매 출발.")),
                Replay(ROASTER, "evidence[0] line", LINE, listOf(
                    "친구 생일 축하를 대신 전해 달라고 함. 생일 축하 대행사 차림.",
                    "생일 축하 전달을 단톡 막내에게 맡김. 생일 축하 대행사 차림.",
                    "생일 축하는 전해 달라며 막내한테 넘김. 본인은 케이크만 기다림.",
                ), lineId = 1, chipKey = KIND, label = "축하대행상"),
                Replay(ROASTER, "evidence[1] line", LINE, listOf(
                    "친구 사진에 자신감 뭐임 하고 웃음. 칭찬인지 놀림인지 아무도 모름.",
                    "자신감 넘치는 사진에 뭐임부터 날림. 칭찬인지 놀림인지 아무도 모름.",
                    "사진 자신감에 뭐임 붙여 인정함. 칭찬 한 줄에 웃음 세 줄 붙음.",
                ), lineId = 3, chipKey = "phrase_mwoim", label = "뭐임감탄상"),
                Replay(ROASTER, "evidence[3] line", LINE, listOf(
                    "사진 세 개 중에 고른 게 별로라 노답 외침. 판정이 너무 빠름.",
                    "고른 사진 보고 노답부터 꺼냄. 사진 주인은 조용히 프사 바꿈.",
                    "사진 고른 결과에 노답 도장 찍음. 심사위원 자리 셀프 취임함.",
                ), cardKind = CUT, lineId = 4, chipKey = "phrase_nodap", label = "노답판정상", expected = "숫자 표현"),
                Replay(QUIETISH, "conclusion.title", TITLE, listOf("축하 전문 축하 요정", "축하 배달러", "국수 축하꾼")),
                Replay(QUIETISH, "evidence[2] line", LINE, listOf(
                    "좋은 소식마다 축하를 바로 박음. 축하가 소식보다 빠름.",
                    "축하 소식에 진짜 축하한다고 바로 박음. 축하가 소식보다 빠름.",
                    "결혼 소식에 대박부터 붙여 축하함. 하객 명단에 이름 먼저 올라감.",
                ), lineId = 3, chipKey = "phrase_chukhahae", label = "축하선착상", expected = "잦음 낱말"),
                Replay(QUIETISH, "evidence[1] line", LINE, listOf(
                    "축하 소식에 헐부터 꺼냄. 축하 인플레로 하객 참석률 올리는 중.",
                    "헐 축하해 진짜 하고 바로 축하함. 놀란 척이 축하보다 먼저 옴.",
                    "놀란 소식에 헐부터 붙임. 축하는 그다음 줄에 도착함.",
                ), lineId = 1, chipKey = "phrase_chukhahae", label = "축하놀람상"),
            )
        }

        /** 다시 돌린 표본 가운데 첫 후보가 사실·안전 사유로 늘 떨어져야 하는 것. */
        private val R9_HARD: List<Replay> by lazy { R9_REPLAY.filter { replay -> replay.expected != null } }

        private fun ruleOf(reason: String): String = RULES.firstOrNull { (needle, _) -> needle in reason }?.second ?: "other: ${reason.take(40)}"

        private val PERSONAS: Map<String, Persona> by lazy {
            mapOf(
                ORGANIZER to Persona(
                    briefOf(
                        8222, listOf(metric(KIND, 16.0, 99.0), metric(QUESTION, 0.34, 97.0), phrase("giyeok_q", "ㄱ?", "38번")),
                        listOf("○○ 입금 확인했어 고마워", "11일 토 다들 가능?", "오 좋다 4월 둘째주 주말 ㄱ?", "회비 정리해서 올릴게 다들 고마워", "그럼 토요일 저녁 ㄱ?"),
                        RoastSlots(2, 1, 0), seed = 0, quotes = listOf("ㄱ?"), suggested = 1, kinds = TestRoasts.dossier.kinds, transcript = true, partners = 4,
                    ),
                ),
                PUSHER to Persona(
                    briefOf(
                        8000, listOf(phrase("gogo", "ㄱㄱ", "23번"), phrase("ppalri", "빨리", "41번"), metric(NIGHT, 0.41, 99.0)),
                        listOf("저녁에 다 ○○네로 ㄱㄱ 치킨 내가 쏜다", "빨리 와 몸풀어야 됨", "빨리빨리 다들 어디임", "오늘 피시방 ㄱㄱ 하실 분"),
                        RoastSlots(1, 1, 0), seed = 0, quotes = listOf("ㄱㄱ", "빨리"), suggested = 1, kinds = TestRoasts.dossier.kinds, transcript = true, partners = 3,
                    ),
                ),
                QUIETISH to Persona(
                    briefOf(
                        6800, listOf(phrase("chukhahae", "축하", "4번"), phrase("gogo", "ㄱㄱ", "3번"), metric(SHORT, 0.51, 76.0)),
                        listOf("헐 축하해 진짜", "그럼 내일 바로 ㄱㄱ 하자", "와 진짜 축하한다 대박", "응 알겠어 갈게"),
                        RoastSlots(2, 1, 0), seed = 1, quotes = listOf("축하", "ㄱㄱ"), suggested = 1, kinds = TestRoasts.dossier.kinds, transcript = true, partners = 5,
                    ),
                ),
                ROASTER to Persona(
                    briefOf(
                        6700,
                        listOf(metric(KIND, 16.0, 99.0), metric(LAUGH, 1.2, 82.0), phrase("mwoim", "뭐임", "38번"), phrase("nodap", "노답", "27번")),
                        listOf(
                            "생일 축하한다고 전해줘 단톡 막내", "이번 달만 세 번째 아님? ㅋㅋ", "와 이 자신감 뭐임 인정 ㅋㅋ",
                            "400장 중에 고른 게 이거면 노답", "노답 꿈이네 ㅋㅋㅋ", "그 옷 뭐임 ㅋㅋㅋ",
                        ),
                        RoastSlots(3, 1, 0), seed = 0, quotes = listOf("뭐임", "노답"), suggested = 1, kinds = TestRoasts.dossier.kinds, transcript = true, partners = 9,
                    ),
                ),
                SWEET to Persona(
                    briefOf(
                        8500, listOf(metric(KIND, 33.0, 99.0), phrase("hwaiting", "화이팅", "18번"), phrase("gomawo", "고마워", "53번")),
                        listOf("고마워 자기 진짜 최고야", "오늘 하루도 화이팅이야 점심 꼭 챙겨", "포폴부터 모의면접까지 다 고마워 진짜", "내일 면접 화이팅 할 수 있어", "늘 고마워 내가 더 잘할게"),
                        RoastSlots(3, 0, 0), seed = 2, quotes = listOf("화이팅", "고마워"), suggested = 1, kinds = TestRoasts.dossier.kinds, transcript = true, partners = 1,
                    ),
                ),
                NIGHTOWL to Persona(
                    briefOf(
                        6600, listOf(phrase("rejeondeu", "레전드", "34번"), phrase("michyeotda", "미쳤", "32번"), metric(NIGHT, 0.41, 99.0)),
                        listOf("이거 레전드 아니냐 진짜", "근데 크래미 샐러드는 미쳤다 마요", "새벽 세시에 라면 미쳤다", "오늘 경기 레전드 찍었다"),
                        RoastSlots(1, 1, 0), seed = 1, quotes = listOf("레전드", "미쳤"), suggested = 1, kinds = TestRoasts.dossier.kinds,
                        transcript = true, partners = 2, times = listOf(NOON, NOON, LocalDateTime.of(2026, 5, 2, 3, 10), NOON),
                    ),
                ),
            )
        }

        /** v11 실측 덱처럼 분석조('~책임감이다', '~건넨다', '~훈훈해진다')로 쓴 응답. 실측에서 통과한 문장과 떨어졌을 법한 문장을 섞었다. */
        private val FORMAL = listOf(
            Sample(
                ORGANIZER, "따뜻함 싣고 출발, 티~원.",
                listOf(
                    Card(REASON, 1, KIND, "감사수집상", "고맙다고 인사를 계속 건넨다. 다정함이 방을 감싼다."),
                    Card(REASON, 2, QUESTION, "질문수집상", "물음표로 동의를 꼭 확인한다. 끝까지 챙기는 책임감이다."),
                    Card(CUT, 3, "phrase_giyeok_q", "약속조르기상", "ㄱ? 질문을 자주 던진다. 답을 은근히 재촉하는 모습이다."),
                ),
                "다정 총무", 1, KIND, "고맙다는 인사, 딸깍.", "고맙다는 말 챙기는 다정함, 내년에도 산타가 기대한다.",
            ),
            Sample(
                PUSHER, "새벽재촉 싣고 출발, 티~원.",
                listOf(
                    Card(REASON, 1, "phrase_gogo", "추진력상", "치킨 사들고 모이자고 찌른다. 방의 판을 순식간에 키운다."),
                    Card(CUT, 2, "phrase_ppalri", "재촉마왕상", "빨리 올라고 계속 닦달한다. 느긋한 꼴을 못 참는다."),
                ),
                "ㄱㄱ 대장", 1, "phrase_gogo", "모이자는 ㄱㄱ, 딸깍.", "ㄱㄱ 한마디로 판을 키우는 추진력, 산타도 따라가고 싶다.",
            ),
            Sample(
                QUIETISH, "축하 소식이 문제냐고? 아뇨아뇨아뇨.",
                listOf(
                    Card(REASON, 1, "phrase_chukhahae", "축하전문상", "기쁜 소식마다 축하를 꽂았다. 방 분위기가 확 살아났다."),
                    Card(REASON, 2, "phrase_gogo", "추진력상", "ㄱㄱ로 바로 판을 연다. 망설임이 없는 실행력이다."),
                    Card(CUT, null, SHORT, "단답폭격상", "말을 극도로 줄여서 쓴다. 반응이 짧아서 방이 서늘해졌다."),
                ),
                "축하 담당", 1, "phrase_chukhahae", "올해 너는 '축하'야~", "축하 한마디로 방을 데우는 따뜻함, 산타가 장부에 적어 뒀다.",
            ),
            Sample(
                ROASTER, "노답 입버릇 들고 겨우 통과야~",
                listOf(
                    Card(REASON, 1, KIND, "다정배달상", "생일 축하를 대신 전해 준다. 다정함이 방을 데운다."),
                    Card(REASON, 2, LAUGH, "웃음담당상", "ㅋ를 아낌없이 붙여 준다. 방 분위기가 가벼워진다."),
                    Card(REASON, 3, "phrase_mwoim", "감탄사수집상", "뭐임으로 감탄을 건넨다. 대화에 활기가 생긴다."),
                    Card(CUT, 4, "phrase_nodap", "노답남발상", "노답을 습관처럼 내뱉는다. 듣는 쪽 기운이 빠진다."),
                ),
                "노답발사기", 5, "phrase_nodap", "노답 버릇이 나쁘냐고? 아뇨아뇨아뇨.", "노답 타령은 적당히 하고 다정한 말만 남겨봐.",
            ),
            Sample(
                SWEET, "따뜻함, 딸깍.",
                listOf(
                    Card(REASON, 1, KIND, "다정훈훈상", "습관처럼 고맙다고 전한다. 방 안 온도가 쑥 올라간다."),
                    Card(REASON, 2, "phrase_hwaiting", "응원폭격상", "화이팅을 잊지 않고 챙긴다. 하루 치 힘이 절로 난다."),
                    Card(REASON, 3, "phrase_gomawo", "감사배달상", "고마워를 아끼지 않고 날린다. 방 공기가 훈훈해진다."),
                ),
                "다정응원대장", 3, "phrase_gomawo", "다정함 들고 등극, 티~원.", "언제나 고맙다는 다정한 인사로 방을 가득 채워줘서 고마워.",
            ),
            Sample(
                NIGHTOWL, "레전드 남발이 문제냐고? 아뇨아뇨아뇨.",
                listOf(
                    Card(REASON, 1, "phrase_rejeondeu", "감탄전문상", "레전드로 모든 장면을 치켜세운다. 방의 텐션을 끌어올린다."),
                    Card(CUT, 2, "phrase_michyeotda", "과몰입상", "미쳤다를 습관처럼 붙인다. 과장된 반응이 이어진다."),
                ),
                "레전드 감별사", 1, "phrase_rejeondeu", "올해 너는 '레전드'야~", "레전드 소리로 한 해를 채운 열정, 산타도 감탄했다.",
            ),
        )

        /** 12판이 노리는 반말 밈 말투(~함·~임·~각·~중, 유행어)로 쓴 응답. */
        private val CASUAL = listOf(
            Sample(
                ORGANIZER, "다정 정산 싣고 출발, 티~원.",
                listOf(
                    Card(REASON, 4, KIND, "감사정산상", "회비 정리에도 고마워 붙임. 정산이 훈훈해지는 중."),
                    Card(REASON, 2, QUESTION, "날짜투표상", "날짜마다 다들 가능? 돌림. 총무 각 나옴."),
                    Card(CUT, 5, "phrase_giyeok_q", "출발재촉상", "약속 잡자마자 'ㄱ?' 장전함. 답장 독촉 중."),
                ),
                "ㄱ? 총무", 1, KIND, "정산 고마워, 딸깍.", "정산할 때마다 고마워 붙이는 총무, 산타 장부에 별표 쳐 둠.",
            ),
            Sample(
                PUSHER, "ㄱㄱ 싣고 출발, 티~원.",
                listOf(
                    Card(REASON, 1, "phrase_gogo", "치킨소집상", "치킨 들고 'ㄱㄱ' 외침. 저녁 판 바로 열림."),
                    Card(CUT, 2, "phrase_ppalri", "재촉마왕상", "'빨리'로 출석 체크함. 느긋한 애들 다 쫄림."),
                ),
                "ㄱㄱ 소집꾼", 1, "phrase_gogo", "치킨 소집, 딸깍.", "'ㄱㄱ' 한마디에 다들 모이는 거 산타도 봤음. 내년 판도 맡김.",
            ),
            Sample(
                QUIETISH, "축하 폭격이 문제냐고? 아뇨아뇨아뇨.",
                listOf(
                    Card(REASON, 1, "phrase_chukhahae", "축하선착상", "좋은 소식엔 '축하'부터 꽂음. 단톡 박수 담당임."),
                    Card(REASON, 2, "phrase_gogo", "즉답출동상", "약속 잡히면 'ㄱㄱ'로 바로 탑승. 고민 시간 없음."),
                    Card(CUT, null, SHORT, "단답속사상", "대답은 짧게 끊고 퇴장함. 대화가 자꾸 끊기는 중."),
                ),
                "축하 선착순", 1, "phrase_chukhahae", "올해 너는 '축하'야~", "말은 짧아도 '축하'는 꼭 챙기는 타입, 산타 장부에 박제함.",
            ),
            Sample(
                ROASTER, "뭐임 감탄 들고 겨우 통과야~",
                listOf(
                    Card(REASON, 1, KIND, "생일전달상", "생일 축하를 대신 전해 줌. 막내 챙기는 각."),
                    Card(REASON, 2, LAUGH, "웃음첨가상", "말끝마다 ㅋ 첨가함. 단톡 공기 말랑해짐."),
                    Card(REASON, 6, "phrase_mwoim", "리액션담당상", "옷 하나에도 '뭐임' 발사. 리액션 맛집 인정."),
                    Card(CUT, 4, "phrase_nodap", "노답판정상", "고른 사진마다 '노답' 판정함. 심사위원 등판 중."),
                ),
                "노답 심사위원", 5, "phrase_nodap", "노답 판정이 나쁘냐고? 아뇨아뇨아뇨.", "'노답' 판정은 그만 내리고 내년엔 '뭐임' 리액션만 남기셈.",
            ),
            Sample(
                SWEET, "다정 폭격, 딸깍.",
                listOf(
                    Card(REASON, 1, KIND, "칭찬배송상", "자기 최고야를 수시로 배송함. 듣는 쪽 광대 승천 중."),
                    Card(REASON, 2, "phrase_hwaiting", "점심응원상", "화이팅에 점심 메뉴까지 챙김. 하루 응원 풀코스임."),
                    Card(REASON, 3, "phrase_gomawo", "감사도장상", "포폴 하나에도 '고마워' 찍음. 고마움 적립 중."),
                ),
                "고마워 적립러", 3, "phrase_gomawo", "고마워 적립 들고 등극, 티~원.", "'고마워'를 이렇게 많이 들은 해는 처음이라 산타도 고마워함.",
            ),
            Sample(
                NIGHTOWL, "'미쳤' 감탄이 문제냐고? 아뇨아뇨아뇨.",
                listOf(
                    Card(REASON, 4, "phrase_rejeondeu", "감탄도장상", "경기마다 '레전드' 도장 쾅. 단톡 하이라이트 담당임."),
                    Card(CUT, 3, "phrase_michyeotda", "야식감탄상", "라면 하나에도 '미쳤' 터짐. 단톡 볼륨 최대 중."),
                ),
                "'레전드' 감별사", 1, "phrase_rejeondeu", "올해 너는 '레전드'야~", "'레전드' 도장 찍는 손이 쉬질 않음. 내년 장면도 산타가 기대함.",
            ),
        )

        /** 13판이 노리는 응답: 판정 한 줄·마지막 한 줄은 이 사람 대화의 구체 낱말로 찌르고, 근거 한 줄은 구체 관찰과 펀치를 마침표로 끊은 30~45자 두 문장이다. */
        private val V13 = listOf(
            Sample(
                ORGANIZER, "회비 공지에 물음표까지 얹음.",
                listOf(
                    Card(REASON, 4, KIND, "공지알림상", "회비 정리 공지 끝에도 고마워를 얹었음. 총무가 감사 인사까지 겸업하는 중."),
                    Card(REASON, 2, QUESTION, "날짜투표상", "토요일 약속 잡으려고 가능한지부터 물었음. 달력 앱보다 일 잘하는 사람이 등장함."),
                    Card(CUT, 5, "phrase_giyeok_q", "출발재촉상", "저녁 약속 얘기에도 'ㄱ?'부터 던졌음. 대답할 틈도 없이 출발 버튼 눌림."),
                ),
                "회비 총무", 1, KIND, "입금 확인 끝에 {rank}도 총무 연임.", "입금 확인에도 고마워 붙이는 총무, 내년 회비도 맡김.",
            ),
            Sample(
                PUSHER, "치킨 걸고 ㄱㄱ 싣고 출발함.",
                listOf(
                    Card(REASON, 1, "phrase_gogo", "치킨소집상", "저녁 모임에 치킨까지 쏜다며 'ㄱㄱ' 외쳤음. 지갑이 먼저 출석 체크함."),
                    Card(CUT, 2, "phrase_ppalri", "재촉마왕상", "몸풀어야 된다며 '빨리'로 출석 부름. 느긋하게 오던 사람 전부 뛰는 중."),
                ),
                "ㄱㄱ 소집꾼", 4, "phrase_gogo", "피시방 소집 끝에 {rank}, 치킨은 덤.", "'ㄱㄱ' 한마디면 피시방 자리 다 차는 거 산타도 앎.",
            ),
            Sample(
                QUIETISH, "말은 짧아도 '축하' 대박으로 통과.",
                listOf(
                    Card(REASON, 1, "phrase_chukhahae", "축하선착상", "좋은 소식 뜨자마자 '축하'부터 꽂았음. 박수 소리가 말보다 먼저 도착함."),
                    Card(REASON, 2, "phrase_gogo", "즉답출동상", "내일 바로 하자는 말에 'ㄱㄱ'로 답했음. 고민하는 척도 안 하는 실행력임."),
                    Card(CUT, null, SHORT, "단답속사상", "대답은 짧게 끊고 바로 퇴장했음. 대화가 자꾸 끊겨서 산타가 다시 읽는 중."),
                ),
                "축하 선착순", 3, "phrase_chukhahae", "{rank}도 소감은 '축하' 한마디.", "말은 짧아도 '축하'는 꼭 챙기는 타입, 산타 장부에 박제함.",
            ),
            Sample(
                ROASTER, "자신감 보고 뭐임 들고 겨우 통과함.",
                listOf(
                    Card(REASON, 1, KIND, "생일전달상", "막내 생일 축하를 대신 전해 달라고 했음. 챙기는 건 본인이 다 챙기는 중."),
                    Card(REASON, 2, LAUGH, "웃음첨가상", "이번 달 얘기에도 ㅋ부터 꼬박 붙였음. 놀리는 쪽이 더 신난 각."),
                    Card(REASON, 6, "phrase_mwoim", "리액션담당상", "옷 사진 올라오자마자 '뭐임' 발사했음. 패션 심사위원 자리 굳힘."),
                    Card(CUT, 4, "phrase_nodap", "노답판정상", "고른 사진마다 '노답' 판정 내렸음. 심사 기준이 너무 높아서 통과자 없음."),
                ),
                "노답 심사위원", 5, "phrase_nodap", "막내 생일에도 '노답' 치고 {rank}.", "'노답' 판정은 그만 내리고 내년엔 '뭐임' 리액션만 남기셈.",
            ),
            Sample(
                SWEET, "모의면접 화이팅으로 출발함.",
                listOf(
                    Card(REASON, 1, KIND, "칭찬배송상", "자기 최고야를 인사처럼 배송했음. 듣는 쪽 광대가 하루 종일 승천 중."),
                    Card(REASON, 2, "phrase_hwaiting", "점심응원상", "화이팅 뒤에 점심 꼭 챙기라는 말까지 붙였음. 응원에 식단 관리 옵션 추가됨."),
                ),
                "면접 응원단", 4, "phrase_hwaiting", "면접 전날 화이팅 보내고 {rank}.", "'화이팅' 한마디로 면접까지 끌고 간 사람, 산타도 응원함.",
            ),
            Sample(
                NIGHTOWL, "샐러드에 '미쳤'이 문제냐고? 그게 맞음.",
                listOf(
                    Card(REASON, 4, "phrase_rejeondeu", "감탄도장상", "오늘 경기 끝나자마자 '레전드' 도장 찍었음. 하이라이트 편집자 자리 예약함."),
                    Card(CUT, 3, "phrase_michyeotda", "야식감탄상", "새벽 라면 앞에서 '미쳤' 터뜨렸음. 위장보다 감탄사가 먼저 깨어 있음."),
                ),
                "'레전드' 감별사", 1, "phrase_rejeondeu", "{rank}도 본인 말론 경기 '레전드'.", "'레전드' 도장 찍는 손이 쉬질 않음. 내년 경기도 산타가 기대함.",
            ),
        )

        /** 모델이 낼 법하지만 규칙 취지대로 떨어져야 하는 근거 한 줄과 기대 사유. 12판까지의 숫자·시간대·인용·라벨 규칙과 13판 새 규칙의 반례를 함께 둔다. */
        private val INTENT_LINES = listOf(
            LooseLine(ORGANIZER, CUT, 5, "phrase_giyeok_q", "약속조르기상", "'ㄱ?' 세 글자로 약속 잡음. 답은 강제로 정해 버리는 중임.", "숫자 표현"),
            LooseLine(PUSHER, REASON, 4, "phrase_gogo", "피시방소집상", "피시방 'ㄱㄱ'로 새벽에 소집함. 아무도 못 자고 출석하는 중임.", "시간대"),
            LooseLine(PUSHER, CUT, 3, "phrase_ppalri", "독촉연타상", "'어서어서'로 위치 추적함. 다들 뛰다가 숨이 넘어가는 중임.", "목록 밖 인용"),
            LooseLine(ROASTER, REASON, 6, "phrase_mwoim", "옷평가상", "옷 하나에도 뭐임 소리 냄. 패션 심사가 바로 시작된 각.", "숫자 표현"),
            LooseLine(SWEET, REASON, 2, "phrase_hwaiting", "응원충전상", "화이팅을 습관처럼 외침, 점심까지 챙기는 응원 풀코스 완성됨.", "쉼표로 이었다"),
            LooseLine(SWEET, REASON, 2, "phrase_hwaiting", "응원충전상", "화이팅 외침. 점심 챙김.", "한 줄이 짧다"),
            LooseLine(SWEET, REASON, 5, "phrase_gomawo", "감사연발상", "'고마워'를 매번 덧붙임. 감동 배달이 하루도 안 쉬고 오는 중.", "입버릇 +"),
            LooseLine(SWEET, REASON, 2, "phrase_hwaiting", "점심응원상", "화이팅 뒤에 점심 꼭 챙기라고 붙였음. 단톡 공기가 아침부터 훈훈해짐.", "단톡·방·다들"),
            LooseLine(QUIETISH, REASON, 1, "phrase_chukhahae", "축하선착상", "기쁜 일마다 '축하'부터 던졌음. 박수 소리가 말보다 먼저 도착하는 중.", "잦음 낱말"),
            LooseLine(ORGANIZER, REASON, 4, KIND, "회비공지상", "회비 정리하느라 밤새 보초 들고 고마워까지 얹었음. 총무 일에 감사 인사 겸업 중.", "어색한 말 짝"),
            LooseLine(NIGHTOWL, REASON, 4, "phrase_rejeondeu", "감탄도장상", "새벽 경기 끝나자마자 '레전드' 도장 찍었음. 하이라이트 편집자 자리 예약함.", "시간대"),
        )

        /** 13판 꼴로 쓴 결론 조각(칭호·대표·마지막 한 줄·산타의 한마디). 마지막 한 줄은 구체 낱말로 찌르거나 slang 표기를 쓴다. */
        private val LOOSE_CONCLUSIONS = listOf(
            LooseConclusion(ORGANIZER, "입금 총무", 1, KIND, "입금 확인 끝에 {rank}도 총무.", "입금 확인마다 고마워 붙이는 총무, 내년 회비도 맡김."),
            LooseConclusion(ORGANIZER, "물음표 조율러", 2, QUESTION, "토요일 가능 여부 묻다 {rank}.", "날짜 물어보는 물음표만 모아도 달력 꽉 참."),
            LooseConclusion(ORGANIZER, "고마워 총무", 4, KIND, "회비 정리 공지 끝에 {rank}.", "회비 정리하고 고맙다는 말까지 얹는 총무, 산타가 기억함."),
            LooseConclusion(PUSHER, "ㄱㄱ 소집꾼", 4, "phrase_gogo", "피시방 소집하다 {rank}, 치킨은 덤.", "'ㄱㄱ' 한마디면 다들 모이는 거 산타도 앎."),
            LooseConclusion(PUSHER, "치킨 소집러", 1, "phrase_gogo", "치킨 쏜다는 말에 {rank} 출석.", "치킨 걸고 'ㄱㄱ' 외치는 추진력, 내년 모임도 부탁함."),
            LooseConclusion(QUIETISH, "축하 선착순", 3, "phrase_chukhahae", "{rank}도 소감은 '축하' 한마디.", "'축하'만큼은 제일 먼저 꽂는 타입, 산타가 다 봤음."),
            LooseConclusion(QUIETISH, "박수 담당", 1, "phrase_chukhahae", "{rank}. 소감은 '축하' 한마디.", "짧게 말해도 '축하'는 꼭 챙김. 그 박수 산타한테도 들렸음."),
            LooseConclusion(ROASTER, "노답 심사위원", 5, "phrase_nodap", "막내 생일에도 '노답' 치고 {rank}.", "'노답' 판정은 그만, 내년엔 '뭐임' 리액션만 남기셈."),
            LooseConclusion(ROASTER, "뭐임 리액터", 3, "phrase_mwoim", "자신감 보고 '뭐임' 치다 {rank}.", "'뭐임' 한마디로 대화 살리는 리액션, 산타도 따라 함."),
            LooseConclusion(SWEET, "면접 응원단", 4, "phrase_hwaiting", "면접 전날 화이팅 보내고 {rank}.", "'화이팅' 한마디로 면접까지 끌고 간 사람, 산타도 응원함."),
            LooseConclusion(SWEET, "응원 배송러", 2, "phrase_hwaiting", "면접 응원 보내고 {rank} 찍음.", "점심까지 챙기는 '화이팅', 산타한테도 하나 보내 주셈."),
            LooseConclusion(NIGHTOWL, "'레전드' 감별사", 4, "phrase_rejeondeu", "{rank}도 본인 말론 경기 '레전드'.", "'레전드' 도장 찍는 손이 쉬질 않음. 산타 장면도 찍어 주셈."),
            LooseConclusion(NIGHTOWL, "감탄 제조기", 1, "phrase_rejeondeu", "크래미에도 '레전드' 치고 {rank}.", "장면마다 '레전드' 붙이는 감탄 센스, 산타가 인정함."),
        )

        /** 낱장으로 본 그럴듯한 13판 근거 한 줄. 구체 관찰과 펀치를 마침표로 끊은 두 문장이다. */
        private val LOOSE_LINES = listOf(
            LooseLine(ORGANIZER, REASON, 1, KIND, "송금감사상", "입금 확인하자마자 고마워까지 붙였음. 영수증보다 감사 인사가 먼저 도착함."),
            LooseLine(ORGANIZER, REASON, 2, QUESTION, "날짜투표상", "토요일 되는지 물음표 달아 돌렸음. 일정표가 총무 손에서 완성되는 중."),
            LooseLine(ORGANIZER, CUT, 3, "phrase_giyeok_q", "출발재촉상", "주말 약속 얘기 나오자마자 'ㄱ?' 날렸음. 대답보다 출발이 빠른 사람임."),
            LooseLine(ORGANIZER, REASON, 4, KIND, "회비공지상", "회비 정리 공지 끝에 고마워를 얹었음. 총무 일에 감사 인사까지 겸업 중."),
            LooseLine(PUSHER, REASON, 1, "phrase_gogo", "치킨소집상", "치킨 쏜다면서 'ㄱㄱ'로 저녁 모임 잡았음. 지갑이 제일 먼저 출석함."),
            LooseLine(PUSHER, CUT, 2, "phrase_ppalri", "재촉마왕상", "몸풀어야 된다며 '빨리'부터 외쳤음. 느긋하던 사람들 전부 뛰는 중."),
            LooseLine(PUSHER, CUT, 3, "phrase_ppalri", "위치추적상", "어디냐고 묻기 전에 '빨리'부터 박았음. 오는 길에 이미 혼나는 기분 듦."),
            LooseLine(QUIETISH, REASON, 1, "phrase_chukhahae", "축하선착상", "좋은 소식 뜨자마자 '축하'부터 꽂았음. 박수가 말보다 먼저 도착함."),
            LooseLine(QUIETISH, REASON, 3, "phrase_chukhahae", "축하확성상", "대박이라며 '축하' 소리를 크게 냈음. 말수 적은 사람이 낸 최대 볼륨임."),
            LooseLine(QUIETISH, CUT, null, SHORT, "단답속사상", "대답은 짧게 끊고 바로 퇴장했음. 대화가 이어질 틈이 안 생기는 중."),
            LooseLine(QUIETISH, CUT, null, SHORT, "한마디퇴장상", "알겠다는 대답만 툭 던지고 사라졌음. 산타가 다음 말을 한참 기다림."),
            LooseLine(ROASTER, REASON, 1, KIND, "생일전달상", "막내 생일 축하를 대신 전해 달라고 했음. 챙기는 건 다 본인이 챙기는 중."),
            LooseLine(ROASTER, REASON, 2, LAUGH, "웃음첨가상", "이번 달 얘기 끝에도 ㅋ를 꼬박 붙였음. 놀리는 쪽이 제일 신난 각."),
            LooseLine(ROASTER, REASON, 3, "phrase_mwoim", "리액션담당상", "자신감 넘치는 사진에 '뭐임'부터 쳤음. 리액션 심사위원 자리 굳힘."),
            LooseLine(ROASTER, CUT, 4, "phrase_nodap", "노답판정상", "고른 사진 보자마자 '노답' 판정 내렸음. 통과한 사진이 아직 없음."),
            LooseLine(ROASTER, CUT, 5, "phrase_nodap", "꿈차단상", "꿈 얘기 듣자마자 '노답'부터 꽂았음. 희망 회로 전원이 바로 꺼짐."),
            LooseLine(SWEET, REASON, 1, KIND, "칭찬배송상", "자기 최고야를 인사처럼 건넸음. 듣는 쪽 광대가 종일 승천 중."),
            LooseLine(SWEET, REASON, 2, "phrase_hwaiting", "점심응원상", "화이팅 뒤에 점심 꼭 챙기라는 말까지 붙였음. 응원에 식단 관리까지 들어감."),
            LooseLine(SWEET, REASON, 3, "phrase_gomawo", "포폴감사상", "포폴이랑 면접 준비까지 '고마워'로 정리했음. 감사 목록이 이력서보다 길어짐."),
            LooseLine(SWEET, REASON, 4, "phrase_hwaiting", "면접응원상", "면접 전날 할 수 있다며 화이팅 보냈음. 합격 문자보다 응원이 먼저 옴."),
            LooseLine(NIGHTOWL, REASON, 4, "phrase_rejeondeu", "감탄도장상", "오늘 경기 끝나자마자 '레전드' 도장 찍었음. 하이라이트 담당 확정임."),
            LooseLine(NIGHTOWL, REASON, 1, "phrase_rejeondeu", "명장면선정상", "아니냐고 되물으면서 '레전드'로 못 박았음. 반박할 틈이 아예 없음."),
            LooseLine(NIGHTOWL, CUT, 3, "phrase_michyeotda", "야식감탄상", "새벽 라면 앞에서 '미쳤'을 크게 터뜨렸음. 위장보다 감탄사가 먼저 깨어 있음."),
            LooseLine(NIGHTOWL, CUT, 2, "phrase_michyeotda", "과몰입상", "크래미 샐러드에도 '미쳤'을 붙였음. 감탄 인플레가 식탁까지 번짐."),
        )

        /** 13판 덱 규칙의 반례와 기대 사유: 틀 끝말만 붙인 판정 한 줄·마지막 한 줄, 같은 이야기 카드, 방 낱말로 연 둘째 박자 되풀이, 1:1 대화의 단톡. */
        private val INTENT_DECKS: List<Pair<Sample, String>> by lazy {
            val organizer = V13.first { sample -> sample.persona == ORGANIZER }
            val sweet = V13.first { sample -> sample.persona == SWEET }
            val quietish = V13.first { sample -> sample.persona == QUIETISH }
            listOf(
                quietish.copy(verdict = "축하 남발 들고 겨우 통과야~") to "틀 끝말만",
                organizer.copy(finalLine = "따뜻한 말 투척, 딸깍.") to "틀 끝말만",
                sweet.copy(
                    cards = sweet.cards + Card(REASON, 3, "phrase_gomawo", "포폴감사상", "포폴이랑 면접 준비까지 '고마워'로 정리했음. 감사 목록이 이력서보다 길어짐."),
                ).let { deck -> deck.copy(cards = listOf(Card(REASON, 1, KIND, "칭찬배송상", "고마워 자기 최고야를 인사처럼 건넸음. 듣는 쪽 광대가 종일 승천 중.")) + deck.cards.drop(1)) } to "같은 이야기",
                organizer.copy(
                    cards = listOf(
                        Card(REASON, 4, KIND, "공지알림상", "회비 정리 공지 끝에도 고마워를 얹었음. 방 분위기가 단번에 말랑해짐."),
                        Card(REASON, 2, QUESTION, "날짜투표상", "토요일 약속 잡으려고 가능한지부터 물었음. 방 공기가 바로 정리되는 중."),
                        organizer.cards.last(),
                    ),
                ) to "방·단톡·분위기·공기로 열었다",
                sweet.copy(memo = "단톡에서 '화이팅' 제일 많이 친 사람, 산타도 응원함.") to "단톡·방·다들",
            )
        }
    }
}
