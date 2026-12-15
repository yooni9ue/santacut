package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind
import java.math.BigDecimal
import java.time.Instant

/**
 * 판정 카드. 덱 뒤쪽(캐릭터 카드 다음, 결론 앞)에서 첫 박자 [teaser] 다음에 판정을 가볍게 보인다. 큰 글자(착한 아이, 내년 유망주)와 점수·컷 거리 칩, 선물 도착일 칩, AI 한 줄을 싣는다.
 *
 * @property verdict 큰 글자. 선물이면 "착한 아이", 컷 아래면 "내년 유망주"다.
 * @property cutDistance 컷 거리 표시("+8.73", "-3.20")
 * @property cutDistanceValue 컷 거리 숫자(점)
 * @property grade 구간 이름
 * @property gradeCode 구간 코드([com.santacut.domain.analysis.model.GiftGrade] 이름)
 * @property verdictLine AI 한 줄(작가 프롬프트 20판부터 28자 이하, 그 전에는 24자 이하. 옛 결과는 더 길 수 있다)
 * @property deliveryEta 선물 도착 예정 시각. 컷 아래이거나 순위 계산 전이면 null이다.
 * @property deliveryLabel 선물 도착 표시(한국 시각, 날짜·때 이름·12시간제 시분, 예: "12월 25일 새벽 2:24", [DossierFormat.deliveryLabel]). [deliveryEta]가 없으면 null이다.
 * @property stamp 도장 문구(등급마다 다르다, [GiftVerdict.stamp])
 * @property teaser 첫 박자 문구(서버 상수, [GiftVerdict.VERDICT_TEASER])
 * @property bandPosition 미니 컷 표에서 내 칸의 자리(0부터, 0이 가장 높은 구간)
 * @property bands 미니 컷 표 여섯 칸(옛 컷 표 카드의 표를 이 카드에 작게 싣는다)
 * @property deliveryNote 컷 아래 덱의 배송 한 줄(서버 상수, [GiftVerdict.deliveryNote]). 선물 덱이면 null이다.
 */
data class RecapVerdictCard(
    override val index: Int,
    val verdict: String,
    val passed: Boolean,
    val score: BigDecimal,
    val cut: Int,
    val cutDistance: String,
    val cutDistanceValue: BigDecimal,
    val grade: String,
    val gradeCode: String,
    val verdictLine: String,
    val deliveryEta: Instant?,
    val deliveryLabel: String?,
    val stamp: String,
    val teaser: String,
    val bandPosition: Int,
    val bands: RecapBandResults,
    val deliveryNote: String?,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.VERDICT

    /** 올해 선물을 받는 착한 아이인지. 판정([passed])과 같다. 화면이 착한 아이·나쁜 아이 표시를 이 값으로 고른다. */
    val giftEligible: Boolean get() = passed

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.VERDICT, scoreText, top.rank, top.topPercent, top.cardLabel(), verdict = verdict, passed = passed, grade = grade,
        cutDistance = cutDistance, verdictLine = verdictLine, deliveryEta = deliveryEta?.toString(), bands = bands.toDeckBands(), teaser = teaser,
        bandPosition = bandPosition, deliveryNote = deliveryNote, giftEligible = giftEligible, deliveryLabel = deliveryLabel, stamp = stamp,
    )

    companion object {
        private const val HUNDREDTHS_SCALE = 2

        /** 판정 [gift]와 AI 한 줄 [verdictLine], 도착 예정 시각 [eta](순위 계산 전이면 null)로 만든다. */
        fun of(gift: GiftVerdict, verdictLine: String, eta: Instant?): RecapVerdictCard {
            val delivery = eta?.takeIf { gift.passed }
            val grade = gift.grade()
            return RecapVerdictCard(
                0, gift.childLabel(), gift.passed, BigDecimal.valueOf(gift.hundredths.toLong(), HUNDREDTHS_SCALE), GiftVerdict.CUT_POINTS,
                gift.cutDistanceText(), BigDecimal.valueOf(gift.cutDistanceHundredths().toLong(), HUNDREDTHS_SCALE), grade.label,
                grade.name, verdictLine, delivery, delivery?.let(DossierFormat::deliveryLabel), gift.stamp(), GiftVerdict.VERDICT_TEASER, grade.ordinal,
                RecapBandResults.of(grade), gift.deliveryNote(),
            )
        }
    }
}
