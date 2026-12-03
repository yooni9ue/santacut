package com.santacut.presentation.global.security

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import org.slf4j.LoggerFactory

/**
 * 한 로거가 남긴 로그를 모은다. 테스트가 끝나면 [close]로 떼어 낸다.
 */
class LogCapture(type: Class<*>) : AutoCloseable {
    private val logger = LoggerFactory.getLogger(type) as Logger
    private val appender = ListAppender<ILoggingEvent>().apply { start() }

    init {
        logger.addAppender(appender)
    }

    fun messages(level: Level): List<String> = appender.list.filter { it.level == level }.map { it.formattedMessage }

    override fun close() {
        logger.detachAppender(appender)
    }
}
