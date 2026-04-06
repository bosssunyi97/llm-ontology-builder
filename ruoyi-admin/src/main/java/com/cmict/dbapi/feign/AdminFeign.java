package com.cmict.dbapi.feign;

import com.cmict.frame.admin.model.ao.ApiUserExParam;
import com.cmict.frame.admin.model.vo.ApiUserPageExVO;
import com.cmict.frame.admin.model.vo.DictItemInfo;
import com.cmict.frame.admin.model.vo.SysUserQueryVO;
import com.cmict.frame.core.model.PrimaryKeyList;

import java.util.List;

/**
 * 迁移适配说明：
 * - 原系统通过 OpenFeign 调用 "cmict-admin" 获取用户/字典等信息。
 * - 当前工程为若依单体，改为在本地提供同名接口的实现（见 AdminFeignImpl）。
 */
public interface AdminFeign {

    List<ApiUserPageExVO> pageApiUser(ApiUserExParam param);

    List<DictItemInfo> getDictItems(String dictCode);

    List<SysUserQueryVO> queryUserBatch(PrimaryKeyList keyList) throws Exception;

    SysUserQueryVO queryUser(Long id) throws Exception;
}
