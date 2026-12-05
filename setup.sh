#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
if [ -f .env ]; then echo '.env уже существует. Изменения не внесены.'; exit 0; fi
command -v openssl >/dev/null
DB_SECRET=$(openssl rand -hex 24)
JWT_VALUE=$(openssl rand -base64 48 | tr -d '\n')
ADMIN_SECRET="Study1!$(openssl rand -hex 16)"
umask 077
cat > .env <<EOF
POSTGRES_DB=restaurant
POSTGRES_USER=restaurant_app
POSTGRES_PASSWORD=$DB_SECRET
JWT_SECRET_BASE64=$JWT_VALUE
BOOTSTRAP_ADMIN_EMAIL=admin@restaurant.local
BOOTSTRAP_ADMIN_PASSWORD=$ADMIN_SECRET
APP_PORT=8080
POSTGRES_PORT=55434
CORS_ALLOWED_ORIGINS=http://localhost:8080
COOKIE_SECURE=false
PERMANENT_DELETE_ENABLED=false
APP_DEMO_DATA=true
FLYWAY_BASELINE_ON_MIGRATE=false
EOF
echo 'Создан .env со случайными секретами. Временный пароль администратора находится в этом файле.'
