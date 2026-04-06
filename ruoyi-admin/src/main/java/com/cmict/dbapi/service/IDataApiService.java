package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.DataApi;
import com.cmict.dbapi.model.ao.DataApiParam;
import com.cmict.dbapi.model.dto.DataApiAddDTO;
import com.cmict.dbapi.model.dto.DataApiCheckSqlDTO;
import com.cmict.dbapi.model.dto.DataApiUpdateDTO;
import com.cmict.dbapi.model.vo.DataApiDetails;
import com.cmict.dbapi.model.vo.DataApiInfo;
import com.cmict.dbapi.model.vo.DataApiPageVO;
import com.cmict.frame.core.model.EnumItem;
import com.cmict.frame.mybatisplus.model.PageParam;

import java.util.List;

/**
 * 数据接口 服务类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
public interface IDataApiService extends IService<DataApi> {

    /**
     * 获取请求方式列表
     *
     * @return
     */
    List<EnumItem<String, String>> listRequestMethods();

    /**
     * 获取返回结果类型列表
     *
     * @return
     */
    List<EnumItem<String, String>> listResultTypes();

    /**
     * 获取参数字段类型列表
     *
     * @return
     */
    List<EnumItem<String, String>> listParamFieldTypes();

    /**
     * 获取返回结果字段类型列表
     *
     * @return
     */
    List<EnumItem<String, String>> listResultFieldTypes();

    /**
     * 分页查询数据接口
     *
     * @param cond
     * @param param
     * @return
     */
    Page<DataApiPageVO> pageDataApi(PageParam cond, DataApiParam param);

    /**
     * 查询数据接口详情
     *
     * @param id
     * @return
     * @throws Exception
     */
    DataApiDetails getDataApiDetails(Long id);
    /**
     * 根据apicode获取数据接口详情
     *
     * @param apiCode
     * @return
     * @throws Exception
     */
    DataApiDetails getDataApiDetailsByApiCode(String apiCode);

    /**
     * 获取数据接口缓存
     *
     * @param code
     * @return
     */
    DataApiInfo getDataApiCache(String code);

    /**
     * 添加数据接口
     *
     * @param dto
     * @return
     * @throws Exception
     */
    boolean addDataApi(DataApiAddDTO dto) throws Exception;

    /**
     * 更新数据接口
     *
     * @param dto
     * @return
     * @throws Exception
     */
    boolean updateDataApi(DataApiUpdateDTO dto) throws Exception;

    /**
     * 禁用/启用数据接口
     *
     * @param idList
     * @param disabled
     * @return
     */
    boolean disableDataApi(List<String> idList, Integer disabled);

    /**
     * 删除数据接口
     *
     * @param idList
     * @return
     */
    boolean deleteDataApi(List<String> idList);

    /**
     * 校验数据接口sql
     *
     * @param dto
     * @throws Exception
     */
    void checkDataApiSql(DataApiCheckSqlDTO dto) throws Exception;

}
