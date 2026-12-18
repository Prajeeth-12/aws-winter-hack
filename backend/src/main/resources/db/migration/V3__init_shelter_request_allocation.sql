CREATE TABLE shelters (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    location GEOGRAPHY(Point, 4326) GENERATED ALWAYS AS (
        ST_SetSRID(ST_MakePoint(longitude, latitude), 4326)::geography
    ) STORED,
    manager_id UUID REFERENCES users(id),
    capacity INTEGER NOT NULL CHECK (capacity > 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_shelters_location ON shelters USING GIST (location);
CREATE INDEX idx_shelters_manager ON shelters (manager_id);
CREATE INDEX idx_shelters_active ON shelters (is_active);

CREATE TABLE shelter_requests (
    id UUID PRIMARY KEY,
    shelter_id UUID NOT NULL REFERENCES shelters(id),
    requested_by UUID NOT NULL REFERENCES users(id),
    category_id UUID NOT NULL REFERENCES item_categories(id),
    requested_quantity INTEGER NOT NULL CHECK (requested_quantity > 0),
    allocated_quantity INTEGER NOT NULL DEFAULT 0 CHECK (allocated_quantity >= 0),
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    needed_by TIMESTAMPTZ,
    notes VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_shelter_request_qty CHECK (allocated_quantity <= requested_quantity)
);

CREATE INDEX idx_shelter_requests_shelter ON shelter_requests (shelter_id);
CREATE INDEX idx_shelter_requests_status_priority ON shelter_requests (status, priority);

CREATE TABLE allocations (
    id UUID PRIMARY KEY,
    shelter_request_id UUID NOT NULL REFERENCES shelter_requests(id),
    collection_point_id UUID NOT NULL REFERENCES collection_points(id),
    inventory_stock_id UUID NOT NULL REFERENCES inventory_stocks(id),
    allocated_quantity INTEGER NOT NULL CHECK (allocated_quantity > 0),
    distance_km DOUBLE PRECISION NOT NULL CHECK (distance_km >= 0),
    status VARCHAR(30) NOT NULL,
    allocated_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_allocations_request ON allocations (shelter_request_id);
CREATE INDEX idx_allocations_cp ON allocations (collection_point_id);
CREATE INDEX idx_allocations_status ON allocations (status);
