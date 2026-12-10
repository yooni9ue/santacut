package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.ScoringMessage
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * 메시지 목록(시각순)의 장면 번호와 연달아 묶음(recap-report 13판 scene_facts). [factAt]으로 본인 줄 하나의 [SceneFact]를 만든다.
 * 장면은 앞뒤 창과 같은 끊기([LineContexts.breaksScene])로 나누고, 연달아 묶음은 조서 집계(StyleCounter)와 같이 본인 메시지가 바로 앞 본인 메시지와
 * [BURST_GAP] 안이면 잇는다(사이에 다른 사람 메시지가 끼면 새 묶음이다).
 */
class SceneTimeline private constructor(
    private val messages: List<ScoringMessage>,
    private val scenes: List<Int>,
    private val burstStarts: List<Int?>,
    private val lineNumbers: Map<Int, Int>,
) {
    private val burstSizes: Map<Int, Int> = burstStarts.filterNotNull().groupingBy { start -> start }.eachCount()

    /** 메시지 순번 [center]의 본인 줄 장면 사실. [window]는 창 자리(앞은 음수, 뒤는 양수)와 메시지 순번 짝이다. */
    fun factAt(center: Int, window: List<Pair<Int, Int>>): SceneFact {
        val neighbors = window.sortedBy { (offset, _) -> offset }.map { (offset, index) ->
            SceneNeighbor(
                ContextLine.orderTagOf(offset), minuteOf(index), Duration.between(minuteOf(center), minuteOf(index)).toMinutes(),
                otherBetween(center, index), burstOf(index) != null && burstOf(index) == burstOf(center),
            )
        }
        val burst = burstOf(center)
        val burstId = burst?.let { start -> (start..center).firstNotNullOf(lineNumbers::get) }
        return SceneFact(minuteOf(center), scenes[center], burstId, burst?.let(burstSizes::getValue), neighbors, sceneTimesAround(center), datesAround(center, window))
    }

    /** 가운데 줄 [center]와 창 [window] 메시지(보낸 순서)에 나온 날짜 표현([SceneDate]). 같은 사람의 같은 표현은 한 번만, [SceneDate.MAX_PER_SCENE]개까지다. */
    private fun datesAround(center: Int, window: List<Pair<Int, Int>>): List<SceneDate> =
        (window.map { (_, index) -> index } + center).sorted()
            .flatMap { index -> SceneDate.allIn(messages[index].normalizedText(), messages[index].isSelf()) }
            .distinct().take(SceneDate.MAX_PER_SCENE)

    /** [center]와 같은 장면에서 앞뒤 [SCENE_SPAN] 안에 보낸 메시지 시각(분 단위, 겹침 없음). */
    private fun sceneTimesAround(center: Int): List<LocalDateTime> {
        val inSpan = { index: Int -> scenes[index] == scenes[center] && Duration.between(minuteOf(index), minuteOf(center)).abs() <= SCENE_SPAN }
        val before = (center downTo 0).takeWhile(inSpan)
        val after = (center until messages.size).takeWhile(inSpan)
        return (before + after).map(::minuteOf).distinct().sorted()
    }

    private fun minuteOf(index: Int): LocalDateTime = messages[index].localTime.truncatedTo(ChronoUnit.MINUTES)

    /** [index] 메시지가 든 연달아 묶음의 시작 순번. 본인 메시지가 둘 이상인 묶음이 아니면 null이다. */
    private fun burstOf(index: Int): Int? = burstStarts[index]?.takeIf { start -> burstSizes.getValue(start) >= MIN_BURST }

    private fun otherBetween(center: Int, index: Int): Boolean =
        (minOf(center, index) + 1 until maxOf(center, index)).any { between -> !messages[between].isSelf() }

    companion object {
        /** 본인 메시지끼리 이 간격 안이면 연달아 묶음이다. 조서 집계와 같은 기준이다. */
        private val BURST_GAP: Duration = Duration.ofMinutes(3)
        private const val MIN_BURST = 2

        /** 장면 사실이 검증용으로 쥐는 같은 장면 메시지의 앞뒤 시간 폭. 긴 대화에서 시각 목록이 끝없이 커지지 않게 한다. */
        val SCENE_SPAN: Duration = Duration.ofHours(6)

        /** 메시지 [messages](시각순)와 본인 줄 순번 [selfIndices](줄 번호 1부터 차례)로 만든다. */
        fun of(messages: List<ScoringMessage>, selfIndices: List<Int>): SceneTimeline {
            val scenes = messages.indices.runningFold(0) { scene, index ->
                if (index == 0 || LineContexts.breaksScene(messages[index - 1], messages[index])) scene + 1 else scene
            }.drop(1)
            val starts = mutableListOf<Int?>()
            messages.forEachIndexed { index, message ->
                starts += when {
                    !message.isSelf() -> null
                    index > 0 && continues(messages[index - 1], message) -> starts[index - 1]
                    else -> index
                }
            }
            return SceneTimeline(messages, scenes, starts, selfIndices.withIndex().associate { (order, index) -> index to order + 1 })
        }

        private fun continues(previous: ScoringMessage, current: ScoringMessage): Boolean =
            previous.isSelf() && Duration.between(previous.localTime, current.localTime) <= BURST_GAP
    }
}
