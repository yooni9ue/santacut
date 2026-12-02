package com.santacut.domain.global.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 진행 화면(산타 춤) 최소 노출 시간 설정([com.santacut.domain.analysis.model.AnalysisPacing]).
 *
 * @property minVisibleSeconds 작업을 만든 뒤 준비된 단계(RANKING_PENDING, SUCCEEDED)를 보여 주기까지 기다리는 초. 0이면 끈다.
 */
@ConfigurationProperties(prefix = "santacut.analysis")
data class AnalysisPacingProperties(
    val minVisibleSeconds: Long = 12,
)
