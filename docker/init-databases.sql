-- User Service:
CREATE DATABASE IF NOT EXISTS user_db;
CREATE USER IF NOT EXISTS 'user_svc'@'%' IDENTIFIED BY 'user_svc_password';
GRANT ALL PRIVILEGES ON user_db.* TO 'user_svc'@'%';

-- Loan Application Service:
CREATE DATABASE IF NOT EXISTS loan_db;
CREATE USER IF NOT EXISTS 'loan_svc'@'%' IDENTIFIED BY 'loan_svc_password';
GRANT ALL PRIVILEGES ON loan_db.* TO 'loan_svc'@'%';

FLUSH PRIVILEGES;
