package com.acme.salary.dto.response;

import java.util.List;

public record EmployeeMetadataResponse(
    List<String> departments,
    List<String> countries,
    List<String> roles,
    List<String> currencies,
    long totalHeadcount,
    long activeHeadcount
) {}
