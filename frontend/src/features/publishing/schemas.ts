import { z } from 'zod';

// 퍼블리싱 도메인 규칙(01-rules, 처음 정하는 값)과 동일한 입력 검증 스키마를 정의합니다.

const title = z
  .string()
  .trim()
  .min(1, '블로그 제목을 입력해주세요.')
  .max(50, '블로그 제목은 50자 이하로 입력해주세요.');

const description = z.string().max(300, '블로그 설명은 300자 이하로 입력해주세요.');

export const createBlogSchema = z.object({
  slug: z
    .string()
    .trim()
    .min(3, '3자 이상 입력해주세요.')
    .max(30, '30자 이하로 입력해주세요.')
    .regex(/^[a-z0-9-]+$/, '영문 소문자, 숫자, 하이픈(-)만 사용할 수 있습니다.')
    .regex(
      /^[a-z0-9]+(-[a-z0-9]+)*$/,
      '하이픈(-)으로 시작하거나 끝날 수 없으며 연속 사용할 수 없습니다.'
    ),
  title,
  description,
});

export const blogSettingsSchema = z.object({
  title,
  description,
});

export type CreateBlogFormValues = z.infer<typeof createBlogSchema>;
export type BlogSettingsFormValues = z.infer<typeof blogSettingsSchema>;
