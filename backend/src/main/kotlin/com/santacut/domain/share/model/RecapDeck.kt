package com.santacut.domain.share.model

import com.fasterxml.jackson.annotation.JsonIgnore
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper

/**
 * 공유 링크를 만든 순간 고정한 리캡 카드 덱(저장 형식 2판). `shares.recap_json`에 `{"version":2,...}` JSON으로 저장한다.
 * 공유해도 되는 카드 값(AI 문장, 서버 숫자, 이름을 가린 본인 말풍선)만 담는다. 원문 대화, 상대 말, 참가자 목록, 프롬프트, 조서 문장은 담지 않는다.
 * 1판으로 저장한 옛 덱은 [RecapDeckV1]이 읽는다.
 *
 * @property version 저장 형식 판([VERSION])
 * @property skin 카드 스킨(GIFT, COAL)
 * @property cards 카드 목록. 로그인 사용자 리캡 응답과 같은 순서다.
 * @property revision 카드 내용 판([REVISION]). 저장 형식([version])은 그대로인데 카드에 싣는 내용 규칙이 바뀌면 올린다. 이 값이 생기기 전에 저장한 덱은 0이다.
 *   다시 쓰는 공유 링크의 덱이 옛 판이면 지금 규칙으로 다시 만들어 바꿔 싣는다([isStale], 16차 리뷰 M1).
 */
data class RecapDeck(
    val version: Int,
    val skin: String,
    val cards: RecapDeckCards,
    val revision: Int = 0,
) {
    @JsonIgnore
    fun isGift(): Boolean = skin == GIFT_SKIN

    companion object {
        /** 지금 저장 형식 판. 카드 필드를 바꾸면 올리고, 옛 판 읽기는 따로 남긴다. */
        const val VERSION = 2

        /**
         * 지금 카드 내용 판. 16차(보조 사실·TOP 5·여섯 칸 요약·덱 규칙)에서 처음 두었고, 17판에서 착한 짓·나쁜 짓 덱(쪽, 보낸 날짜, 요약 칸, 희귀도 줄)으로,
         * 18판에서 판정·결론 카드의 선물 여부(gift_eligible)와 결론 카드의 선물 도착 표시, 착한 짓·나쁜 짓 한 장씩 보장으로 올렸다.
         * 19판에서 착한 짓·나쁜 짓 쪽마다 네 장까지(2026-12-15 오너 요구 "항목 더")와 결론 카드의 요약 목록(topNice, topNaughty)으로 올렸다.
         * 20판에서 심판 덱(리캡 덱 3판: 판정, 착한 짓·나쁜 짓 대표, 점수 내역, 방 칭호, 장면, 활동, 단짝, 선고, 요약, 단체 판정표)으로 올렸다.
         * 심판 덱 카드는 제목([RecapDeckCard.title])과 서버가 만든 표시 줄([RecapDeckCard.details])로 담는다.
         * 21판에서 공개 결과 화면이 본인 결과 화면과 같은 카드로 그리도록 심판 덱 카드의 구조 값(점수 항목, 방 칭호, 장면 본인 줄, 활동 수, 단짝 횟수, 요약 칸, 단체 판정표 줄)과 판정 카드 도장을 더했다.
         * 22판(2026-12-18)에서 착한 짓·나쁜 짓 대표 카드의 이유([RecapDeckCard.reason])를 더하고 점수 내역 카드를 뺐다(오너 요구 "이유 필수", "점수 계산서 빼").
         */
        const val REVISION = 22
        private const val REVISION_FIELD = "revision"
        private const val VERSION_FIELD = "version"
        private const val GIFT_SKIN = "GIFT"
        private const val SKIN = "skin"
        private const val CARDS = "cards"

        /** 저장 JSON [root]가 지금 저장 형식(2판)이면서 옛 카드 내용 판인지. 1판 형식이나 다른 판은 거짓이다. */
        fun isStale(root: JsonNode): Boolean = root.path(VERSION_FIELD).asInt() == VERSION && root.path(REVISION_FIELD).asInt(0) < REVISION

        /** 저장 JSON [root]가 지금 저장 형식(2판)인지. 1판이나 모르는 판은 거짓이다. */
        fun isCurrentFormat(root: JsonNode): Boolean = root.path(VERSION_FIELD).asInt() == VERSION

        fun of(skin: String, cards: RecapDeckCards): RecapDeck = RecapDeck(VERSION, skin, cards, REVISION)

        /** 판을 확인한 뒤의 저장 JSON [root]를 읽는다. 모르는 종류의 카드는 덱 전체를 버리지 않고 그 카드만 건너뛴다. */
        fun from(root: JsonNode, objectMapper: ObjectMapper): RecapDeck =
            RecapDeck(VERSION, root.path(SKIN).asString(), RecapDeckCards.from(root.path(CARDS), objectMapper), root.path(REVISION_FIELD).asInt(0))
    }
}
