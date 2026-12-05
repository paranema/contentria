import { WEB_BASE_URL } from '@/shared/config/env';
import { colors } from '@/shared/theme/tokens';
import { ErrorView, LoadingView } from '@/shared/ui/StateViews';
import { Ionicons } from '@expo/vector-icons';
import { Stack, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { Pressable, Share, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { WebView } from 'react-native-webview';

function firstParam(value: string | string[] | undefined): string {
  if (Array.isArray(value)) return value[0] ?? '';
  return value ?? '';
}

const HIDE_WEB_CHROME_JS = `
(function() {
  function hideChrome() {
    var header = document.querySelector('header');
    if (header) header.style.display = 'none';
    var footer = document.querySelector('footer');
    if (footer) footer.style.display = 'none';
  }
  hideChrome();
  var observer = new MutationObserver(hideChrome);
  observer.observe(document.documentElement, { childList: true, subtree: true });
  setTimeout(function() { observer.disconnect(); }, 5000);
})();
true;
`;

export default function PostDetailScreen() {
  const insets = useSafeAreaInsets();
  const params = useLocalSearchParams<{
    blogSlug: string;
    postSlug: string;
    title?: string;
  }>();
  const blogSlug = firstParam(params.blogSlug);
  const postSlug = firstParam(params.postSlug);
  const titleParam = firstParam(params.title);

  const [reloadKey, setReloadKey] = useState(0);
  const [hasError, setHasError] = useState(false);

  const postUrl = `${WEB_BASE_URL}/@${encodeURIComponent(blogSlug)}/${encodeURIComponent(postSlug)}`;
  const headerTitle = titleParam || '게시글';

  const handleShare = async () => {
    try {
      await Share.share({
        title: headerTitle,
        message: `${headerTitle}\n${postUrl}`,
        url: postUrl,
      });
    } catch {
      // 사용자가 공유 시트를 닫은 경우 무시
    }
  };

  return (
    <View style={[styles.container, { paddingBottom: insets.bottom }]}>
      <Stack.Screen
        options={{
          title: headerTitle,
          headerRight: () => (
            <Pressable
              onPress={() => {
                void handleShare();
              }}
              hitSlop={8}
              style={styles.shareButton}
              accessibilityLabel="게시글 공유"
            >
              <Ionicons name="share-outline" size={21} color={colors.textPrimary} />
            </Pressable>
          ),
        }}
      />

      {hasError ? (
        <ErrorView
          message="게시글을 불러오지 못했습니다. 네트워크 상태를 확인해주세요."
          onRetry={() => {
            setHasError(false);
            setReloadKey((prev) => prev + 1);
          }}
        />
      ) : (
        <WebView
          key={reloadKey}
          source={{ uri: postUrl }}
          style={styles.webview}
          injectedJavaScript={HIDE_WEB_CHROME_JS}
          startInLoadingState
          renderLoading={() => (
            <View style={styles.loadingOverlay}>
              <LoadingView message="게시글을 불러오는 중..." />
            </View>
          )}
          allowsInlineMediaPlayback
          mediaPlaybackRequiresUserAction={false}
          onError={() => setHasError(true)}
          onHttpError={(event) => {
            if (event.nativeEvent.statusCode >= 400) {
              setHasError(true);
            }
          }}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.surface,
  },
  shareButton: {
    paddingHorizontal: 4,
    paddingVertical: 4,
  },
  webview: {
    flex: 1,
    backgroundColor: colors.surface,
  },
  loadingOverlay: {
    position: 'absolute',
    top: 0,
    right: 0,
    bottom: 0,
    left: 0,
    backgroundColor: colors.surface,
  },
});
