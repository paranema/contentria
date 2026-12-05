import { colors, radius, spacing } from '@/shared/theme/tokens';
import { Ionicons } from '@expo/vector-icons';
import { useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { BlogCoffeeChatSetting } from '../types';

interface CoffeeChatRequestModalProps {
  visible: boolean;
  blogTitle: string;
  setting: BlogCoffeeChatSetting;
  isSubmitting: boolean;
  onClose: () => void;
  onSubmit: (applicationMessage: string) => Promise<void>;
}

export function CoffeeChatRequestModal({
  visible,
  blogTitle,
  setting,
  isSubmitting,
  onClose,
  onSubmit,
}: CoffeeChatRequestModalProps) {
  const insets = useSafeAreaInsets();
  const [message, setMessage] = useState('');
  const [errorText, setErrorText] = useState<string | null>(null);

  const trimmed = message.trim();
  const canSubmit = trimmed.length >= 10 && trimmed.length <= 1000 && !isSubmitting;

  const handleSubmit = async () => {
    if (!canSubmit) return;
    setErrorText(null);
    try {
      await onSubmit(trimmed);
      setMessage('');
    } catch (e) {
      setErrorText(e instanceof Error ? e.message : '커피챗 신청에 실패했습니다.');
    }
  };

  return (
    <Modal visible={visible} animationType="slide" presentationStyle="pageSheet" onRequestClose={onClose}>
      <KeyboardAvoidingView
        style={[styles.container, { paddingTop: Platform.OS === 'android' ? insets.top : 0 }]}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View style={styles.header}>
          <Text style={styles.headerTitle}>커피챗 신청</Text>
          <Pressable onPress={onClose} hitSlop={8} accessibilityLabel="닫기">
            <Ionicons name="close" size={24} color={colors.textPrimary} />
          </Pressable>
        </View>

        <ScrollView contentContainerStyle={styles.body} keyboardShouldPersistTaps="handled">
          <View style={styles.infoCard}>
            <Text style={styles.blogName}>{blogTitle}</Text>
            <Text style={styles.audienceTag}>
              {setting.audience === 'SUBSCRIBERS_ONLY'
                ? '구독자만 신청할 수 있습니다'
                : '누구나 신청할 수 있습니다'}
            </Text>
            {setting.intro ? <Text style={styles.intro}>{setting.intro}</Text> : null}
          </View>

          <View style={styles.field}>
            <Text style={styles.label}>신청 메시지 (10자 이상)</Text>
            <TextInput
              value={message}
              onChangeText={setMessage}
              placeholder="나누고 싶은 이야기나 궁금한 점을 간단히 적어주세요."
              placeholderTextColor={colors.textPlaceholder}
              multiline
              maxLength={1000}
              textAlignVertical="top"
              style={styles.textarea}
            />
            <Text style={styles.counter}>{trimmed.length} / 1000</Text>
          </View>

          {errorText ? <Text style={styles.errorText}>{errorText}</Text> : null}
        </ScrollView>

        <View
          style={[
            styles.footer,
            { paddingBottom: Math.max(insets.bottom, spacing.md) },
          ]}
        >
          <Pressable
            onPress={() => {
              void handleSubmit();
            }}
            disabled={!canSubmit}
            style={[styles.submitButton, !canSubmit && styles.submitButtonDisabled]}
          >
            {isSubmitting ? (
              <ActivityIndicator size="small" color={colors.surface} />
            ) : (
              <Text style={styles.submitButtonText}>커피챗 신청 보내기</Text>
            )}
          </Pressable>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    backgroundColor: colors.surface,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  headerTitle: {
    fontSize: 17,
    fontWeight: '700',
    color: colors.textPrimary,
  },
  body: {
    padding: spacing.lg,
    gap: spacing.lg,
  },
  infoCard: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
    gap: 6,
  },
  blogName: {
    fontSize: 16,
    fontWeight: '700',
    color: colors.textPrimary,
  },
  audienceTag: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.primary,
  },
  intro: {
    fontSize: 13,
    lineHeight: 19,
    color: colors.textSecondary,
    marginTop: 4,
  },
  field: {
    gap: 6,
  },
  label: {
    fontSize: 13,
    fontWeight: '600',
    color: colors.textSecondary,
  },
  textarea: {
    minHeight: 140,
    backgroundColor: colors.surface,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.md,
    fontSize: 14,
    lineHeight: 20,
    color: colors.textPrimary,
  },
  counter: {
    fontSize: 12,
    color: colors.textPlaceholder,
    textAlign: 'right',
  },
  errorText: {
    fontSize: 13,
    color: colors.danger,
  },
  footer: {
    backgroundColor: colors.surface,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.md,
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
});
