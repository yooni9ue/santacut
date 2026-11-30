package com.santacut.domain.roast.model

/**
 * 덱 하나에 정해 주는 요즘 밈 틀 힌트(작가 프롬프트 16판). 10차 실측에서 덱마다 같은 틀(← 이 부분 진짜 감동)에 몰려, 틀과 그 틀을 쓸 자리를 시드로 하나씩 나눠 준다.
 * 힌트라 꼭 쓰지 않아도 되고, 쓰면 정해 준 자리([slot])에 쓴다.
 *
 * @property frame slang.json에 든 틀 표기(와졌어, 어차피 오늘 울려고 했음 등)
 * @property slot 틀을 쓸 필드(final_line, evidence, santa_memo)
 */
data class FrameHint(val frame: String, val slot: String)
