package com.santacut.presentation.roast.response

import com.fasterxml.jackson.annotation.JsonValue
import com.santacut.application.roast.result.RecapDefinitionResults

/** '점수와 지표 기준' 정의 목록. JSON에서는 배열 하나로 나간다. */
class DefinitionResponses(@field:JsonValue private val values: List<DefinitionResponse>) {
    companion object {
        fun from(definitions: RecapDefinitionResults): DefinitionResponses =
            DefinitionResponses(definitions.values.map { definition -> DefinitionResponse(definition.key, definition.title, definition.text) })
    }
}
