import { mobileStartSignUp } from '@/features/member/api/memberApi';
import { useAuth } from '@/features/member/providers/AuthProvider';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { Image } from 'expo-image';
import { useRouter } from 'expo-router';
import { useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';

const CONTENTRIA_LOGO = require('../../../assets/images/icon.png');

export default function SignUpScreen() {
  const router = useRouter();
  const { completeSignUp } = useAuth();

  const [email, setEmail] = useState('');
  const [attemptId, setAttemptId] = useState<string | null>(null);
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const handleSendCode = async () => {
    if (!email.trim() || submitting) return;
    setErrorMessage(null);
    setSubmitting(true);
    try {
      const res = await mobileStartSignUp(email.trim());
      setAttemptId(res.attemptId);
    } catch (e) {
      setErrorMessage(e instanceof Error ? e.message : '인증 코드 발송에 실패했습니다.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleComplete = async () => {
    if (!attemptId || code.trim().length !== 6 || password.length < 8 || submitting) return;
    setErrorMessage(null);
    setSubmitting(true);
    try {
      await completeSignUp(attemptId, code.trim(), password);
      if (router.canGoBack()) {
        router.back();
      } else {
        router.replace('/');
      }
    } catch (e) {
      setErrorMessage(e instanceof Error ? e.message : '회원가입에 실패했습니다.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={styles.flex}
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
    >
      <ScrollView
        contentContainerStyle={styles.container}
        keyboardShouldPersistTaps="handled"
      >
        <View style={styles.brandHeader}>
          <Image source={CONTENTRIA_LOGO} style={styles.logo} contentFit="contain" />
          <Text style={styles.pageTitle}>회원가입</Text>
        </View>

        <View style={styles.card}>
          <Text style={styles.subheading}>
            {attemptId
              ? `${email.trim()} 주소로 6자리 인증 코드를 보냈습니다.`
              : '사용하실 이메일을 입력하면 6자리 인증 코드를 보내드립니다.'}
          </Text>

          <View style={styles.field}>
            <Text style={styles.label}>이메일</Text>
            <TextInput
              value={email}
              onChangeText={setEmail}
              editable={!attemptId}
              placeholder="name@example.com"
              placeholderTextColor={colors.textPlaceholder}
              keyboardType="email-address"
              autoCapitalize="none"
              autoComplete="email"
              autoCorrect={false}
              style={[styles.input, attemptId ? styles.inputDisabled : undefined]}
            />
          </View>

          {attemptId ? (
            <>
              <View style={styles.field}>
                <Text style={styles.label}>인증 코드 (6자리)</Text>
                <TextInput
                  value={code}
                  onChangeText={setCode}
                  placeholder="000000"
                  placeholderTextColor={colors.textPlaceholder}
                  keyboardType="number-pad"
                  maxLength={6}
                  style={styles.input}
                />
              </View>

              <View style={styles.field}>
                <Text style={styles.label}>비밀번호 (8자 이상)</Text>
                <TextInput
                  value={password}
                  onChangeText={setPassword}
                  placeholder="8자 이상 입력"
                  placeholderTextColor={colors.textPlaceholder}
                  secureTextEntry
                  autoCapitalize="none"
                  style={styles.input}
                />
              </View>

              {errorMessage ? <Text style={styles.errorText}>{errorMessage}</Text> : null}

              <Pressable
                onPress={() => {
                  void handleComplete();
                }}
                disabled={code.trim().length !== 6 || password.length < 8 || submitting}
                style={[
                  styles.submitButton,
                  (code.trim().length !== 6 || password.length < 8 || submitting) &&
                    styles.submitButtonDisabled,
                ]}
              >
                {submitting ? (
                  <ActivityIndicator size="small" color={colors.surface} />
                ) : (
                  <Text style={styles.submitButtonText}>가입 완료</Text>
                )}
              </Pressable>

              <Pressable
                onPress={() => {
                  setAttemptId(null);
                  setCode('');
                  setErrorMessage(null);
                }}
                style={styles.secondaryLink}
              >
                <Text style={styles.secondaryLinkText}>다른 이메일로 다시 시도</Text>
              </Pressable>
            </>
          ) : (
            <>
              {errorMessage ? <Text style={styles.errorText}>{errorMessage}</Text> : null}

              <Pressable
                onPress={() => {
                  void handleSendCode();
                }}
                disabled={!email.trim() || submitting}
                style={[
                  styles.submitButton,
                  (!email.trim() || submitting) && styles.submitButtonDisabled,
                ]}
              >
                {submitting ? (
                  <ActivityIndicator size="small" color={colors.surface} />
                ) : (
                  <Text style={styles.submitButtonText}>인증 코드 받기</Text>
                )}
              </Pressable>
            </>
          )}

          <View style={styles.footerRow}>
            <Text style={styles.footerText}>이미 계정이 있으신가요?</Text>
            <Pressable onPress={() => router.replace('/auth/login')} hitSlop={8}>
              <Text style={styles.linkText}>로그인</Text>
            </Pressable>
          </View>
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  flex: {
    flex: 1,
    backgroundColor: colors.background,
  },
  container: {
    flexGrow: 1,
    padding: spacing.lg,
    justifyContent: 'center',
  },
  brandHeader: {
    alignItems: 'center',
    marginBottom: spacing.xl,
    gap: spacing.md,
  },
  logo: {
    width: 72,
    height: 72,
  },
  pageTitle: {
    fontSize: 26,
    fontWeight: '800',
    color: colors.textPrimary,
  },
  card: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.xl,
    gap: spacing.lg,
  },
  subheading: {
    fontSize: 13,
    lineHeight: 19,
    color: colors.textMuted,
  },
  field: {
    gap: 6,
  },
  label: {
    fontSize: 13,
    fontWeight: '600',
    color: colors.textSecondary,
  },
  input: {
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: radius.md,
    backgroundColor: colors.background,
    paddingHorizontal: spacing.md,
    paddingVertical: 12,
    fontSize: 15,
    color: colors.textPrimary,
  },
  inputDisabled: {
    opacity: 0.65,
  },
  errorText: {
    fontSize: 13,
    color: colors.danger,
  },
  submitButton: {
    backgroundColor: colors.primary,
    borderRadius: radius.md,
    paddingVertical: 14,
    alignItems: 'center',
  },
  submitButtonDisabled: {
    opacity: 0.45,
  },
  submitButtonText: {
    fontSize: 15,
    fontWeight: '700',
    color: colors.surface,
  },
  secondaryLink: {
    alignItems: 'center',
  },
  secondaryLinkText: {
    fontSize: 13,
    color: colors.textMuted,
  },
  footerRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    gap: 6,
  },
  footerText: {
    fontSize: 13,
    color: colors.textMuted,
  },
  linkText: {
    fontSize: 13,
    fontWeight: '700',
    color: colors.primary,
  },
});
