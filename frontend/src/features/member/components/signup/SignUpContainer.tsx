'use client';

import { memberErrorMessage } from '../../errors';
import { SignUpFlowProvider, useSignUpFlow } from '../../hooks/useSignUpFlow';
import AuthFormCard from '../AuthFormCard';
import VerificationStep from '../VerificationStep';
import RecaptchaV2Step from '../RecaptchaV2Step';
import PasswordStep from './PasswordStep';
import EmailStep from './EmailStep';

function SignUpFlow({ redirectTo }: { redirectTo: string | null }) {
  const signUpFlow = useSignUpFlow();
  const error = memberErrorMessage(signUpFlow.error);

  function getTitle() {
    return signUpFlow.step === 'verify_code' ? '이메일 인증' : '회원가입';
  }

  function renderCurrentStep() {
    switch (signUpFlow.step) {
      case 'email':
        return <EmailStep redirectTo={redirectTo} />;
      case 'password':
        return <PasswordStep />;
      case 'recaptcha_v2_challenge':
        return (
          <RecaptchaV2Step
            isLoading={signUpFlow.isLoading}
            error={error}
            goToPreviousStep={signUpFlow.goToPreviousStep}
            onVerify={signUpFlow.submitRecaptchaV2}
            onError={(errorMessage) => console.error('reCAPTCHA error:', errorMessage)}
          />
        );
      case 'verify_code':
        return (
          <VerificationStep
            email={signUpFlow.email}
            verificationCode={signUpFlow.code}
            isLoading={signUpFlow.isLoading}
            error={error}
            resentNotice={signUpFlow.resentNotice}
            cooldownSeconds={signUpFlow.cooldownSeconds}
            onCodeChange={signUpFlow.changeCode}
            onResendCode={signUpFlow.resendCode}
            goToPreviousStep={signUpFlow.goToPreviousStep}
          />
        );
      default:
        return null;
    }
  }

  return <AuthFormCard title={getTitle()}>{renderCurrentStep()}</AuthFormCard>;
}

export default function SignUpContainer({ redirectTo = null }: { redirectTo?: string | null }) {
  return (
    <SignUpFlowProvider>
      <SignUpFlow redirectTo={redirectTo} />
    </SignUpFlowProvider>
  );
}
