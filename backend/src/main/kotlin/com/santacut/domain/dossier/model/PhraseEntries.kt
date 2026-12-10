package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import java.time.LocalDateTime

/**
 * 입버릇 허용 어휘 사전(phrases.json의 phrases). JSON에서는 배열 하나로 읽는다.
 */
class PhraseEntries @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    private val values: List<PhraseEntry>,
) {
    @JsonValue
    fun toList(): List<PhraseEntry> = values.toList()

    /** 항목마다의 위반과 겹친 key. */
    fun violations(): List<String> =
        values.flatMap(PhraseEntry::violations) +
            values.groupBy(PhraseEntry::key).filterValues { same -> same.size > 1 }.keys.map { key -> "phrases: key $key 중복" }

    /** [key] 어휘. 사전에 없으면 null이다. */
    fun find(key: String): PhraseEntry? = values.find { entry -> entry.key == key }

    /** 사전 순서대로 어휘마다 횟수를 쌓을 빈 칸. */
    fun emptyCounts(): EntryCounts = EntryCounts.ofSize(values.size)

    /** 어휘마다 표면형별 횟수를 쌓을 빈 칸. */
    fun emptyFormCounts(): FormCounts = FormCounts.ofSizes(values.map { entry -> entry.forms.size() })

    /** 메시지 본문 [text]에서 어휘마다 센 횟수를 [counts]에 더한다. */
    fun addCountsIn(text: String, counts: EntryCounts) {
        values.forEachIndexed { index, entry -> counts.add(index, entry.countIn(text)) }
    }

    /** 표면형마다 처음 쓴 때를 적을 빈 칸. */
    fun emptyFormFirstTimes(): FormFirstTimes = FormFirstTimes.ofSizes(values.map { entry -> entry.forms.size() })

    /** [time]에 보낸 본인 메시지 본문 [text]에서 어휘마다 센 횟수를 [counts]에, 표면형별 횟수를 [forms]에 더하고, 처음 나온 표면형의 때를 [firsts]에 적는다. */
    fun addCountsIn(text: String, counts: EntryCounts, forms: FormCounts, firsts: FormFirstTimes, time: LocalDateTime) {
        values.forEachIndexed { index, entry ->
            val perForm = entry.countsIn(text)
            counts.add(index, perForm.sum())
            forms.add(index, perForm)
            firsts.noteAt(index, perForm, time)
        }
    }

    /** [counts]로 쌓은 횟수 중 한 번 이상 나온 어휘. 표면형별 횟수 [forms]로 가장 많이 친 꼴을, [firsts]로 그 꼴을 처음 쓴 때를 함께 담는다. */
    fun hitsOf(counts: EntryCounts, forms: FormCounts? = null, firsts: FormFirstTimes? = null): PhraseHits =
        PhraseHits(values.mapIndexed { index, entry -> PhraseHit(entry, counts[index], forms?.get(index), firsts?.get(index)) }.filter { hit -> hit.count > 0 })

    /** [counts]로 쌓은 횟수를 key별로. 한 번도 나오지 않은 어휘도 0으로 담는다. */
    fun countsOf(counts: EntryCounts): Map<String, Int> = values.mapIndexed { index, entry -> entry.key to counts[index] }.toMap()

    companion object {
        /** 어휘가 없는 사전. 사전 없이 조립한 작가 입력(테스트 등)에서 쓴다. */
        val EMPTY = PhraseEntries(emptyList())
    }
}
