CREATE ROLE social_app LOGIN PASSWORD 'change_me_social_password';
CREATE DATABASE social_social_dev OWNER social_app;
\connect social_social_dev
GRANT ALL ON SCHEMA public TO social_app;