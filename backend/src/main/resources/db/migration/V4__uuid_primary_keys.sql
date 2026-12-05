-- UUID становится настоящим первичным ключом.
-- Старые целочисленные ID остаются уникальными и доступны прежним приложениям.
ALTER TABLE restaurant_orders DROP CONSTRAINT restaurant_orders_customer_id_fkey;
ALTER TABLE customers DROP CONSTRAINT customers_pkey;
ALTER TABLE restaurant_orders DROP CONSTRAINT restaurant_orders_pkey;
ALTER TABLE customers ADD CONSTRAINT uk_customers_legacy_id UNIQUE(id);
ALTER TABLE restaurant_orders ADD CONSTRAINT uk_orders_legacy_id UNIQUE(id);
ALTER TABLE customers ADD CONSTRAINT customers_pkey PRIMARY KEY(api_id);
ALTER TABLE restaurant_orders ADD CONSTRAINT restaurant_orders_pkey PRIMARY KEY(api_id);
ALTER TABLE restaurant_orders ADD CONSTRAINT restaurant_orders_customer_id_fkey
    FOREIGN KEY(customer_id) REFERENCES customers(id) ON DELETE RESTRICT;
