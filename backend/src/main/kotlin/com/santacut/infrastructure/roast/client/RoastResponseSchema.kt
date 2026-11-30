package com.santacut.infrastructure.roast.client

import com.santacut.domain.roast.model.RoastOptions
import com.santacut.domain.roast.model.RoastTextKind

/**
 * 팩폭 작가 응답의 JSON 스키마(작가 프롬프트 15판, 리캡 덱). Gemini 구조화 출력으로 보내 응답 형태를 모델 쪽에서 강제한다.
 * 15판부터 문장 필드는 후보 배열로 받는다: 판정 한 줄(verdict_line_options), 근거 카드마다 라벨·한 줄(label_options, line_options),
 * 결론의 칭호·마지막 한 줄·산타의 한마디(title_options, final_line_options, santa_memo_options). 서버가 후보 가운데 실을 문장을 고른다.
 * 후보는 [RoastOptions.MAX_OPTIONS]개까지 받고, 고쳐 쓰기 요청(repair)에서 맡기지 않은 필드는 빈 배열로 둘 수 있어 최소 개수는 두지 않는다.
 * 서버는 14판까지의 한 문자열 응답(verdict_line 등)도 그대로 읽는다([com.santacut.domain.roast.model.RoastJson.textsOf]).
 * line_id와 hero_line_id는 정수이고, 점수 깎인 말과 말풍선으로 보여 줄 수 없는 칩(QuoteRule.NONE)의 카드는 line_id를 null로 둘 수 있다.
 * 문장 후보마다 서버 검증과 같은 글자 수 상한([RoastTextKind.maxLength])을 `maxLength`로, 허용 범위를 `description`으로 싣는다. Gemini 구조화 출력은
 * 지원하지 않는 제약을 조용히 빼거나 지키지 않을 수 있어 `maxLength`를 강제 장치로 믿지 않고, 지키는지는 도메인 모델([com.santacut.domain.roast.model.RoastReview])이 검증한다.
 * 근거 카드 수는 서버 슬롯 수가 입력마다 달라 스키마에 박지 않는다.
 */
object RoastResponseSchema {
    private const val STRING = """{"type":"string"}"""
    private const val NULLABLE_INTEGER = """{"type":"integer","nullable":true}"""
    private const val KIND = """{"type":"string","enum":["reason","cut","keep"]}"""

    /** 스키마 JSON 문자열. */
    val JSON: String = schema()

    private fun schema(): String {
        val evidence = """{"type":"object","properties":{"kind":$KIND,"line_id":$NULLABLE_INTEGER,"chip_key":$STRING,""" +
            """"label_options":${options(RoastTextKind.LABEL)},"line_options":${options(RoastTextKind.EVIDENCE_LINE)}},""" +
            """"required":["kind","line_id","chip_key","label_options","line_options"]}"""
        val conclusion = """{"type":"object","properties":{"title_options":${options(RoastTextKind.TITLE)},"hero_line_id":$NULLABLE_INTEGER,""" +
            """"hero_chip_key":$STRING,"final_line_options":${options(RoastTextKind.FINAL_LINE)},"santa_memo_options":${options(RoastTextKind.SANTA_MEMO)}},""" +
            """"required":["title_options","hero_line_id","hero_chip_key","final_line_options","santa_memo_options"]}"""
        return """{"type":"object","properties":{"verdict_line_options":${options(RoastTextKind.VERDICT_LINE)},""" +
            """"evidence":{"type":"array","items":$evidence},"conclusion":$conclusion},""" +
            """"required":["verdict_line_options","evidence","conclusion"]}"""
    }

    private fun options(kind: RoastTextKind): String =
        """{"type":"array","maxItems":${RoastOptions.MAX_OPTIONS},"items":${text(kind)},"description":"서로 다른 후보 두세 개. 맡기지 않은 고쳐 쓰기 필드는 빈 배열"}"""

    private fun text(kind: RoastTextKind): String =
        """{"type":"string","maxLength":${kind.maxLength},"description":"공백과 문장부호를 포함해 ${kind.minLength}~${kind.maxLength}자"}"""
}
