CREATE TABLE item_categories (
    id UUID PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    description VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE collection_points (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    manager_id UUID REFERENCES users(id),
    capacity_units INTEGER NOT NULL CHECK (capacity_units > 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_collection_points_manager ON collection_points (manager_id);
CREATE INDEX idx_collection_points_active ON collection_points (is_active);

CREATE TABLE donations (
    id UUID PRIMARY KEY,
    collection_point_id UUID NOT NULL REFERENCES collection_points(id),
    recorded_by UUID NOT NULL REFERENCES users(id),
    donor_name VARCHAR(150),
    donor_phone VARCHAR(30),
    notes VARCHAR(500),
    received_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_donations_cp ON donations (collection_point_id);
CREATE INDEX idx_donations_received_at ON donations (received_at DESC);

CREATE TABLE donation_items (
    id UUID PRIMARY KEY,
    donation_id UUID NOT NULL REFERENCES donations(id) ON DELETE CASCADE,
    category_id UUID NOT NULL REFERENCES item_categories(id),
    item_name VARCHAR(150) NOT NULL,
    size VARCHAR(40),
    condition VARCHAR(20) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    photo_url VARCHAR(500)
);

CREATE INDEX idx_donation_items_donation ON donation_items (donation_id);

CREATE TABLE inventory_stocks (
    id UUID PRIMARY KEY,
    collection_point_id UUID NOT NULL REFERENCES collection_points(id),
    category_id UUID NOT NULL REFERENCES item_categories(id),
    condition VARCHAR(20) NOT NULL,
    total_quantity INTEGER NOT NULL DEFAULT 0 CHECK (total_quantity >= 0),
    reserved_quantity INTEGER NOT NULL DEFAULT 0 CHECK (reserved_quantity >= 0),
    available_quantity INTEGER NOT NULL DEFAULT 0 CHECK (available_quantity >= 0),
    version BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_inventory_stock UNIQUE (collection_point_id, category_id, condition),
    CONSTRAINT chk_inventory_balance CHECK (available_quantity = total_quantity - reserved_quantity)
);

CREATE INDEX idx_inventory_stocks_cp ON inventory_stocks (collection_point_id);
CREATE INDEX idx_inventory_stocks_cat_cond ON inventory_stocks (category_id, condition);

CREATE TABLE inventory_events (
    id UUID PRIMARY KEY,
    inventory_stock_id UUID NOT NULL REFERENCES inventory_stocks(id),
    event_type VARCHAR(40) NOT NULL,
    quantity_delta INTEGER NOT NULL,
    resulting_total INTEGER NOT NULL,
    resulting_reserved INTEGER NOT NULL,
    resulting_available INTEGER NOT NULL,
    reference_type VARCHAR(40) NOT NULL,
    reference_id UUID,
    performed_by UUID NOT NULL REFERENCES users(id),
    notes VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_inventory_events_stock ON inventory_events (inventory_stock_id, created_at DESC);

INSERT INTO item_categories (id, code, name, unit, description, is_active, created_at, updated_at) VALUES
('11111111-1111-1111-1111-111111111101', 'BLANKET', 'Warm Blanket', 'PIECE', 'Heavy wool or fleece blankets', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('11111111-1111-1111-1111-111111111102', 'JACKET', 'Winter Jacket', 'PIECE', 'Insulated coats and jackets', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('11111111-1111-1111-1111-111111111103', 'CLOTHES', 'Warm Clothing', 'PACK', 'Sweaters, trousers, and layered clothing', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('11111111-1111-1111-1111-111111111104', 'THERMAL_WEAR', 'Thermal Wear', 'PACK', 'Thermal tops and bottoms', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('11111111-1111-1111-1111-111111111105', 'SOCKS_GLOVES', 'Socks & Gloves', 'PAIR', 'Woolen socks, gloves, and caps', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
