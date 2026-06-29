package com.example.clean.domain;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class CleaningResult {
    private Long id;
    private Long siteId;
    private Long cleaningItemId;
    private String itemName;
    private String assigneeName;
    private LocalDate executedDate;
    private String note;
    private LocalDateTime createdAt;
}
