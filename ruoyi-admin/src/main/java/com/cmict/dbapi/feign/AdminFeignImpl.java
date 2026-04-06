package com.cmict.dbapi.feign;

import com.cmict.common.core.domain.entity.SysDictData;
import com.cmict.common.core.domain.entity.SysUser;
import com.cmict.common.utils.DictUtils;
import com.cmict.frame.admin.model.ao.ApiUserExParam;
import com.cmict.frame.admin.model.vo.ApiUserPageExVO;
import com.cmict.frame.admin.model.vo.DictItemInfo;
import com.cmict.frame.admin.model.vo.SysUserQueryVO;
import com.cmict.frame.core.model.PrimaryKeyList;
import com.cmict.system.service.ISysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 原 FeignClient 的本地实现：
 * - 字典：优先从若依 DictUtils 缓存读取
 * - 用户：通过 ISysUserService 查询
 */
@Service
public class AdminFeignImpl implements AdminFeign {

    @Autowired
    private ISysUserService sysUserService;

    @Override
    public List<ApiUserPageExVO> pageApiUser(ApiUserExParam param) {
        if (param == null || param.getUserIds() == null || param.getUserIds().isEmpty()) {
            return List.of();
        }
        List<ApiUserPageExVO> list = new ArrayList<>();
        for (Long userId : param.getUserIds()) {
            SysUser u = sysUserService.selectUserById(userId);
            if (u == null) {
                continue;
            }
            // 这里只做基础字段映射，组织/角色/岗位可后续按若依表结构补齐
            ApiUserPageExVO vo = new ApiUserPageExVO(
                    u.getUserId(),
                    u.getNickName(),
                    u.getUserName(),
                    "", "", "", 
                    u.getPhonenumber()
            );
            list.add(vo);
        }

        // 简单条件过滤（模糊包含）
        if (param.getNickName() != null && !param.getNickName().isBlank()) {
            list = list.stream().filter(v -> v.getNickName() != null && v.getNickName().contains(param.getNickName())).collect(Collectors.toList());
        }
        if (param.getUserAccount() != null && !param.getUserAccount().isBlank()) {
            list = list.stream().filter(v -> v.getUserAccount() != null && v.getUserAccount().contains(param.getUserAccount())).collect(Collectors.toList());
        }
        return list;
    }

    @Override
    public List<DictItemInfo> getDictItems(String dictCode) {
        List<SysDictData> datas = DictUtils.getDictCache(dictCode);
        if (datas == null || datas.isEmpty()) {
            return List.of();
        }
        return datas.stream()
                .filter(Objects::nonNull)
                .map(d -> new DictItemInfo(d.getDictValue(), d.getDictLabel()))
                .collect(Collectors.toList());
    }

    @Override
    public List<SysUserQueryVO> queryUserBatch(PrimaryKeyList keyList) {
        if (keyList == null || keyList.getIdList() == null || keyList.getIdList().isEmpty()) {
            return List.of();
        }
        List<SysUserQueryVO> list = new ArrayList<>();
        for (Long id : keyList.getIdList()) {
            SysUser u = sysUserService.selectUserById(id);
            if (u != null) {
                list.add(new SysUserQueryVO(u.getUserId(), u.getNickName()));
            }
        }
        return list;
    }

    @Override
    public SysUserQueryVO queryUser(Long id) {
        SysUser u = sysUserService.selectUserById(id);
        if (u == null) {
            return null;
        }
        return new SysUserQueryVO(u.getUserId(), u.getNickName());
    }
}
