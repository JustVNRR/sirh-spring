package com.sirh.modules.organization.presentation;

import com.sirh.modules.organization.application.dto.OrganizationDtos.DepartmentResponse;
import com.sirh.modules.organization.domain.Department;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DepartmentEndpoint {

    @GetMapping("/api/v1/referentials/departments")
    public List<DepartmentResponse> fetchDepartments() {
        return Arrays.stream(Department.values())
                .map(dept -> new DepartmentResponse(dept.name(), dept.getLabel()))
                .toList();
    }
}
