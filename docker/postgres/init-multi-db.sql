-- Create service-specific roles and databases for the Zero System demo stack.
DO
$$
BEGIN
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'wagering') THEN
      CREATE ROLE wagering LOGIN PASSWORD 'password';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'pool_service') THEN
      CREATE ROLE pool_service LOGIN PASSWORD 'pool_service';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'dividend_service') THEN
      CREATE ROLE dividend_service LOGIN PASSWORD 'dividend_service';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'settlement_service') THEN
      CREATE ROLE settlement_service LOGIN PASSWORD 'settlement_service';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'wallet_service') THEN
      CREATE ROLE wallet_service LOGIN PASSWORD 'wallet_service';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'event_service') THEN
      CREATE ROLE event_service LOGIN PASSWORD 'event_service';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'notification') THEN
      CREATE ROLE notification LOGIN PASSWORD 'notification';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'orchestrator') THEN
      CREATE ROLE orchestrator LOGIN PASSWORD 'orchestrator';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'event_info') THEN
      CREATE ROLE event_info LOGIN PASSWORD 'event_info';
   END IF;
   IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'online_sale_service') THEN
      CREATE ROLE online_sale_service LOGIN PASSWORD 'online_sale_service';
   END IF;
END
$$;

CREATE DATABASE wagering OWNER wagering;
CREATE DATABASE pool_service OWNER pool_service;
CREATE DATABASE dividend_service OWNER dividend_service;
CREATE DATABASE settlement_service OWNER settlement_service;
CREATE DATABASE wallet_service OWNER wallet_service;
CREATE DATABASE event_service OWNER event_service;
CREATE DATABASE notification OWNER notification;
CREATE DATABASE orchestrator OWNER orchestrator;
CREATE DATABASE event_info OWNER event_info;
CREATE DATABASE online_sale_service OWNER online_sale_service;
