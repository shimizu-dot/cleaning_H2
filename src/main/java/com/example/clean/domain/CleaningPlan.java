package com.example.clean.domain;

import lombok.Data;

import java.time.LocalDate;

@Data
public class CleaningPlan {
    private Long id;
    private Long siteId;
    private String periodType;
    private LocalDate startDate;
}
