package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckRoomTitle

/**
 * 방 칭호 카드의 칭호 한 줄. 방 안에서만 견준 순위다.
 *
 * @property title 칭호(수다왕, 선톡왕, 답장 속도왕, 올빼미, 물음표 대장)
 * @property rank 방 안 순위(1부터)
 * @property of 그 칭호로 견준 사람 수
 * @property valueText 본인 값(서버가 센 수)
 */
data class RecapRoomTitle(val title: String, val rank: Int, val of: Int, val valueText: String) {
    fun toDeck(): RecapDeckRoomTitle = RecapDeckRoomTitle(title, rank, of, valueText)
}
