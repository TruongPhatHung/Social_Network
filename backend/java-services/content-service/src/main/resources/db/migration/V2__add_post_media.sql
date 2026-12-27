CREATE TABLE post_media (
    post_id UUID NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
    position INT NOT NULL,
    media_url VARCHAR(1000) NOT NULL,
    PRIMARY KEY (post_id, position)
);

CREATE INDEX idx_post_media_post_id ON post_media (post_id);
