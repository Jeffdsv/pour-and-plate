-- how many questions each user asked the ai guide each day, so the api credits last
CREATE TABLE ai_guide_usage (
                                user_id   BIGINT  NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
                                day       DATE    NOT NULL,
                                questions INTEGER NOT NULL DEFAULT 0,
                                PRIMARY KEY (user_id, day)
);