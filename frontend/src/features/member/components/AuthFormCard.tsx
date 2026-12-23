import Image from 'next/image';
import Link from 'next/link';
import { PATHS } from '@/shared/constants/paths';
import { Card, CardContent } from '@/shared/ui/card';

interface AuthFormCardProps {
  title: string;
  children: React.ReactNode;
}

export default function AuthFormCard({ title, children }: AuthFormCardProps) {
  return (
    <div className="flex w-full flex-col items-center">
      <div className="mb-6 flex justify-center">
        <Link
          href={PATHS.HOME}
          aria-label="Contentria 홈으로 이동"
          className="rounded-2xl transition-opacity hover:opacity-85 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2"
        >
          <Image
            src="/contentria-icon.png"
            alt=""
            width={96}
            height={96}
            className="h-24 w-24 object-contain"
            priority
            decoding="sync"
          />
        </Link>
      </div>

      <h2 className="mb-8 text-center text-3xl font-extrabold text-gray-900">{title}</h2>

      <Card className="relative w-full border-gray-200 bg-white shadow-md">
        <CardContent className="p-6 sm:p-8">{children}</CardContent>
      </Card>
    </div>
  );
}
