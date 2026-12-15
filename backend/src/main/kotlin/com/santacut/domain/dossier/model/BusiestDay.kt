package com.santacut.domain.dossier.model

/**
 * 본인 메시지가 가장 많았던 날의 개수와 그 달(1~12), 그 날(1~31).
 * 이슈 #260 전에는 날을 남기지 않아 카드가 '최다일 3월 · 31개'처럼 달만 찍었고, 사용자가 3월 31일로 읽었다. 그 전에 저장한 집계는 [day]가 null이다.
 */
data class BusiestDay(val count: Int, val month: Int, val day: Int? = null) {
    /** 카드에 찍는 날짜(예: 3월 17일). 날을 세기 전 집계면 달(3월)만이다. */
    fun dateLabel(): String = DossierFormat.month(month) + (day?.let { found -> " $found$DAY_UNIT" } ?: "")

    private companion object {
        const val DAY_UNIT = "일"
    }
}
