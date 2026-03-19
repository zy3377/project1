package com.zy.zyaiagent.document.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Data
@Table("tags")
public class TagEntity {
    @Id
    private Long id;

    private String name;
}

