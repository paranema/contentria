package com.contentria.gamma.presentation.web

import com.contentria.gamma.application.GammaService
import com.contentria.gamma.infra.client.GammaClient

class GammaController(val service: GammaService)

/** presentation 계층이 application 계층을 건너뛰고 infra 계층을 직접 참조하여 의존 방향 규칙을 위반하는 픽스처입니다. */
class ControllerUsingInfra(val client: GammaClient)
