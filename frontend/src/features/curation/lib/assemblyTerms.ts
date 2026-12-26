export interface SimplifiedAssemblyTerm {
  label: string;
  description: string;
  original: string;
}

const PROC_RESULT_MAP: Record<string, { label: string; description: string }> = {
  계류: {
    label: '심사 대기',
    description:
      '국회에 제출되어 아직 통과나 폐기되지 않고 심사를 기다리고 있는 상태입니다. (국회 원문: 계류)',
  },
  위원회심사: {
    label: '위원회 심사 중',
    description: '담당 상임위원회에서 법안의 타당성과 조항을 검토하고 있는 단계입니다.',
  },
  소위심사: {
    label: '소위원회 심사 중',
    description: '상임위원회 안의 소위원회에서 세부 조항을 집중 논의하는 단계입니다.',
  },
  법사위체계자구심사: {
    label: '법사위 검토 중',
    description: '본회의 표결 전, 법제사법위원회에서 다른 법률과의 충돌 및 문구를 최종 점검합니다.',
  },
  본회의부의: {
    label: '본회의 표결 대기',
    description: '위원회 심사를 마치고 국회의원 전체 표결(본회의)을 앞두고 있는 상태입니다.',
  },
  원안가결: {
    label: '국회 통과',
    description: '처음 제출된 원안 그대로 국회 본회의 표결을 통과했습니다. (국회 원문: 원안가결)',
  },
  수정가결: {
    label: '수정 통과',
    description:
      '심사 과정에서 일부 내용이 수정된 뒤 국회 본회의를 통과했습니다. (국회 원문: 수정가결)',
  },
  대안반영폐기: {
    label: '통합안 병합',
    description:
      '비슷한 법안들과 합쳐져 위원회 통합안(대안)에 반영되면서 개별 법안은 종료되었습니다.',
  },
  폐기: {
    label: '폐기',
    description: '심사 결과 통과되지 않거나 처리가 종료되어 입법이 중단된 상태입니다.',
  },
  부결: {
    label: '부결',
    description: '표결에서 찬성이 과반에 미치지 못해 통과되지 않았습니다.',
  },
  철회: {
    label: '발의 철회',
    description: '법안을 제출한 의원 측에서 스스로 발의를 거두어들인 상태입니다.',
  },
  임기만료폐기: {
    label: '임기 만료 폐기',
    description: '국회 임기가 끝날 때까지 처리되지 못해 자동으로 종료되었습니다.',
  },
};

export function simplifyProcResult(raw: string): SimplifiedAssemblyTerm {
  const normalized = raw.trim();
  const compactKey = normalized.replace(/\s+/g, '');
  const matched = PROC_RESULT_MAP[compactKey];
  if (matched) {
    return {
      label: matched.label,
      description: matched.description,
      original: normalized,
    };
  }
  return {
    label: normalized || '심사 대기',
    description: '국회 입법 절차상 현재 진행 상태를 나타냅니다.',
    original: normalized,
  };
}

export function simplifyCommittee(raw: string): SimplifiedAssemblyTerm {
  const normalized = raw.trim();
  if (!normalized || normalized === '소관위 배정 중') {
    return {
      label: '담당 위원회 배정 중',
      description: '이 법안을 맡아 심사할 국회 담당 상임위원회를 정하는 초기 단계입니다.',
      original: normalized || '소관위 배정 중',
    };
  }
  return {
    label: normalized,
    description: '이 법안의 내용을 본회의 전에 먼저 검토·심사하는 국회 담당 상임위원회입니다.',
    original: normalized,
  };
}
