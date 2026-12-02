package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.Slots

/**
 * 결론 마지막 한 줄의 꼴 하나(roast/rules.json의 final_shapes, 리캡 13차). 덱마다 시드로 꼴 하나를 정해 순위 자리({rank})가 문장의 다른 곳에 오게 한다.
 * 12차 실측 마지막 한 줄 여섯 개가 모두 '… {rank} 확정.'·'선물 배송 접수.' 꼴로 끝났다. 작가 첫 후보가 이 꼴을 쓰고, 마지막 한 줄이 떨어지면 서버가 이 꼴을 채워 쓴다.
 *
 * @property key 꼴 이름(count, own_words 등)
 * @property phrase 대표 칩이 입버릇 칩일 때의 꼴. {habit}에 입버릇, {chip_value}에 칩 값이 들어간다.
 * @property label 대표 칩이 지표 칩일 때의 꼴. {habit}에 칩 이름, {chip_value}에 칩 값이 들어간다.
 */
data class FinalShape(val key: String, val phrase: String, val label: String) {
    /** 대표 칩이 입버릇 칩이면([quoted]) [phrase], 아니면 [label] 꼴. 작가 입력 final_shape에 싣는다. */
    fun templateFor(quoted: Boolean): String = if (quoted) phrase else label

    /** [habit]과 [chipValue]로 채운 마지막 한 줄. 순위 자리({rank})는 그대로 둔다. 자리 바로 뒤 조사는 값의 끝소리에 맞춘다([Slots.fill]). */
    fun filledWith(habit: String, chipValue: String, quoted: Boolean): String =
        Slots.of(HABIT_NAME to habit, VALUE_NAME to chipValue).fillKnown(templateFor(quoted))

    /** 칩 값 자리({chip_value})를 쓰는 꼴인지. 대표 칩 숫자가 기록 카드에 이미 찍힌 덱(19판)은 이 꼴을 앞세우지 않는다. */
    fun usesValue(): Boolean = VALUE_SLOT in phrase || VALUE_SLOT in label

    companion object {
        const val HABIT_SLOT = "{habit}"
        const val VALUE_SLOT = "{chip_value}"
        private const val HABIT_NAME = "habit"
        private const val VALUE_NAME = "chip_value"
    }
}
