package com.cmict.dbapi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.cmict.common.progress.TaskProgress;
import com.cmict.common.progress.TaskProgressStore;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.entity.DataSourceObject;
import com.cmict.dbapi.entity.DataSourceObjectProperty;
import com.cmict.dbapi.mapper.DataSourceObjectMapper;
import com.cmict.dbapi.mapper.DataSourceObjectPropertyMapper;
import com.cmict.dbapi.model.ao.DataSourceObjectPageParam;
import com.cmict.dbapi.model.dto.DataSourceObjectPropertyUpdateDTO;
import com.cmict.dbapi.model.dto.DataSourceObjectScanDTO;
import com.cmict.dbapi.model.dto.DataSourceObjectUpdateDTO;
import com.cmict.dbapi.model.dto.DataSourceTableRefDTO;
import com.cmict.dbapi.model.vo.AsyncTaskStartVO;
import com.cmict.dbapi.model.vo.DataSourceNamespaceVO;
import com.cmict.dbapi.model.vo.DataSourceObjectDetailVO;
import com.cmict.dbapi.model.vo.DataSourceObjectPageVO;
import com.cmict.dbapi.model.vo.DataSourceObjectPropertyVO;
import com.cmict.dbapi.model.vo.DataSourceObjectScanResultVO;
import com.cmict.dbapi.model.vo.DataSourcePreviewVO;
import com.cmict.dbapi.model.vo.DataSourceTablePreviewVO;
import com.cmict.dbapi.model.vo.TaskProgressVO;
import com.cmict.dbapi.service.IDataSourceObjectService;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.dbapi.util.SchemaMetaIntrospector;
import com.cmict.dbapi.util.SchemaMetaIntrospector.ColumnMeta;
import com.cmict.dbapi.util.SchemaMetaIntrospector.TableMeta;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.core.util.cipher.Sm4Util;
import com.cmict.frame.mybatisplus.model.PageParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * 数据源对象服务实现
 */
@Slf4j
@Service
public class DataSourceObjectServiceImpl extends ServiceImpl<DataSourceObjectMapper, DataSourceObject>
        implements IDataSourceObjectService {

    @Autowired
    private IDataSourceService dataSourceService;

    @Autowired
    private DataSourceObjectPropertyMapper propertyMapper;

    @Autowired
    @Qualifier("taskProgressExecutor")
    private Executor taskProgressExecutor;

    @Override
    public DataSourceObjectScanResultVO scan(DataSourceObjectScanDTO dto) throws Exception {
        return doScan(dto, null);
    }

    @Override
    public AsyncTaskStartVO startScanAsync(DataSourceObjectScanDTO dto) {
        if (dto == null || StrUtil.isBlank(dto.getDsId())) {
            throw new ParamErrorException("数据源ID不能为空");
        }
        DataSource ds = dataSourceService.getById(dto.getDsId());
        if (ds == null) {
            throw new ParamErrorException("数据源不存在");
        }
        TaskProgress progress = TaskProgressStore.create("扫描数据源");
        String taskId = progress.getTaskId();
        taskProgressExecutor.execute(() -> {
            try {
                DataSourceObjectScanResultVO result = doScan(dto, taskId);
                TaskProgressStore.success(taskId, result,
                        "扫描完成：对象 " + result.getObjectCount() + "，属性 " + result.getPropertyCount());
            } catch (Exception e) {
                log.error("异步扫描失败 taskId={}", taskId, e);
                TaskProgressStore.fail(taskId, e.getMessage());
            }
        });
        return new AsyncTaskStartVO(taskId);
    }

    @Override
    public TaskProgressVO getScanProgress(String taskId) {
        TaskProgress progress = TaskProgressStore.get(taskId);
        if (progress == null) {
            throw new ParamErrorException("任务不存在或已过期");
        }
        return TaskProgressVO.from(progress);
    }

    @Override
    public DataSourcePreviewVO previewLive(String dsId, List<String> schemas) {
        DataSource ds = requireDs(dsId);
        String username = decodeUser(ds);
        String password = decodePassword(ds);
        try (Connection conn = openConnection(ds, username, password)) {
            List<SchemaMetaIntrospector.NamespaceMeta> namespaces =
                    SchemaMetaIntrospector.listNamespaces(conn, ds.getDbType(), username);
            List<String> target = schemas;
            if (CollUtil.isEmpty(target)) {
                target = namespaces.stream()
                        .filter(SchemaMetaIntrospector.NamespaceMeta::isCurrent)
                        .map(SchemaMetaIntrospector.NamespaceMeta::getName)
                        .collect(Collectors.toList());
            }
            List<TableMeta> tables = SchemaMetaIntrospector.listTables(conn, ds.getDbType(), username, target);
            return toPreview(ds, namespaces, tables);
        } catch (Exception e) {
            log.error("预览数据源失败 dsId={}", dsId, e);
            throw new ParamErrorException("预览失败：" + StrUtil.blankToDefault(e.getMessage(), "无法连接数据源"));
        }
    }

    @Override
    public DataSourcePreviewVO inventoryScanned(String dsId) {
        requireDs(dsId);
        List<DataSourceObject> objects = list(new LambdaQueryWrapper<DataSourceObject>()
                .eq(DataSourceObject::getDsId, dsId)
                .eq(DataSourceObject::getDeleted, 0)
                .orderByAsc(DataSourceObject::getTableSchema)
                .orderByAsc(DataSourceObject::getTableName));
        Map<String, Long> countByNs = objects.stream()
                .collect(Collectors.groupingBy(
                        o -> StrUtil.blankToDefault(o.getTableSchema(), ""),
                        Collectors.counting()));
        DataSourcePreviewVO vo = new DataSourcePreviewVO()
                .setDsId(dsId)
                .setDbType(dataSourceService.getById(dsId).getDbType())
                .setNamespaceLabel(SchemaMetaIntrospector.namespaceLabel(
                        dataSourceService.getById(dsId).getDbType()));
        for (Map.Entry<String, Long> e : countByNs.entrySet()) {
            if (StrUtil.isBlank(e.getKey())) {
                continue;
            }
            vo.getNamespaces().add(new DataSourceNamespaceVO()
                    .setName(e.getKey())
                    .setCurrent(false)
                    .setTableCount(e.getValue().intValue()));
        }
        for (DataSourceObject obj : objects) {
            vo.getTables().add(new DataSourceTablePreviewVO()
                    .setTableSchema(obj.getTableSchema())
                    .setTableName(obj.getTableName())
                    .setTableComment(obj.getTableComment())
                    .setResourceName(obj.getResourceName()));
        }
        return vo;
    }

    private DataSourcePreviewVO toPreview(DataSource ds,
                                          List<SchemaMetaIntrospector.NamespaceMeta> namespaces,
                                          List<TableMeta> tables) {
        Map<String, Long> countByNs = tables.stream()
                .collect(Collectors.groupingBy(
                        t -> StrUtil.blankToDefault(t.getTableSchema(), ""),
                        Collectors.counting()));
        DataSourcePreviewVO vo = new DataSourcePreviewVO()
                .setDsId(ds.getId())
                .setDbType(ds.getDbType())
                .setNamespaceLabel(SchemaMetaIntrospector.namespaceLabel(ds.getDbType()));
        for (SchemaMetaIntrospector.NamespaceMeta ns : namespaces) {
            if (ns.isCurrent()) {
                vo.setCurrentNamespace(ns.getName());
            }
            vo.getNamespaces().add(new DataSourceNamespaceVO()
                    .setName(ns.getName())
                    .setCurrent(ns.isCurrent())
                    .setTableCount(countByNs.getOrDefault(ns.getName(), 0L).intValue()));
        }
        for (TableMeta table : tables) {
            vo.getTables().add(new DataSourceTablePreviewVO()
                    .setTableSchema(table.getTableSchema())
                    .setTableName(table.getTableName())
                    .setTableComment(table.getTableComment())
                    .setResourceName(table.getResourceName()));
        }
        return vo;
    }

    private DataSource requireDs(String dsId) {
        if (StrUtil.isBlank(dsId)) {
            throw new ParamErrorException("数据源ID不能为空");
        }
        DataSource ds = dataSourceService.getById(dsId);
        if (ds == null) {
            throw new ParamErrorException("数据源不存在");
        }
        return ds;
    }

    private String decodeUser(DataSource ds) {
        try {
            return Sm4Util.decode(ds.getUsername());
        } catch (Exception e) {
            return ds.getUsername();
        }
    }

    private String decodePassword(DataSource ds) {
        try {
            return Sm4Util.decode(ds.getPassword());
        } catch (Exception e) {
            return ds.getPassword();
        }
    }

    private DataSourceObjectScanResultVO doScan(DataSourceObjectScanDTO dto, String taskId) throws Exception {
        String dsId = dto.getDsId();
        DataSource ds = dataSourceService.getById(dsId);
        if (ds == null) {
            throw new ParamErrorException("数据源不存在");
        }

        String username;
        String password;
        try {
            username = Sm4Util.decode(ds.getUsername());
            password = Sm4Util.decode(ds.getPassword());
        } catch (Exception e) {
            log.warn("数据源账号密码解密失败，尝试按明文使用: {}", e.getMessage());
            username = ds.getUsername();
            password = ds.getPassword();
        }

        Date scanTime = new Date();
        Map<String, DataSourceObject> existingObjectMap = buildExistingObjectMap(dsId);
        Map<String, Map<String, DataSourceObjectProperty>> existingPropertyMap = buildExistingPropertyMap(dsId);

        Set<String> scannedKeys = new HashSet<>();
        int objectCount = 0;
        int propertyCount = 0;

        try (Connection conn = openConnection(ds, username, password)) {
            List<TableMeta> tables = SchemaMetaIntrospector.listTables(
                    conn, ds.getDbType(), username, dto.getSchemas());
            tables = filterSelectedTables(tables, dto.getTables());
            if (tables.isEmpty()) {
                throw new ParamErrorException("没有可扫描的表，请先选择库/模式和表");
            }
            if (taskId != null) {
                TaskProgressStore.start(taskId, tables.size(), "开始扫描，共 " + tables.size() + " 张表");
            }

            for (TableMeta table : tables) {
                SchemaMetaIntrospector.fillColumns(conn, ds.getDbType(), table);

                String objectKey = SchemaMetaIntrospector.buildObjectKey(table.getTableSchema(), table.getTableName());
                scannedKeys.add(objectKey);

                DataSourceObject object = existingObjectMap.get(objectKey);
                boolean isNew = object == null;
                if (isNew) {
                    object = new DataSourceObject();
                    object.createDefaultInfo();
                    object.setDsId(dsId);
                    object.setCreateTime(scanTime);
                } else {
                    object.setDeleted(0);
                }

                object.setTableSchema(table.getTableSchema())
                        .setTableName(table.getTableName())
                        .setResourceName(table.getResourceName())
                        .setTableComment(table.getTableComment())
                        .setColumnCount(table.getColumns().size())
                        .setScanTime(scanTime)
                        .setUpdateTime(scanTime);
                if (StrUtil.isBlank(object.getCategory())) {
                    object.setCategory("数据表");
                }

                if (isNew) {
                    save(object);
                } else {
                    updateById(object);
                }
                objectCount++;

                Map<String, DataSourceObjectProperty> columnMap =
                        existingPropertyMap.getOrDefault(objectKey, new HashMap<>());
                Set<String> scannedColumns = new HashSet<>();

                for (ColumnMeta column : table.getColumns()) {
                    scannedColumns.add(column.getColumnName());
                    DataSourceObjectProperty property = columnMap.get(column.getColumnName());
                    boolean propertyNew = property == null;
                    if (propertyNew) {
                        property = new DataSourceObjectProperty();
                        property.createDefaultInfo();
                        property.setObjectId(object.getId());
                        property.setDsId(dsId);
                        property.setCreateTime(scanTime);
                    } else {
                        property.setDeleted(0);
                        property.setObjectId(object.getId());
                    }

                    // 策略 A：只更新物理字段，保留 description/enumValues
                    property.setColumnName(column.getColumnName())
                            .setDataType(column.getDataType())
                            .setColumnComment(column.getColumnComment())
                            .setIsPk(column.isPrimaryKey() ? 1 : 0)
                            .setIsNullable(column.isNullable() ? 1 : 0)
                            .setOrdinalPosition(column.getOrdinalPosition())
                            .setUpdateTime(scanTime);

                    if (propertyNew) {
                        propertyMapper.insert(property);
                    } else {
                        propertyMapper.updateById(property);
                    }
                    propertyCount++;
                }

                softDeleteMissingProperties(columnMap, scannedColumns, scanTime);

                if (taskId != null) {
                    TaskProgressStore.advance(taskId, null);
                    TaskProgress p = TaskProgressStore.get(taskId);
                    p.setMessage("正在扫描 " + object.getResourceName()
                            + "（" + p.getCurrent() + "/" + p.getTotal() + "）");
                }
            }
        }

        return new DataSourceObjectScanResultVO()
                .setObjectCount(objectCount)
                .setPropertyCount(propertyCount)
                .setScanTime(scanTime);
    }

    @Override
    public Page<DataSourceObjectPageVO> pageObjects(PageParam cond, DataSourceObjectPageParam param) {
        Page<DataSourceObject> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        LambdaQueryWrapper<DataSourceObject> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DataSourceObject::getDsId, param.getDsId())
                .eq(DataSourceObject::getDeleted, 0);
        if (StrUtil.isNotBlank(param.getTableName())) {
            wrapper.and(w -> w.like(DataSourceObject::getTableName, param.getTableName())
                    .or()
                    .like(DataSourceObject::getResourceName, param.getTableName()));
        }
        if (StrUtil.isNotBlank(param.getTableSchema())) {
            wrapper.eq(DataSourceObject::getTableSchema, param.getTableSchema());
        }
        wrapper.orderByAsc(DataSourceObject::getTableSchema)
                .orderBy(true, ObjectUtil.equal(1, cond.getAscFlag()), DataSourceObject::getResourceName);
        page(page, wrapper);

        Page<DataSourceObjectPageVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isNotEmpty(page.getRecords())) {
            result.setRecords(BeanUtil.copyToList(page.getRecords(), DataSourceObjectPageVO.class));
        }
        return result;
    }

    @Override
    public DataSourceObjectDetailVO getDetail(String id) {
        DataSourceObject object = getById(id);
        if (object == null || ObjectUtil.equal(object.getDeleted(), 1)) {
            throw new ParamErrorException("数据源对象不存在");
        }
        DataSourceObjectDetailVO detail = BeanUtil.copyProperties(object, DataSourceObjectDetailVO.class);
        LambdaQueryWrapper<DataSourceObjectProperty> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DataSourceObjectProperty::getObjectId, id)
                .eq(DataSourceObjectProperty::getDeleted, 0)
                .orderByAsc(DataSourceObjectProperty::getOrdinalPosition);
        List<DataSourceObjectProperty> properties = propertyMapper.selectList(wrapper);
        detail.setProperties(BeanUtil.copyToList(properties, DataSourceObjectPropertyVO.class));
        return detail;
    }

    @Override
    public boolean updateObject(DataSourceObjectUpdateDTO dto) {
        DataSourceObject object = getById(dto.getId());
        if (object == null || ObjectUtil.equal(object.getDeleted(), 1)) {
            throw new ParamErrorException("数据源对象不存在");
        }
        DataSourceObject update = new DataSourceObject()
                .setId(dto.getId())
                .setDescription(dto.getDescription())
                .setLabel(dto.getLabel())
                .setUpdateTime(new Date());
        return updateById(update);
    }

    @Override
    public boolean updateProperty(DataSourceObjectPropertyUpdateDTO dto) {
        DataSourceObjectProperty property = propertyMapper.selectById(dto.getId());
        if (property == null || ObjectUtil.equal(property.getDeleted(), 1)) {
            throw new ParamErrorException("数据源对象属性不存在");
        }
        DataSourceObjectProperty update = new DataSourceObjectProperty()
                .setId(dto.getId())
                .setDescription(dto.getDescription())
                .setEnumValues(dto.getEnumValues())
                .setUpdateTime(new Date());
        return propertyMapper.updateById(update) > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean clearResults(String dsId) {
        if (StrUtil.isBlank(dsId)) {
            throw new ParamErrorException("数据源ID不能为空");
        }
        DataSource ds = dataSourceService.getById(dsId);
        if (ds == null) {
            throw new ParamErrorException("数据源不存在");
        }
        propertyMapper.deleteByDsId(dsId);
        baseMapper.deleteByDsId(dsId);
        return true;
    }

    private List<TableMeta> filterSelectedTables(List<TableMeta> tables, List<DataSourceTableRefDTO> selected) {
        if (CollUtil.isEmpty(selected)) {
            return tables;
        }
        Set<String> keys = new HashSet<>();
        for (DataSourceTableRefDTO ref : selected) {
            if (ref == null || StrUtil.isBlank(ref.getTableName())) {
                continue;
            }
            keys.add(SchemaMetaIntrospector.buildObjectKey(ref.getTableSchema(), ref.getTableName()));
            keys.add(SchemaMetaIntrospector.buildObjectKey("", ref.getTableName()));
        }
        return tables.stream()
                .filter(t -> keys.contains(SchemaMetaIntrospector.buildObjectKey(t.getTableSchema(), t.getTableName()))
                        || keys.contains(SchemaMetaIntrospector.buildObjectKey("", t.getTableName())))
                .collect(Collectors.toList());
    }

    private Connection openConnection(DataSource ds, String username, String password) throws Exception {
        if (StrUtil.isNotBlank(ds.getDriverClass())) {
            try {
                Class.forName(ds.getDriverClass());
            } catch (ClassNotFoundException ignored) {
            }
        }
        return DriverManager.getConnection(ds.getJdbcUrl(), username, password);
    }

    private Map<String, DataSourceObject> buildExistingObjectMap(String dsId) {
        List<DataSourceObject> existingObjects = baseMapper.selectAllByDsId(dsId);
        return existingObjects.stream()
                .collect(Collectors.toMap(
                        o -> SchemaMetaIntrospector.buildObjectKey(o.getTableSchema(), o.getTableName()),
                        o -> o,
                        (a, b) -> a));
    }

    private Map<String, Map<String, DataSourceObjectProperty>> buildExistingPropertyMap(String dsId) {
        List<DataSourceObjectProperty> existingProperties = propertyMapper.selectAllByDsId(dsId);
        List<DataSourceObject> existingObjects = baseMapper.selectAllByDsId(dsId);
        Map<String, String> objectIdToKey = existingObjects.stream()
                .collect(Collectors.toMap(DataSourceObject::getId,
                        o -> SchemaMetaIntrospector.buildObjectKey(o.getTableSchema(), o.getTableName()),
                        (a, b) -> a));

        Map<String, Map<String, DataSourceObjectProperty>> result = new HashMap<>();
        for (DataSourceObjectProperty property : existingProperties) {
            String objectKey = objectIdToKey.get(property.getObjectId());
            if (objectKey == null) {
                continue;
            }
            result.computeIfAbsent(objectKey, k -> new HashMap<>())
                    .put(property.getColumnName(), property);
        }
        return result;
    }

    private void softDeleteMissingProperties(Map<String, DataSourceObjectProperty> columnMap,
                                             Set<String> scannedColumns,
                                             Date scanTime) {
        for (DataSourceObjectProperty property : columnMap.values()) {
            if (!scannedColumns.contains(property.getColumnName())
                    && ObjectUtil.notEqual(property.getDeleted(), 1)) {
                LambdaUpdateWrapper<DataSourceObjectProperty> wrapper = new LambdaUpdateWrapper<>();
                wrapper.eq(DataSourceObjectProperty::getId, property.getId())
                        .set(DataSourceObjectProperty::getDeleted, 1)
                        .set(DataSourceObjectProperty::getUpdateTime, scanTime);
                propertyMapper.update(null, wrapper);
            }
        }
    }

    private void softDeleteMissingObjects(Map<String, DataSourceObject> existingObjectMap,
                                          Set<String> scannedKeys,
                                          Date scanTime) {
        for (DataSourceObject object : existingObjectMap.values()) {
            String key = SchemaMetaIntrospector.buildObjectKey(object.getTableSchema(), object.getTableName());
            if (!scannedKeys.contains(key) && ObjectUtil.notEqual(object.getDeleted(), 1)) {
                LambdaUpdateWrapper<DataSourceObject> wrapper = new LambdaUpdateWrapper<>();
                wrapper.eq(DataSourceObject::getId, object.getId())
                        .set(DataSourceObject::getDeleted, 1)
                        .set(DataSourceObject::getUpdateTime, scanTime);
                update(wrapper);
                softDeletePropertiesByObjectId(object.getId(), scanTime);
            }
        }
    }

    private void softDeletePropertiesByObjectId(String objectId, Date scanTime) {
        LambdaUpdateWrapper<DataSourceObjectProperty> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(DataSourceObjectProperty::getObjectId, objectId)
                .set(DataSourceObjectProperty::getDeleted, 1)
                .set(DataSourceObjectProperty::getUpdateTime, scanTime);
        propertyMapper.update(null, wrapper);
    }
}
