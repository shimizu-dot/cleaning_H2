package com.example.clean.domain;

import lombok.Data;

@Data
public class Site {
    private Long id;
    private Long contractorId;
    private String name;
    private int sortOrder;
}
