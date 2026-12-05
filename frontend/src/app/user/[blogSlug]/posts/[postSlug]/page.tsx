import { isValidElement } from 'react';
import { Metadata } from 'next';
import Image from 'next/image';
import Link from 'next/link';
import Markdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import remarkDirective from 'remark-directive';
import rehypeRaw from 'rehype-raw';
import rehypeSanitize, { defaultSchema } from 'rehype-sanitize';
import rehypeSlug from 'rehype-slug';
import rehypeAutolinkHeadings from 'rehype-autolink-headings';
import rehypeShiftHeading from 'rehype-shift-heading';
import SyntaxHighlighter from 'react-syntax-highlighter/dist/esm/default-highlight';
import { github } from 'react-syntax-highlighter/dist/esm/styles/hljs';
import { Clock, SquarePen } from 'lucide-react';
import TableOfContents from '@/features/publishing/components/blog/TableOfContents';
import CopyCodeButton from '@/features/publishing/components/blog/CopyCodeButton';
import PostAuthorCard from '@/features/publishing/components/blog/PostAuthorCard';
import PublishedToastBanner from '@/features/publishing/components/blog/PublishedToastBanner';
import SharePostButton from '@/features/publishing/components/blog/SharePostButton';
import { getPublishedPost } from '@/features/publishing/api/posts';
import { notFound, permanentRedirect } from 'next/navigation';
import VisitTracker from '@/features/analytics/components/VisitTracker';
import { Button } from '@/shared/ui/button';
import { getHighResGoogleProfileImage } from '@/shared/lib/imageUtil';
import { remarkAdmonitions } from '@/features/publishing/markdown/remarkAdmonitions';
import { estimateReadingMinutes, headingsOf } from '@/features/publishing/markdown/headings';
import { formatPostSummary } from '@/features/publishing/markdown/summary';
import Admonition, { isAdmonitionType } from '@/features/publishing/components/blog/Admonition';
import { getPublicProfiles } from '@/features/member/api/profile';
import { getCounts, getMyLikes, isSubscribed } from '@/features/interaction/api/interactions';
import CommentSection from '@/features/interaction/components/CommentSection';
import LikeButton from '@/features/interaction/components/LikeButton';
import SubscribeButton from '@/features/interaction/components/SubscribeButton';
import { getBlogCoffeeChatSetting } from '@/features/coffeechat/api/coffeeChat';
import CoffeeChatApplyButton from '@/features/coffeechat/components/CoffeeChatApplyButton';
import { subscribeBlogForCoffeeChat } from '@/app/_composition/coffeechat';
import { getPostMediaPreviews, getPostVideo } from '@/features/media/api/videos';
import { PostMediaPreview } from '@/features/media/types';
import VideoPlayer from '@/features/media/components/VideoPlayer';
import { getBlogLayoutData } from '../../../../_composition/blog';
import { loadComments } from '../../../../_composition/comments';
import { viewerOf } from '../../../../_composition/viewer';

export const dynamic = 'force-dynamic';

const sanitizeSchema = {
  ...defaultSchema,
  attributes: {
    ...defaultSchema.attributes,
    div: [
      ...(defaultSchema.attributes?.div || []),
      ['className', /^admonition(-(?:note|tip|info|caution|warning|danger))?$/],
    ],
  },
};

const CODE_LANGUAGE_LABELS: Record<string, string> = {
  js: 'JavaScript',
  javascript: 'JavaScript',
  jsx: 'JSX',
  ts: 'TypeScript',
  typescript: 'TypeScript',
  tsx: 'TSX',
  html: 'HTML',
  css: 'CSS',
  json: 'JSON',
  java: 'Java',
  kotlin: 'Kotlin',
  kt: 'Kotlin',
  python: 'Python',
  py: 'Python',
  sql: 'SQL',
  bash: 'Bash',
  sh: 'Shell',
  shell: 'Shell',
  yaml: 'YAML',
  yml: 'YAML',
  md: 'Markdown',
};

interface PostDetailPageProps {
  params: Promise<{
    blogSlug: string;
    postSlug: string;
  }>;
  searchParams: Promise<{
    published?: string;
  }>;
}

export async function generateMetadata({ params }: PostDetailPageProps): Promise<Metadata> {
  const { blogSlug, postSlug } = slugsOf(await params);
  const lookup = await getPublishedPost(blogSlug, postSlug);

  if (!lookup || !('post' in lookup)) {
    return { title: '게시물을 찾을 수 없습니다.' };
  }

  const description = formatPostSummary(lookup.post.summary);
  const previews = await getPostMediaPreviews([lookup.post.postId]).catch(
    (): Record<string, PostMediaPreview> => ({})
  );
  const ogImage = previews[lookup.post.postId]?.thumbnailUrl ?? undefined;
  const images = ogImage
    ? [{ url: ogImage }]
    : [{ url: '/opengraph-image', width: 1200, height: 630, alt: lookup.post.title }];

  return {
    title: lookup.post.title,
    description,
    openGraph: {
      type: 'article',
      siteName: 'Contentria',
      locale: 'ko_KR',
      title: lookup.post.title,
      description,
      images,
    },
    twitter: {
      card: 'summary_large_image',
      title: lookup.post.title,
      description,
      images: [ogImage ?? '/opengraph-image'],
    },
  };
}

/**
 * 한글 등 비 ASCII 문자가 포함된 동적 세그먼트는 퍼센트 인코딩된 상태로 전달됩니다.
 * API 호출 함수에서 자체적으로 인코딩하므로 중복 인코딩을 막기 위해 먼저 한 번 디코딩합니다.
 */
function slugsOf(params: { blogSlug: string; postSlug: string }) {
  return {
    blogSlug: decodeURIComponent(params.blogSlug),
    postSlug: decodeURIComponent(params.postSlug),
  };
}

export default async function PostDetailPage({ params, searchParams }: PostDetailPageProps) {
  const [{ blogSlug, postSlug }, { published }] = await Promise.all([
    params.then(slugsOf),
    searchParams,
  ]);
  const lookup = await getPublishedPost(blogSlug, postSlug);
  if (!lookup) {
    notFound();
  }
  // 이전 슬러그로 접근한 경우 현재 게시글 주소로 영구 리다이렉트합니다. (publishing 01-rules, 옛 slug)
  if ('moved' in lookup) {
    permanentRedirect(`/@${lookup.moved.blogSlug}/${encodeURIComponent(lookup.moved.currentSlug)}`);
  }

  // 게시글 본문(publishing), 작성자(member), 동영상(media), 좋아요·댓글·구독 수(interaction)를 병렬로 조회해 조합합니다. (04-context-map, 조회 조합: 글 상세)
  const { post } = lookup;
  const [[author], layout, video, counts, comments, { profile, viewer }, coffeeChatSetting] =
    await Promise.all([
      getPublicProfiles([post.authorId]),
      getBlogLayoutData(blogSlug),
      getPostVideo(post.postId),
      getCounts({ postIds: [post.postId], blogIds: [post.blogId] }),
      loadComments(post.postId),
      viewerOf(post.authorId),
      getBlogCoffeeChatSetting(post.blogSlug),
    ]);

  const [likedSet, subscribed] =
    viewer === 'member'
      ? await Promise.all([getMyLikes([post.postId]), isSubscribed(post.blogSlug)])
      : [new Set<string>(), false];
  const liked = likedSet.has(post.postId);

  const here = `/@${post.blogSlug}/${post.slug}`;
  const category = layout?.categories.find((item) => item.id === post.categoryId);
  const headings = headingsOf(post.body);
  const hasToc = headings.length > 0;
  const readingMinutes = estimateReadingMinutes(post.body);

  const authorDisplayName = author?.displayName ?? `@${post.blogSlug}`;
  const authorAvatarUrl =
    getHighResGoogleProfileImage(author?.pictureUrl ?? null, 96) ?? '/images/default-profile.png';
  const formattedPublishedDate = new Intl.DateTimeFormat('ko-KR', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
  }).format(new Date(post.publishedAt));

  return (
    <>
      <VisitTracker blogId={post.blogId} postId={post.postId} />
      <PublishedToastBanner show={published === '1'} />

      <div
        className={`mx-auto flex w-full flex-col items-start ${
          hasToc ? 'max-w-[1080px] xl:flex-row xl:justify-center xl:gap-14' : 'max-w-[740px]'
        }`}
      >
        <div className="w-full min-w-0 max-w-[740px] flex-1">
          <header className="mb-8 border-b border-gray-200/80 pb-8 lg:mb-10">
            <div className="mb-4 flex flex-wrap items-center gap-2">
              <Link
                href={`/@${post.blogSlug}`}
                className="text-xs font-semibold text-gray-500 transition-colors hover:text-indigo-600"
              >
                {layout?.blog.title ?? `@${post.blogSlug}`}
              </Link>
              {category && (
                <>
                  <span className="text-xs text-gray-300">/</span>
                  <Link
                    href={`/@${post.blogSlug}?category=${encodeURIComponent(category.slug)}`}
                    className="inline-flex items-center rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-semibold text-indigo-600 transition-colors hover:bg-indigo-100"
                  >
                    {category.name}
                  </Link>
                </>
              )}
            </div>

            <h1 className="break-keep text-2xl font-extrabold leading-[1.32] tracking-tight text-gray-900 sm:text-3xl lg:text-[2.25rem]">
              {post.title}
            </h1>

            <div className="mt-6 flex flex-wrap items-center justify-between gap-4">
              <div className="flex min-w-0 items-center gap-3">
                <Link
                  href={`/@${post.blogSlug}`}
                  className="relative h-10 w-10 shrink-0 overflow-hidden rounded-full border border-gray-200 bg-gray-100"
                >
                  <Image
                    src={authorAvatarUrl}
                    alt={`${authorDisplayName} 프로필`}
                    fill
                    sizes="40px"
                    className="object-cover"
                  />
                </Link>

                <div className="min-w-0 text-sm">
                  <Link
                    href={`/@${post.blogSlug}`}
                    className="font-semibold text-gray-900 transition-colors hover:text-indigo-600"
                  >
                    {authorDisplayName}
                  </Link>
                  <div className="mt-0.5 flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-gray-500">
                    <time dateTime={post.publishedAt}>{formattedPublishedDate}</time>
                    <span className="text-gray-300">·</span>
                    <span className="inline-flex items-center gap-1">
                      <Clock className="h-3 w-3 text-gray-400" />약 {readingMinutes}분 읽기
                    </span>
                  </div>
                </div>
              </div>

              {viewer === 'owner' && (
                <Button
                  asChild
                  variant="outline"
                  size="sm"
                  className="h-8 rounded-lg border-gray-200 text-xs text-gray-600 hover:border-indigo-200 hover:text-indigo-600"
                >
                  <Link href={`/dashboard/posts/${post.postId}`}>
                    <SquarePen className="h-3.5 w-3.5" />글 수정
                  </Link>
                </Button>
              )}
            </div>
          </header>

          {video && <VideoPlayer video={video} />}

          <article className="article-prose prose prose-indigo max-w-none prose-headings:scroll-mt-24">
            <Markdown
              remarkPlugins={[remarkGfm, remarkDirective, remarkAdmonitions]}
              remarkRehypeOptions={{ allowDangerousHtml: true }}
              rehypePlugins={[
                rehypeRaw,
                [rehypeSanitize, sanitizeSchema],
                rehypeSlug,
                [rehypeAutolinkHeadings, { behavior: 'wrap' }],
                [rehypeShiftHeading, { shift: 1 }],
              ]}
              components={{
                pre({ children }) {
                  if (
                    isValidElement<{ className?: string; children?: React.ReactNode }>(children)
                  ) {
                    const className = children.props.className || '';
                    const match = /language-([\w-]+)/.exec(className);
                    const lang = match?.[1]?.toLowerCase();
                    const rawCode = String(children.props.children ?? '').replace(/\n$/, '');
                    const langLabel = lang
                      ? (CODE_LANGUAGE_LABELS[lang] ?? lang.toUpperCase())
                      : 'CODE';

                    return (
                      <div className="not-prose my-6 overflow-hidden rounded-xl border border-slate-200/90 bg-[#f8fafc] shadow-sm">
                        <div className="flex items-center justify-between border-b border-slate-200/80 bg-slate-100/80 px-4 py-2">
                          <span className="font-mono text-xs font-semibold tracking-wide text-slate-500">
                            {langLabel}
                          </span>
                          <CopyCodeButton code={rawCode} />
                        </div>
                        {lang ? (
                          <SyntaxHighlighter
                            PreTag="div"
                            language={lang}
                            style={github}
                            customStyle={{
                              margin: 0,
                              padding: '1rem 1.25rem',
                              background: 'transparent',
                              fontSize: '0.875rem',
                              lineHeight: '1.65',
                            }}
                          >
                            {rawCode}
                          </SyntaxHighlighter>
                        ) : (
                          <pre className="overflow-x-auto px-5 py-4 font-mono text-sm leading-[1.65] text-slate-800">
                            <code>{rawCode}</code>
                          </pre>
                        )}
                      </div>
                    );
                  }

                  return (
                    <pre className="my-6 overflow-x-auto rounded-xl border border-slate-200 bg-[#f8fafc] p-4 text-sm">
                      {children}
                    </pre>
                  );
                },
                table({ children }) {
                  return (
                    <div className="my-6 overflow-x-auto rounded-xl border border-slate-200/90">
                      <table className="my-0 w-full">{children}</table>
                    </div>
                  );
                },
                div(props) {
                  const { className, children, node: _node, ...rest } = props;
                  const match = className?.match(/admonition-(\w+)/);
                  if (match && isAdmonitionType(match[1])) {
                    return <Admonition type={match[1]}>{children}</Admonition>;
                  }
                  return (
                    <div className={className} {...rest}>
                      {children}
                    </div>
                  );
                },
              }}
            >
              {post.body}
            </Markdown>
          </article>

          <div className="mt-14 flex flex-wrap items-center justify-center gap-3 border-t border-gray-100 pt-8">
            <LikeButton
              postId={post.postId}
              viewer={viewer}
              initialLiked={liked}
              initialCount={counts.likes[post.postId] ?? 0}
              loginRedirect={here}
            />
            <SharePostButton />
          </div>

          {layout && (
            <PostAuthorCard
              blog={layout.blog}
              owner={layout.owner}
              coffeeChatIntro={coffeeChatSetting?.enabled ? coffeeChatSetting.intro : null}
              actions={
                <div className="flex flex-wrap items-center gap-2 sm:flex-col sm:items-end">
                  <SubscribeButton
                    blogSlug={layout.blog.slug}
                    viewer={viewer}
                    initialSubscribed={subscribed}
                    initialCount={counts.subscribers[post.blogId] ?? 0}
                    loginRedirect={here}
                  />
                  <CoffeeChatApplyButton
                    blogSlug={layout.blog.slug}
                    blogTitle={layout.blog.title}
                    hostDisplayName={layout.owner?.displayName ?? layout.blog.title}
                    viewer={viewer}
                    setting={coffeeChatSetting}
                    initialSubscribed={subscribed}
                    onSubscribeBlog={subscribeBlogForCoffeeChat}
                    originPost={{ postId: post.postId, title: post.title, slug: post.slug }}
                    loginRedirect={here}
                  />
                </div>
              }
            />
          )}

          <CommentSection
            postId={post.postId}
            postAuthorId={post.authorId}
            initial={comments}
            viewer={
              profile
                ? {
                    accountId: profile.accountId,
                    author: { displayName: profile.displayName, pictureUrl: profile.pictureUrl },
                  }
                : null
            }
            loadMore={loadComments}
            loginRedirect={here}
          />
        </div>

        {hasToc && (
          <aside className="hidden w-60 shrink-0 xl:sticky xl:top-24 xl:block xl:max-h-[calc(100vh-8rem)] xl:overflow-y-auto">
            <TableOfContents headings={headings} />
          </aside>
        )}
      </div>
    </>
  );
}
