package cn.cug.sxy.infrastructure.gateway;


import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/9/15 15:57
 * @Description 用户信息查询网关
 * @Author jerryhotton
 */

@Service
public class UserServiceRPC {

    public String getDisplayName(String userName) {
        return userName;
    }

}
