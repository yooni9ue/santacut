package com.santacut.application.roast.result

import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 캐릭터 카드(올해의 단톡 캐릭터). 근거 카드 다음, 판정 앞에서 칭호와 캐릭터 한 줄, 기록에서 뽑은 특징 세 줄로 이 사람을 한 장에 묶는다.
 * 칭호·산타 유형·대표 말풍선은 결론 카드([RecapConclusionCard])와 같은 값이다.
 *
 * @property kicker 키커(서버 상수, 둘이 나눈 대화면 갠톡)
 * @property title 밈형 칭호(작가 문장)
 * @property personaLine 캐릭터 한 줄(작가 문장). 이 필드를 쓰기 전 작가 프롬프트로 쓴 결과면 null이고, 그때는 칭호와 특징만 그린다.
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
        private const val GROUP_KICKER = "올해의 단톡 캐릭터"
        private const val PAIR_KICKER = "올해의 갠톡 캐릭터"

        /**
         * 결론 카드 [conclusion]의 칭호·유형·대표 말과 작가의 캐릭터 한 줄 [personaLine], 특징 [traits]([com.santacut.domain.roast.model.RecapSummary.traits])로 만든다.
         * 특징도 한 줄도 없으면(조서 집계 없는 옛 결과) 칭호만 남는 카드라 싣지 않고 null이다. 대화 종류 [groupChat]이 둘이면 갠톡이라 쓴다.
         * 대표 칩 글자는 [heroChipText]이고, 주지 않으면 결론 카드와 같다(덱의 다른 카드가 이미 그 숫자를 보여 줬으면 null을 준다, [RecapCards]).
         */
        fun of(
            conclusion: RecapConclusionCard,
            personaLine: String?,
            traits: List<String>,
            groupChat: Boolean?,
            heroChipText: String? = conclusion.heroChipText,
        ): RecapPersonaCard? {
            if (traits.isEmpty() && personaLine == null) return null
            return RecapPersonaCard(
                0, if (groupChat == false) PAIR_KICKER else GROUP_KICKER, conclusion.title, personaLine, traits, conclusion.archetypeCode,
                conclusion.archetypeName, conclusion.archetypeSharePercent, conclusion.heroQuote, heroChipText,
            )
        }
    }
}
