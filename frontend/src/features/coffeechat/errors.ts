export function coffeeChatErrorMessage(error: { code?: string; message?: string }): string {
  switch (error.code) {
    case 'ACCOUNT_NOT_ACTIVE':
      return '활성 상태의 계정만 커피챗을 이용할 수 있습니다.';
    case 'BLOG_NOT_FOUND':
      return '대상 블로그를 찾을 수 없습니다.';
    case 'NOT_BLOG_OWNER':
      return '블로그 소유자만 커피챗 설정을 변경할 수 있습니다.';
    case 'COFFEE_CHAT_DISABLED':
      return '현재 이 블로그는 커피챗 신청을 받고 있지 않습니다.';
    case 'SUBSCRIPTION_REQUIRED':
      return '이 블로그는 구독자만 커피챗을 신청할 수 있습니다.';
    case 'INVALID_ORIGIN_POST':
      return '연결된 게시글을 찾을 수 없거나 비공개 상태입니다.';
    case 'DUPLICATE_OPEN_SESSION':
      return '이미 이 블로그와 대기 중이거나 진행 중인 커피챗이 있습니다.';
    case 'SELF_APPLICATION_NOT_ALLOWED':
      return '본인의 블로그에는 커피챗을 신청할 수 없습니다.';
    case 'INVALID_APPLICATION_MESSAGE':
      return '신청 메시지는 공백 제외 10자 이상 1,000자 이하로 입력해주세요.';
    case 'INVALID_DECLINE_REASON':
      return '거절 사유는 300자 이하로 입력해주세요.';
    case 'INVALID_INTRO_LENGTH':
      return '커피챗 소개 문구는 500자 이하로 입력해주세요.';
    case 'INVALID_MESSAGE_BODY':
      return '메시지는 1자 이상 2,000자 이하로 입력해주세요.';
    case 'COFFEE_CHAT_NOT_FOUND':
      return '커피챗 대화방을 찾을 수 없습니다.';
    case 'INVALID_SESSION_STATE':
      return '이미 상태가 변경되어 요청을 처리할 수 없습니다.';
    default:
      return '요청을 처리하는 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요.';
  }
}
