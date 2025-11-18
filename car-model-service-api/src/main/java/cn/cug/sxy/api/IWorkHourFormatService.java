package cn.cug.sxy.api;

import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.WorkHourFormatBatchUploadResultVO;
import cn.cug.sxy.api.vo.WorkHourFormatDraftPageVO;
import cn.cug.sxy.api.vo.WorkHourFormatPageVO;
import cn.cug.sxy.api.vo.WorkHourFormatVO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板服务接口
 * @Author jerryhotton
 */

public interface IWorkHourFormatService {

    /**
     * 创建工时模板
     *
     * @param requestDTO 创建请求DTO
     * @return 创建结果
     */
    Response<WorkHourFormatVO> createWorkHourFormat(WorkHourFormatCreateRequestDTO requestDTO);

    /**
     * 批量上传工时模板
     *
     * @param file    Excel文件
     * @param creator 创建人
     * @return 批量上传结果列表
     */
    Response<List<WorkHourFormatBatchUploadResultVO>> batchUploadWorkHourFormats(MultipartFile file, String creator);

    /**
     * 上传工时模板批量上传模板
     *
     * @param file Excel模板文件
     * @return 上传结果信息
     */
    Response<Boolean> uploadTemplate(MultipartFile file);

    /**
     * 下载工时模板批量上传模板
     *
     * @return 模板文件字节数组
     */
    ResponseEntity<byte[]> downloadTemplate();

    /**
     * 更新工时模板
     *
     * @param requestDTO 更新请求DTO
     * @return 更新结果
     */
    Response<WorkHourFormatVO> updateWorkHourFormat(WorkHourFormatUpdateRequestDTO requestDTO);

    /**
     * 查询工时模板（分页）
     *
     * @param requestDTO 查询请求
     * @return 工时模板分页结果
     */
    Response<WorkHourFormatPageVO> queryWorkHourFormats(WorkHourFormatQueryRequestDTO requestDTO);

    /**
     * 根据ID查询工时模板详情
     *
     * @param requestDTO 查询请求DTO
     * @return 工时模板详情
     */
    Response<WorkHourFormatVO> queryWorkHourFormatDetail(WorkHourFormatDetailQueryRequestDTO requestDTO);

    /**
     * 查询所有工时模板草稿
     *
     * @return 所有工时模板草稿，key为草稿类型，value为工时模板详情
     */
    Response<WorkHourFormatDraftPageVO> queryWorkHourFormatDraft(EditDraftQueryRequestDTO requestDTO);

    /**
     * 启用工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @return 操作结果
     */
    Response<Boolean> enableWorkHourFormat(Long workHourFormatId);

    /**
     * 禁用工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @return 操作结果
     */
    Response<Boolean> disableWorkHourFormat(Long workHourFormatId);

    /**
     * 删除工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @return 操作结果
     */
    Response<Boolean> deleteWorkHourFormat(Long workHourFormatId);

}

