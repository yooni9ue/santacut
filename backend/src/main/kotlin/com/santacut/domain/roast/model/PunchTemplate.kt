package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.FinalSound
import com.santacut.domain.dossier.model.Josa

/**
 * 결론 마지막 한 줄(final_line)의 펀치 틀 하나(roast/punch.json). 작가에게는 [template]만 추천으로 보내고, 서버는 [marker]로 그 틀을 썼는지 본다.
 * 작가 문장이 끝내 검증을 통과하지 못하면 [fallback]을 대체 마지막 한 줄로 쓴다.
 *
 * @property template 작가에게 보내는 틀. 괄호 빈칸((버릇), (본인 말) 등)은 작가가 이 사람의 말이나 버릇으로 채운다.
 * @property marker 이 틀을 가려내는 표지. 허용 유행어 줄기나 구간 펀치 틀 표지 가운데 하나다(체포하겠, 딸깍, 프리패스, 야~ 등).
 * @property fallback 빈칸을 채운 대체 마지막 한 줄. 검증 규칙(글자 수, 숫자, 판정 방향 등)을 지켜야 한다.
 */
data class PunchTemplate(val template: String, val marker: String, val fallback: String) {
    /** 틀과 대체 문장이 [rules]의 펀치 표지로 [marker]를 품었는지 본 위반. [where]는 위반 설명 머리말이다. */
    fun violations(where: String, rules: RoastRules): List<String> = listOfNotNull(
        "$where: template·marker·fallback이 비었다".takeIf { template.isBlank() || marker.isBlank() || fallback.isBlank() },
        "$where: template에 펀치 표지 $marker 가 없다".takeUnless { marker in rules.punchMarksIn(template) },
        "$where: fallback에 펀치 표지 $marker 가 없다".takeUnless { marker in rules.punchMarksIn(fallback) },
    )

    /** 틀이나 대체 문장이 닳은 밈 끝말([RoastRules.wornTails])을 쓰는지. 서버 대체 문장은 이런 틀을 건너뛴다. */
    fun isWorn(rules: RoastRules): Boolean = rules.isWornIn(template) || rules.isWornIn(fallback)

    /** 유행어 없는 틀인지. 틀과 대체 문장 모두 허용 유행어를 쓰지 않는다(표지가 프리패스·이야~ 같은 구간 펀치 틀 표지다). */
    fun isPlain(rules: RoastRules): Boolean = rules.slangCountIn(template) == 0 && rules.slangCountIn(fallback) == 0

    /** [text]가 이 틀을 썼는지. 따옴표 인용 밖에 [marker]가 있어야 한다. */
    fun isUsedIn(text: String, rules: RoastRules): Boolean = marker in rules.punchMarksIn(text)

    /** 칭호 빈칸((칭호))이 있는 틀인지. 이 틀로 쓴 마지막 한 줄은 실릴 칭호를 품어야 한다. */
    fun hasTitleSlot(): Boolean = SLOT.findAll(template).any { slot -> slot.groupValues[NAME_GROUP] == TITLE_SLOT }

    /**
     * 틀의 괄호 빈칸을 이 사람 버릇으로 채운 마지막 한 줄. (칭호)는 [title], (입버릇)은 입버릇 표기 [phrase], 나머지 빈칸((버릇), (습관), (사실) 등)은
     * 버릇 이름 [habit]으로 채운다. 빈칸 바로 뒤(닫는 따옴표 뒤도)의 조사는 채운 말의 받침에 맞춘다('다정왕국는'이 아니라 '다정왕국은').
     * 채울 말이 없는 빈칸이 있으면 null이다.
     */
    fun filledWith(habit: String?, phrase: String?, title: String?): String? {
        val slots = SLOT.findAll(template).toList()
        if (slots.isEmpty() || slots.any { slot -> valueOf(slot.groupValues[NAME_GROUP], habit, phrase, title) == null }) return null
        return SLOT.replace(template) { slot ->
            val value = checkNotNull(valueOf(slot.groupValues[NAME_GROUP], habit, phrase, title))
            value + slot.groupValues[QUOTE_GROUP] + particleAfter(value, slot.groupValues[PARTICLE_GROUP])
        }
    }

    companion object {
        /** 괄호 빈칸과 그 뒤의 닫는 따옴표·조사. 조사는 긴 꼴(으로, 이야, 이라)을 먼저 맞춘다. */
        private val SLOT = Regex("\\(([^()]+)\\)(['’]?)(으로|이야|이라|은|는|이|가|을|를|로|야|과|와)?")
        private const val NAME_GROUP = 1
        private const val QUOTE_GROUP = 2
        private const val PARTICLE_GROUP = 3
        private const val TITLE_SLOT = "칭호"
        private const val PHRASE_SLOT = "입버릇"

        /** 서술격 '이라'. 받침 없는 말 뒤에서는 '라'다(새벽 출몰이라고요, '빨리'라고요). */
        private const val COPULA_QUOTE = "이라"
        private const val COPULA_QUOTE_AFTER_VOWEL = "라"

        private fun valueOf(name: String, habit: String?, phrase: String?, title: String?): String? = when (name) {
            TITLE_SLOT -> title
            PHRASE_SLOT -> phrase
            else -> habit
        }

        /** [value] 뒤에 붙일 조사. 틀에 적힌 조사 [particle]을 받침에 맞는 꼴로 바꾼다. 조사가 없으면 빈 문자열이다. */
        private fun particleAfter(value: String, particle: String): String = when {
            particle.isEmpty() -> particle
            particle == COPULA_QUOTE -> if (FinalSound.of(value) == FinalSound.NONE) COPULA_QUOTE_AFTER_VOWEL else COPULA_QUOTE
            else -> Josa.of(particle)?.after(value) ?: particle
        }
    }
}
