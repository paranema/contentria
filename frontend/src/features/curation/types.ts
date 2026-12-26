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
  backgroundKo?: string | null;
  problemKo?: string | null;
  useCases?: string[];
  tags: string[];
}

export interface GithubTrendsPage {
  trendDate: string | null;
  hasPreviousDate?: boolean;
  availableDates: string[];
  languages: string[];
  items: GithubTrendItem[];
}

export interface HackerNewsItem {
  rank: number;
  previousRank?: number | null;
  hnItemId: number;
  titleEn: string;
  titleKo: string | null;
  articleUrl: string;
  sourceDomain: string;
  hnUrl: string;
  score: number;
  commentCount: number;
  category: string;
  summaryKo: string | null;
  tags: string[];
  postedAt: string | null;
}

export interface HackerNewsPage {
  trendDate: string | null;
  hasPreviousDate?: boolean;
  availableDates: string[];
  categories: string[];
  items: HackerNewsItem[];
}

export interface PolicyNewsItem {
  rank: number;
  newsId: string;
  title: string;
  ministry: string;
  articleUrl: string;
  category: string;
  summaryKo: string | null;
  tags: string[];
  publishedAt: string | null;
}

export interface PolicyNewsPage {
  trendDate: string | null;
  availableDates: string[];
  categories: string[];
  items: PolicyNewsItem[];
}

export interface AssemblyBillItem {
  rank: number;
  billId: string;
  billNo: string;
  billName: string;
  easyTitle?: string | null;
  proposer: string;
  committee: string;
  proposeDate: string | null;
  procResult: string;
  detailUrl: string;
  category: string;
  summaryKo: string | null;
  tags: string[];
}

export interface AssemblyBillPage {
  trendDate: string | null;
  availableDates: string[];
  categories: string[];
  items: AssemblyBillItem[];
}
