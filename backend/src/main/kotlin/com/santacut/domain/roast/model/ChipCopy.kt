package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 칩 하나(또는 같은 머리말 칩 묶음)의 대체 라벨과 한 줄(roast/fallback.json의 chips). 통계 카드 문구가 그 칩을 말하게 한다.
 * 근거 종류(이유, 깎인 말, 살아남은 말)마다 따로 두어 카드 온도를 맞춘다.
 *
 * @property keys 이 문구를 쓰는 칩 key
 * @property prefix 이 머리말로 시작하는 칩 key에도 쓴다(입버릇 칩 `phrase_`). 없으면 null이다.
 * @property mildCut 높은 점수 가운데 가장 낮아 억지로 깎인 말이 된 칩(컷 이상 항목 점수)의 순한 깎인 말 문구. 없으면 null이다.
 * @property titles 이 칩 버릇으로 사람을 부르는 대체 칭호 후보('새벽 출몰러'). 작가 결론이 떨어졌을 때 '석탄 수집가' 같은 구간 고정 칭호 대신 쓴다.
 * @property habits 이 칩 버릇의 이름(펀치 틀 빈칸에 넣는 명사구, '새벽 출몰'). 대체 마지막 한 줄을 이 사람 버릇으로 채운다.
 * @property lowReason 칩 횟수가 적을 때([RoastChip.isLowCount]) 쓰는 이유 문구. ''헐' 한마디에 판이 열렸다'처럼 몇 번 안 친 입버릇에 방을 움직였다고 말하지 않고
 * '아껴 쳤는데 그게 최다임'처럼 적은 횟수를 그대로 놀린다. 없으면 [reason]을 쓴다.
 * @property lowCut 칩 횟수가 적을 때 쓰는 깎인 말 문구. '연발에 귀가 닳았다'처럼 잦다고 말하지 않는다. 없으면 [cut]을 쓴다.
 */
data class ChipCopy(
    val keys: List<String> = emptyList(),
    val prefix: String? = null,
    val reason: EvidenceCopy,
    val cut: EvidenceCopy,
    val keep: EvidenceCopy,
    @JsonProperty("mild_cut") val mildCut: EvidenceCopy? = null,
    val titles: CopyTemplates = CopyTemplates.EMPTY,
    val habits: CopyTemplates = CopyTemplates.EMPTY,
    @JsonProperty("low_reason") val lowReason: EvidenceCopy? = null,
    @JsonProperty("low_cut") val lowCut: EvidenceCopy? = null,
) {
    /** [chipKey] 칩에 이 문구를 쓰는지. */
    fun covers(chipKey: String): Boolean = chipKey in keys || (prefix != null && chipKey.startsWith(prefix))

    /** [kind] 문구. [mild]이고 순한 깎인 말 문구가 있으면 깎인 말에 그것을 쓰고, 칩 횟수가 적으면([low]) 적은 횟수 문구가 있을 때 그것을 쓴다. */
    fun copyOf(kind: EvidenceKind, mild: Boolean = false, low: Boolean = false): EvidenceCopy = when (kind) {
        EvidenceKind.REASON -> lowReason?.takeIf { low } ?: reason
        EvidenceKind.CUT -> mildCut?.takeIf { mild } ?: lowCut?.takeIf { low } ?: cut
        EvidenceKind.KEEP -> keep
    }

    /** 모든 종류의 고정 라벨과 한 줄. */
    fun plainTexts(): List<String> = copies().flatMap(EvidenceCopy::plainTexts)

    private fun copies(): List<EvidenceCopy> = listOfNotNull(reason, cut, keep, mildCut, lowReason, lowCut)

    /**
     * key·머리말이 없거나, 종류별 문구에 고정 문장이 없거나, 한 줄 후보가 [MIN_LINES]개보다 적거나, 칭호·버릇 이름에 고정 문장이 없는지.
     * 한 줄 후보를 셋 이상 두어 시드로 고른 대체 카드가 사람마다 같은 꼴로 찍히지 않게 한다.
     */
    fun isMalformed(): Boolean =
        (keys.isEmpty() && prefix.isNullOrBlank()) || copies().any { copy -> copy.isMalformed() || copy.lineCount() < MIN_LINES } ||
            titles.lacksPlain() || habits.lacksPlain()

    companion object {
        /** 종류마다 둘 대체 한 줄 후보의 최소 수. */
        const val MIN_LINES = 3
    }
}
