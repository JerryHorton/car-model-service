package cn.cug.sxy.infrastructure.dao;

import cn.cug.sxy.infrastructure.dao.po.EditDraftPO;
import cn.cug.sxy.types.enums.Status;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/9/16 16:11
 * @Description 编辑草稿数据访问接口
 * @Author jerryhotton
 */

@Mapper
public interface IEditDraftDao {

    /**
     * 插入编辑草稿
     *
     * @param po 编辑草稿PO
     * @return 影响行数
     */
    int insert(EditDraftPO po);

    /**
     * 根据作用域ID和会话ID查询编辑草稿
     *
     * @param scopeId   作用域ID
     * @param sessionId 会话ID
     * @param opType    草稿类型
     * @return 编辑草稿PO列表
     */
    List<EditDraftPO> selectByScopeAndSession(@Param("scopeId") String scopeId, @Param("sessionId") Long sessionId, @Param("opType") String opType);

    /**
     * 根据会话ID查询下一个草稿序号
     *
     * @param sessionId 会话ID
     * @return 下一个草稿序号
     */
    Integer nextSeqNo(Long sessionId);

    /**
     * 根据会话ID删除编辑草稿
     *
     * @param sessionId 会话ID
     * @return 影响行数
     */
    int deleteBySession(Long sessionId);

    /**
     * 根据用户名和业务类型查询更新的编辑草稿
     *
     * @param username 用户名
     * @param bizType  业务类型
     * @return 编辑草稿PO列表
     */
    List<EditDraftPO> selectByUserAndBiz(@Param("username") String username, @Param("bizType") String bizType);

    /**
     * 根据会话ID、业务类型和目标ID查询编辑草稿
     *
     * @param sessionId 会话ID
     * @param bizType   业务类型
     * @param targetId  目标ID
     * @return 编辑草稿PO
     */
    EditDraftPO selectBySessionAndBiz(@Param("sessionId") Long sessionId, @Param("scopeId") String scopeId, @Param("bizType") String bizType, @Param("targetId") Long targetId);

    /**
     * 更新编辑草稿
     *
     * @param po 编辑草稿PO
     */
    void update(EditDraftPO po);

    /**
     * 根据草稿ID删除编辑草稿
     *
     * @param draftId 草稿ID
     * @return 影响行数
     */
    int deleteByDraftId(Long draftId);

    /**
     * 根据草稿ID更新状态
     *
     * @param draftId 草稿ID
     * @param status  状态
     * @return 影响行数
     */
    int updateStatus(@Param("draftId") Long draftId, @Param("status") Status status);

    /**
     * 根据目标ID更新新内容
     *
     * @param targetId   目标ID
     * @param scopeId    作用域ID
     * @param sessionId  会话ID
     * @param newContent 新内容
     */
    int updateNewContent(@Param("targetId") Long targetId, @Param("scopeId") String scopeId, @Param("sessionId") Long sessionId, @Param("newContent") String newContent);

    /**
     * 根据草稿ID查询草稿
     *
     * @param draftId 草稿ID
     * @return 编辑草稿PO
     */
    EditDraftPO selectById(@Param("draftId") Long draftId);

    /**
     * 根据草稿ID列表批量查询草稿
     *
     * @param draftIds 草稿ID列表
     * @return 编辑草稿PO列表
     */
    List<EditDraftPO> selectByIds(@Param("draftIds") List<Long> draftIds);

}
