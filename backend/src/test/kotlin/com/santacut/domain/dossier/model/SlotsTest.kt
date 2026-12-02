package com.santacut.domain.dossier.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SlotsTest {
    private val slots = Slots.of("phrase" to "진짜", "count" to "12번", "value" to "100개당 3개")

    @Test
    fun `조사 슬롯은 값 없이 그 값에 맞는 조사만 쓴다`() {
        assertEquals("'진짜'를 12번 찍음", slots.fill("'{phrase}'{phrase:을} {count} 찍음"))
        assertEquals("12번이 증거", slots.fill("{count}{count:가} 증거"))
        assertEquals("100개당 3개를 풂", slots.fill("{value}{value:을} 풂"))
    }

    @Test
    fun `값 슬롯 바로 뒤에 적은 조사는 단위까지 붙은 값의 끝소리에 맞춰 고친다`() {
        assertEquals("'ㅇㅋ' 4번으로 왕관 나눠 씀", Slots.of("top" to "'ㅇㅋ' 4번").fill("{top}로 왕관 나눠 씀"))
        assertEquals("37자면 충분하다는 주의", Slots.of("longest" to "37자").fill("{longest}이면 충분하다는 주의"))
        assertEquals("40개면 충분", Slots.of("longest" to "40개").fill("{longest}면 충분"))
        assertEquals("170번으로 방 데움", Slots.of("kind" to "170번").fill("{kind}로 방 데움"))
        assertEquals("11월로 넘어감", Slots.of("month" to "11월").fill("{month}으로 넘어감"))
        assertEquals("'진짜'가 1위", Slots.of("phrase" to "진짜").fill("'{phrase}'이 1위"))
        assertEquals("3번이랑 2번", Slots.of("a" to "3번", "b" to "2번").fill("{a}랑 {b}"))
    }

    @Test
    fun `조사가 아니라 낱말이 이어지거나 끝소리를 모르는 값이면 적힌 글을 그대로 둔다`() {
        assertEquals("170번가득", Slots.of("kind" to "170번").fill("{kind}가득"))
        assertEquals("'ㅇㅋ'로 끝", Slots.of("phrase" to "ㅇㅋ").fill("'{phrase}'로 끝"))
        assertEquals("{rank} 확정", Slots.of("habit" to "빨리").fillKnown("{rank} 확정"))
    }

    @Test
    fun `자모로 끝나는 값에는 조사를 고를 수 없어 조사 슬롯을 쓴 템플릿은 채우지 않는다`() {
        val slots = Slots.of("phrase" to "ㄹㅇ")

        assertFalse(slots.canFill("'{phrase}'{phrase:을} 씀"))
        assertTrue(slots.canFill("'{phrase}' 씀"))
        assertEquals("'ㄹㅇ' 씀", Templates(listOf("'{phrase}'{phrase:을} 씀", "'{phrase}' 씀")).pick(TemplateSeed("seed"), slots))
    }

    @Test
    fun `값이 없는 슬롯이 있으면 채우지 않는다`() {
        assertFalse(slots.canFill("{phrase} {topic}"))
        assertNull(slots.fillOrNull("{topic}"))
        assertTrue(slots.canFill("{phrase}{phrase:로}"))
    }

    @Test
    fun `null 값은 슬롯에서 빠지고 합치면 뒤 값이 이긴다`() {
        val merged = Slots.of("phrase" to null, "count" to "1번") + Slots.of("count" to "2번")

        assertFalse(merged.canFill("{phrase}"))
        assertEquals("2번", merged.fill("{count}"))
    }
}
