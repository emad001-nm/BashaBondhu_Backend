-- Idempotent schema repair for the current JPA mappings.
-- Target: MySQL database `railway`; generated after comparing INFORMATION_SCHEMA
-- output with the backend entities. Take a database backup before applying.
-- Existing booking text columns are narrowed only when every stored value fits
-- the mapped JPA length; new quotation duration values default to zero.

-- Add missing columns to tables that already exist.
SET @schema_name = DATABASE();

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='users' AND COLUMN_NAME='photo_url')=0,
  'ALTER TABLE `users` ADD COLUMN `photo_url` VARCHAR(1000) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='platform_settings' AND COLUMN_NAME='homepage_hero_image_url')=0,
  'ALTER TABLE `platform_settings` ADD COLUMN `homepage_hero_image_url` VARCHAR(1000) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

-- Remove old static frontend image paths; newly uploaded category images use Cloudinary URLs.
UPDATE `service_categories` SET `image_url` = NULL WHERE `image_url` LIKE '/images/%';

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='bookings' AND COLUMN_NAME='urgent_booking')=0,
  'ALTER TABLE `bookings` ADD COLUMN `urgent_booking` TINYINT(1) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='support_tickets' AND COLUMN_NAME='booking_id')=0,
  'ALTER TABLE `support_tickets` ADD COLUMN `booking_id` BINARY(16) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='provider_area_availability' AND COLUMN_NAME='travel_distance_km')=0,
  'ALTER TABLE `provider_area_availability` ADD COLUMN `travel_distance_km` INT NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='quotations' AND COLUMN_NAME='booking_id')=0,
  'ALTER TABLE `quotations` ADD COLUMN `booking_id` BINARY(16) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='quotations' AND COLUMN_NAME='labor_cost')=0,
  'ALTER TABLE `quotations` ADD COLUMN `labor_cost` DECIMAL(12,2) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='quotations' AND COLUMN_NAME='material_cost')=0,
  'ALTER TABLE `quotations` ADD COLUMN `material_cost` DECIMAL(12,2) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='quotations' AND COLUMN_NAME='additional_charges')=0,
  'ALTER TABLE `quotations` ADD COLUMN `additional_charges` DECIMAL(12,2) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='quotations' AND COLUMN_NAME='work_description')=0,
  'ALTER TABLE `quotations` ADD COLUMN `work_description` VARCHAR(2000) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='quotations' AND COLUMN_NAME='estimated_duration_minutes')=0,
  'ALTER TABLE `quotations` ADD COLUMN `estimated_duration_minutes` INT NOT NULL DEFAULT 0', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='quotations' AND COLUMN_NAME='terms_and_conditions')=0,
  'ALTER TABLE `quotations` ADD COLUMN `terms_and_conditions` VARCHAR(3000) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;
SET @ddl = IF((SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='quotations' AND COLUMN_NAME='submitted_at')=0,
  'ALTER TABLE `quotations` ADD COLUMN `submitted_at` DATETIME(6) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

-- These five existing booking columns do not match their mapped VARCHAR
-- lengths/types. Narrow them only when every stored value fits the mapping;
-- otherwise leave the column untouched and report it in the final summary.
SET @ddl = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='bookings' AND COLUMN_NAME='booking_method' AND DATA_TYPE='varchar' AND CHARACTER_MAXIMUM_LENGTH=24)=0
  AND (SELECT COALESCE(MAX(CHAR_LENGTH(`booking_method`)),0) FROM `bookings`) <= 24,
  'ALTER TABLE `bookings` MODIFY COLUMN `booking_method` VARCHAR(24) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='bookings' AND COLUMN_NAME='address_label' AND DATA_TYPE='varchar' AND CHARACTER_MAXIMUM_LENGTH=16)=0
  AND (SELECT COALESCE(MAX(CHAR_LENGTH(`address_label`)),0) FROM `bookings`) <= 16,
  'ALTER TABLE `bookings` MODIFY COLUMN `address_label` VARCHAR(16) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='bookings' AND COLUMN_NAME='problem_title' AND DATA_TYPE='varchar' AND CHARACTER_MAXIMUM_LENGTH=160)=0
  AND (SELECT COALESCE(MAX(CHAR_LENGTH(`problem_title`)),0) FROM `bookings`) <= 160,
  'ALTER TABLE `bookings` MODIFY COLUMN `problem_title` VARCHAR(160) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='bookings' AND COLUMN_NAME='problem_description' AND DATA_TYPE='varchar' AND CHARACTER_MAXIMUM_LENGTH=2000)=0
  AND (SELECT COALESCE(MAX(CHAR_LENGTH(`problem_description`)),0) FROM `bookings`) <= 2000,
  'ALTER TABLE `bookings` MODIFY COLUMN `problem_description` VARCHAR(2000) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='bookings' AND COLUMN_NAME='special_instructions' AND DATA_TYPE='varchar' AND CHARACTER_MAXIMUM_LENGTH=1000)=0
  AND (SELECT COALESCE(MAX(CHAR_LENGTH(`special_instructions`)),0) FROM `bookings`) <= 1000,
  'ALTER TABLE `bookings` MODIFY COLUMN `special_instructions` VARCHAR(1000) NULL', 'SELECT 1');
PREPARE repair_stmt FROM @ddl; EXECUTE repair_stmt; DEALLOCATE PREPARE repair_stmt;

-- Missing entity tables.
CREATE TABLE IF NOT EXISTS `customer_addresses` (
  `id` BINARY(16) NOT NULL, `customer_id` BINARY(16) NOT NULL, `label` VARCHAR(16) NOT NULL,
  `division_id` BINARY(16) NULL, `district_id` BINARY(16) NULL, `upazila_id` BINARY(16) NULL,
  `area_id` BINARY(16) NULL, `location_id` BINARY(16) NOT NULL, `house_number` VARCHAR(120) NULL,
  `road_number` VARCHAR(120) NULL, `postal_code` VARCHAR(20) NULL, `directions` VARCHAR(400) NULL,
  `formatted_address` VARCHAR(500) NOT NULL, `is_default` TINYINT(1) NOT NULL, `created_at` DATETIME(6) NOT NULL,
  PRIMARY KEY (`id`), KEY `ix_customer_addresses_customer` (`customer_id`,`created_at`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `payment_status_history` (
  `id` BINARY(16) NOT NULL, `payment_id` BINARY(16) NOT NULL, `previous_status` VARCHAR(24) NULL,
  `new_status` VARCHAR(24) NOT NULL, `reason` VARCHAR(500) NOT NULL, `actor_id` BINARY(16) NOT NULL,
  `occurred_at` DATETIME(6) NOT NULL, PRIMARY KEY (`id`), KEY `ix_payment_history_time` (`payment_id`,`occurred_at`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `provider_booking_declines` (
  `id` BINARY(16) NOT NULL, `provider_id` BINARY(16) NOT NULL, `booking_id` BINARY(16) NOT NULL,
  `reason` VARCHAR(500) NOT NULL, `created_at` DATETIME(6) NOT NULL, PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_booking_decline` (`provider_id`,`booking_id`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `provider_job_updates` (
  `id` BINARY(16) NOT NULL, `booking_id` BINARY(16) NOT NULL, `provider_id` BINARY(16) NOT NULL,
  `type` VARCHAR(24) NOT NULL, `status` VARCHAR(32) NOT NULL, `description` VARCHAR(2000) NOT NULL,
  `proposed_amount` DECIMAL(12,2) NULL, `decision_reason` VARCHAR(500) NULL, `decided_by` BINARY(16) NULL,
  `created_at` DATETIME(6) NOT NULL, `decided_at` DATETIME(6) NULL, PRIMARY KEY (`id`),
  KEY `ix_provider_job_update_booking_time` (`booking_id`,`created_at`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `provider_public_profiles` (
  `provider_id` BINARY(16) NOT NULL, `display_name` VARCHAR(120) NULL, `photo_url` VARCHAR(1000) NULL,
  `introduction` VARCHAR(2000) NULL, `years_of_experience` INT NULL, `education_training` VARCHAR(2000) NULL,
  `booking_available` TINYINT(1) NOT NULL, `updated_at` DATETIME(6) NOT NULL, PRIMARY KEY (`provider_id`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `provider_service_capabilities` (
  `id` BINARY(16) NOT NULL, `provider_id` BINARY(16) NOT NULL, `service_id` BINARY(16) NOT NULL,
  `experience_years` INT NOT NULL, `proposed_price` DECIMAL(12,2) NULL, `enabled` TINYINT(1) NOT NULL,
  `status` VARCHAR(16) NOT NULL, `decision_reason` VARCHAR(500) NULL, `updated_at` DATETIME(6) NOT NULL,
  PRIMARY KEY (`id`), UNIQUE KEY `uk_provider_service_capability` (`provider_id`,`service_id`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `support_ticket_evidence` (
  `id` BINARY(16) NOT NULL, `ticket_id` BINARY(16) NOT NULL, `uploaded_by` BINARY(16) NOT NULL,
  `storage_key` VARCHAR(500) NOT NULL, `original_filename` VARCHAR(240) NOT NULL,
  `content_type` VARCHAR(100) NOT NULL, `size_bytes` BIGINT NOT NULL, `uploaded_at` DATETIME(6) NOT NULL,
  PRIMARY KEY (`id`), UNIQUE KEY `uk_support_evidence_storage_key` (`storage_key`),
  KEY `ix_support_evidence_ticket` (`ticket_id`,`uploaded_at`)
) ENGINE=InnoDB;

-- Missing element-collection tables owned by ProviderPublicProfile.
CREATE TABLE IF NOT EXISTS `provider_profile_languages` (
  `provider_id` BINARY(16) NOT NULL, `language_order` INT NOT NULL, `language` VARCHAR(50) NOT NULL,
  PRIMARY KEY (`provider_id`,`language_order`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `provider_profile_skills` (
  `provider_id` BINARY(16) NOT NULL, `skill_order` INT NOT NULL, `skill` VARCHAR(80) NOT NULL,
  PRIMARY KEY (`provider_id`,`skill_order`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `provider_profile_schedule` (
  `provider_id` BINARY(16) NOT NULL, `slot_order` INT NOT NULL, `day_of_week` VARCHAR(12) NOT NULL,
  `start_time` TIME NULL, `end_time` TIME NULL, `break_start` TIME NULL, `break_end` TIME NULL,
  `active` TINYINT(1) NOT NULL, PRIMARY KEY (`provider_id`,`slot_order`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `provider_profile_blocked_dates` (
  `provider_id` BINARY(16) NOT NULL, `date_order` INT NOT NULL, `blocked_date` DATE NOT NULL,
  `is_holiday` TINYINT(1) NOT NULL, `availability_note` VARCHAR(100) NULL,
  PRIMARY KEY (`provider_id`,`date_order`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `provider_profile_portfolio` (
  `provider_id` BINARY(16) NOT NULL, `item_order` INT NOT NULL, `item_id` BINARY(16) NOT NULL,
  `image_url` VARCHAR(1000) NOT NULL, `project_title` VARCHAR(120) NULL,
  `project_description` VARCHAR(1000) NULL, `service_category` VARCHAR(120) NULL,
  `completed_at` DATE NULL, `review_status` VARCHAR(16) NULL, `rejection_reason` VARCHAR(500) NULL,
  `caption` VARCHAR(180) NULL, PRIMARY KEY (`provider_id`,`item_order`)
) ENGINE=InnoDB;

-- Read-only verification summary. Expected counts: 1, 1, 1, 8, 12, 0.
SELECT 'bookings.urgent_booking' AS repaired_object, COUNT(*) AS present
FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='bookings' AND COLUMN_NAME='urgent_booking'
UNION ALL
SELECT 'support_tickets.booking_id', COUNT(*)
FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='support_tickets' AND COLUMN_NAME='booking_id'
UNION ALL
SELECT 'provider_area_availability.travel_distance_km', COUNT(*)
FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='provider_area_availability' AND COLUMN_NAME='travel_distance_km'
UNION ALL
SELECT 'quotations.missing_fields', COUNT(*)
FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='quotations'
 AND COLUMN_NAME IN ('booking_id','labor_cost','material_cost','additional_charges','work_description','estimated_duration_minutes','terms_and_conditions','submitted_at')
UNION ALL
SELECT 'required_tables_present', COUNT(*)
FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA=DATABASE()
 AND TABLE_NAME IN ('customer_addresses','payment_status_history','provider_booking_declines','provider_job_updates',
 'provider_public_profiles','provider_service_capabilities','support_ticket_evidence','provider_profile_languages',
 'provider_profile_skills','provider_profile_schedule','provider_profile_blocked_dates','provider_profile_portfolio')
UNION ALL
SELECT 'users.photo_url', COUNT(*)
FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND COLUMN_NAME='photo_url'
UNION ALL
SELECT 'booking_string_type_or_length_mismatches', COUNT(*)
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='bookings'
 AND ((COLUMN_NAME='booking_method' AND (DATA_TYPE<>'varchar' OR CHARACTER_MAXIMUM_LENGTH<>24))
   OR (COLUMN_NAME='address_label' AND (DATA_TYPE<>'varchar' OR CHARACTER_MAXIMUM_LENGTH<>16))
   OR (COLUMN_NAME='problem_title' AND (DATA_TYPE<>'varchar' OR CHARACTER_MAXIMUM_LENGTH<>160))
   OR (COLUMN_NAME='problem_description' AND (DATA_TYPE<>'varchar' OR CHARACTER_MAXIMUM_LENGTH<>2000))
   OR (COLUMN_NAME='special_instructions' AND (DATA_TYPE<>'varchar' OR CHARACTER_MAXIMUM_LENGTH<>1000)));
