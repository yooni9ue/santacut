package com.santacut.application.roast.result

/**
 * 심판 덱 문구 한 줄의 두 톤. 화면은 고른 톤(기본 매운맛)을 그린다. 둘 다 서버 고정 틀이거나 저장한 작가 문장이라 새로고침해도 같다.
 *
 * @property mild 순한맛
 * @property spicy 매운맛
 */
data class RecapToneLine(val mild: String, val spicy: String)
