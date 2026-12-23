-- MySQL 8.4. Run on a fresh installation as a database administrator.
CREATE DATABASE IF NOT EXISTS blog_learning CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE blog_learning;
CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(32) NOT NULL UNIQUE,
    password_hash VARCHAR(60) NOT NULL,
    role ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER'
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS categories (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL UNIQUE
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS articles (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    content TEXT NOT NULL,
    category_id BIGINT NOT NULL,
    KEY idx_articles_category_id (category_id,id),
    CONSTRAINT fk_articles_category FOREIGN KEY (category_id) REFERENCES categories(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS comments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    article_id BIGINT NOT NULL,
    content VARCHAR(1000) NOT NULL,
    author_id BIGINT DEFAULT NULL,
    KEY idx_comments_article_id (article_id,id),
    KEY fk_comments_author (author_id),
    CONSTRAINT fk_comments_article FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    CONSTRAINT fk_comments_author FOREIGN KEY (author_id) REFERENCES users(id)
) ENGINE=InnoDB;
