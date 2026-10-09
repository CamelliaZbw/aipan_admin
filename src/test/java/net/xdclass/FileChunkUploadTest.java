package net.xdclass;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import net.xdclass.controller.req.FileChunkInitTaskReq;
import net.xdclass.controller.req.FileChunkMergeReq;
import net.xdclass.dto.FileChunkDTO;
import net.xdclass.service.FileChunkService;
import net.xdclass.util.JsonUtil;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.entity.FileEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

@SpringBootTest
@Slf4j
public class FileChunkUploadTest {

    @Autowired
    private FileChunkService fileChunkService;

    private Long accountId = 2101301202645032962L;

    private String identifier = "ksuydfkmlpng";

    //分片文件地址
    private List<String> chunkFilePath = new ArrayList<>();
    //分片文件预签名URL
    private List<String> chunkUploadUrls = new ArrayList<>();
    //上传Id
    private String uploadId;
    //单一分片大小
    private final int chunksize = 1024*1024*5;

    @Test
    public void testCreateFileChunk() {
        String filePath = "/Users/camellia/Desktop/document/picture/34.png";

        File file = new File(filePath);

        int chunkNum = (int)Math.ceil(file.length()*1.0 / chunksize);

        log.info("chunkNum: {}", chunkNum);


        try(FileInputStream fis = new FileInputStream(file)){
            for(int i = 0 ; i < chunkNum ; i++){
                String chunkPath = filePath+".part"+(i+1);
                FileOutputStream fos = new FileOutputStream(chunkPath);
                byte[] buffer = new byte[chunksize];
                int fileRead = fis.read(buffer);
                fos.write(buffer, 0, fileRead);
                log.info("创建分片文件{}",chunkPath);
                chunkFilePath.add(chunkPath);
                fos.flush();
                fos.close();
            }
        }catch (Exception e){
            e.printStackTrace();
        }

        testInitFileChunk();
    }

    /**
     * 初始化文件分片上传任务
     */
    private void testInitFileChunk() {
        String filePath = "/Users/camellia/Desktop/document/picture/34.png";
        File file = new File(filePath);

        FileChunkInitTaskReq req = new FileChunkInitTaskReq();
        req.setAccountId(accountId);
        req.setIdentifier(identifier);
        req.setTotalSize(file.length());
        req.setChunkSize((long)chunksize);
        req.setFilename(file.getName());

        FileChunkDTO fileChunkDTO = fileChunkService.initFileChunkTask(req);
        uploadId = fileChunkDTO.getUploadId();
        log.info("uploadId: {}", uploadId);

        testGetFileChunkUploadUrls();
    }

    /**
     * 获取预签名Urls
     */
    private void testGetFileChunkUploadUrls() {
        for(int i = 0 ; i < chunkFilePath.size() ; i++){
            String url = fileChunkService.genPreSignUploadUrl(accountId, identifier, i+1);
            log.info("uploadurl: {}", url);
            chunkUploadUrls.add(url);
        }
        uploadChunk();
    }

    /**
     * 模拟前端上传分片文件到minio
     */
    @SneakyThrows
    private void uploadChunk() {
        CloseableHttpClient httpClient = HttpClients.createDefault();
        for(int i = 0 ; i < chunkUploadUrls.size() ; i++){
            String url = chunkUploadUrls.get(i);
            HttpPut httpPut = new HttpPut(url);
            httpPut.setHeader("Content-Type", "application/octet-stream");
            File ChunkFile = new File(chunkFilePath.get(i));
            FileEntity fileEntity = new FileEntity(ChunkFile);
            httpPut.setEntity(fileEntity);
            CloseableHttpResponse execute = httpClient.execute(httpPut);
            log.info("分片：{} 上传响应结果{}", i, JsonUtil.obj2Json(execute));
            httpPut.releaseConnection();
        }
    }

    @Test
    public void testMergeFileChunk() {
        FileChunkMergeReq req = new FileChunkMergeReq();
        req.setAccountId(accountId);
        req.setIdentifier(identifier);
        req.setParentId(2103846769866625025L);

        fileChunkService.mergeFileChunk(req);
    }

    @Test
    public void testFileChunkProgress() {
        FileChunkDTO fileChunkDTO = fileChunkService.listFileChunk(accountId, identifier);
        log.info("fileChunkDTO: {}", JsonUtil.obj2Json(fileChunkDTO));
    }


}
