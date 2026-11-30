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
     * 관찰 자체와 같은 펀치, 관찰과 낱말 첫 음절이 겹치는 펀치(녹였다·녹아내렸다)는 건너뛴다. 겹치지 않는 펀치가 없으면 덱에 아직 없는 펀치를 쓰고,
     * 그것도 없을 때만 후보 한 줄을 그대로 쓴다. [avoidRoom]이면(둘이 나눈 대화, 말수 적은 사람) 방·단톡·다들·분위기를 말하는 관찰과 펀치([ROOM])를 빼고 고른다.
     * 빼고 나서 남는 것이 없으면 그대로 쓴다.
     */
    fun lineAt(index: Int, phrase: String?, seed: Int = 0, deckLines: List<String> = emptyList(), avoidRoom: Boolean = false): String {
        val all = lines.candidates(phrase, RoastTextKind.EVIDENCE_LINE.maxLength)
        val candidates = if (avoidRoom) withoutRoomSetups(all) else all
        val line = candidates[index.mod(candidates.size)]
        val setup = setupOf(line) ?: return line
        val own = punchOf(line)
        val pool = ((if (avoidRoom) all else candidates).mapNotNull(::punchOf) + punches.allFilled(phrase)).distinctBy(::bare)
            .let { punchPool -> if (avoidRoom) withoutRoom(punchPool) else punchPool }
        val used = deckLines.mapNotNull(::punchOf).map(::bare).toSet()
        val start = (index + seed.mod(SEED_SPREAD) / PUNCH_SHIFT).mod(pool.size)
        val fresh = (pool.drop(start) + pool.take(start)).filter { punch ->
            bare(punch) != bare(setup) && bare(punch) !in used && "$setup $punch".codePointCount(0, "$setup $punch".length) <= RoastTextKind.EVIDENCE_LINE.maxLength
        }
        val punch = fresh.firstOrNull { candidate -> candidate == own || !echoes(setup, candidate) } ?: fresh.firstOrNull()
        return punch?.let { chosen -> "$setup $chosen" } ?: line
    }

    companion object {
        /** 방 효과를 말하는 낱말(단톡, 다들, 방, 분위기, 공기). 둘이 나눈 대화나 말수 적은 사람의 대체 한 줄에서 뺀다. */
        private val ROOM = Regex("단톡|다들|톡방|분위기|공기|(?<![가-힣])방(?:이|가|은|는|을|를|에|에서|의|도|까지|으로|만)?(?![가-힣])")

        private fun withoutRoom(texts: List<String>): List<String> = texts.filterNot(ROOM::containsMatchIn).ifEmpty { texts }

        /** 관찰(첫 박자)에 방 낱말이 없는 한 줄 후보. 펀치는 따로 방 낱말 없는 것으로 바꿔 붙이므로 관찰만 본다. 남는 것이 없으면 그대로다. */
        private fun withoutRoomSetups(lines: List<String>): List<String> =
            lines.filterNot { line -> ROOM.containsMatchIn(setupOf(line) ?: line) }.ifEmpty { lines }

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

        private val WORD = Regex("[가-힣]+")

        /**
         * 펀치 [punch]가 관찰 [setup]의 낱말과 첫 음절이 같은 낱말을 쓰는지(같은 줄기를 되읽는지). 한 음절 낱말('방')도 본다.
         * '방 공기를 살렸음. 방 온도가 올라갔음.'처럼 두 박자가 같은 뜻을 되풀이하던 짝을 막는다.
         */
        private fun echoes(setup: String, punch: String): Boolean {
            val heads = WORD.findAll(setup).map { match -> match.value.first() }.toSet()
            return WORD.findAll(punch).any { match -> match.value.first() in heads }
        }

        /** 견줄 때 쓰는 글자만 남긴 꼴. 끝 마침표와 띄어쓰기 차이는 같은 박자로 본다. */
        private fun bare(beat: String): String = beat.replace(NON_LETTERS, "")
    }
}
