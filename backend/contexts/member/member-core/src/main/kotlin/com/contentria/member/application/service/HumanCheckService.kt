package com.contentria.member.application.service

import com.contentria.member.application.provided.CheckHumanUseCase
import com.contentria.member.application.provided.HumanAction
import com.contentria.member.application.provided.HumanProof
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.required.HumanVerifier
import com.contentria.member.application.required.HumanVerifierUnavailable
import org.springframework.stereotype.Service

/**
 * 사람 확인 정책을 집행하는 서비스입니다 (`docs/contexts/member/01-rules.md`, 사람 확인).
 *
 * 체크박스 토큰이 전달되면 보이지 않는 확인이 부족해 재시도한 요청이므로 체크박스 결과만으로 통과 여부를 결정하며,
 * 공급자가 거부하면 실패 처리합니다. 체크박스 토큰이 없으면 보이지 않는 확인 점수가 동일한 작업(`action`)에 대해
 * [HumanCheckPolicy.minimumScore] 이상이어야 통과하며, 미달 시 체크박스 확인을 요구합니다.
 */
@Service
class HumanCheckService(
    private val verifier: HumanVerifier,
    private val policy: HumanCheckPolicy,
) : CheckHumanUseCase {

    override fun check(proof: HumanProof, action: HumanAction) {
        if (!policy.required) return
        try {
            val checkbox = proof.v2Token?.takeIf { it.isNotBlank() }
            if (checkbox != null) {
                if (!verifier.acceptsCheckbox(checkbox)) throw MemberUseCaseException.HumanCheckFailed()
                return
            }
            val invisible = proof.v3Token?.takeIf { it.isNotBlank() } ?: throw MemberUseCaseException.HumanCheckRequired()
            val assessment = verifier.assessInvisible(invisible) ?: throw MemberUseCaseException.HumanCheckRequired()
            // 로그인 화면 등 다른 작업에서 발급된 토큰을 회원가입 요청에 재사용하지 못하게 검증합니다.
            if (assessment.action != null && assessment.action != action.value) throw MemberUseCaseException.HumanCheckRequired()
            if (assessment.score < policy.minimumScore) throw MemberUseCaseException.HumanCheckRequired()
        } catch (e: HumanVerifierUnavailable) {
            throw MemberUseCaseException.HumanCheckUnavailable()
        }
    }
}

/** [required]는 공급자 키가 없는 로컬 개발 환경에서만 `false`로 설정합니다. */
data class HumanCheckPolicy(val required: Boolean, val minimumScore: Double)
