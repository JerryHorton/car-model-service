package cn.cug.sxy.trigger.http.util;

import cn.cug.sxy.api.dto.EditDraftQueryRequestDTO;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditDraftPage;
import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 草稿查询辅助工具类，用于统一处理各种实体的草稿查询逻辑
 * @Author jerryhotton
 */

@Slf4j
public class DraftQueryHelper {

    /**
     * 查询草稿的通用方法（支持自定义分页VO构建器）
     * 适用于需要保持现有分页VO结构不变的场景
     *
     * @param requestDTO       查询请求参数
     * @param editDraftService 草稿服务
     * @param converter        EditDraft到VO的转换函数
     * @param pageVOBuilder    分页VO构建函数
     * @param entityName       实体名称（用于日志）
     * @param <T>              草稿VO类型
     * @param <P>              分页VO类型
     * @return Response包装的分页VO
     */
    public static <T, P> Response<P> queryDraftWithCustomPageVO(
            EditDraftQueryRequestDTO requestDTO,
            IEditDraftService editDraftService,
            Function<EditDraftEntity, T> converter,
            PageVOBuilder<T, P> pageVOBuilder,
            String entityName) {
        String scopeId = CurrentUserContext.scopeId();
        Long sessionId = CurrentUserContext.sessionId();
        String opType = requestDTO.getOpType();
        log.info("查询{}草稿 scopeId={}, sessionId={}, opType={}",
                entityName, scopeId, sessionId, opType);

        return ControllerHelper.execute(() -> {
            // 查询草稿分页数据
            EditDraftPage editDraftPage = editDraftService.queryCurrentDraft(
                    scopeId, sessionId, opType,
                    requestDTO.getPageNo(), requestDTO.getPageSize()
            );
            // 转换为VO列表
            List<T> draftVOs = editDraftPage.getEditDrafts().stream()
                    .map(converter)
                    .collect(Collectors.toList());
            log.info("查询{}草稿成功 scopeId={}, sessionId={}, opType={}, total={}",
                    entityName, scopeId, sessionId, opType, editDraftPage.getTotal());
            // 使用自定义构建器构建分页VO
            return pageVOBuilder.build(
                    draftVOs,
                    editDraftPage.getTotal(),
                    editDraftPage.getCurrentPage(),
                    requestDTO.getPageSize(),
                    editDraftPage.getTotalPages()
            );
        }, "查询" + entityName + "草稿");
    }

    /**
     * 分页VO构建器函数式接口
     *
     * @param <T> 草稿VO类型
     * @param <P> 分页VO类型
     */
    @FunctionalInterface
    public interface PageVOBuilder<T, P> {
        /**
         * 构建分页VO
         *
         * @param draftVOs   草稿VO列表
         * @param total      总记录数
         * @param pageNo     当前页
         * @param pageSize   每页大小
         * @param totalPages 总页数
         * @return 分页VO
         */
        P build(List<T> draftVOs, Long total, Integer pageNo, Integer pageSize, Integer totalPages);
    }

}