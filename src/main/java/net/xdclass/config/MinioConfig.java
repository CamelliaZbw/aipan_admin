package net.xdclass.config;

import io.minio.MinioClient;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "minio")
public class MinioConfig {

    @Value("endpoint")
    private String endpoint;

    @Value("access-key")
    private String accessKey;

    @Value("access-secret")
    private String accessSecret;

    @Value("bucket-name")
    private String bucketName;

    /**
     * 设置过期时间 为10分钟
     */
    private Long PRE_SING_URL_EXPIRE_TIME = 1000 * 60 * 10L;

//    @Bean
//    public MinioClient getMinioClient(){
//        return MinioClient.builder().endpoint(endpoint).credentials(accessKey,accessSecret).build();
//    }


}
