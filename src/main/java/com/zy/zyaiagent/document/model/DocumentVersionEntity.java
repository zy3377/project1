package com.zy.zyaiagent.document.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Data
@Table("document_versions")
public class DocumentVersionEntity {
    @Id
    private Long id;

    private Long documentId;

    private Integer versionNumber;

    private String originalFilename;

    private String fileType;

    private Long sizeBytes;

    private String objectKey;

    private String filePath;

    private String status;

    private Instant createdAt;

    private Instant updatedAt;
}

