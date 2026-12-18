CREATE TABLE delivery_tasks (
    id UUID PRIMARY KEY,
    allocation_id UUID NOT NULL UNIQUE REFERENCES allocations(id),
    collection_point_id UUID NOT NULL REFERENCES collection_points(id),
    shelter_id UUID NOT NULL REFERENCES shelters(id),
    volunteer_id UUID REFERENCES users(id),
    status VARCHAR(30) NOT NULL,
    claimed_at TIMESTAMP WITH TIME ZONE,
    picked_up_at TIMESTAMP WITH TIME ZONE,
    in_transit_at TIMESTAMP WITH TIME ZONE,
    delivered_at TIMESTAMP WITH TIME ZONE,
    confirmed_by UUID REFERENCES users(id),
    confirmed_at TIMESTAMP WITH TIME ZONE,
    confirmation_notes VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_delivery_tasks_status ON delivery_tasks (status);
CREATE INDEX idx_delivery_tasks_volunteer ON delivery_tasks (volunteer_id);
CREATE INDEX idx_delivery_tasks_shelter ON delivery_tasks (shelter_id);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(500) NOT NULL,
    reference_type VARCHAR(40),
    reference_id UUID,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_notifications_user_unread ON notifications (user_id, is_read, created_at DESC);
