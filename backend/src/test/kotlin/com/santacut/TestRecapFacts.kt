package com.santacut

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreComponents
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.dossier.model.KindWords
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.roast.model.BlockedWords
import com.santacut.domain.roast.model.ChipDirection
import com.santacut.domain.roast.model.DeckFacts
import com.santacut.domain.roast.model.LineQuote
import com.santacut.domain.roast.model.LineQuotes
import com.santacut.domain.roast.model.PhraseFactSpec
import com.santacut.domain.roast.model.RoastBrief
import com.santacut.domain.roast.model.RoastChip
import com.santacut.domain.roast.model.RoastFact
import com.santacut.domain.roast.model.RoastFacts
import com.santacut.domain.roast.model.RoastLine
import com.santacut.domain.roast.model.RoastLines
import com.santacut.domain.roast.model.RoastQuotes
import com.santacut.domain.roast.model.RoastSlots
import com.santacut.domain.roast.model.RoastTopics
import com.santacut.domain.roast.model.StatCardHints
import com.santacut.domain.roast.model.ThanksFactSpec
import java.time.LocalDateTime

/**
 * 리캡 5차 심사 회귀 테스트가 함께 쓰는 사실·입력 조립 도구. 사실은 실제 리소스(roast/facts.json, 조서 사전)의 규칙으로 만들고,
 * 말풍선은 합성 대화(pusher·roaster 페르소나)의 본인 말을 옮긴 것이다. 실제 대화는 쓰지 않는다.
 */
object TestRecapFacts {
    private val catalog = TestRoasts.catalog

    /** 석탄 덱 점수(49 이하, 석탄 당첨 구간). */
    const val COAL = 3569

    /** 석탄 덱 근거 카드 자리: 깎인 말 셋, 살아남은 말 하나. */
    val COAL_SLOTS = RoastSlots(0, 3, 1)

    /** 백분위 [percentile]에서 값 [value]를 읽은 지표 [key]의 사실. 백분위가 밋밋하면 null이다. */
    fun metricOrNull(key: String, value: Double, percentile: Double): RoastFact? {
        val spec = checkNotNull(catalog.facts.find(key)) { key }
        val metricSpec = TestRoasts.dossier.metrics.toList().first { candidate -> candidate.key == key }
        return spec.factOf(MetricReading(checkNotNull(DossierMetric.ofKey(key)), metricSpec, value, percentile))
    }

    fun metric(key: String, value: Double, percentile: Double): RoastFact = checkNotNull(metricOrNull(key, value, percentile)) { key }

    /** 입버릇 [key]('[display]') 사실. 방향과 영역 태그 항목은 facts.json의 praise·negative 목록과 praise_dimension·cut_dimension을 따른다. */
    fun phrase(key: String, display: String, count: String = "43번"): RoastFact {
        val direction = catalog.phrase.directionOf(key)
        return RoastFact(
            PhraseFactSpec.KEY_PREFIX + key, "'$display'라고 보낸 횟수", "남들보다 훨씬 많음", catalog.phrase.group,
            RoastChip(catalog.phrase.chipLabel.replace(PhraseFactSpec.QUOTE, display), count), 0.8, direction = direction,
            dimension = if (direction == ChipDirection.BAD) catalog.phrase.cutDimension else catalog.phrase.praiseDimension,
            cutDimension = if (direction == ChipDirection.GOOD) catalog.phrase.praiseDimension else catalog.phrase.cutDimension,
        )
    }

    /** '고마워' 0번 사실. */
    fun thanks(): RoastFact = RoastFact(
        ThanksFactSpec.KEY, catalog.thanks.meaning, catalog.thanks.level, catalog.thanks.group, RoastChip("'고마워'", "0번"),
        direction = ChipDirection.BAD, dimension = catalog.thanks.dimension,
    )

    /**
     * 본인 줄 [lines](번호는 1부터)와 사실 [facts]로 만든 작가 입력. 대체 마지막 한 줄 후보(펀치 틀)는 싣지만 작가에게 정해 주는 틀은 비운다.
     * 펀치 틀은 [seed]로 고르고, 인용 후보는 [quotes]다. [suggested]가 0보다 크면 운영처럼 앞 틀 그만큼을 작가에게 정해 준다.
     * 따뜻한 말 사전 [kinds]를 주면 따뜻한 말 칩의 말풍선 조건을 운영처럼 본다.
     */
    fun briefOf(
        hundredths: Int,
        facts: List<RoastFact>,
        lines: List<String> = emptyList(),
        slots: RoastSlots = COAL_SLOTS,
        seed: Int = 0,
        quotes: List<String> = emptyList(),
        suggested: Int = 0,
        kinds: KindWords? = null,
        transcript: Boolean = false,
        partners: Int? = null,
        times: List<LocalDateTime> = emptyList(),
        statCards: StatCardHints = StatCardHints.EMPTY,
        deckFacts: DeckFacts = DeckFacts.EMPTY,
        dimensions: ScoreComponents? = null,
    ): RoastBrief {
        val verdict = GiftVerdict(hundredths)
        val punches = catalog.punch.candidatesFor(verdict, seed)
        val sent = if (transcript) RoastLines(lines.mapIndexed { index, text -> RoastLine(index + 1, times.getOrElse(index) { NOON }, text, emptyList()) }) else RoastLines.EMPTY
        return RoastBrief(
            verdict, RoastFacts(facts), RoastQuotes(quotes), RoastTopics.EMPTY, sent, BlockedWords.EMPTY,
            slang = catalog.rules.slang.allowed, slots = slots,
            lineQuotes = LineQuotes(lines.mapIndexed { index, text -> LineQuote(index + 1, text, times.getOrNull(index)) }),
            statSlots = slots, phrases = TestRoasts.dossier.phrases, punches = catalog.punch.fallbackCandidatesFor(verdict, seed, catalog.rules), suggestedPunches = punches.take(suggested), verdictPunch = catalog.punch.verdictFor(verdict, seed, catalog.rules),
            foreignMarks = catalog.punch.foreignMarksFor(verdict.grade()), examples = catalog.examples, thanksWords = catalog.thanks.words,
            seed = seed, kinds = kinds, partners = partners, statCards = statCards, deckFacts = deckFacts, dimensions = dimensions,
        )
    }

    /** 보낸 시각을 주지 않은 합성 줄의 시각(평일 정오). */
    private val NOON: LocalDateTime = LocalDateTime.of(2026, 3, 4, 12, 0)

    /** 합성 pusher의 석탄 덱 사실(4차 실측 덱): 새벽 출몰률, '했어?', 말풍선 수, '빨리', '고마워' 0번. */
    fun pusherFacts(): List<RoastFact> = listOf(
        metric("night_ratio", 0.41, 99.0), phrase("haeteo_q", "했어?", "33번"), metric("message_count", 500.0, 20.0),
        phrase("ppalri", "빨리", "84번"), thanks(),
    )

    /** 합성 pusher의 본인 말풍선. */
    val PUSHER_LINES = listOf("아직도 안 옴?", "빨리 대답좀", "그래서 언제 됨?", "읽었으면 말을 해", "숙제 다 했어?")

    /** 합성 roaster의 석탄 덱 사실(4차 실측 덱): 따뜻한 말, '축하해', 하루 말풍선, ㅋ 밀도, '뭐임', '고마워' 0번. */
    fun roasterFacts(): List<RoastFact> = listOf(
        metric("kind_words_density", 16.0, 99.0), phrase("chukhahae", "축하해", "39번"), metric("messages_per_day", 2.1, 5.0),
        metric("laugh_density", 33.0, 20.0), phrase("mwoim", "뭐임", "43번"), thanks(),
    )

    /** 합성 roaster의 본인 말풍선. */
    val ROASTER_LINES = listOf("그 옷 뭐임 ㅋㅋㅋ", "아 진짜 노답이네", "축하는 해줄게", "잘했어 인정", "말은 잘하네")
}
