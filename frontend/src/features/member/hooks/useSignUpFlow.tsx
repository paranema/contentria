'use client';

import { SerializedError } from '@/shared/api/actionResult';
import { createContext, ReactNode, useContext, useState } from 'react';
import { completeSignUpAction, startSignUpAction } from '../api/auth';
import { isAttemptOver, MEMBER_ERRORS } from '../errors';
import { useGoogleOAuth } from '../oauth';
import { RECAPTCHA_ACTIONS } from '../recaptcha';
import { HumanProof } from '../types';
import { useInvisibleRecaptcha } from './useInvisibleRecaptcha';
import { DEFAULT_RESEND_COOLDOWN_SECONDS, useResendCooldown } from './useResendCooldown';
import { useSignedIn } from './useSignedIn';

/**
 * 이메일 입력, 비밀번호 입력(중복 확인 및 코드 발송), 인증 코드 확인으로 이어지는 회원가입 단계입니다. (docs/contexts/member/01-rules.md, 흐름 1)
 * 서버의 가입 시도에는 비밀번호를 저장하지 않고 브라우저 상태에만 보관했다가 인증 코드와 함께 최종 제출합니다.
 */
export type SignUpStep = 'email' | 'password' | 'recaptcha_v2_challenge' | 'verify_code';

type CodeRequestOrigin = 'start' | 'resend';

function useSignUpFlowLogic() {
  const [step, setStep] = useState<SignUpStep>('email');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [code, setCode] = useState('');
  const [attemptId, setAttemptId] = useState<string | null>(null);
  const [codeRequestOrigin, setCodeRequestOrigin] = useState<CodeRequestOrigin>('start');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<SerializedError | null>(null);
  const [resentNotice, setResentNotice] = useState<string | null>(null);
  const invisibleToken = useInvisibleRecaptcha();
  const { startGoogleLogin } = useGoogleOAuth();
  const signedIn = useSignedIn();
  const { remainingSeconds: cooldownSeconds, startCooldown, clearCooldown } = useResendCooldown();

  async function sendCode(to: string, proof: HumanProof, origin: CodeRequestOrigin) {
    setCodeRequestOrigin(origin);
    setIsLoading(true);
    setError(null);
    setResentNotice(null);
    const result = await startSignUpAction({ email: to, ...proof });
    setIsLoading(false);
    if (result.success) {
      setAttemptId(result.data.attemptId);
      setCode('');
      setStep('verify_code');
      startCooldown(DEFAULT_RESEND_COOLDOWN_SECONDS);
      if (origin === 'resend') {
        setResentNotice('새 인증 코드를 보냈습니다.');
      }
    } else if (result.error.code === MEMBER_ERRORS.RECAPTCHA_CHALLENGE_REQUIRED) {
      setStep('recaptcha_v2_challenge');
    } else {
      if (result.error.code === MEMBER_ERRORS.TOO_MANY_REQUESTS && result.error.retryAfterSeconds) {
        startCooldown(result.error.retryAfterSeconds);
      }
      setError(result.error);
      if (result.error.code === 'EMAIL_ALREADY_REGISTERED') {
        setStep('email');
      } else {
        setStep(origin === 'resend' ? 'verify_code' : 'password');
      }
    }
  }

  function submitEmail(value: string) {
    if (value !== email) {
      setAttemptId(null);
    }
    setEmail(value);
    setError(null);
    setResentNotice(null);
    setStep('password');
  }

  async function submitRecaptchaV2(token: string) {
    await sendCode(email, { recaptchaV2Token: token }, codeRequestOrigin);
  }

  /** 새 인증 코드를 재발송하면 이전 코드는 무효화됩니다. (01-rules, 가입 시도) */
  async function resendCode() {
    await sendCode(
      email,
      { recaptchaV3Token: await invisibleToken(RECAPTCHA_ACTIONS.SIGN_UP) },
      'resend'
    );
  }

  async function submitPassword(value: string) {
    setPassword(value);
    setCode('');
    await sendCode(
      email,
      { recaptchaV3Token: await invisibleToken(RECAPTCHA_ACTIONS.SIGN_UP) },
      'start'
    );
  }

  async function changeCode(value: string) {
    setCode(value);
    setError(null);
    setResentNotice(null);
    if (value.length !== 6 || !attemptId) return;
    setIsLoading(true);
    const result = await completeSignUpAction({ attemptId, code: value, password });
    setIsLoading(false);
    if (result.success) {
      signedIn();
    } else if (result.error.code === MEMBER_ERRORS.VERIFICATION_MISMATCH) {
      setError(result.error);
      setCode('');
    } else if (isAttemptOver(result.error) || result.error.code === 'EMAIL_ALREADY_REGISTERED') {
      if (result.error.code === MEMBER_ERRORS.VERIFICATION_LOCKED) {
        clearCooldown();
      }
      setError(result.error);
      setPassword('');
      setCode('');
      setAttemptId(null);
      setStep('email');
    } else if (result.error.code === 'INVALID_REQUEST') {
      setError(result.error);
      setCode('');
      setStep('password');
    } else {
      setError(result.error);
      setCode('');
    }
  }

  function goToPreviousStep() {
    setError(null);
    setResentNotice(null);
    if (step === 'verify_code') {
      setCode('');
      setStep('password');
    } else if (step === 'recaptcha_v2_challenge') {
      setStep(codeRequestOrigin === 'resend' ? 'verify_code' : 'password');
    } else {
      setStep('email');
    }
  }

  return {
    step,
    email,
    password,
    code,
    isLoading,
    error,
    resentNotice,
    cooldownSeconds,
    submitEmail,
    submitRecaptchaV2,
    resendCode,
    submitPassword,
    changeCode,
    goToPreviousStep,
    startGoogleLogin,
  };
}

type SignUpFlowContextType = ReturnType<typeof useSignUpFlowLogic>;

const SignUpFlowContext = createContext<SignUpFlowContextType | undefined>(undefined);

export function SignUpFlowProvider({ children }: { children: ReactNode }) {
  const flow = useSignUpFlowLogic();
  return <SignUpFlowContext.Provider value={flow}>{children}</SignUpFlowContext.Provider>;
}

export function useSignUpFlow(): SignUpFlowContextType {
  const context = useContext(SignUpFlowContext);
  if (context === undefined) {
    throw new Error('useSignUpFlow must be used within a SignUpFlowProvider');
  }
  return context;
}
