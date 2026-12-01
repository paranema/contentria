-- 게시글 대표 썸네일 이미지 주소 (작성자가 직접 지정한 경우에만 저장하며, 없으면 null)
ALTER TABLE posts ADD COLUMN thumbnail_url varchar(500);
