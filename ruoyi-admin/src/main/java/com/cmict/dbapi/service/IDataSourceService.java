package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.model.ao.DataSourceParam;
import com.cmict.dbapi.model.dto.DataSourceAddDTO;
import com.cmict.dbapi.model.dto.DataSourceConnectDto;
import com.cmict.dbapi.model.dto.DataSourceTestDTO;
import com.cmict.dbapi.model.dto.DataSourceUpdateDTO;
import com.cmict.dbapi.model.vo.DataSourceBaseVO;
import com.cmict.dbapi.model.vo.DataSourceDetails;
import com.cmict.dbapi.model.vo.DataSourceInfo;
import com.cmict.dbapi.model.vo.DataSourcePageVO;
import com.cmict.frame.core.model.EnumItem;
import com.cmict.frame.mybatisplus.model.PageParam;

import java.util.List;

/**
 * 数据源 服务类
 *
 * @author wangzh
 * @version 2023/8/17
 * @since 2023/8/17
 */
public interface IDataSourceService extends IService<DataSource> {

    /**
     * 获取默认数据源
     *
     * @return
     */
    List<String> getDefaultDsNames();

    /**
     * 获取当前数据源
     *
     * @return
     */
    List<String> getCurrentDsNames();

    /**
     * 添加当前数据源
     *
     * @param dsInfo
     */
    void addCurrentDs(DataSourceInfo dsInfo);

    /**
     * 移除无效数据源
     */
    void removeInvalidDs();

    /**
     * 获取数据库类型列表
     *
     * @return
     */
    List<EnumItem<String, String>> listDbTypes();

    /**
     * 获取数据源列表
     *
     * @param param
     * @return
     */
    List<DataSourceBaseVO> listDataSource(DataSourceParam param);

    /**
     * 分页查询数据源
     *
     * @param cond
     * @param param
     * @return
     */
    Page<DataSourcePageVO> pageDataSource(PageParam cond, DataSourceParam param);

    /**
     * 查询数据源详情
     *
     * @param id
     * @param encrypt
     * @return
     * @throws Exception
     */
    DataSourceDetails getDataSourceDetails(String id, Integer encrypt) throws Exception;

    /**
     * 获取数据源缓存
     *
     * @param id
     * @return
     */
    DataSourceInfo getDataSourceCache(String id);

    /**
     * 添加数据源
     *
     * @param dto
     * @return
     * @throws Exception
     */
    boolean addDataSource(DataSourceAddDTO dto) throws Exception;

    /**
     * 更新数据源
     *
     * @param dto
     * @return
     * @throws Exception
     */
    boolean updateDataSource(DataSourceUpdateDTO dto) throws Exception;

    /**
     * 禁用/启用数据源
     *
     * @param idList
     * @param disabled
     * @return
     */
    boolean disableDataSource(List<String> idList, Integer disabled);

    /**
     * 删除数据源
     *
     * @param idList
     * @return
     */
    boolean deleteDataSource(List<String> idList);

    /**
     * 数据源测试连接
     *
     * @param dto
     * @return
     * @throws Exception
     */
    boolean testDataSource(DataSourceTestDTO dto) throws Exception;



    /**
     * 数据源测试连接
     *
     * @param dataSourceConnectDto
     * @return
     * @throws Exception
     */
    boolean connectDataSource(DataSourceConnectDto dataSourceConnectDto) throws Exception;

}
