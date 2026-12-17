# 리캡 심판 덱 계약 (2026-12-15)

오너 지시: 산타컷 리캡은 연말 결산이 아니라 "선물을 받을 만큼 착한 아이였나, 아니면 나쁜 아이였나"를 가리는 심판이다. 모든 카드는 이 판정의 증거다. 백엔드와 프론트엔드는 이 문서의 필드 이름과 순서를 함께 따른다.

## 공통 규칙

- 카드 한 장에는 핵심 숫자 하나와 한 줄 해석만 둔다. 숫자를 늘어놓지 않는다. 카드마다 저장과 공유 버튼이 있다.
- 카드의 숫자는 모두 서버가 원본 파일에서 센 값이다. 모델이 낸 숫자는 서버 값과 대조해서, 다르면 서버 값으로 바꾸거나 그 카드를 뺀다.
- 인용문은 파일에 실제로 있는 메시지만 쓴다. 실제 날짜(`sent_at`, `YYYY-MM-DD HH:mm` 한국 시각)와 화자(`speaker`: 본인은 `"본인"`, 상대는 가린 라벨 `"상대1"` 꼴)를 함께 싣는다. 없는 문장은 만들지 않는다.
- 판정 유형(`type_title`, 예: 총대 메는 애)은 규칙으로 정한다. 같은 파일과 같은 본인 화자면 유형·점수·카드 숫자가 늘 같고, 새로고침해도 바뀌지 않는다.
- 비교는 방 안에서만 한다. 전역 퍼센타일과 "상위 N%" 같은 표현은 쓰지 않는다.
- 입버릇 카드와 퀴즈 카드는 넣지 않는다.
- 응답 어디에도 파일에 없는 인용문·날짜·이름, `null`·`undefined` 글자가 없어야 한다.

## 덱 순서와 카드 (`GET /v1/me/recap` `cards`, `deck_version: 3`)

착한 짓·나쁜 짓 근거 카드는 각각 두 장을 기본으로 두며, 다른 카드까지 합하면 보통 13장이다. 한쪽 근거가 모자라면 있는 장면만 싣고 숫자·인용문을 지어내지 않는다.

| 순서 | kind | 축 | 핵심 숫자 | 필드 |
| --- | --- | --- | --- | --- |
| 1~2 | `NICE_TOP`(착한 짓 1·2위) | 판정 | 그 근거의 횟수 | `label`, `quote`, `sent_at`, `speaker`, `chip_text`(서버 값), `line` |
| 3~4 | `NAUGHTY_TOP`(나쁜 짓 1·2위) | 판정 | 그 근거의 횟수 | NICE_TOP과 같다 |
| 5 | `JUDGMENT` | 판정 | 총점 | `gift_eligible`, `verdict_word`(착한 아이/나쁜 아이), `score`, `score_text`, `cut`(65), `cut_distance`, `type_title`, `type_line`(웃기게 포장한 한 줄), `rank_label`(방·참가자 모집단 포함) |
| 다음 | `SCORE_BREAKDOWN` | 증거 | 총점 | `items[{name, score, weight, contribution}]`, `excluded[{name, reason}]`, `total`, `cut`, `cut_distance`, `formula`. 표시한 숫자로 다시 계산하면 총점과 소수 둘째 자리까지 같아야 한다 |
| 다음 | `ROOM_TITLES` | 증거 | 방 안 순위 하나 | `titles[{title, rank, of, value_text}]`(수다왕·선톡왕·답장 속도왕·올빼미 등 방 안 비교), `headline`(가장 높은 칭호) |
| 다음 | `SCENE_OF_YEAR` | 증거 | 그날 메시지 수 | `date`, `message_count`, `lines[{speaker, text, sent_at}]`(실제 대화 3~6줄), `line` |
| 다음 | `ACTIVITY` | 증거 | 숫자 하나(가장 바쁜 달 또는 시간대) | `big_value`, `big_label`, `months[{month, count}]`, `hours[{hour, count}]` |
| 다음 | `RELATION` | 증거 | 가장 많이 주고받은 상대와의 횟수 | `partner`(가린 라벨), `exchange_count`, `median_reply_minutes`, `line` |
| 다음 | `GIFT_SENTENCE` | 판정(선고) | 도착 시각 | `gift_eligible`, `gift_name`(선물이면 받을 선물, 아니면 "석탄"), `delivery_label`(분 단위, 예: 12월 25일 새벽 2:24), `sentence_line` |
| 다음 | `SHARE_SUMMARY` | 공유 | 총점 | `verdict_word`, `type_title`, `headline_title`, `score_text`, `nice_label`, `naughty_label`, `delivery_label`. 9:16 PNG |
| 마지막 | `GROUP_TABLE` | 공유 | 방 인원 | `rows[{speaker, verdict_word, score_text, type_title, is_self}]`, `basis`. 업로더 줄은 실제 점수이고, 다른 사람 줄은 서버가 센 통계로 만든 규칙 기반 간이 판정이다. `basis`에 그렇게 밝힌다 |

## 화면

- 순서는 위 표대로다. 착한 짓 두 장, 나쁜 짓 두 장이 맨 앞이고 판정 카드가 그다음이다(2026-12-17 오너 요구). 선고(선물) 카드는 증거 뒤, 공유 카드 앞이다.
- 착한 짓·나쁜 짓은 쪽마다 반드시 두 장이다(2026-12-18 오너 요구). 근거 카드가 모자란 쪽은 평가의 항목 점수 카드로 채운다. 착한 짓은 점수가 높은 항목(`공감 모범상`, `공감 점수 90점`), 나쁜 짓은 낮은 항목(`협력 보충상`, `협력 점수 44점`)이고 두 쪽이 같은 항목을 쓰지 않는다.
- 나쁜 짓 카드는 검은 배경, 착한 짓 카드는 크림 배경이다. 두 쪽이 한눈에 대비되게 한다.
- 카드를 넘길 때 애니메이션이 없다. 스와이프·탭·화살표로 넘기면 다음 카드가 바로 최종 상태로 보이고, 카드 등장 연출도 없다(2026-12-17 오너 요구).
- 화면은 말투 선택 없이 한 문구를 보여 준다. 기존 API 호환을 위해 서버의 `*_mild` / `*_spicy` 필드는 유지하고 화면은 `spicy` 문구를 쓴다. 착한 짓·나쁜 짓은 각 카드의 실제 행동과 근거가 읽히게 한다.
- 공유 카드에는 토글 두 개가 있다: 이름 가리기(상대 라벨도 숨김), 인용문 숨기기.
- 나쁜 아이도 공유하고 싶게 웃기게 포장한다.
- 덱 위에 따로 두던 선물 판정 카드는 판정 카드(1번)와 겹치므로 덱 안으로 합친다.

## 백엔드 구현 메모 (2026-12-15)

표의 필드 이름과 순서는 그대로 따른다. 아래는 구현하면서 정하거나 더한 것이다.

- 응답 맨 위에 `deck_version`이 있다. 원본 파일을 정규화할 때 센 방 재료(조서 `judgment`)가 있으면 3(이 문서의 덱)이고, 재료가 없는 결과(이 기능 전 조서, 이벤트 JSON 제출)는 2(이전 덱 카드 그대로)다. 같은 파일을 다시 올리면 3이 된다.
- 모든 카드에 공통 필드(`index`, `kind`, `width`, `height`, `score_text`, `rank`, `rank_label`)가 있다. 심판 덱 카드에는 `top_percent`가 없고, `rank_label`은 상위 비율 없이 `참가자 N명 중 R등`이다. 판정 카드의 `rank_label`은 그 뒤에 방 안 순위를 붙인다(`참가자 48,213명 중 3등 · 방 3명 중 말풍선 2등`).
- 두 톤 문구는 `type_line`·`line`·`sentence_line`(기본, 매운맛과 같음)과 `*_mild`·`*_spicy`를 함께 보낸다.
- 없는 값은 필드를 빼고 보낸다(`null`을 싣지 않는다). 예: `NICE_TOP`의 `quote`·`sent_at`·`speaker`(보낸 시각을 모르면 셋 다 없음), `chip_text`, `RELATION`의 `median_reply_minutes`, `GIFT_SENTENCE`·`SHARE_SUMMARY`의 `delivery_label`.
- 더한 필드: `JUDGMENT.cut_distance_text`(+5.63), `SCORE_BREAKDOWN.weight_sum`(나누는 수. 뺀 항목이 있으면 100보다 작다). `items[].weight`는 공식 가중치(%) 그대로다. `Σ(score × weight) ÷ weight_sum`을 반올림하면 `total`이 되고, `contribution`의 합도 `total`과 같다. 2026-12-15부터 새 평가의 총점은 표시하는 항목 점수로 내므로 이 식이 늘 맞고 카드가 빠지지 않는다. 카드를 빼는 경우는 정밀 값으로 총점을 낸 옛 평가가 맞지 않을 때뿐이다. 근거 부족 항목을 빼지 않던 옛 공식 평가는 모든 항목으로 맞춰 본다(`excluded`는 빈 배열).
- `SCENE_OF_YEAR.lines`는 3~5줄이다. `ROOM_TITLES.titles[].title`은 수다왕·선톡왕·답장 속도왕·올빼미·물음표 대장 가운데 견줄 수 있는 것만 싣는다. `GROUP_TABLE.rows[].score_text`는 본인이면 실제 총점(`70.63`), 다른 사람이면 `간이 70점`이다.
- 작가 문장을 기다리는 동안(`recap_pending`)은 `NICE_TOP`·`NAUGHTY_TOP` 없이 나머지 카드가 온다. 완성된 덱은 검증한 근거에서 쪽마다 앞 두 장을 싣고, 화면은 같은 종류 안의 순서대로 1위·2위를 표시한다.
