package com.santacut.domain.analysis.model

import java.math.BigDecimal

/**
 * 재미용 산타 유형 10가지. 가장 높은 항목 × 장난기(높음·낮음)로 8가지, 네 항목이 거의 같으면 균형형 2가지다.
 * 균형형(육각형 인간)은 가장 높은 항목과 가장 낮은 항목의 차이가 아주 작을 때만이라 드물다. 위 두 항목 차이가 경계 근처면 수축 전 평균으로 가장 높은 항목을 고른다([of]).
 * 'ㅇㅇ만 치는 애'는 짧은 답·ㅇㅇ 근거가 있을 때만 화면에 싣는다([gatedBy]).
 * 순위에는 쓰지 않는다.
 *
 * 화면 이름([koreanName])은 2026-11-27에 단톡 말투 이름으로 바꿨다(오너: 옛 이름이 낡게 들린다). 항목은 공감=맞장구, 응원=기 살려주기, 존중=선 지키기,
 * 협력=판 깔기로 읽는다. 상수 이름(코드)은 저장된 결과·공유 카드·프론트 그림 선택이 쓰는 값이라 그대로 둔다. 그래서 상수 이름이 화면 이름과 뜻이 어긋난다:
 * [HOT_COCOA_COURIER]·[FIREPLACE_KEEPER]·[CAROL_LEADER]·[TREE_TOP_STAR]·[MANNER_SNOWMAN]·[GIFT_WRAPPER]·[RUDOLPH_DRIVER]·[WORKSHOP_ELF]·[SANTA_CANDIDATE]·[GRINCH_APPRENTICE]는
 * 옛 크리스마스 이름에서 온 코드일 뿐이고, 특히 [WORKSHOP_ELF]의 '엘프'는 금지 말투지만 코드라 화면에 나가지 않는다.
 *
 * @property koreanName 화면에 보여 줄 이름
 */
enum class Archetype(val koreanName: String) {
    /** 맞장구 × 장난기 높음. */
    HOT_COCOA_COURIER("헐 먼저 치는 애"),

    /** 맞장구 × 장난기 낮음. */
    FIREPLACE_KEEPER("읽씹 안 하는 애"),

    /** 기 살려주기 × 장난기 높음. */
    CAROL_LEADER("호들갑 원탑"),

    /** 기 살려주기 × 장난기 낮음. */
    TREE_TOP_STAR("하트 먼저 누르는 애"),

    /** 선 지키기 × 장난기 높음. */
    MANNER_SNOWMAN("웃긴데 무해한 애"),

    /** 선 지키기 × 장난기 낮음. */
    GIFT_WRAPPER("선 안 넘는 애"),

    /** 판 깔기 × 장난기 높음. */
    RUDOLPH_DRIVER("갑자기 약속 잡는 애"),

    /** 판 깔기 × 장난기 낮음. 코드의 엘프는 옛 이름의 흔적이다. */
    WORKSHOP_ELF("총대 메는 애"),

    /** 균형형, 항목 평균 높음. */
    SANTA_CANDIDATE("육각형 인간"),

    /** 균형형, 항목 평균 낮음. */
    GRINCH_APPRENTICE("ㅇㅇ만 치는 애"),
    ;

    /**
     * 컷 아래 덱(스킨 COAL)에 실을 유형. 장난기 높은 유형(호들갑 원탑 등)은 같은 항목의 장난기 낮은(차분한) 유형으로, 육각형 인간은 ㅇㅇ만 치는 애로 바꾼다.
     * 컷 아래 사람에게 신나는 유형 이름이 붙어 판정과 어긋나지 않게 한다. 그 밖의 유형은 그대로다.
     */
    fun forCoal(): Archetype = when (this) {
        HOT_COCOA_COURIER -> FIREPLACE_KEEPER
        CAROL_LEADER -> TREE_TOP_STAR
        MANNER_SNOWMAN -> GIFT_WRAPPER
        RUDOLPH_DRIVER -> WORKSHOP_ELF
        SANTA_CANDIDATE -> GRINCH_APPRENTICE
        else -> this
    }

    /**
     * 짧은 답·ㅇㅇ 근거 [shortReplier]로 거른 화면 유형. 'ㅇㅇ만 치는 애'는 근거가 있을 때만 그대로 두고, 근거가 없으면 항목 점수 [dimensions]에서
     * 가장 높은 항목의 차분한(장난기 낮은) 유형으로 바꾼다. ㅇㅇ을 친 적 없는 사람에게 'ㅇㅇ만 치는 애'가 붙지 않게 한다.
     * '총대 메는 애'는 방을 이끈 흔적 [organizer](단톡이고 말풍선 수가 방 위쪽, [com.santacut.domain.roast.model.RecapNumbers.organizerLike])가 있을 때만 그대로 두고,
     * 없으면 판 깔기를 뺀 가장 높은 항목의 차분한 유형으로 바꾼다(13차: 1:1·말수 적은 사람에게 붙었다). 판 깔기 점수가 [MIN_ORGANIZER_COOPERATION]점에 못 미쳐도
     * 같은 식으로 바꾼다(15차: 숙소 고르기를 미리 거절한 석탄 덱 사람이 말풍선만 방 1위라 '총대 메는 애'가 붙었다). 그 밖의 유형은 그대로다.
     */
    fun gatedBy(shortReplier: Boolean, dimensions: ScoreComponents, organizer: Boolean = true): Archetype = when {
        this == GRINCH_APPRENTICE && !shortReplier -> byDimension(dimensions.rankedDimensions().first(), playful = false)
        this == WORKSHOP_ELF && (!organizer || dimensions.scoreOf(ScoreDimension.COOPERATION_SHARING) < MIN_ORGANIZER_COOPERATION) ->
            byDimension(dimensions.rankedDimensions().firstOrNull { dimension -> dimension != ScoreDimension.COOPERATION_SHARING } ?: ScoreDimension.CARE_EMPATHY, playful = false)
        else -> this
    }

    companion object {
        /** 가장 높은 항목과 가장 낮은 항목의 차이가 이보다 작아야 균형형이다. 네 항목이 사실상 같을 때만이다. */
        val BALANCED_SPREAD = BigDecimal(3)

        /** 위 두 항목 점수 차이가 이 이상이면 수축 노이즈와 상관없이 가장 높은 항목의 유형이다. */
        val CLEAR_LEAD_GAP = BigDecimal(7)

        /** '총대 메는 애'로 부르는 판 깔기(협력) 점수의 하한. 이보다 낮으면 말풍선이 방 위쪽이어도 판을 깔았다고 보지 않는다. */
        val MIN_ORGANIZER_COOPERATION = BigDecimal(60)

        /** 균형형에서 항목 평균이 이 이상이면 육각형 인간, 아래면 ㅇㅇ만 치는 애다. */
        val BALANCED_HIGH_AVERAGE = BigDecimal(60)

        /**
         * 항목 점수 [components]와 장난기 [playfulness]로 유형을 고른다. 가장 높은 항목과 가장 낮은 항목의 차이가 [BALANCED_SPREAD]보다 작을 때만 균형형이고,
         * 아니면 가장 높은 항목의 유형이다. 위 두 항목 차이가 [CLEAR_LEAD_GAP]보다 작으면 수축 전 평균 [rawMeans]의 순서로 가장 높은 항목을 고른다.
         * 수축 무게는 모델이 답한 기회 수에 따라 흔들리므로, 같은 대화가 기회 수 차이만으로 유형이 바뀌지 않게 하려는 것이다.
         * [rawMeans]가 없는 예전 평가는 [components]로 가른다.
         * 장난기가 [playfulnessSplit](참가자 중앙값)보다 크면 장난기 높음이다. 장난기를 모르는 예전 평가는 낮음으로 본다.
         */
        fun of(components: ScoreComponents, playfulness: Int?, playfulnessSplit: Int, rawMeans: ScoreComponents? = null): Archetype {
            val playful = (playfulness ?: playfulnessSplit) > playfulnessSplit
            if (components.spread() < BALANCED_SPREAD) return balanced(components.average())
            val basis = if (components.leadGap() >= CLEAR_LEAD_GAP || rawMeans == null) components else rawMeans
            return byDimension(basis.rankedDimensions().first(), playful)
        }

        /** 상수 이름 [name]의 유형. 모르는 이름이나 null이면 null이다. */
        fun ofName(name: String?): Archetype? = name?.let { code -> runCatching { valueOf(code) }.getOrNull() }

        private fun balanced(average: BigDecimal): Archetype =
            if (average >= BALANCED_HIGH_AVERAGE) SANTA_CANDIDATE else GRINCH_APPRENTICE

        private fun byDimension(top: ScoreDimension, playful: Boolean): Archetype = when (top) {
            ScoreDimension.CARE_EMPATHY -> if (playful) HOT_COCOA_COURIER else FIREPLACE_KEEPER
            ScoreDimension.POSITIVITY_SUPPORT -> if (playful) CAROL_LEADER else TREE_TOP_STAR
            ScoreDimension.RESPECTFUL_COMMUNICATION -> if (playful) MANNER_SNOWMAN else GIFT_WRAPPER
            ScoreDimension.COOPERATION_SHARING -> if (playful) RUDOLPH_DRIVER else WORKSHOP_ELF
        }
    }
}
