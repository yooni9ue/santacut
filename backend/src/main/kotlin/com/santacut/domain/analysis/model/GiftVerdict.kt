package com.santacut.domain.analysis.model

import kotlin.math.abs

/**
 * 「팩폭 산타」 선물 판정. 총점 [hundredths](100분의 1점)가 컷 65점([CUT_HUNDREDTHS]) 이상이면 선물을 받고, 아래면 내년 유망주다(스킨 key는 그대로 coal이다).
 * 재심은 없다. 기존 결과 API의 [ScoreVerdict]와 순위·배지 경계는 그대로 두고 리캡 카드와 조서 판결 장만 이 판정을 쓴다.
 */
data class GiftVerdict(val hundredths: Int) {
    /** 선물을 받는지(컷 이상). */
    val passed: Boolean = hundredths >= CUT_HUNDREDTHS

    fun grade(): GiftGrade = GiftGrade.of(hundredths)

    /** 총점 - 컷(100분의 1점). 통과면 0 이상이다. */
    fun cutDistanceHundredths(): Int = hundredths - CUT_HUNDREDTHS

    /** 컷 거리 표시. 부호를 늘 붙이고 소수 둘째 자리까지 쓴다("+8.73", "-3.20", "+0.00"). */
    fun cutDistanceText(): String {
        val distance = cutDistanceHundredths()
        return (if (distance < 0) MINUS else PLUS) + pointsText(abs(distance))
    }

    /** 총점 표시. 소수 둘째 자리까지 쓴다("73.73"). */
    fun scoreText(): String = (if (hundredths < 0) MINUS else "") + pointsText(abs(hundredths))

    /** 도장 문구. 등급마다 다르다([GiftGrade.stamp]). 예: 굴뚝에 걸쳐서 통과면 "겨우 실었다". */
    fun stamp(): String = grade().stamp

    /** 농담을 끈 사람의 도장 문구. 통과 등급은 도장과 같고, 탈락 세 등급은 "내년 명단 예약"이다. */
    fun stampMild(): String = if (passed) stamp() else MILD_COAL_STAMP

    /** 판결 제목. 도장과 등급을 잇는다. 예: "겨우 실었다 · 굴뚝에 걸쳐서 통과". */
    fun headline(): String = stamp() + SEPARATOR + grade().label

    /** 농담을 끈 판결 제목. 통과 등급은 도장과 등급을 잇고, 탈락 세 등급은 등급 이름 없이 "내년 명단 예약"만 쓴다. */
    fun mildHeadline(): String = if (passed) headline() else stampMild()

    fun margin(): CutMargin = CutMargin.of(grade())

    /** 작가 입력과 저장에 쓰는 판정 key. 선물이면 gift, 아니면 coal이다. */
    fun key(): String = if (passed) GIFT_KEY else COAL_KEY

    /** 리캡 카드 스킨. 선물이면 GIFT, 아니면 COAL이다. */
    fun skin(): String = key().uppercase()

    /** 서버가 고정한 공유 문구. 등급마다 다르고 총점 표시를 넣는다([GiftGrade.shareTextWith]). 둘이 나눈 대화([groupChat]이 false)면 단톡방 대신 갠톡이라 쓴다. */
    fun shareText(groupChat: Boolean? = null): String = grade().shareTextWith(scoreText(), groupChat)

    /** 리캡 판정 카드의 큰 글자. 선물이면 "착한 아이", 컷 아래면 "내년 유망주"다. 못 받았다는 말 대신 내년을 기대하는 말로 쓴다. */
    fun childLabel(): String = if (passed) GOOD_CHILD else NEXT_YEAR_PROSPECT

    /** 리캡 판정 카드의 배송 한 줄. 컷 아래면 내년 크리스마스 예약 말이고, 선물이면 도착 시각 표시를 쓰므로 null이다. */
    fun deliveryNote(): String? = NEXT_YEAR_DELIVERY.takeUnless { passed }

    /**
     * 결론 카드의 친구 소환 문구. 판정과 대화 종류([groupChat]: 여럿이면 true, 둘이면 false, 모르면 여럿으로 본다)마다 후보를 두고 시드 [seed]로 하나 고른다.
     * 둘이 나눈 대화에 '우리 방에서'를 붙이지 않고, 모든 덱이 같은 문구로 끝나지 않게 한다. 시드 0이면 각 후보 목록의 첫 문구다.
     */
    fun friendCall(groupChat: Boolean? = null, seed: Int = 0): String {
        val calls = friendCallsOf(passed, groupChat)
        return calls[seed.mod(calls.size)]
    }

    private fun pointsText(absoluteHundredths: Int): String =
        (absoluteHundredths / HUNDRED).toString() + DECIMAL_POINT + (absoluteHundredths % HUNDRED).toString().padStart(2, ZERO)

    companion object {
        /** 선물 컷(100분의 1점). 65점이다. */
        const val CUT_HUNDREDTHS = 6500

        /** 선물 컷(점). */
        const val CUT_POINTS = CUT_HUNDREDTHS / 100
        const val GIFT_KEY = "gift"
        const val COAL_KEY = "coal"

        /** 리캡 판정 카드의 첫 박자. 착한 짓·나쁜 짓 카드 다음에 오며, 이 글 다음에 큰 글자([childLabel])를 드러낸다. */
        const val VERDICT_TEASER = "착한 짓과 나쁜 짓을 달아 봤어요"
        private const val NEXT_YEAR_DELIVERY = "선물은 내년 크리스마스로 예약됨"
        private const val HUNDRED = 100
        private const val ZERO = '0'
        private const val PLUS = "+"
        private const val MINUS = "-"
        private const val DECIMAL_POINT = "."
        private const val SEPARATOR = " · "
        private const val MILD_COAL_STAMP = "내년 명단 예약"
        private const val GOOD_CHILD = "착한 아이"
        private const val NEXT_YEAR_PROSPECT = "내년 유망주"
        /** 판정([passed])과 대화 종류([groupChat]: 둘이면 false, 여럿이거나 모르면 그 밖)의 친구 소환 문구 후보. */
        fun friendCallsOf(passed: Boolean, groupChat: Boolean?): List<String> = when {
            passed && groupChat == false -> GIFT_PAIR_CALLS
            passed -> GIFT_GROUP_CALLS
            groupChat == false -> COAL_PAIR_CALLS
            else -> COAL_GROUP_CALLS
        }

        /** 여럿이 나눈 대화의 선물 덱 친구 소환 문구. */
        private val GIFT_GROUP_CALLS = listOf("우리 방에서 나보다 착한 애 나와", "이 방 착한 아이 나 말고 또 있음?", "단톡 착한 순위 매겨 볼 사람")

        /**
         * 둘이 나눈 대화의 선물 덱 친구 소환 문구. 순위는 산타컷 참가자 사이 순위('참가자 4명 중 2등')라 둘 사이 순위처럼 읽히는 말('둘 중 누가 더 착한지')은 쓰지 않는다(작가 프롬프트 17판).
         */
        private val GIFT_PAIR_CALLS = listOf("너도 산타 장부 열어 봐", "너도 해 보고 몇 등인지 알려 줘", "너는 올해 몇 점인지 확인해 봐")

        /** 여럿이 나눈 대화의 컷 아래 덱 친구 소환 문구. 못 받은 동기를 찾지 않고 같은 내년 유망주를 부른다. */
        private val COAL_GROUP_CALLS = listOf("이 방에 내년 유망주 또 있음?", "단톡 캐릭터 겹치는 사람 나와", "너는 뭐라고 적혔는지 까 봐")

        /** 둘이 나눈 대화의 컷 아래 덱 친구 소환 문구. */
        private val COAL_PAIR_CALLS = listOf("너는 올해 무슨 캐릭터인지 확인해 봐", "너는 뭐라고 적혔는지 보여 줘", "너도 장부 열어 보고 결과 보여 줘")
    }
}
