package com.santacut.application.roast.result

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.dossier.model.DossierMetric
import com.santacut.domain.ranking.model.ResultProfile
import com.santacut.domain.roast.model.PhraseFactSpec
import com.santacut.domain.roast.model.RecapDetailFacts
import com.santacut.domain.roast.model.RecapDetails
import com.santacut.domain.roast.model.RecapNumbers
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatKind
import com.santacut.domain.roast.model.RecapStats
import com.santacut.domain.roast.model.RecapSummary
import com.santacut.domain.roast.model.RoastContent
import com.santacut.domain.roast.model.RoastEvidence
import com.santacut.domain.roast.model.RoastEvidences
import com.santacut.domain.share.model.RecapDeckCards
import java.time.Instant

/**
 * 리캡 카드 덱의 순서. 카드 종류 순서를 정하는 유일한 곳이다. 덱은 "올해의 단톡 리캡"이라 숫자로 시작해 판정은 뒤에 가볍게 둔다(리캡 2판).
 * 숫자 카드, 기록 카드(시간대, 입버릇, 날짜, 스타일), "산타 픽" 근거 카드 두 장(선물 덱은 이유·깎인 말, 컷 아래 덱은 깎인 말·살아남은 말,
 * [RoastEvidences.forRecap]), 캐릭터 카드, 판정(미니 컷 표를 싣는다), 결론 순이다. 컷 표 카드는 따로 두지 않는다.
 * 조서 집계가 없으면 숫자·기록 카드가 빠지고, 특징도 캐릭터 한 줄도 없으면 캐릭터 카드가 빠진다.
 * 덱은 [MAX_DECK_CARDS]장을 넘지 않고(16차 오너 요구 "고봉밥처럼 꽉꽉"으로 9장에서 늘렸다), 말수 적은 사람([RecapNumbers.isQuiet])은 [MAX_QUIET_DECK_CARDS]장을 넘지 않는다.
 * 남는 자리만큼 기록 카드를 많아야 [MAX_STAT_CARDS]장, 우선순위(입버릇, 시간대, 날짜, 스타일)로 싣는다. 헤비 사용자는 숫자 1 + 기록 5 + 근거 2 + 캐릭터·판정·결론 3 = 11장이다.
 * 기록 카드는 데이터가 받쳐 줄 때만 생기므로(스타일 두 번째 장은 다른 지표가 보통에서 충분히 튈 때만) 상한보다 적을 수 있다.
 * 숫자·기록 카드에는 보조 사실을 두세 줄씩 나눠 싣고([RecapDetails]), 마지막에 덱 되풀이 상한([RecapRepeatBudget])으로 대표 입버릇이 두 장 넘게 나오지 않게 한다.
 * 로그인 사용자 리캡 응답과 공유 링크 카드 스냅숏([toDeckCards])이 모두 이 목록을 따른다.
 */
data class RecapCards(val values: List<RecapCard>, val pair: Boolean = false) {
    /**
     * 공유 링크에 저장할 카드 목록. 순서와 index는 그대로이고 모든 카드에 상단 바 [top]과 그 순위 표시([RecapTopResult.cardLabel])를 싣는다.
     * 둘이 나눈 대화([pair])면 상대 말에서 나온 비교를 뺀다([RecapPartnerNotes]).
     */
    fun toDeckCards(top: RecapTopResult, scoreText: String): RecapDeckCards =
        RecapDeckCards(values.map { card -> card.toDeckCard(top, scoreText).let { deck -> if (pair) RecapPartnerNotes.publicOf(deck) else deck } })

    companion object {
        /** 덱 장수 상한. 기록 카드는 이 안에 남는 자리만큼만 싣는다. */
        const val MAX_DECK_CARDS = 11

        /** 말수 적은 사람의 덱 장수 상한. 근거가 두 장이면 기록 카드는 세 장까지다. */
        const val MAX_QUIET_DECK_CARDS = 9

        /** 기록 카드 뒤에 늘 붙는 캐릭터·판정·결론 카드 수. 캐릭터 카드가 빠지는 옛 결과는 한 자리가 남지만 기록 카드도 없다. */
        private const val TAIL_CARDS = 3

        /** 기록 카드 장수 상한. */
        const val MAX_STAT_CARDS = 5

        /**
         * 판정 [gift], 덱에 맞춘 팩폭 내용 [content], 꾸밈 값 [profile], 선물 도착 예정 시각 [eta]로 덱을 만든다. [seed]는 참가자마다 다른 값으로,
         * 친구 소환 문구([GiftVerdict.friendCall])와 숫자·기록 카드 문구를 고른다. 조서 숫자 [numbers]가 없으면(조서 집계 없음) 숫자 카드를 빼고,
         * 기록 카드 재료 [stats]가 없으면 기록 카드를 뺀다. [rank]는 결론 마지막 한 줄의 순위 자리를 채울 순위 말([RecapTopResult.rankWording])이다.
         * 캐릭터 특징과 결론 요약 칸은 덱의 기록 카드가 보여 준 사실을 되도록 피해 고른다([RecapSummary]). 근거 카드는 대표 버릇이 아닌 카드를 먼저 고른다.
         * 대표 칩이 기록 카드나 근거 카드에 이미 나왔으면 캐릭터 카드에는 대표 칩을 싣지 않고, 결론 카드에는 아직 덜 쓴 다른 사실을 대표 칩 자리에 싣는다
         * ([RecapSummary.spareHeroFact], 15차: '뭐임' 38번이 세 장에 찍혔다). 칭호와 대표 말풍선은 그대로 둔다.
         * 대화 종류는 여기서 한 번 정해 모든 카드에 넘긴다: 방 집계가 있으면 사람 수로, 없으면 저장한 값으로([RecapNumbers.groupChatOf]).
         * 숫자·기록 카드의 보조 사실은 덱의 다른 자리가 쓴 사실을 세어 한 사실이 두 장을 넘지 않게 나누고([RecapDetails]), 마지막에 대표 입버릇 되풀이를 [replacements]로 줄인다.
         */
        fun of(
            gift: GiftVerdict,
            content: RoastContent,
            profile: ResultProfile,
            eta: Instant?,
            seed: Int,
            rank: String,
            numbers: RecapNumbers?,
            stats: RecapStatBuilder? = null,
            replacements: RecapReplacements = RecapReplacements.NONE,
        ): RecapCards {
            val groupChat = numbers?.groupChatOf(content.groupChat) ?: content.groupChat
            val allStats = stats?.cards(groupChat, seed, MAX_STAT_CARDS) ?: RecapStats.EMPTY
            val evidence = content.evidence.forRecap(gift.passed, content.conclusion?.heroChipKey).toList()
            val shown = allStats.limitedTo(statRoomOf(numbers, (if (numbers == null) 0 else 1) + evidence.size))
            val summary = RecapSummary(
                shown, allStats.except(shown), numbers, stats?.extraFacts().orEmpty(), evidence.map(RoastEvidence::chipKey).toSet(), content.conclusion?.heroChipKey,
            )
            val conclusion = conclusionOf(gift, content, profile, Ending(groupChat, seed, rank, numbers?.organizerLike(groupChat) ?: (groupChat != false)), summary)
            val heroWords = heroWordsOf(shown, content)
            val persona = conclusion?.let { card ->
                RecapPersonaCard.of(
                    card, content.conclusion?.personaLine?.text, summary.traits(), groupChat, card.heroChipText.takeUnless { summary.repeatsHero() },
                    habitPhrasesOf(shown) - heroWords.toSet(),
                )
            }
            val details = RecapDetails(stats?.detailFacts().orEmpty(), usedKeysOf(shown, summary, evidence), heroWords.toSet())
            val head = listOfNotNull(numbers?.let { found -> RecapNumbersCard.of(found, groupChat, seed, details.next(null, NUMBERS_KEYS)) })
            val statCards = shown.toList().map { stat -> RecapStatCard.of(stat, details.next(stat.kind, stat.coveredKeys())) }
            val tail = evidence.mapIndexed { position, item -> evidenceCard(item, evidence.take(position)) } +
                listOfNotNull(persona, RecapVerdictCard.of(gift, content.verdictLine.text, eta), conclusion)
            val budgeted = RecapRepeatBudget(heroWords, replacements, groupChat == false, sceneWordsOf(evidence)).applyTo(head + statCards + tail)
            val cards = RecapFactBudget.applyTo(RecapPlainLines(replacements, seed).applyTo(budgeted))
            return RecapCards(cards.mapIndexed { index, card -> card.at(index) }, groupChat == false)
        }

        /** 숫자 카드가 보여 주는 사실 key(말풍선 수, 최장 연속, 방 지분·순위). 숫자 카드 보조 사실에서 뺀다. */
        private val NUMBERS_KEYS = setOf(
            DossierMetric.MESSAGE_COUNT.key, RecapDetailFacts.STREAK_KEY, RecapNumbers.ROOM_SHARE_KEY, RecapDetailFacts.ROOM_RANK_KEY,
        )

        /** 덱에서 보조 사실 말고 이미 사실을 보여 준 자리의 key(기록 카드마다, 요약 칸·특징, 근거 칩, 숫자 카드). 카드마다 한 번씩 센다. */
        private fun usedKeysOf(shown: RecapStats, summary: RecapSummary, evidence: List<RoastEvidence>): List<String> =
            shown.toList().flatMap { stat -> stat.coveredKeys() } + summary.usedKeys() + evidence.map(RoastEvidence::chipKey) + NUMBERS_KEYS

        /**
         * 덱 되풀이 상한이 세는 대표 말. 입버릇 기록 카드의 입버릇과 결론 대표 칩의 입버릇(입버릇 칩이 아니면 칩 이름, 예: ㅋ 밀도)이다.
         */
        private fun heroWordsOf(shown: RecapStats, content: RoastContent): List<String> {
            val habit = shown.toList().firstOrNull { stat -> stat.kind == RecapStatKind.HABIT && stat.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX) }
                ?.let { stat -> QUOTED.find(stat.bigValue)?.groupValues?.get(1) }
            val chip = content.conclusion?.heroChip?.let { found -> found.quotedPhrase() ?: found.label.takeIf { label -> label.length >= MIN_LABEL_WORD } }
            return listOfNotNull(habit, chip).distinct()
        }

        private val QUOTED = Regex("'([^']+)'")

        /** 입버릇 기록 카드 순위 줄(없으면 큰 값)의 입버릇. 캐릭터 서버 한 줄에 엮는다. */
        private fun habitPhrasesOf(shown: RecapStats): List<String> {
            val habit = shown.toList().firstOrNull { stat -> stat.kind == RecapStatKind.HABIT && stat.metricKey.startsWith(PhraseFactSpec.KEY_PREFIX) } ?: return emptyList()
            return (habit.ranking.ifEmpty { listOf(habit.bigValue) }).mapNotNull { text -> QUOTED.find(text)?.groupValues?.get(1) }
        }

        /**
         * 근거 카드 말풍선의 장면 낱말(한글 두 글자 이상, 끝 조사 한 글자는 뗀다). 덱 되풀이 상한이 대표 말처럼 두 장까지만 둔다(17차).
         * '진짜'·'그냥'처럼 어디에나 붙는 말은 [COMMON_WORDS]로 뺀다.
         */
        private fun sceneWordsOf(evidence: List<RoastEvidence>): List<String> =
            evidence.mapNotNull(RoastEvidence::quote)
                .flatMap { quote -> SCENE_WORD.findAll(quote).map { match -> stemOf(match.value) } }
                .filter { word -> word.length >= MIN_SCENE_WORD && word !in COMMON_WORDS }
                .distinct()

        private fun stemOf(word: String): String = if (word.length > MIN_SCENE_WORD && word.last() in PARTICLE_ENDS) word.dropLast(1) else word

        private val SCENE_WORD = Regex("[가-힣]{2,}")
        private const val MIN_SCENE_WORD = 2
        private const val PARTICLE_ENDS = "은는이가을를에도만로의와과랑"
        private val COMMON_WORDS = setOf(
            "진짜", "그냥", "근데", "나도", "너무", "완전", "오늘", "내일", "우리", "이거", "그거", "저거", "아니", "그래", "그럼", "다들", "산타", "올해", "정말", "약간",
        )

        /** 대표 말로 세는 칩 이름의 최소 길이. 'ㅋ'처럼 짧은 이름은 다른 글에 흔히 섞인다. */
        private const val MIN_LABEL_WORD = 3

        /** 기록 카드 자리. 덱 상한(말수 적은 사람은 [MAX_QUIET_DECK_CARDS])에서 앞뒤 카드 [others]장과 캐릭터·판정·결론을 뺀 만큼, 많아야 [MAX_STAT_CARDS]장이다. */
        private fun statRoomOf(numbers: RecapNumbers?, others: Int): Int {
            val deckLimit = if (numbers?.isQuiet() == true) MAX_QUIET_DECK_CARDS else MAX_DECK_CARDS
            return (deckLimit - others - TAIL_CARDS).coerceAtMost(MAX_STAT_CARDS)
        }

        /** 결론 카드. 대표 칩이 덱의 다른 카드에 이미 나왔으면 대표 칩 자리에 덜 쓴 다른 사실을 싣는다([RecapSummary.spareHeroFact]). 저장한 결론이 없으면 null이다. */
        private fun conclusionOf(gift: GiftVerdict, content: RoastContent, profile: ResultProfile, ending: Ending, summary: RecapSummary): RecapConclusionCard? =
            content.conclusion?.let { found ->
                RecapConclusionCard.of(
                    gift, profile, found, content.isShortReplier(), ending.groupChat, ending.seed, ending.rank, RecapHighlightResults.of(summary.highlights()),
                    ending.organizer, if (summary.repeatsHero()) summary.spareHeroFact() else found.heroChip?.text(),
                )
            }

        /** 결론 카드를 꾸미는 값: 대화 종류 [groupChat], 덱 시드 [seed], 순위 말 [rank], 방을 이끈 흔적 [organizer]. */
        private class Ending(val groupChat: Boolean?, val seed: Int, val rank: String, val organizer: Boolean)

        private fun evidenceCard(evidence: RoastEvidence, before: List<RoastEvidence>): RecapEvidenceCard =
            RecapEvidenceCard.of(evidence, before.count { previous -> previous.kind == evidence.kind } + 1)
    }
}
