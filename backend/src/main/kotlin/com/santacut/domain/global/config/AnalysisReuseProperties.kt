package com.santacut.domain.global.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 같은 채점 입력 재사용 설정.
 *
 * @property reuseSameDigest 같은 참가자가 같은 채점 입력으로 다시 내면 AI를 부르지 않고 지난 결과를 옮겨 적을지. 기본은 꺼서 올릴 때마다 새로 채점한다.
 */
@ConfigurationProperties(prefix = "santacut.analysis")
data class AnalysisReuseProperties(
    val reuseSameDigest: Boolean = false,
)
