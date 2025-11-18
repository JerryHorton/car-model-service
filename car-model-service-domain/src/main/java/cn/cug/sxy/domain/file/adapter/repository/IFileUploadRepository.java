package cn.cug.sxy.domain.file.adapter.repository;

import cn.cug.sxy.domain.file.model.entity.FileUploadTaskEntity;

import java.io.IOException;

/**
 * @version 1.0
 * @Date 2025/9/29 19:27
 * @Description 文件上传任务仓储接口
 * @Author jerryhotton
 */

public interface IFileUploadRepository {

    /**
     * 保存文件上传任务
     *
     * @param fileUploadTaskEntity 文件上传任务实体
     * @return 保存后的文件上传任务实体
     */
    FileUploadTaskEntity save(FileUploadTaskEntity fileUploadTaskEntity);

    /**
     * 更新文件上传任务
     *
     * @param fileUploadTaskEntity 文件上传任务实体
     * @return 更新影响的行数
     */
    int update(FileUploadTaskEntity fileUploadTaskEntity);

     /**
      * 根据业务ID查询文件上传任务
      *
      * @param bizId 业务ID
      * @return 文件上传任务实体
      */
    FileUploadTaskEntity findUploadTaskByBizId(String bizId);

     /**
      * 下载文件
      *
      * @param filePath 文件路径
      * @return 文件字节数组
      */
    byte[] downloadFile(String filePath) throws IOException;

}
