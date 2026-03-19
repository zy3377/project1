package com.zy.zyaiagent.document.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DocumentRequest {

    @NotBlank(message = "文档标题不能为空")
    private String title;

    private String description;

    @NotNull(message = "分类ID不能为空")
    private Long categoryId;
}