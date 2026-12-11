package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.format.DateTimeFormatter

/**
 * 장문 보고서 작가(recap-report 프롬프트 4판부터, 6판은 착한 짓·나쁜 짓 장부 절) 응답. [review]가 서버 규칙으로 검사해 저장할 보고서([RoastReport])를 만든다.
 * 검사에 떨어지면 보고서 없이 두고(프론트는 카드로 보여 준다) 떨어진 사유만 로그에 남긴다. 고쳐 쓰기 호출은 하지 않는다.
 * 보고서는 얇은 카드 내용을 채우려는 것이라 되도록 살린다. 문장 하나의 문제는 그 문장만 빼고, 빼고 나서 절이 하한을 못 채울 때만 떨어뜨린다.
 *
 * 문장만 빼는 경우: 건강·돈 사정이 드러나는 문장, 입력에 없는 큰 숫자를 쓴 문장, 다른 사람 말을 그대로 옮긴 문장(요약 줄, 문단, 인용 설명 모두),
 * 서버 사실이 받치지 않는 비교 말('전체 평균', '보통 사람') 문장, 가리킨 줄의 장면 사실과 어긋난 시간 간격·연달아·날짜·제안 말 문장(13판, [ReportSceneGuard])과 장면 날짜를 빼거나 지어낸 일정 문장(이슈 #226),
 * 참여자가 아닌 사람 이름 꼴 낱말을 쓴 문장, 서버 사실에 없는 횟수·개수·백분율을 쓴 문장, 대화가 없던 날을 쓴 문장(이슈 #217, [ReportGrounds.unbackedCountIn]).
 * 가리킨 줄은 절의 인용 줄과 line_ids이고(주요 장면 절 문단은 짝 인용 줄과 line_ids), 제목과 요약 줄은 이 응답의 모든 절이 가리킨 줄이다.
 * 그런 문장을 빼서 짧아진 문단은 하한보다 짧으면 문단째 뺀다. 제목이 비었거나 길이 밖이거나 그런 문장이면 서버 제목([FALLBACK_TITLE])으로 바꾼다.
 * 한 줄 판정이 길이 밖이거나 그런 문장이면 판정 없이 두고, 근거 칩은 길이 밖이거나 그런 칩만 하나씩 뺀다(칩도 숫자 검사를 문단처럼 한다).
 * 떨어지는 경우: 절이 빠지거나 겹침, 쓸 수 있는 요약 줄이 [MIN_SUMMARY_POINTS]개보다 적음, 절 문단이 두 개보다 적거나 짧음, 주요 장면 인용이 두 개보다 적음,
 * 숫자도 인용도 없는 절(내년 선물 받는 법 절 빼고, 칩의 숫자도 센다), 전체 길이가 범위 밖, 같은 문장 되풀이, 가림 표시.
 * 인용은 작가가 고른 본인 줄 번호로 서버가 글을 채우고, 보여 줄 수 없는 줄이면 뺀다. 같은 줄은 한 번만, 주요 장면은 [MAX_SCENES]개까지 싣는다.
 * 장면 절이 아닌 절의 문단은 [MAX_PARAGRAPHS]개까지만 싣는다.
 *
 * 7판부터는 보고서를 묶음([ReportSectionGroup])으로 나눠 쓴다. 묶음 응답은 [review]에 묶음을 넘겨 그 묶음의 절만 같은 규칙으로 검사하고,
 * 절 구성·길이·되풀이·가림 표시 검사도 묶음 안에서 한다(길이는 [ReportSectionGroup.length]). 제목과 요약 줄은 판결 절을 쓰는 묶음만 쓴다.
 * 기본 나누기([ReportGrouping.SECTION])는 절 하나에 묶음 하나라, 묶음 검사는 곧 절 하나 검사다.
 * 비어 있는 제목·요약 줄은 JSON에 싣지 않는다(판결 묶음이 아닌 묶음을 윤문에 넘길 때 빈 칸을 주지 않으려는 것이다).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ReportAnswer(
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) val title: String = "",
    @field:JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("summary_points") val summaryPoints: List<String> = emptyList(),
    val sections: List<ReportAnswerSection> = emptyList(),
) {
    /** 근거 [grounds]로 보고서 전체(여섯 절, 제목, 요약 줄)를 검사한 결과. */
    fun review(grounds: ReportGrounds): ReportCheck = reviewOf(grounds, ReportSectionKind.entries, true, TOTAL_LENGTH)

    /** 근거 [grounds]로 묶음 [group]의 응답을 검사한 결과. 그 묶음의 절만 싣고, 제목과 요약 줄은 판결 묶음일 때만 싣는다(아니면 빈 값). */
    fun review(grounds: ReportGrounds, group: ReportSectionGroup): ReportCheck = reviewOf(grounds, group.sections, group.writesHead, group.length)

    private fun reviewOf(grounds: ReportGrounds, kinds: List<ReportSectionKind>, withHead: Boolean, length: IntRange): ReportCheck {
        if (sections.map(ReportAnswerSection::key).sorted() != kinds.map(ReportSectionKind::key).sorted()) return ReportCheck.rejected("section_keys")
        val sentences = Sentences(grounds)
        val allRefs = sections.flatMap(ReportAnswerSection::refs).toSet()
        val points = if (withHead) pointsOf(sentences, allRefs) else emptyList()
        if (withHead && points.size < MIN_SUMMARY_POINTS) return ReportCheck.rejected("summary_points")
        val built = kinds.map { kind -> sectionOf(kind, grounds, sentences) }
        built.firstNotNullOfOrNull(SectionResult::problem)?.let { problem -> return ReportCheck.rejected(problem) }
        val title = if (withHead) titleOf(grounds, sentences, allRefs) else ""
        val report = RoastReport(title, points.joinToString(" "), built.map(SectionResult::section), points)
        return bodyProblem(report, length)?.let(ReportCheck::rejected) ?: ReportCheck.passed(report, sentences.dropped, sentences.reasons())
    }

    private fun pointsOf(sentences: Sentences, refs: Set<Int>): List<String> = summaryPoints.map { point -> sentences.clean(point, refs) }
        .filter { point -> point.isNotEmpty() && point.length <= MAX_SUMMARY_POINT_LENGTH && MARKERS.none(point::contains) }
        .distinct().take(MAX_SUMMARY_POINTS)

    /**
     * 일정 장면 줄 [scheduled](이슈 #232)이 이 응답과 그 검증 결과 [report](떨어졌으면 null)에서 어떻게 됐는지. 인용 글은 [quoteOf]로 찾는다. 로그에 사유 코드만 남길 때 쓴다.
     */
    fun scheduleOutcomeOf(scheduled: Collection<Int>, report: RoastReport?, quoteOf: (Int) -> String?): ScheduleSceneOutcome = ScheduleSceneOutcome.of(
        scheduled, sections.flatMap(ReportAnswerSection::refs).toSet(),
        report?.sections.orEmpty().flatMap(RoastReportSection::quotes).map(RoastReportQuote::text).toSet(), quoteOf,
    )

    /**
     * 윤문본이 원본 [original]의 짜임(절 순서와 key, 절마다 문단 수·근거 칩 수·인용 줄 번호·가리킨 줄 번호)을 그대로 지켰는지.
     * 윤문 호출(recap-report-polish)은 문장만 고쳐야 하므로, 짜임이 다르면 검증 전에 윤문본을 버린다.
     */
    fun keepsShapeOf(original: ReportAnswer): Boolean = shape() == original.shape()

    private fun shape(): List<String> = sections.map { section ->
        "${section.key}:${section.paragraphs.size}:${section.facts.size}:${section.quotes.map(ReportAnswerQuote::lineId)}:${section.lineIds}"
    }

    /** 작가 제목. 비었거나 길이 밖이거나, 빼야 할 문장이거나 상대 이름 꼴·가림 표시가 있으면 서버 제목이다. */
    private fun titleOf(grounds: ReportGrounds, sentences: Sentences, refs: Set<Int>): String {
        val written = title.trim()
        val usable = written.length in TITLE_LENGTH && sentences.isClean(written, refs) && grounds.partnerNameIn(written) == null && MARKERS.none(written::contains)
        return if (usable) written else FALLBACK_TITLE
    }

    private fun sectionOf(kind: ReportSectionKind, grounds: ReportGrounds, sentences: Sentences): SectionResult {
        val answer = sections.first { section -> section.key == kind.key }
        val refs = answer.refs()
        val paragraphs = answer.paragraphs.mapIndexed { index, paragraph ->
            paragraphOf(paragraph, sentences, if (kind == ReportSectionKind.SCENES) answer.refsOfScene(index) else refs)
        }
        val headline = answer.headline?.trim()?.takeIf { written -> written.isNotEmpty() && written.length <= MAX_HEADLINE_LENGTH && isUsableLine(written, sentences, refs) }
        val facts = answer.facts.map(String::trim).filter { fact -> fact.isNotEmpty() && fact.length <= MAX_FACT_LENGTH && isUsableLine(fact, sentences, refs) }
            .distinct().take(MAX_FACTS)
        val section = if (kind == ReportSectionKind.SCENES) {
            val scenes = paragraphs.mapIndexedNotNull { index, paragraph ->
                val chosen = answer.quotes.getOrNull(index)
                val quote = chosen?.let { picked -> quoteOf(picked, grounds, sentences, answer.refsOfScene(index)) }
                if (paragraph == null || quote == null) null else Scene(chosen.lineId, paragraph, quote)
            }.distinctBy(Scene::lineId).take(MAX_SCENES)
            RoastReportSection(kind.key, kind.heading, scenes.map(Scene::paragraph), scenes.map(Scene::quote), headline, facts)
        } else {
            val quotes = answer.quotes.distinctBy(ReportAnswerQuote::lineId).mapNotNull { quote -> quoteOf(quote, grounds, sentences, refs) }
            RoastReportSection(kind.key, kind.heading, paragraphs.filterNotNull().take(MAX_PARAGRAPHS), quotes, headline, facts)
        }
        return SectionResult(section, sectionProblem(kind, section))
    }

    /** 한 줄 판정·근거 칩으로 쓸 수 있는지. 빼야 할 문장(뺀 수로 센다)이거나 가림 표시가 있으면 쓰지 않는다. */
    private fun isUsableLine(line: String, sentences: Sentences, refs: Set<Int>): Boolean = MARKERS.none(line::contains) && sentences.clean(line, refs) == line

    /** 빼야 할 문장을 뺀 문단. 남은 게 없거나, 문장을 빼서 [MIN_PARAGRAPH_LENGTH]보다 짧아졌으면 null(문단째 뺀다)이다. */
    private fun paragraphOf(paragraph: String, sentences: Sentences, refs: Set<Int>): String? {
        val written = paragraph.trim()
        val cleaned = sentences.clean(written, refs)
        return when {
            cleaned.isEmpty() -> null
            cleaned != written && cleaned.length < MIN_PARAGRAPH_LENGTH -> null
            else -> cleaned
        }
    }

    private fun sectionProblem(kind: ReportSectionKind, section: RoastReportSection): String? = when {
        kind == ReportSectionKind.SCENES && section.quotes.size < MIN_SCENES -> "${kind.key}:quotes"
        section.paragraphs.size < MIN_PARAGRAPHS -> "${kind.key}:paragraphs"
        section.paragraphs.any { paragraph -> paragraph.length < MIN_PARAGRAPH_LENGTH } -> "${kind.key}:short_paragraph"
        kind.needsEvidence && section.quotes.isEmpty() && (section.paragraphs + section.facts).none(DIGIT::containsMatchIn) -> "${kind.key}:no_evidence"
        else -> null
    }

    private fun bodyProblem(report: RoastReport, length: IntRange): String? {
        val texts = listOf(report.title).filter(String::isNotEmpty) + report.summaryPoints +
            report.sections.flatMap { section -> listOfNotNull(section.headline) + section.paragraphs + section.quotes.mapNotNull(RoastReportQuote::note) }
        val sentences = texts.flatMap { text -> SENTENCE_END.split(text) }.map(String::trim).filter { sentence -> sentence.length >= MIN_REPEAT_LENGTH }
        return when {
            report.length() !in length -> "total_length"
            sentences.size != sentences.toSet().size -> "repeat"
            texts.any { text -> MARKERS.any(text::contains) } -> "marker"
            else -> null
        }
    }

    private fun quoteOf(quote: ReportAnswerQuote, grounds: ReportGrounds, sentences: Sentences, refs: Set<Int>): RoastReportQuote? {
        val lineId = quote.lineId ?: return null
        val text = grounds.quoteOf(lineId) ?: return null
        val note = quote.note?.trim()?.takeIf { note -> note.isNotEmpty() && note.length <= MAX_NOTE_LENGTH && sentences.isClean(note, refs) }
        return RoastReportQuote(text, note, RoastReportQuote.SELF_SPEAKER, grounds.sentAtOf(lineId)?.format(SENT_AT))
    }

    /**
     * 문장 단위 거르개. 빼야 할 문장(민감한 사정, 입력에 없는 큰 숫자, 다른 사람 말 옮김, 상대 이름 꼴 낱말, 받치지 않는 비교 말, 장면 사실과 어긋난 말)을 빼고
     * 뺀 수를 사유별로 센다(로그용, 문장 원문은 남기지 않는다).
     */
    private class Sentences(private val grounds: ReportGrounds) {
        private val counts = mutableMapOf<String, Int>()

        val dropped: Int
            get() = counts.values.sum()

        fun reasons(): Map<String, Int> = counts.toSortedMap()

        /** [text]에서 빼야 할 문장을 뺀 글. 장면 검사는 줄 [refs]를 가리킨 것으로 본다. */
        fun clean(text: String, refs: Set<Int>): String {
            val all = SENTENCE_END.split(text.trim()).filter(String::isNotBlank)
            val kept = all.filter { sentence -> problemIn(sentence, refs)?.also { reason -> counts.merge(reason, 1, Int::plus) } == null }
            return kept.joinToString(" ").trim()
        }

        fun isClean(sentence: String, refs: Set<Int>): Boolean = problemIn(sentence, refs) == null

        private fun problemIn(sentence: String, refs: Set<Int>): String? {
            val guard = ReportSceneGuard(grounds, refs)
            return when {
                SensitiveText.revealsInSentence(sentence) -> SENSITIVE
                INPUT_FIELD.containsMatchIn(sentence) -> INPUT_FIELD_NAME
                ClockGapClaim.misstatedIn(sentence) -> CLOCK_GAP
                grounds.partnerCopyIn(guard.withoutSceneDates(sentence)) != null -> PARTNER_COPY
                grounds.partnerNameIn(sentence) != null -> PARTNER_NAME
                grounds.unbackedComparisonIn(sentence) != null -> COMPARISON
                else -> guard.problemIn(sentence) ?: numberProblemIn(ReportSceneGuard.withoutGaps(sentence))
            }
        }

        private fun numberProblemIn(sentence: String): String? = when {
            grounds.inventedNumberIn(sentence) != null -> NUMBER
            grounds.unbackedCountIn(sentence) != null -> COUNT
            else -> null
        }
    }

    private class Scene(val lineId: Int?, val paragraph: String, val quote: RoastReportQuote)

    private class SectionResult(val section: RoastReportSection, val problem: String?)

    companion object {
        private const val SENSITIVE = "sensitive"
        private const val PARTNER_COPY = "partner_copy"
        private const val PARTNER_NAME = "partner_name"
        private const val COMPARISON = "comparison"
        private const val NUMBER = "number"
        private const val COUNT = "count"
        private const val INPUT_FIELD_NAME = "input_field"
        private const val CLOCK_GAP = "clock_gap"

        /** 작가 입력의 필드 이름(`low_confidence`)이나 JSON 값(`true`·`false`·`null`). 생각 수준을 낮추자 문장에 그대로 옮겨 쓴 일이 있었다(#226). */
        private val INPUT_FIELD = Regex("[A-Za-z]+_[A-Za-z_]+|(?<![A-Za-z])(?:true|false|null)(?![A-Za-z])")

        /** 작가 제목을 쓸 수 없을 때 붙이는 서버 제목. */
        const val FALLBACK_TITLE = "산타 분석관의 착한 짓·나쁜 짓 판결문"

        /** 주요 장면 인용 하한. 보고서를 부르기 전 재료 확인([RoastBrief.hasReportMaterial])도 이 수를 쓴다. */
        const val MIN_SCENES = 2

        /** 주요 장면 인용 상한. 프롬프트가 2~4개를 쓰게 한다. */
        const val MAX_SCENES = 4
        private val TITLE_LENGTH = 4..40

        /** 요약 줄 수. 프롬프트는 세 줄을 쓰게 하고, 문장을 빼서 두 줄만 남아도 싣는다. */
        private const val MIN_SUMMARY_POINTS = 2
        private const val MAX_SUMMARY_POINTS = 3

        /** 요약 줄·한 줄 판정·근거 칩 길이 상한. 프롬프트(70자, 30자, 24자)보다 조금 넉넉히 둔다. */
        private const val MAX_SUMMARY_POINT_LENGTH = 80
        private const val MAX_HEADLINE_LENGTH = 36
        private const val MAX_FACT_LENGTH = 30
        private const val MAX_FACTS = 4

        /** 제목·요약·한 줄 판정·근거 칩·문단을 더한 글자 수 범위. 프롬프트 목표(3,000~5,000자, 자료가 적으면 2,000~3,000자)보다 넉넉히 둔다. */
        private val TOTAL_LENGTH = 2000..7000
        private const val MIN_PARAGRAPHS = 2
        private const val MAX_PARAGRAPHS = 4
        private const val MIN_PARAGRAPH_LENGTH = 80
        private const val MAX_NOTE_LENGTH = 40

        /** 인용 줄을 보낸 한국 시각 표시 꼴([RoastReportQuote.sentAt]). */
        private val SENT_AT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        /** 되풀이로 보는 문장 길이 하한. 묶음을 합칠 때([RoastReport.mergedWith])도 같은 기준으로 겹친 문장을 뺀다. */
        internal const val MIN_REPEAT_LENGTH = 10
        private val DIGIT = Regex("\\d")

        /** 문장 경계. 묶음을 합칠 때([RoastReport.mergedWith])도 쓴다. */
        internal val SENTENCE_END = Regex("(?<=[.!?])\\s+")

        /** 작가 입력의 가림·화자 표시. 보고서에 옮기면 떨어진다. */
        private val MARKERS = listOf("[다른 사람]", "[본인]", QuoteText.NAME_MASK)
    }
}
