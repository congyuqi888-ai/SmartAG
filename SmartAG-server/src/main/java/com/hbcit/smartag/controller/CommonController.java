package com.hbcit.smartag.controller;

import com.hbcit.smartag.result.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * 通用接口：目前只有文件上传（农事现场照片）。
 * 文件存到项目运行目录下的 uploads/，返回可直接访问的相对路径。
 */
@RestController
@RequestMapping("/api/common")
public class CommonController {

    @Value("${smartag.upload-dir:uploads}")
    private String uploadDir;

    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("上传文件为空");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')) : ".jpg";

        File dir = new File(uploadDir);
        if (!dir.exists() && !dir.mkdirs()) {
            return Result.error("上传目录创建失败");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
        try {
            file.transferTo(new File(dir, fileName).getAbsoluteFile());
        } catch (IOException e) {
            return Result.error("文件保存失败：" + e.getMessage());
        }
        // 前端 el-upload 直接把这个字符串当图片地址用
        return Result.success("/uploads/" + fileName);
    }
}
