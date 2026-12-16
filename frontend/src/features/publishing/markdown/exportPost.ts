import { strToU8, zipSync, type Zippable } from 'fflate';
import remarkGfm from 'remark-gfm';
import remarkParse from 'remark-parse';
import { unified } from 'unified';
import { visit } from 'unist-util-visit';
import { PostStatus } from '../types';
import { extractOwnBodyImageUrls, OWN_MEDIA_IMAGE_PATTERN } from './deriveSummary';

export interface ExportablePost {
  title: string;
  slug: string;
  summary?: string | null;
  status: PostStatus;
  publishedAt?: string | null;
  body: string;
  thumbnailUrl?: string | null;
  videoId?: string | null;
}

export interface ExportPostBundle {
  format: 'md' | 'zip';
  fileName: string;
  blob: Blob;
  downloadedImageCount: number;
  failedImageCount: number;
  externalImageCount: number;
  hasExcludedVideo: boolean;
}

export type ExportPostResult = Omit<ExportPostBundle, 'blob'>;

const FORBIDDEN_FILENAME_CHARS = /[<>:"/\\|?*\u0000-\u001f]+/g;

/** OS 파일 시스템에서 금지된 문자를 제거해 안전한 파일명 베이스를 만듭니다. */
export function sanitizeFileName(raw: string): string {
  const cleaned = raw
    .trim()
    .replace(FORBIDDEN_FILENAME_CHARS, '-')
    .replace(/\s+/g, '-')
    .replace(/-+/g, '-')
    .replace(/^-|-$/g, '');
  return cleaned || 'post';
}

function extractImageExtension(url: string): string {
  const cleanUrl = url.split(/[?#]/)[0] ?? '';
  const match = cleanUrl.match(/\.([a-z0-9]+)$/i);
  return match ? match[1].toLowerCase() : 'png';
}

function countExternalBodyImages(markdown: string): number {
  if (!markdown.trim()) return 0;
  const tree = unified().use(remarkParse).use(remarkGfm).parse(markdown);
  const seen = new Set<string>();
  visit(tree, 'image', (node) => {
    const url = node.url.trim();
    if (url && !OWN_MEDIA_IMAGE_PATTERN.test(url)) {
      seen.add(url);
    }
  });
  return seen.size;
}

/** YAML Frontmatter와 본문을 결합하고, 다운로드된 플랫폼 이미지 URL을 상대 경로로 치환합니다. */
export function buildExportMarkdown(
  post: ExportablePost,
  options?: {
    imageMap?: ReadonlyMap<string, string>;
    thumbnailPath?: string | null;
  }
): string {
  const imageMap = options?.imageMap ?? new Map<string, string>();
  const thumbnailValue =
    options?.thumbnailPath ??
    (post.thumbnailUrl ? (imageMap.get(post.thumbnailUrl) ?? post.thumbnailUrl) : null);

  const frontmatterLines = [
    '---',
    `title: ${JSON.stringify(post.title)}`,
    `slug: ${JSON.stringify(post.slug)}`,
    ...(post.summary ? [`summary: ${JSON.stringify(post.summary)}`] : []),
    `status: ${JSON.stringify(post.status)}`,
    ...(post.publishedAt ? [`publishedAt: ${JSON.stringify(post.publishedAt)}`] : []),
    ...(thumbnailValue ? [`thumbnail: ${JSON.stringify(thumbnailValue)}`] : []),
    '---',
  ];

  let rewrittenBody = post.body;
  for (const [remoteUrl, localPath] of imageMap.entries()) {
    rewrittenBody = rewrittenBody.split(remoteUrl).join(localPath);
  }

  return `${frontmatterLines.join('\n')}\n\n${rewrittenBody.replace(/^\n+/, '')}`;
}

/**
 * 게시글 마크다운과 플랫폼 업로드 이미지(썸네일 포함)를 `.md` 또는 `.zip` 번들로 생성합니다.
 * 첨부 영상은 HLS 스트리밍 전용이며 원본이 보존되지 않으므로 다운로드에서 제외합니다.
 */
export async function buildPostExportBundle(
  post: ExportablePost,
  fetchFn: typeof fetch = fetch
): Promise<ExportPostBundle> {
  const baseName = sanitizeFileName(post.slug || post.title);
  const ownBodyImages = extractOwnBodyImageUrls(post.body);
  const externalImageCount = countExternalBodyImages(post.body);
  const hasExcludedVideo = Boolean(post.videoId);

  const normalizedThumb = post.thumbnailUrl?.trim() || null;
  const isOwnThumb = normalizedThumb !== null && OWN_MEDIA_IMAGE_PATTERN.test(normalizedThumb);

  const targets: { url: string; role: 'thumbnail' | 'body' }[] = [];
  const seen = new Set<string>();
  if (isOwnThumb && normalizedThumb) {
    seen.add(normalizedThumb);
    targets.push({ url: normalizedThumb, role: 'thumbnail' });
  }
  for (const url of ownBodyImages) {
    if (!seen.has(url)) {
      seen.add(url);
      targets.push({ url, role: 'body' });
    }
  }

  // 플랫폼 이미지가 없으면 단일 .md 파일로 즉시 생성합니다.
  if (targets.length === 0) {
    const markdown = buildExportMarkdown(post);
    return {
      format: 'md',
      fileName: `${baseName}.md`,
      blob: new Blob([markdown], { type: 'text/markdown;charset=utf-8' }),
      downloadedImageCount: 0,
      failedImageCount: 0,
      externalImageCount,
      hasExcludedVideo,
    };
  }

  const fetched = await Promise.all(
    targets.map(async (target, index) => {
      try {
        const response = await fetchFn(target.url, { mode: 'cors' });
        if (!response.ok) {
          return { ...target, index, bytes: null as Uint8Array | null };
        }
        const buffer = await response.arrayBuffer();
        return { ...target, index, bytes: new Uint8Array(buffer) };
      } catch {
        return { ...target, index, bytes: null as Uint8Array | null };
      }
    })
  );

  const imageMap = new Map<string, string>();
  const zipEntries: Zippable = {};
  let downloadedImageCount = 0;
  let failedImageCount = 0;
  let thumbnailLocalPath: string | null = null;

  for (const item of fetched) {
    if (!item.bytes) {
      failedImageCount += 1;
      continue;
    }
    downloadedImageCount += 1;
    const seq = String(downloadedImageCount).padStart(2, '0');
    const ext = extractImageExtension(item.url);
    const label = item.role === 'thumbnail' ? 'thumbnail' : 'image';
    const relativePath = `images/${seq}-${label}.${ext}`;
    const markdownPath = `./${relativePath}`;

    imageMap.set(item.url, markdownPath);
    if (item.role === 'thumbnail') {
      thumbnailLocalPath = markdownPath;
    }
    // 이미 압축된 이미지 포맷은 level 0(STORE)으로 묶어 브라우저 CPU 부담을 줄입니다.
    zipEntries[relativePath] = [item.bytes, { level: 0 }];
  }

  const markdown = buildExportMarkdown(post, {
    imageMap,
    thumbnailPath: thumbnailLocalPath,
  });

  // 모든 이미지 다운로드가 실패했다면 빈 images 폴더 대신 단일 .md 파일로 폴백합니다.
  if (downloadedImageCount === 0) {
    return {
      format: 'md',
      fileName: `${baseName}.md`,
      blob: new Blob([markdown], { type: 'text/markdown;charset=utf-8' }),
      downloadedImageCount: 0,
      failedImageCount,
      externalImageCount,
      hasExcludedVideo,
    };
  }

  zipEntries[`${baseName}.md`] = [strToU8(markdown), { level: 6 }];
  const zipped = zipSync(zipEntries);
  const zipBuffer = new Uint8Array(zipped);

  return {
    format: 'zip',
    fileName: `${baseName}.zip`,
    blob: new Blob([zipBuffer], { type: 'application/zip' }),
    downloadedImageCount,
    failedImageCount,
    externalImageCount,
    hasExcludedVideo,
  };
}

/** 생성된 번들을 브라우저 파일 다운로드로 트리거합니다. */
export async function downloadPostExport(
  post: ExportablePost,
  fetchFn: typeof fetch = fetch
): Promise<ExportPostResult> {
  const bundle = await buildPostExportBundle(post, fetchFn);
  const objectUrl = URL.createObjectURL(bundle.blob);
  try {
    const link = document.createElement('a');
    link.href = objectUrl;
    link.download = bundle.fileName;
    document.body.appendChild(link);
    link.click();
    link.remove();
  } finally {
    setTimeout(() => URL.revokeObjectURL(objectUrl), 1000);
  }

  const { blob: _blob, ...result } = bundle;
  return result;
}

/** 다운로드 결과에 영상 제외·외부 이미지·일부 실패 등 안내할 사항이 있으면 한 줄 메시지를 반환합니다. */
export function formatExportNotice(result: ExportPostResult): string | null {
  const notes: string[] = [];
  if (result.hasExcludedVideo) {
    notes.push('첨부 영상은 다운로드에서 제외되었습니다.');
  }
  if (result.failedImageCount > 0) {
    notes.push(`이미지 ${result.failedImageCount}건은 불러오지 못해 원본 링크로 유지했습니다.`);
  }
  if (result.externalImageCount > 0) {
    notes.push(`외부 사이트 이미지 ${result.externalImageCount}건은 원본 링크로 유지했습니다.`);
  }
  return notes.length > 0 ? notes.join(' ') : null;
}
