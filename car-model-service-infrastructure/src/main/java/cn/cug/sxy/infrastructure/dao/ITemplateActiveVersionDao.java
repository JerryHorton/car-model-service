package cn.cug.sxy.infrastructure.dao;

import cn.cug.sxy.infrastructure.dao.po.TemplateActiveVersionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 模板启用版本映射数据访问接口
 * @Author Auto
 */
@Mapper
public interface ITemplateActiveVersionDao {

    /**
     * 插入映射记录
     *
     * @param po 映射PO
     * @return 影响的行数
     */
    int insert(TemplateActiveVersionPO po);

    /**
     * 更新映射记录
     *
     * @param po 映射PO
     * @return 影响的行数
     */
    int update(TemplateActiveVersionPO po);

    /**
     * 根据模板编码查询
     *
     * @param templateCode 模板编码
     * @return 映射PO
     */
    TemplateActiveVersionPO selectByTemplateCode(@Param("templateCode") String templateCode);

    /**
     * 根据模板ID查询
     *
     * @param templateId 模板ID
     * @return 映射PO
     */
    TemplateActiveVersionPO selectByTemplateId(@Param("templateId") Long templateId);

    /**
     * 删除映射记录
     *
     * @param templateCode 模板编码
     * @return 影响的行数
     */
    int deleteByTemplateCode(@Param("templateCode") String templateCode);

}

