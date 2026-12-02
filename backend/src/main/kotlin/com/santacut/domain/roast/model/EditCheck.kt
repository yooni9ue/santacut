package com.santacut.domain.roast.model

/**
 * 편집이 고른 후보의 장면 사실 확인(작가 프롬프트 21판, 편집 프롬프트 5판). 15차 심사에서 덱 점수를 가장 많이 깎은 것이 장면 오독이었다:
 * '마음만 받을게'를 '다 받겠다'로 뒤집고, 오라는 '와'를 감탄사로 읽고, 신청과 등급 소식의 순서를 바꾸고, 대화에 없는 말을 인용했다.
 * 편집이 필드마다 고른 후보의 장면 주장을 가린 말풍선·앞뒤 창과 맞춰 보고 이 값을 낸다.
 *
 * @property key 응답 JSON의 값
 */
enum class EditCheck(val key: String) {
    /** 장면과 맞는다. 고른 후보(또는 다듬은 문장)를 그대로 쓴다. */
    KEEP("keep"),

    /** 고른 후보가 장면을 잘못 읽어 다듬은 문장으로 고쳤다. 고른 원래 후보는 쓰지 않는다. */
    FIX("fix"),

    /**
     * 이 필드의 후보가 모두 장면을 잘못 읽었다. 이 필드의 원래 후보는 하나도 쓰지 않는다(다듬은 문장이 있으면 그것만 본다).
     * 비운 자리는 남은 고쳐 쓰기 호출이 작가에게 다시 맡긴다(산타의 한마디 포함, [RoastSheet]). 캐릭터 한 줄은 막지 않고 [KEEP]으로 본다.
     * 막은 필드가 [com.santacut.domain.roast.service.RoastService]의 상한을 넘거나 남은 호출이 없으면 막음을 풀고 첫 응답 후보를 쓴다.
     */
    DROP("drop"),
    ;

    companion object {
        /** 응답 값 [key]의 확인. 비었거나 모르는 값이면 [KEEP]이다(편집이 확인을 빠뜨려도 첫 응답을 버리지 않는다). */
        fun of(key: String): EditCheck = entries.firstOrNull { check -> check.key == key.trim().lowercase() } ?: KEEP
    }
}
