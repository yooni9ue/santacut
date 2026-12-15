package com.santacut.application.share.result

import com.santacut.domain.share.model.PublicShareDeck
import com.santacut.domain.share.model.Share
import com.santacut.domain.share.model.ShareLink

/**
 * 남이 보는 공개 결과(공유 링크를 만든 순간 고정한 값). 도착 예정 시각과 전체 참가자 수를 포함하며, 한마디는 본인이 고른 때만 담는다.
 *
 * @property nickname 공유한 참가자 닉네임
 * @property scoreText 총점 표시(82.45)
 * @property rank 공유 당시 순위
 * @property tied 공유 당시 공동 순위였는지
 * @property verdict 공유 당시 판정 제목
 * @property comment 공유 당시 판정 한 줄
 * @property etaDate 선물 도착 예정일(서울 날짜, `yyyy-MM-dd`)
 * @property eta 선물 도착 예정 시각(UTC, ISO-8601)
 * @property participantCount 공유 당시 전체 참가자 수. 이전 링크에는 null이다.
 * @property stage 공유 당시 순위 상태(PREVIEW, FINAL)
 * @property archetypeName 산타 유형 이름. 예전 링크면 null이다.
 * @property topPercent 공유 당시 상위 몇 %. 참가자 100명 미만이었으면 null이다.
 * @property quote 본인이 싣기로 고른 한마디. 고르지 않았으면 null이다.
 * @property sharedAt 공유 링크를 만든 시각(UTC, ISO-8601)
 * @property skin 카드 덱 스킨(GIFT, COAL). 카드 덱이 없으면 null이다.
 * @property cardsJson 개인정보를 거른 카드 JSON 배열. 카드 덱이 없거나 읽을 수 없으면 null이다.
 * @property url 공개 결과 페이지 주소
 * @property imageUrl 1200×630 미리보기 PNG 주소
 */
data class PublicShareResult(
    val nickname: String,
    val scoreText: String,
    val rank: Int,
    val tied: Boolean,
    val verdict: String,
    val comment: String,
    val etaDate: String,
    val eta: String,
    val participantCount: Long?,
    val stage: String,
    val archetypeName: String?,
    val topPercent: Int?,
    val quote: String?,
    val sharedAt: String,
    val skin: String?,
    val cardsJson: String?,
    val url: String,
    val imageUrl: String,
) {
    companion object {
        fun of(share: Share, deck: PublicShareDeck?, link: ShareLink): PublicShareResult = PublicShareResult(
            share.nickname, share.displayScore(), share.rank, share.tied, share.verdict, share.comment, share.etaDate(), share.eta.toString(), share.participantCount, share.stage.name,
            share.archetype?.koreanName, share.topPercent, share.quote, share.sharedAt().toString(), deck?.skin, deck?.cardsJson, link.url, link.imageUrl,
        )
    }
}
