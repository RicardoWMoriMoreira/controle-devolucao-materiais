package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.domain.Course;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "courses")
public class CourseJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, columnDefinition = "text")
    private String name;

    @ElementCollection
    @CollectionTable(
            name = "course_materials",
            joinColumns = @JoinColumn(name = "course_id")
    )
    @Column(name = "material_code", nullable = false, length = 100)
    private List<String> materialCodes = new ArrayList<>();

    protected CourseJpaEntity() {
    }

    public CourseJpaEntity(Course course) {
        this.id = course.getId();
        this.name = course.getName();
        this.materialCodes = new ArrayList<>(course.getMaterialCodes());
    }

    public Course toDomain() {
        return new Course(id, name, materialCodes);
    }

    public void applyComposition(Course updatedCourse) {
        if (!id.equals(updatedCourse.getId())) {
            throw new IllegalArgumentException(
                    "A composicao deve pertencer ao mesmo curso."
            );
        }

        materialCodes.clear();
        materialCodes.addAll(updatedCourse.getMaterialCodes());
    }
}
