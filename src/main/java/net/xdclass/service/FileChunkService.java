package net.xdclass.service;

import net.xdclass.controller.req.FileChunkInitTaskReq;
import net.xdclass.controller.req.FileChunkMergeReq;
import net.xdclass.dto.FileChunkDTO;

public interface FileChunkService {
    /**
     * 初始化文件分片上传任务
     * @param req
     * @return
     */
    FileChunkDTO initFileChunkTask(FileChunkInitTaskReq req);

    /**
     * 获取预签名URL
     * @param accountId
     * @param identifier
     * @param partNumber
     * @return
     */
    String genPreSignUploadUrl(Long accountId, String identifier, int partNumber);

    /**
     * 合并分片
     * @param req
     */
    void mergeFileChunk(FileChunkMergeReq req);

    /**
     * 获取上传进度
     * @param accountId
     * @param identifier
     * @return
     */
    FileChunkDTO listFileChunk(Long accountId, String identifier);
}
