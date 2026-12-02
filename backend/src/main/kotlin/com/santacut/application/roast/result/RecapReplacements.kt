package com.santacut.application.roast.result

/**
 * 덱 되풀이 상한([RecapRepeatBudget])이 작가 글을 바꿀 때 쓰는 서버 대체 글. 판정 구간의 고정 문장과 고정 산타의 한마디다.
 * 대체 문장을 읽을 수 없으면(카탈로그 없이 만든 덱) null이고, 그 자리는 바꾸지 않는다.
 *
 * @property memo 산타의 한마디 대체 글(대표 버릇 없이 쓰는 고정 문장)
 * @property finalLine 마지막 한 줄 대체 글(유행어 없는 구간 문장)
 * @property verdictLine 판정 한 줄 대체 글(유행어 없는 구간 문장)
 * @property title 칭호 대체 글(구간 고정 칭호)
 */
data class RecapReplacements(val memo: String?, val finalLine: String?, val verdictLine: String?, val title: String?) {
    companion object {
        val NONE = RecapReplacements(null, null, null, null)
    }
}
