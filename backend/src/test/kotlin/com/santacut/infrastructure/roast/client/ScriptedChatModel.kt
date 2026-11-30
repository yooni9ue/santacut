package com.santacut.infrastructure.roast.client

import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.UserMessage
import org.springframework.ai.chat.metadata.ChatGenerationMetadata
import org.springframework.ai.chat.metadata.ChatResponseMetadata
import org.springframework.ai.chat.metadata.DefaultUsage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.ChatOptions
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions

/**
 * 호출마다 정해 둔 답을 차례로 돌려주는 테스트용 채팅 모델. 답이 모자라면 마지막 답을 되풀이한다. 받은 사용자 메시지를 차례로 모아
 * 작가 호출 흐름(첫 호출, 편집 호출, 좁은 고쳐 쓰기 호출)이 무엇을 보냈는지 확인하게 한다. 답이 [FAIL]이면 그 호출은 제공자 오류처럼 예외를 던진다.
 */
class ScriptedChatModel(private val replies: List<String>) : ChatModel {
    /** 받은 사용자 메시지 본문(호출 순서). */
    val userTexts: MutableList<String> = mutableListOf()

    override fun call(prompt: Prompt): ChatResponse {
        userTexts += prompt.instructions.filterIsInstance<UserMessage>().joinToString("") { message -> message.text.orEmpty() }
        val reply = replies.getOrElse(userTexts.size - 1) { replies.last() }
        check(reply != FAIL) { "정해 둔 제공자 오류" }
        val generation = Generation(AssistantMessage(reply), ChatGenerationMetadata.builder().finishReason(FINISH_REASON).build())
        return ChatResponse(listOf(generation), ChatResponseMetadata.builder().usage(DefaultUsage(INPUT_TOKENS, OUTPUT_TOKENS)).build())
    }

    override fun getOptions(): ChatOptions = GoogleGenAiChatOptions.builder().build()

    companion object {
        /** 이 답을 받은 호출은 예외를 던진다(제공자 오류 흉내). */
        const val FAIL = "<scripted-failure>"
        private const val INPUT_TOKENS = 1000
        private const val OUTPUT_TOKENS = 100
        private const val FINISH_REASON = "STOP"
    }
}
