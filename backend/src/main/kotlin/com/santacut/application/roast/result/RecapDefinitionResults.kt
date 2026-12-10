package com.santacut.application.roast.result

import com.santacut.domain.roast.model.RecapDefinitions

/** '점수와 지표 기준' 정의 목록. 서버 순서 그대로다. */
data class RecapDefinitionResults(val values: List<RecapDefinitionResult>) {
    companion object {
        fun from(definitions: RecapDefinitions): RecapDefinitionResults =
            RecapDefinitionResults(definitions.toList().map { definition -> RecapDefinitionResult(definition.key, definition.title, definition.text) })
    }
}
