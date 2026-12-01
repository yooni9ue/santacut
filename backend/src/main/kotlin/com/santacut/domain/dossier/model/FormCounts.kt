package com.santacut.domain.dossier.model

/**
 * 입버릇 사전 항목마다 표면형별 횟수. 같은 말로 묶어 센 횟수 가운데 본인이 실제로 가장 많이 친 꼴을 고를 때 쓴다.
 */
class FormCounts(private val values: Array<IntArray>) {
    /** [entry]번 항목의 표면형별 횟수 [counts]를 더한다. */
    fun add(entry: Int, counts: IntArray) {
        val cells = values[entry]
        counts.forEachIndexed { index, count -> cells[index] += count }
    }

    operator fun get(entry: Int): IntArray = values[entry].copyOf()

    companion object {
        /** 항목마다 표면형 수 [sizes]만큼 0인 칸. */
        fun ofSizes(sizes: List<Int>): FormCounts = FormCounts(Array(sizes.size) { index -> IntArray(sizes[index]) })
    }
}
