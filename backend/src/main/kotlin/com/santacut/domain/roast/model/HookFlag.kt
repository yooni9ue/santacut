package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonValue

/**
 * 말풍선 하나가 웃음 재료로 쓸 만하다는 서버 표시(리캡 13차, 작가 프롬프트 18판). 골드 덱 카드 절반 넘게가 펀치를 대화 안에서 가져왔다:
 * 바로 다음 다른 사람 답이 그 말을 뒤집거나('2분 만에 … 또 잠' → '안 잠 화장실'), 본인 앞뒤 말이 그 말과 어긋나거나, 본인 다음 말이 그 말을 바로 실행했다.
 * 작가 입력의 hooks와 편집 입력에 이 표시를 싣고, 칩마다 표시 붙은 줄을 앞세운다([LineHooks]).
 *
 * @property key 입력 JSON에 싣는 이름
 * @property weight 줄을 앞세우는 무게. 다른 사람이 뒤집은 줄이 가장 앞이다.
 */
enum class HookFlag(@get:JsonValue val key: String, val weight: Int) {
    /**
     * 본인이 한 말을 창 안의 본인 다음 말이 스스로 뒤집는다(23판). '랭은 양심상 못돌림' 뒤 '근데 일반겜에서 펜타킬함', '내가 또 해야됨?' 뒤 '예약 7시'.
     * 17차 심사에서 점수를 가장 많이 받은 문장이 모두 이런 자기모순 장면이라 가장 앞세운다.
     */
    SELF_CONTRADICTION("self_contradiction", 5),

    /** 바로 다음 다른 사람 메시지가 이 말을 되묻거나 바로잡거나 뒤집는다. */
    REPLY_FLIP("reply_flip", 4),

    /** 본인 바로 앞뒤 말이 이 말과 어긋난다. */
    SELF_FLIP("self_flip", 3),

    /** 본인 다음 말이 이 말을 곧바로 실행한다. */
    FOLLOW_THROUGH("follow_through", 2),

    /** 이 줄이 센 칩 숫자(남들보다 크게 잦은 입버릇)의 한 번이다. 칩 숫자를 펀치로 쓸 수 있다. */
    CHIP_NUMBER("chip_number", 1),
}
