package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.ApiCatalog;
import com.cmict.dbapi.model.dto.ApiCatalogAddDTO;
import com.cmict.dbapi.model.dto.ApiCatalogEditDTO;
import com.cmict.dbapi.model.dto.ApiCatalogTreeDTO;
import com.cmict.dbapi.model.vo.ApiCatalogPageVO;
import com.cmict.frame.mybatisplus.model.PageParam;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 服务目录 服务类
 *
 * @author 吕胜广
 * @version 2025/3/3
 * @since 2025/3/3
 */
public interface IApiCatalogService extends IService<ApiCatalog> {

    boolean addApiCatalog(@Valid ApiCatalogAddDTO dto) throws Exception;

    List<ApiCatalogTreeDTO> getApiCatalogTree();

    boolean editApiCatalog(@Valid ApiCatalogEditDTO dto) throws Exception;

    boolean deleteApiCatalog(List<Long> idList) throws Exception;

    Page<ApiCatalogPageVO> pageCatalog(@Valid PageParam cond, @Valid ApiCatalogEditDTO param);

    /**
     * 获取父级目录下的最大排序
     * @param parentId
     * @return
     */
    int getMaxCatalogSortOfParent(Long parentId);

    /**
     * 获取父级目录下下一个排序
     * @param parentId
     * @return
     */
    int getNextCatalogSortOfParent(Long parentId);

    /**
     * 目录移动
     * @param id
     * @param direction
     * @return
     */
    boolean moveCatalog(Long id, String direction);
}
