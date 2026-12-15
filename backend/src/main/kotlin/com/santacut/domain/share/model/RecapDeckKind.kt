package com.santacut.domain.share.model

/**
 * 공유 링크에 저장한 리캡 카드 종류(저장 형식 2판). 로그인 사용자 리캡 응답의 카드 `kind`와 같은 이름이고, 저장 JSON에도 이 이름으로 들어간다.
 * 덱 안 순서는 정하지 않는다. 순서는 공유 링크를 만들 때 애플리케이션 계층이 정해 [RecapDeck.cards]에 담는다.
 *
 * @property label 공개 페이지에 보일 카드 종류 이름
 */
enum class RecapDeckKind(val label: String) {
    NUMBERS("올해의 숫자"),
    STAT("올해의 기록"),
    VERDICT("판정"),

    /** 옛 공유 덱에만 있다. 새 덱은 컷 표를 판정 카드에 싣는다. */
    CUTLINE("산타컷 표"),
    REASON("선물 받는 이유"),
    CUT("점수 깎인 말"),
    KEEP("살아남은 말"),
    PERSONA("올해의 캐릭터"),
    CONCLUSION("올해의 결론"),

    /** 심판 덱(리캡 덱 3판, 카드 내용 20판)부터의 카드. */
    JUDGMENT("산타의 판정"),
    NICE_TOP("올해의 착한 짓"),
    NAUGHTY_TOP("올해의 나쁜 짓"),
    SCORE_BREAKDOWN("점수 내역"),
    ROOM_TITLES("방 칭호"),
    SCENE_OF_YEAR("올해의 장면"),
    ACTIVITY("활동 기록"),
    RELATION("올해의 단짝"),
    GIFT_SENTENCE("산타의 선고"),
    SHARE_SUMMARY("판정 요약"),
    GROUP_TABLE("단체 판정표"),
    ;

    companion object {
        /** 저장 JSON의 kind 글자가 2판 종류인지. */
        fun isKnown(name: String): Boolean = entries.any { kind -> kind.name == name }
    }
}
