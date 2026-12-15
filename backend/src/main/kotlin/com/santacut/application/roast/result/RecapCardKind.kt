package com.santacut.application.roast.result

/** 리캡 카드 종류. 덱 안 순서는 [RecapCards](2판)와 [RecapJudgmentDeck](심판 덱 3판)이 정한다. JUDGMENT부터는 심판 덱 카드다. */
enum class RecapCardKind {
    NUMBERS,
    STAT,
    REASON,
    CUT,
    KEEP,
    PERSONA,
    VERDICT,
    CONCLUSION,
    JUDGMENT,
    NICE_TOP,
    NAUGHTY_TOP,
    SCORE_BREAKDOWN,
    ROOM_TITLES,
    SCENE_OF_YEAR,
    ACTIVITY,
    RELATION,
    GIFT_SENTENCE,
    SHARE_SUMMARY,
    GROUP_TABLE,
}
