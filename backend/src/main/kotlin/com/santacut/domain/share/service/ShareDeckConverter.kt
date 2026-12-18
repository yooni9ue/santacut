package com.santacut.domain.share.service

import com.santacut.domain.share.model.RecapDeck
import com.santacut.domain.share.model.RecapDeckBand
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckHighlight
import com.santacut.domain.share.model.RecapDeckKind
import com.santacut.domain.share.model.RecapDeckSidePick
import com.santacut.infrastructure.share.render.ShareDeck
import com.santacut.infrastructure.share.render.ShareSlide
import com.santacut.infrastructure.share.render.ShareSlideRow
import com.santacut.infrastructure.share.render.ShareSlideRows
import com.santacut.infrastructure.share.render.ShareSlides

/**
 * 저장 형식 2판 리캡 카드 덱을 공개 페이지에 그릴 표시 값으로 바꾼다. 렌더러는 도메인 모델을 받지 않으므로 표시 문자열만 넘긴다.
 * 모든 카드 상단에 순위 바(`전국 N등 · 상위 P%`)를 붙인다. 1판 덱은 [ShareDeckV1Converter]가 그린다.
 */
object ShareDeckConverter {
    private const val EMPTY = ""
    private const val GRADE_LABEL = "구간"
    private const val CUT_LABEL = "컷 거리"
    private const val ETA_LABEL = "선물 도착 예정"
    private const val QUOTE_LABEL = "본인 말"
    private const val CHIP_LABEL = "칩"
    private const val TITLE_LABEL = "칭호"
    private const val ARCHETYPE_LABEL = "산타 유형"
    private const val TRAIT_LABEL = "특징"
    private const val POINT_SUFFIX = "점"
    private const val ORDINAL_SEPARATOR = " "
    private const val FIRST_ORDINAL = 1
    private const val CURRENT_BAND = "◀ 여기"
    private const val QUOTE_OPEN = "“"
    private const val QUOTE_CLOSE = "”"
    private const val HASH = "#산타컷 #"
    private const val RANK_PREFIX = "전국 "
    private const val RANK_SUFFIX = "등"
    private const val TOP_SEPARATOR = " · 상위 "
    private const val PERCENT = "%"
    private const val BEST_NICE_LABEL = "올해의 착한 짓"
    private const val WORST_NAUGHTY_LABEL = "올해의 나쁜 짓"
    private const val PICK_SEPARATOR = " · "
    private const val REASON_LABEL = "이유"

    fun of(deck: RecapDeck): ShareDeck = ShareDeck(deck.isGift(), ShareSlides(deck.cards.convertEach(::slideOf)))

    private fun slideOf(card: RecapDeckCard): ShareSlide = when (card.kind) {
        RecapDeckKind.NUMBERS -> slide(card, card.teaser.orEmpty()).copy(rows = numbersRows(card))
        RecapDeckKind.STAT -> slide(card, card.teaser.orEmpty()).copy(rows = statRows(card))
        RecapDeckKind.VERDICT -> slide(card, card.verdict.orEmpty()).copy(rows = verdictRows(card))
        RecapDeckKind.CUTLINE -> slide(card, card.grade.orEmpty()).copy(rows = cutlineRows(card))
        RecapDeckKind.REASON, RecapDeckKind.CUT, RecapDeckKind.KEEP ->
            slide(card, card.label.orEmpty()).copy(label = evidenceLabelOf(card), rows = evidenceRows(card))
        RecapDeckKind.PERSONA -> slide(card, card.title.orEmpty()).copy(label = card.kicker ?: card.kind.label, rows = personaRows(card))
        RecapDeckKind.CONCLUSION -> slide(card, card.grade.orEmpty()).copy(rows = conclusionRows(card))
        RecapDeckKind.JUDGMENT, RecapDeckKind.NICE_TOP, RecapDeckKind.NAUGHTY_TOP, RecapDeckKind.SCORE_BREAKDOWN, RecapDeckKind.ROOM_TITLES,
        RecapDeckKind.SCENE_OF_YEAR, RecapDeckKind.ACTIVITY, RecapDeckKind.RELATION, RecapDeckKind.GIFT_SENTENCE, RecapDeckKind.SHARE_SUMMARY,
        RecapDeckKind.GROUP_TABLE,
        -> slide(card, card.title.orEmpty()).copy(rows = judgmentRows(card))
    }

    /**
     * 근거 카드 키커. 착한 짓·나쁜 짓 덱(쪽 [RecapDeckCard.side]가 있는 덱)은 저장한 키커에 순번이 이미 들어 있어 그대로 쓴다(착한 짓 2).
     * 그 전 덱은 저장한 상 부문 키커에 같은 종류 둘째 장부터 순번을 붙이고, 더 옛 덱은 `선물 받는 이유 1`처럼 종류 이름과 순번이다.
     */
    private fun evidenceLabelOf(card: RecapDeckCard): String {
        val ordinal = card.ordinal ?: FIRST_ORDINAL
        if (card.side != null && card.kicker != null) return card.kicker
        return card.kicker?.let { kicker -> if (ordinal > FIRST_ORDINAL) kicker + ORDINAL_SEPARATOR + ordinal else kicker }
            ?: (card.kind.label + ORDINAL_SEPARATOR + ordinal)
    }

    private fun slide(card: RecapDeckCard, headline: String): ShareSlide =
        ShareSlide(card.kind.name, card.kind.label, card.scoreText, headline, topBar = topBarOf(card))

    /**
     * 저장한 순위 표시(`rankLabel`, 로그인 리캡과 같은 글)를 그대로 쓴다. 그 필드 전에 저장한 카드는 `전국 N등 · 상위 P%`로 만들고,
     * 상위 비율이 없으면(참가자 100명 미만) `전국 N등`만 쓴다. 공유할 때 순위가 없었으면 null이다.
     */
    private fun topBarOf(card: RecapDeckCard): String? {
        card.rankLabel?.let { label -> return label }
        val rank = card.rank ?: return null
        val percent = card.topPercent?.let { value -> "$TOP_SEPARATOR$value$PERCENT" }.orEmpty()
        return "$RANK_PREFIX$rank$RANK_SUFFIX$percent"
    }

    /**
     * 숫자 카드. 첫 박자 문구를 제목으로 두고 그 아래 큰 숫자, 비교·연속 한 줄, 입버릇 순위, 시간대 한 줄, 보조 사실, 산타 혼잣말을 차례로 둔다.
     * 순위와 시간대 한 줄은 덱 도입부를 한 장으로 합친 2026-12-15부터 싣고, 그 전에 공유한 덱은 비어 옛 모습 그대로다. 서버 페이지는 연출과 그래프 없이 마지막 상태로 그린다.
     */
    private fun numbersRows(card: RecapDeckCard): ShareSlideRows = ShareSlideRows(
        (listOfNotNull(card.bigValue, card.comparison, card.streakLine) + card.ranking.orEmpty() + listOfNotNull(card.peakLine) + card.details.orEmpty() + listOfNotNull(card.santaAside))
            .map { text -> ShareSlideRow(EMPTY, text) },
    )

    /** 기록 카드. 첫 박자 문구를 제목으로 두고 큰 값, 한 줄, 비교, 덧붙는 사실, 입버릇 순위, 보조 사실, 산타 혼잣말을 차례로 둔다. 그래프와 연출은 서버 페이지에서 그리지 않는다. */
    private fun statRows(card: RecapDeckCard): ShareSlideRows = ShareSlideRows(
        (listOfNotNull(card.bigValue, card.caption, card.comparison, card.secondaryLine) + card.ranking.orEmpty() + card.details.orEmpty() + listOfNotNull(card.santaAside))
            .map { text -> ShareSlideRow(EMPTY, text) },
    )

    /** 판정 카드. 새 덱은 첫 박자, 배송 한 줄과 미니 컷 표(여섯 칸)를 더 싣는다. 옛 덱은 그 값이 없어 전과 같다. */
    private fun verdictRows(card: RecapDeckCard): ShareSlideRows = ShareSlideRows(
        listOfNotNull(
            card.teaser?.let { ShareSlideRow(EMPTY, it) },
            card.verdictLine?.let { ShareSlideRow(EMPTY, it) },
            card.grade?.let { ShareSlideRow(GRADE_LABEL, it) },
            card.cutDistance?.let { ShareSlideRow(CUT_LABEL, it + POINT_SUFFIX) },
            card.displayDeliveryEta()?.let { ShareSlideRow(ETA_LABEL, it) },
            card.deliveryNote?.let { ShareSlideRow(EMPTY, it) },
        ) + card.bands?.convertEach(::bandRow).orEmpty(),
    )

    /** 캐릭터 카드. 칭호를 제목으로 두고 한 줄, 특징, 산타 유형, 대표 말풍선을 차례로 둔다. */
    private fun personaRows(card: RecapDeckCard): ShareSlideRows = ShareSlideRows(
        listOfNotNull(card.personaLine?.let { ShareSlideRow(EMPTY, it) }) +
            card.traits.orEmpty().map { trait -> ShareSlideRow(TRAIT_LABEL, trait) } +
            listOfNotNull(
                card.archetypeName?.let { ShareSlideRow(ARCHETYPE_LABEL, it) },
                card.rarityLine?.let { ShareSlideRow(EMPTY, it) },
                card.heroQuote?.let { ShareSlideRow(QUOTE_LABEL, QUOTE_OPEN + it + QUOTE_CLOSE) },
            ),
    )

    /** 심판 덱 카드(카드 내용 20판). 제목 아래 판정 글자, 착한 짓·나쁜 짓 이유(22판), 한 줄, 본인 말풍선, 서버가 만든 표시 줄을 차례로 둔다. */
    private fun judgmentRows(card: RecapDeckCard): ShareSlideRows = ShareSlideRows(
        listOfNotNull(
            card.verdict?.let { ShareSlideRow(EMPTY, it) },
            card.reason?.let { ShareSlideRow(REASON_LABEL, it) },
            card.line?.let { ShareSlideRow(EMPTY, it) },
            card.quote?.let { ShareSlideRow(QUOTE_LABEL, QUOTE_OPEN + it + QUOTE_CLOSE) },
            card.chipText?.let { ShareSlideRow(CHIP_LABEL, it) },
        ) + card.details.orEmpty().map { text -> ShareSlideRow(EMPTY, text) },
    )

    private fun cutlineRows(card: RecapDeckCard): ShareSlideRows = ShareSlideRows(
        listOfNotNull(card.bandDetail?.let { ShareSlideRow(EMPTY, it) }) + card.bands?.convertEach(::bandRow).orEmpty(),
    )

    private fun bandRow(band: RecapDeckBand): ShareSlideRow =
        ShareSlideRow(band.range, if (band.current) "${band.label} $CURRENT_BAND" else band.label)

    private fun evidenceRows(card: RecapDeckCard): ShareSlideRows = ShareSlideRows(
        listOfNotNull(
            card.quote?.let { ShareSlideRow(QUOTE_LABEL, QUOTE_OPEN + it + QUOTE_CLOSE) },
            card.chipText?.let { ShareSlideRow(CHIP_LABEL, it) },
            card.line?.let { ShareSlideRow(EMPTY, it) },
            card.dimTag?.let { ShareSlideRow(EMPTY, it) },
        ),
    )

    private fun conclusionRows(card: RecapDeckCard): ShareSlideRows = ShareSlideRows(
        listOfNotNull(
            card.title?.let { ShareSlideRow(TITLE_LABEL, it) },
            card.archetypeName?.let { ShareSlideRow(ARCHETYPE_LABEL, it) },
            card.heroQuote?.let { ShareSlideRow(QUOTE_LABEL, QUOTE_OPEN + it + QUOTE_CLOSE) },
            card.heroChipText?.let { ShareSlideRow(CHIP_LABEL, it) },
            card.bestNice?.let { pick -> ShareSlideRow(BEST_NICE_LABEL, pickText(pick)) },
            card.worstNaughty?.let { pick -> ShareSlideRow(WORST_NAUGHTY_LABEL, pickText(pick)) },
        ) + card.highlights?.convertEach(::highlightRow).orEmpty() +
            listOfNotNull(
                card.finalLine?.let { ShareSlideRow(EMPTY, it) },
                card.friendCall?.let { call -> ShareSlideRow(EMPTY, call + ORDINAL_SEPARATOR + HASH + card.bandTag.orEmpty()) },
            ),
    )

    /** 요약 칸의 착한 짓·나쁜 짓 한 줄. 상 이름 뒤에 말풍선(없으면 칩)을 붙인다. */
    private fun pickText(pick: RecapDeckSidePick): String =
        listOfNotNull(pick.label, pick.quote?.let { QUOTE_OPEN + it + QUOTE_CLOSE } ?: pick.chipText).joinToString(PICK_SEPARATOR)

    private fun highlightRow(highlight: RecapDeckHighlight): ShareSlideRow = ShareSlideRow(highlight.label, highlight.value)
}
