package cn.cug.sxy.domain.file.service;

import cn.cug.sxy.domain.file.model.entity.FileUploadTaskEntity;
import cn.cug.sxy.domain.file.model.valobj.FileUploadStatus;

/**
 * @version 1.0
 * @Date 2025/9/30 09:19
 * @Description 文件上传管理服务接口
 * @Author jerryhotton
 */

public interface IFileUploadManager {

    /**
     * 创建文件上传任务
     *
     * @param fileUploadTaskEntity 文件上传任务实体
     * @return 文件上传任务实体
     */
    FileUploadTaskEntity createUploadTask(FileUploadTaskEntity fileUploadTaskEntity);

    /**
     * 更新文件上传任务
     *
     * @param fileUploadTaskEntity 文件上传任务实体
     * @return 更新影响的行数
     */
    int updateUploadTask(FileUploadTaskEntity fileUploadTaskEntity);

    /**
     * 根据业务ID查询文件上传任务状态
     *
     * @param bizId 业务ID
     * @return 文件上传任务状态
     */
    FileUploadStatus getUploadTaskStatus(String bizId);

}
