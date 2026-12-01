package com.santacut.domain.global.config

import com.santacut.domain.dossier.model.DossierCatalog
import com.santacut.domain.dossier.model.PhraseEntries
import com.santacut.domain.roast.model.RecapStatCopy
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.io.ResourceLoader
import tools.jackson.databind.ObjectMapper

/**
 * 앱이 뜰 때 리캡 기록 카드 문구(classpath:recap/stats.json)를 한 번 읽어 검사한다. 판이 다르거나 위반(모르는 슬롯, 혼잣말 속 숫자, 모자란 후보,
 * 스타일 카드에 못 쓰는 지표, 변형 사이에 겹친 혼잣말, 사전에 없는 내세우지 않는 입버릇)이 하나라도 있으면 앱을 띄우지 않는다. 채운 뒤 글자 수 상한은 배포 전에 테스트가 확인한다.
 */
@Configuration
class RecapCopyConfiguration {
    @Bean
    fun recapStatCopy(resourceLoader: ResourceLoader, objectMapper: ObjectMapper, dossierCatalog: DossierCatalog): RecapStatCopy =
        readCopy(objectMapper, resourceLoader.getResource(LOCATION).getContentAsString(Charsets.UTF_8).removePrefix(BOM), dossierCatalog.phrases)

    companion object {
        private const val LOCATION = "classpath:recap/stats.json"
        private const val BOM = "﻿"
        private const val INVALID_MESSAGE = "리캡 기록 카드 문구가 규칙에 맞지 않아 앱을 띄우지 않는다: "

        /** 문구 JSON [json]을 읽고 입버릇 사전 [phrases]와 함께 검사한다. 위반이 있으면 [IllegalStateException]이다. 테스트도 이 함수를 쓴다. */
        fun readCopy(objectMapper: ObjectMapper, json: String, phrases: PhraseEntries): RecapStatCopy {
            val copy = objectMapper.readValue(json, RecapStatCopy::class.java)
            val violations = listOfNotNull("stats.json version은 ${RecapStatCopy.VERSION}이어야 한다".takeIf { copy.version != RecapStatCopy.VERSION }) +
                copy.violations(phrases)
            if (violations.isNotEmpty()) throw IllegalStateException(INVALID_MESSAGE + violations.joinToString("; "))
            return copy
        }
    }
}
