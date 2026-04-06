package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.ApiModule;
import com.cmict.dbapi.model.ao.ApiModuleParam;
import com.cmict.dbapi.model.dto.ApiModuleAddDTO;
import com.cmict.dbapi.model.dto.ApiModuleUpdateDTO;
import com.cmict.dbapi.model.vo.ApiModuleBaseVO;
import com.cmict.dbapi.model.vo.ApiModulePageVO;
import com.cmict.frame.mybatisplus.model.PageParam;

import java.util.List;

/**
 * 接口模块 实体类
 *
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
public interface IApiModuleService extends IService<ApiModule> {

    /**
     * 获取接口模块列表
     *
     * @param param
     * @return
     */
    List<ApiModuleBaseVO> listApiModules(ApiModuleParam param);

    /**
     * 分页查询接口模块
     *
     * @param cond
     * @param param
     * @return
     */
    Page<ApiModulePageVO> pageApiModules(PageParam cond, ApiModuleParam param);

    /**
     * 查询接口模块详情
     *
     * @param id
     * @return
     * @throws Exception
     */
    ApiModulePageVO getApiModuleDetails(String id) throws Exception;

    /**
     * 添加接口模块
     *
     * @param dto
     * @return
     * @throws Exception
     */
    boolean addApiModule(ApiModuleAddDTO dto) throws Exception;

    /**
     * 更新接口模块
     *
     * @param dto
     * @return
     * @throws Exception
     */
    boolean updateApiModule(ApiModuleUpdateDTO dto) throws Exception;

    /**
     * 删除接口模块
     *
     * @param idList
     * @return
     * @throws Exception
     */
    boolean deleteApiModule(List<String> idList) throws Exception;

}
