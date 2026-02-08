package com.yys.context;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.checkerframework.common.aliasing.qual.NonLeaked;

import javax.management.relation.Role;
import java.util.List;

/**
 * @author LYJ
 * @version 1.0
 * @date 2025/12/3
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Accessors(chain = true)
public class UserContext {
    private String username;
    private Integer userId;
    private String nickName;
}
