package com.santacut

import com.santacut.domain.roast.model.EvidenceKind
import com.santacut.domain.roast.model.QuoteRule
import com.santacut.domain.roast.model.QuoteText
import com.santacut.domain.roast.model.RoastBrief
import com.santacut.domain.roast.model.RoastReview
import com.santacut.domain.roast.model.ThanksFactSpec

/**
 * 작가 응답(프롬프트 5판) 테스트가 함께 쓰는 합성 응답 도구. 문장은 모두 검증 규칙을 지키는 중립 예시다.
 */
object TestRoastAnswers {
    private val LABELS = listOf("물음표총대상", "웃음버튼상", "출발알림상", "질문총무상", "약속반장상")
    private val HANGUL_WORD = Regex("[가-힣]{2,}")
    private const val WORD = "{word}"
    private val SLANGS = listOf("요이~", "티~원", "엄…", "예?")

    /** 판정 한 줄·마지막 한 줄이 틀 끝말 앞에 짚는 대화의 구체 낱말 후보([habitMessages]의 '영상', 고마워 없는 대화의 '캠핑'). */
    private val CONCRETE_WORDS = listOf("영상", "캠핑")

    /** [brief] 대화에 있는 구체 낱말([RoastBrief.concreteWordIn]). 틀 끝말로 맺는 판정 한 줄·마지막 한 줄이 품는다. 없으면 첫 후보다. */
    private fun concreteOf(brief: RoastBrief): String =
        CONCRETE_WORDS.firstOrNull { word -> brief.concreteWordIn(word, TestRoasts.catalog.rules) != null } ?: CONCRETE_WORDS.first()

    /** 카드마다 낱말이 겹치지 않는 두 박자 근거 한 줄 틀(관찰, 펀치). 모두 완결된 문장 끝으로 맺는다. */
    private val LINE_TEMPLATES = listOf(
        "{word} 발사로 대화가 통째로 굴러갔음. 썰매가 덩달아 들썩이는 중.", "{word} 들고 약속 판을 크게 깔았음. 줄줄이 따라오는 사람만 늘어남.",
        "{word} 장전 소리가 하루 종일 요란했음. 산타 귀가 아직도 얼얼함.", "{word} 기록은 산타도 빠짐없이 봤음. 수첩이 벌써 꽉 차 버림.",
        "{word} 습관이 오늘도 또 터졌음. 알림창이 비명처럼 울림.",
    )

    /** 펀치 틀 표지를 문장에 쓸 꼴. 줄기가 활용형 앞부분인 유행어만 적는다. */
    private val PUNCH_WORDS = mapOf(
        "체포하겠" to "체포하겠어.", "넌 나가" to "넌 나가라.", "넌 남아" to "넌 남아라.", "영원할 건가" to "영원할 건가 보다.", "L을 가져가" to "L을 가져가.",
    )

    /** 작가에게 보낸 본인 줄 번호(line_id). */
    fun sentLineIds(brief: RoastBrief): List<Int> =
        TestRoasts.mapper.readTree(brief.inputText(TestRoasts.mapper)).path("transcript").values()
            .flatMap { act -> act.path("lines").values().map { line -> line.asString().substringBefore("|").toInt() } }

    /**
     * 칩 [chipKey] 이름의 첫 두 글자 이상 한글 낱말. 한 줄이 칩과 낱말을 나누게(일반론 검사) 문장에 넣는다.
     * 'ㄱ?'처럼 한글 낱말이 없는 입버릇 칩이면 따옴표로 든 칩 이름 그대로다.
     */
    fun chipWordOf(brief: RoastBrief, chipKey: String): String {
        val label = brief.chipOf(chipKey)?.label.orEmpty()
        return HANGUL_WORD.find(label)?.value ?: label
    }

    /**
     * 칩 [chipKey] 낱말을 받아 쓴 근거 카드 한 줄. [index]번째 카드마다 다른 틀을 써 카드끼리 낱말이 겹치지 않고,
     * 완결된 문장 끝으로 맺는다. [slang]이 있으면 그 유행어 표기를 끝에 붙인다.
     */
    fun lineFor(brief: RoastBrief, chipKey: String, slang: String? = null, index: Int = 0): String =
        LINE_TEMPLATES[index % LINE_TEMPLATES.size].replace(WORD, chipWordOf(brief, chipKey)).let { line ->
            if (slang == null) line else line.removeSuffix(".") + ", $slang"
        }

    /** 카드마다 다른 유행어(같은 유행어를 두 카드에 쓰면 낱말 되풀이로 떨어진다). */
    fun slangFor(index: Int): String = SLANGS[index % SLANGS.size]

    /** 근거 말풍선으로 쓸 만한(한글 네 음절 이상) 본인 줄 번호. */
    fun substantialLineIds(brief: RoastBrief): List<Int> =
        sentLineIds(brief).filter { lineId -> brief.quoteOf(lineId)?.let(QuoteText::isSubstantial) == true }

    /**
     * [brief] 슬롯 수만큼 서로 다른 본인 줄과 칩으로 채운 근거 카드. 한 줄은 칩 낱말을 받아 쓴다.
     * 본인 줄은 근거로 쓸 만한 줄 가운데 아직 쓰지 않았고 그 칩의 말풍선 조건([RoastBrief.quoteFits])에 맞는 줄이다.
     * 칩은 그 종류에 방향이 맞는 것만 쓰고, 대표 사실 칩([RoastBrief.signatureKey])을 맨 먼저, 그다음 말풍선을 붙일 수 있는 칩을 쓴다. 말풍선으로 보여 줄 수 없는 칩([QuoteRule.NONE])은 줄 없이 쓴다. 맞는 줄이 없는 칩은 건너뛴다.
     */
    fun evidenceOf(brief: RoastBrief): List<Map<String, Any?>> {
        val lineIds = substantialLineIds(brief)
        val kinds = List(brief.slots.reason) { EvidenceKind.REASON } + List(brief.slots.cut) { EvidenceKind.CUT } +
            List(brief.slots.keep) { EvidenceKind.KEEP }
        val used = mutableSetOf<Int>()
        val chips = brief.facts.keys().filterNot { key -> key == ThanksFactSpec.KEY }.sortedBy { key -> brief.quoteRuleOf(key) == QuoteRule.NONE }
            .sortedBy { key -> key != brief.signatureKey() }.toMutableList()
        return kinds.mapIndexed { index, kind ->
            val (chipKey, lineId) = chips.filter { key -> brief.directionOf(key)?.allows(kind) == true }.firstNotNullOf { key ->
                if (brief.quoteRuleOf(key) == QuoteRule.NONE) key to null
                else lineIds.firstOrNull { id -> id !in used && brief.quoteFits(key, id) }?.let { id -> key to id }
            }
            chips -= chipKey
            lineId?.let(used::add)
            mapOf("kind" to kind.key, "line_id" to lineId, "chip_key" to chipKey, "label" to LABELS[index], "line" to lineFor(brief, chipKey, index = index))
        }
    }

    /**
     * 대표 말과 대표 칩. 본인 말 대표 칩([RoastBrief.heroKey])이 있으면 그 칩과 그 칩의 말풍선 조건에 맞는 본인 줄(뒤의 줄부터 찾는다)이다.
     * 없으면 대표 사실 칩([RoastBrief.signatureKey])을 대표 칩으로 쓰고(그래야 결론 검사를 통과한다), 말풍선 없이 쓰는 칩이면 대표 말은 null이다.
     * 대표 사실이 없으면 맞는 줄이 있는 첫 칩이다.
     */
    fun heroOf(brief: RoastBrief): Pair<Int?, String> {
        val lineIds = substantialLineIds(brief).reversed()
        val quoted = brief.heroKey()
        if (quoted != null) return lineIds.first { id -> brief.quoteFits(quoted, id) } to quoted
        val signature = brief.signatureKey()
        if (signature != null) {
            val lineId = if (brief.quoteRuleOf(signature) == QuoteRule.NONE) null else lineIds.firstOrNull { id -> brief.quoteFits(signature, id) }
            return lineId to signature
        }
        return brief.facts.keys().filterNot { key -> key == ThanksFactSpec.KEY }.firstNotNullOf { key ->
            lineIds.firstOrNull { id -> brief.quoteFits(key, id) }?.let { id -> id to key }
        }
    }

    /**
     * 정해 준 판정 틀([RoastBrief.verdictPunch])의 펀치 말로 맺은 판정 한 줄. 정해 준 틀이 없으면 딸깍으로 맺는다.
     * 판정 자리는 대표 사실 칩(없으면 첫 칩) 낱말로 채워 이 사람 버릇을 말한다([com.santacut.domain.roast.model.TextProblems.mentionsHabit]).
     */
    fun verdictLineFor(brief: RoastBrief): String {
        val marker = brief.verdictPunch?.marker ?: "딸깍"
        val key = brief.signatureKey() ?: brief.facts.keys().firstOrNull()
        val habit = key?.let { chipKey -> chipWordOf(brief, chipKey) } ?: "장부"
        if (TestRoasts.catalog.rules.verdictBannedIn(marker) != null) return "${concreteOf(brief)} $habit 결산."
        return "${concreteOf(brief)} $habit 결산, ${PUNCH_WORDS[marker] ?: marker}"
    }

    /** 대표 칩 [heroChipKey] 낱말을 받아 쓴 산타의 한마디. */
    fun memoFor(brief: RoastBrief, heroChipKey: String): String = "내년에도 ${chipWordOf(brief, heroChipKey)} 보이면 산타가 먼저 알아본다."

    /**
     * 추천 펀치 틀 가운데 판정 한 줄 [verdictLine]과 겹치지 않는 첫 틀로 쓴 마지막 한 줄. 대표 칩 [heroChipKey] 낱말과 순위 자리를 받아 쓴다(작가 프롬프트 18판).
     * 추천이 없으면 유행어 하나로 맺는다.
     */
    fun finalLineFor(brief: RoastBrief, heroChipKey: String, verdictLine: String): String {
        val word = chipWordOf(brief, heroChipKey)
        val marker = brief.suggestedPunches.markers().firstOrNull { mark -> TestRoasts.catalog.rules.punchClashIn(verdictLine, mark) == null }
            ?: return "$word 덕에 {rank}, 요이~"
        return if (marker == "야~") "$word 덕에 {rank}, 그게 너야~" else "$word 덕에 {rank}. ${PUNCH_WORDS[marker] ?: marker}"
    }

    /** 규칙을 지킨 응답 JSON. 필드마다 바꿔 넣을 수 있다. */
    fun validJson(
        brief: RoastBrief,
        verdictLine: String = verdictLineFor(brief),
        evidence: List<Map<String, Any?>> = evidenceOf(brief),
        heroLineId: Int? = heroOf(brief).first,
        heroChipKey: String = heroOf(brief).second,
        title: String = titleFor(brief, heroChipKey),
        finalLine: String = finalLineFor(brief, heroChipKey, verdictLine),
        santaMemo: String = memoFor(brief, heroChipKey),
        personaLine: String? = null,
    ): String = TestRoasts.mapper.writeValueAsString(
        mapOf(
            "verdict_line" to verdictLine,
            "evidence" to evidence,
            "conclusion" to mapOf(
                "title" to title, "hero_line_id" to heroLineId, "hero_chip_key" to heroChipKey, "final_line" to finalLine, "santa_memo" to santaMemo,
            ) + listOfNotNull(personaLine?.let { line -> "persona_line" to line }),
        ),
    )

    /** 대표 칩 [heroChipKey] 낱말로 부르는 칭호. 칭호가 이 사람의 대표 버릇과 낱말을 나누게 한다. */
    fun titleFor(brief: RoastBrief, heroChipKey: String): String = "${chipWordOf(brief, heroChipKey)} 총대"

    fun review(brief: RoastBrief, json: String): RoastReview = RoastReview.of(json, brief, TestRoasts.catalog.rules, TestRoasts.mapper)

    /** 습관이 드러나는 본인 말풍선 150개(다섯 가지 말을 돌려 씀). 입버릇이 든 말은 근거로 쓸 만한 길이(한글 네 음절 이상)다. */
    fun habitMessages() = TestDossiers.selves(
        List(150) { index -> listOf("내일 저녁 ㄱ?", "ㅋㅋㅋㅋㅋㅋㅋㅋㅋㅋㅋ 이 영상 웃기다", "언제 볼까?", "ㄱㄱ 바로 출발", "넹")[index % 5] },
        minutesApart = 3,
    )
}
