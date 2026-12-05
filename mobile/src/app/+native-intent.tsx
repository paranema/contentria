/**
 * 웹 URL(Universal Links / App Links) 및 커스텀 스킴(`contentria://`)으로 진입한 경로를
 * Expo Router 내부 경로로 변환합니다.
 */
export function redirectSystemPath({ path }: { path: string; initial: boolean }): string {
  try {
    const normalized = path.startsWith('http://') || path.startsWith('https://')
      ? new URL(path).pathname
      : path.replace(/^contentria:\/\//, '/');

    const segments = normalized.split('/').filter(Boolean);
    if (segments.length === 0) return '/';

    // /@blogSlug 또는 /@blogSlug/postSlug
    if (segments[0].startsWith('@')) {
      const blogSlug = decodeURIComponent(segments[0].slice(1));
      if (!blogSlug) return '/';
      if (segments.length >= 2) {
        const postSlug = decodeURIComponent(segments[1]);
        return `/blogs/${encodeURIComponent(blogSlug)}/${encodeURIComponent(postSlug)}`;
      }
      return `/blogs/${encodeURIComponent(blogSlug)}`;
    }

    // /dashboard/coffee-chats/:sessionId
    if (segments[0] === 'dashboard' && segments[1] === 'coffee-chats') {
      if (segments[2]) {
        return `/coffeechats/${encodeURIComponent(segments[2])}`;
      }
      return '/(tabs)/coffeechats';
    }

    // /dashboard/notifications
    if (segments[0] === 'dashboard' && segments[1] === 'notifications') {
      return '/(tabs)/notifications';
    }

    return path;
  } catch {
    return path;
  }
}
