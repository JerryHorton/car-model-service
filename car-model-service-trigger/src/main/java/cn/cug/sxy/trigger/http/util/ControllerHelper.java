package cn.cug.sxy.trigger.http.util;

import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.types.enums.ResponseCode;
import cn.cug.sxy.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Supplier;

/**
 * @version 1.0
 * @Date 2025/10/15
 * @Description Controller辅助工具类，用于统一处理异常
 * @Author jerryhotton
 */

@Slf4j
public class ControllerHelper {

    /**
     * 执行业务逻辑并统一处理异常
     *
     * @param businessLogic 业务逻辑
     * @param logContext    日志上下文（用于异常日志）
     * @param <T>           返回数据类型
     * @return Response对象
     */
    public static <T> Response<T> execute(Supplier<T> businessLogic, String logContext) {
        try {
            T data = businessLogic.get();

            return Response.<T>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(data)
                    .build();
        } catch (AppException e) {
            log.error("{} 失败", logContext, e);

            return Response.<T>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("{} 异常", logContext, e);

            return Response.<T>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    /**
     * 执行业务逻辑并统一处理异常（无返回数据）
     *
     * @param businessLogic 业务逻辑
     * @param logContext    日志上下文（用于异常日志）
     * @return Response对象
     */
    public static Response<Void> executeVoid(Runnable businessLogic, String logContext) {
        try {
            businessLogic.run();

            return Response.<Void>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .build();
        } catch (AppException e) {
            log.error("{} 失败", logContext, e);

            return Response.<Void>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .build();
        } catch (Exception e) {
            log.error("{} 异常", logContext, e);

            return Response.<Void>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    /**
     * 执行业务逻辑并统一处理异常（带默认失败值）
     *
     * @param businessLogic 业务逻辑
     * @param logContext    日志上下文（用于异常日志）
     * @param failureData   失败时返回的数据
     * @param <T>           返回数据类型
     * @return Response对象
     */
    public static <T> Response<T> executeWithFailureData(Supplier<T> businessLogic, String logContext, T failureData) {
        try {
            T data = businessLogic.get();

            return Response.<T>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(data)
                    .build();
        } catch (AppException e) {
            log.error("{} 失败", logContext, e);

            return Response.<T>builder()
                    .code(e.getCode())
                    .info(e.getInfo())
                    .data(failureData)
                    .build();
        } catch (Exception e) {
            log.error("{} 异常", logContext, e);

            return Response.<T>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .data(failureData)
                    .build();
        }
    }

}

