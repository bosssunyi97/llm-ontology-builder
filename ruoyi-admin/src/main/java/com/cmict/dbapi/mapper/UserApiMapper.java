package com.cmict.dbapi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.dbapi.entity.UserApi;
import com.cmict.dbapi.model.ao.ApiUserParam;
import com.cmict.dbapi.model.ao.UserApiParam;
import com.cmict.dbapi.model.vo.ApiUserPageVO;
import com.cmict.dbapi.model.vo.UserApiPageVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author wangzh
 * @version 2023/8/24
 * @since 2023/8/24
 */
@Mapper
public interface UserApiMapper extends BaseMapper<UserApi> {

    @Select({
            "<script>",
            "with tmp as (",
            "select",
            "tda.id as apiId,",
            "tda.api_name as apiName,",
            "tda.ds_name as dsName,",
            "tda.create_time as apiCreateTime,",
            "tda.release_flag as releaseFlag,",
            "tda.tenant_id as tenant_id,",
            "if(tua.id is null, 0, 1) as configFlag",
            "from t_data_api as tda",
            "left join t_user_api as tua on tda.id=tua.api_id and tua.user_id=#{param.userId}",
            "<where>",
            "<if test=\"null != param.apiName and '' != param.apiName\">",
            "and tda.api_name like CONCAT('%', #{param.apiName}, '%')",
            "</if>",
            "<if test=\"null != param.apiId\">",
            "and tda.id = #{param.apiId}",
            "</if>",
            "and tda.deleted=0",
            "</where>",
            ")",
            "select * from tmp ",
            "<where>",
            "<if test=\"null != param.configFlag\">",
            "and tmp.configFlag = #{param.configFlag}",
            "</if>",
            "</where>",
            "</script>"
    })
    List<UserApiPageVO> getUserApiList(Page<UserApiPageVO> page, @Param("param") UserApiParam param);

    @Select({
            "<script>",
            "select",
            "tsu.id as userID,",
            "tsu.nick_name,",
            "tsu.user_account,",
            "tsu.phone,",
            "CONCAT(tso.org_name) as orgNames,",
            "CONCAT(tsr.role_name) as roleNames,",
            "CONCAT(tsp.post_name) as postNames",
            "from t_sys_user as tsu",
            "left join t_user_api as tua on tsu.id=tua.user_id",
            "left join t_user_role as tur on tsu.id=tur.user_id",
            "left join t_sys_role as tsr on tur.role_id=tsr.id",
            "left join t_user_post as tup on tsu.id=tup.user_id",
            "left join t_sys_post as tsp on tup.post_id=tsp.id",
            "left join t_sys_org as tso on tup.org_id=tso.id",
            "<where>",
            "and tua.api_id=#{param.apiId}",
            "<if test=\"null != param.nickName and '' != param.nickName\">",
            "and tsu.nick_name like CONCAT('%', #{param.nickName}, '%')",
            "</if>",
            "<if test=\"null != param.userAccount and '' != param.userAccount\">",
            "and tsu.user_account = #{param.userAccount}",
            "</if>",
            "</where>",
            "</script>"
    })
    List<ApiUserPageVO> getApiUserList(Page<ApiUserPageVO> page,  @Param("param")ApiUserParam param);


    @Select({
            "<script>",
            "select ",
            "tua.user_id as userId ",
            "from t_user_api as tua",
            "<where>",
            "and tua.api_id=#{param.apiId}",
            "</where>",
            "</script>"
    })
    List<Long> getApiUserIdList(@Param("param")ApiUserParam param);
}
