package net.xdclass.controller;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import net.xdclass.config.MinioConfig;
import net.xdclass.util.CommonUtil;
import net.xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@RestController
@RequestMapping("/api/v1/test")
public class testController {
    @Autowired
    private MinioConfig minioConfig;

//    @Autowired
//    private MinioClient minioClient;

    @PostMapping("/upload")
    public JsonData upload(@RequestParam("file") MultipartFile file){
        String filename = CommonUtil.getFilePath(file.getOriginalFilename());
        //读取文件流 上传到minio中
        try{
            InputStream inputStream = file.getInputStream();
//            minioClient.putObject(PutObjectArgs.builder().bucket(minioConfig.getBucketName())
//                    .object(filename)
//                    .stream(inputStream, inputStream.available(), -1)
//                    .build());
        } catch (Exception e) {
            e.printStackTrace();
        }
        String url = minioConfig.getEndpoint() + "/" + minioConfig.getBucketName() + "/" + filename;
        return JsonData.buildSuccess(url);
    }
}
