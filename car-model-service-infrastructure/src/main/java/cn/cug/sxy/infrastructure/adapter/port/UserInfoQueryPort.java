package cn.cug.sxy.infrastructure.adapter.port;

import cn.cug.sxy.domain.draft.adapter.port.IUserInfoQueryPort;
import cn.cug.sxy.infrastructure.gateway.UserServiceRPC;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/9/15 15:55
 * @Description 用户信息查询端口
 * @Author jerryhotton
 */

@Service
public class UserInfoQueryPort implements IUserInfoQueryPort {

    private final UserServiceRPC userServiceRPC;

    public UserInfoQueryPort(UserServiceRPC userServiceRPC) {
        this.userServiceRPC = userServiceRPC;
    }

    @Override
    public String getDisplayName(String userName) {
        return userServiceRPC.getDisplayName(userName);
    }

}
