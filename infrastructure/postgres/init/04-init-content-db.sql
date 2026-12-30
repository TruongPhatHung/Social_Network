CREATE ROLE content_app LOGIN PASSWORD 'change_me_content_password';
CREATE DATABASE social_content_dev OWNER content_app;
\connect social_content_dev
GRANT ALL ON SCHEMA public TO content_app;