export interface MobileSession {
  accountId: string;
  accessToken: string;
  accessTokenExpiresAt: string;
  refreshToken: string;
  refreshTokenExpiresAt: string;
}

export interface CodeSentResponse {
  attemptId: string;
}

export interface MyProfile {
  accountId: string;
  email: string;
  displayName: string;
  pictureUrl: string | null;
  roles?: string[];
}

export interface PublicProfile {
  accountId: string;
  displayName: string;
  pictureUrl: string | null;
}
