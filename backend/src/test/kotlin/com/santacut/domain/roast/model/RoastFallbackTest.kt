package com.santacut.domain.roast.model

import com.santacut.TestDossiers
import com.santacut.TestRoasts
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.dossier.model.DossierMetric
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 통계 카드 대체 문구. 라벨과 한 줄이 칩마다·근거 종류마다 따로 있어 그 칩을 말한다. */
class RoastFallbackTest {
    private val catalog = TestRoasts.catalog
    private val fallback = catalog.fallback
    private val gift = TestRoasts.brief(TestDossiers.selves(List(MESSAGES) { "다음 주말에 같이 놀러 가자" }))
    private val coal = TestRoasts.brief(TestDossiers.selves(List(MESSAGES) { "다음 주말에 같이 놀러 가자" }), TestRoasts.COAL_SCORE)

    @Test
    fun `모든 칩 후보와 항목 점수 칩, 입버릇 칩에 칩별 문구가 있다`() {
        assertEquals(emptyList(), catalog.violations())
        assertEquals(emptyList(), fallback.chips.missing(chipFacts().map(RoastChipFact::key)))
    }

    @Test
    fun `17차 - 여러 덱에 똑같이 찍히던 서버 틀은 펀치·대체 문장에 남지 않는다`() {
        val texts = catalog.punch.fallbackTexts() + fallback.genericTexts() + fallback.genericTemplates()
        val retired = listOf("라우럴", "바지 걸린", "짐칸", "좌석", "수첩에 따로", "굴뚝 앞에서", "썰매 승객")
        retired.forEach { word -> assertTrue(texts.none { text -> word in text }, "$word: ${texts.filter { text -> word in text }}") }
        assertTrue(catalog.punch.fallbackTexts().none { text -> text.endsWith("손님이야~") || text.endsWith("통과야~") }, "음슴체를 벗어난 끝말은 쓰지 않는다")
    }

    @Test
    fun `칩별 대체 라벨과 한 줄은 모든 순번과 펀치 시드에서 검증 규칙을 지키고 자기 칩과 낱말을 나눈다`() {
        chipFacts().forEach { fact ->
            EvidenceKind.entries.forEach { kind ->
                listOf(false, true).forEach { mild ->
                    (0 until INDICES).forEach { index ->
                        PUNCH_SEEDS.forEach { seed -> assertCardPasses(fallback.evidenceOf(kind, index, fact, mild, seed), fact, kind) }
                    }
                }
            }
        }
    }

    @Test
    fun `회귀 - 대체 한 줄의 두 박자는 같지 않고 덱에 이미 나온 펀치는 다시 쓰지 않는다`() {
        val roaster = phraseFact("mwoim", "뭐임")
        PUNCH_SEEDS.forEach { seed ->
            (0 until INDICES).forEach { index ->
                val line = fallback.evidenceOf(EvidenceKind.REASON, index, roaster, seed = seed).line
                assertFalse(line.substringBefore(". ").trim('.') == EvidenceCopy.punchOf(line)?.trim('.'), line)
            }
        }
        val first = fallback.evidenceOf(EvidenceKind.REASON, 0, roaster)
        val second = fallback.evidenceOf(EvidenceKind.REASON, 0, phraseFact("nodap", "노답"), deckLines = listOf(first.line))
        val third = fallback.evidenceOf(EvidenceKind.REASON, 0, phraseFact("gogo", "ㄱㄱ"), deckLines = listOf(first.line, second.line))

        val punches = listOf(first, second, third).map { card -> assertNotNull(EvidenceCopy.punchOf(card.line)) }
        assertEquals(punches.size, punches.toSet().size, punches.toString())
    }

    @Test
    fun `회귀 - 대체 펀치는 관찰의 낱말 줄기를 되읽지 않는다`() {
        val kind = RoastChipFact("kind_words_density", RoastChip("따뜻한 말", "3번에 1번"))
        PUNCH_SEEDS.forEach { seed ->
            (0 until INDICES).forEach { index ->
                val line = fallback.evidenceOf(EvidenceKind.REASON, index, kind, seed = seed).line
                assertFalse(line.contains("녹였다") && line.contains("녹아"), line)
            }
        }
    }

    @Test
    fun `회귀 - 산타가 감동받았다 같은 덱 공용 펀치 대신 칩별 펀치 풀을 시드로 고른다`() {
        val kind = RoastChipFact("kind_words_density", RoastChip("따뜻한 말", "3번에 1번"))
        val punches = PUNCH_SEEDS.map { seed -> EvidenceCopy.punchOf(fallback.evidenceOf(EvidenceKind.REASON, 0, kind, seed = seed).line) }.toSet()

        assertTrue(punches.size >= ChipCopy.MIN_LINES, punches.toString())
        assertFalse(fallback.allTexts().any { text -> text.endsWith("산타가 감동받았다.") || text.endsWith("판이 열렸다. 판이 열렸다.") })
    }

    @Test
    fun `입버릇 틀은 칩이 될 수 있는 사전의 모든 입버릇 표기로 채워도 검증 규칙을 지키고 자기 칩과 낱말을 나눈다`() {
        val chipPhrases = TestRoasts.dossier.phrases.toList().filter { entry -> catalog.rules.isQuotable(entry.key, entry.display) }
        assertTrue(chipPhrases.size > MIN_CHIP_PHRASES, chipPhrases.size.toString())
        chipPhrases.forEach { entry ->
            val fact = phraseFact(entry.key, entry.display)
            EvidenceKind.entries.forEach { kind ->
                (0 until INDICES).forEach { index -> assertCardPasses(fallback.evidenceOf(kind, index, fact), fact, kind) }
            }
        }
    }

    @Test
    fun `항목 점수 칩은 컷 이상일 때 쓰는 순한 깎인 말 문구를 따로 지닌다`() {
        ScoreDimension.entries.forEach { dimension ->
            val fact = RoastChipFact(RoastEvidences.DIMENSION_KEY_PREFIX + dimension.key, RoastChip(dimension.label + " 점수", "85점"))
            val harsh = fallback.evidenceOf(EvidenceKind.CUT, 0, fact)
            val mild = fallback.evidenceOf(EvidenceKind.CUT, 0, fact, mild = true)
            assertFalse(harsh.label == mild.label || harsh.line == mild.line, dimension.name)
        }
    }

    private fun assertCardPasses(card: RoastEvidence, fact: RoastChipFact, kind: EvidenceKind) {
        val brief = if (kind == EvidenceKind.KEEP) coal else gift
        val where = "${fact.key} ${kind.key} ${card.label} / ${card.line}"
        assertEquals(emptyList(), problemsOf(card.label, RoastTextKind.LABEL, brief), where)
        assertEquals(emptyList(), problemsOf(card.line, RoastTextKind.EVIDENCE_LINE, brief), where)
        assertEquals(emptyList(), TextProblems.grounding(card.line, null, listOf(fact.chip.label)).toList(), where)
        assertEquals(emptyList(), TextProblems.echoedPunch(card.line, null, listOf(fact.chip.label), catalog.rules).toList(), where)
        assertTrue(TextProblems.beatsOf(card.line, catalog.rules).size >= 2, where)
        assertFalse(card.line.substringBefore(". ").trim('.') == EvidenceCopy.punchOf(card.line)?.trim('.'), where)
        assertEquals(0, catalog.rules.slangCountIn(card.label + card.line), where)
    }

    @Test
    fun `회귀 - 짧은 말풍선 칩과 고마워 칩은 일반론 대신 그 칩을 말한다`() {
        val short = fallback.evidenceOf(EvidenceKind.REASON, 0, RoastChipFact("short_ratio", RoastChip("짧은 말풍선", "4%")))
        val thanks = fallback.evidenceOf(EvidenceKind.CUT, 0, RoastChipFact(ThanksFactSpec.KEY, RoastChip("'고마워'", "0번")))

        assertFalse(short.line == "선물 썰매에 힘을 보탰다.")
        assertTrue(short.line.contains("짧"))
        assertEquals("감사품절상", thanks.label)
        assertFalse(thanks.line == "산타 수첩에 따로 적혔다.")
        assertTrue(thanks.line.contains("고맙"))
    }

    @Test
    fun `칩마다 상 이름 라벨이 다르다`() {
        assertEquals("연타폭주상", labelOf(EvidenceKind.CUT, "burst_avg", "연달아 보내기"))
        assertEquals("야간출몰상", labelOf(EvidenceKind.CUT, "night_ratio", "새벽 출몰률"))
        assertEquals("물음표살포상", labelOf(EvidenceKind.CUT, "question_ratio", "물음표 살포율"))
        assertEquals("주말잠수상", labelOf(EvidenceKind.CUT, "weekend_ratio", "주말 출몰률"))
    }

    @Test
    fun `입버릇 칩 라벨은 따옴표 없는 행동 이름 상이고 한 줄은 따옴표로 든 입버릇을 쓴다`() {
        val sugo = fallback.evidenceOf(EvidenceKind.REASON, 0, phraseFact("sugo", "수고"))
        val go = fallback.evidenceOf(EvidenceKind.REASON, 0, phraseFact("go_q", "ㄱ?"))
        val long = fallback.evidenceOf(EvidenceKind.REASON, 0, phraseFact("maldo_an_dwae", "말도 안 돼"))

        assertEquals("입버릇장인상", sugo.label)
        assertTrue(sugo.line.contains("'수고'"))
        assertEquals("입버릇장인상", go.label)
        assertTrue(go.line.contains("'ㄱ?'"))
        assertEquals("입버릇장인상", long.label)
        assertEquals("말버릇명수상", fallback.evidenceOf(EvidenceKind.REASON, 1, phraseFact("sugo", "수고")).label)
        assertTrue(long.line.contains("'말도 안 돼'"))
    }

    @Test
    fun `문구가 없는 칩(옛 결과의 칩 등)은 근거 종류별 기본 문구를 쓴다`() {
        val card = fallback.evidenceOf(EvidenceKind.CUT, 0, RoastChipFact("retired_metric", RoastChip("옛 지표", "1번")))

        assertEquals(fallback.evidence.getValue(EvidenceKind.CUT.key).labelAt(0, null), card.label)
    }

    private fun problemsOf(text: String, kind: RoastTextKind, brief: RoastBrief): List<String> =
        TextProblems.of(text, kind, brief, catalog.rules).toList().filterNot { reason -> reason.startsWith(OWN_PHRASE_QUOTE) }

    private fun labelOf(kind: EvidenceKind, key: String, label: String): String =
        fallback.evidenceOf(kind, 0, RoastChipFact(key, RoastChip(label, "1"))).label

    private fun phraseFact(key: String, display: String) =
        RoastChipFact(PhraseFactSpec.KEY_PREFIX + key, RoastChip(catalog.phrase.chipLabel.replace(PhraseFactSpec.QUOTE, display), "51번"))

    /** 칩 후보가 될 수 있는 모든 칩. 지표 칩, 고마워 칩, 입버릇 칩 둘, 항목 점수 칩이다. */
    private fun chipFacts(): List<RoastChipFact> =
        catalog.facts.toList().map { spec -> RoastChipFact(spec.key, RoastChip(spec.chipLabel, "1")) } +
            RoastChipFact(ThanksFactSpec.KEY, RoastChip(catalog.thanks.chipLabel, "0번")) +
            listOf(phraseFact("sugo", "수고"), phraseFact("go_q", "ㄱ?")) +
            ScoreDimension.entries.map { dimension ->
                RoastChipFact(RoastEvidences.DIMENSION_KEY_PREFIX + dimension.key, RoastChip(dimension.label + " 점수", "90점"))
            }

    companion object {
        /** ㅋ를 많이 쓴다고 읽히는 말. ㅋ 밀도 이유·살아남은 말 칩은 백분위 10~35(무난한 쪽)에서도 대체 카드로 쓰일 수 있다. */
        private val HIGH_LAUGH = listOf("데웠", "못 막음", "폭격", "과속", "높은", "살렸", "띄웠")
        private const val MESSAGES = 60

        /** 문구를 돌려 쓰는 순번. 후보 목록 길이(최대 둘)보다 넉넉히 본다. */
        private const val INDICES = 4

        /** 펀치 자리를 바꾸는 시드. 시드 아랫자리는 관찰 후보, 윗자리는 펀치 자리를 고른다. */
        private val PUNCH_SEEDS = (0..30 step 3).toList()

        /** 입버릇 칩은 작가 인용 후보가 될 수 있는 입버릇(비속어·사람 부르는 말·긴 말 제외)으로만 만든다. 사전 대부분이 여기에 든다. */
        private const val MIN_CHIP_PHRASES = 100

        /** 입버릇 틀은 그 칩의 입버릇만 따옴표로 든다. 서버가 센 표기라 작가 인용 후보 목록 검사는 보지 않는다. */
        private const val OWN_PHRASE_QUOTE = "목록 밖 인용"
        private val SEEDS = listOf(0, 1, 2, 7, 1_000_002)

        /** 백분위 수준 가운데 많은 쪽이 시작하는 자리(높음, 훨씬 높음). */
        private const val HIGH_LEVEL = 2
    }

    @Test
    fun `15차 - 모든 지표 칩은 적은 쪽 칭호와 버릇 이름을 따로 지니고 적은 쪽 칩이면 그 문구를 쓴다`() {
        catalog.facts.toList().forEach { spec ->
            val copy = assertNotNull(fallback.chips.find(spec.key), spec.key)
            assertFalse(copy.lowTitles.isEmpty() || copy.lowHabits.isEmpty(), spec.key)
            assertTrue(copy.lowTitles.toList().none { title -> title in copy.titles.toList() }, spec.key)
            val low = RoastChip(spec.chipLabel, "1", "하위 5%급")
            val high = RoastChip(spec.chipLabel, "1", "상위 5%급")
            SEEDS.forEach { seed ->
                assertTrue(fallback.titleOf(spec.key, low, seed) in copy.lowTitles.toList(), "${spec.key} 적은 쪽 칭호")
                assertTrue(fallback.titleOf(spec.key, high, seed) in copy.titles.toList(), "${spec.key} 많은 쪽 칭호")
                assertTrue(fallback.habitOf(spec.key, low, seed) in copy.lowHabits.toList(), "${spec.key} 적은 쪽 버릇")
                assertTrue(fallback.habitOf(spec.key, high, seed) in copy.habits.toList(), "${spec.key} 많은 쪽 버릇")
            }
        }
    }

    @Test
    fun `15차 - ㅋ 밀도 하위 5%급 칩의 대체 칭호와 산타의 한마디는 많이 웃는다고 말하지 않는다`() {
        val low = RoastChip("ㅋ 밀도", "23번에 1번", "하위 5%급")
        val title = assertNotNull(fallback.titleOf(DossierMetric.LAUGH_DENSITY.key, low, 0))
        val memo = fallback.memoOf(DossierMetric.LAUGH_DENSITY.key, low, 0, listOf(low.label))

        assertTrue(title != "ㅋ 밀도 담당" && "담당" !in title, title)
        assertTrue(listOf("아끼", "절약").any { word -> word in memo }, memo)
    }

    @Test
    fun `15차 - 지표 칩 대체 문구는 근거 종류마다 한쪽(적은 쪽이나 많은 쪽) 칩에만 쓰여 문구 방향이 하나로 정해진다`() {
        catalog.facts.toList().forEach { spec ->
            EvidenceKind.entries.forEach { kind ->
                val sides = spec.directions.withIndex()
                    .filter { (_, direction) -> RoastChipFact(spec.key, RoastChip(spec.chipLabel, "1"), direction).fallsBackAs(kind) }
                    .map { (level, _) -> level >= HIGH_LEVEL }.toSet()
                assertTrue(sides.size <= 1, "${spec.key} ${kind.key}: 적은 쪽과 많은 쪽 칩이 같은 문구를 쓴다")
            }
        }
    }

    @Test
    fun `15차 - 말풍선 없는 굳이 하나 꼽자면 카드는 '이 말풍선'을 가리키지 않는다`() {
        val nitpick = assertNotNull(fallback.nitpick)

        assertTrue(nitpick.lines.toList().none { line -> "이 말풍선" in line }, nitpick.lines.toList().toString())
    }

    @Test
    fun `회귀 13차 - ㅋ 밀도 칩의 이유·살아남은 말 대체 문구는 높낮이와 상관없이 많이 웃는다고 말하지 않는다`() {
        val laugh = assertNotNull(fallback.chips.find(DossierMetric.LAUGH_DENSITY.key))
        val texts = listOf(EvidenceKind.REASON, EvidenceKind.KEEP).flatMap { kind -> laugh.copyOf(kind).plainTexts() } + laugh.titles.toList() + laugh.habits.toList()

        texts.forEach { text -> assertTrue(HIGH_LAUGH.none { word -> word in text }, text) }
    }
}
