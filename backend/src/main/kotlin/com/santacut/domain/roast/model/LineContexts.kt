package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.ScoringMessage
import java.time.Duration

/**
 * 작가에게 보낸 본인 줄마다 그 줄 앞뒤 [RADIUS]개 메시지(본인·상대, 가린 뒤). 리캡 12차(작가 프롬프트 16판)에서 더했다.
 * 10차 실측에서 작가가 말풍선 하나만 보고 장면('장부', '자취')을 지어내거나, 상대가 받아친 말('안 잠 화장실')을 모른 채 '칼같은 포착'이라 썼다.
 * 작가 입력에는 칩에 붙일 수 있는 줄 가운데 일부만 앞뒤 [INPUT_RADIUS]개씩 싣고([toInput]), 검증은 앞뒤 [RADIUS]개를 본다([textsOf]).
 * 상대 말은 이 창과 검증에만 쓰고 저장하지 않는다.
 */
class LineContexts(private val values: Map<Int, List<ContextLine>>) {
    /** [lineId]번 줄 앞뒤 [radius]개 메시지 본문. 없으면 빈 목록이다. */
    fun textsOf(lineId: Int?, radius: Int = RADIUS): List<String> =
        lineId?.let(values::get).orEmpty().filter { line -> kotlin.math.abs(line.offset) <= radius }.map(ContextLine::text)

    /** 모든 줄의 앞뒤 메시지 본문(겹침 없음). 지어낸 낱말을 볼 때 대화 근거로 쓴다. */
    fun allTexts(): List<String> = values.values.flatten().map(ContextLine::text).distinct()

    /** 작가 입력에 싣는 앞뒤 창. 줄 [lineIds] 가운데 창이 있는 것을 [INPUT_RADIUS]개씩 `줄번호 → 줄 목록`으로 싣는다. */
    fun toInput(lineIds: Collection<Int>): Map<String, List<String>> = lineIds.distinct()
        .mapNotNull { id -> values[id]?.filter { line -> kotlin.math.abs(line.offset) <= INPUT_RADIUS }?.takeIf(List<ContextLine>::isNotEmpty)?.let { lines -> id to lines } }
        .associate { (id, lines) -> id.toString() to lines.map(ContextLine::toInputLine) }

    companion object {
        val EMPTY = LineContexts(emptyMap())

        /** 검증이 보는 앞뒤 메시지 수. */
        const val RADIUS = 3

        /** 작가 입력에 싣는 앞뒤 메시지 수. */
        const val INPUT_RADIUS = 2

        /**
         * 메시지 [messages](시각순)에서 본인 줄 번호 [numbers]마다 앞뒤 창을 만든다. 줄 번호는 [RoastLines.of]와 같게 자리표시가 아닌 본인 메시지 순번이다.
         * 본문은 [rules]로 가리고 이름 줄기 [names]로 다시 가린다. 가린 낱말은 [masked]에 더한다(검증 차단 목록). 자리표시와 빈 메시지는 건너뛴다.
         */
        fun of(messages: List<ScoringMessage>, numbers: Set<Int>, rules: RoastRules, names: MaskPattern?, masked: MutableList<String>): LineContexts {
            val selfIndices = messages.indices.filter { index -> messages[index].isSelf() && !messages[index].isPlaceholder() }
            val values = numbers.mapNotNull { number ->
                val center = selfIndices.getOrNull(number - 1) ?: return@mapNotNull null
                number to (neighbors(messages, center, -1) + neighbors(messages, center, 1)).map { (offset, index) ->
                    lineOf(messages[center], messages[index], offset, rules, names, masked)
                }.sortedBy(ContextLine::offset)
            }.toMap()
            return LineContexts(values)
        }

        /** [center] 앞([step] -1)이나 뒤([step] 1)로 자리표시·빈 메시지를 건너뛴 [RADIUS]개 메시지의 (자리, 순번). */
        private fun neighbors(messages: List<ScoringMessage>, center: Int, step: Int): List<Pair<Int, Int>> =
            generateSequence(center + step) { index -> index + step }
                .takeWhile { index -> index in messages.indices }
                .filter { index -> !messages[index].isPlaceholder() && messages[index].normalizedText().isNotBlank() }
                .take(RADIUS)
                .mapIndexed { order, index -> (order + 1) * step to index }
                .toList()

        private fun lineOf(center: ScoringMessage, message: ScoringMessage, offset: Int, rules: RoastRules, names: MaskPattern?, masked: MutableList<String>): ContextLine {
            val scrubbed = rules.scrub(message.normalizedText())
            masked += scrubbed.masked + scrubbed.names
            val text = names?.maskIn(scrubbed.text, masked) ?: scrubbed.text
            return ContextLine(message.isSelf(), offset, Duration.between(center.localTime, message.localTime).toMinutes(), ContextLine.clipped(text))
        }
    }
}
