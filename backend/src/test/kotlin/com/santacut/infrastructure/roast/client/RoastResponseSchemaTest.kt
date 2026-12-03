package com.santacut.infrastructure.roast.client

import com.google.genai.types.Schema
import com.santacut.domain.roast.model.RoastOptions
import com.santacut.domain.roast.model.RoastTextKind
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 작가 응답 스키마(프롬프트 15판)가 Gemini 스키마 형식으로 읽히고, 문장 필드마다 후보 배열(최대 [RoastOptions.MAX_OPTIONS]개)과
 * 후보마다 서버 검증과 같은 글자 수 상한을 싣는지 확인한다.
 */
class RoastResponseSchemaTest {
    private val schema: Schema = Schema.fromJson(RoastResponseSchema.JSON)
    private val properties = schema.properties().orElseThrow()

    @Test
    fun `판정 한 줄, 근거 라벨과 한 줄, 결론 칭호·마지막 한 줄·한마디 후보 배열에 검증과 같은 글자 수 상한을 싣는다`() {
        val evidence = properties.getValue("evidence").items().orElseThrow().properties().orElseThrow()
        val conclusion = properties.getValue("conclusion").properties().orElseThrow()

        assertOptions(RoastTextKind.VERDICT_LINE, properties.getValue("verdict_line_options"))
        assertOptions(RoastTextKind.LABEL, evidence.getValue("label_options"))
        assertOptions(RoastTextKind.EVIDENCE_LINE, evidence.getValue("line_options"))
        assertOptions(RoastTextKind.TITLE, conclusion.getValue("title_options"))
        assertOptions(RoastTextKind.FINAL_LINE, conclusion.getValue("final_line_options"))
        assertOptions(RoastTextKind.SANTA_MEMO, conclusion.getValue("santa_memo_options"))
        assertOptions(RoastTextKind.PERSONA_LINE, conclusion.getValue("persona_line_options"))
        assertTrue(evidence.getValue("chip_key").maxLength().isEmpty)
    }

    @Test
    fun `세 묶음과 근거·결론의 키를 모두 필수로 요구하고 농담 빼고 보기 필드는 없다`() {
        assertEquals(listOf("verdict_line_options", "evidence", "conclusion"), schema.required().orElseThrow())
        assertEquals(
            listOf("kind", "line_id", "chip_key", "angle", "label_options", "line_options"),
            properties.getValue("evidence").items().orElseThrow().required().orElseThrow(),
        )
        assertEquals(
            listOf("title_options", "hero_line_id", "hero_chip_key", "final_line_options", "santa_memo_options", "persona_line_options"),
            properties.getValue("conclusion").required().orElseThrow(),
        )
        assertTrue("verdict_mild" !in RoastResponseSchema.JSON)
    }

    private fun assertOptions(kind: RoastTextKind, field: Schema) {
        assertEquals(RoastOptions.MAX_OPTIONS.toLong(), field.maxItems().orElseThrow())
        val item = field.items().orElseThrow()
        assertEquals(kind.maxLength.toLong(), item.maxLength().orElseThrow())
        assertTrue(item.description().orElseThrow().contains("${kind.minLength}~${kind.maxLength}자"))
    }
}
