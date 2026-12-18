ALTER TABLE users
    ADD CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'COLLECTION_MANAGER', 'SHELTER_MANAGER', 'DELIVERY_VOLUNTEER'));

ALTER TABLE donation_items
    ADD CONSTRAINT chk_donation_items_condition CHECK (condition IN ('GOOD', 'FAIR', 'DAMAGED'));

ALTER TABLE inventory_stocks
    ADD CONSTRAINT chk_inventory_stocks_condition CHECK (condition IN ('GOOD', 'FAIR', 'DAMAGED'));

ALTER TABLE shelter_requests
    ADD CONSTRAINT chk_shelter_requests_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT'));

ALTER TABLE shelter_requests
    ADD CONSTRAINT chk_shelter_requests_status CHECK (status IN ('OPEN', 'PARTIALLY_ALLOCATED', 'FULLY_ALLOCATED', 'IN_DELIVERY', 'FULFILLED', 'CANCELLED'));

ALTER TABLE allocations
    ADD CONSTRAINT chk_allocations_status CHECK (status IN ('RESERVED', 'READY_FOR_PICKUP', 'DISPATCHED', 'DELIVERED', 'CANCELLED'));

ALTER TABLE delivery_tasks
    ADD CONSTRAINT chk_delivery_tasks_status CHECK (status IN ('AVAILABLE', 'CLAIMED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'CONFIRMED', 'FAILED', 'CANCELLED'));

CREATE INDEX idx_donations_recorded_by ON donations (recorded_by);
CREATE INDEX idx_allocations_stock ON allocations (inventory_stock_id);
CREATE INDEX idx_delivery_tasks_cp ON delivery_tasks (collection_point_id);
