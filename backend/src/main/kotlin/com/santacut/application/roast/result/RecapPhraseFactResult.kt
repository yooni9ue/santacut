package com.santacut.application.roast.result

import java.time.LocalDateTime

/**
 * 본인 입버릇 하나의 기록(이슈 #226). 사용자가 원본 파일과 대조할 수 있게 본인이 실제로 친 꼴, 분석 기간 전체로 센 횟수, 처음 쓴 때를 담는다.
 *
 * @property phrase 본인이 실제로 친 꼴(`ㄱㄱ`, `ㅇㅋ`)
 * @property count 분석 기간 본인 말풍선 전부에서 [phrase]가 나온 자리 수. 한 말풍선에 두 번 나오면 2번이고, 'ㅇㅋㅇㅋ'는 'ㅇㅋ' 2번으로도 센다.
 * @property firstAt 분석 기간에 [phrase]를 처음 쓴 때(한국 시각). 이 값을 세기 전 결과는 null이다.
 * @property firstText 그때 보낸 본인 말풍선 표시(이슈 #232, 근거 카드와 같은 이름 가림·20자 자르기). 찾지 못했거나 이 값을 저장하기 전 결과면 null이다.
 */
data class RecapPhraseFactResult(val phrase: String, val count: Int, val firstAt: LocalDateTime?, val firstText: String? = null)
