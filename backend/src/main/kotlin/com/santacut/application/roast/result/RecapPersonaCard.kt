package com.santacut.application.roast.result

import com.santacut.domain.dossier.model.Slots
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 캐릭터 카드(올해의 단톡 캐릭터). 근거 카드 다음, 판정 앞에서 칭호와 캐릭터 한 줄, 기록에서 뽑은 특징 세 줄로 이 사람을 한 장에 묶는다.
 * 칭호·산타 유형·대표 말풍선은 결론 카드([RecapConclusionCard])와 같은 값이다.
 *
 * @property kicker 키커(서버 상수, 둘이 나눈 대화면 갠톡)
 * @property title 밈형 칭호(작가 문장)
 * @property personaLine 캐릭터 한 줄(작가 문장). 작가 문장이 비었으면 특징을 엮은 서버 한 줄([fallbackLineOf], 16차)이라 늘 있다.
 * @property traits 특징(서버 값, 많아야 세 줄, 한 줄 12자 이하). 덱의 기록 카드가 이미 보여 준 사실은 되도록 되풀이하지 않는다.
 * @property archetypeSharePercent 같은 유형 비율(%). 참가자가 모자라거나 유형을 바꿨으면 null이다.
 * @property heroQuote 대표 본인 말풍선. 없으면 null이다.
 * @property heroChipText 대표 칩 글자. 없으면 null이다.
 */
data class RecapPersonaCard(
    override val index: Int,
    val kicker: String,
    val title: String,
    val personaLine: String?,
    val traits: List<String>,
    val archetypeCode: String,
    val archetypeName: String,
    val archetypeSharePercent: Int?,
    val heroQuote: String?,
    val heroChipText: String?,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.PERSONA

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.PERSONA, scoreText, top.rank, top.topPercent, top.cardLabel(), kicker = kicker, title = title, archetypeName = archetypeName,
        personaLine = personaLine, traits = traits, heroQuote = heroQuote, heroChipText = heroChipText,
    )

    companion object {
        /** 캐릭터 한 줄 글자 수 상한(작가 문장과 같다). */
        const val MAX_LINE_LENGTH = 30

        /**
         * 작가 캐릭터 한 줄이 비었을 때(또는 덱 되풀이 상한이 뺐을 때) 쓰는 서버 한 줄(16차). 17차 심사에서 특징 둘을 늘어놓은 줄('최고 8연타 찍고 평균 20.2자까지 채운 사람.')이
         * 스탯 나열로 읽혀, 입버릇 [phrases]의 첫 말 하나와 특징 [traits]의 첫 사실 하나만 엮은 캐릭터 문장으로 쓴다('ㄱ?'부터 꺼내는 사람, 올해 기록은 최고 8연타.).
         * 틀은 특징·입버릇 글로 정한 자리부터 돌려 덱마다 다른 문장이 나오게 한다. 입버릇이 없으면 사실 하나로, 그것도 없거나 모두 [MAX_LINE_LENGTH]자를 넘으면
         * 산타 유형 [archetypeName]으로 쓰고, 그것도 넘으면 고정 문장이다. 결과는 늘 [MAX_LINE_LENGTH]자 이하다.
         */
        fun fallbackLineOf(traits: List<String>, archetypeName: String, phrases: List<String> = emptyList()): String {
            val start = (traits + phrases).joinToString().hashCode()
            val fact = traits.firstOrNull()
            val withPhrase = phrases.flatMap { phrase -> rotated(PHRASE_TEMPLATES, start).mapNotNull { template -> Slots.of(PHRASE to phrase, FACT to fact).fillOrNull(template) } }
            val single = fact?.let { found -> rotated(SINGLE_TEMPLATES, start).mapNotNull { template -> Slots.of(FACT to found).fillOrNull(template) } }.orEmpty()
            val candidates = withPhrase + single + "올해 '$archetypeName' 쪽으로 산타 장부에 적힘."
            return candidates.firstOrNull { line -> line.codePointCount(0, line.length) <= MAX_LINE_LENGTH } ?: PLAIN_LINE
        }

        private fun rotated(lines: List<String>, start: Int): List<String> {
            if (lines.isEmpty()) return lines
            val at = start.mod(lines.size)
            return lines.drop(at) + lines.take(at)
        }

        private const val PHRASE = "phrase"
        private const val FACT = "fact"
        private val PHRASE_TEMPLATES = listOf(
            "'{phrase}'부터 꺼내는 사람, 올해 기록은 {fact}.", "결국 '{phrase}'로 돌아오는 사람, {fact}.", "'{phrase}' 입에 달고 {fact}까지 간 사람.",
            "'{phrase}'부터 꺼내고 보는 사람.", "결국 '{phrase}'로 돌아오는 사람.",
        )
        private val SINGLE_TEMPLATES = listOf("{fact}{fact:으로} 기억될 사람.", "{fact}, 이게 이 사람 한 줄 요약.", "올해 이 사람은 {fact}{fact:으로} 통함.")
        private const val PLAIN_LINE = "올해 산타 장부에 이름 올린 사람."

        private const val GROUP_KICKER = "올해의 단톡 캐릭터"
        private const val PAIR_KICKER = "올해의 갠톡 캐릭터"

        /**
         * 결론 카드 [conclusion]의 칭호·유형·대표 말과 작가의 캐릭터 한 줄 [personaLine], 특징 [traits]([com.santacut.domain.roast.model.RecapSummary.traits])로 만든다.
         * 특징도 한 줄도 없으면(조서 집계 없는 옛 결과) 칭호만 남는 카드라 싣지 않고 null이다. 대화 종류 [groupChat]이 둘이면 갠톡이라 쓴다.
         * 대표 칩 글자는 [heroChipText]이고, 주지 않으면 결론 카드와 같다(덱의 다른 카드가 이미 그 숫자를 보여 줬으면 null을 준다, [RecapCards]).
         * 작가 한 줄이 없을 때 서버 한 줄에 엮을 입버릇은 [phrases]다(17차).
         */
        fun of(
            conclusion: RecapConclusionCard,
            personaLine: String?,
            traits: List<String>,
            groupChat: Boolean?,
            heroChipText: String? = conclusion.heroChipText,
            phrases: List<String> = emptyList(),
        ): RecapPersonaCard? {
            if (traits.isEmpty() && personaLine == null) return null
            val line = personaLine?.takeIf(String::isNotBlank) ?: fallbackLineOf(traits, conclusion.archetypeName, phrases)
            return RecapPersonaCard(
                0, if (groupChat == false) PAIR_KICKER else GROUP_KICKER, conclusion.title, line, traits, conclusion.archetypeCode,
                conclusion.archetypeName, conclusion.archetypeSharePercent, conclusion.heroQuote, heroChipText,
            )
        }
    }
}
