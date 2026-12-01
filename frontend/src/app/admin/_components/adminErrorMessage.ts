import { SerializedError } from '@/shared/api/actionResult';

/** 백엔드 관리자 API의 비즈니스 에러 코드를 운영자 안내 문구로 변환합니다. */
export function adminErrorMessage(error: SerializedError): string {
  switch (error.code) {
    case 'SELF_MODIFICATION_FORBIDDEN':
      return '본인 계정의 상태나 관리자 권한은 직접 변경할 수 없습니다.';
    case 'SEED_ADMIN_PROTECTED':
      return '최고 관리자 계정은 정지하거나 관리자 권한을 해제할 수 없습니다.';
    case 'INVALID_ACCOUNT_STATE':
      return '현재 계정 상태에서는 해당 작업을 수행할 수 없습니다. 활성 계정만 관리자로 지정할 수 있습니다.';
    case 'ACCOUNT_NOT_FOUND':
      return '대상 회원 계정을 찾을 수 없습니다.';
    case 'POST_NOT_FOUND':
      return '대상 게시글을 찾을 수 없습니다.';
    case 'INVALID_POST_STATE':
      return '임시저장 상태의 미발행 글은 관리자 콘솔에서 상태를 전환할 수 없습니다.';
    case 'INVALID_REQUEST':
      return '요청 파라미터가 올바르지 않습니다.';
    default:
      if (error.status === 403) {
        return '관리자 권한이 없거나 보호된 대상입니다.';
      }
      return error.message || '요청을 처리하는 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.';
  }
}
