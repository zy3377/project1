package com.zy.zyaiagent.document.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Data
@Table("document_tags")
public class DocumentTagEntity {
    @Id
    private Long id;

    private Long documentId;
    private Long tagId;
}

