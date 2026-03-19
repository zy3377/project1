package com.zy.zyaiagent.document.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentVectorizationMessage {
    private Long documentId;
    private Long versionId;
    private String objectKey;
    private String fileType;
}
