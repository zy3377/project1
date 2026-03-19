package com.zy.zyaiagent.document.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Data
@Table("categories")
public class CategoryEntity {
    @Id
    private Long id;

    private String name;
    private String description;
    private Long parentId;
    private Instant createdAt;
}

