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
 */
data class ConclusionContext(
    val verdictLine: String = "",
    val evidence: EvidenceDrafts = EvidenceDrafts.EMPTY,
    val passing: EvidenceDrafts = evidence,
    val kept: EvidenceDrafts = EvidenceDrafts.EMPTY,
    val keptConclusion: ConclusionParts = ConclusionParts(),
)
