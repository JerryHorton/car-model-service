package cn.cug.sxy.infrastructure.dao;

import cn.cug.sxy.infrastructure.dao.po.EditSessionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @version 1.0
 * @Date 2025/9/16 15:29
 * @Description 编辑会话数据访问层
 * @Author jerryhotton
 */

@Mapper
public interface IEditSessionDao {

    /**
     * 插入编辑会话
     *
     * @param po 编辑会话PO
     * @return 影响行数
     */
    int insert(EditSessionPO po);

    /**
     * 更新编辑会话
     *
     * @param po 编辑会话PO
     * @return 影响行数
     */
    int update(EditSessionPO po);

    /**
     * 根据会话ID查询编辑会话
     *
     * @param id 会话ID
     * @return 编辑会话PO
     */
    EditSessionPO selectById(Long id);

    /**
     * 根据业务类型和业务键查询当前活跃的编辑会话
     *
     * @param bizType 业务类型
     * @param bizKey  业务键
     * @return 编辑会话PO
     */
    EditSessionPO selectActiveByBiz(@Param("bizType") String bizType, @Param("bizKey") Long bizKey);

    /**
     * 查询过期的编辑会话
     *
     * @param now 当前时间
     * @return 过期的编辑会话PO列表
     */
    List<EditSessionPO> selectExpired(LocalDateTime now);

    /**
     * 重新激活编辑会话
     *
     * @param sessionId 会话ID
     * @return 影响的行数
     */
    int updateStatusActive(Long sessionId);

    /**
     * 查找用户最近一次活跃的编辑会话ID
     *
     * @param username 用户名
     * @return 最近一次活跃的编辑会话ID
     */
    Long selectLastActiveSessionId(String username);

}
