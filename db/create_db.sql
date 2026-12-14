-- Выполняется один раз под пользователем postgres: учебная роль и база.
-- Пароль учебный, для реального сервера его нужно заменить.
CREATE ROLE sma_app LOGIN PASSWORD 'sma_app';
CREATE DATABASE social_analytics OWNER sma_app ENCODING 'UTF8';
