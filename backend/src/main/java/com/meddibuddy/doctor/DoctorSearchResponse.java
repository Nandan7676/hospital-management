package com.meddibuddy.doctor;

import java.util.List;

public record DoctorSearchResponse(
        List<DoctorDto> items,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
