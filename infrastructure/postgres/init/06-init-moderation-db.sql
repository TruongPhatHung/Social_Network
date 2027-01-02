CREATE ROLE moderation_app LOGIN PASSWORD 'change_me_moderation_password';
CREATE DATABASE social_moderation_dev OWNER moderation_app;
\connect social_moderation_dev
GRANT ALL ON SCHEMA public TO moderation_app;