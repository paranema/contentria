import { strFromU8, unzipSync } from 'fflate';
import { describe, expect, it, vi } from 'vitest';
import {
  buildExportMarkdown,
  buildPostExportBundle,
  ExportablePost,
  formatExportNotice,
  sanitizeFileName,
} from './exportPost';

const OWN_IMAGE_1 = 'https://media.contentria.com/images/11111111-1111-4111-8111-111111111111.png';
const OWN_IMAGE_2 = 'https://media.contentria.com/images/22222222-2222-4222-8222-222222222222.jpg';
const EXTERNAL_IMAGE = 'https://example.com/photo.png';

function basePost(overrides: Partial<ExportablePost> = {}): ExportablePost {
  return {
    title: '마크다운 "테스트" 글',
    slug: 'markdown-test-post',
    summary: '요약 문장입니다.',
    status: 'PUBLISHED',
    publishedAt: '2026-12-16T10:00:00Z',
    body: '# 제목\n\n본문 내용입니다.',
    thumbnailUrl: null,
    videoId: null,
    ...overrides,
  };
}

describe('sanitizeFileName', () => {
  it('OS 금지 문자를 하이픈으로 치환하고 빈 문자열은 기본값을 반환한다', () => {
    expect(sanitizeFileName('hello/world:test*post?')).toBe('hello-world-test-post');
    expect(sanitizeFileName('   ')).toBe('post');
    expect(sanitizeFileName('한글-슬러그-2026')).toBe('한글-슬러그-2026');
  });
});

describe('buildExportMarkdown', () => {
  it('YAML Frontmatter를 생성하고 다운로드된 이미지 경로를 상대 경로로 치환한다', () => {
    const post = basePost({
      body: `본문\n\n![첫 이미지](${OWN_IMAGE_1})\n\n![외부](${EXTERNAL_IMAGE})`,
      thumbnailUrl: OWN_IMAGE_2,
    });
    const imageMap = new Map<string, string>([
      [OWN_IMAGE_2, './images/01-thumbnail.jpg'],
      [OWN_IMAGE_1, './images/02-image.png'],
    ]);

    const md = buildExportMarkdown(post, {
      imageMap,
      thumbnailPath: './images/01-thumbnail.jpg',
    });

    expect(md).toContain('title: "마크다운 \\"테스트\\" 글"');
    expect(md).toContain('slug: "markdown-test-post"');
    expect(md).toContain('thumbnail: "./images/01-thumbnail.jpg"');
    expect(md).toContain('![첫 이미지](./images/02-image.png)');
    expect(md).toContain(`![외부](${EXTERNAL_IMAGE})`);
  });
});

describe('buildPostExportBundle', () => {
  it('플랫폼 이미지가 없는 글은 단일 .md 파일로 생성한다', async () => {
    const fetchMock = vi.fn();
    const bundle = await buildPostExportBundle(basePost(), fetchMock);

    expect(bundle.format).toBe('md');
    expect(bundle.fileName).toBe('markdown-test-post.md');
    expect(bundle.downloadedImageCount).toBe(0);
    expect(fetchMock).not.toHaveBeenCalled();

    const text = await bundle.blob.text();
    expect(text).toContain('title: "마크다운 \\"테스트\\" 글"');
    expect(text).toContain('본문 내용입니다.');
  });

  it('플랫폼 이미지와 썸네일이 있으면 .zip으로 묶고 마크다운 경로를 치환한다', async () => {
    const pngBytes = new Uint8Array([137, 80, 78, 71]);
    const jpgBytes = new Uint8Array([255, 216, 255, 224]);

    const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
      const url = String(input);
      const data = url === OWN_IMAGE_1 ? pngBytes : jpgBytes;
      return new Response(data, { status: 200 });
    });

    const post = basePost({
      body: `본문\n\n![다이어그램](${OWN_IMAGE_1})\n\n![외부](${EXTERNAL_IMAGE})`,
      thumbnailUrl: OWN_IMAGE_2,
      videoId: 'video-123',
    });

    const bundle = await buildPostExportBundle(post, fetchMock);

    expect(bundle.format).toBe('zip');
    expect(bundle.fileName).toBe('markdown-test-post.zip');
    expect(bundle.downloadedImageCount).toBe(2);
    expect(bundle.failedImageCount).toBe(0);
    expect(bundle.externalImageCount).toBe(1);
    expect(bundle.hasExcludedVideo).toBe(true);

    const unzipped = unzipSync(new Uint8Array(await bundle.blob.arrayBuffer()));
    expect(Object.keys(unzipped).sort()).toEqual([
      'images/01-thumbnail.jpg',
      'images/02-image.png',
      'markdown-test-post.md',
    ]);
    expect(Array.from(unzipped['images/01-thumbnail.jpg'])).toEqual(Array.from(jpgBytes));
    expect(Array.from(unzipped['images/02-image.png'])).toEqual(Array.from(pngBytes));

    const md = strFromU8(unzipped['markdown-test-post.md']);
    expect(md).toContain('thumbnail: "./images/01-thumbnail.jpg"');
    expect(md).toContain('![다이어그램](./images/02-image.png)');
    expect(md).toContain(`![외부](${EXTERNAL_IMAGE})`);
  });

  it('모든 이미지 다운로드가 실패하면 원본 URL을 유지한 단일 .md로 폴백한다', async () => {
    const fetchMock = vi.fn(async () => new Response(null, { status: 404 }));
    const post = basePost({ body: `![깨진 이미지](${OWN_IMAGE_1})` });

    const bundle = await buildPostExportBundle(post, fetchMock);

    expect(bundle.format).toBe('md');
    expect(bundle.downloadedImageCount).toBe(0);
    expect(bundle.failedImageCount).toBe(1);
    expect(await bundle.blob.text()).toContain(OWN_IMAGE_1);
  });
});

describe('formatExportNotice', () => {
  it('안내할 예외가 없으면 null을, 있으면 조합된 안내 문구를 반환한다', () => {
    expect(
      formatExportNotice({
        format: 'md',
        fileName: 'a.md',
        downloadedImageCount: 0,
        failedImageCount: 0,
        externalImageCount: 0,
        hasExcludedVideo: false,
      })
    ).toBeNull();

    const notice = formatExportNotice({
      format: 'zip',
      fileName: 'a.zip',
      downloadedImageCount: 1,
      failedImageCount: 1,
      externalImageCount: 2,
      hasExcludedVideo: true,
    });
    expect(notice).toContain('첨부 영상');
    expect(notice).toContain('이미지 1건');
    expect(notice).toContain('외부 사이트 이미지 2건');
  });
});
