package com.contentria.gamma.application

import com.contentria.gamma.domain.GammaEntity
import com.contentria.gamma.domain.GammaRepository
import com.contentria.gamma.infra.client.GammaClient

class GammaService(val repository: GammaRepository, val client: GammaClient) {
    fun first(): GammaEntity? = null
}

/** application 계층이 상위 presentation 계층을 역참조하여 의존 방향 규칙을 위반하는 픽스처입니다. */
class ServiceUsingController(val controller: com.contentria.gamma.presentation.web.GammaController)
