-- Idempotent performance indexes for BashaBondhu MySQL (Railway production).
-- Safe to run multiple times; each index is created only if missing.
-- Always run on staging or take a backup before applying to production.

SET @db = DATABASE();

-- Bookings: popularity aggregates, provider card counts, status counts
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='bookings' AND INDEX_NAME='ix_bookings_status_service')=0,
  'ALTER TABLE `bookings` ADD INDEX `ix_bookings_status_service` (`status`, `service_id`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='bookings' AND INDEX_NAME='ix_bookings_provider_status_service')=0,
  'ALTER TABLE `bookings` ADD INDEX `ix_bookings_provider_status_service` (`provider_id`, `status`, `service_id`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='bookings' AND INDEX_NAME='ix_bookings_service_status')=0,
  'ALTER TABLE `bookings` ADD INDEX `ix_bookings_service_status` (`service_id`, `status`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Reviews: service detail ratings, catalog aggregates, provider ratings, homepage testimonials
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='customer_reviews' AND INDEX_NAME='ix_review_service_visibility_created')=0,
  'ALTER TABLE `customer_reviews` ADD INDEX `ix_review_service_visibility_created` (`service_id`, `visibility`, `created_at`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='customer_reviews' AND INDEX_NAME='ix_review_provider_visibility_rating')=0,
  'ALTER TABLE `customer_reviews` ADD INDEX `ix_review_provider_visibility_rating` (`provider_id`, `visibility`, `rating`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Users: admin overview role/status counts & active provider lookups
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='users' AND INDEX_NAME='ix_users_role_status_created')=0,
  'ALTER TABLE `users` ADD INDEX `ix_users_role_status_created` (`role`, `status`, `created_at`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Provider availability & capabilities: batch lookup in search/featured/details
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='provider_area_availability' AND INDEX_NAME='ix_paa_provider_available')=0,
  'ALTER TABLE `provider_area_availability` ADD INDEX `ix_paa_provider_available` (`provider_id`, `available`, `location_id`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='provider_area_availability' AND INDEX_NAME='ix_paa_location_available')=0,
  'ALTER TABLE `provider_area_availability` ADD INDEX `ix_paa_location_available` (`location_id`, `available`, `provider_id`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='provider_service_capabilities' AND INDEX_NAME='ix_psc_service_status_enabled')=0,
  'ALTER TABLE `provider_service_capabilities` ADD INDEX `ix_psc_service_status_enabled` (`service_id`, `status`, `enabled`, `provider_id`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='provider_service_capabilities' AND INDEX_NAME='ix_psc_provider_status_enabled')=0,
  'ALTER TABLE `provider_service_capabilities` ADD INDEX `ix_psc_provider_status_enabled` (`provider_id`, `status`, `enabled`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Locations & service coverage: fast subtree & hierarchy lookups
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='locations' AND INDEX_NAME='ix_locations_active_level_parent')=0,
  'ALTER TABLE `locations` ADD INDEX `ix_locations_active_level_parent` (`active`, `level`, `parent_id`, `name`)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Note: service_pricing_versions already defines uk_service_pricing_effective (service_id, effective_from).

-- Verify created indexes
SELECT TABLE_NAME, INDEX_NAME, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS COLUMNS
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = DATABASE()
  AND INDEX_NAME IN (
    'ix_bookings_status_service',
    'ix_bookings_provider_status_service',
    'ix_bookings_service_status',
    'ix_review_service_visibility_created',
    'ix_review_provider_visibility_rating',
    'ix_users_role_status_created',
    'ix_paa_provider_available',
    'ix_paa_location_available',
    'ix_psc_service_status_enabled',
    'ix_psc_provider_status_enabled',
    'ix_locations_active_level_parent'
  )
GROUP BY TABLE_NAME, INDEX_NAME
ORDER BY TABLE_NAME, INDEX_NAME;
