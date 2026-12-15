package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckGroupRow

/**
 * 단체 판정표 한 줄.
 *
 * @property speaker 화자 표시(본인은 본인, 다른 사람은 상대1 꼴)
 * @property verdictWord 착한 아이 또는 나쁜 아이
 * @property scoreText 본인은 실제 총점 표시(70.63), 다른 사람은 간이 점수 표시(간이 70점)
 * @property typeTitle 판정 유형 이름
 * @property isSelf 업로더 본인 줄인지
 */
data class RecapGroupRow(val speaker: String, val verdictWord: String, val scoreText: String, val typeTitle: String, val isSelf: Boolean) {
    fun toDeck(): RecapDeckGroupRow = RecapDeckGroupRow(speaker, verdictWord, scoreText, typeTitle, isSelf)
}
