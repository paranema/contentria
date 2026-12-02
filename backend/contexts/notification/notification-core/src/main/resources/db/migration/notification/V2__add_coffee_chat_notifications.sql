-- 커피챗 신청·수락·거절 알림 지원을 위해 post_id NULL 허용 및 coffee_chat_id 컬럼을 추가합니다.

ALTER TABLE notifications
    ALTER COLUMN post_id DROP NOT NULL,
    ADD COLUMN coffee_chat_id uuid;

ALTER TABLE notifications
    DROP CONSTRAINT ck_notifications_kind,
    DROP CONSTRAINT ck_notifications_comment_fields;

ALTER TABLE notifications
    ADD CONSTRAINT ck_notifications_kind CHECK (
        kind IN (
            'NEW_POST',
            'COMMENT_ON_POST',
            'REPLY_TO_COMMENT',
            'COFFEE_CHAT_REQUESTED',
            'COFFEE_CHAT_ACCEPTED',
            'COFFEE_CHAT_DECLINED'
        )
    ),
    ADD CONSTRAINT ck_notifications_comment_fields CHECK (
        (kind = 'NEW_POST' AND post_id IS NOT NULL AND comment_id IS NULL AND actor_id IS NULL AND coffee_chat_id IS NULL)
        OR (kind LIKE 'COFFEE_CHAT_%' AND coffee_chat_id IS NOT NULL AND actor_id IS NOT NULL AND comment_id IS NULL)
        OR (kind <> 'NEW_POST' AND kind NOT LIKE 'COFFEE_CHAT_%' AND post_id IS NOT NULL AND comment_id IS NOT NULL AND actor_id IS NOT NULL AND coffee_chat_id IS NULL)
    );
