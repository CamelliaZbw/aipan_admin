package net.xdclass.mapper;

import net.xdclass.model.AccountFileDO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 用户文件表 Mapper 接口
 * </p>
 *
 * @author zbw,
 * @since 2026-09-15
 */
public interface AccountFileMapper extends BaseMapper<AccountFileDO> {

    void insertFileBatch(@Param("accountFileDOS") List<AccountFileDO> accountFileDOS);
}
