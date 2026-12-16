-- 글에 첨부한 영상 하나. 영상은 미디어의 것이라 ID만 둔다.
ALTER TABLE posts ADD COLUMN video_id uuid;
