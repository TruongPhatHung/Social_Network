-- Tai khoan ung dung rieng cho Identity Service
CREATE ROLE identity_app LOGIN PASSWORD 'change_me_identity_password';

-- Database rieng cho Identity Service
CREATE DATABASE social_identity_dev OWNER identity_app;

\connect social_identity_dev;
GRANT CONNECT, CREATE, TEMPORARY ON DATABASE social_identity_dev TO identity_app;
GRANT USAGE, CREATE ON SCHEMA public TO identity_app;
