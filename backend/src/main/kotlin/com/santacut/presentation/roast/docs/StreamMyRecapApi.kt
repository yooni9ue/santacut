package com.santacut.presentation.roast.docs

import com.santacut.presentation.global.advice.ApiErrorResponse
import com.santacut.presentation.global.docs.ApiDocs
import com.santacut.presentation.roast.response.RecapResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.headers.Header
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@Operation(
    operationId = "streamMyRecap",
    summary = "내 리캡·장문 보고서 스트림(SSE)",
    description = "로그인한 참가자의 최신 리캡을 text/event-stream으로 밀어 줍니다(2026-12-09 추가). 연결하자마자 현재 리캡을 한 번 보내고, " +
        "카드 문장이 저장되거나 장문 보고서 묶음이 반영될 때마다 다시 보냅니다. 이벤트 이름은 recap, data는 리캡 조회(GET /v1/me/recap)와 같은 JSON이고 id는 없습니다. " +
        "recap_pending과 report_pending이 모두 false인 리캡을 보낸 뒤 서버가 연결을 닫습니다. 그 뒤에도 ranking_pending이 true면(순위 반영 대기) 리캡 조회를 폴링합니다. " +
        "브라우저 EventSource는 닫히면 스스로 다시 연결하므로, 클라이언트는 다 쓴 리캡을 받으면 직접 close()합니다. " +
        "15초마다 주석 줄(: heartbeat)을 보내고, 3분이 지나면 서버가 닫습니다. 참가자 한 명은 리캡 스트림을 하나만 열 수 있으며 새로 열면 이전 스트림이 닫힙니다. " +
        "서버 전체 리캡 스트림 수가 상한에 닿으면 503 ANALYSIS_STREAM_LIMIT과 Retry-After를 줍니다. 이때나 연결 오류가 나면 리캡 조회 폴링으로 바꿉니다.",
    tags = ["Results"],
    security = [SecurityRequirement(name = ApiDocs.SESSION_SECURITY)],
    responses = [
        ApiResponse(
            responseCode = "200",
            description = "SSE 스트림. 이벤트마다 `event: recap`, `data: <리캡 조회 JSON>` 두 줄입니다.",
            content = [Content(mediaType = ApiDocs.EVENT_STREAM, schema = Schema(implementation = RecapResponse::class))],
        ),
        ApiResponse(responseCode = "401", description = ApiDocs.UNAUTHORIZED_DESCRIPTION, content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))]),
        ApiResponse(
            responseCode = "404",
            description = "아직 점수가 나온 심사가 없음(RESULT_NOT_FOUND), 또는 최신 결과에 카드 문장이 없음(RECAP_NOT_FOUND)",
            content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))],
        ),
        ApiResponse(
            responseCode = "503",
            description = "서버 전체 리캡 스트림 수가 상한에 닿음(ANALYSIS_STREAM_LIMIT). retry_at·Retry-After 뒤에 다시 열거나 폴링으로 바꿉니다.",
            headers = [Header(name = "Retry-After", description = "다시 열어 볼 수 있을 때까지 기다릴 초", schema = Schema(type = "integer"))],
            content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))],
        ),
        ApiResponse(responseCode = "500", description = ApiDocs.SERVER_ERROR_DESCRIPTION, content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))]),
    ],
)
annotation class StreamMyRecapApi
