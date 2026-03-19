package com.zy.zyaiagent.document.service;

import io.minio.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

@Service
@RequiredArgsConstructor
@Slf4j
public class MinioObjectStorageService {

    private final MinioClient minioClient;

    @Value("${document.storage.bucket:documents}")
    private String bucketName;

    @PostConstruct
    public void init() {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                log.info("创建 MinIO bucket: {}", bucketName);
            } else {
                log.info("MinIO bucket 已存在：{}", bucketName);
            }
        } catch (Exception e) {
            log.error("初始化 MinIO bucket 失败", e);
            throw new RuntimeException("初始化 MinIO bucket 失败", e);
        }
    }

    public void putObject(String objectKey, InputStream inputStream, long size, String contentType) {
        try {
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .stream(inputStream, size, -1)
                    .contentType(contentType)
                    .build()
            );
        } catch (Exception e) {
            throw new RuntimeException("上传对象失败", e);
        }
    }

    public InputStream getObject(String objectKey) {
        try {
            return minioClient.getObject(
                GetObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .build()
            );
        } catch (Exception e) {
            throw new RuntimeException("获取对象失败", e);
        }
    }

    public Mono<String> getFileContent(String objectKey) {
        return Mono.fromCallable(() -> {
            try (InputStream inputStream = getObject(objectKey);
                 Scanner scanner = new Scanner(inputStream, StandardCharsets.UTF_8.name())) {
                scanner.useDelimiter("\\A");
                return scanner.hasNext() ? scanner.next() : "";
            } catch (Exception e) {
                log.error("读取文件内容失败：objectKey={}", objectKey, e);
                throw new RuntimeException("读取文件内容失败", e);
            }
        });
    }
}

