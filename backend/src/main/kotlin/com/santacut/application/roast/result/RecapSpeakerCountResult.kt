package com.santacut.application.roast.result

/** 분석 기간 안 한 사람의 메시지 수([com.santacut.domain.analysis.model.SpeakerCount]). [speaker]는 화자 표시(`본인`, `상대`, `상대1`)다. */
data class RecapSpeakerCountResult(val speaker: String, val count: Int)
