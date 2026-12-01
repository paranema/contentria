export function formatAdminDate(iso: string | null | undefined): string {
  if (!iso) return '-';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '-';
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}.${month}.${day}`;
}

export function formatAccountStatusLabel(status: string): string {
  switch (status) {
    case 'ACTIVE':
      return '활성';
    case 'SUSPENDED':
      return '정지';
    case 'DELETED':
      return '탈퇴';
    default:
      return status;
  }
}

export function accountStatusBadgeClass(status: string): string {
  switch (status) {
    case 'ACTIVE':
      return 'bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-600/20';
    case 'SUSPENDED':
      return 'bg-amber-50 text-amber-700 ring-1 ring-inset ring-amber-600/20';
    case 'DELETED':
      return 'bg-gray-100 text-gray-500 ring-1 ring-inset ring-gray-300/60';
    default:
      return 'bg-gray-100 text-gray-600';
  }
}

export function formatProviderLabel(provider: string): string {
  switch (provider) {
    case 'GOOGLE':
      return 'Google';
    case 'EMAIL':
      return '이메일';
    default:
      return provider;
  }
}
