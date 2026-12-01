package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.RoomStats

/**
 * 숫자 카드의 말풍선 수 구간. 방 집계가 있으면 방 안의 자리([ofRoom]), 없으면 말풍선 수 지표(message_count)의 백분위로 나누고, 구간마다 산타 혼잣말 후보를 둔다.
 * 혼잣말은 서버 고정문이라 숫자를 넣지 않는다. 적게 보낸 쪽도 깎아내리지 않고 가볍게 놀린다.
 * 보통 구간은 45부터라, 비교 문구(백분위 50 이상만, [RecapNumbers.comparison])와 혼잣말이 서로 어긋나지 않는다.
 *
 * @property minPercentile 이 구간이 시작하는 백분위(이상)
 * @property asides 산타 혼잣말 후보(22자 이하)
 */
enum class VolumeBucket(private val minPercentile: Double, val asides: List<String>) {
    TOP(85.0, listOf("엄지 관절은 괜찮은지 산타가 걱정 중", "이 정도면 키보드가 먼저 퇴사함", "산타 명단보다 네 말풍선이 더 많음")),
    HIGH(55.0, listOf("조용할 틈을 안 주는 타입 인정", "분위기 메이커인지 소음 메이커인지", "말 많은 건 확실, 영양가는 산타가 채점")),
    MIDDLE(45.0, listOf("딱 평균, 튀지도 묻히지도 않는 밸런스", "할 말만 하는 국룰 사용자", "적당히 말하고 적당히 읽씹하는 타입")),
    LOW(0.0, listOf("말은 아껴도 읽기는 다 읽었다며", "희귀템처럼 뜨는 말풍선, 산타가 기록함", "과묵 콘셉트 유지력 하나는 인정")),
    ;

    /** 시드 [seed]로 혼잣말 하나를 고른다. 같은 시드면 늘 같은 문구다. */
    fun asideOf(seed: Int): String = asides[seed.mod(asides.size)]

    companion object {
        /** 혼잣말 길이 상한. */
        const val MAX_ASIDE_LENGTH = 22

        /**
         * 말풍선 수 백분위 [percentile]의 구간. 백분위가 없으면(말풍선이 기준 분포의 최소 메시지 수에 못 미침) 적게 보낸 쪽([LOW])이다.
         */
        fun of(percentile: Double?): VolumeBucket =
            percentile?.let { value -> entries.first { bucket -> value >= bucket.minPercentile } } ?: LOW

        /**
         * 방 집계 [room] 안에서 본인 말풍선 [selfCount]개의 구간. 둘이 나눈 대화는 지분 60% 이상이면 [HIGH], 40% 이하면 [LOW]다.
         * 여럿이면 1위는 방 평균(남들 한 사람 평균)의 [TOP_MULTIPLE]배 이상일 때 [TOP], 아니면 [HIGH]라 절대 적은 쪽이 아니다. 1위가 아니면 평균의 1.5배 이상 [HIGH],
         * [LOW_MULTIPLE]배 아래 [LOW], 그 사이 [MIDDLE]이다.
         */
        fun ofRoom(room: RoomStats, selfCount: Int): VolumeBucket {
            if (room.isPair()) {
                val share = room.shareOf(selfCount) ?: return MIDDLE
                return if (share >= PAIR_HIGH_SHARE) HIGH else if (share <= PAIR_LOW_SHARE) LOW else MIDDLE
            }
            val multiple = room.averageMultipleOf(selfCount) ?: return MIDDLE
            return when {
                room.selfRank == 1 -> if (multiple >= TOP_MULTIPLE) TOP else HIGH
                multiple >= HIGH_MULTIPLE -> HIGH
                multiple < LOW_MULTIPLE -> LOW
                else -> MIDDLE
            }
        }

        private const val PAIR_HIGH_SHARE = 0.6
        private const val PAIR_LOW_SHARE = 0.4
        private const val TOP_MULTIPLE = 2.0
        private const val HIGH_MULTIPLE = 1.5
        private const val LOW_MULTIPLE = 0.67
    }
}
