package com.santacut.presentation.roast.docs

import com.santacut.presentation.global.advice.ApiErrorResponse
import com.santacut.presentation.global.docs.ApiDocs
import com.santacut.presentation.roast.response.RecapResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@Operation(
    operationId = "getMyRecap",
    summary = "내 팩폭 산타 리캡 카드 덱 조회",
    description = "로그인한 참가자의 최신 결과(평가)로 만든 「팩폭 산타」 리캡 카드 덱(9:16 카드 4~18장, 착한 짓 → 나쁜 짓 → 산타 판정)을 돌려줍니다. " +
        "총점 65점 이상이면 착한 아이(skin GIFT), 아래면 내년 유망주(COAL)이고 재심은 없습니다. " +
        "모든 카드에 상단 바 값(rank, top_percent, rank_label)과 score_text가 있습니다. rank_label은 순위를 숨기지 않고 늘 있으며, 순위 반영 전에는 '곧 나올 등수'입니다. rank는 순위 계산이 끝나면 참가자 수와 상관없이 늘 있고, " +
        "재업로드 직후처럼 최신 결과가 아직 순위에 반영되지 않았을 때(ranking_pending true)만 null입니다. 그동안은 이 API를 다시 불러 순위를 기다립니다. " +
        "top_percent는 순위 계산 참가자가 100명보다 적으면 null이고, 그때 상단 바는 '전국 N등'만 씁니다. " +
        "cards는 순서가 고정인 올해의 리캡입니다(2026-12-15 착한 짓·나쁜 짓 덱). 선물 덱: (NUMBERS), (STAT 0~4), REASON(착한 짓 0~3), CUT(나쁜 짓 0~2), (PERSONA), VERDICT, CONCLUSION. " +
        "컷 아래 덱: (NUMBERS), (STAT 0~4), KEEP(착한 짓 0~1), CUT(나쁜 짓 0~3), (PERSONA), VERDICT, CONCLUSION. 두 덱 모두 착한 짓이 먼저입니다. " +
        "착한 짓·나쁜 짓 카드는 쪽마다 많아야 4장(합쳐 8장)이고, 작가 카드가 모자란 쪽은 서버가 센 칩 카드로 채우되 재료가 없으면 덜 싣습니다. 그래도 말풍선도 칩도 없는 카드, 못 한 것을 짚는 카드('고마워' 0번), 대표 입버릇을 세 장째 되풀이하는 카드는 빠지므로 한쪽이 0장일 수 있습니다. " +
        "덱은 18장(말풍선 300개 아래면 14장)을 넘지 않고, STAT은 남는 자리만큼 최대 4장을 입버릇, 시간대, 날짜, 스타일 순으로 남깁니다. 큰 값과 설명 한 줄이 없는 STAT은 싣지 않습니다. CUTLINE은 더 보내지 않으며 컷 표는 VERDICT의 bands·band_position으로 옮겼습니다. " +
        "근거 카드는 side(REASON·KEEP은 NICE, CUT은 NAUGHTY), kicker('착한 짓 1', '나쁜 짓 2', 쪽에 한 장이면 '착한 짓'), sent_at(말풍선 줄을 보낸 한국 시각 yyyy-MM-dd HH:mm, 옛 결과·통계 카드는 null)을 싣고 dim_tag는 늘 null입니다. " +
        "PERSONA(올해의 단톡 캐릭터)는 칭호, persona_line(작가 문장이 없으면 특징으로 엮은 서버 한 줄), 특징 traits, 희귀도 줄 rarity_line('참가자 1,204명 중 12%가 같은 유형', 같은 유형 비율이 없으면 null)을 싣고, 특징도 한 줄도 없으면 빠집니다. " +
        "VERDICT는 teaser('착한 짓과 나쁜 짓을 달아 봤어요')와 미니 컷 표, 컷 아래면 delivery_note를 싣고, CONCLUSION은 요약 칸 highlights(최대 6)와 착한 짓·나쁜 짓 칸 best_nice·worst_naughty(덱의 첫 착한 짓·나쁜 짓 카드의 label·quote·chip_text, 그 쪽 카드가 없으면 null)와 요약 목록 top_nice·top_naughty(쪽마다 덱 순서로 0~3개)를 싣습니다. " +
        "NUMBERS(숫자 카드)는 조서 집계가 있는 결과에만 맨 앞에 붙고, 말풍선 수·보통 사람과의 비교·최장 연속 일수를 서버가 AI 없이 만듭니다. " +
        "STAT(기록 카드)은 NUMBERS 뒤에 최대 4장 붙고(덱이 18장을 넘지 않는 만큼만, 한 장에 기록 하나) stat 값(TIME, HABIT, DAYS, STYLE)마다 올해의 기록 하나를 같은 모양(teaser, big_value, caption, comparison, secondary_line, santa_aside, chart, reveal, details, ranking)으로 담습니다. NUMBERS·STAT의 details는 보조 사실 0~3줄, HABIT의 ranking은 TOP 5 입버릇 줄입니다. " +
        "역시 서버가 조서 집계로 만들며, 모르는 stat 값이 와도 같은 모양으로 그리면 됩니다. " +
        "근거 카드(REASON, CUT, KEEP)의 quote는 서버가 본인 말에서 이름을 가리고 20자에서 자른 말풍선이고, null이면 칩을 크게 찍는 통계 카드입니다. 상대 말은 싣지 않습니다. " +
        "AI 문장(verdict_line, label, line, title, final_line, santa_memo, persona_line)은 분석 때 쓰고 서버가 검증해 저장한 것이며, 검증을 통과하지 못하면 구간별 대체 문장입니다(persona_line은 특징으로 엮은 서버 한 줄). 문장 안에는 숫자가 없고 숫자는 칩, 칩 비교 문구(chip_note), 순위 표시(rank_label), 도착 표시(delivery_label)와 점수 필드로만 나갑니다. 다만 결론 final_line의 순위 자리는 서버가 rank_label과 같은 순위로 채웁니다. " +
        "채점이 끝나면 작업은 바로 RANKING_PENDING이 되고 카드 문장은 그 뒤에 씁니다(보통 45~90초). 그동안 recap_pending과 ranking_pending이 true이고 cards는 서버 집계로 만든 앞부분(NUMBERS, STAT, 집계가 없으면 VERDICT 한 장)뿐입니다. " +
        "문장이 저장되면 같은 assessment_id로 완성 덱이 오고, 문장이 늦거나 실패하면 채점 뒤 약 100초가 지나 서버 대체 문장으로 채운 완성 덱이 옵니다. ranking_pending이 true인 동안 다시 부르면 됩니다. " +
        "장문 보고서(report)는 카드 문장과 나란히 쓰며, 보고서만 남은 동안은 report_pending과 ranking_pending이 true이고 cards는 이미 완성 덱입니다(recap_pending false). " +
        "보고서는 세 묶음으로 나눠 쓰고 끝난 절부터 보냅니다. 판결 묶음(ruling, scores와 제목·요약)이 끝나면 report_pending이 true여도 report가 오고, " +
        "아직 쓰는 절 key는 report_sections_pending에 보고서 순서로 옵니다(다 쓰면 빈 배열). " +

        "옛 작가 프롬프트로 만든 결과도 통계 카드와 구간별 대체 결론으로 바꿔 돌려줍니다. " +
        "결과가 아직 없으면 RESULT_NOT_FOUND, 이 기능 전에 받은 결과라 카드 문장이 없으면 RECAP_NOT_FOUND입니다.",
    tags = ["Results"],
    security = [SecurityRequirement(name = ApiDocs.SESSION_SECURITY)],
    responses = [
        ApiResponse(responseCode = "200", description = "스킨, 점수, 공유 문구, 카드 목록, 장문 보고서(report)", content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = RecapResponse::class))]),
        ApiResponse(responseCode = "401", description = ApiDocs.UNAUTHORIZED_DESCRIPTION, content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))]),
        ApiResponse(
            responseCode = "404",
            description = "아직 점수가 나온 심사가 없음(RESULT_NOT_FOUND), 또는 최신 결과에 카드 문장이 없음(RECAP_NOT_FOUND)",
            content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))],
        ),
        ApiResponse(responseCode = "500", description = ApiDocs.SERVER_ERROR_DESCRIPTION, content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))]),
    ],
)
annotation class GetMyRecapApi
