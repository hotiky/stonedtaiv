package com.yys.util;

import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.errors.MinioException;
import io.minio.messages.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

@Component
public class MinioUtil {
    private static final Logger logger = LoggerFactory.getLogger(MinioUtil.class);

    @Autowired
    private MinioClient minioClient;

    public boolean deleteFilePath(String bucketName, String prefix) {
        try {
            // 列出存储桶中所有对象
            Iterable<Result<Item>> myObjects = minioClient.listObjects(ListObjectsArgs.builder()
                    .bucket(bucketName)
                    .prefix(prefix)  // 过滤出前缀匹配的对象
                    .recursive(true) // 设置递归模式
                    .build());

            // 遍历所有对象并删除
            for (Result<Item> item : myObjects) {
                // 获取对象信息
                Item object = item.get();
                String objectName = object.objectName();

                // 删除对象
                minioClient.removeObject(RemoveObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .build());
            }

            return true; // 所有操作完成返回true
        } catch (MinioException | IOException | NoSuchAlgorithmException | InvalidKeyException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteFileByPath(String fullPath) {
        if (fullPath == null || !fullPath.startsWith("/")) {
            logger.warn("MinIO 路径格式非法: {}", fullPath);
            return false;
        }

        try {
            // 去掉前缀的 "/" 再以 "/" 分割
            String[] parts = fullPath.substring(1).split("/", 2);
            if (parts.length != 2) {
                logger.warn("MinIO 路径无法解析: {}", fullPath);
                return false;
            }

            String bucketName = parts[0];
            String objectName = parts[1];

            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());

            return true;
        } catch (Exception e) {
            logger.error("删除 MinIO 文件失败: {}", fullPath, e);
            return false;
        }
    }



}
