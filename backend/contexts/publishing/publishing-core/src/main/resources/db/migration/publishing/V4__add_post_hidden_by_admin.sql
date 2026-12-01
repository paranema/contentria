-- 운영 정책에 의해 관리자가 비공개 전환한 게시글을 구분하고 작성자의 임의 재공개를 차단한다.
ALTER TABLE posts ADD COLUMN hidden_by_admin boolean NOT NULL DEFAULT false;
