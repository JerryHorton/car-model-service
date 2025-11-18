package cn.cug.sxy.infrastructure.dao.converter;

import cn.cug.sxy.domain.file.model.entity.FileUploadTaskEntity;
import cn.cug.sxy.infrastructure.dao.po.FileUploadTaskPO;
import cn.cug.sxy.domain.file.model.valobj.FileUploadStatus;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/9/30 08:47
 * @Description 文件上传任务转换器
 * @Author jerryhotton
 */

public class FileUploadTaskConverter {

    public static FileUploadTaskEntity toEntity(FileUploadTaskPO po) {
        if (po == null) {
            return null;
        }

        return FileUploadTaskEntity.builder()
                .id(po.getId())
                .bizId(po.getBizId())
                .fileName(po.getFileName())
                .status(FileUploadStatus.fromCode(po.getStatus()))
                .build();
    }

    public static FileUploadTaskPO toPO(FileUploadTaskEntity entity) {
        if (entity == null) {
            return null;
        }
        FileUploadTaskPO po = new FileUploadTaskPO();
        po.setId(entity.getId());
        po.setBizId(entity.getBizId());
        po.setFileName(entity.getFileName());
        po.setStatus(entity.getStatus().getCode());

        return po;
    }

    public static List<FileUploadTaskEntity> toEntityList(List<FileUploadTaskPO> poList) {
        if (poList == null || poList.isEmpty()) {
            return Collections.emptyList();
        }
        return poList.stream()
                .map(FileUploadTaskConverter::toEntity)
                .collect(Collectors.toList());
    }

    public static List<FileUploadTaskPO> toPOList(List<FileUploadTaskEntity> poList) {
        if (poList == null || poList.isEmpty()) {
            return Collections.emptyList();
        }

        return poList.stream()
                .map(FileUploadTaskConverter::toPO)
                .collect(Collectors.toList());
    }

}
