package com.santacut.domain.dossier.model

import java.time.LocalDateTime

/**
 * 허용 어휘 하나를 본인 메시지에서 센 결과. 저장 전 TOP 목록을 고를 때만 쓴다. [formCounts]는 표면형별 횟수이고, 없으면 표면형 없이 저장한다.
 * [formFirsts]는 표면형별로 처음 쓴 때이고, 없으면 처음 쓴 때 없이 저장한다.
 */
class PhraseHit(
    private val entry: PhraseEntry,
    val count: Int,
    private val formCounts: IntArray? = null,
    private val formFirsts: List<LocalDateTime?>? = null,
) {
    val key: String = entry.key

    fun specificity(messageCount: Int): Double = entry.specificity(count, messageCount)

    fun toTally(): PhraseTally = entry.tally(count, formCounts, formFirsts)
}
