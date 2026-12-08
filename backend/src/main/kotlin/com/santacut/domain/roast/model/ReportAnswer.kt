package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

/**
 * 장문 보고서 작가(recap-report 프롬프트) 응답. [review]가 서버 규칙으로 검사해 저장할 보고서([RoastReport])를 만든다.
 * 검사에 떨어지면 보고서 없이 두고(프론트는 카드로 보여 준다) 떨어진 사유만 로그에 남긴다. 고쳐 쓰기 호출은 하지 않는다.
 * 보고서는 얇은 카드 내용을 채우려는 것이라 되도록 살린다. 문장 하나의 문제는 그 문장만 빼고, 빼고 나서 절이 하한을 못 채울 때만 떨어뜨린다.
 *
 * 문장만 빼는 경우: 건강·돈 사정이 드러나는 문장, 입력에 없는 큰 숫자를 쓴 문장, 다른 사람 말을 그대로 옮긴 문장(요약, 문단, 인용 설명 모두).
 * 그런 문장을 빼서 짧아진 문단은 하한보다 짧으면 문단째 뺀다. 제목이 비었거나 길이 밖이거나 그런 문장이면 서버 제목([FALLBACK_TITLE])으로 바꾼다.
 * 떨어지는 경우: 절이 빠지거나 겹침, 요약 길이가 범위 밖, 절 문단이 두 개보다 적거나 짧음, 주요 장면 인용이 두 개보다 적음,
 * 숫자도 인용도 없는 절(권고 절 빼고), 전체 길이가 범위 밖, 같은 문장 되풀이, 상대 이름 꼴 낱말, 가림 표시.
 * 인용은 작가가 고른 본인 줄 번호로 서버가 글을 채우고, 보여 줄 수 없는 줄이면 뺀다. 같은 줄은 한 번만, 주요 장면은 [MAX_SCENES]개까지 싣는다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ReportAnswer(val title: String = "", val summary: String = "", val sections: List<ReportAnswerSection> = emptyList()) {
    /** 근거 [grounds]로 검사한 결과. */
    fun review(grounds: ReportGrounds): ReportCheck {
        if (sections.map(ReportAnswerSection::key).sorted() != ReportSectionKind.keys().sorted()) return ReportCheck.rejected("section_keys")
        val sentences = Sentences(grounds)
        val cleanSummary = sentences.clean(summary)
        if (cleanSummary.length !in SUMMARY_LENGTH) return ReportCheck.rejected("summary_length")
        val built = ReportSectionKind.entries.map { kind -> sectionOf(kind, grounds, sentences) }
        built.firstNotNullOfOrNull(SectionResult::problem)?.let { problem -> return ReportCheck.rejected(problem) }
        val report = RoastReport(titleOf(grounds, sentences), cleanSummary, built.map(SectionResult::section))
        return bodyProblem(report, grounds)?.let(ReportCheck::rejected) ?: ReportCheck.passed(report, sentences.dropped)
    }

    /** 작가 제목. 비었거나 길이 밖이거나, 빼야 할 문장이거나 상대 이름 꼴·가림 표시가 있으면 서버 제목이다. */
    private fun titleOf(grounds: ReportGrounds, sentences: Sentences): String {
        val written = title.trim()
        val usable = written.length in TITLE_LENGTH && sentences.isClean(written) && grounds.partnerNameIn(written) == null && MARKERS.none(written::contains)
        return if (usable) written else FALLBACK_TITLE
    }

    private fun sectionOf(kind: ReportSectionKind, grounds: ReportGrounds, sentences: Sentences): SectionResult {
        val answer = sections.first { section -> section.key == kind.key }
        val paragraphs = answer.paragraphs.map { paragraph -> paragraphOf(paragraph, sentences) }
        val section = if (kind == ReportSectionKind.SCENES) {
            val scenes = paragraphs.mapIndexedNotNull { index, paragraph ->
                val chosen = answer.quotes.getOrNull(index)
                val quote = chosen?.let { picked -> quoteOf(picked, grounds, sentences) }
                if (paragraph == null || quote == null) null else Scene(chosen.lineId, paragraph, quote)
            }.distinctBy(Scene::lineId).take(MAX_SCENES)
            RoastReportSection(kind.key, kind.heading, scenes.map(Scene::paragraph), scenes.map(Scene::quote))
        } else {
            val quotes = answer.quotes.distinctBy(ReportAnswerQuote::lineId).mapNotNull { quote -> quoteOf(quote, grounds, sentences) }
            RoastReportSection(kind.key, kind.heading, paragraphs.filterNotNull(), quotes)
        }
        return SectionResult(section, sectionProblem(kind, section))
    }

    /** 빼야 할 문장을 뺀 문단. 남은 게 없거나, 문장을 빼서 [MIN_PARAGRAPH_LENGTH]보다 짧아졌으면 null(문단째 뺀다)이다. */
    private fun paragraphOf(paragraph: String, sentences: Sentences): String? {
        val written = paragraph.trim()
        val cleaned = sentences.clean(written)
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
            else -> null
        }
    }

    private fun quoteOf(quote: ReportAnswerQuote, grounds: ReportGrounds, sentences: Sentences): RoastReportQuote? {
        val text = quote.lineId?.let(grounds.quoteOf) ?: return null
        return RoastReportQuote(text, quote.note?.trim()?.takeIf { note -> note.isNotEmpty() && note.length <= MAX_NOTE_LENGTH && sentences.isClean(note) })
    }

    /** 문장 단위 거르개. 빼야 할 문장(민감한 사정, 입력에 없는 큰 숫자, 다른 사람 말 옮김)을 빼고 뺀 수를 센다. */
    private class Sentences(private val grounds: ReportGrounds) {
        var dropped: Int = 0
            private set

        /** [text]에서 빼야 할 문장을 뺀 글. */
        fun clean(text: String): String {
            val all = SENTENCE_END.split(text.trim()).filter(String::isNotBlank)
            val kept = all.filter(::isClean)
            dropped += all.size - kept.size
            return kept.joinToString(" ").trim()
        }

        fun isClean(sentence: String): Boolean =
            !SensitiveText.revealsInSentence(sentence) && grounds.inventedNumberIn(sentence) == null && grounds.partnerCopyIn(sentence) == null
    }

    private class Scene(val lineId: Int?, val paragraph: String, val quote: RoastReportQuote)

    private class SectionResult(val section: RoastReportSection, val problem: String?)

    companion object {
        /** 작가 제목을 쓸 수 없을 때 붙이는 서버 제목. */
        const val FALLBACK_TITLE = "산타 감사팀 연말 대화 감사 보고서"

        /** 주요 장면 인용 하한. 보고서를 부르기 전 재료 확인([RoastBrief.hasReportMaterial])도 이 수를 쓴다. */
        const val MIN_SCENES = 2

        /** 주요 장면 인용 상한. 프롬프트가 2~4개를 쓰게 한다. */
        const val MAX_SCENES = 4
        private val TITLE_LENGTH = 4..40
        private val SUMMARY_LENGTH = 80..500

        /** 제목·요약·문단을 더한 글자 수 범위. 프롬프트 목표(2,500~4,000자, 자료가 적으면 짧게)보다 넉넉히 둔다. 하한은 말수 적은 대화도 지어내지 않고 채울 수 있게 낮췄다. */
        private val TOTAL_LENGTH = 1500..6500
        private const val MIN_PARAGRAPHS = 2
        private const val MIN_PARAGRAPH_LENGTH = 60
        private const val MAX_NOTE_LENGTH = 40
        private const val MIN_REPEAT_LENGTH = 10
        private val DIGIT = Regex("\\d")
        private val SENTENCE_END = Regex("(?<=[.!?])\\s+")

        /** 작가 입력의 가림·화자 표시. 보고서에 옮기면 떨어진다. */
        private val MARKERS = listOf("[다른 사람]", "[본인]", QuoteText.NAME_MASK)
    }
}
