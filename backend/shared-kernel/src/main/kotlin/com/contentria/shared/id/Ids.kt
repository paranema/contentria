package com.contentria.shared.id

import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

/**
 * 모든 컨텍스트의 애그리거트 식별자를 발급합니다.
 *
 * DB INSERT 시점이 아니라 객체 생성 시점에 식별자를 할당하므로, 애그리거트가 식별자 없이 존재하는 상태를 방지하고
 * 불필요한 nullable ID 패턴을 제거합니다.
 *
 * UUIDv7은 상위 비트에 밀리초 타임스탬프를 담아 생성 순서대로 정렬되므로, UUIDv4처럼 B-tree 전반에 쓰기가 흩어지지 않고
 * 기본 키 인덱스의 우측 끝에 순차적으로 추가됩니다.
 *
 * Kotlin 표준 라이브러리 생성기는 타임스탬프와 카운터를 단일 원자적 값으로 관리하는 단조 증가(monotonic) 방식이므로,
 * 여러 스레드가 동일한 밀리초 안에 집중적으로 식별자를 발급하더라도 엄격한 증가 순서가 보장됩니다.
 *
 * 반환 타입은 PostgreSQL `uuid` 컬럼과 기본 매핑되는 [java.util.UUID]를 사용합니다. Hibernate 기본 매핑이 없는
 * 표준 라이브러리 [Uuid]가 엔티티 필드로 노출되어 별도의 AttributeConverter를 강제하지 않도록 이 파일 내부로 국한합니다.
 */
object Ids {

    @OptIn(ExperimentalUuidApi::class)
    fun newId(): UUID = Uuid.generateV7().toJavaUuid()
}
