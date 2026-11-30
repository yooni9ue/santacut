package com.santacut.domain.roast.model

/**
 * 후보 고르기([RoastCandidates.choose])의 결과: 고른 응답 [output]과 편집 호출에 넘길 필드별 후보 [fields](작가 프롬프트 17판).
 */
class CandidatePick(val output: RoastOutput, val fields: List<FieldCandidates>)
