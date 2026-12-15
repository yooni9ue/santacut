package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckSceneLine

/**
 * 올해의 장면 카드의 대화 한 줄. 파일에 실제로 있는 말풍선이다(이름 가림).
 *
 * @property speaker 화자 표시(본인은 본인, 상대는 상대1 꼴)
 * @property text 말풍선 표시
 * @property sentAt 보낸 한국 시각(`yyyy-MM-dd HH:mm`)
 */
data class RecapSceneLine(val speaker: String, val text: String, val sentAt: String) {
    fun toDeck(): RecapDeckSceneLine = RecapDeckSceneLine(speaker, text, sentAt)
}
