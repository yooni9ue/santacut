package com.santacut.domain.roast.model

/**
 * 대체 결론을 만드는 이 사람의 대표 버릇. 작가 결론이 떨어졌을 때 '석탄 수집가'·'착한 척할 거면 넌 나가라.' 같은 구간 고정 문장 대신
 * 이 버릇으로 칭호와 마지막 한 줄을 만든다.
 *
 * @property title 대표 칩의 대체 칭호(사람을 부르는 말)
 * @property habit 펀치 틀 빈칸에 넣는 버릇 이름('새벽 출몰'). 없으면 null이다.
 * @property phrase 대표 칩이 입버릇 칩이면 그 입버릇 표기. 아니면 null이다.
 * @property memo 대표 버릇으로 만든 대체 산타의 한마디([RoastFallback.memoOf])
 */
data class SignatureHabit(val title: String, val habit: String?, val phrase: String?, val memo: String)
