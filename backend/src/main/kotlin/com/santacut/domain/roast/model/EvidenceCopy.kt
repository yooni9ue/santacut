package com.santacut.domain.roast.model

/**
 * 근거 카드 종류 하나의 대체 라벨과 한 줄(roast/fallback.json). 통계 카드(말풍선 없이 칩만)에 쓴다.
 * 같은 종류의 카드가 여러 장이면 순서대로 돌려 쓰고, 입버릇 틀([CopyTemplates.PHRASE])은 칩의 입버릇 표기로 채운다.
 * 한 줄은 관찰(첫 박자)과 펀치(둘째 박자)로 짓는다. 펀치는 이 칩·종류의 펀치 풀(한 줄 후보들의 둘째 박자와 [punches])에서 시드로 고르고,
 * 덱에 이미 나온 펀치와 관찰과 같은 펀치는 건너뛴다. '방이 들썩였다' 같은 펀치가 덱 안에서 되풀이되거나 '판이 열렸다. 판이 열렸다.'처럼 두 박자가 같아지지 않게 한다.
 *
 * @property punches 이 칩·종류의 펀치 후보(한 줄 후보의 둘째 박자에 더한다). 입버릇 틀을 쓸 수 있다.
 */
data class EvidenceCopy(val labels: CopyTemplates, val lines: CopyTemplates, val punches: CopyTemplates = CopyTemplates.EMPTY) {
    /** 고정 라벨과 한 줄. */
    fun plainTexts(): List<String> = labels.plainTexts() + lines.plainTexts()

    fun isMalformed(): Boolean = labels.lacksPlain() || lines.lacksPlain()

    /** 한 줄 후보 수. */
    fun lineCount(): Int = lines.size()

    /** [index]번째 라벨. 입버릇 [phrase]를 넣어도 라벨 상한 안이면 입버릇을 넣은 상 이름('수고'장인상)을 쓴다. */
    fun labelAt(index: Int, phrase: String?): String = labels.pick(index, phrase, RoastTextKind.LABEL.maxLength)

    /**
     * [index]번째 관찰에 펀치 풀에서 고른 펀치를 붙인 한 줄. 입버릇 [phrase]를 넣고 한 줄 상한 안이면 그 문장을 쓴다.
     * 펀치는 [index]에 시드 [seed]의 윗자리를 더한 자리부터 돌려 고르고(시드 0이면 그 후보의 제 펀치), 덱의 다른 카드 한 줄 [deckLines]가 쓴 펀치와
     * 관찰 자체와 같은 펀치는 건너뛴다. 붙일 펀치가 없으면 후보 한 줄을 그대로 쓴다.
     */
    fun lineAt(index: Int, phrase: String?, seed: Int = 0, deckLines: List<String> = emptyList()): String {
        val candidates = lines.candidates(phrase, RoastTextKind.EVIDENCE_LINE.maxLength)
        val line = candidates[index.mod(candidates.size)]
        val setup = setupOf(line) ?: return line
        val pool = (candidates.mapNotNull(::punchOf) + punches.allFilled(phrase)).distinctBy(::bare)
        val used = deckLines.mapNotNull(::punchOf).map(::bare).toSet()
        val start = (index + seed.mod(SEED_SPREAD) / PUNCH_SHIFT).mod(pool.size)
        return (pool.drop(start) + pool.take(start)).asSequence()
            .filter { punch -> bare(punch) != bare(setup) && bare(punch) !in used }
            .map { punch -> "$setup $punch" }
            .firstOrNull { text -> text.codePointCount(0, text.length) <= RoastTextKind.EVIDENCE_LINE.maxLength } ?: line
    }

    companion object {
        /** 관찰과 펀치를 가르는 자리: 마침표 뒤 공백. 대체 한 줄은 모두 '관찰. 펀치.' 꼴이다. */
        private const val BEAT_BREAK = ". "

        /** 시드에서 펀치 자리를 고를 때 버리는 아랫자리. 아랫자리는 관찰 후보를 고르는 데 쓴다. */
        private const val PUNCH_SHIFT = 3
        private const val SEED_SPREAD = 1_000_003
        private val NON_LETTERS = Regex("[\\s.,~…?!]")

        /** [line]의 펀치(첫 마침표 뒤 둘째 박자). 박자가 하나뿐이면 null이다. */
        fun punchOf(line: String): String? = line.indexOf(BEAT_BREAK).takeIf { at -> at >= 0 }?.let { at -> line.substring(at + BEAT_BREAK.length).trim() }
            ?.takeIf(String::isNotEmpty)

        private fun setupOf(line: String): String? = line.indexOf(BEAT_BREAK).takeIf { at -> at >= 0 }?.let { at -> line.substring(0, at + 1) }

        /** 견줄 때 쓰는 글자만 남긴 꼴. 끝 마침표와 띄어쓰기 차이는 같은 박자로 본다. */
        private fun bare(beat: String): String = beat.replace(NON_LETTERS, "")
    }
}
