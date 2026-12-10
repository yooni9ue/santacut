package com.santacut.domain.analysis.model

/**
 * 총점 공식 판. 결과 화면이 어느 공식으로 낸 총점인지 밝히는 데 쓴다.
 */
enum class ScoreFormulaVersion {
    /** 네 항목을 모두 가중 합산한다(근거 부족 항목도 사전값으로 들어간다). 이 공식을 바꾸기 전 평가와 공식을 끈 평가다. */
    ALL_DIMENSIONS,

    /** 근거 부족 항목을 빼고 남은 항목의 가중치로 다시 나눈다. 옛 공식 합계도 함께 남긴다. */
    EXCLUDE_LOW_CONFIDENCE,
}
