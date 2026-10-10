CREATE TABLE materials (
    code VARCHAR(100) PRIMARY KEY,
    description TEXT NOT NULL,
    type VARCHAR(20) NOT NULL,

    CONSTRAINT ck_materials_code
        CHECK (code <> '' AND code = btrim(code)),

    CONSTRAINT ck_materials_description
        CHECK (btrim(description) <> ''),

    CONSTRAINT ck_materials_type
        CHECK (type IN ('APOSTILA', 'KIT_ESTOJO'))
);
