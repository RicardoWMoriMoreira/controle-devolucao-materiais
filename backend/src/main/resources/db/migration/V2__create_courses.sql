CREATE TABLE courses (
    id UUID PRIMARY KEY,
    name TEXT NOT NULL,

    CONSTRAINT ck_courses_name
        CHECK (btrim(name) <> '')
);

CREATE TABLE course_materials (
    course_id UUID NOT NULL,
    material_code VARCHAR(100) NOT NULL,

    PRIMARY KEY (course_id, material_code),

    CONSTRAINT fk_course_materials_course
        FOREIGN KEY (course_id) REFERENCES courses(id),

    CONSTRAINT fk_course_materials_material
        FOREIGN KEY (material_code) REFERENCES materials(code)
);
