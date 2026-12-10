package com.santacut.domain.participant.model

import com.santacut.domain.global.model.ForeignKeyColumns
import com.santacut.domain.global.model.UtcDatabaseTime
import com.santacut.domain.global.model.UtcInstantConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 등록한 참가자.
 */
@Entity
@Table(name = "participants")
class Participant(
    id: String,
    nickname: String,
    nicknameKey: String,
    regionCode: String,
    createdAt: Instant,
) {
    @Id
    @Column(name = "id")
    var id: String = id
        protected set

    @Column(name = "nickname", nullable = false)
    var nickname: String = nickname
        protected set

    @Column(name = "nickname_key", nullable = false, unique = true)
    var nicknameKey: String = nicknameKey
        protected set

    @Column(name = "region_code", nullable = false, columnDefinition = ForeignKeyColumns.REGION)
    var regionCode: String = regionCode
        protected set

    @Convert(converter = UtcInstantConverter::class)
    @Column(name = "created_at", nullable = false, columnDefinition = UtcDatabaseTime.CREATED_AT_COLUMN_DEFINITION)
    var createdAt: Instant = createdAt
        protected set

    fun participantId(): UUID = UUID.fromString(id)

    /** 지금 지역이 [regionCode]인지. */
    /** 대소문자를 구분하지 않는 닉네임 키로 [nickname]과 같은 닉네임인지. */
    fun hasNickname(nickname: Nickname): Boolean = nicknameKey == nickname.key()

    fun isIn(regionCode: String): Boolean = this.regionCode == regionCode

    /** 참가 지역을 바꾼다. 지역이 고를 수 있는 지역인지는 호출하는 쪽이 먼저 확인한다. */
    fun changeRegion(regionCode: String) {
        this.regionCode = regionCode
    }

    companion object {
        /** 데이터베이스가 닉네임 키 유일 제약 위반을 알릴 때 오류 메시지에 담는 이름(테이블.컬럼). */
        private const val NICKNAME_UNIQUE_CONSTRAINT = "participants.nickname_key"

        /**
         * 저장 오류 메시지가 닉네임 키 유일 제약 위반을 가리키는지 판별한다.
         * SQLite 드라이버는 유일 제약 위반을 확장 오류 코드로 알려 무결성 위반 예외로 바뀌지 않을 수 있어
         * 예외 종류 대신 메시지 안의 제약 이름으로 가려낸다.
         */
        fun isNicknameConflict(databaseMessage: String?): Boolean =
            databaseMessage?.contains(NICKNAME_UNIQUE_CONSTRAINT) == true

        fun register(nickname: Nickname, regionCode: String, registeredAt: Instant): Participant =
            Participant(UUID.randomUUID().toString(), nickname.value, nickname.key(), regionCode, registeredAt)
    }
}
