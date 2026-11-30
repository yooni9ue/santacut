package com.santacut.infrastructure.roast.client

/**
 * 편집 호출 응답의 JSON 스키마(작가 프롬프트 17판, 편집 프롬프트 roast-editor). 필드마다 고른 후보 번호(index)와 한 번 다듬은 문장(rewrite, 다듬지 않으면 빈 문자열)이다.
 * 서버는 다듬은 문장을 모든 검증에 다시 돌린다([com.santacut.domain.roast.model.RoastEdit]).
 */
object RoastEditSchema {
    /** 다듬은 문장 글자 수 상한. 필드별 글자 수는 서버 검증이 다시 본다. */
    private const val MAX_REWRITE = 60

    /** 스키마 JSON 문자열. */
    const val JSON: String = """{"type":"object","properties":{"picks":{"type":"array","items":{"type":"object","properties":{""" +
        """"field":{"type":"string"},"index":{"type":"integer"},""" +
        """"rewrite":{"type":"string","maxLength":$MAX_REWRITE,"description":"한 번 다듬은 문장. 고른 후보가 이미 가장 웃기면 빈 문자열"}},""" +
        """"required":["field","index","rewrite"]}}},"required":["picks"]}"""
}
