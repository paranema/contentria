import BackButton from '@/shared/components/BackButton';
import { InputOTP, InputOTPGroup, InputOTPSlot } from '@/shared/ui/input-otp';
import { Loader2 } from 'lucide-react';
import { Button } from '@/shared/ui/button';

interface VerificationStepProps {
  email: string;
  verificationCode: string;
  isLoading: boolean;
  error: string | null;
  resentNotice?: string | null;
  cooldownSeconds?: number;
  onCodeChange: (code: string) => void;
  onResendCode: () => void;
  goToPreviousStep?: () => void;
}

export default function VerificationStep({
  email,
  verificationCode,
  isLoading,
  error,
  resentNotice = null,
  cooldownSeconds = 0,
  onCodeChange,
  onResendCode,
  goToPreviousStep,
}: VerificationStepProps) {
  const isResendDisabled = isLoading || cooldownSeconds > 0;

  return (
    <>
      {goToPreviousStep && <BackButton onClick={goToPreviousStep} disabled={isLoading} />}

      <div className="mt-6 text-center text-sm text-muted-foreground">
        <p className="font-medium text-gray-900">{email}</p>
        <p className="mt-1">위 이메일로 발송된 인증 코드를 입력해 주세요.</p>
      </div>

      <div className="mt-8 flex flex-col items-center space-y-6">
        <InputOTP
          maxLength={6}
          value={verificationCode}
          onChange={onCodeChange}
          disabled={isLoading}
          autoFocus
        >
          <InputOTPGroup className="gap-2">
            {Array.from({ length: 6 }).map((_, index) => (
              <InputOTPSlot
                key={index}
                index={index}
                className={`h-12 w-12 rounded-md border text-lg sm:h-14 sm:w-14 sm:text-xl ${
                  error ? 'border-destructive' : 'border-input'
                }`}
              />
            ))}
          </InputOTPGroup>
        </InputOTP>

        <div className="relative h-6 w-full">
          <div
            className={`absolute inset-0 flex justify-center transition-all duration-300 ${isLoading ? 'translate-y-0 opacity-100' : 'pointer-events-none translate-y-1 opacity-0'}`}
          >
            <div className="flex items-center space-x-2 text-indigo-600">
              <Loader2 className="h-4 w-4 animate-spin" />
              <span className="text-sm font-medium">인증 코드 확인 중...</span>
            </div>
          </div>

          <div
            className={`absolute inset-0 flex justify-center transition-all duration-300 ${error && !isLoading ? 'translate-y-0 opacity-100' : 'pointer-events-none translate-y-1 opacity-0'}`}
          >
            <p className="text-sm font-medium text-destructive">{error}</p>
          </div>

          <div
            className={`absolute inset-0 flex justify-center transition-all duration-300 ${resentNotice && !error && !isLoading ? 'translate-y-0 opacity-100' : 'pointer-events-none translate-y-1 opacity-0'}`}
          >
            <p className="text-sm font-medium text-emerald-600">{resentNotice}</p>
          </div>
        </div>

        <div className="text-center">
          <Button
            type="button"
            variant="ghost"
            onClick={onResendCode}
            disabled={isResendDisabled}
            className="text-sm text-indigo-600 hover:bg-indigo-50 hover:text-indigo-500 disabled:text-gray-400 disabled:opacity-100"
          >
            {cooldownSeconds > 0
              ? `코드를 받지 못하셨나요? ${cooldownSeconds}초 후 재발송 가능`
              : '코드를 받지 못하셨나요? 새 코드 받기'}
          </Button>
        </div>
      </div>
    </>
  );
}
