package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.constant.ResultTypeEnum;
import com.cmict.dbapi.entity.ApiParam;
import com.cmict.dbapi.model.dto.ApiParamDTO;
import com.cmict.dbapi.model.vo.ApiParamInfo;

import java.util.List;

/**
 * 接口传入参数 服务类
 *
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
public interface IApiParamService extends IService<ApiParam> {

    /**
     * 校验接口参数
     *
     * @param apiId
     * @param dtoList
     * @return
     * @throws Exception
     */
    List<ApiParam> checkApiParams(Long apiId, List<ApiParamDTO> dtoList) throws Exception;

    /**
     * 添加接口参数
     *
     * @param apiId
     * @param paramList
     * @param clear
     * @return
     */
    boolean addApiParams(Long apiId, List<ApiParam> paramList, boolean clear);

    /**
     * 获取接口参数
     *
     * @param apiId
     * @param resultType
     * @return
     */
    List<ApiParamInfo> getApiParams(Long apiId, ResultTypeEnum resultType);

}
