export interface PostMediaPreview {
  thumbnailUrl: string | null;
  videoState: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | null;
  videoDurationMs: number | null;
}
