package com.yys.entity.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.util.Date;
import java.util.List;

@Data
@TableName("ai_user")

public class AiUser {

    @TableId(value = "user_id", type = IdType.AUTO)
    private Integer userId;

    @TableField(value = "user_name")
    private String userName;

    @TableField(value = "nick_name")
    private String nickName;

    @TableField(value = "user_pwd")
    private String userPwd;

    @TableField(value = "user_phone")
    private String userPhone;

    @TableField(value = "user_msg")
    private String userMsg;

    @TableField(value = "login_number")
    private Integer loginNumber;

    @TableField(value = "secret_id")
    private String secretId;

    @TableField(value = "secret_key")
    private String secretKey;

    @TableField(value = "secret_status")
    private String secretStatus;

    @TableField(value = "user_status")
    private String userStatus;

    @TableField(value = "create_time")
    private String createTime;

    @TableField(value = "update_time")
    private String updateTime;

    @TableField(value = "login_time")
    private String loginTime;

    @TableField(exist = false)
    private String token;
}