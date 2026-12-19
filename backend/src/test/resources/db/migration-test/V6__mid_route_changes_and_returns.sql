ALTER TABLE delivery_tasks
    DROP CONSTRAINT chk_delivery_tasks_status;

ALTER TABLE delivery_tasks
    ADD CONSTRAINT chk_delivery_tasks_status CHECK (
        status IN (
            'AVAILABLE',
            'CLAIMED',
            'PICKED_UP',
            'IN_TRANSIT',
            'DELIVERED',
            'CONFIRMED',
            'FAILED',
            'CANCELLED',
            'RETURN_REQUESTED',
            'RETURNED'
        )
    );

ALTER TABLE delivery_tasks
    ADD COLUMN returned_at TIMESTAMP WITH TIME ZONE;
