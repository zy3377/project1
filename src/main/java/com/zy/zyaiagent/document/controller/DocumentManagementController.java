package com.zy.zyaiagent.document.controller;

import com.zy.zyaiagent.document.model.*;
import com.zy.zyaiagent.document.service.DocumentService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 文档管理模块 REST（最小可跑通版）
 */
@RestController
@RequestMapping("/doc")
public class DocumentManagementController {

    @Resource
    private DocumentService documentService;

    @PostMapping("/documents")
    public Mono<DocumentEntity> createDocument(@RequestBody DocumentRequest request) {
        return documentService.createDocument(request.getTitle(), request.getDescription(), request.getCategoryId());
    }

    @GetMapping("/documents/{id}")
    public Mono<DocumentEntity> getDocument(@PathVariable Long id) {
        return documentService.getDocument(id);
    }

    @GetMapping("/documents")
    public Flux<DocumentEntity> listDocuments() {
        return documentService.listDocuments();
    }

    @DeleteMapping("/documents/{id}")
    public Mono<Void> deleteDocument(@PathVariable Long id) {
        return documentService.deleteDocument(id);
    }

    /**
     * 上传文档版本（浏览器 FormData 调用，multipart/form-data，字段名为 file）
     */
    @PostMapping(value = "/documents/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<DocumentVersionEntity> uploadVersion(@PathVariable Long id,
                                                     @RequestPart("file") MultipartFile file) {
        return documentService.uploadNewVersion(id, file);
    }

    @GetMapping("/documents/{id}/versions")
    public Flux<DocumentVersionEntity> listVersions(@PathVariable Long id) {
        return documentService.listVersions(id);
    }

    @GetMapping("/documents/{id}/versions/{version}")
    public Mono<ResponseEntity<DocumentVersionEntity>> getVersion(@PathVariable Long id,
                                                                  @PathVariable Integer version) {
        return documentService.getVersion(id, version)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping("/documents/{id}/versions/latest")
    public Mono<ResponseEntity<DocumentVersionEntity>> getLatestVersion(@PathVariable Long id) {
        return documentService.getLatestVersion(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping("/documents/hot")
    public Flux<DocumentEntity> getHotDocuments(@RequestParam(defaultValue = "10") int limit) {
        return documentService.getHotDocuments(limit);
    }

    @GetMapping("/categories")
    public Flux<CategoryEntity> listCategories() {
        return documentService.listCategories();
    }

    @GetMapping("/categories/{id}")
    public Mono<ResponseEntity<CategoryEntity>> getCategory(@PathVariable Long id) {
        return documentService.getCategory(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PostMapping("/categories")
    public Mono<CategoryEntity> createCategory(
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Long parentId) {
        return documentService.createCategory(name, description, parentId);
    }

    @DeleteMapping("/categories/{id}")
    public Mono<Void> deleteCategory(@PathVariable Long id) {
        return documentService.deleteCategory(id);
    }

    @GetMapping("/tags")
    public Flux<TagEntity> listTags() {
        return documentService.listTags();
    }

    @GetMapping("/tags/{id}")
    public Mono<ResponseEntity<TagEntity>> getTag(@PathVariable Long id) {
        return documentService.getTag(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PostMapping("/tags")
    public Mono<TagEntity> createTag(@RequestParam String name) {
        return documentService.createTag(name);
    }

    @DeleteMapping("/tags/{id}")
    public Mono<Void> deleteTag(@PathVariable Long id) {
        return documentService.deleteTag(id);
    }

    @GetMapping("/documents/{id}/tags")
    public Flux<TagEntity> getDocumentTags(@PathVariable Long id) {
        return documentService.getDocumentTags(id);
    }

    @PostMapping("/documents/{id}/tags")
    public Mono<Void> addTagToDocument(
            @PathVariable Long id,
            @RequestParam String tagName) {
        return documentService.addTagToDocument(id, tagName);
    }

    @DeleteMapping("/documents/{id}/tags/{tagId}")
    public Mono<Void> removeTagFromDocument(
            @PathVariable Long id,
            @PathVariable Long tagId) {
        return documentService.removeTagFromDocument(id, tagId);
    }

    @PutMapping("/documents/{id}/tags")
    public Mono<Void> setDocumentTags(
            @PathVariable Long id,
            @RequestBody List<String> tagNames) {
        return documentService.setDocumentTags(id, tagNames);
    }

    @GetMapping("/documents/search")
    public Flux<DocumentEntity> searchDocuments(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) List<String> tags) {
        return documentService.searchDocuments(keyword, categoryId, tags);
    }

    /**
     * 下载指定文档版本（流式下载）
     *
     * @param id 文档 ID
     * @param version 版本号
     * @param response HTTP 响应
     */
    @GetMapping("/documents/{id}/versions/{version}/download")
    public void downloadVersion(@PathVariable Long id,
                                @PathVariable Integer version,
                                HttpServletResponse response) throws IOException {
        // 获取文档版本信息（阻塞式）
        DocumentVersionEntity versionEntity = documentService.getVersion(id, version)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Document version not found")))
                .block();
        
        String originalFilename = versionEntity.getOriginalFilename();
        String fileType = versionEntity.getFileType();
        
        // 使用数据库中保存的 fileType（上传时的原始类型）
        if (fileType != null && !fileType.isEmpty()) {
            response.setContentType(fileType);
        } else {
            // 如果 fileType 为空，根据文件扩展名判断
            if (originalFilename != null && !originalFilename.isEmpty()) {
                String lowerName = originalFilename.toLowerCase();
                if (lowerName.endsWith(".pdf")) {
                    response.setContentType(MediaType.APPLICATION_PDF_VALUE);
                } else if (lowerName.endsWith(".docx")) {
                    response.setContentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
                } else if (lowerName.endsWith(".doc")) {
                    response.setContentType("application/msword");
                } else if (lowerName.endsWith(".md")) {
                    response.setContentType("text/markdown");
                } else if (lowerName.endsWith(".txt")) {
                    response.setContentType(MediaType.TEXT_PLAIN_VALUE);
                } else {
                    response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
                }
            } else {
                response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            }
        }
        
        String filename = originalFilename != null ? originalFilename : "document_" + id + "_v" + version;
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"");
        
        // 从 MinIO 读取流并写入响应（源文件流）
        try (InputStream inputStream = documentService.downloadVersionStream(id, version)) {
            inputStream.transferTo(response.getOutputStream());
            response.getOutputStream().flush();
        }
    }
}

