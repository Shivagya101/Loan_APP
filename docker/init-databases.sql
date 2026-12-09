-- User Service (dev + isolated test database):
CREATE DATABASE IF NOT EXISTS user_db;
CREATE DATABASE IF NOT EXISTS user_test_db;
CREATE USER IF NOT EXISTS 'user_svc'@'%' IDENTIFIED BY 'user_svc_password';
GRANT ALL PRIVILEGES ON user_db.* TO 'user_svc'@'%';
GRANT ALL PRIVILEGES ON user_test_db.* TO 'user_svc'@'%';

-- Loan Application Service (dev + isolated test database):
CREATE DATABASE IF NOT EXISTS loan_db;
CREATE DATABASE IF NOT EXISTS loan_test_db;
CREATE USER IF NOT EXISTS 'loan_svc'@'%' IDENTIFIED BY 'loan_svc_password';
GRANT ALL PRIVILEGES ON loan_db.* TO 'loan_svc'@'%';
GRANT ALL PRIVILEGES ON loan_test_db.* TO 'loan_svc'@'%';

FLUSH PRIVILEGES;
