package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

/**
 * 장문 보고서 작가(recap-report 프롬프트) 응답. [review]가 서버 규칙으로 검사해 저장할 보고서([RoastReport])를 만든다.
 * 검사에 떨어지면 보고서 없이 두고(프론트는 카드로 보여 준다) 떨어진 사유만 로그에 남긴다. 고쳐 쓰기 호출은 하지 않는다.
 *
 * 떨어지는 경우: 제목·요약 길이가 범위 밖, 절이 빠지거나 겹침, 절 문단이 두 개보다 적거나 짧음, 주요 장면 인용이 두 개보다 적음,
 * 숫자도 인용도 없는 절(권고 절 빼고), 전체 길이가 범위 밖, 같은 문장 되풀이, 상대 이름 꼴 낱말, 가림 표시, 입력에 없는 큰 숫자.
 * 건강·돈 사정이 드러나는 문장은 떨어뜨리지 않고 그 문장만 뺀다. 인용은 작가가 고른 본인 줄 번호로 서버가 글을 채우고, 보여 줄 수 없는 줄이면 뺀다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ReportAnswer(val title: String = "", val summary: String = "", val sections: List<ReportAnswerSection> = emptyList()) {
    /** 근거 [grounds]로 검사한 결과. */
    fun review(grounds: ReportGrounds): ReportCheck {
        val head = headProblem()
        if (head != null) return ReportCheck.rejected(head)
        val built = ReportSectionKind.entries.map { kind -> sectionOf(kind, grounds) }
        built.firstNotNullOfOrNull(SectionResult::problem)?.let { problem -> return ReportCheck.rejected(problem) }
        val report = RoastReport(title.trim(), summary.trim(), built.mapNotNull(SectionResult::section))
        return bodyProblem(report, grounds)?.let(ReportCheck::rejected) ?: ReportCheck.passed(report)
    }

    private fun headProblem(): String? = when {
        title.trim().length !in TITLE_LENGTH -> "title_length"
        summary.trim().length !in SUMMARY_LENGTH -> "summary_length"
        sections.map(ReportAnswerSection::key).sorted() != ReportSectionKind.keys().sorted() -> "section_keys"
        else -> null
    }

    private fun sectionOf(kind: ReportSectionKind, grounds: ReportGrounds): SectionResult {
        val answer = sections.first { section -> section.key == kind.key }
        val pairs = answer.paragraphs.mapIndexed { index, paragraph -> safe(paragraph) to answer.quotes.getOrNull(index)?.let { quote -> quoteOf(quote, grounds) } }
        val kept = if (kind == ReportSectionKind.SCENES) pairs.filter { (paragraph, quote) -> paragraph.isNotEmpty() && quote != null } else pairs.filter { (paragraph) -> paragraph.isNotEmpty() }
        val quotes = if (kind == ReportSectionKind.SCENES) kept.mapNotNull { (_, quote) -> quote } else answer.quotes.mapNotNull { quote -> quoteOf(quote, grounds) }
        val section = RoastReportSection(kind.key, kind.heading, kept.map { (paragraph) -> paragraph }, quotes)
        return SectionResult(section, sectionProblem(kind, section))
    }

    private fun sectionProblem(kind: ReportSectionKind, section: RoastReportSection): String? = when {
        kind == ReportSectionKind.SCENES && section.quotes.size < MIN_SCENES -> "${kind.key}:quotes"
        section.paragraphs.size < MIN_PARAGRAPHS -> "${kind.key}:paragraphs"
        section.paragraphs.any { paragraph -> paragraph.length < MIN_PARAGRAPH_LENGTH } -> "${kind.key}:short_paragraph"
        kind.needsEvidence && section.quotes.isEmpty() && section.paragraphs.none(DIGIT::containsMatchIn) -> "${kind.key}:no_evidence"
        else -> null
    }

    private fun bodyProblem(report: RoastReport, grounds: ReportGrounds): String? {
        val texts = listOf(report.title, report.summary) + report.sections.flatMap { section -> section.paragraphs + section.quotes.mapNotNull(RoastReportQuote::note) }
        val sentences = texts.flatMap { text -> SENTENCE_END.split(text) }.map(String::trim).filter { sentence -> sentence.length >= MIN_REPEAT_LENGTH }
        return when {
            report.length() !in TOTAL_LENGTH -> "total_length"
            sentences.size != sentences.toSet().size -> "repeat"
            texts.any { text -> MARKERS.any(text::contains) } -> "marker"
            texts.any { text -> grounds.partnerNameIn(text) != null } -> "partner_name"
            else -> texts.firstNotNullOfOrNull(grounds::inventedNumberIn)?.let { number -> "number:$number" }
        }
    }

    /** 문단에서 건강·돈 사정이 드러나는 문장을 뺀 글. */
    private fun safe(paragraph: String): String =
        SENTENCE_END.split(paragraph.trim()).filterNot(SensitiveText::revealsInSentence).joinToString(" ").trim()

    private fun quoteOf(quote: ReportAnswerQuote, grounds: ReportGrounds): RoastReportQuote? {
        val text = quote.lineId?.let(grounds.quoteOf) ?: return null
        return RoastReportQuote(text, quote.note?.trim()?.takeIf { note -> note.isNotEmpty() && note.length <= MAX_NOTE_LENGTH && !SensitiveText.revealsInSentence(note) })
    }

    private class SectionResult(val section: RoastReportSection?, val problem: String?)

    companion object {
        private val TITLE_LENGTH = 4..40
        private val SUMMARY_LENGTH = 80..500

        /** 제목·요약·문단을 더한 글자 수 범위. 프롬프트 목표(2,500~4,000자)보다 넉넉히 둔다. */
        private val TOTAL_LENGTH = 2000..6500
        private const val MIN_PARAGRAPHS = 2
        private const val MIN_PARAGRAPH_LENGTH = 60
        private const val MIN_SCENES = 2
        private const val MAX_NOTE_LENGTH = 40
        private const val MIN_REPEAT_LENGTH = 10
        private val DIGIT = Regex("\\d")
        private val SENTENCE_END = Regex("(?<=[.!?])\\s+")

        /** 작가 입력의 가림·화자 표시. 보고서에 옮기면 떨어진다. */
        private val MARKERS = listOf("[다른 사람]", "[본인]", QuoteText.NAME_MASK)
    }
}
