package com.contentria.interaction.domain

import java.util.UUID

/** 그룹별 개수 집계 네임드 쿼리의 한 행을 담는 프로젝션 인터페이스입니다. */
interface CountRow {
    val id: UUID
    val total: Long
}
