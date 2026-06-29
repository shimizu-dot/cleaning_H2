package com.example.clean.domain;

import lombok.Data;

@Data
public class Member {
    private Long id;
    private Long siteId;
    private String name;
    private int sortOrder;
}
