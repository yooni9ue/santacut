package com.santacut.domain.share.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude

/**
 * 공유한 요약 카드의 착한 짓·나쁜 짓 칸(리캡 덱 17판). 덱의 첫 착한 짓·나쁜 짓 카드 값이다.
 *
 * @property label 상 이름
 * @property quote 본인 말풍선(이름 가림). 통계 카드면 null이다.
 * @property chipText 서버 칩 글자. 없으면 null이다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
data class RecapDeckSidePick(val label: String, val quote: String? = null, val chipText: String? = null)
