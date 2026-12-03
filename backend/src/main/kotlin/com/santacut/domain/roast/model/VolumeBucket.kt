package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.RoomStats
import com.santacut.domain.dossier.model.Slots

/**
 * 숫자 카드의 말풍선 수 구간. 방 집계가 있으면 방 안의 자리([ofRoom]), 없으면 말풍선 수 지표(message_count)의 백분위로 나누고, 구간마다 산타 혼잣말 후보를 둔다.
 * 혼잣말은 덱 값(말풍선 수, 방 순위·지분·배수, 최장 연속)을 하나 이상 짚는다(16차). 적게 보낸 쪽도 깎아내리지 않고 가볍게 놀린다.
 * 말풍선 길이·몸·건강·기분처럼 말풍선 수로 알 수 없는 것은 말하지 않는다(14차 판정: 569개·긴 말풍선 사용자에게 '할 말만 하는 국룰 사용자', '엄지 관절' 걱정).
 * 보통 구간은 45부터라, 비교 문구(백분위 50 이상만, [RecapNumbers.comparison])와 혼잣말이 서로 어긋나지 않는다.
 *
 * @property minPercentile 이 구간이 시작하는 백분위(이상)
 * @property asides 산타 혼잣말 후보 틀(채운 뒤 22자 이하, 덱 값 슬롯을 하나 이상 품는다)
 */
enum class VolumeBucket(private val minPercentile: Double, val asides: List<String>) {
    TOP(
        85.0,
        listOf(
            "산타 장부 {count}로 꽉 참", "말풍선 {count}, 생산 라인 풀가동", "{rank}, 화력 담당 확정",
            "방 평균 {multiple}, 엄지가 쉴 틈 없음", "산타도 {count} 읽다 스크롤 쉬어 감", "최장 {streak} 연속, 출근 도장 쾅",
            "{count} 보내고도 할 말 남음", "단톡 지분 {share}, 대화 엔진 담당",
        ),
    ),
    HIGH(
        55.0,
        listOf(
            "{count}, 조용할 틈을 안 줌", "{rank}, 대화 시동은 대체로 내 몫", "방 평균 {multiple}, 분위기 메이커",
            "{count} 중 영양가는 산타가 채점", "지분 {share}, 알림 위쪽 단골", "{streak} 연속 출석한 성실파",
            "{count} 보내는 쪽이 늘 먼저", "말풍선 {count}로 존재감 확실",
        ),
    ),
    MIDDLE(
        45.0,
        listOf(
            "{count}, 튀지도 묻히지도 않는 밸런스", "{rank}, 딱 가운데 명당", "지분 {share}, 말하고 듣는 박자 정확",
            "{count}로 끼어들 타이밍 계산함", "{streak} 연속, 꾸준함은 인정", "{count}, 많지도 적지도 않게 꾸준함",
        ),
    ),
    LOW(
        0.0,
        listOf(
            "{count}뿐이라 한마디 무게가 큼", "{count}, 읽기는 다 읽었다며", "{rank}, 아껴 둔 말이 더 반가움",
            "{count} 모두 산타가 메모함", "{count}, 적게 말해도 할 말은 남김", "{streak} 연속 등장, 존재감 확실",
        ),
    ),
    ;

    /**
     * 시드 [seed]로 혼잣말 하나를 고른다. 같은 시드면 늘 같은 문구다. 혼잣말은 덱 값 슬롯([COUNT], [RANK], [SHARE], [STREAK], [MULTIPLE])을 품어
     * 덱마다 다른 숫자를 짚는다(16차: '조용한 날이 손에 꼽히는 한 해'·'주고받기 비율이 꽤 정직함'이 여러 덱에 똑같이 찍혔다). [slots]로 채울 수 있고
     * [MAX_ASIDE_LENGTH]자 이하이며 [accepts](덱 숫자와 거꾸로인 방향 말이 없는지)를 통과한 후보만 고르고, 없으면 말풍선 수만 짚는 [FALLBACK_ASIDE]다.
     */
    fun asideOf(seed: Int, slots: Slots, accepts: (String) -> Boolean = { true }): String {
        val filled = asides.mapNotNull(slots::fillOrNull).filter { text -> text.length <= MAX_ASIDE_LENGTH && accepts(text) }
        return filled.getOrNull(seed.mod(filled.size.coerceAtLeast(1))) ?: slots.fill(FALLBACK_ASIDE)
    }

    companion object {
        /** 혼잣말 길이 상한. */
        const val MAX_ASIDE_LENGTH = 22

        /** 말풍선 수 슬롯(3,412개). 늘 있다. */
        const val COUNT = "count"

        /** 방 순위 슬롯(이 방 5명 중 1위). 여럿이 나눈 대화의 방 집계가 있을 때만 있다. */
        const val RANK = "rank"

        /** 방 지분 슬롯(41%). 여럿이 나눈 대화에서 방 평균 이상일 때만 있다. */
        const val SHARE = "share"

        /** 최장 연속 슬롯(5일). 이틀 이상 이었을 때만 있다. */
        const val STREAK = "streak"

        /** 방 평균 배수 슬롯(4.1배). 방 평균 이상일 때만 있다. */
        const val MULTIPLE = "multiple"

        /** 모든 후보가 걸렸을 때의 혼잣말. 말풍선 수만 짚는다. */
        private const val FALLBACK_ASIDE = "올해 말풍선 {count}, 산타가 다 셈"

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
                room.leadsRoom() -> if (multiple >= TOP_MULTIPLE) TOP else HIGH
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
