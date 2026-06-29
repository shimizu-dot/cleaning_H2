package com.example.clean.domain;

import lombok.Data;

@Data
public class Contractor {
    private Long id;
    private String name;
    private String username;
    private String passwordHash;
    private String themeMode;
    private String languageCode;
}
