package cn.cug.sxy.infrastructure.dao;

import cn.cug.sxy.infrastructure.dao.po.FileUploadTaskPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @version 1.0
 * @Date 2025/9/29 18:59
 * @Description 文件上传任务数据访问接口
 * @Author jerryhotton
 */

@Mapper
public interface IFileUploadTaskDao {

    /**
     * 插入文件上传任务
     *
     * @param fileUploadTaskPO 文件上传任务PO
     * @return 影响的行数
     */
    int insert(FileUploadTaskPO fileUploadTaskPO);

    /**
     * 根据业务ID查询文件上传任务
     *
     * @param bizId 业务ID
     * @return 文件上传任务PO
     */
    FileUploadTaskPO selectByBizId(@Param("bizId") String bizId);

     /**
      * 更新文件上传任务
      *
      * @param po 文件上传任务PO
      * @return 影响的行数
      */
    int update(FileUploadTaskPO po);

}
