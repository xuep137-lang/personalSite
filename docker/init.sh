#!/bin/bash
mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" < /docker-entrypoint-initdb.d/schemas/main.sql
mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" -e "CREATE DATABASE IF NOT EXISTS image_share DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" image_share < /docker-entrypoint-initdb.d/schemas/image_share.sql
