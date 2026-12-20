CREATE ROLE user_app LOGIN PASSWORD 'change_me_user_password';
CREATE DATABASE social_user_dev OWNER user_app;
\connect social_user_dev
GRANT ALL ON SCHEMA public TO user_app;
