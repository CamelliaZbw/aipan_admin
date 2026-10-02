package net.xdclass.component;

import com.amazonaws.HttpMethod;
import com.amazonaws.services.s3.AmazonS3Client;
import com.amazonaws.services.s3.model.*;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.fileupload.IOUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class MinIOFileStoreEngine implements StoreEngine {

    @Resource
    private AmazonS3Client amazonS3Client;

    // 缓存 bucket 存在性
    private final Map<String, Boolean> bucketCache = new ConcurrentHashMap<>();

    /**
     * 检查 bucket 是否存在
     *
     * @param bucketName bucket 名称
     * @return 如果 bucket 存在返回 true，否则返回 false
     */
    @Override
    public boolean bucketExists(String bucketName) {
        return bucketCache.computeIfAbsent(bucketName, key -> amazonS3Client.doesBucketExistV2(key));
    }

    /**
     * 删除 bucket
     *
     * @param bucketName bucket 名称
     * @return 如果删除成功返回 true，否则返回 false
     */
    @Override
    public boolean removeBucket(String bucketName) {
        if (bucketExists(bucketName)) {
            try {
                amazonS3Client.deleteBucket(bucketName);
                bucketCache.remove(bucketName);
                return true;
            } catch (Exception e) {
                log.error("删除 bucket {} 失败: {}", bucketName, e.getMessage(), e);
            }
        }
        return false;
    }

    /**
     * 创建 bucket
     *
     * @param bucketName bucket 名称
     */
    @Override
    public void createBucket(String bucketName) {
        log.info("创建 bucket: {}", bucketName);
        if (!bucketExists(bucketName)) {
            try {
                amazonS3Client.createBucket(bucketName);
                bucketCache.put(bucketName, true);
            } catch (Exception e) {
                log.error("创建 bucket {} 失败: {}", bucketName, e.getMessage(), e);
            }
        } else {
            log.info("bucket 已存在");
        }
    }

    /**
     * 获取所有 bucket 列表
     *
     * @return bucket 列表
     */
    @Override
    public List<Bucket> getAllBucket() {
        return amazonS3Client.listBuckets();
    }

    /**
     * 列出 bucket 中的所有对象
     *
     * @param bucketName bucket 名称
     * @return 对象列表
     */
    @Override
    public List<S3ObjectSummary> listObjects(String bucketName) {
        if (bucketExists(bucketName)) {
            return amazonS3Client.listObjects(bucketName).getObjectSummaries();
        }
        return List.of();
    }

    /**
     * 检查对象是否存在
     *
     * @param bucketName bucket 名称
     * @param objectKey  对象键
     * @return 如果对象存在返回 true，否则返回 false
     */
    @Override
    public boolean doesObjectExist(String bucketName, String objectKey) {
        if (bucketExists(bucketName)) {
            return amazonS3Client.doesObjectExist(bucketName, objectKey);
        }
        return false;
    }

    /**
     * 上传本地文件到 bucket
     *
     * @param bucketName bucket 名称
     * @param objectKey  对象键
     * @param localFileName 本地文件路径
     * @return 如果上传成功返回 true，否则返回 false
     */
    @Override
    public boolean upload(String bucketName, String objectKey, String localFileName) {
        if (bucketExists(bucketName)) {
            try {
                amazonS3Client.putObject(bucketName, objectKey, new File(localFileName));
                return true;
            } catch (Exception e) {
                log.error("上传文件到 bucket {} 失败: {}", bucketName, e.getMessage(), e);
            }
        }
        return false;
    }

    /**
     * 上传 MultipartFile 到 bucket
     *
     * @param bucketName bucket 名称
     * @param objectKey  对象键
     * @param file       MultipartFile 对象
     * @return 如果上传成功返回 true，否则返回 false
     */
    @Override
    public boolean upload(String bucketName, String objectKey, MultipartFile file) {
        if (bucketExists(bucketName)) {
            try {
                ObjectMetadata objectMetadata = new ObjectMetadata();
                objectMetadata.setContentType(file.getContentType());
                objectMetadata.setContentLength(file.getSize());
                amazonS3Client.putObject(bucketName, objectKey, file.getInputStream(), objectMetadata);
                return true;
            } catch (Exception e) {
                log.error("上传文件到 bucket {} 失败: {}", bucketName, e.getMessage(), e);
            }
        }
        return false;
    }

    /**
     * 删除 bucket 中的对象
     *
     * @param bucketName bucket 名称
     * @param objectKey  对象键
     * @return 如果删除成功返回 true，否则返回 false
     */
    @Override
    public boolean delete(String bucketName, String objectKey) {
        if (bucketExists(bucketName)) {
            try {
                amazonS3Client.deleteObject(bucketName, objectKey);
                return true;
            } catch (Exception e) {
                log.error("删除 bucket {} 中的对象 {} 失败: {}", bucketName, objectKey, e.getMessage(), e);
            }
        }
        return false;
    }

    /**
     * 获取对象的下载 URL
     *
     * @param bucketName bucket 名称
     * @param objectKey  对象键
     * @param timeout    过期时间
     * @param unit       时间单位
     * @return 下载 URL 字符串
     */
    @Override
    public String getDownloadUrl(String bucketName, String objectKey, long timeout, TimeUnit unit) {
        try {
            Date expiration = new Date(System.currentTimeMillis() + unit.toMillis(timeout));
            return amazonS3Client.generatePresignedUrl(bucketName, objectKey, expiration).toString();
        } catch (Exception e) {
            log.error("生成 bucket {} 中对象 {} 的下载 URL 失败: {}", bucketName, objectKey, e.getMessage(), e);
            return null;
        }
    }

    /**
     * 下载对象到 HttpServletResponse
     *
     * @param bucketName bucket 名称
     * @param objectKey  对象键
     * @param response   HttpServletResponse 对象
     */
    @Override
    public void download2Response(String bucketName, String objectKey, HttpServletResponse response) {
        try (S3Object s3Object = amazonS3Client.getObject(bucketName, objectKey)) {
            response.setHeader("Content-Disposition", "attachment;filename=" + objectKey.substring(objectKey.lastIndexOf("/") + 1));
            response.setContentType("application/force-download");
            response.setCharacterEncoding("UTF-8");
            IOUtils.copy(s3Object.getObjectContent(), response.getOutputStream());
        } catch (IOException e) {
            log.error("下载 bucket {} 中对象 {} 失败: {}", bucketName, objectKey, e.getMessage(), e);
        }
    }

    /**
     * 查询分片数据
     * @param bucketName 存储桶名称
     * @param objectKey 对象名称
     * @param uploadId 分片上传ID
     * @return 分片列表对象
     */
    @Override
    public PartListing listMultipart(String bucketName, String objectKey, String uploadId) {
        try {
            ListPartsRequest request = new ListPartsRequest(bucketName, objectKey, uploadId);
            PartListing partListing = amazonS3Client.listParts(request);
            return partListing;
        } catch (Exception e) {
            log.error("errmsg: {}" ,e.getMessage(), e);
            return null;
        }
    }

    /**
     * 1-初始化分片上传任务,获取uploadId,如果初始化时有 uploadId，说明是断点续传，不能重新生成 uploadId
     * @param bucketName 存储桶名称
     * @param objectKey 对象名称
     * @param metadata 对象元数据
     * @return 初始化分片上传结果对象，包含uploadId等信息
     */
    @Override
    public InitiateMultipartUploadResult initMultipartUploadTask(String bucketName, String objectKey, ObjectMetadata metadata) {
        try {
            InitiateMultipartUploadRequest request = new InitiateMultipartUploadRequest(bucketName, objectKey, metadata);
            InitiateMultipartUploadResult result = amazonS3Client.initiateMultipartUpload(request);
            return result;
        } catch (Exception e) {
            log.error("errmsg: {}" ,e.getMessage(), e);
            return null;
        }
    }

    /**
     * 2-生成分片上传地址，返回给前端
     * @param bucketName 存储桶名称
     * @param objectKey 对象名称
     * @param httpMethod HTTP方法，如GET、PUT等
     * @param expiration 签名过期时间
     * @param params 签名中包含的参数
     * @return 生成的预签名URL
     */
    @Override
    public URL genePreSignedUrl(String bucketName, String objectKey, HttpMethod httpMethod, Date expiration, Map<String, Object> params) {
        try {
            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucketName, objectKey,httpMethod)
                    .withExpiration(expiration);

            for (Map.Entry<String, Object> entry : params.entrySet()) {
                request.addRequestParameter(entry.getKey(), entry.getValue().toString());
            }

            // 生成预签名URL
            URL url = amazonS3Client.generatePresignedUrl(request);
            return url;
        } catch (Exception e) {
            log.error("errmsg: {}" ,e.getMessage(), e);
            return null;
        }

    }

    /**
     * 3-合并分片
     * @param bucketName 存储桶名称
     * @param objectKey 对象名称
     * @param uploadId 分片上传ID
     * @param partETags 分片ETag列表，用于验证分片的完整性
     * @return 完成分片上传结果对象
     */
    @Override
    public CompleteMultipartUploadResult mergeChunks(String bucketName, String objectKey, String uploadId, List<PartETag> partETags) {
        CompleteMultipartUploadRequest req = new CompleteMultipartUploadRequest(bucketName, objectKey, uploadId, partETags);
        CompleteMultipartUploadResult result = amazonS3Client.completeMultipartUpload(req);
        return result;

    }
}
