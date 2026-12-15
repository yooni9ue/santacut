package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.MetricReading
import com.santacut.domain.dossier.model.PhraseTally
import java.util.Objects
import kotlin.math.exp
import kotlin.random.Random

/**
 * 작가에게 보내는 사실 목록(8~10개 목표). 앞자리일수록 세게 튀는 사실이고, 앞의 세 사실은 계열이 모두 다르다. JSON에서는 배열 하나로 나간다.
 *
 * 고르는 법: 사실마다 점수 S = 튀는 정도(백분위가 50에서 먼 정도, 0~1) × 편집 무게(facts.json의 weight)를 매긴다.
 * 맨 앞은 근거용 사실 가운데 S가 가장 큰 사실이고(같으면 시드로 정한다), 나머지는 아직 안 나온 계열의 근거용 사실(없으면 중립 사실) 가운데 softmax(S / [TEMPERATURE]) 무게로
 * 시드 뽑기를 되풀이한다. 같은 시드면 늘 같은 사실이 같은 순서로 나온다.
 */
class RoastFacts(private val values: List<RoastFact>) {
    @JsonValue
    fun toList(): List<RoastFact> = values.toList()

    fun keys(): List<String> = values.map(RoastFact::key)

    fun size(): Int = values.size

    fun find(key: String): RoastFact? = values.find { fact -> fact.key == key }

    /** 세게 튀는 사실([RoastFact.score])부터 줄 세운 목록. 조회 때 만드는 서버 카드 후보가 가장 튀는 칩을 먼저 쓰게 한다. */
    fun strongestFirst(): RoastFacts = RoastFacts(values.sortedByDescending(RoastFact::score))

    /** 근거 카드 칩 후보. 순서는 사실 순서다. */
    fun chipFacts(): RoastChipFacts =
        RoastChipFacts(values.map { fact -> RoastChipFact(fact.key, fact.chip, fact.direction, fact.dimension, fact.topic(), fact.cutDimension) })

    /**
     * 작가 입력의 칩 후보와 말풍선 조건. 칩마다 쓸 수 있는 근거 종류(kinds)를 방향([ChipDirection.kindKeys])으로 싣는다.
     * 고마워 칩은 나쁜 쪽이라 점수 깎인 말 후보로만 나가고, 중립 칩은 kinds가 비어 결론 대표 칩으로만 쓴다. [peakHour]는 피크타임 칩 조건에 넣는 가장 바쁜 시다.
     */
    fun chipHints(peakHour: Int? = null): RoastChipHints = RoastChipHints(
        values.map { fact ->
            RoastChipHint(
                fact.key, fact.chip.label, fact.chip.value, fact.quoteRule.hintFor(peakHour, fact.low), fact.direction.kindKeys(),
                lowCount = true.takeIf { fact.chip.isLowCount() },
            )
        },
    )

    /**
     * 이 사람을 가장 잘 말하는 대표 사실(signature). 근거 카드에 쓸 수 있는(중립이 아닌) 사실 가운데 맨 앞이다. [drawn]이 시드로 섞은 뒤
     * 점수(튀는 정도)가 가장 큰 것을 맨 앞에 두므로 가장 튀는 버릇이다. 고마워 칩은 대표 사실이 아니다. 없으면 null이다.
     */
    fun signature(): RoastFact? = values.firstOrNull { fact -> fact.direction.isEvidence() && fact.key != ThanksFactSpec.KEY }

    /**
     * 남들보다 가장 크게 튀는 입버릇 칩(특이도 [RoastFact.specificity]가 가장 큰 입버릇, 고마워 칩 제외). 근거 카드에 쓸 수 없는 중립 입버릇은 뺀다.
     * '노답' 27번(남들의 34배)처럼 이 사람을 가장 잘 말하는 본인 말이라 덱에서 빠지면 안 된다([RoastBrief.signatureKey]). 없으면 null이다.
     */
    fun topPhrase(): RoastFact? = values
        .filter { fact -> fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) && fact.key != ThanksFactSpec.KEY && fact.direction.isEvidence() && fact.specificity > 0.0 }
        .maxByOrNull(RoastFact::specificity)

    /** 근거 카드에 쓸 수 있는 칩 수를 방향별로 센 값. 근거 카드 슬롯 수를 재료로 줄일 때 쓴다([RoastSlots.limitedTo]). */
    fun supply(): ChipSupply = ChipSupply(
        values.count { fact -> fact.direction == ChipDirection.GOOD },
        values.count { fact -> fact.direction == ChipDirection.BAD },
        values.count { fact -> fact.direction == ChipDirection.EITHER },
    )

    /** 버릇을 말하는 글: 칩 이름과 버릇 낱말([RoastFact.topics]). 판정 한 줄이 이 사람 버릇을 한 낱말이라도 말했는지 볼 때 쓴다([TextProblems.mentionsHabit]). */
    fun habitTexts(): List<String> = values.flatMap { fact -> listOf(fact.chip.label) + fact.topics }

    /** 칩 후보 가운데 입버릇 칩의 입버릇 표기. 판정 한 줄이 입버릇 하나만으로 판정 자리를 채웠는지 볼 때 쓴다. */
    fun phrases(): List<String> = values.mapNotNull { fact -> fact.chip.quotedPhrase()?.takeIf { fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) } }

    /**
     * 다른 깎인 말 칩만으로 깎인 말 자리가 다 차면 고마워 칩을 뺀 후보. '고마워' 0번은 구체적인 나쁜 버릇 칩이 모자랄 때만 깎인 말로 쓴다.
     * 깎인 말 슬롯을 다른 나쁜 쪽·양쪽 칩으로 채울 수 있으면 제외한다. 좋은 쪽 슬롯에 양쪽 칩을 먼저 예약하더라도 고마워 칩이 깎인 말 후보로 되돌아오지 않게 한다.
     */
    fun withoutSpareThanks(slots: RoastSlots, lineCount: Int): RoastFacts {
        val others = RoastFacts(values.filterNot { fact -> fact.key == ThanksFactSpec.KEY })
        if (others.size() == size()) return this
        val otherSupply = others.supply()
        val spare = otherSupply.bad + otherSupply.either >= slots.limitedTo(lineCount, supply()).cut
        return if (spare) others else this
    }

    /**
     * 입버릇 칩 표기를 본인이 가장 많이 친 꼴로 바꾼 후보. [formOf]는 입버릇 key의 본인 최다 표면형이다('했어?' 묶음을 '했냐'로 가장 많이 쳤으면 '했냐').
     * 칩 글자와 말풍선이 같은 꼴을 보여 줘야 해서([RoastBrief.quoteHasPhrase]) 사전 대표 표기만 쓰면 본인 말풍선이 칩과 맞지 않는다.
     * 인용할 수 없는 꼴([RoastRules.isQuotable])이거나 표면형을 모르면 그대로 둔다.
     */
    fun shownAs(formOf: (String) -> String?, spec: PhraseFactSpec, rules: RoastRules): RoastFacts = RoastFacts(
        values.map { fact ->
            val key = fact.key.removePrefix(PhraseFactSpec.KEY_PREFIX).takeIf { fact.key.startsWith(PhraseFactSpec.KEY_PREFIX) }
            val form = key?.let(formOf)?.takeIf { shown -> shown != fact.chip.quotedPhrase() && rules.isQuotable(key, shown) }
            if (form == null) fact else fact.copy(meaning = spec.meaning.replace(PhraseFactSpec.QUOTE, form), chip = fact.chip.copy(label = spec.chipLabel.replace(PhraseFactSpec.QUOTE, form)))
        },
    )

    /** 이 후보들에 [other]를 덧붙인다. */
    operator fun plus(other: RoastFacts): RoastFacts = RoastFacts(values + other.values)

    /**
     * 후보에서 계열이 겹치지 않게 [limit]개까지 뽑는다. 맨 앞은 근거 카드에 쓸 수 있는 사실 가운데 점수가 가장 큰 것(대표 사실, 같은 점수끼리는
     * [random]이 섞은 순서)이고, 그런 사실이 없을 때만 중립 사실 가운데 가장 큰 것이다. 그 뒤는 남은 계열의 사실 가운데 softmax(점수 / [TEMPERATURE]) 무게로 하나씩 뽑는다.
     */
    fun drawn(random: Random, limit: Int): RoastFacts {
        val shuffled = values.shuffled(random)
        val first = shuffled.filter { fact -> fact.direction.isEvidence() }.maxByOrNull(RoastFact::score)
            ?: shuffled.maxByOrNull(RoastFact::score) ?: return EMPTY
        return RoastFacts(drawRest(listOf(first), random, limit))
    }

    /**
     * 점수가 큰 [pool]개 가운데 softmax(점수 / [TEMPERATURE]) 무게로 [count]개까지 겹치지 않게 뽑는다.
     * 센 입버릇이 자주 나오되 늘 같은 말만 나오지는 않게 한다.
     */
    fun sampled(random: Random, pool: Int, count: Int): RoastFacts =
        RoastFacts(sampleFrom(values.sortedByDescending(RoastFact::score).take(pool), emptyList(), random, count))

    /** 맨 앞 사실 하나만 든 목록. 비었으면 빈 목록이다. */
    fun head(): RoastFacts = RoastFacts(values.take(1))

    /**
     * 특이도 순으로 줄 세운 입버릇 후보에서 반드시 실을 입버릇. 가장 튀는 입버릇(대표 입버릇)과 깎인 말에 쓸 수 있는 가장 튀는 입버릇이다.
     * 깎인 말 입버릇은 나쁜 쪽('빨리')을 먼저, 없으면 어느 쪽으로도 쓰는 것('뭐임', '했어?')을 고른다. 둘이 같으면 하나다.
     * 시드 뽑기가 '빨리' 84번 같은 재촉 입버릇을 빼 석탄 덱이 본인 말 카드를 잃던 문제를 막는다.
     */
    fun requiredPhrases(): RoastFacts {
        val top = values.firstOrNull() ?: return EMPTY
        val cuttable = values.firstOrNull { fact -> fact.direction == ChipDirection.BAD } ?: values.firstOrNull { fact -> fact.direction == ChipDirection.EITHER }
        return RoastFacts(listOfNotNull(top, cuttable).distinct())
    }

    /** 앞 [count]개. */
    fun take(count: Int): RoastFacts = RoastFacts(values.take(count))

    /** [other]에 든 사실을 뺀 나머지. */
    fun without(other: RoastFacts): RoastFacts = RoastFacts(values.filterNot { fact -> fact in other.values })

    /**
     * 남은 계열에서 하나씩 더 뽑는다. 근거 카드에 쓸 수 있는 사실을 먼저 뽑고, 그런 사실이 남은 계열에 없을 때만 중립 사실(대표 칩 후보)을 뽑는다.
     * [limit]는 근거용 사실 수로만 센다. 중립 사실이 뽑기 몫과 계열을 먼저 차지해 새벽 출몰률 같은 근거용 사실이 빠지지 않게 한다.
     */
    private tailrec fun drawRest(picked: List<RoastFact>, random: Random, limit: Int): List<RoastFact> {
        val usedGroups = picked.map(RoastFact::group).toSet()
        val open = values.filterNot { fact -> fact.group in usedGroups }
        if (picked.count { fact -> fact.direction.isEvidence() } >= limit || open.isEmpty()) return picked
        val evidence = open.filter { fact -> fact.direction.isEvidence() }
        return drawRest(picked + weightedPick(evidence.ifEmpty { open }, random), random, limit)
    }

    private tailrec fun sampleFrom(open: List<RoastFact>, picked: List<RoastFact>, random: Random, count: Int): List<RoastFact> {
        if (picked.size >= count || open.isEmpty()) return picked
        val next = weightedPick(open, random)
        return sampleFrom(open - next, picked + next, random, count)
    }

    /** [open]에서 softmax(점수 / [TEMPERATURE]) 무게로 하나를 뽑는다. */
    private fun weightedPick(open: List<RoastFact>, random: Random): RoastFact {
        val cumulative = open.map { fact -> exp(fact.score / TEMPERATURE) }.runningReduce(Double::plus)
        val target = random.nextDouble() * cumulative.last()
        val index = cumulative.indexOfFirst { bound -> bound > target }
        return open[if (index < 0) open.lastIndex else index]
    }

    companion object {
        val EMPTY = RoastFacts(emptyList())

        /** 계열이 겹치지 않게 뽑는 근거용 사실 수 상한(입버릇 하나 포함, 중립 사실은 세지 않는다). 덧붙는 입버릇까지 근거용 사실은 최대 [MAX_DRAWN_FACTS] + 1개다. */
        const val MAX_DRAWN_FACTS = 8

        /** softmax 온도. 작을수록 점수 큰 사실만 나오고, 클수록 고르게 섞인다. */
        const val TEMPERATURE = 0.2

        /** 입버릇은 점수가 큰 [PHRASE_POOL]개 가운데 [MAX_PHRASE_FACTS]개까지 시드로 고른다. 반드시 실을 입버릇을 더해도 [MAX_PHRASES]개까지다. */
        private const val PHRASE_POOL = 5
        private const val MAX_PHRASE_FACTS = 2
        private const val MAX_PHRASES = 3

        /** 입버릇 표기에서 찾는 지표 버릇 낱말의 최소 길이. 한 글자 낱말은 아무 말에나 들어 묶지 않는다. */
        private const val MIN_TOPIC_LENGTH = 2

        /**
         * 조서 집계 [stats](지금 사전으로 다시 읽은 것)에서 사실을 고른다. 지표는 놀릴 수 있고(mockable) 카드에 실을 수 있고 값이 0이 아니며
         * 백분위가 가운데가 아닌 것만 후보다. 입버릇은 인용해도 되는 말 가운데 보통보다 튀는 것만 후보다.
         * 입버릇은 점수 무게로 뽑고, 반드시 실을 것([requiredPhrases]: 가장 튀는 입버릇, 깎인 말에 쓸 가장 튀는 입버릇)을 [MAX_PHRASES]개 안에서 더한다.
         * 고르기는 [seed](같은 참가자·같은 해면 같은 값)와 이 방의 집계를 섞은 난수로 한다. 재시도에는 같은 사실이, 다른 사람·다른 방에는 다른 사실이 나온다.
         * 고른 입버릇 가운데 앞의 것은 지표와 함께 앞자리를 다투고, 뽑기에 들지 못한 입버릇은 모두 맨 뒤에 덧붙는다. 고맙다는 말이 한 번도 없으면 그 사실을 맨 뒤에 덧붙인다.
         */
        fun of(stats: DossierStats, dossier: DossierCatalog, catalog: RoastCatalog, seed: Int = 0): RoastFacts {
            val random = Random(Objects.hash(seed, stats.volume.messageCount, stats.volume.charCount, stats.volume.activeDays))
            val pool = phraseFacts(stats, dossier, catalog)
            val required = pool.requiredPhrases()
            val sampled = pool.sampled(random, PHRASE_POOL, MAX_PHRASE_FACTS)
            val phrases = (required + sampled.without(required)).take(MAX_PHRASES)
            val drawn = (metricFacts(dossier.metrics.readings(stats).toList(), catalog.facts, stats) + sampled.head()).drawn(random, MAX_DRAWN_FACTS)
            return drawn + phrases.without(drawn) + RoastFacts(listOfNotNull(catalog.thanks.factOf(stats)))
        }

        /**
         * 조서 집계 [stats]에서 칩이 될 수 있는 사실 전부(지표, 입버릇, 고마워). 뽑지 않고 모두 돌려준다. 저장한 근거 카드에 칩 아래 비교 문구가 없을 때
         * 같은 chip_key의 문구를 다시 계산해 채우는 데 쓴다([RoastContent.withChipNotes]).
         */
        fun candidatesOf(stats: DossierStats, dossier: DossierCatalog, catalog: RoastCatalog): RoastFacts =
            metricFacts(dossier.metrics.readings(stats).toList(), catalog.facts, stats) + phraseFacts(stats, dossier, catalog) +
                RoastFacts(listOfNotNull(catalog.thanks.factOf(stats)))

        /** 지표 사실. 시간대 비율(새벽·아침·낮 시간·주말)은 방 집계([DossierStats.room])가 있으면 칩 아래 비교를 같은 방과 견준 문구로 바꾼다([ChipNote.ofRoomRatio]). */
        private fun metricFacts(readings: List<MetricReading>, specs: RoastFactSpecs, stats: DossierStats): RoastFacts = RoastFacts(
            readings
                .filter { reading -> reading.isMockable() && reading.isShareable() && !reading.isZero() }
                .mapNotNull { reading -> specs.find(reading.key)?.factOf(reading)?.let { fact -> withRoomNote(fact, reading, stats) } },
        )

        private fun withRoomNote(fact: RoastFact, reading: MetricReading, stats: DossierStats): RoastFact {
            if (!reading.isHigh() || !ChipNote.hasRoomRatio(stats, reading.key)) return fact
            return fact.copy(chip = fact.chip.copy(note = ChipNote.ofRoomRatio(stats, reading.key)))
        }

        /**
         * 입버릇 사실 후보. 특이도(보통 사람보다 몇 배 튀는지, 점수 상한 없이)가 큰 순서다. 같은 점수로 묶인 입버릇 가운데 대표 입버릇을 가린다.
         * 본인이 가장 많이 친 입버릇(인용할 수 없는 말까지 모두 견준 1위, 칩에 찍는 꼴의 횟수로 견준다)은 칩 아래 비교 문구를 순위로 쓴다.
         * 또·그·좀·아 같은 기능어([RoastRules.habitStopwords])는 버릇이 아니라 버릇 칩으로 쓰지 않는다(10차 실측 '또' 칩).
         */
        private fun phraseFacts(stats: DossierStats, dossier: DossierCatalog, catalog: RoastCatalog): RoastFacts {
            val tallies = (stats.words.phrasesDistinct.toList() + stats.words.phrasesFrequent.toList()).distinctBy(PhraseTally::key)
            val topKey = tallies.maxByOrNull(PhraseTally::shownCount)?.key
            return RoastFacts(phraseFactsOf(tallies, topKey, stats, dossier, catalog))
        }

        private fun phraseFactsOf(tallies: List<PhraseTally>, topKey: String?, stats: DossierStats, dossier: DossierCatalog, catalog: RoastCatalog): List<RoastFact> =
            tallies
                .filter { tally -> catalog.rules.isQuotable(tally.key, tally.display) }
                .filterNot { tally -> catalog.rules.isCutFiller(tally.display) && catalog.phrase.directionOf(tally.key) != ChipDirection.GOOD }
                .filterNot { tally -> catalog.rules.isHabitStopword(tally.display) }
                .mapNotNull { tally -> dossier.phrases.find(tally.key)?.let { entry -> tally to entry } }
                .sortedByDescending { (tally, entry) -> entry.specificity(tally.count, stats.textCount()) }
                .mapNotNull { (tally, entry) ->
                    catalog.phrase.factOf(tally, entry, stats.textCount(), tally.key == topKey, stats.room)?.let { fact -> withTopic(fact, tally.display, catalog) }
                }

        /**
         * 입버릇 [fact]의 표기 [display]가 지표 칩의 버릇 낱말(따뜻한 말의 고맙·수고, 웃음의 웃기 등)이나 고맙다는 말을 품으면 그 계열을 버릇 묶음으로 단다.
         * '고마워' 입버릇과 따뜻한 말 칩이 한 덱에 두 버릇처럼 겹쳐 뜨지 않게 한다.
         */
        private fun withTopic(fact: RoastFact, display: String, catalog: RoastCatalog): RoastFact {
            val group = catalog.facts.toList().firstOrNull { spec -> spec.topics.any { topic -> topic.length >= MIN_TOPIC_LENGTH && topic in display } }?.group
                ?: catalog.thanks.group.takeIf { catalog.thanks.words.any { word -> word in display } }
            return if (group == null) fact else fact.copy(topicKey = group)
        }
    }
}
