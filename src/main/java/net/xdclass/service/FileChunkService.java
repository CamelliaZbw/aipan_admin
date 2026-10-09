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

    String genPreSignUploadUrl(Long accountId, String identifier, int partNumber);

    void mergeFileChunk(FileChunkMergeReq req);

    FileChunkDTO listFileChunk(Long accountId, String identifier);
}
