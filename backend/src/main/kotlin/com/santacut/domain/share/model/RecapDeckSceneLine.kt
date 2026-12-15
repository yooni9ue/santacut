package com.santacut.domain.share.model

/**
 * 공유한 올해의 장면 카드의 대화 한 줄(카드 내용 21판). 상대 말은 싣지 않으므로 본인 줄만 저장한다.
 *
 * @property speaker 화자 표시(본인)
 * @property text 말풍선 표시(이름 가림)
 * @property sentAt 보낸 한국 시각(`yyyy-MM-dd HH:mm`)
 */
data class RecapDeckSceneLine(val speaker: String, val text: String, val sentAt: String)
