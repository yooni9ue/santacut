package com.santacut.domain.share.model

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

/** 공유한 결론 카드의 요약 칸(많아야 여섯 칸). JSON에서는 [RecapDeckHighlight] 배열 하나로 저장한다. */
data class RecapDeckHighlights @JsonCreator(mode = JsonCreator.Mode.DELEGATING) constructor(
    @field:JsonValue private val values: List<RecapDeckHighlight>,
) {
    /** [keep]을 만족하는 칸만 남긴 요약 칸. */
    fun filtered(keep: (RecapDeckHighlight) -> Boolean): RecapDeckHighlights = RecapDeckHighlights(values.filter(keep))

    /** 저장한 순서대로 하나씩 [convert]로 바꾼다. 화면에 그릴 값을 만들 때 쓴다. */
    fun <T> convertEach(convert: (RecapDeckHighlight) -> T): List<T> = values.map(convert)
}
