package com.santacut.presentation.share.controller

import com.santacut.application.share.command.PublicShareCommand
import com.santacut.application.share.facade.ShareFacade
import com.santacut.presentation.share.docs.PublicShareApi
import com.santacut.presentation.share.docs.PublicShareImageApi
import com.santacut.presentation.share.docs.PublicSharePageApi
import com.santacut.presentation.share.response.PublicShareResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

/**
 * 로그인 없이 볼 수 있는 공유 결과 페이지, 카드 이미지, 프론트 공개 결과 화면이 읽는 공개 결과 JSON.
 * 페이지 응답에는 렌더러가 정한 Content-Security-Policy(인라인 스크립트 해시, 글꼴 출처)를 붙인다.
 */
@RestController
class PublicShareController(
    private val shareFacade: ShareFacade,
) {
    @GetMapping("/s/{token}", produces = [MediaType.TEXT_HTML_VALUE])
    @PublicSharePageApi
    fun page(@PathVariable token: String): ResponseEntity<String> {
        val result = shareFacade.getPublicPage(PublicShareCommand(token))
        return ResponseEntity.ok()
            .header(HttpHeaders.CACHE_CONTROL, NO_STORE)
            .header(REFERRER_POLICY, NO_REFERRER)
            .header(CONTENT_SECURITY_POLICY, result.contentSecurityPolicy)
            .body(result.html)
    }

    @GetMapping("/s/{token}/image.png", produces = [MediaType.IMAGE_PNG_VALUE])
    @PublicShareImageApi
    fun image(@PathVariable token: String): ResponseEntity<ByteArray> {
        val result = shareFacade.getPublicImage(PublicShareCommand(token))
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, NO_STORE).body(result.png)
    }

    /** 프론트 공개 결과 화면(`/s/{token}`)이 본인 결과 화면과 같은 카드로 그릴 공유 당시 결과와 카드 덱. */
    @GetMapping("/v1/public/shares/{token}", produces = [MediaType.APPLICATION_JSON_VALUE])
    @PublicShareApi
    fun share(@PathVariable token: String): ResponseEntity<PublicShareResponse> {
        val result = shareFacade.getPublicShare(PublicShareCommand(token))
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, NO_STORE).body(PublicShareResponse.from(result))
    }

    companion object {
        private const val NO_STORE = "no-store"
        private const val REFERRER_POLICY = "Referrer-Policy"
        private const val NO_REFERRER = "no-referrer"
        private const val CONTENT_SECURITY_POLICY = "Content-Security-Policy"
    }
}
