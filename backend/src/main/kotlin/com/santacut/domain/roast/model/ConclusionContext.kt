package com.santacut.domain.roast.model

/**
 * 결론 조각(칭호·대표·마지막 한 줄·산타의 한마디)을 검사할 때 함께 보는 덱 문맥.
 * 조각끼리 걸린 검사는 실제로 실릴 조각을 본다: 앞 응답에서 받아 둔 조각이 있으면 그것, 없으면 이 응답의 조각이 제 검사를 통과했을 때만 그것이다.
 *
 * @property verdictLine 이 응답의 판정 한 줄
 * @property evidence 이 응답의 근거 카드 전부. 대표 사실 칩과 대표 말 되풀이를 볼 때 쓴다.
 * @property passing 이 응답의 근거 카드 가운데 제 검증을 통과한 카드. 칭호·마지막 한 줄·산타의 한마디의 근거로 쓴다.
 * @property kept 앞 응답에서 받아 둔 근거 카드
 * @property keptConclusion 앞 응답에서 받아 둔 결론 조각
 * @property keptVerdict 앞 응답에서 받아 둔 판정 한 줄. 고쳐 쓰기 응답은 판정 한 줄을 비워 내므로, 마지막 한 줄·산타의 한마디가 실릴 판정 한 줄을 그대로 옮겼는지 이것과 견준다.
 */
data class ConclusionContext(
    val verdictLine: String = "",
    val evidence: EvidenceDrafts = EvidenceDrafts.EMPTY,
    val passing: EvidenceDrafts = evidence,
    val kept: EvidenceDrafts = EvidenceDrafts.EMPTY,
    val keptConclusion: ConclusionParts = ConclusionParts(),
    val keptVerdict: String? = null,
) {
    /** 실릴 판정 한 줄. 받아 둔 것이 있으면 그것, 없으면 이 응답의 판정 한 줄이다. */
    fun shippedVerdict(): String = keptVerdict ?: verdictLine

    /**
     * 덱이 고른 장면의 줄 번호(20판): 이 응답과 받아 둔 근거 카드의 말풍선, 대표 말풍선 [heroLineId]와 받아 둔 대표 말풍선.
     * 단체방이면 산타의 한마디가 이 장면 창의 다른 사람 반응 낱말을 써도 지어낸 낱말로 치지 않는다([RoastBrief.inventedSceneNounIn]).
     */
    fun sceneLines(heroLineId: Int?): List<Int> =
        (evidence.lineIds() + kept.lineIds() + listOfNotNull(heroLineId, keptConclusion.hero?.heroLineId)).distinct()

    /** 결론 조각이 그대로 옮기면 안 되는 판정 한 줄들(이 응답의 것과 받아 둔 것). */
    fun verdicts(): List<String> = listOfNotNull(verdictLine.takeIf(String::isNotBlank), keptVerdict).distinct()
}
