package com.example.clean.domain;

import lombok.Data;

@Data
public class CleaningItem {
    private Long id;
    private Long siteId;
    private String name;
    private String cycle;
    private String comment;
    private Long assigneeMemberId;
    private String assignmentMethod;
    private int sortOrder;
}
