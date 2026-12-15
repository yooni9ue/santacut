package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.Archetype
import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.roast.model.ConclusionDraft
import com.santacut.domain.roast.model.RoastConclusion
import com.santacut.domain.share.model.RecapDeckCard
import com.santacut.domain.share.model.RecapDeckKind

/**
 * 결론 카드. 덱에서 가장 큰 글자인 구간 이름, 칭호·산타 유형, 대표 말풍선과 칩, 마지막 한 줄, 점수·컷 거리 칩, 친구 소환 고정문을 싣는다.
 * 공유할 때 기본으로 고르는 카드다.
 *
 * @property verdict 판정 큰 글자(착한 아이, 내년 유망주)
 * @property grade 구간 이름(가장 큰 글자)
 * @property gradeCode 구간 코드
 * @property bandTag 해시태그 낱말(예: 걸쳐서통과)
 * @property bandPosition 미니 컷 표에서 내 칸의 자리(0부터)
 * @property title 밈형 칭호(8자 이하)
 * @property archetypeCode 산타 유형 코드
 * @property archetypeName 산타 유형 이름
 * @property archetypeSharePercent 같은 유형 비율(%). 참가자가 모자라면 null이다.
 * @property heroQuote 대표 본인 말풍선. 없으면 null이다.
 * @property heroChipText 대표 칩 글자. 없으면 null이다.
 * @property finalLine 마지막 한 줄
 * @property santaMemo 산타의 한마디(40자 이하, 숫자 없음). 대표 버릇을 받아 한 해를 묶는 맺음말이다. 서버 대체 문장이었거나 덱 되풀이 상한이 뺐으면 null이다(18차).
 * @property cutDistance 컷 거리 표시
 * @property highlights 요약 칸(많아야 여섯 칸, 말풍선 수·최장 연속과 기록 카드에 없는 사실). 조서 집계가 없으면 비어 있다.
 * @property friendCall 친구 소환 문구(서버 문구, 판정·대화 종류마다 시드로 고른다, [GiftVerdict.friendCall])
 * @property bestNice 착한 짓 칸. 덱의 첫 착한 짓 카드 값이고, 착한 짓 카드가 없으면 null이다([RecapCards]가 덱을 다 고른 뒤 채운다).
 * @property worstNaughty 나쁜 짓 칸. 덱의 첫 나쁜 짓 카드 값이고, 나쁜 짓 카드가 없으면 null이다.
 * @property topNice 착한 짓 요약 목록. 덱의 착한 짓 카드 값을 덱 순서로 많아야 [RecapCards.TOP_PICKS]개 싣는다(2026-12-15). 착한 짓 카드가 없으면 비어 있다.
 * @property topNaughty 나쁜 짓 요약 목록. 덱의 나쁜 짓 카드 값을 덱 순서로 많아야 [RecapCards.TOP_PICKS]개 싣는다. 나쁜 짓 카드가 없으면 비어 있다.
 * @property deliveryLabel 선물 도착 표시. 판정 카드의 값을 옮긴다([RecapVerdictCard.deliveryLabel]). 컷 아래이거나 순위 계산 전이면 null이다.
 */
data class RecapConclusionCard(
    override val index: Int,
    val verdict: String,
    val passed: Boolean,
    val grade: String,
    val gradeCode: String,
    val bandTag: String,
    val bandPosition: Int,
    val title: String,
    val archetypeCode: String,
    val archetypeName: String,
    val archetypeSharePercent: Int?,
    val heroQuote: String?,
    val heroChipText: String?,
    val finalLine: String,
    val santaMemo: String?,
    val cutDistance: String,
    val friendCall: String,
    val highlights: RecapHighlightResults,
    val bestNice: RecapSidePick? = null,
    val worstNaughty: RecapSidePick? = null,
    val topNice: List<RecapSidePick> = emptyList(),
    val topNaughty: List<RecapSidePick> = emptyList(),
    val deliveryLabel: String? = null,
) : RecapCard {
    override val kind: RecapCardKind = RecapCardKind.CONCLUSION

    /** 올해 선물을 받는 착한 아이인지. 판정([passed])과 같다. 화면이 착한 아이·나쁜 아이 표시를 이 값으로 고른다. */
    val giftEligible: Boolean get() = passed

    override fun at(index: Int): RecapCard = copy(index = index)

    override fun toDeckCard(top: RecapTopResult, scoreText: String): RecapDeckCard = RecapDeckCard(
        index, RecapDeckKind.CONCLUSION, scoreText, top.rank, top.topPercent, top.cardLabel(), verdict = verdict, passed = passed, grade = grade,
        cutDistance = cutDistance, title = title, archetypeName = archetypeName, bandTag = bandTag, heroQuote = heroQuote,
        heroChipText = heroChipText, finalLine = finalLine, santaMemo = santaMemo, friendCall = friendCall,
        highlights = highlights.toDeckHighlights(), bestNice = bestNice?.toDeck(), worstNaughty = worstNaughty?.toDeck(),
        topNice = topNice.map(RecapSidePick::toDeck), topNaughty = topNaughty.map(RecapSidePick::toDeck),
        giftEligible = giftEligible, deliveryLabel = deliveryLabel,
    )

    companion object {
        /**
         * 판정 [gift]와 꾸밈 값 [profile](산타 유형), 저장한 결론 문장 [conclusion]으로 만든다. 석탄 덱은 유형을 석탄 덱용([Archetype.forCoal])으로 바꾸고,
         * 'ㅇㅇ만 치는 애'는 짧은 답·ㅇㅇ 근거 [shortReplier]가 있을 때만, '총대 메는 애'는 방을 이끈 흔적 [organizer]가 있을 때만 싣는다([Archetype.gatedBy]).
         * 바뀌었으면 같은 유형 비율은 원래 유형의 것이라 싣지 않는다.
         * 친구 소환 문구는 대화 종류 [groupChat]과 시드 [seed]로 고른다. 요약 칸은 [highlights]다. 마지막 한 줄의 순위 자리({rank})는 순위 말 [rank]로 채운다(작가 프롬프트 17판).
         * 대표 칩 글자는 [heroChipText]이고, 주지 않으면 저장한 대표 칩이다(덱의 다른 카드가 이미 그 숫자를 보여 줬으면 다른 사실을 준다, [RecapCards]).
         */
        fun of(
            gift: GiftVerdict,
            profile: ResultProfile,
            conclusion: RoastConclusion,
            shortReplier: Boolean = false,
            groupChat: Boolean? = null,
            seed: Int = 0,
            rank: String,
            highlights: RecapHighlightResults = RecapHighlightResults.EMPTY,
            organizer: Boolean = true,
            heroChipText: String? = conclusion.heroChip?.text(),
        ): RecapConclusionCard {
            val grade = gift.grade()
            val archetype = (if (gift.passed) profile.archetype else profile.archetype.forCoal()).gatedBy(shortReplier, profile.dimensionScores, organizer)
            val sharePercent = profile.archetypeSharePercent.takeIf { archetype == profile.archetype }
            return RecapConclusionCard(
                0, gift.childLabel(), gift.passed, grade.label, grade.name, grade.tag, grade.ordinal, conclusion.title.text,
                archetype.name, archetype.koreanName, sharePercent, conclusion.heroQuote,
                heroChipText, ConclusionDraft.withRank(conclusion.finalLine.text, rank), conclusion.santaMemo?.text, gift.cutDistanceText(), gift.friendCall(groupChat, seed),
                highlights,
            )
        }
    }
}
