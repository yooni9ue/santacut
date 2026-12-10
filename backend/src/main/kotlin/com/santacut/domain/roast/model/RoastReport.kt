package com.santacut.domain.roast.model

import tools.jackson.databind.ObjectMapper

/**
 * 검증을 통과해 저장하는 리캡 장문 보고서([com.santacut.domain.roast.model.Roast.reportJson]). 작가 프롬프트와 따로 도는 recap-report 호출이 쓴다.
 * 3판까지 저장한 보고서에는 [summaryPoints]와 절의 한 줄 판정·근거 칩이 없다(읽을 때 빈 값이다).
 *
 * @property title 보고서 제목
 * @property summary 요약 단락. 4판부터는 [summaryPoints]를 이어 붙인 글이다(예전 API의 lead를 그대로 채운다).
 * @property sections 절 목록([ReportSectionKind] 순서)
 * @property summaryPoints 분석 요약 줄(4판부터 세 줄). 3판까지는 비었다.
 */
data class RoastReport(val title: String, val summary: String, val sections: List<RoastReportSection>, val summaryPoints: List<String> = emptyList()) {
    /** 제목·요약·절(한 줄 판정, 근거 칩, 문단) 글자 수 합(공백 포함). 길이 검사와 로그에 쓴다. */
    fun length(): Int = title.length + summary.length + sections.sumOf { section ->
        (section.headline?.length ?: 0) + section.facts.sumOf(String::length) + section.paragraphs.sumOf(String::length)
    }

    fun toJson(objectMapper: ObjectMapper): String = objectMapper.writeValueAsString(this)

    /**
     * 절 [REPEATED_SECTIONS]개 이상(한 줄 판정, 칩, 문단, 인용 설명)에 되풀이된 두 자리 이상 숫자(13판, 로그용). 오너 지적: 여섯 절이 같은 숫자 넷(협력·공감·ㄱㄱ·물음표)을
     * 되풀이했다. 절을 따로 쓰므로 떨어뜨리지 않고 로그로만 잰다.
     */
    fun repeatedNumbers(): List<String> = sections
        .flatMap { section -> (section.texts() + section.facts).flatMap(ReportGrounds::numbersIn).filter { number -> number.length >= MIN_COUNTED_DIGITS }.distinct() }
        .groupingBy { number -> number }.eachCount().filterValues { count -> count >= REPEATED_SECTIONS }.keys.sorted()

    /**
     * 이 보고서(먼저 저장한 묶음들)에 새로 끝난 묶음 [part]를 합친 보고서. 절은 [ReportSectionKind] 순서로 놓고, 제목과 요약은 [part]에 있을 때만 바꾼다.
     * 묶음을 따로 쓰므로 묶음끼리 같은 문장이나 같은 인용이 겹칠 수 있다. 이미 보이는 글을 바꾸지 않도록 [part] 쪽에서 겹친 문장만 빼고(떨어뜨리지 않는다),
     * 문장을 빼서 빈 문단은 문단째, 겹친 인용은 인용만 뺀다(주요 장면 절은 장면 문단과 인용을 함께 뺀다). 겹친 한 줄 판정은 판정 없이 둔다.
     */
    fun mergedWith(part: RoastReport): RoastReport {
        val seen = (listOf(title) + summaryPoints + sections.flatMap(RoastReportSection::texts)).flatMap(::sentencesOf).toMutableSet()
        val seenQuotes = sections.flatMap { section -> section.quotes.map(RoastReportQuote::text) }.toMutableSet()
        val points = part.summaryPoints.filter { point -> sentencesOf(point).none(seen::contains) }.onEach { point -> seen += sentencesOf(point) }
        val added = part.sections.map { section -> section.withoutRepeats(seen, seenQuotes) }
        val merged = (sections.filterNot { section -> added.any { new -> new.key == section.key } } + added).sortedBy { section -> orderOf(section.key) }
        return if (part.title.isEmpty()) copy(sections = merged) else RoastReport(part.title, points.joinToString(" "), merged, points)
    }

    companion object {
        /** 되풀이로 로그에 남기는 절 수 하한. */
        private const val REPEATED_SECTIONS = 4

        /** 되풀이를 세는 숫자 자릿수 하한(셈말·순번 같은 한 자리 수는 세지 않는다). */
        private const val MIN_COUNTED_DIGITS = 2

        /** 합칠 때 되풀이로 보는 문장들(되풀이 검사와 같은 경계·길이 하한). */
        private fun sentencesOf(text: String): List<String> =
            ReportAnswer.SENTENCE_END.split(text).map(String::trim).filter { sentence -> sentence.length >= ReportAnswer.MIN_REPEAT_LENGTH }

        /** 절 순서. 지금 절 목록에 없는 key(옛 보고서)는 뒤에 둔다. */
        private fun orderOf(key: String): Int = ReportSectionKind.ofKey(key)?.ordinal ?: ReportSectionKind.entries.size

        /** 이미 본 문장 [seen]과 인용 글 [seenQuotes]에 겹친 것을 뺀 절. 남긴 문장과 인용은 [seen]·[seenQuotes]에 더한다. */
        private fun RoastReportSection.withoutRepeats(seen: MutableSet<String>, seenQuotes: MutableSet<String>): RoastReportSection {
            val scenes = key == ReportSectionKind.SCENES.key
            val pairs = if (scenes) paragraphs.zip(quotes).filter { (_, quote) -> quote.text !in seenQuotes } else paragraphs.map { paragraph -> paragraph to null }
            val kept = pairs.map { (paragraph, quote) -> cleaned(paragraph, seen) to quote }.filter { (text, _) -> text.isNotEmpty() }
            val keptQuotes = if (scenes) kept.mapNotNull { (_, quote) -> quote } else quotes.filter { quote -> quote.text !in seenQuotes }
            seenQuotes += keptQuotes.map(RoastReportQuote::text)
            val keptHeadline = headline?.takeIf { line -> sentencesOf(line).none(seen::contains) }
            (listOfNotNull(keptHeadline) + keptQuotes.mapNotNull(RoastReportQuote::note)).forEach { text -> seen += sentencesOf(text) }
            return copy(paragraphs = kept.map { (text, _) -> text }, quotes = keptQuotes, headline = keptHeadline)
        }

        /** [paragraph]에서 [seen]에 있는 문장을 뺀 글. 남긴 문장은 [seen]에 더한다. */
        private fun cleaned(paragraph: String, seen: MutableSet<String>): String {
            val kept = ReportAnswer.SENTENCE_END.split(paragraph.trim()).filter(String::isNotBlank).filter { sentence ->
                val trimmed = sentence.trim()
                trimmed.length < ReportAnswer.MIN_REPEAT_LENGTH || seen.add(trimmed)
            }
            return kept.joinToString(" ").trim()
        }

        /** 저장한 JSON [json]을 읽는다. 없거나 읽지 못하면 null이다(카드로 대신 보여 준다). */
        fun read(json: String?, objectMapper: ObjectMapper): RoastReport? = json?.let { text ->
            try {
                objectMapper.readValue(text, RoastReport::class.java)
            } catch (exception: RuntimeException) {
                null
            }
        }
    }
}
