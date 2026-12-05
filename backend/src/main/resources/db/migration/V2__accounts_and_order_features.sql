CREATE TABLE app_user (
                          id UUID PRIMARY KEY,
                          email VARCHAR(254) NOT NULL UNIQUE,
                          display_name VARCHAR(160) NOT NULL,
                          password_hash VARCHAR(100) NOT NULL,
                          enabled BOOLEAN NOT NULL DEFAULT TRUE,
                          password_change_required BOOLEAN NOT NULL DEFAULT TRUE,
                          failed_login_attempts INTEGER NOT NULL DEFAULT 0,
                          locked_until TIMESTAMPTZ,
                          created_at TIMESTAMPTZ NOT NULL,
                          updated_at TIMESTAMPTZ NOT NULL,
                          version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE app_user_role (
                               user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
                               role VARCHAR(32) NOT NULL,
                               PRIMARY KEY (user_id, role)
);

CREATE TABLE refresh_session (
                                 id UUID PRIMARY KEY,
                                 user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
                                 token_hash VARCHAR(64) NOT NULL UNIQUE,
                                 expires_at TIMESTAMPTZ NOT NULL,
                                 revoked_at TIMESTAMPTZ,
                                 replaced_by UUID,
                                 user_agent VARCHAR(500),
                                 ip_address VARCHAR(64),
                                 created_at TIMESTAMPTZ NOT NULL,
                                 last_used_at TIMESTAMPTZ
);

CREATE INDEX idx_refresh_user
    ON refresh_session(user_id);

CREATE INDEX idx_refresh_expires
    ON refresh_session(expires_at);


CREATE TABLE audit_event (
                             id UUID PRIMARY KEY,
                             actor_id UUID,
                             actor_email VARCHAR(254),
                             event_type VARCHAR(80) NOT NULL,
                             entity_type VARCHAR(80),
                             entity_id UUID,
                             summary VARCHAR(1000) NOT NULL,
                             correlation_id VARCHAR(100),
                             ip_address VARCHAR(64),
                             user_agent VARCHAR(500),
                             occurred_at TIMESTAMPTZ NOT NULL,
                             details_json TEXT
);

CREATE INDEX idx_audit_occurred
    ON audit_event(occurred_at DESC);

CREATE INDEX idx_audit_actor
    ON audit_event(actor_email);

CREATE INDEX idx_audit_entity
    ON audit_event(entity_type, entity_id);

-- UUID добавлен рядом с прежним целочисленным ID: данные КР1 сохраняются.
ALTER TABLE customers ADD COLUMN api_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE;
ALTER TABLE customers ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE customers ADD COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE customers ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE customers ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE restaurant_orders ADD COLUMN api_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE;
ALTER TABLE restaurant_orders ADD COLUMN external_id VARCHAR(100);
UPDATE restaurant_orders SET external_id = 'KR1-' || id;
ALTER TABLE restaurant_orders ALTER COLUMN external_id SET NOT NULL;
CREATE UNIQUE INDEX uk_order_external_lower ON restaurant_orders(lower(external_id));
ALTER TABLE restaurant_orders ADD COLUMN customer_uuid UUID;
UPDATE restaurant_orders o SET customer_uuid=c.api_id FROM customers c WHERE c.id=o.customer_id;
ALTER TABLE restaurant_orders ALTER COLUMN customer_uuid SET NOT NULL;
ALTER TABLE restaurant_orders ADD CONSTRAINT fk_order_customer_uuid FOREIGN KEY(customer_uuid) REFERENCES customers(api_id);
ALTER TABLE restaurant_orders ADD COLUMN vip BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE restaurant_orders ADD COLUMN priority VARCHAR(20) NOT NULL DEFAULT 'LOW' CHECK(priority IN ('NONE','LOW','MEDIUM','HIGH'));
ALTER TABLE restaurant_orders ADD COLUMN archived BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE restaurant_orders ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE restaurant_orders ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
UPDATE restaurant_orders SET priority=CASE WHEN status IN ('PAID','CANCELLED') THEN 'NONE' WHEN total>=5000 THEN 'HIGH' WHEN total>=1500 THEN 'MEDIUM' ELSE 'LOW' END;
CREATE TABLE order_tag (
 order_id UUID NOT NULL REFERENCES restaurant_orders(api_id) ON DELETE CASCADE,
 tag VARCHAR(50) NOT NULL CHECK(length(trim(tag))>0),
 PRIMARY KEY(order_id,tag)
);
CREATE TABLE order_note (
 id UUID PRIMARY KEY,
 order_id UUID NOT NULL REFERENCES restaurant_orders(api_id) ON DELETE CASCADE,
 author_id UUID NOT NULL REFERENCES app_user(id),
 body VARCHAR(4000) NOT NULL CHECK(length(trim(body))>0),
 pinned BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMPTZ NOT NULL,
 updated_at TIMESTAMPTZ NOT NULL,
 version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_order_customer ON restaurant_orders(customer_uuid);
CREATE INDEX idx_order_status ON restaurant_orders(status);
CREATE INDEX idx_order_archived ON restaurant_orders(archived);
CREATE INDEX idx_order_total ON restaurant_orders(total);
CREATE INDEX idx_order_priority ON restaurant_orders(priority);
CREATE INDEX idx_order_created ON restaurant_orders(created_at);
CREATE INDEX idx_customer_name ON customers(lower(name));
CREATE INDEX idx_order_tag ON order_tag(tag);
CREATE INDEX idx_note_order ON order_note(order_id,pinned DESC,created_at DESC);
-- Совместимость связей с предыдущими клиентами: поддерживаем оба вида ID.
CREATE FUNCTION sync_order_customer() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF TG_OP='INSERT' THEN
  IF NEW.customer_uuid IS NOT NULL THEN
   SELECT id INTO NEW.customer_id FROM customers WHERE api_id=NEW.customer_uuid;
  ELSE
   SELECT api_id INTO NEW.customer_uuid FROM customers WHERE id=NEW.customer_id;
  END IF;
 ELSIF NEW.customer_uuid IS DISTINCT FROM OLD.customer_uuid THEN
  SELECT id INTO NEW.customer_id FROM customers WHERE api_id=NEW.customer_uuid;
 ELSIF NEW.customer_id IS DISTINCT FROM OLD.customer_id THEN
  SELECT api_id INTO NEW.customer_uuid FROM customers WHERE id=NEW.customer_id;
 END IF;
 IF NEW.customer_id IS NULL OR NEW.customer_uuid IS NULL THEN RAISE EXCEPTION 'Customer not found' USING ERRCODE='23503'; END IF;
 IF NEW.external_id IS NULL THEN NEW.external_id='KR1-' || NEW.id; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER order_customer_ids BEFORE INSERT OR UPDATE ON restaurant_orders FOR EACH ROW EXECUTE FUNCTION sync_order_customer();

ALTER TABLE app_user ADD COLUMN auth_version BIGINT NOT NULL DEFAULT 0;
