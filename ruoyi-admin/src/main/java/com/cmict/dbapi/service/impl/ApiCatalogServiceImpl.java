package com.cmict.dbapi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.constant.DirectionEnum;
import com.cmict.dbapi.entity.ApiCatalog;
import com.cmict.dbapi.entity.ApiMetric;
import com.cmict.dbapi.entity.DataApi;
import com.cmict.dbapi.feign.AdminFeign;
import com.cmict.dbapi.mapper.ApiCatalogMapper;
import com.cmict.dbapi.mapper.ApiMetricMapper;
import com.cmict.dbapi.mapper.IndicatorDatabindingMapper;
import com.cmict.dbapi.model.dto.ApiCatalogAddDTO;
import com.cmict.dbapi.model.dto.ApiCatalogEditDTO;
import com.cmict.dbapi.model.dto.ApiCatalogTreeDTO;
import com.cmict.dbapi.model.vo.ApiCatalogPageVO;
import com.cmict.dbapi.service.IApiCatalogService;
import com.cmict.dbapi.service.IDataApiService;
import com.cmict.frame.admin.model.vo.SysUserQueryVO;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.core.model.PrimaryKeyList;
import com.cmict.frame.mybatisplus.model.PageParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author 吕胜广
 * @version 2025/3/3
 * @since 2025/3/3
 */
@Slf4j
@Service
@Transactional
public class ApiCatalogServiceImpl extends ServiceImpl<ApiCatalogMapper, ApiCatalog> implements IApiCatalogService {

    @Autowired
    private IDataApiService iDataApiService;
    @Autowired
    private IndicatorDatabindingMapper indicatorDatabindingMapper;
    @Autowired
    private ApiMetricMapper apiMetricMapper;
    @Autowired
    private AdminFeign adminFeign;

    @Override
    public boolean addApiCatalog(ApiCatalogAddDTO dto) throws Exception{
        Integer catalogRank = 1; // 默认为一级目录

        // 校验是否已存在五级目录
        // 查询父级目录是否为五级
        if (dto.getParentId() != null) {
            ApiCatalog apiCatalogParent = baseMapper.selectById(dto.getParentId());
            if(apiCatalogParent == null){
                throw new ParamErrorException("父级目录不存在");
            }
            Integer rankParent = apiCatalogParent.getCatalogRank();
            if (rankParent == 5){
                throw new ParamErrorException("目录最多创建五级");
            }
            else{
                catalogRank = rankParent + 1;
            }
        }
        else {
            dto.setParentId(0L);
        }

        // 校验同级目录中是否存在相同名称的目录
        LambdaQueryWrapper<ApiCatalog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ApiCatalog::getParentId, dto.getParentId())
                .eq(ApiCatalog::getCatalogName, dto.getCatalogName())
                .eq(ApiCatalog::getDeleted, 0);

        ApiCatalog existingCatalog = baseMapper.selectOne(wrapper);
        if (existingCatalog != null) {
            throw new ParamErrorException("同级目录下已存在相同名称的目录，请修改名称后重试");
        }

        ApiCatalog apiCatalog = new ApiCatalog();
        apiCatalog.createDefaultInfo();
        apiCatalog.setCatalogName(dto.getCatalogName());
        apiCatalog.setCatalogCode(dto.getCatalogCode());
        apiCatalog.setCatalogRank(catalogRank);
        apiCatalog.setParentId(dto.getParentId());
        apiCatalog.setRemark(dto.getRemark());
        apiCatalog.setSort(getNextCatalogSortOfParent(dto.getParentId()));

        // 保存
        if (!save(apiCatalog)){
            log.info("保存目录失败");
            return false;
        }

        return true;
    }

    @Override
    public List<ApiCatalogTreeDTO> getApiCatalogTree() {
        // 查询目录
        List<ApiCatalog> apiCatalogs = new ArrayList<>();
        // 如果具备目录管理权限，则可以查看所有目录
        LambdaQueryWrapper<ApiCatalog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ApiCatalog::getDeleted, 0)
                .orderByAsc(ApiCatalog::getCatalogRank)
                .orderByAsc(ApiCatalog::getSort);
        apiCatalogs = baseMapper.selectList(wrapper);

        // 转换为 DTO 并建立快速索引
        Map<Long, ApiCatalogTreeDTO> dtoMap = new LinkedHashMap<>();
        List<ApiCatalogTreeDTO> rootNodes = new ArrayList<>();

        apiCatalogs.forEach(catalog -> {
            ApiCatalogTreeDTO dto = new ApiCatalogTreeDTO(catalog);
            dtoMap.put(dto.getId(), dto);

            // 3. 如果是根节点，直接加入结果集
            if (dto.getParentId() == null || dto.getParentId() == 0L) {
                rootNodes.add(dto);
            } else {
                // 4. 非根节点：找到父节点并添加为子节点
                ApiCatalogTreeDTO parent = dtoMap.get(dto.getParentId());
                if (parent != null) {
                    parent.getChildren().add(dto);
                }
            }
        });

        return rootNodes;
    }

    @Override
    public boolean editApiCatalog(ApiCatalogEditDTO dto) throws Exception{
        // 查询
        ApiCatalog apiCatalog = baseMapper.selectById(dto.getId());
        if(apiCatalog == null){
            throw new ParamErrorException("目录不存在");
        }
        // 层级
        Integer catalogRank = apiCatalog.getCatalogRank();
        // 查询父级目录
        if (dto.getParentId() == null){
            dto.setParentId(0L);
            catalogRank = 1;
        }
        else {
            ApiCatalog apiCatalogParent = baseMapper.selectById(dto.getParentId());
            if (apiCatalogParent == null) {
                throw new ParamErrorException("父级目录不存在");
            }
            Integer rankParent = apiCatalogParent.getCatalogRank();
            if (rankParent == 5){
                throw new ParamErrorException("目录最多创建五级");
            }
            else{
                catalogRank = rankParent + 1;
            }
        }

        apiCatalog.setParentId(dto.getParentId());
        apiCatalog.setCatalogName(dto.getCatalogName());
        apiCatalog.setCatalogCode(dto.getCatalogCode());
        apiCatalog.setRemark(dto.getRemark());
        apiCatalog.setCatalogRank(catalogRank);
        apiCatalog.setSort(dto.getSort());

        if(!updateById(apiCatalog)){
            log.info("更新目录失败");
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteApiCatalog(List<Long> idList) throws Exception{
        for (Long id : idList) {
            // 查询是否存在
            ApiCatalog apiCatalog = baseMapper.selectById(id);
            if (apiCatalog == null){
                log.info("服务目录不存在");
                throw new ParamErrorException("服务目录不存在");
            }

            // 1. 判断是否有下级主题（子目录）
            LambdaQueryWrapper<ApiCatalog> childWrapper = new LambdaQueryWrapper<>();
            childWrapper.eq(ApiCatalog::getParentId, id)
                    .eq(ApiCatalog::getDeleted, 0);

            List<ApiCatalog> childCatalogs = baseMapper.selectList(childWrapper);
            if (!childCatalogs.isEmpty()) {
                throw new ParamErrorException(String.format("【%s】目录下存在子主题，不允许删除", apiCatalog.getCatalogName()));
            }

//            // 2. 判断是否有挂接数据（参考t_indicator_databinding表）
//            // 假设存在 IndicatorDataBinding 实体类和对应的 Mapper
//            LambdaQueryWrapper<IndicatorDatabinding> bindingWrapper = new LambdaQueryWrapper<>();
//            bindingWrapper.eq(IndicatorDatabinding::getCatalogId, id)
//                    .eq(IndicatorDatabinding::getDeleted, 0);
//
//            List<IndicatorDatabinding> bindings = indicatorDatabindingMapper.selectList(bindingWrapper);
//            if (!bindings.isEmpty()) {
//                throw new ParamErrorException(String.format("【%s】目录下存在挂接数据，不允许删除", apiCatalog.getCatalogName()));
//            }

            // 3. 查询该目录下是否有指标定义，如果有，则不允许删除
            LambdaQueryWrapper<ApiMetric> metricWrapper = new LambdaQueryWrapper<>();
            metricWrapper.eq(ApiMetric::getCatalogId, id)
                    .eq(ApiMetric::getDeleted, 0);

            List<ApiMetric> metrics = apiMetricMapper.selectList(metricWrapper);
            if (!metrics.isEmpty()) {
                throw new ParamErrorException(String.format("【%s】目录下存在指标定义，不允许删除", apiCatalog.getCatalogName()));
            }

            // 查询该目录下是否有服务接口，如果有，则不允许删除
            LambdaQueryWrapper<DataApi> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(DataApi::getCatalogId, id)
                    .eq(DataApi::getDeleted, 0);
            List<DataApi> dataApiList = iDataApiService.list(wrapper);
            if(!dataApiList.isEmpty()){
                throw new ParamErrorException(String.format("【%s】目录下存在服务接口，不允许删除", apiCatalog.getCatalogName()));
            }

        }
        return removeBatchByIds(idList);
    }

    @Override
    public Page<ApiCatalogPageVO> pageCatalog(PageParam cond, ApiCatalogEditDTO param) {
        Page<ApiCatalog> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        LambdaQueryWrapper<ApiCatalog> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(param.getCatalogName()), ApiCatalog::getCatalogName, param.getCatalogName())
                .eq(param.getParentId() != null && param.getParentId() > 0, ApiCatalog::getParentId, param.getParentId())
                .eq( ApiCatalog::getDeleted,0)
                .orderBy(true, ObjectUtil.equal(0, cond.getAscFlag()), ApiCatalog::getSort);
        page(page, wrapper);
        Page<ApiCatalogPageVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isNotEmpty(page.getRecords())) {
            result.setRecords(BeanUtil.copyToList(page.getRecords(), ApiCatalogPageVO.class));
            // 获取分页中所有的父级ID，并去重
            Set<Long> parentIdSet = page.getRecords().stream().map(ApiCatalog::getParentId).collect(Collectors.toSet());
            // 根据父级ID列表，查询所有的父级目录
            List<ApiCatalog> parentCatalogs = baseMapper.selectBatchIds(parentIdSet);
            // 将父级目录转换为Map<String, ApiCatalog>
            Map<Long, ApiCatalog> parentCatalogMap = parentCatalogs.stream().collect(Collectors.toMap(ApiCatalog::getId, v -> v));
            // 遍历分页结果，根据父级目录ID为父级目录名称和编码赋值
            result.getRecords().forEach(vo -> {
                ApiCatalog parentCatalog = parentCatalogMap.get(vo.getParentId());
                vo.setParentCatalogName(parentCatalog != null ? parentCatalog.getCatalogName() : "");
                vo.setParentCatalogCode(parentCatalog != null ? parentCatalog.getCatalogCode() : "");
            });

            // 获取分页中所有的创建人ID列表，并去重
            Set<Long> creatorIdSet = page.getRecords().stream().map(ApiCatalog::getCreatorId).collect(Collectors.toSet());
            try {
                // 根据创建人ID列表，查询所有的创建人列表
                List<SysUserQueryVO> creatorList = adminFeign.queryUserBatch(new PrimaryKeyList(new ArrayList<>(creatorIdSet)));
                // 将创建人列表转换为Map<String, SysUserQueryVO>
                Map<Long, SysUserQueryVO> creatorMap = creatorList.stream().collect(Collectors.toMap(SysUserQueryVO::getId, v -> v));
                // 遍历分页结果，根据创建人ID为创建人名称赋值
                result.getRecords().forEach(vo -> {
                    SysUserQueryVO creator = creatorMap.get(vo.getCreatorId());
                    vo.setCreator(creator != null ? creator.getNickName() : "");
                });
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            // 循环遍历列表
            for (ApiCatalogPageVO vo : result.getRecords()) {
                vo.setHasChildren(false);
                // 判断是否有子级目录
                LambdaQueryWrapper<ApiCatalog> childWrapper = new LambdaQueryWrapper<>();
                childWrapper.eq(ApiCatalog::getParentId, vo.getId())
                        .eq(ApiCatalog::getDeleted, 0);
                if (baseMapper.selectCount(childWrapper) > 0) {
                    vo.setHasChildren(true);
                }
                // 判断是否有指标定义
                LambdaQueryWrapper<ApiMetric> metricWrapper = new LambdaQueryWrapper<>();
                metricWrapper.eq(ApiMetric::getCatalogId, vo.getId())
                        .eq(ApiMetric::getDeleted, 0);
                if (apiMetricMapper.selectCount(metricWrapper) > 0) {
                    vo.setHasChildren(true);
                }
            }
        }
        return result;
    }

    @Override
    public int getMaxCatalogSortOfParent(Long parentId) {
        return baseMapper.getMaxCatalogSortOfParent(parentId);
    }

    @Override
    public int getNextCatalogSortOfParent(Long parentId) {
        int maxSort = baseMapper.getMaxCatalogSortOfParent(parentId);
        return maxSort + 1;
    }

    @Override
    public boolean moveCatalog(Long id, String direction) {
        // 1. 参数校验
        if (id == null || StrUtil.isBlank(direction)) {
            throw new ParamErrorException("参数不能为空");
        }

        // 2. 校验方向是否合法
        if (!"UP".equals(direction) && !"DOWN".equals(direction)) {
            throw new ParamErrorException("移动方向不合法，只能是 UP 或 DOWN");
        }

        // 3. 查询要移动的目录
        ApiCatalog targetCatalog = baseMapper.selectById(id);
        if (targetCatalog == null) {
            throw new ParamErrorException("目录不存在");
        }

        // 4. 获取父级目录ID
        Long parentId = targetCatalog.getParentId();

        // 5. 执行移动操作
        if (DirectionEnum.UP.getValue().equals(direction)) {
            // 上移：查询同级目录中排序值比当前目录小的目录（按排序降序排列，取第一个）
            LambdaQueryWrapper<ApiCatalog> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ApiCatalog::getParentId, parentId)
                    .eq(ApiCatalog::getDeleted, 0)
                    .lt(ApiCatalog::getSort, targetCatalog.getSort())
                    .orderByDesc(ApiCatalog::getSort)
                    .last("LIMIT 1");

            ApiCatalog prevSibling = baseMapper.selectOne(wrapper);

            // 如果查不到前一个兄弟，则不能上移
            if (prevSibling == null) {
                throw new ParamErrorException("该目录已位于最上方，无法继续上移");
            }

            // 交换排序值
            int tempSort = targetCatalog.getSort();
            targetCatalog.setSort(prevSibling.getSort());
            prevSibling.setSort(tempSort);

            // 更新数据库
            updateById(targetCatalog);
            updateById(prevSibling);
        } else if (DirectionEnum.DOWN.getValue().equals(direction)) {
            // 下移：查询同级目录中排序值比当前目录大的目录（按排序升序排列，取第一个）
            LambdaQueryWrapper<ApiCatalog> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ApiCatalog::getParentId, parentId)
                    .eq(ApiCatalog::getDeleted, 0)
                    .gt(ApiCatalog::getSort, targetCatalog.getSort())
                    .orderByAsc(ApiCatalog::getSort)
                    .last("LIMIT 1");

            ApiCatalog nextSibling = baseMapper.selectOne(wrapper);

            // 如果查不到后一个兄弟，则不能下移
            if (nextSibling == null) {
                throw new ParamErrorException("该目录已位于最下方，无法继续下移");
            }

            // 交换排序值
            int tempSort = targetCatalog.getSort();
            targetCatalog.setSort(nextSibling.getSort());
            nextSibling.setSort(tempSort);

            // 更新数据库
            updateById(targetCatalog);
            updateById(nextSibling);
        }

        return true;
    }


}
