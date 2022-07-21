package io.adana.infinite.user.domain.dto;

import lombok.Data;

/**
 * @author sakura
 * @descprition
 * @function UserDto
 * @date 2022/7/17 23:54
 */
@Data
public class UserDto {

    private Long id;

    private Long userNo;
    /**
     * user_name
     */
    private String userName;
    /**
     * nick_name
     */
    private String nickName;
}
