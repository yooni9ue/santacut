package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.GiftGrade

/**
 * 작가 문장이 검증을 끝내 통과하지 못했을 때 쓰는 서버 대체 문장(roast/fallback.json).
 * 판정 한 줄과 결론 칭호·마지막 한 줄은 구간(등급)별 고정 문장이다. 근거 카드 라벨과 한 줄은 칩마다·근거 종류마다 따로 두어([chips])
 * 통계 카드가 그 칩을 말하게 하고, 칩별 문구가 없는 칩(옛 결과의 칩 등)만 종류별 기본 문구([evidence])를 쓴다.
 *
 * @property bands 등급 이름([GiftGrade.name])별 고정 문장
 * @property evidence 근거 카드 종류 key([EvidenceKind.key])별 기본 대체 라벨과 한 줄
 * @property chips 칩 key(또는 머리말)별·근거 종류별 대체 라벨과 한 줄
 * @property quoted 말풍선을 붙인 대체 카드의 근거 종류 key별 한 줄 틀. [CopyTemplates.PHRASE] 자리에 그 말풍선의 구체 낱말을 넣어 말풍선을 짚고 놀린다([quotedLineOf]).
 * @property nitpick 깎인 말에 쓸 나쁜 버릇 칩이 없는 선물 덱의 '굳이 하나 꼽자면' 깎인 말 라벨과 한 줄(작가 프롬프트 17판). [CopyTemplates.PHRASE] 자리에 그 칩의 입버릇 표기를 넣는다. 없으면 깎인 말을 뺀다.
 * @property memos 대체 산타의 한마디 후보. [CopyTemplates.PHRASE] 자리에 대표 버릇 이름을 넣는 틀과, 버릇을 모를 때 쓰는 고정 문장이다.
 */
data class RoastFallback(
    val bands: Map<String, RoastBandCopy>,
    val evidence: Map<String, EvidenceCopy>,
    val chips: ChipCopies = ChipCopies.EMPTY,
    val memos: CopyTemplates = CopyTemplates.EMPTY,
    val quoted: Map<String, CopyTemplates> = emptyMap(),
    val nitpick: EvidenceCopy? = null,
) {
    /**
     * 말풍선을 붙인 [kind] 대체 카드의 한 줄. 그 말풍선의 구체 낱말 [word]를 틀에 넣은 문장 가운데 [index] 자리부터 돌려 덱의 다른 한 줄 [deckLines]와 같지 않고
     * [accepts](떨어뜨리는 검증 사유가 없는지)를 통과하는 첫 문장이다. 틀은 산타 쪽 반응만 말하고 말풍선이 낳은 결과는 지어내지 않는다.
     * 9차 실측의 대체 카드는 칩만 되읽어('ㅋ 밀도가 방 공기를 살렸음') 붙인 말풍선과 따로 놀았다. 틀이 없거나 모두 걸리면 null이다.
     * [word]가 깨끗한 명사가 아니면([isCleanSlotWord]) 틀을 채우지 않고 null이다(작가 프롬프트 17판(12차)에서 고쳤다: 11차 실측에서 '400장 중에'의 '중에'가 들어가 '중에 꺼낸 말풍선은'이 나갔다).
     */
    fun quotedLineOf(kind: EvidenceKind, word: String, index: Int, deckLines: List<String>, accepts: (String) -> Boolean = { true }): String? {
        if (!isCleanSlotWord(word)) return null
        val lines = quoted[kind.key]?.toList().orEmpty().filter { template -> CopyTemplates.PHRASE in template }
            .map { template -> template.replace(CopyTemplates.PHRASE, word) }
            .filter { line -> line.codePointCount(0, line.length) <= RoastTextKind.EVIDENCE_LINE.maxLength && line !in deckLines && accepts(line) }
        if (lines.isEmpty()) return null
        val start = index.mod(lines.size)
        return (lines.drop(start) + lines.take(start)).first()
    }

    /** 문구 위반. 칩 후보가 될 수 있는 칩 key [chipKeys]마다 칩별 문구가 있어야 한다. */
    fun violations(chipKeys: List<String> = emptyList()): List<String> = listOfNotNull(
        "fallback.bands: 등급마다 문장이 있어야 한다".takeUnless { bands.keys.containsAll(GiftGrade.entries.map(GiftGrade::name)) },
        "fallback.evidence: 근거 종류마다 라벨과 한 줄이 있어야 한다".takeUnless {
            EvidenceKind.entries.all { kind -> evidence[kind.key]?.isMalformed() == false }
        },
        "fallback.chips: 칩별 문구마다 key나 머리말, 종류별 고정 라벨·한 줄이 있어야 한다".takeIf { chips.hasMalformed() },
        chips.missing(chipKeys).takeIf(List<String>::isNotEmpty)?.let { keys -> "fallback.chips: 문구가 없는 칩 $keys" },
        "fallback.memos: 버릇 틀과 고정 문장이 함께 있어야 한다".takeIf { memos.lacksPlain() || memos.allFilled(null).size == memos.size() },
    )

    fun bandOf(grade: GiftGrade): RoastBandCopy = bands.getValue(grade.name)

    /**
     * [kind] 근거 카드 가운데 [index]번째(0부터) 통계 카드. 칩은 [fact]이고 말풍선은 없다.
     * 영역 태그용 항목 점수 key는 칩의 것이다. 문구는 그 칩의 칩별 문구를 쓰고, 입버릇 칩이면 칩 이름의 입버릇 표기를 틀에 넣는다. 칩별 문구가 없으면 종류별 기본 문구다.
     * [mild]면 깎인 말에 순한 문구([ChipCopy.mildCut])를 쓴다. 높은 점수 가운데 가장 낮아 억지로 깎인 말이 된 칩이 그렇다.
     * 문구 후보는 순번에 시드 [seed]를 더한 자리부터 고른다. 사람마다 같은 칩이 같은 꼴('{phrase}' 소리는 봐준다)로 찍히지 않게 한다.
     * 펀치는 그 칩·종류의 펀치 풀에서 시드로 고르고, 덱의 다른 카드 한 줄 [deckLines]가 이미 쓴 펀치는 쓰지 않는다([EvidenceCopy.lineAt]).
     * 칩 횟수가 적으면([RoastChip.isLowCount]) 적은 횟수 문구를 쓰고, [avoidRoom]이면 방 효과를 말하는 문구를 빼고 고른다.
     */
    fun evidenceOf(
        kind: EvidenceKind,
        index: Int,
        fact: RoastChipFact,
        mild: Boolean = false,
        seed: Int = 0,
        deckLines: List<String> = emptyList(),
        avoidRoom: Boolean = false,
    ): RoastEvidence {
        val copy = chips.find(fact.key)?.copyOf(kind, mild, fact.chip.isLowCount()) ?: evidence.getValue(kind.key)
        val phrase = fact.chip.quotedPhrase()
        val at = index + seed.mod(SEED_SPREAD)
        return RoastEvidence(
            kind, null, fact.key, fact.chip, null, RoastEvidence.labelOf(copy.labelAt(at, phrase)), copy.lineAt(at, phrase, seed, deckLines, avoidRoom),
            RoastSource.FALLBACK,
            fact.dimensionFor(kind),
        )
    }

    /**
     * [grade] 구간의 대체 결론. 대표 말풍선과 칩은 [hero] 근거 카드 것이고, 없으면 비운다. 고마워 칩은 대표 칩으로 쓰지 않는다.
     * [plain]이면 유행어 없는 마지막 한 줄을 쓴다.
     */
    fun conclusionOf(grade: GiftGrade, hero: RoastEvidence?, plain: Boolean): RoastConclusion =
        conclusionOf(grade, hero, bandOf(grade).finalLine(plain))

    /**
     * [grade] 구간의 대체 결론에 마지막 한 줄 [finalLine](이 사람의 펀치 틀 대체 문장)과 칭호 [title]을 붙인다. 칭호를 주지 않으면 구간 고정 칭호다.
     * 대표 말·칩은 위와 같다.
     */
    fun conclusionOf(grade: GiftGrade, hero: RoastEvidence?, finalLine: String, title: String = bandOf(grade).title): RoastConclusion {
        val chip = hero?.takeUnless { evidence -> evidence.chipKey == ThanksFactSpec.KEY }
        return RoastConclusion(
            RoastText(title, RoastSource.FALLBACK), hero?.lineId, chip?.chipKey, hero?.quote, chip?.chip,
            RoastText(finalLine, RoastSource.FALLBACK),
        )
    }

    /**
     * 칩 [chipKey]([chip])의 버릇으로 만든 대체 칭호(사람을 부르는 말, 8자 이하). 칩 값 쪽에 맞는 칩별 칭호 후보([ChipCopy.titlesFor])에서 시드 [seed] 자리를 고르고,
     * 입버릇 칩이면 그 입버릇 표기를 넣는다. 문구가 없는 칩이면 null이다(이때는 구간 고정 칭호를 쓴다).
     */
    fun titleOf(chipKey: String, chip: RoastChip, seed: Int): String? =
        chips.find(chipKey)?.titlesFor(chip.isLowSide())?.takeUnless(CopyTemplates::isEmpty)
            ?.pick(seed.mod(SEED_SPREAD), chip.quotedPhrase(), RoastTextKind.TITLE.maxLength)

    /**
     * 칩 [chipKey]([chip])의 버릇 이름(펀치 틀 빈칸에 넣는 명사구: '새벽 출몰', ''노답' 소리'). 대체 마지막 한 줄을 이 사람 버릇으로 채울 때 쓴다.
     * 칩 값이 적은 쪽이면 적은 쪽 버릇 이름([ChipCopy.habitsFor])이다. 문구가 없는 칩이면 null이다.
     */
    fun habitOf(chipKey: String, chip: RoastChip, seed: Int): String? =
        chips.find(chipKey)?.habitsFor(chip.isLowSide())?.takeUnless(CopyTemplates::isEmpty)?.pick(seed.mod(SEED_SPREAD), chip.quotedPhrase(), HABIT_MAX_LENGTH)

    /**
     * 대표 칩 [chipKey]([chip])의 버릇으로 만든 대체 산타의 한마디(40자 이하). 그 칩의 버릇 이름 후보([ChipCopy.habits])를 틀에 넣어
     * 근거 글 [chipTexts](칩 이름, 뜻 풀이, 버릇 낱말)와 낱말이 겹치는([TextProblems.grounding]) 첫 문장을 고르고, 없으면 첫 버릇 이름 문장이다(틀은 시드 [seed] 자리부터).
     * 버릇 이름이 없는 칩은 칩 이름을 넣고, 대표 칩이 없으면 고정 문장이다. 칩 이름은 숫자를 품을 수 있어('ㅋ 한 번에 최대') 버릇 이름이 있으면 쓰지 않는다.
     */
    fun memoOf(chipKey: String?, chip: RoastChip?, seed: Int, chipTexts: List<String>): String {
        val habits = chipKey?.let(chips::find)?.habitsFor(chip?.isLowSide() == true)?.allFilled(chip?.quotedPhrase()).orEmpty().ifEmpty { listOfNotNull(chip?.label) }
        return memos.pickGrounded(seed.mod(SEED_SPREAD), habits, RoastTextKind.SANTA_MEMO.maxLength) { text ->
            TextProblems.grounding(text, null, chipTexts).toList().isEmpty()
        }
    }

    /** 모든 대체 문장. 배포 전에 검증 규칙을 통과하는지 테스트가 확인한다. */
    fun allBandTexts(): List<String> = bands.values.flatMap(RoastBandCopy::all)

    /**
     * 덱 값 없이 어느 덱에나 똑같이 찍히는 고정 문장(구간 문장, 고정 산타의 한마디, 근거 카드 고정 한 줄, '굳이 하나 꼽자면' 고정 한 줄). 17차 심사에서
     * '썰매 짐칸 예약 마쳤음.'·'명장면은 산타가 수첩에 따로 적어 뒀음.'·'썰매 승객'이 여러 덱에 똑같이 찍혀 조회 때 덱 값을 품은 문장으로 바꾼다.
     */
    fun genericTexts(): List<String> =
        allBandTexts() + memos.plainTexts() + evidence.values.flatMap { copy -> copy.lines.plainTexts() } + nitpick?.lines?.plainTexts().orEmpty()

    /** 입버릇 자리만 채워 어느 덱에나 같은 둘째 박자가 찍히는 근거 한 줄 틀(17차: '… 변명 칸은 비어 있음.'). */
    fun genericTemplates(): List<String> =
        (quoted.values.flatMap(CopyTemplates::toList) + nitpick?.lines?.toList().orEmpty()).filter { template -> CopyTemplates.PHRASE in template }

    /** 구간 문장과 근거 카드 고정 문구 전부. 작가가 베끼면 안 되는 예시 문장([ExampleLines])에 넣는다. */
    fun allTexts(): List<String> = allBandTexts() + evidence.values.flatMap(EvidenceCopy::plainTexts) + chips.plainTexts() + memos.plainTexts()

    companion object {
        /**
         * 틀 빈칸([CopyTemplates.PHRASE])에 넣어도 되는 깨끗한 명사인지. 한글 [MIN_SLOT_WORD]~[MAX_SLOT_WORD]자이고, 의존 명사('중', '때', '거')나
         * 그 뒤에 조사가 붙은 조각('중에', '때는'), 조사로 시작하는 조각('에서', '한테'), 문장 끝말('~다', '~요')이 아니어야 한다.
         * 빈 값이나 공백·기호가 든 값도 받지 않는다. 대체 문장이 조사나 조각으로 시작하지 않게 한다.
         */
        fun isCleanSlotWord(word: String): Boolean {
            if (!SLOT_WORD.matches(word) || word in BOUND_NOUNS) return false
            if (LEADING_PARTICLES.any(word::startsWith) || word.last() in SENTENCE_ENDINGS) return false
            val stem = word.dropLast(1)
            return !(word.last() in TRAILING_PARTICLES && (stem.length < MIN_SLOT_WORD || stem in BOUND_NOUNS))
        }

        private const val MIN_SLOT_WORD = 2
        private const val MAX_SLOT_WORD = 6
        private val SLOT_WORD = Regex("[가-힣]{$MIN_SLOT_WORD,$MAX_SLOT_WORD}")

        /** 홀로 서지 못하는 의존 명사와 가리키는 말. 틀 빈칸에 넣으면 '중 꺼낸 말풍선'처럼 조각이 된다. */
        private val BOUND_NOUNS = setOf(
            "중", "때", "것", "거", "게", "데", "뿐", "쯤", "번", "개", "명", "수", "줄", "듯", "적", "김", "채", "만큼", "동안", "정도", "다음", "이후",
            "이전", "사이", "대신", "이거", "그거", "저거", "여기", "거기", "저기", "누구", "무엇", "이번", "저번", "요번",
        )

        /** 낱말 끝에 붙는 한 글자 조사. 떼고 남은 줄기가 한 글자이거나 의존 명사면 조각이다. */
        private val TRAILING_PARTICLES = setOf('에', '을', '를', '은', '는', '이', '가', '도', '만', '로', '의', '와', '과', '랑', '서')

        /** 조사로 시작하는 조각의 머리. */
        private val LEADING_PARTICLES = listOf("에서", "에게", "한테", "으로", "부터", "까지", "처럼", "보다", "이랑", "하고")

        /** 문장 끝말. 이것으로 끝나면 명사가 아니라 말풍선 문장 조각이다. */
        private val SENTENCE_ENDINGS = setOf('다', '요', '냐', '니', '죠', '네', '까')

        /** 시드를 문구 순번에 더하기 전에 줄이는 폭. 순번과 더해도 넘치지 않게 한다. */
        private const val SEED_SPREAD = 1_000_003

        /** 버릇 이름의 글자 수 상한. 펀치 틀에 넣어도 마지막 한 줄 상한 안에 들게 짧게 둔다. */
        private const val HABIT_MAX_LENGTH = 10
    }
}
