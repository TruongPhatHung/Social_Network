CREATE ROLE media_app LOGIN PASSWORD 'change_me_media_password';
CREATE DATABASE social_media_dev OWNER media_app;
\connect social_media_dev
GRANT ALL ON SCHEMA public TO media_app;