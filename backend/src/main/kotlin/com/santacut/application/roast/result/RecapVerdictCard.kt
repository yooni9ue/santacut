package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.global.model.SeoulTime
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind
import java.math.BigDecimal
import java.time.Instant

/**
 * 판정 카드. 큰 글자(착한 아이, 나쁜 아이)와 점수·컷 거리 칩, 선물 도착일 칩, AI 한 줄을 싣는다.
 *
 * @property verdict 큰 글자. 선물이면 "착한 아이", 석탄이면 "나쁜 아이"다.
 * @property cutDistance 컷 거리 표시("+8.73", "-3.20")
 * @property cutDistanceValue 컷 거리 숫자(점)
 * @property grade 구간 이름
 * @property gradeCode 구간 코드([com.santacut.domain.analysis.model.GiftGrade] 이름)
 * @property verdictLine AI 한 줄(24자 이하, 옛 결과는 더 길 수 있다)
 * @property deliveryEta 선물 도착 예정 시각. 석탄이거나 순위 계산 전이면 null이다. 배송 순서로 정한 시각의 분을 같은 시 안에서 시드로 흩은 것이다([of]).
 * @property deliveryLabel 선물 도착 표시(한국 시각, 예: "12월 25일 새벽 2:24", [DossierFormat.deliveryLabel]). [deliveryEta]가 없으면 null이다.
 * @property stamp 도장 문구(등급마다 다르다, [GiftVerdict.stamp])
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
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.VERDICT

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.VERDICT, scoreText, top.rank, top.topPercent, verdict = verdict, passed = passed, grade = grade,
        cutDistance = cutDistance, verdictLine = verdictLine, deliveryEta = deliveryEta?.toString(),
    )

    companion object {
        private const val HUNDREDTHS_SCALE = 2
        private const val MINUTES_PER_HOUR = 60

        /** [eta]의 분을 같은 시 안에서 [seed]만큼 돌린 시각. 시드 0이면 그대로다. */
        private fun jittered(eta: Instant, seed: Int): Instant {
            val local = eta.atZone(SeoulTime.ZONE)
            return local.withMinute((local.minute + seed.mod(MINUTES_PER_HOUR)) % MINUTES_PER_HOUR).toInstant()
        }

        /**
         * 판정 [gift]와 AI 한 줄 [verdictLine], 도착 예정 시각 [eta](순위 계산 전이면 null)로 만든다. 도착 시각은 배송 순서(순위)만으로 정해져 다른 사람과
         * 같은 분('12월 25일 새벽 1:14')이 찍히기 쉬워, 참가자 시드 [seed]로 같은 시 안에서 분을 흩는다(날짜와 시는 그대로라 순위 표의 도착 날짜와 어긋나지 않는다).
         */
        fun of(gift: GiftVerdict, verdictLine: String, eta: Instant?, seed: Int = 0): RecapVerdictCard {
            val delivery = eta?.takeIf { gift.passed }?.let { value -> jittered(value, seed) }
            return RecapVerdictCard(
                0, gift.childLabel(), gift.passed, BigDecimal.valueOf(gift.hundredths.toLong(), HUNDREDTHS_SCALE), GiftVerdict.CUT_POINTS,
                gift.cutDistanceText(), BigDecimal.valueOf(gift.cutDistanceHundredths().toLong(), HUNDREDTHS_SCALE), gift.grade().label,
                gift.grade().name, verdictLine, delivery, delivery?.let(DossierFormat::deliveryLabel), gift.stamp(),
            )
        }
    }
}
