package com.santacut.domain.roast.service

import com.santacut.TestRecapFacts.briefOf
import com.santacut.TestRecapFacts.metric
import com.santacut.TestRecapFacts.phrase
import com.santacut.TestRecapStats
import com.santacut.TestRoasts
import com.santacut.domain.prompt.model.Prompt
import com.santacut.domain.prompt.model.PromptName
import com.santacut.domain.roast.model.RoastChecks
import com.santacut.domain.roast.model.RoastPreferences
import com.santacut.domain.roast.model.RoastSlots
import com.santacut.infrastructure.global.config.RoastModelProperties
import com.santacut.infrastructure.roast.client.RoastClient
import com.santacut.infrastructure.roast.client.ScriptedChatModel
import com.santacut.infrastructure.roast.repository.RoastRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.springframework.ai.chat.client.ChatClient
import java.time.Clock
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 작가 호출 흐름(작가 프롬프트 15판): 첫 호출 뒤 빈 필드는 대화 전문 없이 그 필드의 문맥만 실은 좁은 고쳐 쓰기 호출로 채우고,
 * 첫 응답을 JSON으로 읽지 못했을 때만 전체 입력을 다시 보낸다. 호출은 많아야 세 번이다. 채팅 모델 경계를 정해 둔 답으로 바꿔 끼워 본다.
 */
class RoastServiceRepairTest {
    private val brief = briefOf(
        GIFT, listOf(metric(KIND, 33.0, 99.0), phrase("hwaiting", "화이팅", "18번"), phrase("gomawo", "고마워", "53번")),
        listOf("고마워 자기 진짜 최고야", "자기도 오늘 하루 화이팅이야", "포폴부터 모의면접까지 다 고마워 진심으로", "회사 앞에 놓고 왔어 도시락"),
        RoastSlots(2, 0, 0), quotes = listOf("화이팅", "고마워"), kinds = TestRoasts.dossier.kinds, transcript = true, partners = 1,
    )
    private val prompt = Prompt.initial(PromptName.ROAST, "작가 프롬프트", Instant.EPOCH)

    private fun serviceOf(model: ScriptedChatModel, properties: RoastModelProperties = QUALITY): RoastService {
        return RoastService(
            mock(RoastRepository::class.java), RoastClient(ChatClient.builder(model), properties), TestRoasts.catalog, TestRoasts.dossier,
            TestRoasts.mapper, properties, Clock.systemUTC(), TestRecapStats.copy,
        )
    }

    @Test
    fun `첫 응답에서 떨어진 판정 한 줄은 그 필드만 맡긴 고쳐 쓰기 호출로 채운다`() {
        val model = ScriptedChatModel(listOf(FIRST, REPAIR))
        val sheet = serviceOf(model).ask(brief, prompt) { }

        assertFalse(RoastChecks.VERDICT_LINE_FIELD in sheet.missingFields(), sheet.missingFields().toString())
        assertTrue(model.userTexts.size in 2..QUALITY.maxCalls(), model.userTexts.size.toString())
        val repair = model.userTexts[1]
        assertTrue("\"task\":\"repair\"" in repair, repair)
        assertTrue("\"field\":\"verdict_line\"" in repair, repair)
        assertTrue("숫자 표현" in repair, repair)
        assertFalse("\"transcript\"" in repair, repair)
        assertTrue(repair.length < model.userTexts[0].length, "고쳐 쓰기 요청은 첫 입력보다 짧다")
    }

    @Test
    fun `첫 응답을 JSON으로 읽지 못하면 다음 호출은 전체 입력을 다시 보낸다`() {
        val model = ScriptedChatModel(listOf("읽을 수 없는 답", FIRST, REPAIR))
        serviceOf(model).ask(brief, prompt) { }

        assertTrue("\"transcript\"" in model.userTexts[1], model.userTexts[1])
        assertTrue("\"rewrite\"" in model.userTexts[1], model.userTexts[1])
    }

    @Test
    fun `빈 필드가 남아도 호출은 설정한 최대 호출 수를 넘지 않는다`() {
        val model = ScriptedChatModel(listOf(FIRST))
        serviceOf(model).ask(brief, prompt) { }

        assertEquals(MAX_CALLS, model.userTexts.size)
        assertEquals(MAX_CALLS, QUALITY.maxCalls())
    }

    @Test
    fun `고쳐 쓰기 응답을 JSON으로 읽지 못하면 세 번째 호출은 전체 입력을 다시 보낸다`() {
        val model = ScriptedChatModel(listOf(FIRST, "읽을 수 없는 답", REPAIR))
        serviceOf(model).ask(brief, prompt) { }

        assertTrue("\"task\":\"repair\"" in model.userTexts[1], model.userTexts[1])
        assertTrue("\"transcript\"" in model.userTexts[2], model.userTexts[2])
        assertEquals(MAX_CALLS, model.userTexts.size)
    }

    @Test
    fun `편집 프롬프트가 있으면 둘째 호출은 대화 전문 없이 후보만 실은 편집이고 고쳐 쓰기는 한 번만 남는다`() {
        val model = ScriptedChatModel(listOf(FIRST, EDIT, REPAIR))
        val editor = Prompt.initial(PromptName.ROAST_EDITOR, "편집 프롬프트", Instant.EPOCH)
        val sheet = serviceOf(model).ask(brief, prompt, editor) { }

        val edit = model.userTexts[1]
        assertTrue("\"task\":\"edit\"" in edit, edit)
        assertFalse("\"transcript\"" in edit, edit)
        assertTrue("\"task\":\"repair\"" in model.userTexts[2], model.userTexts[2])
        assertEquals(MAX_CALLS, model.userTexts.size)
        assertFalse(RoastChecks.VERDICT_LINE_FIELD in sheet.missingFields(), sheet.missingFields().toString())
    }

    @Test
    fun `편집 호출이 실패하거나 읽을 수 없는 답이면 첫 응답 고르기를 그대로 쓰고 호출은 세 번을 넘지 않는다`() {
        val editor = Prompt.initial(PromptName.ROAST_EDITOR, "편집 프롬프트", Instant.EPOCH)
        val plain = serviceOf(ScriptedChatModel(listOf(FIRST, REPAIR)), RoastModelProperties(editorEnabled = false, maxRewrites = RoastModelProperties.MAX_REWRITES)).ask(brief, prompt) { }

        listOf(ScriptedChatModel.FAIL, "읽을 수 없는 답").forEach { editReply ->
            val model = ScriptedChatModel(listOf(FIRST, editReply, REPAIR))
            val sheet = serviceOf(model).ask(brief, prompt, editor) { }

            assertTrue("\"task\":\"edit\"" in model.userTexts[1], model.userTexts[1])
            assertTrue(model.userTexts.size <= MAX_CALLS, model.userTexts.size.toString())
            assertEquals(plain.keptEvidence().toKept(), sheet.keptEvidence().toKept(), editReply)
            assertEquals(plain.keptConclusion().texts(), sheet.keptConclusion().texts(), editReply)
        }
    }

    @Test
    fun `편집이 꺼져 있으면 편집 프롬프트가 있어도 편집 호출을 하지 않는다`() {
        val model = ScriptedChatModel(listOf(FIRST, REPAIR))
        val editor = Prompt.initial(PromptName.ROAST_EDITOR, "편집 프롬프트", Instant.EPOCH)
        serviceOf(model, RoastModelProperties(editorEnabled = false, maxRewrites = RoastModelProperties.MAX_REWRITES)).ask(brief, prompt, editor) { }

        assertTrue(model.userTexts.none { text -> "\"task\":\"edit\"" in text }, model.userTexts.toString())
    }

    @Test
    fun `편집이 장면 오독으로 drop한 필드는 비워 고쳐 쓰기 호출이 그 사유와 함께 다시 쓰고 비어 온 캐릭터 한 줄은 편집에 채우게 맡긴다`() {
        val model = ScriptedChatModel(listOf(FIRST, DROP_CARD, REPAIR))
        val editor = Prompt.initial(PromptName.ROAST_EDITOR, "편집 프롬프트", Instant.EPOCH)
        serviceOf(model).ask(brief, prompt, editor) { }

        assertTrue("\"fill\":true" in model.userTexts[1], model.userTexts[1])
        val repair = model.userTexts[2]
        assertTrue("\"task\":\"repair\"" in repair, repair)
        assertTrue("\"field\":\"evidence\"" in repair, repair)
        assertTrue(RoastPreferences.VETOED in repair, repair)
    }

    @Test
    fun `편집이 산타의 한마디를 drop하면 고쳐 쓰기 호출이 산타의 한마디도 맡는다`() {
        val model = ScriptedChatModel(listOf(FIRST, DROP_MEMO, REPAIR))
        val editor = Prompt.initial(PromptName.ROAST_EDITOR, "편집 프롬프트", Instant.EPOCH)
        serviceOf(model).ask(brief, prompt, editor) { }

        val repair = model.userTexts[2]
        assertTrue("\"field\":\"santa_memo\"" in repair, repair)
        assertTrue(RoastPreferences.VETOED in repair, repair)
    }

    @Test
    fun `편집 뒤에 남은 호출이 없거나 막은 필드가 너무 많으면 막음을 풀고 첫 응답 후보를 쓴다`() {
        val editor = Prompt.initial(PromptName.ROAST_EDITOR, "편집 프롬프트", Instant.EPOCH)
        val plain = serviceOf(ScriptedChatModel(listOf(FIRST, EDIT)), RoastModelProperties(editorEnabled = true, maxRewrites = 1)).ask(brief, prompt, editor) { }
        val noCallsLeft = serviceOf(ScriptedChatModel(listOf(FIRST, DROP_CARD)), RoastModelProperties(editorEnabled = true, maxRewrites = 1)).ask(brief, prompt, editor) { }
        assertEquals(plain.keptEvidence().toKept(), noCallsLeft.keptEvidence().toKept(), "다시 쓸 호출이 없으면 막지 않는다")

        val model = ScriptedChatModel(listOf(FIRST, DROP_MANY, REPAIR))
        val many = serviceOf(model).ask(brief, prompt, editor) { }
        assertFalse(RoastPreferences.VETOED in model.userTexts[2], "막은 필드가 셋 이상이면 막음을 푼다")
        assertEquals(plain.keptEvidence().toKept(), many.keptEvidence().toKept())
    }

    companion object {
        private const val DROP_MEMO = """{"picks":[{"field":"santa_memo","index":0,"rewrite":"","check":"drop"}]}"""
        private const val DROP_MANY = """{"picks":[{"field":"evidence[0]","index":0,"rewrite":"","check":"drop"},""" +
            """{"field":"evidence[1]","index":0,"rewrite":"","check":"drop"},{"field":"santa_memo","index":0,"rewrite":"","check":"drop"}]}"""
        private const val DROP_CARD = """{"picks":[{"field":"evidence[0]","index":0,"rewrite":"","check":"drop"}]}"""
        private const val EDIT = """{"picks":[]}"""
        private const val GIFT = 7600
        private const val MAX_CALLS = 3

        /**
         * 편집과 고쳐 쓰기를 모두 켠 품질 설정(2026-12-08 오너 결정, `ROAST_EDITOR_ENABLED=true`, `ROAST_MAX_REWRITES=2`). 2026-12-15부터 기본값은 속도 우선이라
         * 편집을 끄고 고쳐 쓰기를 한 번만 하지만, 되돌릴 수 있는 설정이라 이 경로를 그대로 검사한다.
         */
        private val QUALITY = RoastModelProperties(editorEnabled = true, maxRewrites = RoastModelProperties.MAX_REWRITES)
        private const val KIND = "kind_words_density"

        /** 판정 한 줄 후보가 모두 숫자 표현으로 떨어지는 첫 응답(15판 후보 배열). */
        private val FIRST = """{"verdict_line_options":["화이팅 세 번에 선물 확정.","고마워 두 번에 선물 확정."],""" +
            """"evidence":[{"kind":"reason","line_id":2,"chip_key":"phrase_hwaiting","label_options":["응원배송상"],""" +
            """"line_options":["첫마디부터 화이팅 보내고 시작했음. 받는 쪽 할 일이 응원 답장 쓰느라 밀림."]},""" +
            """{"kind":"reason","line_id":1,"chip_key":"$KIND","label_options":["칭찬배송상"],"line_options":["자기 최고야를 인사처럼 건넸음. 듣는 쪽 답장이 길어지는 중."]}],""" +
            """"conclusion":{"title_options":["응원 배송러"],"hero_line_id":3,"hero_chip_key":"phrase_gomawo",""" +
            """"final_line_options":["도시락까지 챙긴 응원단, 선물 확정."],"santa_memo_options":["화이팅 배달은 산타가 수첩에 따로 적어 둠."]}}"""

        /** 판정 한 줄만 채운 고쳐 쓰기 응답. 맡지 않은 필드는 빈 배열이다. */
        private const val REPAIR = """{"verdict_line_options":["도시락 챙긴 화이팅, 선물 확정."],"evidence":[],""" +
            """"conclusion":{"title_options":[],"hero_line_id":null,"hero_chip_key":"","final_line_options":[],"santa_memo_options":[]}}"""
    }
}
