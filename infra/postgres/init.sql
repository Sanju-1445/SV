#!/bin/bash
# =============================================
# SV Logics — PostgreSQL Database Initialization
# Creates one database per microservice
# =============================================

set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    -- Auth Service database
    CREATE DATABASE authdb;
    GRANT ALL PRIVILEGES ON DATABASE authdb TO $POSTGRES_USER;

    -- User Service database
    CREATE DATABASE userdb;
    GRANT ALL PRIVILEGES ON DATABASE userdb TO $POSTGRES_USER;

    -- Course Service database
    CREATE DATABASE coursedb;
    GRANT ALL PRIVILEGES ON DATABASE coursedb TO $POSTGRES_USER;

    -- Enrollment Service database
    CREATE DATABASE enrollmentdb;
    GRANT ALL PRIVILEGES ON DATABASE enrollmentdb TO $POSTGRES_USER;

    -- Payment Service database
    CREATE DATABASE paymentdb;
    GRANT ALL PRIVILEGES ON DATABASE paymentdb TO $POSTGRES_USER;

    -- Admin Service database
    CREATE DATABASE admindb;
    GRANT ALL PRIVILEGES ON DATABASE admindb TO $POSTGRES_USER;
EOSQL

echo "All SV Logics databases created successfully."
