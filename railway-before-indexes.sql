-- MySQL dump 10.13  Distrib 8.4.13, for Linux (x86_64)
--
-- Host: metro.proxy.rlwy.net    Database: railway
-- ------------------------------------------------------
-- Server version	9.7.4

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
SET @MYSQLDUMP_TEMP_LOG_BIN = @@SESSION.SQL_LOG_BIN;
SET @@SESSION.SQL_LOG_BIN= 0;

--
-- GTID state at the beginning of the backup 
--

SET @@GLOBAL.GTID_PURGED=/*!80000 '+'*/ '';

--
-- Table structure for table `access_role_permissions`
--

DROP TABLE IF EXISTS `access_role_permissions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `access_role_permissions` (
  `role_id` binary(16) NOT NULL,
  `permission` enum('AUDIT_VIEW','BOOKING_MANAGE','BOOKING_VIEW','COMMISSION_MANAGE','CUSTOMER_VIEW','DISPUTE_MANAGE','DISPUTE_VIEW','LOCATION_MANAGE','NOTIFICATION_MANAGE','PAYMENT_RECONCILE','PAYMENT_VIEW','PAYOUT_APPROVE','PAYOUT_VIEW','PRICE_UPDATE','PROMOTION_MANAGE','PROVIDER_MANAGE','PROVIDER_VERIFY','PROVIDER_VIEW','QUOTATION_MANAGE','QUOTATION_VIEW','REFUND_APPROVE','REFUND_VIEW','REPORT_VIEW','REVIEW_MANAGE','SERVICE_AREA_MANAGE','SERVICE_CREATE','SERVICE_UPDATE','SERVICE_VIEW','SUPPORT_MANAGE','SYSTEM_SETTINGS_MANAGE','USER_UPDATE','USER_VIEW','WARRANTY_MANAGE') NOT NULL,
  PRIMARY KEY (`role_id`,`permission`),
  CONSTRAINT `FKg6stncmpq7k321it65etrlvvk` FOREIGN KEY (`role_id`) REFERENCES `access_roles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `access_role_permissions`
--

LOCK TABLES `access_role_permissions` WRITE;
/*!40000 ALTER TABLE `access_role_permissions` DISABLE KEYS */;
/*!40000 ALTER TABLE `access_role_permissions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `access_roles`
--

DROP TABLE IF EXISTS `access_roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `access_roles` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `name` varchar(80) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_access_roles_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `access_roles`
--

LOCK TABLES `access_roles` WRITE;
/*!40000 ALTER TABLE `access_roles` DISABLE KEYS */;
/*!40000 ALTER TABLE `access_roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_audit_logs`
--

DROP TABLE IF EXISTS `admin_audit_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_audit_logs` (
  `id` binary(16) NOT NULL,
  `actor_id` binary(16) NOT NULL,
  `action_type` varchar(80) NOT NULL,
  `entity_type` varchar(80) NOT NULL,
  `entity_id` varchar(64) NOT NULL,
  `previous_value` varchar(2000) DEFAULT NULL,
  `new_value` varchar(2000) DEFAULT NULL,
  `remote_address` varchar(64) DEFAULT NULL,
  `occurred_at` timestamp(6) NOT NULL,
  `actor_role` varchar(32) DEFAULT NULL,
  `user_agent` varchar(300) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_admin_audit_actor_time` (`actor_id`,`occurred_at`),
  KEY `ix_admin_audit_entity_time` (`entity_type`,`entity_id`,`occurred_at`),
  KEY `ix_admin_audit_role_time` (`actor_role`,`occurred_at`),
  KEY `ix_admin_audit_action_time` (`action_type`,`occurred_at`),
  CONSTRAINT `fk_admin_audit_actor` FOREIGN KEY (`actor_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_audit_logs`
--

LOCK TABLES `admin_audit_logs` WRITE;
/*!40000 ALTER TABLE `admin_audit_logs` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_audit_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `announcement_channels`
--

DROP TABLE IF EXISTS `announcement_channels`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `announcement_channels` (
  `announcement_id` binary(16) NOT NULL,
  `channel` enum('EMAIL','IN_APP','SMS') NOT NULL,
  PRIMARY KEY (`announcement_id`,`channel`),
  CONSTRAINT `FKi9hxdbrbbw2nn3pkom7mklsd1` FOREIGN KEY (`announcement_id`) REFERENCES `platform_announcements` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `announcement_channels`
--

LOCK TABLES `announcement_channels` WRITE;
/*!40000 ALTER TABLE `announcement_channels` DISABLE KEYS */;
/*!40000 ALTER TABLE `announcement_channels` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `booking_admin_notes`
--

DROP TABLE IF EXISTS `booking_admin_notes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_admin_notes` (
  `id` binary(16) NOT NULL,
  `author_id` binary(16) NOT NULL,
  `booking_id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `note` varchar(2000) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_booking_notes_booking_time` (`booking_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_admin_notes`
--

LOCK TABLES `booking_admin_notes` WRITE;
/*!40000 ALTER TABLE `booking_admin_notes` DISABLE KEYS */;
/*!40000 ALTER TABLE `booking_admin_notes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `booking_evidence`
--

DROP TABLE IF EXISTS `booking_evidence`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_evidence` (
  `id` binary(16) NOT NULL,
  `booking_id` binary(16) NOT NULL,
  `content_type` varchar(100) NOT NULL,
  `original_filename` varchar(240) NOT NULL,
  `size_bytes` bigint NOT NULL,
  `stage` enum('AFTER_SERVICE','BEFORE_SERVICE') NOT NULL,
  `storage_key` varchar(500) NOT NULL,
  `uploaded_at` datetime(6) NOT NULL,
  `uploaded_by` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_booking_evidence_key` (`storage_key`),
  KEY `ix_booking_evidence_booking_stage` (`booking_id`,`stage`,`uploaded_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_evidence`
--

LOCK TABLES `booking_evidence` WRITE;
/*!40000 ALTER TABLE `booking_evidence` DISABLE KEYS */;
/*!40000 ALTER TABLE `booking_evidence` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `booking_status_history`
--

DROP TABLE IF EXISTS `booking_status_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `booking_status_history` (
  `id` binary(16) NOT NULL,
  `booking_id` binary(16) NOT NULL,
  `changed_by` binary(16) NOT NULL,
  `new_status` enum('ACTIVE','ARRIVED','CANCELLED','CLOSED','COMPLETED','CONFIRMED','CUSTOMER_CONFIRMED','DISPUTED','EXPIRED','IN_PROGRESS','PENDING','PROVIDER_ASSIGNED','PROVIDER_ON_THE_WAY','REJECTED') NOT NULL,
  `occurred_at` datetime(6) NOT NULL,
  `previous_status` enum('ACTIVE','ARRIVED','CANCELLED','CLOSED','COMPLETED','CONFIRMED','CUSTOMER_CONFIRMED','DISPUTED','EXPIRED','IN_PROGRESS','PENDING','PROVIDER_ASSIGNED','PROVIDER_ON_THE_WAY','REJECTED') DEFAULT NULL,
  `reason` varchar(500) NOT NULL,
  `source` varchar(32) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_booking_history_booking_time` (`booking_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `booking_status_history`
--

LOCK TABLES `booking_status_history` WRITE;
/*!40000 ALTER TABLE `booking_status_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `booking_status_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bookings`
--

DROP TABLE IF EXISTS `bookings`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bookings` (
  `id` binary(16) NOT NULL,
  `booking_reference` varchar(32) NOT NULL,
  `booking_value` decimal(12,2) NOT NULL,
  `cancellation_reason` varchar(500) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `dispute_summary` varchar(1000) DEFAULT NULL,
  `location_id` binary(16) NOT NULL,
  `provider_id` binary(16) DEFAULT NULL,
  `scheduled_at` datetime(6) NOT NULL,
  `service_address` varchar(500) NOT NULL,
  `service_id` binary(16) NOT NULL,
  `status` enum('ACTIVE','ARRIVED','CANCELLED','CLOSED','COMPLETED','CONFIRMED','CUSTOMER_CONFIRMED','DISPUTED','EXPIRED','IN_PROGRESS','PENDING','PROVIDER_ASSIGNED','PROVIDER_ON_THE_WAY','REJECTED') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `additional_fee` decimal(12,2) NOT NULL DEFAULT '0.00',
  `address_label` varchar(16) DEFAULT NULL,
  `alternative_scheduled_at` datetime(6) DEFAULT NULL,
  `booking_method` varchar(24) DEFAULT NULL,
  `problem_description` varchar(2000) DEFAULT NULL,
  `problem_title` varchar(160) DEFAULT NULL,
  `request_expires_at` datetime(6) DEFAULT NULL,
  `special_instructions` varchar(1000) DEFAULT NULL,
  `urgent_booking` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `ix_bookings_reference` (`booking_reference`),
  KEY `ix_bookings_status_schedule` (`status`,`scheduled_at`),
  KEY `ix_bookings_location_schedule` (`location_id`,`scheduled_at`),
  KEY `ix_bookings_service_schedule` (`service_id`,`scheduled_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bookings`
--

LOCK TABLES `bookings` WRITE;
/*!40000 ALTER TABLE `bookings` DISABLE KEYS */;
/*!40000 ALTER TABLE `bookings` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `commission_ledger`
--

DROP TABLE IF EXISTS `commission_ledger`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `commission_ledger` (
  `id` binary(16) NOT NULL,
  `booking_id` binary(16) DEFAULT NULL,
  `commission_amount` decimal(12,2) NOT NULL,
  `commission_rate` decimal(6,3) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `gross_amount` decimal(12,2) NOT NULL,
  `payment_id` binary(16) NOT NULL,
  `provider_earnings` decimal(12,2) NOT NULL,
  `provider_id` binary(16) NOT NULL,
  `recorded_at` datetime(6) NOT NULL,
  `rule_id` binary(16) NOT NULL,
  `service_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_commission_payment` (`payment_id`),
  KEY `ix_commission_recorded` (`recorded_at`),
  KEY `ix_commission_provider_recorded` (`provider_id`,`recorded_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `commission_ledger`
--

LOCK TABLES `commission_ledger` WRITE;
/*!40000 ALTER TABLE `commission_ledger` DISABLE KEYS */;
/*!40000 ALTER TABLE `commission_ledger` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `commission_rules`
--

DROP TABLE IF EXISTS `commission_rules`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `commission_rules` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` binary(16) NOT NULL,
  `effective_from` date NOT NULL,
  `rate_percent` decimal(6,3) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `scope` enum('PLATFORM','PROVIDER','SERVICE') NOT NULL,
  `scope_target_id` binary(16) DEFAULT NULL,
  `scope_target_key` varchar(40) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_commission_scope_version` (`scope`,`scope_target_key`,`effective_from`),
  KEY `ix_commission_rule_lookup` (`scope`,`scope_target_id`,`effective_from`),
  KEY `ix_commission_rule_effective` (`effective_from`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `commission_rules`
--

LOCK TABLES `commission_rules` WRITE;
/*!40000 ALTER TABLE `commission_rules` DISABLE KEYS */;
/*!40000 ALTER TABLE `commission_rules` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `customer_addresses`
--

DROP TABLE IF EXISTS `customer_addresses`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `customer_addresses` (
  `id` binary(16) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `label` varchar(16) NOT NULL,
  `division_id` binary(16) DEFAULT NULL,
  `district_id` binary(16) DEFAULT NULL,
  `upazila_id` binary(16) DEFAULT NULL,
  `area_id` binary(16) DEFAULT NULL,
  `location_id` binary(16) NOT NULL,
  `house_number` varchar(120) DEFAULT NULL,
  `road_number` varchar(120) DEFAULT NULL,
  `postal_code` varchar(20) DEFAULT NULL,
  `directions` varchar(400) DEFAULT NULL,
  `formatted_address` varchar(500) NOT NULL,
  `is_default` tinyint(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_customer_addresses_customer` (`customer_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `customer_addresses`
--

LOCK TABLES `customer_addresses` WRITE;
/*!40000 ALTER TABLE `customer_addresses` DISABLE KEYS */;
/*!40000 ALTER TABLE `customer_addresses` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `customer_reviews`
--

DROP TABLE IF EXISTS `customer_reviews`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `customer_reviews` (
  `id` binary(16) NOT NULL,
  `body` varchar(3000) NOT NULL,
  `booking_id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `moderation_reason` varchar(500) DEFAULT NULL,
  `policy_reference` varchar(100) DEFAULT NULL,
  `provider_id` binary(16) NOT NULL,
  `rating` int NOT NULL,
  `service_id` binary(16) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `visibility` enum('HIDDEN','PUBLISHED') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_booking_customer` (`booking_id`,`customer_id`),
  KEY `ix_review_provider_created` (`provider_id`,`created_at`),
  KEY `ix_review_customer_created` (`customer_id`,`created_at`),
  KEY `ix_review_visibility_created` (`visibility`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `customer_reviews`
--

LOCK TABLES `customer_reviews` WRITE;
/*!40000 ALTER TABLE `customer_reviews` DISABLE KEYS */;
/*!40000 ALTER TABLE `customer_reviews` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `dispute_cases`
--

DROP TABLE IF EXISTS `dispute_cases`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `dispute_cases` (
  `id` binary(16) NOT NULL,
  `assigned_handler_id` binary(16) DEFAULT NULL,
  `booking_id` binary(16) NOT NULL,
  `case_reference` varchar(32) NOT NULL,
  `category` varchar(80) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `decision_reason` varchar(1500) DEFAULT NULL,
  `description` varchar(2000) NOT NULL,
  `final_decision` enum('CUSTOMER_FAVOR','NO_VIOLATION','PARTIAL_RESOLUTION','PROVIDER_FAVOR') DEFAULT NULL,
  `case_kind` enum('BOOKING_DISPUTE','COMPLAINT') NOT NULL,
  `opened_by` binary(16) NOT NULL,
  `provider_id` binary(16) DEFAULT NULL,
  `resolved_at` datetime(6) DEFAULT NULL,
  `resolved_by` binary(16) DEFAULT NULL,
  `status` enum('AWAITING_EVIDENCE','CLOSED','OPEN','RESOLVED','UNDER_REVIEW') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKskbm95tvu7h2836vtqqp9dnfx` (`case_reference`),
  KEY `ix_dispute_status_created` (`status`,`created_at`),
  KEY `ix_dispute_booking` (`booking_id`),
  KEY `ix_dispute_handler` (`assigned_handler_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `dispute_cases`
--

LOCK TABLES `dispute_cases` WRITE;
/*!40000 ALTER TABLE `dispute_cases` DISABLE KEYS */;
/*!40000 ALTER TABLE `dispute_cases` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `dispute_evidence`
--

DROP TABLE IF EXISTS `dispute_evidence`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `dispute_evidence` (
  `id` binary(16) NOT NULL,
  `content_type` varchar(100) NOT NULL,
  `dispute_id` binary(16) NOT NULL,
  `original_filename` varchar(180) NOT NULL,
  `size_bytes` bigint NOT NULL,
  `storage_key` varchar(500) NOT NULL,
  `uploaded_at` datetime(6) NOT NULL,
  `uploaded_by` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dispute_evidence_storage_key` (`storage_key`),
  KEY `ix_dispute_evidence_case_time` (`dispute_id`,`uploaded_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `dispute_evidence`
--

LOCK TABLES `dispute_evidence` WRITE;
/*!40000 ALTER TABLE `dispute_evidence` DISABLE KEYS */;
/*!40000 ALTER TABLE `dispute_evidence` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `dispute_history`
--

DROP TABLE IF EXISTS `dispute_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `dispute_history` (
  `id` binary(16) NOT NULL,
  `actor_id` binary(16) NOT NULL,
  `dispute_id` binary(16) NOT NULL,
  `event_type` varchar(32) NOT NULL,
  `new_value` varchar(120) DEFAULT NULL,
  `occurred_at` datetime(6) NOT NULL,
  `previous_value` varchar(80) DEFAULT NULL,
  `reason` varchar(1500) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_dispute_history_case_time` (`dispute_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `dispute_history`
--

LOCK TABLES `dispute_history` WRITE;
/*!40000 ALTER TABLE `dispute_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `dispute_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `dispute_refund_authorizations`
--

DROP TABLE IF EXISTS `dispute_refund_authorizations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `dispute_refund_authorizations` (
  `id` binary(16) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `authorized_at` datetime(6) NOT NULL,
  `authorized_by` binary(16) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `dispute_id` binary(16) NOT NULL,
  `payment_id` binary(16) NOT NULL,
  `reason` varchar(1000) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dispute_refund_authorization_case` (`dispute_id`),
  KEY `ix_dispute_refund_authorization_payment` (`payment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `dispute_refund_authorizations`
--

LOCK TABLES `dispute_refund_authorizations` WRITE;
/*!40000 ALTER TABLE `dispute_refund_authorizations` DISABLE KEYS */;
/*!40000 ALTER TABLE `dispute_refund_authorizations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flyway_schema_history`
--

DROP TABLE IF EXISTS `flyway_schema_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flyway_schema_history` (
  `installed_rank` int NOT NULL,
  `version` varchar(50) DEFAULT NULL,
  `description` varchar(200) NOT NULL,
  `type` varchar(20) NOT NULL,
  `script` varchar(1000) NOT NULL,
  `checksum` int DEFAULT NULL,
  `installed_by` varchar(100) NOT NULL,
  `installed_on` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `execution_time` int NOT NULL,
  `success` tinyint(1) NOT NULL,
  PRIMARY KEY (`installed_rank`),
  KEY `flyway_schema_history_s_idx` (`success`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flyway_schema_history`
--

LOCK TABLES `flyway_schema_history` WRITE;
/*!40000 ALTER TABLE `flyway_schema_history` DISABLE KEYS */;
INSERT INTO `flyway_schema_history` VALUES (1,'1','create users','SQL','V1__create_users.sql',-1764416391,'bashabondhu','2026-12-23 10:08:09',28,1),(2,'2','create services','SQL','V2__create_services.sql',1856570955,'bashabondhu','2026-12-23 10:08:09',46,1),(3,'3','create admin audit logs','SQL','V3__create_admin_audit_logs.sql',-2137863264,'bashabondhu','2026-12-23 10:08:09',50,1);
/*!40000 ALTER TABLE `flyway_schema_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `locations`
--

DROP TABLE IF EXISTS `locations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `locations` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `code` varchar(40) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `level` enum('AREA_LOCALITY','COUNTRY','DISTRICT','DIVISION','UNION_WARD','UPAZILA_THANA') NOT NULL,
  `name` varchar(120) NOT NULL,
  `parent_id` binary(16) DEFAULT NULL,
  `regional_operator_id` binary(16) DEFAULT NULL,
  `service_available` bit(1) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_locations_parent_code` (`parent_id`,`code`),
  KEY `ix_locations_parent_active_name` (`parent_id`,`active`,`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `locations`
--

LOCK TABLES `locations` WRITE;
/*!40000 ALTER TABLE `locations` DISABLE KEYS */;
INSERT INTO `locations` VALUES (_binary '\’Âø®îG@Ω0¸+ë¢qå',_binary '','natore','2026-12-24 20:21:33.197256','DISTRICT','Natore',_binary 'oØ{;*FåiyEB=Ö¢',NULL,_binary '\0','2026-12-24 20:21:33.197256'),(_binary 'è\–¯\‘CF5¢,\Õ©\Ë1',_binary '','kurigram','2026-12-24 20:21:33.295267','DISTRICT','Kurigram',_binary '~DcC5\ @∆Ç[~ É2H]',NULL,_binary '\0','2026-12-24 20:21:33.295267'),(_binary '¢∏’é•FD¥ﬂòù\ı÷Çì',_binary '','gaibandha','2026-12-24 20:21:33.291389','DISTRICT','Gaibandha',_binary '~DcC5\ @∆Ç[~ É2H]',NULL,_binary '\0','2026-12-24 20:21:33.291389'),(_binary '\Á6‘ü§Bf†\ı1F£õWF',_binary '','rajshahi','2026-12-24 20:21:33.208007','DISTRICT','Rajshahi',_binary 'oØ{;*FåiyEB=Ö¢',NULL,_binary '\0','2026-12-24 20:21:33.208007'),(_binary '	≥(∞m†N-á4ü\È\‚ËÖ∑',_binary '','bagerhat','2026-12-24 20:21:33.218333','DISTRICT','Bagerhat',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.218333'),(_binary 'oØ{;*FåiyEB=Ö¢',_binary '','BD-RAJ','2026-12-24 20:21:33.177565','DIVISION','Rajshahi',_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',NULL,_binary '\0','2026-12-24 20:21:33.177565'),(_binary ' )üi\rDáÇÆ\ÎKbÆ$',_binary '','BD-MYM','2026-12-24 20:21:33.313746','DIVISION','Mymensingh',_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',NULL,_binary '\0','2026-12-24 20:21:33.313746'),(_binary '$ÉÇn\˜VJüç/>>\≈Ax¥',_binary '','meherpur','2026-12-24 20:21:33.242414','DISTRICT','Meherpur',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.242414'),(_binary '%§ö≥>@Láü´(\ÿ\‚7',_binary '','narsingdi','2026-12-24 20:21:33.114265','DISTRICT','Narsingdi',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.114265'),(_binary '.Nò\rì\‚I·§à~∂õä\◊;',_binary '','munshiganj','2026-12-24 20:21:33.105527','DISTRICT','Munshiganj',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.105527'),(_binary '28=b\⁄I©b\ÌD&B´\⁄',_binary '','jhenaidah','2026-12-24 20:21:33.228163','DISTRICT','Jhenaidah',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.228163'),(_binary '3\„Wã Mœå\Á\»R\œe`',_binary '','netrokona','2026-12-24 20:21:33.320410','DISTRICT','Netrokona',_binary ' )üi\rDáÇÆ\ÎKbÆ$',NULL,_binary '\0','2026-12-24 20:21:33.320410'),(_binary '4∏2\›)\nM Üõ:∞]¸÷ù',_binary '','rangamati','2026-12-24 20:21:33.173475','DISTRICT','Rangamati',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.173475'),(_binary ';¸\∆76B\‰å\Ó¥j!èU\'',_binary '','barguna','2026-12-24 20:21:33.254858','DISTRICT','Barguna',_binary 'e\Ò±VU¡H*æxw\‘\ﬂz',NULL,_binary '\0','2026-12-24 20:21:33.254858'),(_binary '<àä˝\»\≈DÄÇßk~¢\ ',_binary '','dinajpur','2026-12-24 20:21:33.288450','DISTRICT','Dinajpur',_binary '~DcC5\ @∆Ç[~ É2H]',NULL,_binary '\0','2026-12-24 20:21:33.288450'),(_binary '>\‰\Î?7K1êf{Ä©\“\Ì%',_binary '','panchagarh','2026-12-24 20:21:33.305487','DISTRICT','Panchagarh',_binary '~DcC5\ @∆Ç[~ É2H]',NULL,_binary '\0','2026-12-24 20:21:33.305487'),(_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',_binary '','BD-CTG','2026-12-24 20:21:33.130545','DIVISION','Chattogram',_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',NULL,_binary '\0','2026-12-24 20:21:33.130545'),(_binary 'Eµ%∑o]Khíπ)G*\›d',_binary '','khagrachhari','2026-12-24 20:21:33.160623','DISTRICT','Khagrachhari',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.160623'),(_binary 'E\≈\'änFr∑≥\ı\Á\‰f\„µ',_binary '','pirojpur','2026-12-24 20:21:33.268972','DISTRICT','Pirojpur',_binary 'e\Ò±VU¡H*æxw\‘\ﬂz',NULL,_binary '\0','2026-12-24 20:21:33.268972'),(_binary 'J4\0W\…\‹G\Zßê\Á\r2\–N>',_binary '','naogaon','2026-12-24 20:21:33.193502','DISTRICT','Naogaon',_binary 'oØ{;*FåiyEB=Ö¢',NULL,_binary '\0','2026-12-24 20:21:33.193502'),(_binary 'Ok#\„ÇBﬂΩ7±µ¿\»',_binary '','rangpur','2026-12-24 20:21:33.308183','DISTRICT','Rangpur',_binary '~DcC5\ @∆Ç[~ É2H]',NULL,_binary '\0','2026-12-24 20:21:33.308183'),(_binary 'Q/§\ﬁ4*BÜb<ØD\Ú[ú',_binary '','noakhali','2026-12-24 20:21:33.168901','DISTRICT','Noakhali',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.168901'),(_binary 'R?\‘åN\ÎâúøèZÇ',_binary '','jashore','2026-12-24 20:21:33.224738','DISTRICT','Jashore',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.224738'),(_binary 'S+\À0XrE‰¥¥-îäîªS',_binary '','cox-s-bazar','2026-12-24 20:21:33.149427','DISTRICT','Cox\'s Bazar',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.149427'),(_binary 'W™\Ÿ\«Oß@!ªÁ©é≤S\Ÿ\€',_binary '','sherpur','2026-12-24 20:21:33.322513','DISTRICT','Sherpur',_binary ' )üi\rDáÇÆ\ÎKbÆ$',NULL,_binary '\0','2026-12-24 20:21:33.322513'),(_binary 'Zøómß\ZC∞«µ\˜;]	',_binary '','tangail','2026-12-24 20:21:33.126301','DISTRICT','Tangail',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.126301'),(_binary '\\Fö(LL ¨æcNG:2',_binary '','magura','2026-12-24 20:21:33.239095','DISTRICT','Magura',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.239095'),(_binary 'e\Ò±VU¡H*æxw\‘\ﬂz',_binary '','BD-BAR','2026-12-24 20:21:33.251828','DIVISION','Barishal',_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',NULL,_binary '\0','2026-12-24 20:21:33.251828'),(_binary 'lA\ÊSäC\ÒñÖ\€\„∑F\∆\Ú',_binary '','narayanganj','2026-12-24 20:21:33.109472','DISTRICT','Narayanganj',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.109472'),(_binary 'te`w\ÿFüî\Íª202\Z~',_binary '','BD-SYL','2026-12-24 20:21:33.271505','DIVISION','Sylhet',_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',NULL,_binary '\0','2026-12-24 20:21:33.271505'),(_binary 'tœ±∫\ÒìN!®P\Î+Åær',_binary '','chandpur','2026-12-24 20:21:33.142409','DISTRICT','Chandpur',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.142409'),(_binary 'x˛\¬Njî\Ò≤%*æY',_binary '','sirajganj','2026-12-24 20:21:33.211708','DISTRICT','Sirajganj',_binary 'oØ{;*FåiyEB=Ö¢',NULL,_binary '\0','2026-12-24 20:21:33.211708'),(_binary 'z8de˘JûEå[\ﬁ,\n',_binary '','shariatpur','2026-12-24 20:21:33.122052','DISTRICT','Shariatpur',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.122052'),(_binary '~DcC5\ @∆Ç[~ É2H]',_binary '','BD-RNG','2026-12-24 20:21:33.286087','DIVISION','Rangpur',_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',NULL,_binary '\0','2026-12-24 20:21:33.286087'),(_binary 'Ç6~u1Atêfq.B?',_binary '','thakurgaon','2026-12-24 20:21:33.311183','DISTRICT','Thakurgaon',_binary '~DcC5\ @∆Ç[~ É2H]',NULL,_binary '\0','2026-12-24 20:21:33.311183'),(_binary 'çäô\\Î)K¢π<+c2h\"≤',_binary '','joypurhat','2026-12-24 20:21:33.189475','DISTRICT','Joypurhat',_binary 'oØ{;*FåiyEB=Ö¢',NULL,_binary '\0','2026-12-24 20:21:33.189475'),(_binary 'éá6ãm∂OΩ£`^D\rT∂˙',_binary '','sunamganj','2026-12-24 20:21:33.281207','DISTRICT','Sunamganj',_binary 'te`w\ÿFüî\Íª202\Z~',NULL,_binary '\0','2026-12-24 20:21:33.281207'),(_binary 'ï\÷\Û$å\ÎAlº\Ê0è\Z≠\œ',_binary '','brahmanbaria','2026-12-24 20:21:33.138738','DISTRICT','Brahmanbaria',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.138738'),(_binary 'ó\«B;Níµ\À-éb{]',_binary '','gopalganj','2026-12-24 20:21:33.090169','DISTRICT','Gopalganj',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.090169'),(_binary 'õ0\r®x\\IÀùd\ﬁ.pvµ',_binary '','faridpur','2026-12-24 20:21:33.081006','DISTRICT','Faridpur',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.081006'),(_binary 'ù[æi™\◊C\r∫æ\‰\‘H8™',_binary '','sylhet','2026-12-24 20:21:33.283759','DISTRICT','Sylhet',_binary 'te`w\ÿFüî\Íª202\Z~',NULL,_binary '\0','2026-12-24 20:21:33.283759'),(_binary '®ncZ\ÍTD£®j\√](\’',_binary '','rajbari','2026-12-24 20:21:33.118255','DISTRICT','Rajbari',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.118255'),(_binary 'Ø2√åg\…@û\›Œë•Âäç',_binary '','habiganj','2026-12-24 20:21:33.274147','DISTRICT','Habiganj',_binary 'te`w\ÿFüî\Íª202\Z~',NULL,_binary '\0','2026-12-24 20:21:33.274147'),(_binary '∞pp\Ê%bG¯ù®∞’ì≥Nï',_binary '','cumilla','2026-12-24 20:21:33.153695','DISTRICT','Cumilla',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.153695'),(_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',_binary '','BD-DHA','2026-12-24 20:21:33.073194','DIVISION','Dhaka',_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',NULL,_binary '\0','2026-12-24 20:21:33.073194'),(_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',_binary '','BD-KHU','2026-12-24 20:21:33.215048','DIVISION','Khulna',_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',NULL,_binary '\0','2026-12-24 20:21:33.215048'),(_binary 'µ>¨Ç∂A®æ[$^	ó\"',_binary '','khulna','2026-12-24 20:21:33.231805','DISTRICT','Khulna',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.231805'),(_binary 'µ\'g\ZxcGï∑M˛ \·ú',_binary '','manikganj','2026-12-24 20:21:33.101805','DISTRICT','Manikganj',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.101805'),(_binary 'πù\‡\ﬁ\‡\'Hz¢\–\ÙîIóS5',_binary '','pabna','2026-12-24 20:21:33.204288','DISTRICT','Pabna',_binary 'oØ{;*FåiyEB=Ö¢',NULL,_binary '\0','2026-12-24 20:21:33.204288'),(_binary 'π\Î¥\÷5\ıB´ïX^¥WC>',_binary '','dhaka','2026-12-24 20:21:33.077488','DISTRICT','Dhaka',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.077488'),(_binary '∫<ªbµND\ˆ´˚ \È& ç',_binary '','barishal','2026-12-24 20:21:33.257599','DISTRICT','Barishal',_binary 'e\Ò±VU¡H*æxw\‘\ﬂz',NULL,_binary '\0','2026-12-24 20:21:33.257599'),(_binary 'ªæ\"wÑBeÜ\‚ˇ\ (\Êin',_binary '','lalmonirhat','2026-12-24 20:21:33.299075','DISTRICT','Lalmonirhat',_binary '~DcC5\ @∆Ç[~ É2H]',NULL,_binary '\0','2026-12-24 20:21:33.299075'),(_binary 'æBòØ>ñHÖ∞ò§\\W\"y',_binary '','mymensingh','2026-12-24 20:21:33.318363','DISTRICT','Mymensingh',_binary ' )üi\rDáÇÆ\ÎKbÆ$',NULL,_binary '\0','2026-12-24 20:21:33.318363'),(_binary 'ø(´g	N\ÒÑ\Ïx¸ÇÄ~',_binary '','lakshmipur','2026-12-24 20:21:33.164244','DISTRICT','Lakshmipur',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.164244'),(_binary '\∆>Ñ\ÎO`é@_&/8Q',_binary '','kushtia','2026-12-24 20:21:33.235425','DISTRICT','Kushtia',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.235425'),(_binary '\…Ö¢\ﬂHIåÖ\ﬁo˘°:',_binary '','chapai-nawabganj','2026-12-24 20:21:33.201076','DISTRICT','Chapai Nawabganj',_binary 'oØ{;*FåiyEB=Ö¢',NULL,_binary '\0','2026-12-24 20:21:33.201076'),(_binary '…Å\◊\nê˝BV£q\¬õ\…nS',_binary '','narail','2026-12-24 20:21:33.245860','DISTRICT','Narail',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.245860'),(_binary 'œ©äa¶Fªî\»\Ùvng¢',_binary '','madaripur','2026-12-24 20:21:33.097590','DISTRICT','Madaripur',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.097590'),(_binary '\ÿ\ÉöB\‚®\”\r\÷hIL',_binary '','bandarban','2026-12-24 20:21:33.135052','DISTRICT','Bandarban',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.135052'),(_binary 'ŸàW∂\≈2BgÖb⁄Çê≥\0',_binary '','moulvibazar','2026-12-24 20:21:33.277697','DISTRICT','Moulvibazar',_binary 'te`w\ÿFüî\Íª202\Z~',NULL,_binary '\0','2026-12-24 20:21:33.277697'),(_binary '\⁄eJä˝\»G°óò%„¨ä\Ù',_binary '','patuakhali','2026-12-24 20:21:33.266443','DISTRICT','Patuakhali',_binary 'e\Ò±VU¡H*æxw\‘\ﬂz',NULL,_binary '\0','2026-12-24 20:21:33.266443'),(_binary '\‹ªVmM•óç©˛\„\Ê\Ú|',_binary '','feni','2026-12-24 20:21:33.156996','DISTRICT','Feni',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.156996'),(_binary '\ﬁw\“\ÀntB÷Ω\˜\€\0õ\0%s',_binary '','nilphamari','2026-12-24 20:21:33.302740','DISTRICT','Nilphamari',_binary '~DcC5\ @∆Ç[~ É2H]',NULL,_binary '\0','2026-12-24 20:21:33.302740'),(_binary '\‰\ZO\¬]K‚ß®	õ°Ωt',_binary '','BD','2026-12-24 20:21:33.046603','COUNTRY','Bangladesh',NULL,NULL,_binary '\0','2026-12-24 20:21:33.046603'),(_binary '\Ë{5XE$Ω>®\0\¬!ßJ',_binary '','satkhira','2026-12-24 20:21:33.249143','DISTRICT','Satkhira',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.249143'),(_binary '\ËB\Ò\Ì\ÌOéé`ï`\\5¶',_binary '','chuadanga','2026-12-24 20:21:33.221474','DISTRICT','Chuadanga',_binary '≥qP\‚\¬GÇì\ﬂ¿êj\«L',NULL,_binary '\0','2026-12-24 20:21:33.221474'),(_binary '\Ï[\Î~\r@°ã∂\œJBi',_binary '','bogura','2026-12-24 20:21:33.184679','DISTRICT','Bogura',_binary 'oØ{;*FåiyEB=Ö¢',NULL,_binary '\0','2026-12-24 20:21:33.184679'),(_binary '\Óµ41OJ$èÅ™\nyó\¬',_binary '','jamalpur','2026-12-24 20:21:33.316131','DISTRICT','Jamalpur',_binary ' )üi\rDáÇÆ\ÎKbÆ$',NULL,_binary '\0','2026-12-24 20:21:33.316131'),(_binary '\Û¥4\È\˜1@Yì˙V1bÇaW',_binary '','bhola','2026-12-24 20:21:33.260326','DISTRICT','Bhola',_binary 'e\Ò±VU¡H*æxw\‘\ﬂz',NULL,_binary '\0','2026-12-24 20:21:33.260326'),(_binary '\Ù∏#ˇ•VDz®\Œ€ñYèl\ ',_binary '','gazipur','2026-12-24 20:21:33.086347','DISTRICT','Gazipur',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.086347'),(_binary '˘ÅNmöIOóÉ\ˆóõ\Á©:',_binary '','chattogram','2026-12-24 20:21:33.145626','DISTRICT','Chattogram',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,_binary '\0','2026-12-24 20:21:33.145626'),(_binary '˝?°\Õl@¥\⁄+àkªø',_binary '','kishoreganj','2026-12-24 20:21:33.093993','DISTRICT','Kishoreganj',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,_binary '\0','2026-12-24 20:21:33.093993'),(_binary '˝fB{\‘KE\ÚñETm∞Jù',_binary '','jhalokati','2026-12-24 20:21:33.263356','DISTRICT','Jhalokati',_binary 'e\Ò±VU¡H*æxw\‘\ﬂz',NULL,_binary '\0','2026-12-24 20:21:33.263356');
/*!40000 ALTER TABLE `locations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `manager_category_assignments`
--

DROP TABLE IF EXISTS `manager_category_assignments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `manager_category_assignments` (
  `manager_id` binary(16) NOT NULL,
  `category_slug` varchar(80) NOT NULL,
  PRIMARY KEY (`manager_id`,`category_slug`),
  CONSTRAINT `FKphjaw819xkljt1ujlyikr7785` FOREIGN KEY (`manager_id`) REFERENCES `manager_profiles` (`manager_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `manager_category_assignments`
--

LOCK TABLES `manager_category_assignments` WRITE;
/*!40000 ALTER TABLE `manager_category_assignments` DISABLE KEYS */;
/*!40000 ALTER TABLE `manager_category_assignments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `manager_permissions`
--

DROP TABLE IF EXISTS `manager_permissions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `manager_permissions` (
  `manager_id` binary(16) NOT NULL,
  `permission_code` enum('BOOKINGS_MANAGE','BOOKINGS_VIEW','COMPLAINTS_MANAGE','CUSTOMERS_VIEW','PROVIDERS_VIEW','QUOTATIONS_REVIEW','REPORTS_VIEW') NOT NULL,
  PRIMARY KEY (`manager_id`,`permission_code`),
  CONSTRAINT `FK984u6y2ul8r4ioh5nls9s9vit` FOREIGN KEY (`manager_id`) REFERENCES `manager_profiles` (`manager_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `manager_permissions`
--

LOCK TABLES `manager_permissions` WRITE;
/*!40000 ALTER TABLE `manager_permissions` DISABLE KEYS */;
/*!40000 ALTER TABLE `manager_permissions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `manager_profiles`
--

DROP TABLE IF EXISTS `manager_profiles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `manager_profiles` (
  `manager_id` binary(16) NOT NULL,
  PRIMARY KEY (`manager_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `manager_profiles`
--

LOCK TABLES `manager_profiles` WRITE;
/*!40000 ALTER TABLE `manager_profiles` DISABLE KEYS */;
/*!40000 ALTER TABLE `manager_profiles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `manager_region_assignments`
--

DROP TABLE IF EXISTS `manager_region_assignments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `manager_region_assignments` (
  `manager_id` binary(16) NOT NULL,
  `region_code` varchar(32) NOT NULL,
  PRIMARY KEY (`manager_id`,`region_code`),
  CONSTRAINT `FKiaf1sjlyaotbe3lvaksjeu4n1` FOREIGN KEY (`manager_id`) REFERENCES `manager_profiles` (`manager_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `manager_region_assignments`
--

LOCK TABLES `manager_region_assignments` WRITE;
/*!40000 ALTER TABLE `manager_region_assignments` DISABLE KEYS */;
/*!40000 ALTER TABLE `manager_region_assignments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notification_deliveries`
--

DROP TABLE IF EXISTS `notification_deliveries`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notification_deliveries` (
  `id` binary(16) NOT NULL,
  `channel` enum('EMAIL','IN_APP','SMS') NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `event_type` enum('BOOKING_COMPLETED','BOOKING_CONFIRMED','BOOKING_CREATED','BOOKING_REMINDER','PAYMENT_FAILED','PAYMENT_SUCCEEDED','PLATFORM_ANNOUNCEMENT','PROVIDER_BOOKING_ASSIGNED','PROVIDER_VERIFICATION','SERVICE_REMINDER') NOT NULL,
  `failure_reason` varchar(500) DEFAULT NULL,
  `provider_reference` varchar(160) DEFAULT NULL,
  `recipient_id` binary(16) DEFAULT NULL,
  `status` enum('DELIVERED','FAILED','QUEUED','SENT','SKIPPED') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_notification_delivery_status_time` (`status`,`created_at`),
  KEY `ix_notification_delivery_event` (`event_type`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notification_deliveries`
--

LOCK TABLES `notification_deliveries` WRITE;
/*!40000 ALTER TABLE `notification_deliveries` DISABLE KEYS */;
/*!40000 ALTER TABLE `notification_deliveries` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notification_rules`
--

DROP TABLE IF EXISTS `notification_rules`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notification_rules` (
  `id` binary(16) NOT NULL,
  `channel` enum('EMAIL','IN_APP','SMS') NOT NULL,
  `enabled` bit(1) NOT NULL,
  `event_type` enum('BOOKING_COMPLETED','BOOKING_CONFIRMED','BOOKING_CREATED','BOOKING_REMINDER','PAYMENT_FAILED','PAYMENT_SUCCEEDED','PLATFORM_ANNOUNCEMENT','PROVIDER_BOOKING_ASSIGNED','PROVIDER_VERIFICATION','SERVICE_REMINDER') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` binary(16) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notification_rule_event_channel` (`event_type`,`channel`),
  KEY `ix_notification_rule_event` (`event_type`,`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notification_rules`
--

LOCK TABLES `notification_rules` WRITE;
/*!40000 ALTER TABLE `notification_rules` DISABLE KEYS */;
/*!40000 ALTER TABLE `notification_rules` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notification_templates`
--

DROP TABLE IF EXISTS `notification_templates`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notification_templates` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `body` varchar(4000) NOT NULL,
  `channel` enum('EMAIL','IN_APP','SMS') NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `event_type` enum('BOOKING_COMPLETED','BOOKING_CONFIRMED','BOOKING_CREATED','BOOKING_REMINDER','PAYMENT_FAILED','PAYMENT_SUCCEEDED','PLATFORM_ANNOUNCEMENT','PROVIDER_BOOKING_ASSIGNED','PROVIDER_VERIFICATION','SERVICE_REMINDER') NOT NULL,
  `name` varchar(120) NOT NULL,
  `subject` varchar(180) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` binary(16) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notification_template_event_channel` (`event_type`,`channel`),
  KEY `ix_notification_template_event` (`event_type`,`active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notification_templates`
--

LOCK TABLES `notification_templates` WRITE;
/*!40000 ALTER TABLE `notification_templates` DISABLE KEYS */;
/*!40000 ALTER TABLE `notification_templates` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payment_callback_receipts`
--

DROP TABLE IF EXISTS `payment_callback_receipts`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_callback_receipts` (
  `id` binary(16) NOT NULL,
  `duplicate_delivery` bit(1) NOT NULL,
  `event_reference` varchar(120) NOT NULL,
  `gateway` varchar(40) NOT NULL,
  `payment_id` binary(16) NOT NULL,
  `received_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_payment_callback_event` (`gateway`,`event_reference`),
  KEY `ix_payment_callback_payment` (`payment_id`,`received_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payment_callback_receipts`
--

LOCK TABLES `payment_callback_receipts` WRITE;
/*!40000 ALTER TABLE `payment_callback_receipts` DISABLE KEYS */;
/*!40000 ALTER TABLE `payment_callback_receipts` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payment_reconciliations`
--

DROP TABLE IF EXISTS `payment_reconciliations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_reconciliations` (
  `id` binary(16) NOT NULL,
  `gateway_reference` varchar(120) DEFAULT NULL,
  `gateway_status` varchar(40) NOT NULL,
  `payment_id` binary(16) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `reconciled_at` datetime(6) NOT NULL,
  `result` varchar(16) NOT NULL,
  `reviewed_by` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_payment_reconciliation_payment_time` (`payment_id`,`reconciled_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payment_reconciliations`
--

LOCK TABLES `payment_reconciliations` WRITE;
/*!40000 ALTER TABLE `payment_reconciliations` DISABLE KEYS */;
/*!40000 ALTER TABLE `payment_reconciliations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payment_status_history`
--

DROP TABLE IF EXISTS `payment_status_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_status_history` (
  `id` binary(16) NOT NULL,
  `payment_id` binary(16) NOT NULL,
  `previous_status` varchar(24) DEFAULT NULL,
  `new_status` varchar(24) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `actor_id` binary(16) NOT NULL,
  `occurred_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_payment_history_time` (`payment_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payment_status_history`
--

LOCK TABLES `payment_status_history` WRITE;
/*!40000 ALTER TABLE `payment_status_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `payment_status_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payment_transactions`
--

DROP TABLE IF EXISTS `payment_transactions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_transactions` (
  `id` binary(16) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `booking_id` binary(16) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `failure_reason` varchar(500) DEFAULT NULL,
  `gateway` varchar(40) NOT NULL,
  `gateway_reference` varchar(120) DEFAULT NULL,
  `payment_method` varchar(40) NOT NULL,
  `status` enum('CANCELLED','FAILED','PENDING','REFUNDED','SUCCEEDED') NOT NULL,
  `transaction_id` varchar(80) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_transaction_id` (`transaction_id`),
  KEY `ix_payment_status_created` (`status`,`created_at`),
  KEY `ix_payment_gateway_reference` (`gateway`,`gateway_reference`),
  KEY `ix_payment_booking` (`booking_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payment_transactions`
--

LOCK TABLES `payment_transactions` WRITE;
/*!40000 ALTER TABLE `payment_transactions` DISABLE KEYS */;
/*!40000 ALTER TABLE `payment_transactions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payout_history`
--

DROP TABLE IF EXISTS `payout_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payout_history` (
  `id` binary(16) NOT NULL,
  `changed_by` binary(16) NOT NULL,
  `new_status` enum('APPROVED','COMPLETED','PROCESSING','REJECTED','REQUESTED') NOT NULL,
  `occurred_at` datetime(6) NOT NULL,
  `payout_id` binary(16) NOT NULL,
  `previous_status` enum('APPROVED','COMPLETED','PROCESSING','REJECTED','REQUESTED') DEFAULT NULL,
  `reason` varchar(500) NOT NULL,
  `transfer_reference` varchar(120) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_payout_history_request_time` (`payout_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payout_history`
--

LOCK TABLES `payout_history` WRITE;
/*!40000 ALTER TABLE `payout_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `payout_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payout_requests`
--

DROP TABLE IF EXISTS `payout_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payout_requests` (
  `id` binary(16) NOT NULL,
  `account_holder` varchar(120) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `destination_masked` varchar(80) NOT NULL,
  `information_status` enum('NEEDS_UPDATE','UNVERIFIED','VERIFIED') NOT NULL,
  `payout_method` varchar(32) NOT NULL,
  `provider_id` binary(16) NOT NULL,
  `request_reference` varchar(40) NOT NULL,
  `status` enum('APPROVED','COMPLETED','PROCESSING','REJECTED','REQUESTED') NOT NULL,
  `transfer_reference` varchar(120) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKpcln07v63td689npp6h2vkjml` (`request_reference`),
  KEY `ix_payout_provider_status` (`provider_id`,`status`),
  KEY `ix_payout_status_created` (`status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payout_requests`
--

LOCK TABLES `payout_requests` WRITE;
/*!40000 ALTER TABLE `payout_requests` DISABLE KEYS */;
/*!40000 ALTER TABLE `payout_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `platform_announcements`
--

DROP TABLE IF EXISTS `platform_announcements`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `platform_announcements` (
  `id` binary(16) NOT NULL,
  `body` varchar(5000) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` binary(16) NOT NULL,
  `expires_at` datetime(6) DEFAULT NULL,
  `publish_at` datetime(6) DEFAULT NULL,
  `status` enum('ARCHIVED','DRAFT','PUBLISHED','SCHEDULED') NOT NULL,
  `title` varchar(140) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` binary(16) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_announcement_status_schedule` (`status`,`publish_at`),
  KEY `ix_announcement_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `platform_announcements`
--

LOCK TABLES `platform_announcements` WRITE;
/*!40000 ALTER TABLE `platform_announcements` DISABLE KEYS */;
/*!40000 ALTER TABLE `platform_announcements` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `platform_settings`
--

DROP TABLE IF EXISTS `platform_settings`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `platform_settings` (
  `id` varchar(32) NOT NULL,
  `cancellation_policy` text NOT NULL,
  `contact_email` varchar(254) DEFAULT NULL,
  `default_currency` varchar(3) NOT NULL,
  `default_language` varchar(12) NOT NULL,
  `logo_url` varchar(1000) DEFAULT NULL,
  `maintenance_mode` bit(1) NOT NULL,
  `platform_name` varchar(120) NOT NULL,
  `privacy_policy` text NOT NULL,
  `provider_verification_policy` text NOT NULL,
  `support_phone` varchar(30) DEFAULT NULL,
  `terms_and_conditions` text NOT NULL,
  `timezone` varchar(64) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` binary(16) DEFAULT NULL,
  `version` bigint NOT NULL,
  `homepage_hero_image_url` varchar(1000) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `platform_settings`
--

LOCK TABLES `platform_settings` WRITE;
/*!40000 ALTER TABLE `platform_settings` DISABLE KEYS */;
INSERT INTO `platform_settings` VALUES ('platform','',NULL,'BDT','bn-BD',NULL,_binary '\0','BashaBondhu','','',NULL,'','Asia/Dhaka','2026-12-24 19:14:01.251941',NULL,0,NULL);
/*!40000 ALTER TABLE `platform_settings` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `promotion_eligible_locations`
--

DROP TABLE IF EXISTS `promotion_eligible_locations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `promotion_eligible_locations` (
  `promotion_id` binary(16) NOT NULL,
  `location_id` binary(16) NOT NULL,
  PRIMARY KEY (`promotion_id`,`location_id`),
  CONSTRAINT `FKfkguu5nt71xc75qw0lnxyxehw` FOREIGN KEY (`promotion_id`) REFERENCES `promotions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `promotion_eligible_locations`
--

LOCK TABLES `promotion_eligible_locations` WRITE;
/*!40000 ALTER TABLE `promotion_eligible_locations` DISABLE KEYS */;
/*!40000 ALTER TABLE `promotion_eligible_locations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `promotion_eligible_services`
--

DROP TABLE IF EXISTS `promotion_eligible_services`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `promotion_eligible_services` (
  `promotion_id` binary(16) NOT NULL,
  `service_id` binary(16) NOT NULL,
  PRIMARY KEY (`promotion_id`,`service_id`),
  CONSTRAINT `FKtortbrlykl4tkmhgt72hm9s07` FOREIGN KEY (`promotion_id`) REFERENCES `promotions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `promotion_eligible_services`
--

LOCK TABLES `promotion_eligible_services` WRITE;
/*!40000 ALTER TABLE `promotion_eligible_services` DISABLE KEYS */;
/*!40000 ALTER TABLE `promotion_eligible_services` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `promotions`
--

DROP TABLE IF EXISTS `promotions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `promotions` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `code` varchar(40) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` binary(16) NOT NULL,
  `description` varchar(1000) DEFAULT NULL,
  `discount_amount` decimal(12,2) NOT NULL,
  `discount_type` enum('FIXED_AMOUNT','PERCENTAGE') NOT NULL,
  `expires_on` date NOT NULL,
  `maximum_discount` decimal(12,2) DEFAULT NULL,
  `minimum_booking_value` decimal(12,2) NOT NULL,
  `name` varchar(120) NOT NULL,
  `starts_on` date NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `usage_count` int NOT NULL,
  `usage_limit` int DEFAULT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_promotion_code` (`code`),
  KEY `ix_promotion_active_expiry` (`active`,`expires_on`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `promotions`
--

LOCK TABLES `promotions` WRITE;
/*!40000 ALTER TABLE `promotions` DISABLE KEYS */;
/*!40000 ALTER TABLE `promotions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_area_availability`
--

DROP TABLE IF EXISTS `provider_area_availability`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_area_availability` (
  `id` binary(16) NOT NULL,
  `available` bit(1) NOT NULL,
  `location_id` binary(16) NOT NULL,
  `provider_id` binary(16) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `travel_distance_km` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_area_availability_provider_location` (`provider_id`,`location_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_area_availability`
--

LOCK TABLES `provider_area_availability` WRITE;
/*!40000 ALTER TABLE `provider_area_availability` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_area_availability` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_booking_declines`
--

DROP TABLE IF EXISTS `provider_booking_declines`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_booking_declines` (
  `id` binary(16) NOT NULL,
  `provider_id` binary(16) NOT NULL,
  `booking_id` binary(16) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_booking_decline` (`provider_id`,`booking_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_booking_declines`
--

LOCK TABLES `provider_booking_declines` WRITE;
/*!40000 ALTER TABLE `provider_booking_declines` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_booking_declines` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_job_updates`
--

DROP TABLE IF EXISTS `provider_job_updates`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_job_updates` (
  `id` binary(16) NOT NULL,
  `booking_id` binary(16) NOT NULL,
  `provider_id` binary(16) NOT NULL,
  `type` varchar(24) NOT NULL,
  `status` varchar(32) NOT NULL,
  `description` varchar(2000) NOT NULL,
  `proposed_amount` decimal(12,2) DEFAULT NULL,
  `decision_reason` varchar(500) DEFAULT NULL,
  `decided_by` binary(16) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `decided_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_provider_job_update_booking_time` (`booking_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_job_updates`
--

LOCK TABLES `provider_job_updates` WRITE;
/*!40000 ALTER TABLE `provider_job_updates` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_job_updates` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_profile_blocked_dates`
--

DROP TABLE IF EXISTS `provider_profile_blocked_dates`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_profile_blocked_dates` (
  `provider_id` binary(16) NOT NULL,
  `date_order` int NOT NULL,
  `blocked_date` date NOT NULL,
  `is_holiday` tinyint(1) NOT NULL,
  `availability_note` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`provider_id`,`date_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_profile_blocked_dates`
--

LOCK TABLES `provider_profile_blocked_dates` WRITE;
/*!40000 ALTER TABLE `provider_profile_blocked_dates` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_profile_blocked_dates` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_profile_languages`
--

DROP TABLE IF EXISTS `provider_profile_languages`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_profile_languages` (
  `provider_id` binary(16) NOT NULL,
  `language_order` int NOT NULL,
  `language` varchar(50) NOT NULL,
  PRIMARY KEY (`provider_id`,`language_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_profile_languages`
--

LOCK TABLES `provider_profile_languages` WRITE;
/*!40000 ALTER TABLE `provider_profile_languages` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_profile_languages` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_profile_portfolio`
--

DROP TABLE IF EXISTS `provider_profile_portfolio`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_profile_portfolio` (
  `provider_id` binary(16) NOT NULL,
  `item_order` int NOT NULL,
  `item_id` binary(16) NOT NULL,
  `image_url` varchar(1000) NOT NULL,
  `project_title` varchar(120) DEFAULT NULL,
  `project_description` varchar(1000) DEFAULT NULL,
  `service_category` varchar(120) DEFAULT NULL,
  `completed_at` date DEFAULT NULL,
  `review_status` varchar(16) DEFAULT NULL,
  `rejection_reason` varchar(500) DEFAULT NULL,
  `caption` varchar(180) DEFAULT NULL,
  PRIMARY KEY (`provider_id`,`item_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_profile_portfolio`
--

LOCK TABLES `provider_profile_portfolio` WRITE;
/*!40000 ALTER TABLE `provider_profile_portfolio` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_profile_portfolio` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_profile_schedule`
--

DROP TABLE IF EXISTS `provider_profile_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_profile_schedule` (
  `provider_id` binary(16) NOT NULL,
  `slot_order` int NOT NULL,
  `day_of_week` varchar(12) NOT NULL,
  `start_time` time DEFAULT NULL,
  `end_time` time DEFAULT NULL,
  `break_start` time DEFAULT NULL,
  `break_end` time DEFAULT NULL,
  `active` tinyint(1) NOT NULL,
  PRIMARY KEY (`provider_id`,`slot_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_profile_schedule`
--

LOCK TABLES `provider_profile_schedule` WRITE;
/*!40000 ALTER TABLE `provider_profile_schedule` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_profile_schedule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_profile_skills`
--

DROP TABLE IF EXISTS `provider_profile_skills`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_profile_skills` (
  `provider_id` binary(16) NOT NULL,
  `skill_order` int NOT NULL,
  `skill` varchar(80) NOT NULL,
  PRIMARY KEY (`provider_id`,`skill_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_profile_skills`
--

LOCK TABLES `provider_profile_skills` WRITE;
/*!40000 ALTER TABLE `provider_profile_skills` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_profile_skills` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_public_profiles`
--

DROP TABLE IF EXISTS `provider_public_profiles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_public_profiles` (
  `provider_id` binary(16) NOT NULL,
  `display_name` varchar(120) DEFAULT NULL,
  `photo_url` varchar(1000) DEFAULT NULL,
  `introduction` varchar(2000) DEFAULT NULL,
  `years_of_experience` int DEFAULT NULL,
  `education_training` varchar(2000) DEFAULT NULL,
  `booking_available` tinyint(1) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`provider_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_public_profiles`
--

LOCK TABLES `provider_public_profiles` WRITE;
/*!40000 ALTER TABLE `provider_public_profiles` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_public_profiles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_review_responses`
--

DROP TABLE IF EXISTS `provider_review_responses`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_review_responses` (
  `id` binary(16) NOT NULL,
  `body` varchar(2000) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `moderation_reason` varchar(500) DEFAULT NULL,
  `provider_id` binary(16) NOT NULL,
  `review_id` binary(16) NOT NULL,
  `status` enum('APPROVED','HIDDEN','PENDING_REVIEW') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_review_response` (`review_id`),
  KEY `ix_review_response_status_time` (`status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_review_responses`
--

LOCK TABLES `provider_review_responses` WRITE;
/*!40000 ALTER TABLE `provider_review_responses` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_review_responses` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_service_capabilities`
--

DROP TABLE IF EXISTS `provider_service_capabilities`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_service_capabilities` (
  `id` binary(16) NOT NULL,
  `provider_id` binary(16) NOT NULL,
  `service_id` binary(16) NOT NULL,
  `experience_years` int NOT NULL,
  `proposed_price` decimal(12,2) DEFAULT NULL,
  `enabled` tinyint(1) NOT NULL,
  `status` varchar(16) NOT NULL,
  `decision_reason` varchar(500) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_service_capability` (`provider_id`,`service_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_service_capabilities`
--

LOCK TABLES `provider_service_capabilities` WRITE;
/*!40000 ALTER TABLE `provider_service_capabilities` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_service_capabilities` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `provider_verification_documents`
--

DROP TABLE IF EXISTS `provider_verification_documents`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `provider_verification_documents` (
  `id` binary(16) NOT NULL,
  `content_type` varchar(120) NOT NULL,
  `document_type` varchar(60) NOT NULL,
  `original_filename` varchar(255) NOT NULL,
  `provider_id` binary(16) NOT NULL,
  `storage_key` varchar(512) NOT NULL,
  `uploaded_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_verification_document_key` (`storage_key`),
  KEY `ix_provider_verification_documents_provider` (`provider_id`,`uploaded_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `provider_verification_documents`
--

LOCK TABLES `provider_verification_documents` WRITE;
/*!40000 ALTER TABLE `provider_verification_documents` DISABLE KEYS */;
/*!40000 ALTER TABLE `provider_verification_documents` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `quotation_policies`
--

DROP TABLE IF EXISTS `quotation_policies`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quotation_policies` (
  `id` int NOT NULL,
  `require_price_breakdown` bit(1) NOT NULL,
  `suspicious_deviation_percent` int NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `updated_by` binary(16) NOT NULL,
  `validity_days` int NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `quotation_policies`
--

LOCK TABLES `quotation_policies` WRITE;
/*!40000 ALTER TABLE `quotation_policies` DISABLE KEYS */;
/*!40000 ALTER TABLE `quotation_policies` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `quotation_status_history`
--

DROP TABLE IF EXISTS `quotation_status_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quotation_status_history` (
  `id` binary(16) NOT NULL,
  `changed_by` binary(16) NOT NULL,
  `new_status` enum('ACCEPTED','DECLINED','DISPUTED','EXPIRED','SENT','WITHDRAWN') NOT NULL,
  `occurred_at` datetime(6) NOT NULL,
  `previous_status` enum('ACCEPTED','DECLINED','DISPUTED','EXPIRED','SENT','WITHDRAWN') DEFAULT NULL,
  `quotation_id` binary(16) NOT NULL,
  `reason` varchar(500) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_quotation_history_time` (`quotation_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `quotation_status_history`
--

LOCK TABLES `quotation_status_history` WRITE;
/*!40000 ALTER TABLE `quotation_status_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `quotation_status_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `quotations`
--

DROP TABLE IF EXISTS `quotations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quotations` (
  `id` binary(16) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `complaint_summary` varchar(1000) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `location_id` binary(16) DEFAULT NULL,
  `provider_id` binary(16) NOT NULL,
  `quotation_reference` varchar(32) NOT NULL,
  `service_id` binary(16) NOT NULL,
  `status` enum('ACCEPTED','DECLINED','DISPUTED','EXPIRED','SENT','WITHDRAWN') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `valid_until` datetime(6) NOT NULL,
  `booking_id` binary(16) DEFAULT NULL,
  `labor_cost` decimal(12,2) DEFAULT NULL,
  `material_cost` decimal(12,2) DEFAULT NULL,
  `additional_charges` decimal(12,2) DEFAULT NULL,
  `work_description` varchar(2000) DEFAULT NULL,
  `estimated_duration_minutes` int NOT NULL DEFAULT '0',
  `terms_and_conditions` varchar(3000) DEFAULT NULL,
  `submitted_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `ix_quotation_reference` (`quotation_reference`),
  KEY `ix_quotation_status_expiry` (`status`,`valid_until`),
  KEY `ix_quotation_service_created` (`service_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `quotations`
--

LOCK TABLES `quotations` WRITE;
/*!40000 ALTER TABLE `quotations` DISABLE KEYS */;
/*!40000 ALTER TABLE `quotations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_evidence`
--

DROP TABLE IF EXISTS `refund_evidence`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_evidence` (
  `id` binary(16) NOT NULL,
  `content_type` varchar(100) NOT NULL,
  `original_filename` varchar(180) NOT NULL,
  `refund_id` binary(16) NOT NULL,
  `storage_key` varchar(500) NOT NULL,
  `uploaded_at` datetime(6) NOT NULL,
  `uploaded_by` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_evidence_key` (`storage_key`),
  KEY `ix_refund_evidence_request` (`refund_id`,`uploaded_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_evidence`
--

LOCK TABLES `refund_evidence` WRITE;
/*!40000 ALTER TABLE `refund_evidence` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_evidence` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_history`
--

DROP TABLE IF EXISTS `refund_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_history` (
  `id` binary(16) NOT NULL,
  `changed_by` binary(16) NOT NULL,
  `execution_reference` varchar(120) DEFAULT NULL,
  `new_status` enum('APPROVED','COMPLETED','FAILED','PROCESSING','REJECTED','REQUESTED','UNDER_REVIEW') NOT NULL,
  `occurred_at` datetime(6) NOT NULL,
  `previous_status` enum('APPROVED','COMPLETED','FAILED','PROCESSING','REJECTED','REQUESTED','UNDER_REVIEW') DEFAULT NULL,
  `reason` varchar(500) NOT NULL,
  `refund_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_refund_history_time` (`refund_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_history`
--

LOCK TABLES `refund_history` WRITE;
/*!40000 ALTER TABLE `refund_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_requests`
--

DROP TABLE IF EXISTS `refund_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_requests` (
  `id` binary(16) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `booking_id` binary(16) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `dispute_reference` varchar(40) DEFAULT NULL,
  `dispute_resolution_summary` varchar(1500) DEFAULT NULL,
  `execution_reference` varchar(120) DEFAULT NULL,
  `payment_id` binary(16) NOT NULL,
  `provider_id` binary(16) DEFAULT NULL,
  `refund_reference` varchar(40) NOT NULL,
  `request_reason` varchar(1000) NOT NULL,
  `requested_by` binary(16) NOT NULL,
  `status` enum('APPROVED','COMPLETED','FAILED','PROCESSING','REJECTED','REQUESTED','UNDER_REVIEW') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `ix_refund_reference` (`refund_reference`),
  KEY `ix_refund_status_created` (`status`,`created_at`),
  KEY `ix_refund_payment` (`payment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_requests`
--

LOCK TABLES `refund_requests` WRITE;
/*!40000 ALTER TABLE `refund_requests` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `refund_review_notes`
--

DROP TABLE IF EXISTS `refund_review_notes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refund_review_notes` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` binary(16) NOT NULL,
  `note` varchar(1500) NOT NULL,
  `note_type` varchar(24) NOT NULL,
  `refund_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_refund_review_notes_time` (`refund_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `refund_review_notes`
--

LOCK TABLES `refund_review_notes` WRITE;
/*!40000 ALTER TABLE `refund_review_notes` DISABLE KEYS */;
/*!40000 ALTER TABLE `refund_review_notes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `review_admin_notes`
--

DROP TABLE IF EXISTS `review_admin_notes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `review_admin_notes` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` binary(16) NOT NULL,
  `note` varchar(1500) NOT NULL,
  `note_type` varchar(24) NOT NULL,
  `review_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_review_admin_note_time` (`review_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `review_admin_notes`
--

LOCK TABLES `review_admin_notes` WRITE;
/*!40000 ALTER TABLE `review_admin_notes` DISABLE KEYS */;
/*!40000 ALTER TABLE `review_admin_notes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `review_moderation_history`
--

DROP TABLE IF EXISTS `review_moderation_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `review_moderation_history` (
  `id` binary(16) NOT NULL,
  `changed_by` binary(16) NOT NULL,
  `new_status` varchar(24) NOT NULL,
  `occurred_at` datetime(6) NOT NULL,
  `policy_reference` varchar(100) DEFAULT NULL,
  `previous_status` varchar(24) DEFAULT NULL,
  `reason` varchar(500) NOT NULL,
  `review_id` binary(16) NOT NULL,
  `target_id` binary(16) NOT NULL,
  `target_type` varchar(24) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_review_moderation_history_time` (`review_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `review_moderation_history`
--

LOCK TABLES `review_moderation_history` WRITE;
/*!40000 ALTER TABLE `review_moderation_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `review_moderation_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `review_reports`
--

DROP TABLE IF EXISTS `review_reports`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `review_reports` (
  `id` binary(16) NOT NULL,
  `category` varchar(80) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `reason` varchar(1000) NOT NULL,
  `reported_by` binary(16) NOT NULL,
  `resolution_note` varchar(500) DEFAULT NULL,
  `review_id` binary(16) NOT NULL,
  `reviewed_by` binary(16) DEFAULT NULL,
  `status` enum('OPEN','REJECTED','RESOLVED','UNDER_REVIEW') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_review_report_status_created` (`status`,`created_at`),
  KEY `ix_review_report_review` (`review_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `review_reports`
--

LOCK TABLES `review_reports` WRITE;
/*!40000 ALTER TABLE `review_reports` DISABLE KEYS */;
/*!40000 ALTER TABLE `review_reports` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_area_coverage`
--

DROP TABLE IF EXISTS `service_area_coverage`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_area_coverage` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `location_id` binary(16) NOT NULL,
  `manager_id` binary(16) DEFAULT NULL,
  `regional_operator_id` binary(16) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `coverage_status` enum('ACTIVE','COMING_SOON','NOT_AVAILABLE') DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_area_coverage_location` (`location_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_area_coverage`
--

LOCK TABLES `service_area_coverage` WRITE;
/*!40000 ALTER TABLE `service_area_coverage` DISABLE KEYS */;
INSERT INTO `service_area_coverage` VALUES (_binary 'YyM\‰vKñíñ¨\œ\«Ä\Z',_binary '','2026-12-27 14:55:30.222564',_binary '∞√ºG\ÏµI\0èû\Âwæ\Âà\«',NULL,NULL,'2026-12-27 14:55:30.222564','ACTIVE'),(_binary '\Œ˚Ä±o†DÕíC\“\·Ω\nëS',_binary '\0','2026-12-27 14:55:30.224204',_binary 'te`w\ÿFüî\Íª202\Z~',NULL,NULL,'2026-12-27 14:55:31.210814','COMING_SOON'),(_binary '\Ád¯êR KÊÄ¨\‘ˇÇºê\÷',_binary '\0','2026-12-27 14:55:28.223764',_binary 'A\Ï¥1∂kLéí3-Ô≠Ω∂\ı',NULL,NULL,'2026-12-27 14:55:30.250902','COMING_SOON');
/*!40000 ALTER TABLE `service_area_coverage` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_categories`
--

DROP TABLE IF EXISTS `service_categories`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_categories` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(1000) DEFAULT NULL,
  `display_order` int NOT NULL,
  `icon_key` varchar(60) DEFAULT NULL,
  `image_url` varchar(1000) DEFAULT NULL,
  `name` varchar(120) NOT NULL,
  `parent_id` binary(16) DEFAULT NULL,
  `slug` varchar(140) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKnafvghrttkaaxv4o0gaw5hgg9` (`slug`),
  KEY `ix_service_categories_parent_active_order` (`parent_id`,`active`,`display_order`),
  KEY `ix_service_categories_active_slug` (`active`,`slug`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_categories`
--

LOCK TABLES `service_categories` WRITE;
/*!40000 ALTER TABLE `service_categories` DISABLE KEYS */;
INSERT INTO `service_categories` VALUES (_binary 'ã\‰I±D~™kôt`%',_binary '','2026-12-24 19:48:34.996316','Wiring, fixtures and electrical fault repair.',1,'Zap',NULL,'Electrical Services',NULL,'electrical-services','2026-12-27 14:55:09.967791'),(_binary '\nHëOTUDMÅè†˛\\˚I',_binary '','2026-12-24 19:48:35.202607',NULL,2,'Paintbrush',NULL,'Interior painting',_binary 'ƒí\ıé=\0Eà≤ª\Ù\ÚŒÑ\»o','interior-painting','2026-12-24 19:48:35.202607'),(_binary '~nnz\ÚOóû\’	/@\–\◊v',_binary '','2026-12-24 19:48:35.148734',NULL,2,'Sparkles',NULL,'Bathroom cleaning',_binary 'a¨\˜°ãøD\Îåã	\·Ä\Ã','bathroom-cleaning','2026-12-24 19:48:35.148734'),(_binary '\ÿ\Ê\0™*J\ÉõlØ∏U\·',_binary '','2026-12-24 19:48:35.135591',NULL,4,'Package',NULL,'Microwave repair',_binary '6D.3$Me§O\∆XB\€|','microwave-repair','2026-12-24 19:48:35.135591'),(_binary '\√Bˇß	Cû©áYG6$X',_binary '','2026-12-24 19:48:35.227344',NULL,2,'Truck',NULL,'Office shifting',_binary 'õ†°¶\⁄GC@ê#≠§}(|n','office-shifting','2026-12-24 19:48:35.227344'),(_binary '$å=1ãI\"®&tm	t†',_binary '','2026-12-24 19:48:35.165347','Targeted pest treatment for homes and workplaces.',6,'Shield',NULL,'Pest Control',NULL,'pest-control','2026-12-24 19:48:35.165347'),(_binary '%\‘˘qÉ	H?±∫∞\›\Zöu',_binary '','2026-12-24 19:48:35.067874',NULL,1,'Droplets',NULL,'Water leakage repair',_binary '>f\Z\‚ãDRñ™≠\ﬂ\ﬁ>,i','water-leakage-repair','2026-12-24 19:48:35.067874'),(_binary '\'pY\…\Î$@FÇ bÑè∫æ\Œ',_binary '','2026-12-24 19:48:35.038719',NULL,3,'Zap',NULL,'Light installation',_binary 'ã\‰I±D~™kôt`%','light-installation','2026-12-24 19:48:35.038719'),(_binary '2!Å€π\“H\Â¨r∑R2ï£',_binary '','2026-12-24 19:48:35.087785',NULL,6,'Droplets',NULL,'Water tank cleaning',_binary '>f\Z\‚ãDRñ™≠\ﬂ\ﬁ>,i','water-tank-cleaning','2026-12-24 19:48:35.087785'),(_binary '6D.3$Me§O\∆XB\€|',_binary '','2026-12-24 19:48:35.122616','Repair and inspection for household appliances.',4,'Package',NULL,'Appliance Repair',NULL,'appliance-repair','2026-12-27 14:55:08.257292'),(_binary '8lE∞¯N€∂ü≥}ñ}}ø',_binary '','2026-12-24 19:48:35.170851',NULL,2,'Shield',NULL,'Termite control',_binary '$å=1ãI\"®&tm	t†','termite-control','2026-12-24 19:48:35.170851'),(_binary '=H¸˘Z´C¢\Ûê\…eQU',_binary '','2026-12-24 19:48:35.234431',NULL,4,'Truck',NULL,'Packing services',_binary 'õ†°¶\⁄GC@ê#≠§}(|n','packing-services','2026-12-24 19:48:35.234431'),(_binary '>f\Z\‚ãDRñ™≠\ﬂ\ﬁ>,i',_binary '','2026-12-24 19:48:35.064129','Water supply, bathroom fixtures and pipe repair.',2,'Droplets',NULL,'Plumbing Services',NULL,'plumbing-services','2026-12-27 14:55:07.762103'),(_binary 'F0M_íåGUù\Â1˚\"\‘+:',_binary '','2026-12-24 19:48:35.096938',NULL,1,'Wrench',NULL,'AC servicing',_binary '\\\Ê\\'‘ΩG\nèﬁã\ı?;','ac-servicing','2026-12-24 19:48:35.096938'),(_binary 'GZe\…B\‹HΩ≠ß\¬˘‹ç¨',_binary '','2026-12-24 19:48:35.176497',NULL,4,'Shield',NULL,'Bedbug control',_binary '$å=1ãI\"®&tm	t†','bedbug-control','2026-12-24 19:48:35.176497'),(_binary 'I6î‘à\‰KË®Ç]ÅS!\›S',_binary '','2026-12-24 19:48:35.045943',NULL,4,'Zap',NULL,'Switch replacement',_binary 'ã\‰I±D~™kôt`%','switch-replacement','2026-12-24 19:48:35.045943'),(_binary 'SIÑ\«\"IzªY\Zé\Œ0Æ',_binary '','2026-12-24 19:48:35.146131',NULL,1,'Sparkles',NULL,'Full home cleaning',_binary 'a¨\˜°ãøD\Îåã	\·Ä\Ã','full-home-cleaning','2026-12-24 19:48:35.146131'),(_binary 'V∑\Õ\œ£J∞ê´çV\⁄¯V',_binary '','2026-12-24 19:48:35.140939',NULL,6,'Package',NULL,'Small appliance repair',_binary '6D.3$Me§O\∆XB\€|','small-appliance-repair','2026-12-24 19:48:35.140939'),(_binary 'Wa\ÙUâFKñºz1K√µ',_binary '','2026-12-24 19:48:35.084228',NULL,5,'Droplets',NULL,'Toilet repair',_binary '>f\Z\‚ãDRñ™≠\ﬂ\ﬁ>,i','toilet-repair','2026-12-24 19:48:35.084228'),(_binary 'XCõy>O\‰öw\«\‚høÅ;',_binary '','2026-12-24 19:48:35.222914',NULL,1,'Truck',NULL,'Home shifting',_binary 'õ†°¶\⁄GC@ê#≠§}(|n','home-shifting','2026-12-24 19:48:35.222914'),(_binary 'X\Áó\„\\~D\ÓîH4{øãH',_binary '','2026-12-24 19:48:35.156192',NULL,4,'Sparkles',NULL,'Sofa cleaning',_binary 'a¨\˜°ãøD\Îåã	\·Ä\Ã','sofa-cleaning','2026-12-24 19:48:35.156192'),(_binary 'YÓâÄ°K\‰≤jT•ãè\’',_binary '','2026-12-24 19:48:35.182378','Door, furniture and fixture repair or installation.',7,'Wrench',NULL,'Carpentry',NULL,'carpentry','2026-12-27 14:55:07.268696'),(_binary '[\¬]\ﬂHâ\“U\–\0\Œ',_binary '','2026-12-24 19:48:35.159658',NULL,5,'Sparkles',NULL,'Carpet cleaning',_binary 'a¨\˜°ãøD\Îåã	\·Ä\Ã','carpet-cleaning','2026-12-24 19:48:35.159658'),(_binary '\\\Ê\\'‘ΩG\nèﬁã\ı?;',_binary '','2026-12-24 19:48:35.093972','Air conditioning installation, servicing and diagnosis.',3,'Wrench',NULL,'AC and Cooling Services',NULL,'ac-and-cooling-services','2026-12-27 14:55:06.245871'),(_binary ']À≠õfFôæÉ˙¶S/ë\Ë',_binary '','2026-12-24 19:48:35.090856',NULL,7,'Droplets',NULL,'Pipe installation',_binary '>f\Z\‚ãDRñ™≠\ﬂ\ﬁ>,i','pipe-installation','2026-12-24 19:48:35.090856'),(_binary 'a¨\˜°ãøD\Îåã	\·Ä\Ã',_binary '','2026-12-24 19:48:35.143546','Home, office and furniture cleaning.',5,'Sparkles',NULL,'Cleaning Services',NULL,'cleaning-services','2026-12-24 19:48:35.143546'),(_binary 'pü0>@˚ê\◊d¢\ﬂ˘DA',_binary '','2026-12-24 19:48:35.231182',NULL,3,'Truck',NULL,'Furniture moving',_binary 'õ†°¶\⁄GC@ê#≠§}(|n','furniture-moving','2026-12-24 19:48:35.231182'),(_binary 'txù>A7M8ú7ˇ\›`%:',_binary '','2026-12-24 19:48:35.138291',NULL,5,'Package',NULL,'Water purifier repair',_binary '6D.3$Me§O\∆XB\€|','water-purifier-repair','2026-12-24 19:48:35.138291'),(_binary 'u\ÎãVÅvE]Ωˇ˘\ÿáâ',_binary '','2026-12-24 19:48:35.205380',NULL,3,'Paintbrush',NULL,'Tile repair',_binary 'ƒí\ıé=\0Eà≤ª\Ù\ÚŒÑ\»o','tile-repair','2026-12-24 19:48:35.205380'),(_binary 'Ä\Ÿ\˜Zd\‹GØ¸ß¥V',_binary '','2026-12-24 19:48:35.259073',NULL,5,'House',NULL,'Minor home repairs',_binary '\⁄$2O÷£y9$_VH','minor-home-repairs','2026-12-24 19:48:35.259073'),(_binary 'Ç=§¶Hò∫ø\Ú\Z°õ!',_binary '','2026-12-24 19:48:35.080163',NULL,4,'Droplets',NULL,'Bathroom plumbing',_binary '>f\Z\‚ãDRñ™≠\ﬂ\ﬁ>,i','bathroom-plumbing','2026-12-24 19:48:35.080163'),(_binary 'ÖCuX\›OE¨ï6Å˝åØ',_binary '','2026-12-24 19:48:35.237893',NULL,5,'Truck',NULL,'Loading and unloading',_binary 'õ†°¶\⁄GC@ê#≠§}(|n','loading-and-unloading','2026-12-24 19:48:35.237893'),(_binary 'å+~»ìcAæ\ıbáÜ°',_binary '','2026-12-24 19:48:35.179391',NULL,5,'Shield',NULL,'Rodent control',_binary '$å=1ãI\"®&tm	t†','rodent-control','2026-12-24 19:48:35.179391'),(_binary 'é´™=\reKô6}¨ãæ>%',_binary '','2026-12-24 19:48:35.099881',NULL,2,'Wrench',NULL,'AC installation',_binary '\\\Ê\\'‘ΩG\nèﬁã\ı?;','ac-installation','2026-12-24 19:48:35.099881'),(_binary 'ë\ƒIl>\∆O\Â¶zzó∑7éI',_binary '','2026-12-24 19:48:35.051825',NULL,5,'Zap',NULL,'Socket repair',_binary 'ã\‰I±D~™kôt`%','socket-repair','2026-12-24 19:48:35.051825'),(_binary 'ì?\›ÆB\\≥PQ\Àvã',_binary '','2026-12-24 19:48:35.207714',NULL,4,'Paintbrush',NULL,'Wall repair',_binary 'ƒí\ıé=\0Eà≤ª\Ù\ÚŒÑ\»o','wall-repair','2026-12-24 19:48:35.207714'),(_binary 'î\—\Ó¡LæEºãõû\‚ì\ÈN',_binary '','2026-12-24 19:48:35.152576',NULL,3,'Sparkles',NULL,'Kitchen cleaning',_binary 'a¨\˜°ãøD\Îåã	\·Ä\Ã','kitchen-cleaning','2026-12-24 19:48:35.152576'),(_binary 'ö5u\ÚG\ƒHnö\‹XöJzê',_binary '','2026-12-24 19:48:35.210234',NULL,5,'Paintbrush',NULL,'Minor renovation',_binary 'ƒí\ıé=\0Eà≤ª\Ù\ÚŒÑ\»o','minor-renovation','2026-12-24 19:48:35.210234'),(_binary 'õ†°¶\⁄GC@ê#≠§}(|n',_binary '','2026-12-24 19:48:35.219203','Packing, moving and loading support for homes and offices.',9,'Truck',NULL,'Shifting Services',NULL,'shifting-services','2026-12-27 14:55:06.780751'),(_binary 'ù*p w¿Gú≠\≈¡z',_binary '','2026-12-24 19:48:35.246371',NULL,1,'House',NULL,'Handyman services',_binary '\⁄$2O÷£y9$_VH','handyman-services','2026-12-24 19:48:35.246371'),(_binary 'üïGNyá@B¶2r§UX≥ª',_binary '','2026-12-24 19:48:35.190237',NULL,3,'Wrench',NULL,'Cabinet installation',_binary 'YÓâÄ°K\‰≤jT•ãè\’','cabinet-installation','2026-12-24 19:48:35.190237'),(_binary '†\œ\‰-\›LOâ£1˛dnÜµ\Ì',_binary '','2026-12-24 19:48:35.103947',NULL,3,'Wrench',NULL,'AC repair',_binary '\\\Ê\\'‘ΩG\nèﬁã\ı?;','ac-repair','2026-12-24 19:48:35.103947'),(_binary '†¯|ƒçHDç¡\◊\‰e\‚',_binary '','2026-12-24 19:48:35.075991',NULL,3,'Droplets',NULL,'Basin installation',_binary '>f\Z\‚ãDRñ™≠\ﬂ\ﬁ>,i','basin-installation','2026-12-24 19:48:35.075991'),(_binary '•‘™:≤∫L®üº\Í∑4Tî',_binary '','2026-12-24 19:48:35.126626',NULL,1,'Package',NULL,'Refrigerator repair',_binary '6D.3$Me§O\∆XB\€|','refrigerator-repair','2026-12-24 19:48:35.126626'),(_binary '®Ö\≈JÉIO\ˆßñ\n\\\‘.	',_binary '','2026-12-24 19:48:35.200228',NULL,1,'Paintbrush',NULL,'Wall painting',_binary 'ƒí\ıé=\0Eà≤ª\Ù\ÚŒÑ\»o','wall-painting','2026-12-24 19:48:35.200228'),(_binary '©å\Ì\ﬁ\ÛHπõ∞\Òdh)\rj',_binary '','2026-12-24 19:48:35.187673',NULL,2,'Wrench',NULL,'Furniture repair',_binary 'YÓâÄ°K\‰≤jT•ãè\’','furniture-repair','2026-12-24 19:48:35.187673'),(_binary '≤Y†\rKL˝≤˚\Âõ]\ƒw\Ï',_binary '','2026-12-24 19:48:35.071367',NULL,2,'Droplets',NULL,'Tap installation',_binary '>f\Z\‚ãDRñ™≠\ﬂ\ﬁ>,i','tap-installation','2026-12-24 19:48:35.071367'),(_binary 'π\èØ\0\“B≠•ït\‹S<\·',_binary '','2026-12-24 19:48:35.056356',NULL,6,'Zap',NULL,'Circuit breaker repair',_binary 'ã\‰I±D~™kôt`%','circuit-breaker-repair','2026-12-24 19:48:35.056356'),(_binary '∫∞B≤¶B≠©\”P°%s|',_binary '','2026-12-24 19:48:35.249904',NULL,2,'House',NULL,'Wall drilling',_binary '\⁄$2O÷£y9$_VH','wall-drilling','2026-12-24 19:48:35.249904'),(_binary 'Ω\‰Ç\Ò\\D˚ù\Ûo£]˚`]',_binary '','2026-12-24 19:48:35.214772',NULL,6,'Paintbrush',NULL,'Ceiling repair',_binary 'ƒí\ıé=\0Eà≤ª\Ù\ÚŒÑ\»o','ceiling-repair','2026-12-24 19:48:35.214772'),(_binary 'ƒí\ıé=\0Eà≤ª\Ù\ÚŒÑ\»o',_binary '','2026-12-24 19:48:35.197741','Painting and small interior repair work.',8,'Paintbrush',NULL,'Painting and Renovation',NULL,'painting-and-renovation','2026-12-24 19:48:35.197741'),(_binary '\∆\÷\∆¿˝O\‰ªü˝\‰@<¯',_binary '','2026-12-24 19:48:35.060724',NULL,7,'Zap',NULL,'Electrical troubleshooting',_binary 'ã\‰I±D~™kôt`%','electrical-troubleshooting','2026-12-24 19:48:35.060724'),(_binary '\«áê≥∑@@ÉæÇñ6˛ñ~',_binary '','2026-12-24 19:48:35.253200',NULL,3,'House',NULL,'Curtain installation',_binary '\⁄$2O÷£y9$_VH','curtain-installation','2026-12-24 19:48:35.253200'),(_binary '«•b∏©¨H6ö•M≠!>ôª',_binary '','2026-12-24 19:48:35.162469',NULL,6,'Sparkles',NULL,'Office cleaning',_binary 'a¨\˜°ãøD\Îåã	\·Ä\Ã','office-cleaning','2026-12-24 19:48:35.162469'),(_binary '\Ão*7\ﬁ\’Cu°ΩN\Ë\Û\ÂOm',_binary '','2026-12-24 19:48:35.132806',NULL,3,'Package',NULL,'Television repair',_binary '6D.3$Me§O\∆XB\€|','television-repair','2026-12-24 19:48:35.132806'),(_binary '\Õ\—GÇCòÅâp\\‚ü≤',_binary '','2026-12-24 19:48:35.117628',NULL,6,'Wrench',NULL,'AC relocation',_binary '\\\Ê\\'‘ΩG\nèﬁã\ı?;','ac-relocation','2026-12-24 19:48:35.117628'),(_binary '–≠\‡´F>M÷à‹¶ù>jr|',_binary '','2026-12-24 19:48:35.029673',NULL,1,'Zap',NULL,'Electrical wiring',_binary 'ã\‰I±D~™kôt`%','electrical-wiring','2026-12-24 19:48:35.029673'),(_binary '“µÅÇ“ë@(®\√%¢\≈\·cø',_binary '','2026-12-24 19:48:35.129914',NULL,2,'Package',NULL,'Washing machine repair',_binary '6D.3$Me§O\∆XB\€|','washing-machine-repair','2026-12-24 19:48:35.129914'),(_binary 'ÿΩ¯\·ÑM\˜üß\ÿqúàΩ',_binary '','2026-12-24 19:48:35.112719',NULL,5,'Wrench',NULL,'Cooling problem diagnosis',_binary '\\\Ê\\'‘ΩG\nèﬁã\ı?;','cooling-problem-diagnosis','2026-12-24 19:48:35.112719'),(_binary '\⁄$2O÷£y9$_VH',_binary '','2026-12-24 19:48:35.242268','Small household installation and maintenance work.',10,'House',NULL,'General Maintenance',NULL,'general-maintenance','2026-12-27 14:55:08.738582'),(_binary '\€\ÙwÜ%\ÀMdâ£ΩªôA',_binary '','2026-12-24 19:48:35.173757',NULL,3,'Shield',NULL,'Mosquito control',_binary '$å=1ãI\"®&tm	t†','mosquito-control','2026-12-24 19:48:35.173757'),(_binary '\‹\◊\€—í£I\È∂cAó™\Œ	',_binary '','2026-12-24 19:48:35.168112',NULL,1,'Shield',NULL,'Cockroach control',_binary '$å=1ãI\"®&tm	t†','cockroach-control','2026-12-24 19:48:35.168112'),(_binary '\ﬂvq≥F5Hñv\Ô√Äî',_binary '','2026-12-24 19:48:35.256120',NULL,4,'House',NULL,'Shelf installation',_binary '\⁄$2O÷£y9$_VH','shelf-installation','2026-12-24 19:48:35.256120'),(_binary '\‰\„BÖ\ÛB∏®Q^àu›î\ˆ',_binary '','2026-12-24 19:48:35.192734',NULL,4,'Wrench',NULL,'Lock installation',_binary 'YÓâÄ°K\‰≤jT•ãè\’','lock-installation','2026-12-24 19:48:35.192734'),(_binary '\ÊSX¯«úH9í9Ä\Ô\‰\‰ó',_binary '','2026-12-24 19:48:35.034287',NULL,2,'Zap',NULL,'Fan installation',_binary 'ã\‰I±D~™kôt`%','fan-installation','2026-12-24 19:48:35.034287'),(_binary '\ÍØ\Ÿ\0Ñ,M+äú\‰=K`g',_binary '','2026-12-24 19:48:35.108293',NULL,4,'Wrench',NULL,'AC inspection',_binary '\\\Ê\\'‘ΩG\nèﬁã\ı?;','ac-inspection','2026-12-24 19:48:35.108293'),(_binary '\ˆÆ\ŸoüGMæã€∑&áß',_binary '','2026-12-24 19:48:35.185042',NULL,1,'Wrench',NULL,'Door repair',_binary 'YÓâÄ°K\‰≤jT•ãè\’','door-repair','2026-12-24 19:48:35.185042'),(_binary '˚¢\—1ZOÆ¶Y\0q#∑KP',_binary '','2026-12-24 19:48:35.195284',NULL,5,'Wrench',NULL,'Furniture assembly',_binary 'YÓâÄ°K\‰≤jT•ãè\’','furniture-assembly','2026-12-24 19:48:35.195284');
/*!40000 ALTER TABLE `service_categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_excluded_tasks`
--

DROP TABLE IF EXISTS `service_excluded_tasks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_excluded_tasks` (
  `service_id` binary(16) NOT NULL,
  `task` varchar(200) NOT NULL,
  `task_order` int NOT NULL,
  PRIMARY KEY (`service_id`,`task_order`),
  CONSTRAINT `FK9lx5x6d7caecu0l5f8j73jb81` FOREIGN KEY (`service_id`) REFERENCES `services` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_excluded_tasks`
--

LOCK TABLES `service_excluded_tasks` WRITE;
/*!40000 ALTER TABLE `service_excluded_tasks` DISABLE KEYS */;
INSERT INTO `service_excluded_tasks` VALUES (_binary '\r•£æzAçÆí]˛ñß','Tile breaking or concealed wall replacement',0),(_binary '\r•£æzAçÆí]˛ñß','New sanitary fixtures',1),(_binary '6\‰\Ë\’S/K*®\œ¸$ \Òk\Á','New lock or wooden door frame price',0),(_binary '8ã\\ÎrE.ù*Å\›¨\"\√','Spare compressor or gas cost unless approved',0),(_binary '=	-lº\ÎLHô\n8\›\”f∂','Gas refilling',0),(_binary '=	-lº\ÎLHô\n8\›\”f∂','Replacement PCB or capacitor parts',1),(_binary 'CQ\Ã¸∂\ÿDÉ¥∂\ﬂ\ﬂ\⁄','Building lift or parking fees',0),(_binary '¢à\Â¢∏O\Z∏•ÉÖµΩÇ','Heavy concealed rewiring materials',0),(_binary '¢à\Â¢∏O\Z∏•ÉÖµΩÇ','Main meter upgrades',1),(_binary '§K¯ä;Láy,\Ál\‡o|','TV bracket or shelf hardware itself',0),(_binary '\»+R\È\”%N˘ê¶4¯πØ˛¥','Major damp waterproofing unless quoted',0),(_binary '˚K8O\∆\ Lo•™kmÃü\Ÿ','Exterior high-rise glass cleaning',0),(_binary '˚K8O\∆\ Lo•™kmÃü\Ÿ','Paint stain scraping',1);
/*!40000 ALTER TABLE `service_excluded_tasks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_included_tasks`
--

DROP TABLE IF EXISTS `service_included_tasks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_included_tasks` (
  `service_id` binary(16) NOT NULL,
  `task` varchar(200) NOT NULL,
  `task_order` int NOT NULL,
  PRIMARY KEY (`service_id`,`task_order`),
  CONSTRAINT `FKbw83nt775m7c1hrps46q0qk0v` FOREIGN KEY (`service_id`) REFERENCES `services` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_included_tasks`
--

LOCK TABLES `service_included_tasks` WRITE;
/*!40000 ALTER TABLE `service_included_tasks` DISABLE KEYS */;
INSERT INTO `service_included_tasks` VALUES (_binary '\r•£æzAçÆí]˛ñß','Leak source inspection',0),(_binary '\r•£æzAçÆí]˛ñß','Tap washer/cartridge or valve repair',1),(_binary '\r•£æzAçÆí]˛ñß','Post-repair water pressure test',2),(_binary '6\‰\Ë\’S/K*®\œ¸$ \Òk\Á','Hinge alignment & tightening',0),(_binary '6\‰\Ë\’S/K*®\œ¸$ \Òk\Á','Lock cylinder check or swap',1),(_binary '6\‰\Ë\’S/K*®\œ¸$ \Òk\Á','Handle adjustment',2),(_binary '8ã\\ÎrE.ù*Å\›¨\"\√','Full cooling & thermostat inspection',0),(_binary '8ã\\ÎrE.ù*Å\›¨\"\√','Written repair quote before work',1),(_binary '8ã\\ÎrE.ù*Å\›¨\"\√','Door gasket check',2),(_binary '=	-lº\ÎLHô\n8\›\”f∂','Indoor evaporator & filter wash',0),(_binary '=	-lº\ÎLHô\n8\›\”f∂','Outdoor condenser cleaning',1),(_binary '=	-lº\ÎLHô\n8\›\”f∂','Drain pipe flush & airflow check',2),(_binary 'CQ\Ã¸∂\ÿDÉ¥∂\ﬂ\ﬂ\⁄','Item survey & written quotation',0),(_binary 'CQ\Ã¸∂\ÿDÉ¥∂\ﬂ\ﬂ\⁄','Trained loading/unloading crew',1),(_binary 'CQ\Ã¸∂\ÿDÉ¥∂\ﬂ\ﬂ\⁄','Safe furniture handling',2),(_binary '¢à\Â¢∏O\Z∏•ÉÖµΩÇ','Circuit inspection & continuity test',0),(_binary '¢à\Â¢∏O\Z∏•ÉÖµΩÇ','Switch or socket tightening/replacement',1),(_binary '¢à\Â¢∏O\Z∏•ÉÖµΩÇ','Basic load safety check',2),(_binary '§K¯ä;Láy,\Ál\‡o|','Laser/spirit-level alignment',0),(_binary '§K¯ä;Láy,\Ál\‡o|','Drilling & rawl plug anchoring',1),(_binary '§K¯ä;Láy,\Ál\‡o|','Clean dust wipe-down',2),(_binary '\»+R\È\”%N˘ê¶4¯πØ˛¥','On-site wall measurement',0),(_binary '\»+R\È\”%N˘ê¶4¯πØ˛¥','Color & finish quotation',1),(_binary '\»+R\È\”%N˘ê¶4¯πØ˛¥','Drop-cloth floor protection',2),(_binary '˚K8O\∆\ Lo•™kmÃü\Ÿ','Kitchen degreasing & bathroom scrubbing',0),(_binary '˚K8O\∆\ Lo•™kmÃü\Ÿ','Floor mopping & glass wiping',1),(_binary '˚K8O\∆\ Lo•™kmÃü\Ÿ','Dusting fans, lights & skirting',2);
/*!40000 ALTER TABLE `service_included_tasks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_pricing_additional_charges`
--

DROP TABLE IF EXISTS `service_pricing_additional_charges`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_pricing_additional_charges` (
  `pricing_version_id` binary(16) NOT NULL,
  `charge_amount` decimal(12,2) NOT NULL,
  `charge_name` varchar(80) NOT NULL,
  `charge_order` int NOT NULL,
  PRIMARY KEY (`pricing_version_id`,`charge_order`),
  CONSTRAINT `FKd44aphlbryw1i86nqg6ooe70h` FOREIGN KEY (`pricing_version_id`) REFERENCES `service_pricing_versions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_pricing_additional_charges`
--

LOCK TABLES `service_pricing_additional_charges` WRITE;
/*!40000 ALTER TABLE `service_pricing_additional_charges` DISABLE KEYS */;
/*!40000 ALTER TABLE `service_pricing_additional_charges` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_pricing_regional_adjustments`
--

DROP TABLE IF EXISTS `service_pricing_regional_adjustments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_pricing_regional_adjustments` (
  `pricing_version_id` binary(16) NOT NULL,
  `location_id` binary(16) NOT NULL,
  `adjustment_mode` enum('FIXED_AMOUNT','PERCENTAGE') NOT NULL,
  `adjustment_note` varchar(500) DEFAULT NULL,
  `adjustment_value` decimal(8,2) NOT NULL,
  `adjustment_order` int NOT NULL,
  PRIMARY KEY (`pricing_version_id`,`adjustment_order`),
  CONSTRAINT `FK40hu67x9bg5ms5k7htobtpf0l` FOREIGN KEY (`pricing_version_id`) REFERENCES `service_pricing_versions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_pricing_regional_adjustments`
--

LOCK TABLES `service_pricing_regional_adjustments` WRITE;
/*!40000 ALTER TABLE `service_pricing_regional_adjustments` DISABLE KEYS */;
/*!40000 ALTER TABLE `service_pricing_regional_adjustments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_pricing_versions`
--

DROP TABLE IF EXISTS `service_pricing_versions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_pricing_versions` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` binary(16) NOT NULL,
  `default_price` decimal(12,2) NOT NULL,
  `effective_from` date NOT NULL,
  `inspection_fee` decimal(12,2) DEFAULT NULL,
  `minimum_price` decimal(12,2) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `service_id` binary(16) NOT NULL,
  `starting_price` decimal(12,2) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_pricing_effective` (`service_id`,`effective_from`),
  KEY `ix_service_pricing_service_date` (`service_id`,`effective_from`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_pricing_versions`
--

LOCK TABLES `service_pricing_versions` WRITE;
/*!40000 ALTER TABLE `service_pricing_versions` DISABLE KEYS */;
/*!40000 ALTER TABLE `service_pricing_versions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `service_requirements`
--

DROP TABLE IF EXISTS `service_requirements`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `service_requirements` (
  `service_id` binary(16) NOT NULL,
  `requirement` varchar(200) NOT NULL,
  `requirement_order` int NOT NULL,
  PRIMARY KEY (`service_id`,`requirement_order`),
  CONSTRAINT `FKdrk4khthtxbvi5si58p5515gd` FOREIGN KEY (`service_id`) REFERENCES `services` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `service_requirements`
--

LOCK TABLES `service_requirements` WRITE;
/*!40000 ALTER TABLE `service_requirements` DISABLE KEYS */;
INSERT INTO `service_requirements` VALUES (_binary '\r•£æzAçÆí]˛ñß','Main water shut-off valve accessible',0),(_binary '6\‰\Ë\’S/K*®\œ¸$ \Òk\Á','Replacement hardware ready if upgrading',0),(_binary '8ã\\ÎrE.ù*Å\›¨\"\√','Keep fridge plugged in before technician arrives',0),(_binary '=	-lº\ÎLHô\n8\›\”f∂','Clear access beneath the indoor unit',0),(_binary '=	-lº\ÎLHô\n8\›\”f∂','Running water connection nearby',1),(_binary 'CQ\Ã¸∂\ÿDÉ¥∂\ﬂ\ﬂ\⁄','Pickup & destination floor details',0),(_binary '¢à\Â¢∏O\Z∏•ÉÖµΩÇ','Access to the DB box / breaker panel',0),(_binary '§K¯ä;Láy,\Ál\‡o|','Confirm no concealed pipes behind target wall',0),(_binary '\»+R\È\”%N˘ê¶4¯πØ˛¥','Preferred wall shade idea if available',0),(_binary '˚K8O\∆\ Lo•™kmÃü\Ÿ','Electricity and running water available',0);
/*!40000 ALTER TABLE `service_requirements` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `services`
--

DROP TABLE IF EXISTS `services`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `services` (
  `id` binary(16) NOT NULL,
  `category_slug` varchar(80) NOT NULL,
  `name` varchar(120) NOT NULL,
  `slug` varchar(140) NOT NULL,
  `description` varchar(2000) NOT NULL,
  `pricing_method` varchar(32) NOT NULL,
  `starting_price` decimal(12,2) DEFAULT NULL,
  `estimated_minutes` int DEFAULT NULL,
  `active` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` timestamp(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `warranty_eligible` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_services_slug` (`slug`),
  KEY `ix_services_category_active` (`category_slug`,`active`),
  KEY `ix_services_active_name` (`active`,`name`),
  CONSTRAINT `ck_services_duration` CHECK (((`estimated_minutes` is null) or (`estimated_minutes` > 0))),
  CONSTRAINT `ck_services_price` CHECK (((`starting_price` is null) or (`starting_price` >= 0)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `services`
--

LOCK TABLES `services` WRITE;
/*!40000 ALTER TABLE `services` DISABLE KEYS */;
INSERT INTO `services` VALUES (_binary '\r•£æzAçÆí]˛ñß','water-leakage-repair','Plumbing Leak & Faucet Repair','plumbing-leak-faucet-repair','Quick fix for dripping taps, leaking sink traps, loose angle valves, and minor pipe seepage.','STARTING_FROM',300.00,45,1,'2026-12-27 14:55:15.312021','2026-12-27 14:55:15.312021',_binary '\0'),(_binary '6\‰\Ë\’S/K*®\œ¸$ \Òk\Á','door-repair','Door, Lock & Hinge Repair','door-lock-hinge-repair','Fix misaligned wooden doors, jammed locks, loose hinges, and cabinet fittings cleanly.','STARTING_FROM',400.00,60,1,'2026-12-27 14:55:21.730116','2026-12-27 14:55:21.730116',_binary '\0'),(_binary '8ã\\ÎrE.ù*Å\›¨\"\√','refrigerator-repair','Refrigerator Inspection & Repair','refrigerator-inspection-repair','Diagnosis for cooling loss, unusual noise, ice buildup, thermostat, or compressor issues.','INSPECTION_REQUIRED',NULL,60,1,'2026-12-27 14:55:19.688845','2026-12-27 14:55:19.688845',_binary '\0'),(_binary '=	-lº\ÎLHô\n8\›\”f∂','ac-servicing','AC Jet Wash & Servicing','ac-jet-wash-servicing','Thorough indoor and outdoor unit cleaning, filter wash, drain check, and cooling performance test.','FIXED_PRICE',650.00,60,1,'2026-12-27 14:55:10.493192','2026-12-27 14:55:10.493192',_binary '\0'),(_binary 'CQ\Ã¸∂\ÿDÉ¥∂\ﬂ\ﬂ\⁄','home-shifting','Home Shifting & Packing','home-shifting-packing','Planned packing, careful loading, transport, and unloading for apartments and offices.','QUOTATION_REQUIRED',NULL,240,1,'2026-12-27 14:55:25.717626','2026-12-27 14:55:25.717626',_binary '\0'),(_binary '¢à\Â¢∏O\Z∏•ÉÖµΩÇ','electrical-wiring','Electrical Fault Check & Repair','electrical-fault-check-repair','Safe diagnosis and repair for tripped breakers, dead sockets, loose wiring, and switchboard faults.','STARTING_FROM',350.00,45,1,'2026-12-27 14:55:13.169313','2026-12-27 14:55:13.169313',_binary '\0'),(_binary '§K¯ä;Láy,\Ál\‡o|','wall-drilling','Wall Drilling & Shelf Mounting','wall-drilling-shelf-mounting','Accurate drilling and mounting for curtains, mirrors, shelves, TV brackets, and wall frames.','FIXED_PRICE',350.00,45,1,'2026-12-27 14:55:27.689051','2026-12-27 14:55:27.689051',_binary '\0'),(_binary '\»+R\È\”%N˘ê¶4¯πØ˛¥','interior-painting','Interior Wall Painting','interior-wall-painting','Clean putty touch-ups, priming, and smooth coat interior painting with floor protection.','QUOTATION_REQUIRED',NULL,240,1,'2026-12-27 14:55:23.731134','2026-12-27 14:55:23.731134',_binary '\0'),(_binary '˚K8O\∆\ Lo•™kmÃü\Ÿ','full-home-cleaning','Full Home Deep Cleaning','full-home-deep-cleaning','Detailed floor, bathroom, kitchen, window, and surface cleaning by an equipped team.','STARTING_FROM',2500.00,180,1,'2026-12-27 14:55:17.446639','2026-12-27 14:55:17.446639',_binary '\0');
/*!40000 ALTER TABLE `services` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `support_categories`
--

DROP TABLE IF EXISTS `support_categories`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `support_categories` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `display_order` int NOT NULL,
  `name` varchar(100) NOT NULL,
  `slug` varchar(120) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_support_category_slug` (`slug`),
  KEY `ix_support_category_active_order` (`active`,`display_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `support_categories`
--

LOCK TABLES `support_categories` WRITE;
/*!40000 ALTER TABLE `support_categories` DISABLE KEYS */;
/*!40000 ALTER TABLE `support_categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `support_priorities`
--

DROP TABLE IF EXISTS `support_priorities`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `support_priorities` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `code` varchar(24) NOT NULL,
  `name` varchar(80) NOT NULL,
  `response_target_minutes` int NOT NULL,
  `sort_order` int NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_support_priority_code` (`code`),
  KEY `ix_support_priority_active_order` (`active`,`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `support_priorities`
--

LOCK TABLES `support_priorities` WRITE;
/*!40000 ALTER TABLE `support_priorities` DISABLE KEYS */;
/*!40000 ALTER TABLE `support_priorities` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `support_ticket_evidence`
--

DROP TABLE IF EXISTS `support_ticket_evidence`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `support_ticket_evidence` (
  `id` binary(16) NOT NULL,
  `ticket_id` binary(16) NOT NULL,
  `uploaded_by` binary(16) NOT NULL,
  `storage_key` varchar(500) NOT NULL,
  `original_filename` varchar(240) NOT NULL,
  `content_type` varchar(100) NOT NULL,
  `size_bytes` bigint NOT NULL,
  `uploaded_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_support_evidence_storage_key` (`storage_key`),
  KEY `ix_support_evidence_ticket` (`ticket_id`,`uploaded_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `support_ticket_evidence`
--

LOCK TABLES `support_ticket_evidence` WRITE;
/*!40000 ALTER TABLE `support_ticket_evidence` DISABLE KEYS */;
/*!40000 ALTER TABLE `support_ticket_evidence` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `support_ticket_history`
--

DROP TABLE IF EXISTS `support_ticket_history`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `support_ticket_history` (
  `id` binary(16) NOT NULL,
  `action_type` varchar(32) NOT NULL,
  `actor_id` binary(16) NOT NULL,
  `new_value` varchar(150) DEFAULT NULL,
  `occurred_at` datetime(6) NOT NULL,
  `previous_value` varchar(100) DEFAULT NULL,
  `reason` varchar(1000) NOT NULL,
  `ticket_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_support_history_ticket_time` (`ticket_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `support_ticket_history`
--

LOCK TABLES `support_ticket_history` WRITE;
/*!40000 ALTER TABLE `support_ticket_history` DISABLE KEYS */;
/*!40000 ALTER TABLE `support_ticket_history` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `support_tickets`
--

DROP TABLE IF EXISTS `support_tickets`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `support_tickets` (
  `id` binary(16) NOT NULL,
  `assigned_agent_id` binary(16) DEFAULT NULL,
  `category_id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(5000) NOT NULL,
  `escalated` bit(1) NOT NULL,
  `escalated_at` datetime(6) DEFAULT NULL,
  `escalation_reason` varchar(500) DEFAULT NULL,
  `first_response_at` datetime(6) DEFAULT NULL,
  `priority_id` binary(16) NOT NULL,
  `requester_id` binary(16) NOT NULL,
  `resolved_at` datetime(6) DEFAULT NULL,
  `status` enum('CLOSED','IN_PROGRESS','OPEN','RESOLVED','WAITING_CUSTOMER') NOT NULL,
  `subject` varchar(180) NOT NULL,
  `ticket_reference` varchar(32) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `booking_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_support_ticket_reference` (`ticket_reference`),
  KEY `ix_support_ticket_status_created` (`status`,`created_at`),
  KEY `ix_support_ticket_assignee_status` (`assigned_agent_id`,`status`),
  KEY `ix_support_ticket_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `support_tickets`
--

LOCK TABLES `support_tickets` WRITE;
/*!40000 ALTER TABLE `support_tickets` DISABLE KEYS */;
/*!40000 ALTER TABLE `support_tickets` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_access_roles`
--

DROP TABLE IF EXISTS `user_access_roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_access_roles` (
  `id` binary(16) NOT NULL,
  `assigned_at` datetime(6) NOT NULL,
  `assigned_by` binary(16) NOT NULL,
  `role_id` binary(16) NOT NULL,
  `user_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_access_role` (`user_id`,`role_id`),
  KEY `FKny9n07nucth2bn1r9u8b25mk` (`role_id`),
  CONSTRAINT `FKny9n07nucth2bn1r9u8b25mk` FOREIGN KEY (`role_id`) REFERENCES `access_roles` (`id`),
  CONSTRAINT `FKo3pcskvh67mn83bsj0rcdart9` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_access_roles`
--

LOCK TABLES `user_access_roles` WRITE;
/*!40000 ALTER TABLE `user_access_roles` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_access_roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` binary(16) NOT NULL,
  `full_name` varchar(160) NOT NULL,
  `email` varchar(254) NOT NULL,
  `phone` varchar(24) DEFAULT NULL,
  `password_hash` varchar(100) NOT NULL,
  `role` varchar(32) NOT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'ACTIVE',
  `email_verified` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` timestamp(6) NOT NULL,
  `updated_at` timestamp(6) NOT NULL,
  `photo_url` varchar(1000) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  UNIQUE KEY `uk_users_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (_binary 'jRåÆYN∂åÃÄ\œ\˜ª','Md Emad bhuiyan','test.emad.991@gmail.com','+8801774671001','$2a$12$rmy6NLhkceyJIF87TWI7bu9sFkakqY5haOWXOEDKS.0OngOmOmVKW','CUSTOMER','ACTIVE',0,'2026-12-27 15:43:31.262777','2026-12-27 15:43:31.262777',NULL),(_binary 't\–/@]LæÅ\”hd?\Õ\}','BashaBondhu Admin','admin@gmail.com',NULL,'$2a$12$kTxX7sIbxpVoBKiEbdxCDeMEtj91gN7wqnf2yGZ1UCU/ffLGjZM86','ADMIN','ACTIVE',1,'2026-12-23 20:29:30.969493','2026-12-28 09:38:42.613945','https://res.cloudinary.com/mou66enp/image/upload/f_auto,q_auto,w_256,h_256,c_fill,g_face/v1798450721/bashabondhu/profile-images/741fd02f-405d-4cbe-81d3-68643fcdf07d.jpg'),(_binary '∆ó(æã8HËÜ∂&≤tò¶p','emad bhuiyan','emadbhuiyan9@gmail.com','+8801774671002','$2a$12$iJd9y27nLn9dQFUeJtm.AO8unSLMFhM5M9qwIeM43TRMwGglrzSC2','CUSTOMER','ACTIVE',0,'2026-12-27 21:23:07.033859','2026-12-27 21:23:07.033859',NULL);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `warranty_claims`
--

DROP TABLE IF EXISTS `warranty_claims`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `warranty_claims` (
  `id` binary(16) NOT NULL,
  `booking_id` binary(16) NOT NULL,
  `claim_reference` varchar(32) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `decision_reason` varchar(1500) DEFAULT NULL,
  `policy_duration_days` int NOT NULL,
  `policy_terms_snapshot` varchar(3000) NOT NULL,
  `provider_id` binary(16) DEFAULT NULL,
  `reason` varchar(2000) NOT NULL,
  `reviewed_at` datetime(6) DEFAULT NULL,
  `reviewed_by` binary(16) DEFAULT NULL,
  `service_id` binary(16) NOT NULL,
  `status` enum('APPROVED','REJECTED','SUBMITTED','UNDER_REVIEW') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_warranty_claim_booking_customer` (`booking_id`,`customer_id`),
  UNIQUE KEY `UK3448fssu8tuban7s1hjvqd5e3` (`claim_reference`),
  KEY `ix_warranty_claim_status_time` (`status`,`created_at`),
  KEY `ix_warranty_claim_booking` (`booking_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `warranty_claims`
--

LOCK TABLES `warranty_claims` WRITE;
/*!40000 ALTER TABLE `warranty_claims` DISABLE KEYS */;
/*!40000 ALTER TABLE `warranty_claims` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `warranty_policies`
--

DROP TABLE IF EXISTS `warranty_policies`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `warranty_policies` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `created_by` binary(16) NOT NULL,
  `duration_days` int NOT NULL,
  `effective_from` date NOT NULL,
  `service_id` binary(16) NOT NULL,
  `terms` varchar(3000) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_warranty_policy_service` (`service_id`),
  KEY `ix_warranty_policy_active_date` (`active`,`effective_from`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `warranty_policies`
--

LOCK TABLES `warranty_policies` WRITE;
/*!40000 ALTER TABLE `warranty_policies` DISABLE KEYS */;
/*!40000 ALTER TABLE `warranty_policies` ENABLE KEYS */;
UNLOCK TABLES;
SET @@SESSION.SQL_LOG_BIN = @MYSQLDUMP_TEMP_LOG_BIN;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-28 16:00:13
