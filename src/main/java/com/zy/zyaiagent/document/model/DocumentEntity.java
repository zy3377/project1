package com.zy.zyaiagent.document.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Data
@Table("documents")
public class DocumentEntity {
    @Id
    private Long id;

    private String title;
    private String description;

    private Long categoryId;

    /**
     * 最新版本号（方便列表/查询）
     */
    private Integer latestVersion;

    /**
     * 获取最新版本号
     */
    public Integer getLatestVersion() {
        return latestVersion;
    }

    /**
     * 设置最新版本号
     */
    public void setLatestVersion(Integer latestVersion) {
        this.latestVersion = latestVersion;
    }

    private Instant createdAt;
    private Instant updatedAt;
}

