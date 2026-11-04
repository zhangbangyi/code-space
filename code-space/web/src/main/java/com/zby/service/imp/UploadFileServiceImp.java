package com.zby.service.imp;

import com.zby.common.minio.MinioFuntion;
import com.zby.common.minio.MinioPojo;
import com.zby.service.UploadFileService;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

/**
 * @author wuyanzhu
 */
@Slf4j
@Service
public class UploadFileServiceImp implements UploadFileService {
    private static final String BUCKET_KEY = "temporary";

    @Autowired
    private MinioPojo minioPojo;
    @Autowired
    private MinioClient minioClient;
    @Autowired
    private MinioFuntion minioFuntion;

    @Override
    public String uploadFileImg(MultipartFile file) {
//        临时上传图片操作
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("文件为空");
        }
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new IllegalArgumentException("头像不能超过2MB");
        }
        if (file.getContentType() == null || !file.getContentType().startsWith("image/")) {
            throw new IllegalArgumentException("头像必须是图片文件");
        }
        String bucketName = minioFuntion.getBucketName(BUCKET_KEY);
        try {

            minioFuntion.ensureBucketExists(BUCKET_KEY);

//        设置文件名
            String fileName = UUID.randomUUID() + "-" + file.getOriginalFilename();
//        上传文件
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(fileName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build());
            return String.join("/",
                    minioPojo.getEndpoint(),
                    bucketName,
                    fileName
            );

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            // 记录完整堆栈，否则上层只会看到“图片上传失败”，
            // 无法判断是 MinIO 不可达、凭证错误还是桶权限问题。
            log.error("图片上传失败: endpoint={}, bucket={}, object={}, size={}B",
                    minioPojo.getEndpoint(), bucketName, file.getOriginalFilename(), file.getSize(), e);
            throw new RuntimeException("图片上传失败", e);
        }
    }


}






