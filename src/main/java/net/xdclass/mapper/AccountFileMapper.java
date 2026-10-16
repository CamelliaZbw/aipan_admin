package net.xdclass.mapper;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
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

    /**
     * 获取所有的删除文件
     * @param accountId
     * @param fileIdList
     * @return
     */
    List<AccountFileDO> selectRecycleFiles(@Param("accountId") Long accountId, @Param("fileIdList") List<Long> fileIdList);

    /**
     * 获取所有的删除了的子文件
     * @param parentId
     * @param accountId
     * @return
     */
    List<AccountFileDO> selectRecycleChildFiles(@Param("parentId") Long parentId,@Param("accountId") Long accountId);

    /**
     * 彻底删除文件
     * @param recycleFileIds
     */
    void deleteRecycle(@Param("recycleFileIds") List<Long> recycleFileIds);

    /**
     * 处理重复的文件名 被删除的
     * @param id
     * @param fileName
     */
    void updateRecycleFile(@Param("id") Long id,@Param("fileName") String fileName);

    /**
     * 恢复已删除的文件
     * @param accountFileDOList
     */
    void restoreRecycleFile(@Param("accountFileDOList") List<AccountFileDO> accountFileDOList);
}
