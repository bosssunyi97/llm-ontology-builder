package com.cmict.dbapi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.constant.DataSourceEnum;
import com.cmict.dbapi.constant.HookStatusEnum;
import com.cmict.dbapi.constant.MetricTypeEnum;
import com.cmict.dbapi.entity.*;
import com.cmict.dbapi.mapper.DataApiMapper;
import com.cmict.dbapi.mapper.IndicatorDatabindingMapper;
import com.cmict.dbapi.model.ao.IndicatorDatabindingParam;
import com.cmict.dbapi.model.dto.DataApiAddDTO;
import com.cmict.dbapi.model.dto.DataApiUpdateDTO;
import com.cmict.dbapi.model.dto.IndicatorDatabindingAddDTO;
import com.cmict.dbapi.model.dto.IndicatorValueDTO;
import com.cmict.dbapi.model.vo.DataApiDetails;
import com.cmict.dbapi.model.vo.IndicatorDatabindingVO;
import com.cmict.dbapi.model.vo.MetricIndicatorDataApiDetailsVO;
import com.cmict.dbapi.service.*;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.frame.core.exception.BusinessException;
import com.cmict.frame.core.util.cipher.Sm4Util;
import com.cmict.frame.mybatisplus.model.PageParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 指标数据绑定 服务实现类
 *
 * @author liuzenglu
 * @version 2025/12/16
 * @since 2025/12/16
 */
@Slf4j
@Service
public class IndicatorDatabindingServiceImpl extends ServiceImpl<IndicatorDatabindingMapper, IndicatorDatabinding> implements IIndicatorDatabindingService {

    // 默认数据源id
    @Value("${commondabaseid:1}")
    private String commondabaseid;

    /**
     * 明文 SQL 最大长度（解密后校验）
     */
    private static final int MAX_SQL_LENGTH = 50000;

    @Autowired
    private IDataApiService iDataApiService;

    @Autowired
    private IIndicatorMultipledataService iIndicatorMultipledataService;

    @Autowired
    private IApiMetricService apiMetricService;

    @Autowired
    private IApiCatalogService iApiCatalogService;

    @Autowired
    private DataApiMapper dataApiMapper;
    @Override
    public Page<IndicatorDatabindingVO> pageIndicatorDatabinding(PageParam cond, IndicatorDatabindingParam param) {
        //查询指标定义
        LambdaQueryWrapper<ApiMetric> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ObjectUtil.isNotNull(param.getCatalogId()), ApiMetric::getCatalogId, param.getCatalogId())
                .like(StrUtil.isNotBlank(param.getMetricName()), ApiMetric::getMetricName, param.getMetricName())
                .eq(StrUtil.isNotBlank(param.getDataSource()), ApiMetric::getDataSource, param.getDataSource())
                .eq(StrUtil.isNotBlank(param.getIndicatorType()), ApiMetric::getMetricType, param.getIndicatorType())
                .ge(StrUtil.isNotBlank(param.getCreatedStartTime()), ApiMetric::getCreateTime, param.getCreatedStartTime())
                .le(StrUtil.isNotBlank(param.getCreatedEndTime()), ApiMetric::getCreateTime, param.getCreatedEndTime())
                .eq(ApiMetric::getDeleted, 0)
                .orderByDesc(ApiMetric::getCreateTime);
        Page<ApiMetric> metricPage = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        Page<ApiMetric> resultPage = apiMetricService.page(metricPage, wrapper);

        //数据为空，直接返回空
        if (resultPage.getRecords().size() <= 0){
            return new Page<>();
        }

        if(resultPage.getRecords().isEmpty()) {
            //根据指标主键，查询出已经挂接的数据
            Page<IndicatorDatabindingVO> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
            page.setRecords(Collections.emptyList());
            page.setTotal(resultPage.getTotal());
            return page;
        }
        //查询指标定义主键
        List<Long> collect = resultPage.getRecords().stream().map(ApiMetric::getId).collect(Collectors.toList());
        //根据指标主键，查询出已经挂接的数据
        List<IndicatorDatabinding> indicatorDbList = baseMapper.selectList(new LambdaQueryWrapper<IndicatorDatabinding>().in(IndicatorDatabinding::getMetricId, collect));
        //根据指标主键，分组
        Map<Long, List<IndicatorDatabinding>> indicatorMap = indicatorDbList.stream().collect(Collectors.groupingBy(IndicatorDatabinding::getMetricId));
        log.info("indicatorMap：{}", indicatorMap);
        // 转换为VO
        Page<IndicatorDatabindingVO> voPage = new Page<>(resultPage.getCurrent(), resultPage.getSize(), resultPage.getTotal());
        List<IndicatorDatabindingVO> voList = resultPage.getRecords().stream().map(metric -> {
            IndicatorDatabindingVO vo = BeanUtil.copyProperties(metric, IndicatorDatabindingVO.class);
            List<IndicatorDatabinding> indicatorDatabindings = indicatorMap.get(metric.getId());
            log.info("indicatorDatabindings：{}", indicatorDatabindings);
            //数据挂接表里面有数据就是已挂接，没有数据就是未挂接
            if (CollectionUtil.isEmpty(indicatorDatabindings)){
                vo.setHookStatusName(HookStatusEnum.getNameByCode(HookStatusEnum.NOT_HOOK.getCode()));
                vo.setInputValue("-");
            }else {
                vo.setHookStatusName(HookStatusEnum.getNameByCode(HookStatusEnum.HOOK.getCode()));
                vo.setInputValue(indicatorDatabindings.get(0).getInputValue());
            }
            vo.setDataSourceName(DataSourceEnum.getNameByCode(metric.getDataSource()));
            vo.setMetricTypeName(MetricTypeEnum.getNameByCode(metric.getMetricType()));
            return vo;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;

    }

    @Override
    public MetricIndicatorDataApiDetailsVO getIndicatorDatabindingDetail(Long id){
        log.info("getIndicatorDatabindingDetail：{}", id.toString());


        MetricIndicatorDataApiDetailsVO metricIndicatorDataApiDetailsVO = new MetricIndicatorDataApiDetailsVO();
        //获取指标定义
        LambdaQueryWrapper<ApiMetric> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ApiMetric::getId, id)
                .eq(ApiMetric::getDeleted, 0);
        ApiMetric one = apiMetricService.getOne(wrapper);
        if(one == null){
            throw new BusinessException("指标定义不存在");
        }
        //根据主题主键，查询出主题名称
        ApiCatalog apiCatalog = iApiCatalogService.getById(one.getCatalogId());
        if (apiCatalog == null){
            throw new BusinessException("主题不存在");
        }
        metricIndicatorDataApiDetailsVO.setCatalogId(one.getCatalogId());
        metricIndicatorDataApiDetailsVO.setCatalogCode(apiCatalog.getCatalogCode());
        metricIndicatorDataApiDetailsVO.setCatalogName(apiCatalog.getCatalogName());
        metricIndicatorDataApiDetailsVO.setMetricId(one.getId());
        metricIndicatorDataApiDetailsVO.setMetricCode(one.getMetricCode());
        metricIndicatorDataApiDetailsVO.setMetricName(one.getMetricName());
        metricIndicatorDataApiDetailsVO.setMetricDefinition(one.getMetricDefinition());
        metricIndicatorDataApiDetailsVO.setMetricUnit(one.getMetricUnit());
        metricIndicatorDataApiDetailsVO.setDataSource(one.getDataSource());
        metricIndicatorDataApiDetailsVO.setMetricType(one.getMetricType());

        //获取指标数据绑定
        IndicatorDatabinding indicatorDatabinding = this.baseMapper.selectOne(new LambdaQueryWrapper<IndicatorDatabinding>().eq(IndicatorDatabinding::getMetricId, one.getId()));
        if (indicatorDatabinding != null){
            metricIndicatorDataApiDetailsVO.setHookStatus(indicatorDatabinding.getHookStatus());
            metricIndicatorDataApiDetailsVO.setInputValue(indicatorDatabinding.getInputValue());
            metricIndicatorDataApiDetailsVO.setRemark(indicatorDatabinding.getRemark());
            metricIndicatorDataApiDetailsVO.setId(indicatorDatabinding.getId());
        }
        //TODO获取多行数据,本版本先不做
        //查询服务接口数据
        if (indicatorDatabinding != null && StringUtils.isNotBlank(indicatorDatabinding.getDataApiCode())){
            DataApiDetails dataApiDetails = iDataApiService.getDataApiDetailsByApiCode(indicatorDatabinding.getDataApiCode());
            metricIndicatorDataApiDetailsVO.setDataApiDetails(dataApiDetails);
        }
        return metricIndicatorDataApiDetailsVO;

    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean addIndicatorDatabinding(IndicatorDatabindingAddDTO dto) throws Exception{
        log.info("开始新增指标数据绑定");

        // 统计计算类 SQL 字段前端加密后，这里统一解密
        decryptStatisticSql(dto);

        IndicatorDatabinding indicatorDatabinding = BeanUtil.copyProperties(dto, IndicatorDatabinding.class);
        indicatorDatabinding.createDefaultInfo();//雪花算法生成的主键
        indicatorDatabinding.setHookStatus(HookStatusEnum.HOOK.getCode());//已挂载
        indicatorDatabinding.setDataApiCode(dto.getCatalogCode()+"-"+dto.getMetricCode());
        // 设置创建人信息
        indicatorDatabinding.setCreatorId(AuthInfoUtil.getUserId());
        indicatorDatabinding.setCreator(AuthInfoUtil.getNickName());
        indicatorDatabinding.setTenantId(AuthInfoUtil.getTenantId());

        //先新增数据挂接表,此数据挂接表里面的数据只有手工录入的数据，统计计算数据在数据接口表里面
        this.save(indicatorDatabinding);//只是存储了一个记录

        //再新增数据接口表和参数表
        DataApiAddDTO dataApiAddDTO = new DataApiAddDTO();
        dataApiAddDTO.setApiName(dto.getCatalogName()+"-"+dto.getMetricName()); //接口名称 = 主题名称-指标名称
        dataApiAddDTO.setApiCode(dto.getCatalogCode()+"-"+dto.getMetricCode()); //接口编码 = 主题编码-指标编码
        dataApiAddDTO.setScripted(0);
        dataApiAddDTO.setAnonymous(1);
        dataApiAddDTO.setOpenFlag(1);
        dataApiAddDTO.setDisabled(dto.getDisabled());//是否发布接口
        dataApiAddDTO.setCacheDuration(0);//数据缓存有效时间不能小于0
        dataApiAddDTO.setCatalogId(dto.getCatalogId());
        if (DataSourceEnum.MANUAL_INPUT.getCode().equals(dto.getDataSource())){//人工录入
            if (MetricTypeEnum.SINGLE_LEVEL.getCode().equals(dto.getMetricType())){
                //开始封装接口数据
                dataApiAddDTO.setDsId(commondabaseid);//使用默认数据源
                dataApiAddDTO.setExecutedSql("select input_value from t_indicator_databinding where catalog_id=" + dto.getCatalogId() + " and metric_id=" +dto.getMetricId());
                dataApiAddDTO.setCountSql(null);
                dataApiAddDTO.setRequestMethod(dto.getRequestMethod());
                dataApiAddDTO.setResultType(dto.getResultType());
                dataApiAddDTO.setRemark(DataSourceEnum.MANUAL_INPUT.getName()+MetricTypeEnum.SINGLE_LEVEL.getName());
                dataApiAddDTO.setDsName("默认数据库");
                dataApiAddDTO.setRecordNum(dto.getRecordNum());
            }else if (MetricTypeEnum.MULTI_LEVEL.getCode().equals(dto.getMetricType())){
                return false;
                //TODO 此版本先不做多行数据录入
//                List<IndicatorMultipledata> multipledataList = getFileIndicatorMultipleData(dto, indicatorDatabinding);
//                //录入多行数据
//                iIndicatorMultipledataService.saveBatch(multipledataList);
//                //开始封装接口数据
//                dataApiAddDTO.setDsId(commondabaseid);
//                dataApiAddDTO.setExecutedSql("select input_value,indicator_wd form t_indicator_databinding where catalog_id=" + dto.getCatalogId() + " and indicator_id=" +dto.getIndicatorId());
//                dataApiAddDTO.setCountSql(null);
//                dataApiAddDTO.setRequestMethod(dto.getRequestMethod());
//                dataApiAddDTO.setResultType(dto.getResultType());
//                dataApiAddDTO.setRemark(DataSourceEnum.MANUAL_INPUT.getName()+MetricTypeEnum.MULTI_LEVEL.getName());
//                dataApiAddDTO.setDsName("默认数据库");
//                dataApiAddDTO.setRecordNum(0);
            }
        }else if (DataSourceEnum.STATISTIC_CALCULATION.getCode().equals(indicatorDatabinding.getDataSource())){//统计计算，不用区分单值还是多值，都是写自定义sql
            dataApiAddDTO.setDsId(dto.getDsId());
            dataApiAddDTO.setExecutedSql(dto.getExecutedSql());
            dataApiAddDTO.setCountSql(dto.getCountSql());
            dataApiAddDTO.setRequestMethod(dto.getRequestMethod());
            dataApiAddDTO.setResultType(dto.getResultType());
            dataApiAddDTO.setRemark(DataSourceEnum.STATISTIC_CALCULATION.getName());
            dataApiAddDTO.setDsName(dto.getDsName());
            dataApiAddDTO.setRecordNum(dto.getRecordNum());
            dataApiAddDTO.setParams(dto.getParams());
        }else {
            throw new ParamErrorException("数据来源类型错误");
        }
        //执行添加接口服务
        return iDataApiService.addDataApi(dataApiAddDTO);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean updateIndicatorDatabinding(IndicatorDatabindingAddDTO dto) throws Exception{
        log.info("开始更新指标数据绑定");

        // 统计计算类 SQL 字段前端加密后，这里统一解密
        decryptStatisticSql(dto);

        IndicatorDatabinding indicatorDatabinding = BeanUtil.copyProperties(dto, IndicatorDatabinding.class);
        IndicatorDatabinding existing = getById(dto.getId());
        if (existing == null || ObjectUtil.equal(existing.getDeleted(), 1)) {
            throw new ParamErrorException("指标数据绑定不存在或已被删除");
        }
        indicatorDatabinding.setDataApiCode(dto.getCatalogCode()+"-"+dto.getMetricCode());
        // 设置更新人信息
        indicatorDatabinding.setModifierId(AuthInfoUtil.getUserId());
        indicatorDatabinding.setModifier(AuthInfoUtil.getNickName());
        indicatorDatabinding.setUpdatedTime(new Date());
        //先更新数据挂接表,此数据挂接表里面的数据只有手工录入的数据，统计计算数据在数据接口表里面
        this.updateById(indicatorDatabinding);

        LambdaUpdateWrapper<DataApi> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(DataApi::getApiCode, existing.getDataApiCode());
        updateWrapper.eq(DataApi::getDeleted, 0);
        DataApi dataApi = dataApiMapper.selectOne(updateWrapper);
        if (dataApi == null) {
            throw new ParamErrorException("数据接口不存在");
        }


        //更新数据接口表和参数表
        DataApiUpdateDTO dataApiUpdateDTO = new DataApiUpdateDTO();
        dataApiUpdateDTO.setApiName(dto.getCatalogName()+"-"+dto.getMetricName());//接口名称 = 父级主题名称-指标名称
        dataApiUpdateDTO.setApiCode(dto.getCatalogCode()+"-"+dto.getMetricCode());//接口编码 = 父级主题编码-指标编码
        dataApiUpdateDTO.setScripted(0);
        dataApiUpdateDTO.setAnonymous(1);
        dataApiUpdateDTO.setOpenFlag(1);
        dataApiUpdateDTO.setDisabled(dto.getDisabled());//是否发布接口
        dataApiUpdateDTO.setCacheDuration(0);//数据缓存有效时间不能小于0
        dataApiUpdateDTO.setCatalogId(dto.getCatalogId());
        dataApiUpdateDTO.setId(dataApi.getId());


        if (DataSourceEnum.MANUAL_INPUT.getCode().equals(dto.getDataSource())){//人工录入
            if (MetricTypeEnum.SINGLE_LEVEL.getCode().equals(dto.getMetricType())){
                //开始封装接口数据
                dataApiUpdateDTO.setDsId(commondabaseid);
                dataApiUpdateDTO.setExecutedSql("select input_value from t_indicator_databinding where deleted=0 and catalog_id=" + dto.getCatalogId() + " and metric_id=" +dto.getMetricId());
                dataApiUpdateDTO.setCountSql(null);
                dataApiUpdateDTO.setRequestMethod(dto.getRequestMethod());
                dataApiUpdateDTO.setResultType(dto.getResultType());
                dataApiUpdateDTO.setRemark(DataSourceEnum.MANUAL_INPUT.getName()+MetricTypeEnum.SINGLE_LEVEL.getName());
                dataApiUpdateDTO.setDsName("默认数据库");
                dataApiUpdateDTO.setRecordNum(0);
            }else if (MetricTypeEnum.MULTI_LEVEL.getCode().equals(dto.getMetricType())){
                return false;
                //TODO 此版本先不做多行数据录入
//                List<IndicatorMultipledata> multipledataList = getFileIndicatorMultipleData(dto, indicatorDatabinding);
//                //先删除历史数据，再新增
//                LambdaUpdateWrapper<IndicatorMultipledata> updateWrapper = new LambdaUpdateWrapper<>();
//                updateWrapper.eq(IndicatorMultipledata::getIndicatorDatabindingId, dto.getId());//当前指标数据绑定表的主键id
//                iIndicatorMultipledataService.remove(updateWrapper);
//                //录入多行数据
//                iIndicatorMultipledataService.saveBatch(multipledataList);
//                //开始封装接口数据
//                dataApiUpdateDTO.setDsId(commondabaseid);
//                dataApiUpdateDTO.setExecutedSql("select input_value,indicator_wd form t_indicator_multipledata where deleted=0 and indicator_databinding_id=" + dto.getId());
//                dataApiUpdateDTO.setCountSql(null);
//                dataApiUpdateDTO.setRequestMethod(dto.getRequestMethod());
//                dataApiUpdateDTO.setResultType(dto.getResultType());
//                dataApiUpdateDTO.setRemark("指标绑定多值数据");
//                dataApiUpdateDTO.setDsName("默认数据库");
//                dataApiUpdateDTO.setRecordNum(0);
            }
        }else if (DataSourceEnum.STATISTIC_CALCULATION.getCode().equals(indicatorDatabinding.getDataSource())){//统计计算，不用区分单值还是多值，都是写自定义sql
            this.updateById(indicatorDatabinding);
            dataApiUpdateDTO.setDsId(dto.getDsId());
            dataApiUpdateDTO.setExecutedSql(dto.getExecutedSql());
            dataApiUpdateDTO.setCountSql(dto.getCountSql());
            dataApiUpdateDTO.setRequestMethod(dto.getRequestMethod());
            dataApiUpdateDTO.setResultType(dto.getResultType());
            dataApiUpdateDTO.setRemark(DataSourceEnum.STATISTIC_CALCULATION.getName());
            dataApiUpdateDTO.setDsName(dto.getDsName());
            dataApiUpdateDTO.setRecordNum(dto.getRecordNum());
            dataApiUpdateDTO.setParams(dto.getParams());//自定义参数
        }else {
            throw new ParamErrorException("数据来源类型错误");
        }
        //执行更新接口服务
        return iDataApiService.updateDataApi(dataApiUpdateDTO);
    }


    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean deleteIndicatorDatabinding(List<Long> idList) {
        List<IndicatorDatabinding> list = listByIds(idList);
        if (ObjectUtil.isEmpty(list)) {
            return false;
        }

        // 批量逻辑删除
        list.forEach(item -> {
            item.setDeleted(1);
            item.setModifierId(AuthInfoUtil.getUserId());
            item.setModifier(AuthInfoUtil.getNickName());
            item.setUpdatedTime(new Date());
        });
        //TODO 删除服务接口和参数
        return updateBatchById(list);
    }

    /**
     * 仅对“统计计算”来源的 SQL 字段做解密。
     *
     * <p>前端加密后传入：`executedSql`、`countSql` 均为 SM4(Base64) 密文。</p>
     */
    private void decryptStatisticSql(IndicatorDatabindingAddDTO dto) {
        if (dto == null) {
            return;
        }
        if (!DataSourceEnum.STATISTIC_CALCULATION.getCode().equals(dto.getDataSource())) {
            return;
        }

        // executedSql 必传（统计计算），countSql 允许为空
        if (StrUtil.isBlank(dto.getExecutedSql())) {
            throw new ParamErrorException("执行sql不能为空");
        }
        dto.setExecutedSql(decryptOrThrow(dto.getExecutedSql(), "executedSql"));

        if (StrUtil.isNotBlank(dto.getCountSql())) {
            dto.setCountSql(decryptOrThrow(dto.getCountSql(), "countSql"));
        }

        // 解密后再做明文长度校验，避免密文膨胀导致 DTO 校验误伤
        if (StrUtil.isNotBlank(dto.getExecutedSql()) && dto.getExecutedSql().length() > MAX_SQL_LENGTH) {
            throw new ParamErrorException("执行sql长度不能超过" + MAX_SQL_LENGTH + "个字符");
        }
        if (StrUtil.isNotBlank(dto.getCountSql()) && dto.getCountSql().length() > MAX_SQL_LENGTH) {
            throw new ParamErrorException("计数sql长度不能超过" + MAX_SQL_LENGTH + "个字符");
        }
    }

    private String decryptOrThrow(String cipherText, String fieldName) {
        try {
            return Sm4Util.decode(cipherText, Sm4Util.LOGIN_KEY);
        } catch (Exception e) {
            // 不打印密文/明文，避免泄露
            log.warn("{} 解密失败", fieldName, e);
            throw new ParamErrorException(fieldName + "解密失败");
        }
    }

    private  List<IndicatorMultipledata> getFileIndicatorMultipleData(IndicatorDatabindingAddDTO dto, IndicatorDatabinding indicatorDatabinding) {
        //先处理文件中的数据。将数据封装成List，里面的数据对面是 数据维度，value是具体数值
        List<IndicatorValueDTO> fileValueList = this.processExcel(dto.getFile(), dto.getMetricWdId());
        List<IndicatorMultipledata> multipledataList = new ArrayList<>();
        for (IndicatorValueDTO item : fileValueList){
            IndicatorMultipledata multipledata = new IndicatorMultipledata();
            multipledata.createDefaultInfo();
            multipledata.setIndicatorDatabindingId(indicatorDatabinding.getId());//主表 id
            multipledata.setInputValue(item.getIndexValue());//具体数值
            multipledata.setIndicatorWd(item.getWdName());//维度
            multipledata.setCreatorId(AuthInfoUtil.getUserId());
            multipledata.setCreator(AuthInfoUtil.getNickName());
            multipledata.setTenantId(AuthInfoUtil.getTenantId());
            multipledataList.add(multipledata);
        }
        return multipledataList;
    }

    public List<IndicatorValueDTO> processExcel(MultipartFile file,String indicatorWdId){
        //TODO 获取指标维度
        log.info("开始处理文件数据,indicatorWdId={}",indicatorWdId);
        List<String> wdNames = new ArrayList<>();
        if (CollectionUtil.isEmpty(wdNames)){
            throw new ParamErrorException("指标维度不能为空");
        }
        //解析文件数据
        List<IndicatorValueDTO> indexValues = new ArrayList<>();
        try (InputStream inputStream = file.getInputStream(); Workbook workbook = WorkbookFactory.create(inputStream)) {
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                String sheetName = workbook.getSheetName(i);
                if (sheetName.equals("选择项")) {
                    continue;
                }
                //第1行是指标名称indexNames
                Row headerRow = sheet.getRow(0);
                List<String> indexNames = new ArrayList<>();
                for (int col = 1; col <= headerRow.getLastCellNum() - 1; col++) {
                    Cell cell = headerRow.getCell(col);//指标名称,列
                    if (cell == null || cell.getCellType() != CellType.STRING || cell.getStringCellValue().isEmpty()) {
                        continue;
                    }
                    // 去掉换行符，去除回车,去除前后空格,并添加到列表中
                    String headerValue = cell.getStringCellValue().replace("\n", "").replace("\r", "").trim();
                    //Todo 这里可以校验headerValue 是否和库里的指标名称相等
                    indexNames.add(headerValue);
                }
                //检验模版的准确性
                // 从第二行开始是维度数据（每一行是一个维度）
                for (int rowIndex = 8; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                    Row row = sheet.getRow(rowIndex);
                    if (row == null) {
                        continue;
                    }
                    // 获取维度名（第一列）
                    Cell deptCell = row.getCell(0);
                    if (deptCell == null || deptCell.getCellType() != CellType.STRING) {
                        continue;
                    }
                    //检查维度名称是否存在
                    String wdName = deptCell.getStringCellValue();
                    if (! wdNames.contains(wdName)){
                        log.error("维度名称不存在：{}", wdName);
                        throw new ParamErrorException("维度名称不存在,请修改Excel" + wdName);
                    }
                    // 遍历每个指标值（每一列是一个指标）
                    for (int colIndex = 0; colIndex < indexNames.size(); colIndex++) {
                        Cell valueCell = row.getCell(colIndex + 1); // 数据从第1列开始
                        if (valueCell == null ||
                                valueCell.getCellType() == CellType.BLANK ||
                                (valueCell.getCellType() == CellType.STRING && "".equals(valueCell.getStringCellValue().trim()))) {
                            continue;
                        }
                        //获取具体的值
                        String value = valueCell.getStringCellValue();
//                        //获取当前列指标名称
//                        String indexName = indexNames.get(colIndex);
                        //封装数据
                        IndicatorValueDTO indexValue = new IndicatorValueDTO();
                        indexValue.setWdName(wdName);
                        indexValue.setIndexValue(value);
                        indexValues.add(indexValue);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("模版校验失败: " + e.getMessage(), e);
        }
        return indexValues;
    }
//    @Transactional(rollbackFor = Exception.class)
//    @Override
//    public boolean hookIndicatorDatabinding(List<Long> idList) {
//        List<IndicatorDatabinding> list = listByIds(idList);
//        if (ObjectUtil.isEmpty(list)) {
//            return false;
//        }
//
//        // 批量设置挂接状态为已挂接
//        list.forEach(item -> {
//            item.setHookStatus(1);
//            item.setModifierId(AuthInfoUtil.getUserId());
//            item.setModifier(AuthInfoUtil.getNickName());
//            item.setUpdatedTime(new Date());
//        });
//        return updateBatchById(list);
//    }
//
//    @Transactional(rollbackFor = Exception.class)
//    @Override
//    public boolean unhookIndicatorDatabinding(List<Long> idList) {
//        List<IndicatorDatabinding> list = listByIds(idList);
//        if (ObjectUtil.isEmpty(list)) {
//            return false;
//        }
//
//        // 批量设置挂接状态为未挂接
//        list.forEach(item -> {
//            item.setHookStatus(0);
//            item.setModifierId(AuthInfoUtil.getUserId());
//            item.setModifier(AuthInfoUtil.getNickName());
//            item.setUpdatedTime(new Date());
//        });
//        return updateBatchById(list);
//    }
}