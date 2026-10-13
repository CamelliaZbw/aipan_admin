package net.xdclass.mapper;

import net.xdclass.model.FileDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * <p>
 * 用户文件表 Mapper 接口
 * </p>
 *
 * @author zbw,
 * @since 2026-09-15
 */
public interface FileMapper extends BaseMapper<FileDO> {

    void insertFileBatch(List<FileDO> fileDOS);
}
