// 레이어드 아키텍처 규칙 검증을 위한 gamma 컨텍스트 픽스처입니다.
package com.contentria.gamma.domain

import org.springframework.data.repository.Repository
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

class GammaEntity(val id: UUID)

interface GammaRepository : Repository<GammaEntity, UUID>

/** domain 계층에서 웹 애노테이션을 사용하여 허용 패키지 규칙을 위반하는 픽스처입니다. */
@RestController
class DomainUsingWebInLayered

/** domain 계층이 상위 application 계층을 역참조하여 의존 방향 규칙을 위반하는 픽스처입니다. */
class DomainUsingApplication(val service: com.contentria.gamma.application.GammaService)
