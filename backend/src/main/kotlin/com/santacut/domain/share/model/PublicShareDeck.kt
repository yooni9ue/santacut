package com.santacut.domain.share.model

/**
 * 남이 보는 공개 결과 응답에 싣는 공유 카드 덱. 카드는 개인정보를 거른 뒤([RecapDeckCards.forPublic]) 본인 리캡 응답과 같은 snake_case 이름의 JSON 배열로 담는다.
 *
 * @property skin 카드 스킨(GIFT, COAL)
 * @property cardsJson 카드 JSON 배열
 */
data class PublicShareDeck(val skin: String, val cardsJson: String)
