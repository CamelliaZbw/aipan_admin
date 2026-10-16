package net.xdclass.controller.req;

import lombok.Data;

import java.util.List;

@Data
public class FileRecycleReq {

    private Long accountId;

    private List<Long> fileIds;
}
