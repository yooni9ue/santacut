package com.santacut.domain.dossier.model

import java.time.LocalDateTime

/**
 * 입버릇 사전 항목마다 표면형별로 본인이 처음 쓴 때(한국 시각). 결과 화면 '입버릇 기록'에 '첫 ㄱㄱ 03-16 13:56'을 찍는 데 쓴다(이슈 #226).
 * 메시지를 시각순으로 받으므로 처음 적은 값이 가장 이른 때다.
 */
class FormFirstTimes(private val values: Array<Array<LocalDateTime?>>) {
    /** [entry]번 항목에서 이번 메시지에 나온 표면형([counts]가 0보다 큰 칸) 가운데 아직 때가 없는 칸에 [time]을 적는다. */
    fun noteAt(entry: Int, counts: IntArray, time: LocalDateTime) {
        val cells = values[entry]
        counts.forEachIndexed { index, count -> if (count > 0 && cells[index] == null) cells[index] = time }
    }

    operator fun get(entry: Int): List<LocalDateTime?> = values[entry].toList()

    companion object {
        /** 항목마다 표면형 수 [sizes]만큼 빈 칸. */
        fun ofSizes(sizes: List<Int>): FormFirstTimes = FormFirstTimes(Array(sizes.size) { index -> arrayOfNulls<LocalDateTime>(sizes[index]) })
    }
}
