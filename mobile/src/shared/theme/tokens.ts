/** 웹(frontend/)의 Indigo · Gray 디자인 시스템을 모바일 StyleSheet 토큰으로 통일합니다. */
export const colors = {
  primary: '#4f46e5',
  primarySoft: '#eef2ff',
  primaryText: '#4338ca',

  background: '#f9fafb',
  surface: '#ffffff',
  border: '#e5e7eb',
  borderSubtle: '#f3f4f6',

  textPrimary: '#111827',
  textSecondary: '#4b5563',
  textMuted: '#6b7280',
  textPlaceholder: '#9ca3af',

  danger: '#dc2626',
  dangerSoft: '#fef2f2',
} as const;

export const spacing = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 24,
} as const;

export const radius = {
  sm: 8,
  md: 12,
  lg: 16,
  full: 9999,
} as const;
