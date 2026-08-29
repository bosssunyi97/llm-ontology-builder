package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.cmict.dbapi.entity.DataSourceObject;
import com.cmict.dbapi.model.ao.DataSourceObjectPageParam;
import com.cmict.dbapi.model.dto.DataSourceObjectPropertyUpdateDTO;
import com.cmict.dbapi.model.dto.DataSourceObjectScanDTO;
import com.cmict.dbapi.model.dto.DataSourceObjectUpdateDTO;
import com.cmict.dbapi.model.vo.AsyncTaskStartVO;
import com.cmict.dbapi.model.vo.DataSourceObjectDetailVO;
import com.cmict.dbapi.model.vo.DataSourceObjectPageVO;
import com.cmict.dbapi.model.vo.DataSourceObjectScanResultVO;
import com.cmict.dbapi.model.vo.DataSourcePreviewVO;
import com.cmict.dbapi.model.vo.TaskProgressVO;
import com.cmict.frame.mybatisplus.model.PageParam;

/**
 * 数据源对象服务
 */
public interface IDataSourceObjectService extends IService<DataSourceObject> {

    DataSourceObjectScanResultVO scan(DataSourceObjectScanDTO dto) throws Exception;

    /** 异步扫描，立即返回 taskId */
    AsyncTaskStartVO startScanAsync(DataSourceObjectScanDTO dto);

    TaskProgressVO getScanProgress(String taskId);

    DataSourcePreviewVO previewLive(String dsId, java.util.List<String> schemas);

    DataSourcePreviewVO inventoryScanned(String dsId);

    Page<DataSourceObjectPageVO> pageObjects(PageParam cond, DataSourceObjectPageParam param);

    DataSourceObjectDetailVO getDetail(String id);

    boolean updateObject(DataSourceObjectUpdateDTO dto);

    boolean updateProperty(DataSourceObjectPropertyUpdateDTO dto);

    /** 清空指定数据源的扫描结果（物理删除对象及属性） */
    boolean clearResults(String dsId);
}
