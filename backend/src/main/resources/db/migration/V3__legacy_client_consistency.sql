-- Обновления из КР1/КР2 тоже меняют версию и пересчитывают приоритет.
CREATE OR REPLACE FUNCTION sync_order_customer() RETURNS trigger LANGUAGE plpgsql AS $$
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
 NEW.priority=CASE WHEN NEW.status IN ('PAID','CANCELLED') THEN 'NONE' WHEN NEW.vip OR NEW.total>=5000 THEN 'HIGH' WHEN NEW.total>=1500 THEN 'MEDIUM' ELSE 'LOW' END;
 IF TG_OP='UPDATE' AND NEW.version=OLD.version THEN NEW.version=OLD.version+1; NEW.updated_at=CURRENT_TIMESTAMP; END IF;
 RETURN NEW;
END $$;

CREATE FUNCTION touch_legacy_customer() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NEW.version=OLD.version THEN NEW.version=OLD.version+1; NEW.updated_at=CURRENT_TIMESTAMP; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER customer_legacy_version BEFORE UPDATE ON customers FOR EACH ROW EXECUTE FUNCTION touch_legacy_customer();
