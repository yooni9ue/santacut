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
import java.util.Collections

/**
 * 받은 사용자 메시지로 답을 고르는 테스트용 채팅 모델. 여러 스레드가 동시에 불러도 되므로 호출 순서가 정해지지 않는 흐름(보고서 묶음을 동시에 부르기)에 쓴다.
 * [answer]가 [ScriptedChatModel.FAIL]을 돌려주면 그 호출은 제공자 오류처럼 예외를 던진다.
 */
class RoutedChatModel(private val answer: (String) -> String) : ChatModel {
    /** 받은 사용자 메시지 본문(도착 순서). */
    val userTexts: MutableList<String> = Collections.synchronizedList(mutableListOf())

    override fun call(prompt: Prompt): ChatResponse {
        val text = prompt.instructions.filterIsInstance<UserMessage>().joinToString("") { message -> message.text.orEmpty() }
        userTexts += text
        val reply = answer(text)
        check(reply != ScriptedChatModel.FAIL) { "정해 둔 제공자 오류" }
        val generation = Generation(AssistantMessage(reply), ChatGenerationMetadata.builder().finishReason(FINISH_REASON).build())
        return ChatResponse(listOf(generation), ChatResponseMetadata.builder().usage(DefaultUsage(INPUT_TOKENS, OUTPUT_TOKENS)).build())
    }

    override fun getOptions(): ChatOptions = GoogleGenAiChatOptions.builder().build()

    companion object {
        private const val INPUT_TOKENS = 1000
        private const val OUTPUT_TOKENS = 100
        private const val FINISH_REASON = "STOP"
    }
}
