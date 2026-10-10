CREATE TABLE course_events (
    number TEXT PRIMARY KEY,
    course_id UUID NOT NULL,
    return_status VARCHAR(30) NOT NULL,

    CONSTRAINT ck_events_number
        CHECK (number <> '' AND number = btrim(number)),

    CONSTRAINT fk_events_course
        FOREIGN KEY (course_id) REFERENCES courses(id),

    CONSTRAINT ck_events_status
        CHECK (return_status IN (
            'NAO_ENTREGUE',
            'ENTREGUE',
            'SEM_MATERIAIS_A_DEVOLVER'
        ))
);

CREATE TABLE event_items (
    event_number TEXT NOT NULL,
    material_code VARCHAR(100) NOT NULL,
    received_quantity INTEGER NOT NULL,
    distributed_quantity INTEGER NOT NULL,

    PRIMARY KEY (event_number, material_code),

    CONSTRAINT fk_items_event
        FOREIGN KEY (event_number) REFERENCES course_events(number),

    CONSTRAINT fk_items_material
        FOREIGN KEY (material_code) REFERENCES materials(code),

    CONSTRAINT ck_items_quantities
        CHECK (
            received_quantity >= 0
            AND distributed_quantity >= 0
            AND distributed_quantity <= received_quantity
        )
);
