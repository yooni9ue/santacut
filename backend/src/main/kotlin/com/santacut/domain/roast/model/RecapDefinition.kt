package com.santacut.domain.roast.model

/**
 * 결과 화면 '점수와 지표 기준'에 싣는 정의 하나.
 *
 * @property key 정의 key(weights, score_formula, cut_line, burst, room_average, room_rank, service_rank, comparison, delivery)
 * @property title 정의 제목
 * @property text 정의 본문. 서버가 만든 글이라 그대로 찍는다.
 */
data class RecapDefinition(val key: String, val title: String, val text: String)
