CREATE TABLE services (
    id BINARY(16) NOT NULL,
    category_slug VARCHAR(80) NOT NULL,
    name VARCHAR(120) NOT NULL,
    slug VARCHAR(140) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    pricing_method VARCHAR(32) NOT NULL,
    starting_price DECIMAL(12,2) NULL,
    estimated_minutes INT NULL,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_services PRIMARY KEY (id),
    CONSTRAINT uk_services_slug UNIQUE (slug),
    CONSTRAINT ck_services_price CHECK (starting_price IS NULL OR starting_price >= 0),
    CONSTRAINT ck_services_duration CHECK (estimated_minutes IS NULL OR estimated_minutes > 0)
);
CREATE INDEX ix_services_category_active ON services (category_slug, active);
CREATE INDEX ix_services_active_name ON services (active, name);
