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

export interface TechTagCount {
  tag: string;
  count: number;
}

export interface CompanyFinancialsSummary {
  fiscalYear?: number | null;
  revenueKrw?: number | null;
  revenueGrowthPct?: number | null;
  operatingProfitKrw?: number | null;
  netIncomeKrw?: number | null;
  employeeCount?: number | null;
  avgSalaryKrw?: number | null;
  auditReportUrl?: string | null;
  auditReportName?: string | null;
}

export interface JobCompanySummary {
  slug: string;
  nameKo: string;
  nameEn: string;
  officeRegion: string;
  officeAddress: string;
  latitude: number;
  longitude: number;
  careersUrl: string;
  openCount: number;
  financials?: CompanyFinancialsSummary | null;
}

export interface TechJobItem {
  id: string;
  companySlug: string;
  companyNameKo: string;
  companyNameEn: string;
  officeRegion: string;
  officeAddress: string;
  latitude: number;
  longitude: number;
  title: string;
  department: string;
  jobFamily: string;
  careerLevel?: string;
  careerLabel?: string;
  locationRaw: string;
  applyUrl: string;
  techTags: string[];
  problemKo?: string | null;
  roleKo?: string | null;
  expectations?: string[];
  blogTopicKo?: string | null;
  publishedAt: string | null;
}

export interface TechJobsPage {
  totalOpenCount: number;
  lastUpdatedAt: string | null;
  regions: string[];
  families: string[];
  topTechTags: TechTagCount[];
  companies: JobCompanySummary[];
  items: TechJobItem[];
}
