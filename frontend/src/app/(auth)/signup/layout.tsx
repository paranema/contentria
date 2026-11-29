import { Metadata } from 'next';

export const metadata: Metadata = {
  title: '회원가입',
  description: '새 Contentria 계정을 만듭니다.',
};

export default function SignUpLayout({ children }: { children: React.ReactNode }) {
  return <>{children}</>;
}
