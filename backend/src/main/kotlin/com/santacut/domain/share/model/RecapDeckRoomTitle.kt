package com.santacut.domain.share.model

/**
 * 공유한 방 칭호 카드의 칭호 한 줄(카드 내용 21판). 방 안에서만 견준 본인 순위다.
 *
 * @property title 칭호
 * @property rank 방 안 순위(1부터)
 * @property of 그 칭호로 견준 사람 수
 * @property valueText 본인 값(서버가 센 수)
 */
data class RecapDeckRoomTitle(val title: String, val rank: Int, val of: Int, val valueText: String)
