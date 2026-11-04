package com.zby.service;


import org.springframework.web.multipart.MultipartFile;

public interface UploadFileService {
    String uploadFileImg(MultipartFile file) throws Exception;
}
