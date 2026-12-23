export interface GithubTrendItem {
  rank: number;
  previousRank?: number | null;
  repoFullName: string;
  repoUrl: string;
  description: string | null;
  language: string | null;
  totalStars: number;
  starsToday: number;
  forks: number;
  summaryKo: string | null;
  tags: string[];
}

export interface GithubTrendsPage {
  trendDate: string | null;
  hasPreviousDate?: boolean;
  availableDates: string[];
  languages: string[];
  items: GithubTrendItem[];
}
