'use client';

import { memberErrorMessage } from '../../errors';
import { LoginFlowProvider, useLoginFlow } from '../../hooks/useLoginFlow';
import AuthFormCard from '../AuthFormCard';
import VerificationStep from '../VerificationStep';
import RecaptchaV2Step from '../RecaptchaV2Step';
import PasswordStep from './PasswordStep';
import EmailStep from './EmailStep';

const LoginFlow = ({
  notice,
  redirectTo,
}: {
  notice: string | null;
  redirectTo: string | null;
}) => {
  const loginFlow = useLoginFlow();
  const error = memberErrorMessage(loginFlow.error);

  const getTitle = () => (loginFlow.step === 'verify_code' ? '이메일 인증' : '로그인');

  const renderCurrentStep = () => {
    switch (loginFlow.step) {
      case 'email':
        return <EmailStep notice={notice} redirectTo={redirectTo} />;
      case 'password':
        return <PasswordStep />;
      case 'recaptcha_v2_challenge':
        return (
          <RecaptchaV2Step
            isLoading={loginFlow.isLoading}
            error={error}
            goToPreviousStep={loginFlow.goToPreviousStep}
            onVerify={loginFlow.submitRecaptchaV2}
            onError={(errorMessage) => console.error('reCAPTCHA error:', errorMessage)}
          />
        );
      case 'verify_code':
        return (
          <VerificationStep
            email={loginFlow.email}
            verificationCode={loginFlow.code}
            isLoading={loginFlow.isLoading}
            error={error}
            resentNotice={loginFlow.resentNotice}
            cooldownSeconds={loginFlow.cooldownSeconds}
            onCodeChange={loginFlow.changeCode}
            onResendCode={loginFlow.resendCode}
            goToPreviousStep={loginFlow.goToPreviousStep}
          />
        );
      default:
        return null;
    }
  };

  return <AuthFormCard title={getTitle()}>{renderCurrentStep()}</AuthFormCard>;
};

/** Google 로그인 실패나 세션 만료 등 로그인 시도 전에 먼저 표시할 안내 문구(`notice`)를 받아 로그인 흐름을 렌더링합니다. */
export default function LoginContainer({
  notice = null,
  redirectTo = null,
}: {
  notice?: string | null;
  redirectTo?: string | null;
}) {
  return (
    <LoginFlowProvider>
      <LoginFlow notice={notice} redirectTo={redirectTo} />
    </LoginFlowProvider>
  );
}
