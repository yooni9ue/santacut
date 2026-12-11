package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.ScoringMessage
import com.santacut.domain.dossier.model.DossierAct
import com.santacut.domain.dossier.model.PhraseEntry
import com.santacut.domain.dossier.model.TextForms
import java.time.Duration

/**
 * 작가에게 보낼 본인 말풍선 줄 목록. 상대 말풍선은 넣지 않는다.
 */
class RoastLines(private val values: List<RoastLine>) {
    fun size(): Int = values.size

    /**
     * 막마다 [charsPerAct]자 안으로 줄인 목록. 막 안에서 최근 줄부터 담고 같은 본문은 한 번만 담는다(되풀이한 버릇은 사실 목록이 센다).
     * 앞세울 줄 [priority](훅 표시 붙은 줄, 13차) 가운데 빠진 줄은 막마다 [charsPerAct]의 [PRIORITY_SHARE]만큼 더 담는다(최근 것부터). 줄 순서는 원래 순번이다.
     */
    fun trimmed(charsPerAct: Int, priority: Set<Int> = emptySet()): RoastLines = RoastLines(
        DossierAct.entries.flatMap { act ->
            val recent = recentWithin(act, charsPerAct) { true }
            val taken = recent.map(RoastLine::number).toSet()
            val texts = recent.map(RoastLine::text).toSet()
            val extra = recentWithin(act, (charsPerAct * PRIORITY_SHARE).toInt()) { line -> line.number in priority && line.number !in taken && line.text !in texts }
            (recent + extra).sortedBy(RoastLine::number)
        },
    )

    /**
     * 이 목록에 [from]의 줄 번호 [numbers] 줄을 더한 목록(이미 있으면 그대로, 줄 순서는 원래 순번). 글자 수로 줄여도 빠지면 안 되는 일정 장면 줄(이슈 #232)을 되살릴 때 쓴다.
     */
    fun withLinesOf(from: RoastLines, numbers: Collection<Int>): RoastLines {
        val kept = numbers().toSet()
        return RoastLines((values + from.values.filter { line -> line.number in numbers && line.number !in kept }).sortedBy(RoastLine::number))
    }

    /** 줄 번호 전체. 앞뒤 창([LineContexts])을 만들 줄을 고를 때 쓴다. */
    fun numbers(): Set<Int> = values.map(RoastLine::number).toSet()

    /** 줄 본문 전체(가린 뒤). 지어낸 낱말을 볼 때 대화 근거로 쓴다. */
    fun texts(): List<String> = values.map(RoastLine::text)

    /** 가린 원래 낱말과 이름 줄기 전체(차단 목록). */
    fun blockedWords(): BlockedWords = BlockedWords(values.flatMap { line -> line.masked + line.names })

    /** 말풍선 표시에서 ○○로 가릴 낱말 전체([RoastLine.quoteWords]). */
    fun quoteWords(): List<String> = values.flatMap(RoastLine::quoteWords)

    /** 이름 패턴 [names]로 가린 줄마다의 말풍선 표시. */
    fun quotes(names: MaskPattern?): LineQuotes = LineQuotes(values.map { line -> line.quoteBy(names) })

    /**
     * 입버릇 [entry]의 표면형 가운데 본인 말풍선에 가장 많이 나온 꼴. 횟수가 같으면 사전 대표 표기, 그다음 사전 순서다. 한 번도 나오지 않았으면 null이다.
     */
    fun mostFrequentForm(entry: PhraseEntry): String? = entry.forms.toList().sortedBy { form -> form != entry.display }
        .map { form -> form to values.sumOf { line -> TextForms(listOf(form)).countIn(line.text, entry.wholeWord) } }
        .filter { (_, count) -> count > 0 }
        .maxByOrNull { (_, count) -> count }?.first

    /** 어느 줄 본문에 [text]가 글자 그대로 있는지. */
    fun containsText(text: String): Boolean = values.any { line -> text in line.text }

    /** [word]가 어느 줄에 낱말째로 있는지. 줄의 한글 낱말이 [word]와 같거나 [word] 뒤에 조사([particles] 가운데 하나)만 붙은 꼴이면 참이다. */
    fun containsWord(word: String, particles: List<String>): Boolean = values.any { line ->
        HANGUL_WORD.findAll(line.text).any { match -> match.value == word || (match.value.startsWith(word) && match.value.removePrefix(word) in particles) }
    }

    /** [words]가 모두 같은 날 보낸 줄들에 낱말째로(뒤에 조사 [particles]만 붙은 꼴 포함) 나오는 날이 있는지(13차, 산타의 한마디가 다른 날 장면을 엮지 않게 한다). */
    fun sameDayHas(words: List<String>, particles: List<String>): Boolean = values.groupBy(RoastLine::sentDate).values.any { day ->
        val tokens = day.flatMap { line -> HANGUL_WORD.findAll(line.text).map { match -> match.value }.toList() }
        words.all { word -> tokens.any { token -> token == word || (token.startsWith(word) && token.removePrefix(word) in particles) } }
    }

    /** [words]가 모두 한 줄에 낱말째로(뒤에 조사 [particles]만 붙은 꼴 포함) 함께 있는 줄이 있는지. */
    fun sameLineHas(words: List<String>, particles: List<String>): Boolean = values.any { line ->
        val tokens = HANGUL_WORD.findAll(line.text).map { match -> match.value }.toList()
        words.all { word -> tokens.any { token -> token == word || (token.startsWith(word) && token.removePrefix(word) in particles) } }
    }

    /** [text]가 어느 줄 본문에 띄어쓰기를 빼고 그대로 있는지. 로그 사유에서 본인 말을 가릴 때 쓴다. */
    fun containsBare(text: String): Boolean {
        val bare = text.replace(WHITESPACE, "")
        return bare.isNotEmpty() && values.any { line -> bare in line.text.replace(WHITESPACE, "") }
    }

    /** [text]에서 [length]자 이상 이어져 어느 줄 본문에 그대로 있는 첫 구간([length]자). 공백만 있는 구간은 보지 않는다. 없으면 null이다. */
    fun sharedRun(text: String, length: Int): String? {
        if (text.length < length) return null
        val joined = values.joinToString(LINE_BREAK, transform = RoastLine::text)
        return text.windowed(length).firstOrNull { window -> window.isNotBlank() && window in joined }
    }

    /**
     * 한글·자모만 남긴 [bare]에서 [length]자 이상 이어져 어느 줄 본문(한글·자모만 남긴 꼴)에 그대로 있는 첫 구간. 띄어쓰기·부호를 바꿔 옮긴 말풍선도 찾는다.
     * 없으면 null이다.
     */
    fun sharedBareRun(bare: String, length: Int): String? {
        if (bare.length < length) return null
        val joined = values.joinToString(LINE_BREAK) { line -> NOT_HANGUL.replace(line.text, "") }
        return bare.windowed(length).firstOrNull { window -> window in joined }
    }

    /** 막마다 나눈 작가 입력. 줄이 없는 막도 빈 목록으로 넣는다. */
    fun toActs(): List<RoastTranscriptAct> = DossierAct.entries.mapIndexed { index, act ->
        RoastTranscriptAct(index + 1, act.monthsText(), values.filter { line -> line.act() == act }.map(RoastLine::toInputLine))
    }

    private fun recentWithin(act: DossierAct, budget: Int, accepts: (RoastLine) -> Boolean): List<RoastLine> {
        val recent = values.filter { line -> line.act() == act && accepts(line) }.sortedByDescending(RoastLine::number).distinctBy(RoastLine::text)
        val totals = recent.runningFold(0) { total, line -> total + line.inputLength() }.drop(1)
        return recent.filterIndexed { index, _ -> totals[index] <= budget }.sortedBy(RoastLine::number)
    }

    companion object {
        private val WHITESPACE = Regex("\\s+")
        private val HANGUL_WORD = Regex("[가-힣]+")
        val EMPTY = RoastLines(emptyList())
        private const val LINE_BREAK = "\n"
        private val NOT_HANGUL = Regex("[^가-힣ㄱ-ㅎㅏ-ㅣ]")

        /** 본인 말풍선끼리 이 간격 안이면 연달아 보낸 묶음이다. 조서 집계(연달아 보내기)와 같은 기준이다. */
        private val BURST_GAP: Duration = Duration.ofMinutes(3)

        /** 훅 표시 붙은 줄을 막마다 더 담는 몫(막 글자 수 상한에 대한 비율, 13차). 입력이 막마다 약 천 자 늘어난다. */
        private const val PRIORITY_SHARE = 0.5

        /**
         * 메시지 [messages] 가운데 본인 글 메시지만 순번을 매겨 가린다. 빈 본문과 건강·약·돈 사정이 드러나는 본문([SensitiveText])은 순번만 쓰고 넣지 않는다
         * (공유 덱 말풍선으로 고를 수 없게 한다, 15차).
         * 앞이나 뒤 메시지가 [BURST_GAP] 안에 보낸 본인 메시지면(조서의 연달아 보내기와 같은 기준) 그 줄은 연달아 보낸 묶음 안이다.
         * 두 번 가린다. 처음에 호칭·부르는 말에서 이름 줄기를 모으고, 그 줄기와 참여자 이름 [participants]가 어느 줄에 나와도 가린다.
         */
        fun of(messages: List<ScoringMessage>, rules: RoastRules, participants: ParticipantNames = ParticipantNames.EMPTY): RoastLines {
            val first = messages.indices.filter { index -> messages[index].isSelf() && !messages[index].isPlaceholder() }
                .mapIndexedNotNull { number, index ->
                    RoastLine.of(number + 1, messages[index], rules, inBurst(messages, index)).takeUnless { SensitiveText.reveals(messages[index].normalizedText()) }
                }
            val pattern = rules.namePattern(first.flatMap(RoastLine::names) + participants.toList()) ?: return RoastLines(first)
            return RoastLines(first.map { line -> line.remaskedBy(pattern) })
        }

        private fun inBurst(messages: List<ScoringMessage>, index: Int): Boolean =
            (index > 0 && continues(messages[index - 1], messages[index])) ||
                (index < messages.lastIndex && continues(messages[index], messages[index + 1]))

        private fun continues(previous: ScoringMessage, next: ScoringMessage): Boolean =
            previous.isSelf() && next.isSelf() && Duration.between(previous.localTime, next.localTime) <= BURST_GAP
    }
}
