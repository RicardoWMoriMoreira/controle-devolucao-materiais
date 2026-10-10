package com.ricardo.materialsreturn.events.application.port.out;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ReportCatalog {

    Optional<String> findCourseName(UUID courseId);

    Map<String, String> findMaterialDescriptions(Set<String> materialCodes);
}
