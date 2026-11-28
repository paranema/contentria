package com.contentria.alpha.domain

import com.contentria.app.api.AppMarker
import com.contentria.beta.api.BetaQuery
import jakarta.persistence.Entity
import jakarta.persistence.Id
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import java.util.UUID

// 아키텍처 규칙 검증용 픽스처입니다. 각 클래스는 하나의 규칙을 준수하거나 위반합니다.

@Entity
class CleanEntity(@Id val id: UUID, val count: Int, val tags: List<String>)

class DomainUsingWeb(val status: HttpStatus)

class DomainUsingOtherContextApi(val query: BetaQuery)

class DomainUsingPageable(val pageable: Pageable)

class DomainUsingAppPackage(val marker: AppMarker)
