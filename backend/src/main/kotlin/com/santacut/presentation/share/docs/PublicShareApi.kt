package com.santacut.presentation.share.docs

import com.santacut.presentation.global.advice.ApiErrorResponse
import com.santacut.presentation.global.docs.ApiDocs
import com.santacut.presentation.share.response.PublicShareResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@Operation(
    operationId = "getPublicShare",
    summary = "공개 공유 결과 조회",
    description = "링크를 받은 사람이 보는 공개 결과 화면(프론트 /s/{token})이 본인 결과 화면과 같은 카드로 그리도록, 공유 링크를 만든 순간 고정한 결과와 카드 덱을 JSON으로 돌려줍니다. " +
        "로그인 없이 부를 수 있고 응답에는 Cache-Control: no-store가 붙습니다. 상대 말은 싣지 않고, 한마디(quote)는 공유할 때 include_quote=true였을 때만, " +
        "선물 도착 예정 시각은 eta, 날짜는 eta_date로 싣고 카드의 delivery_label은 날짜만 유지합니다. 공유 당시 전체 참가자 수는 participant_count입니다. 카드는 GET /v1/me/recap의 cards와 같은 snake_case 필드 이름을 씁니다. " +
        "카드 덱이 없거나(예전 링크, 팩폭 문장이 없던 결과) 읽을 수 없는 링크는 cards와 skin이 null이고 화면은 요약으로 그립니다.",
    tags = ["Public sharing"],
    parameters = [Parameter(name = "token", `in` = ParameterIn.PATH, required = true, description = ApiDocs.SHARE_TOKEN_DESCRIPTION)],
    responses = [
        ApiResponse(responseCode = "200", description = "공유 당시 결과와 카드 덱", content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = PublicShareResponse::class))]),
        ApiResponse(
            responseCode = "404",
            description = "공유 토큰이 잘못됐거나, 취소됐거나, 없음(SHARE_NOT_FOUND)",
            content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))],
        ),
        ApiResponse(responseCode = "500", description = ApiDocs.SERVER_ERROR_DESCRIPTION, content = [Content(mediaType = ApiDocs.JSON, schema = Schema(implementation = ApiErrorResponse::class))]),
    ],
)
annotation class PublicShareApi
