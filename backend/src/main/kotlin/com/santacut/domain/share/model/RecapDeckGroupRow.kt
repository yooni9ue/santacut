package com.santacut.domain.share.model

/**
 * 공유한 단체 판정표 한 줄(카드 내용 21판). 다른 사람 줄은 가린 화자 표시와 서버가 센 통계로 낸 간이 판정만 담고, 그 사람의 말은 담지 않는다.
 *
 * @property speaker 화자 표시(본인은 본인, 다른 사람은 상대1 꼴)
 * @property verdictWord 착한 아이 또는 나쁜 아이
 * @property scoreText 본인은 실제 총점 표시, 다른 사람은 간이 점수 표시
 * @property typeTitle 판정 유형 이름
 * @property isSelf 업로더 본인 줄인지
 */
data class RecapDeckGroupRow(val speaker: String, val verdictWord: String, val scoreText: String, val typeTitle: String, val isSelf: Boolean)
