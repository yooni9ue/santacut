package com.santacut.domain.dossier.model

/**
 * 방 칭호 하나의 순위.
 *
 * @property title 칭호
 * @property rank 방 안 순위(1부터, 같은 값이면 같은 순위)
 * @property of 그 칭호로 견준 사람 수
 * @property valueText 그 사람의 값(서버가 센 수, 예: 244개)
 */
data class RoomStanding(val title: RoomTitle, val rank: Int, val of: Int, val valueText: String) {
    /** 방 1위인지. */
    fun leads(): Boolean = rank == FIRST

    companion object {
        private const val FIRST = 1
    }
}
