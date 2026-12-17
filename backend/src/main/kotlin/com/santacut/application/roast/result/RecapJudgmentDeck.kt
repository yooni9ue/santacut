package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.JudgmentStats
import com.santacut.domain.dossier.model.RoomStanding
import com.santacut.domain.dossier.model.RoomTitle
import com.santacut.domain.dossier.model.SpeakerTally
import com.santacut.domain.roast.model.GiftName
import com.santacut.domain.roast.model.JudgmentType
import com.santacut.domain.roast.model.QuickVerdict
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 심판 덱(리캡 덱 3판, `docs/design/recap-judgment-deck.md`)의 순서와 값. 착한 짓 → 나쁜 짓 → 판정 → 방 칭호 → 장면 → 활동 → 단짝 → 선고 → 요약 → 단체 판정표 순이다.
 * 점수 내역(점수 계산서) 카드는 2026-12-18 오너 요구("점수 계산서 빼")로 싣지 않는다.
 * 카드의 숫자는 모두 서버가 원본 파일에서 센 값(조서 집계, 평가의 항목 점수)이고, 판정 유형·선물·문구는 규칙과 고정 틀로 정해 같은 입력이면 늘 같은 덱이다.
 * 재료가 없는 카드는 빼고 숫자를 지어내 채우지 않는다: 장면·단짝 재료가 없으면 그 카드가, 견줄 칭호가 없으면 방 칭호 카드가 빠진다.
 * 착한 짓·나쁜 짓 카드마다 왜 점수를 올렸는지·깎았는지 쉬운 말 이유([RecapSideTopCard.reason])를 늘 싣는다(2026-12-18 오너 요구 "이유 필수", [reasonOf]).
 * 착한 짓·나쁜 짓은 덱 2판([RecapCards])이 검증·정리한 근거 카드에서 각각 앞 두 장을 옮겨 덱 맨 앞에 둔다(2026-12-17 오너 요구 "착한 짓 나쁜 짓이 제일 첫 순서, 각각 2개씩").
 * 근거 카드가 두 장보다 적은 쪽은 평가의 항목 점수 카드로 채워 쪽마다 늘 두 장이다([filledSide]).
 */
object RecapJudgmentDeck {
    const val VERSION = 3
    const val NICE = "착한 아이"
    const val NAUGHTY = "나쁜 아이"
    private const val SELF = "본인"
    private const val HUNDREDTHS_SCALE = 2
    private const val GROUP_BASIS = "본인 줄은 실제 채점 점수예요. 다른 사람 줄은 말을 채점하지 않고, 서버가 센 말풍선 지분·대화 연 비율·답장 속도·새벽 비율로 낸 규칙 기반 간이 판정이에요."
    private val DIGITS = Regex("\\d+")
    private const val SIDE_PAGES = 2
    private const val DIMENSION_CHIP = " 점수"

    /**
     * 판정 [gift], 최신 평가 [latest], 조서 집계 [stats], 덱 2판 [legacy](대표 근거와 도착 표시를 옮긴다), 순위 [top]으로 덱을 만든다. index는 0부터다.
     */
    fun of(gift: GiftVerdict, latest: Assessment, stats: DossierStats, legacy: RecapCards, top: RecapTopResult): RecapCards {
        val judgment = stats.judgment
        val self = judgment?.self()
        val type = self?.let { found -> JudgmentType.of(found, judgment.speakers) } ?: fallbackType(stats)
        val verdictWord = if (gift.passed) NICE else NAUGHTY
        val evidence = legacy.values.filterIsInstance<RecapEvidenceCard>()
        val scores = latest.dimensionScores()
        val ranked = scores.rankedDimensions()
        val niceShown = evidence.filter { card -> card.side == RecapSide.NICE }.mapNotNull { card -> sideTopOf(card, RecapCardKind.NICE_TOP) }.take(SIDE_PAGES)
        val naughtyShown = evidence.filter { card -> card.side == RecapSide.NAUGHTY }.mapNotNull { card -> sideTopOf(card, RecapCardKind.NAUGHTY_TOP) }.take(SIDE_PAGES)
        val nice = filledSide(niceShown, RecapCardKind.NICE_TOP, ranked, scores, naughtyShown.flatMap(::dimensionsOf).toSet())
        val naughty = filledSide(naughtyShown, RecapCardKind.NAUGHTY_TOP, ranked.reversed(), scores, nice.flatMap(::dimensionsOf).toSet())
        val deliveryLabel = legacy.values.filterIsInstance<RecapVerdictCard>().firstOrNull()?.deliveryLabel?.takeIf { gift.passed }
        val titles = if (judgment != null && self != null) titlesOf(self, judgment) else null
        val giftName = GiftName.of(gift.hundredths, gift.passed, type)
        val cards = listOfNotNull(
            *nice.toTypedArray(),
            *naughty.toTypedArray(),
            judgmentCard(gift, type, verdictWord, rankLabelOf(top, stats)),
            titles,
            judgment?.scene?.let(::sceneOf),
            activityOf(stats),
            judgment?.partner?.let { partner -> RecapRelationCard(0, partner.speaker, partner.exchangeCount, partner.medianReplyMinutes, relationLine(partner.speaker, partner.exchangeCount)) },
            RecapGiftSentenceCard(0, gift.passed, giftName, deliveryLabel, sentenceLine(gift.passed, giftName)),
            RecapShareSummaryCard(0, verdictWord, type.title, titles?.headline, gift.scoreText(), nice.firstOrNull()?.label, naughty.firstOrNull()?.label, deliveryLabel),
            judgment?.takeIf { self != null }?.let { found -> groupTableOf(gift, type, verdictWord, found) },
        )
        return RecapCards(cards.mapIndexed { index, card -> card.at(index) }, legacy.pair)
    }

    private fun judgmentCard(gift: GiftVerdict, type: JudgmentType, verdictWord: String, rankLabel: String): RecapJudgmentCard = RecapJudgmentCard(
        0, gift.passed, verdictWord, points(gift.hundredths), gift.scoreText(), GiftVerdict.CUT_POINTS, points(gift.cutDistanceHundredths()), gift.cutDistanceText(),
        type.title, RecapToneLine(type.lineOf(gift.passed, spicy = false), type.lineOf(gift.passed, spicy = true)), rankLabel,
    )

    /** 방 집계가 없는 옛 조서의 유형. 방 말풍선 1위면 단톡방 확성기, 새벽 비율이 높으면 올빼미, 아니면 무난한 모범생이다. */
    private fun fallbackType(stats: DossierStats): JudgmentType = when {
        stats.room?.leadsRoom() == true -> JudgmentType.CHATTER
        stats.clock.nightRatio >= JudgmentType.OWL_RATIO -> JudgmentType.OWL
        else -> JudgmentType.STEADY
    }

    private fun rankLabelOf(top: RecapTopResult, stats: DossierStats): String {
        val room = stats.room ?: return top.judgmentLabel()
        return "${top.judgmentLabel()} · 방 ${room.memberCount}명 중 말풍선 ${room.selfRank}등"
    }

    /**
     * 착한 짓·나쁜 짓 카드 [shown]이 [SIDE_PAGES]장보다 적으면 항목 점수 카드로 채운다(2026-12-18 오너 요구 "착한 짓 나쁜 짓 2장씩은 무조건 필수").
     * 항목은 [order] 순(착한 짓은 점수 높은 순, 나쁜 짓은 낮은 순)으로 고르고, 이미 다른 카드가 쓴 항목 [taken]과 이 쪽 카드가 쓴 항목은 건너뛴다.
     * 항목이 네 개라 두 쪽 모두 두 장을 채울 수 있다.
     */
    private fun filledSide(shown: List<RecapSideTopCard>, kind: RecapCardKind, order: List<ScoreDimension>, scores: ScoreComponents, taken: Set<ScoreDimension>): List<RecapSideTopCard> {
        val used = taken + shown.flatMap(::dimensionsOf)
        val fills = order.filterNot { dimension -> dimension in used }.take((SIDE_PAGES - shown.size).coerceAtLeast(0)).map { dimension -> dimensionCard(dimension, kind, scores) }
        return shown + fills
    }

    /** 칩이 항목 점수(`공감 점수 90점`)인 카드가 쓴 항목. */
    private fun dimensionsOf(card: RecapSideTopCard): List<ScoreDimension> =
        ScoreDimension.entries.filter { dimension -> card.chipText?.startsWith(dimension.label + DIMENSION_CHIP) == true }

    /** 항목 점수로 만든 착한 짓·나쁜 짓 카드. 숫자는 평가에 저장한 항목 점수를 반올림한 값이고, 이유는 항목 뜻을 푼 서버 틀이다([dimensionReason]). */
    private fun dimensionCard(dimension: ScoreDimension, kind: RecapCardKind, scores: ScoreComponents): RecapSideTopCard {
        val points = scores.scoreOf(dimension).setScale(0, RoundingMode.HALF_UP).toPlainString()
        val chip = "${dimension.label}$DIMENSION_CHIP ${points}점"
        val reason = dimensionReason(dimension, kind == RecapCardKind.NICE_TOP, points)
        return if (kind == RecapCardKind.NICE_TOP) {
            RecapSideTopCard(0, kind, "${dimension.label} 모범상", null, null, null, chip, RecapToneLine("$chip, 산타 장부에 착한 짓으로 적혔어", "${dimension.label} ${points}점, 이건 인정"), reason)
        } else {
            RecapSideTopCard(0, kind, "${dimension.label} 보충상", null, null, null, chip, RecapToneLine("$chip, 산타 장부에 살짝 적혔어", "${dimension.label} ${points}점, 내년엔 좀 더 하자"), reason)
        }
    }

    /**
     * 덱 2판 근거 카드 [card]를 대표 카드로 옮긴다. 보낸 시각을 모르는 말풍선은 싣지 않고, 말풍선도 칩도 없으면 null이다.
     * 매운맛 한 줄은 저장한 작가 문장이되 칩 글자에 없는 숫자가 들었거나 비었으면 서버 틀로 바꾼다. 이유는 [reasonOf]로 만든다.
     */
    private fun sideTopOf(card: RecapEvidenceCard, kind: RecapCardKind): RecapSideTopCard? {
        val quote = card.quote?.takeIf { text -> text.isNotBlank() && card.sentAt != null }
        val chip = card.chipText.ifBlank { null }
        if (quote == null && chip == null) return null
        val nice = kind == RecapCardKind.NICE_TOP
        val written = card.line?.takeIf { line -> line.isNotBlank() && numbersFit(line, chip) }
        val mild = if (nice) "${card.label}, 산타 장부에 착한 짓으로 적혔어" else "${card.label}, 산타 장부에 살짝 적혔어"
        val spicy = written ?: if (nice) "${card.label} 인정, 이건 진짜 착했다" else "${card.label}, 이건 변명 불가"
        return RecapSideTopCard(0, kind, card.label, quote, quote?.let { card.sentAt }, quote?.let { SELF }, chip, RecapToneLine(mild, spicy), reasonOf(card, nice, written, chip, quote))
    }

    /** [text]의 숫자가 모두 칩 글자 [chip]에 있는지. 칩에 없는 숫자를 카드에 싣지 않는다. */
    private fun numbersFit(text: String, chip: String?): Boolean = DIGITS.findAll(text).all { number -> chip?.contains(number.value) == true }

    /**
     * 착한 짓·나쁜 짓 근거 카드의 이유(2026-12-18 오너 요구 "착한 짓 나쁜 짓 카드마다 이유 필수"). 무엇을 했는지와 그래서 어느 항목 점수를 올렸는지·깎았는지를 쉬운 말로 쓴다.
     * 무엇을 했는지는 작가 관찰 문장 [written](칩에 없는 숫자가 없을 때만), 없으면 칩 글자 [chip], 둘 다 없으면 말풍선 [quote]를 가리킨다. 칩 비교 문구(상위 n%급)는 심판 덱이 전역 비율을 쓰지 않아 넣지 않는다.
     * 항목은 칩이 가리키는 항목 점수([RecapEvidenceCard.dimension])이고, 모르면 착한 짓·나쁜 짓 장부에 올랐다고만 쓴다.
     * 말풍선도 작가 문장도 없는 항목 점수 칩(`공감 점수 90점`)이면 항목 카드와 같은 틀([dimensionReason])이다. 칩에 없는 숫자는 넣지 않는다.
     */
    private fun reasonOf(card: RecapEvidenceCard, nice: Boolean, written: String?, chip: String?, quote: String?): String {
        val dimension = card.dimension
        val dimensionChip = ScoreDimension.entries.firstOrNull { entry -> chip?.startsWith(entry.label + DIMENSION_CHIP) == true }
        if (written == null && quote == null && dimensionChip != null) {
            return dimensionReason(dimensionChip, nice, DIGITS.find(chip.orEmpty())?.value)
        }
        val what = written?.trim()?.trimEnd('.', '!', '~')?.let { line -> "$line." } ?: chip?.let { found -> "$found 기록" } ?: "이 말"
        val effect = when {
            dimension != null && nice -> "${dimension.label} 점수를 올렸어요."
            dimension != null -> "${dimension.label} 점수를 깎았어요."
            nice -> "착한 짓으로 산타 장부에 올랐어요."
            else -> "나쁜 짓으로 산타 장부에 적혔어요."
        }
        return if (written != null) "$what 이 행동이 $effect" else "${what}${subjectParticle(what)} $effect"
    }

    /** [word] 뒤에 붙는 주격 조사(받침이 있으면 이, 없으면 가). 한글이 아닌 글자로 끝나면 이다. */
    private fun subjectParticle(word: String): String {
        val last = word.trimEnd().lastOrNull() ?: return "이"
        if (last !in '가'..'힣') return "이"
        return if ((last - '가') % JONG_COUNT == 0) "가" else "이"
    }

    private const val JONG_COUNT = 28

    /**
     * 항목 점수 카드의 이유. 항목 뜻([DIMENSION_MEANING])을 산타가 대화에서 높게(착한 짓) 또는 아쉽게(나쁜 짓) 봐 그 점수가 나왔다고 쓴다.
     * 점수 [points]는 칩에 찍은 값이고, 없으면 숫자 없이 쓴다.
     */
    private fun dimensionReason(dimension: ScoreDimension, nice: Boolean, points: String?): String {
        val meaning = DIMENSION_MEANING.getValue(dimension)
        val score = points?.let { value -> "${dimension.label} 점수 ${value}점" } ?: "${dimension.label} 점수"
        return if (nice) "산타가 대화에서 $meaning 높게 봐 ${score}${subjectParticle(score)} 나왔어요. 그래서 착한 짓으로 쳤어요."
        else "산타가 대화에서 $meaning 아쉽게 봐 ${score}에 그쳤어요. 그래서 나쁜 짓으로 적었어요."
    }

    /** 항목마다 무엇을 보는지(목적격 조사까지). 채점 프롬프트의 항목 뜻을 쉬운 말로 줄였다. */
    private val DIMENSION_MEANING = mapOf(
        ScoreDimension.CARE_EMPATHY to "상대 기분을 살피고 챙기는 말을",
        ScoreDimension.POSITIVITY_SUPPORT to "응원하고 북돋는 말을",
        ScoreDimension.RESPECTFUL_COMMUNICATION to "부드러운 말투와 상대를 존중하는 태도를",
        ScoreDimension.COOPERATION_SHARING to "함께 돕고 나누는 말을",
    )

    private fun titlesOf(self: SpeakerTally, judgment: JudgmentStats): RecapRoomTitlesCard? {
        val standings = RoomTitle.standingsOf(self, judgment.speakers).sortedWith(compareBy(RoomStanding::rank).thenBy { standing -> standing.title.ordinal })
        val best = standings.firstOrNull() ?: return null
        return RecapRoomTitlesCard(
            0, standings.map { standing -> RecapRoomTitle(standing.title.title, standing.rank, standing.of, standing.valueText) },
            "방 ${best.of}명 중 ${best.rank}위 ${best.title.title}",
        )
    }

    private fun sceneOf(scene: com.santacut.domain.dossier.model.SceneTally): RecapSceneCard {
        val (_, month, day) = scene.date.split("-").map(String::toInt)
        return RecapSceneCard(
            0, scene.date, scene.messageCount, scene.lines.map { line -> RecapSceneLine(line.speaker, line.text, line.sentAt) },
            RecapToneLine("${month}월 ${day}일, 이 방이 제일 북적였던 날", "${month}월 ${day}일, 하루에 알림 ${scene.messageCount}번 울린 그날"),
        )
    }

    private fun activityOf(stats: DossierStats): RecapActivityCard? {
        val clock = stats.clock
        val month = clock.busiestMonth ?: return null
        val count = clock.monthly.getOrNull(month - 1) ?: return null
        return RecapActivityCard(
            0, "${month}월", "가장 바빴던 달 · ${count}개",
            clock.monthly.mapIndexed { at, value -> RecapMonthCount(at + 1, value) }, clock.hourly.mapIndexed { hour, value -> RecapHourCount(hour, value) },
        )
    }

    private fun relationLine(partner: String, count: Int): RecapToneLine =
        RecapToneLine("올해 제일 많이 주고받은 사람은 $partner", "$partner 전용 회선 개통, 주고받은 게 ${count}번")

    private fun sentenceLine(passed: Boolean, giftName: String): RecapToneLine =
        if (passed) RecapToneLine("$giftName, 산타 썰매에 실렸어", "$giftName 당첨, 내년에도 이만큼만 하자")
        else RecapToneLine("올해는 석탄, 내년 크리스마스를 노려 보자", "석탄 배송 확정, 굴뚝 청소하고 기다려")

    private fun groupTableOf(gift: GiftVerdict, selfType: JudgmentType, verdictWord: String, judgment: JudgmentStats): RecapGroupTableCard {
        val rows = judgment.speakers.map { tally ->
            if (tally.isSelf()) {
                RecapGroupRow(tally.speaker, verdictWord, gift.scoreText(), selfType.title, true)
            } else {
                val quick = QuickVerdict.of(tally, judgment.speakers)
                RecapGroupRow(tally.speaker, if (quick.passed) NICE else NAUGHTY, "간이 ${quick.points}점", JudgmentType.of(tally, judgment.speakers).title, false)
            }
        }
        return RecapGroupTableCard(0, rows, GROUP_BASIS)
    }

    private fun points(hundredths: Int): BigDecimal = BigDecimal.valueOf(hundredths.toLong(), HUNDREDTHS_SCALE)
}
