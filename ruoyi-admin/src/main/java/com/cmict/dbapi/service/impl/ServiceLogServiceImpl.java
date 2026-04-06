package com.cmict.dbapi.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.dbapi.entity.DataApi;
import com.cmict.dbapi.entity.ServiceLog;
import com.cmict.dbapi.mapper.DataApiMapper;
import com.cmict.dbapi.mapper.ServiceLogMapper;
import com.cmict.dbapi.service.IDataApiService;
import com.cmict.dbapi.service.ServiceLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class ServiceLogServiceImpl implements ServiceLogService {

    @Autowired
    private ServiceLogMapper serviceLogMapper;



    @Autowired
    private DataApiMapper iDataApiMapper;

    @Autowired
    private IDataApiService iDataApiService;

    @Override
    public List<ServiceLog> getAllServiceLogs() {
        return serviceLogMapper.selectList(null);
    }

    @Override
    public ServiceLog getServiceLogById(Integer id) {
        return serviceLogMapper.selectById(id);
    }

    @Override
    public boolean addServiceLog(ServiceLog serviceLog) {
        return serviceLogMapper.insert(serviceLog) > 0;
    }

    @Override
    public boolean updateServiceLog(ServiceLog serviceLog) {
        return serviceLogMapper.updateById(serviceLog) > 0;
    }

    @Override
    public boolean deleteServiceLog(Integer id) {
        return serviceLogMapper.deleteById(id) > 0;
    }

    @Override
    public IPage<ServiceLog> getServiceLogsByConditions(String folderId, String serviceName, String user,
            String startTime, String endTime, Page<ServiceLog> page) {
         log.info("getServiceLogsByConditions begin ...");

        //根据folderId 查询ServiceID
        //iDataApiMapper
        LambdaQueryWrapper<DataApi>   dataApiQueryWrapper = new LambdaQueryWrapper<>();

        if(ObjectUtil.isNotEmpty(folderId)){
            dataApiQueryWrapper.eq(DataApi::getCatalogId,folderId);
        }
        dataApiQueryWrapper.eq(DataApi::getDeleted,0);

        List<DataApi> dataApiList = iDataApiMapper.selectList(dataApiQueryWrapper);
        List<String> serviceIds = new ArrayList<>();
        for(DataApi api : dataApiList){
            serviceIds.add(api.getApiCode());
        }

        QueryWrapper<ServiceLog> queryWrapper = new QueryWrapper<>();
        if (ObjectUtil.isNotEmpty(serviceIds)) {
            queryWrapper.in("service_id", serviceIds);
        }
        else{
            return new Page<>();
        }

        if (serviceName != null && !serviceName.isEmpty()) {
            queryWrapper.like("service_name", serviceName);
        }
        if (user != null && !user.isEmpty()) {
            queryWrapper.like("user", user);
        }
        if (startTime != null && !startTime.isEmpty() && endTime != null && !endTime.isEmpty()) {
            queryWrapper.between("created_at", startTime, endTime);
        }
        return serviceLogMapper.selectPage(page, queryWrapper);
    }

    @Override
    public List<Map<String, Object>> getMonitoringData(String startTime, String endTime) {
        QueryWrapper<ServiceLog> queryWrapper = new QueryWrapper<>();
        if (startTime != null && !startTime.isEmpty() && endTime != null && !endTime.isEmpty()) {
            queryWrapper.between("created_at", startTime, endTime);
        }

        List<ServiceLog> logs = serviceLogMapper.selectList(queryWrapper);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime start = LocalDateTime.parse(startTime, formatter);
        LocalDateTime end = LocalDateTime.parse(endTime, formatter);

        List<Map<String, Object>> result = Stream.iterate(start, t -> t.plusSeconds(1))
                .limit(ChronoUnit.SECONDS.between(start, end) + 1)
                .map(time -> {
                    List<ServiceLog> filteredLogs = logs.stream()
                            .filter(log -> {
                                LocalDateTime logTime = log.getCreatedAt().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDateTime();
                                return logTime.truncatedTo(ChronoUnit.SECONDS).equals(time);
                            })
                            .collect(Collectors.toList());

                    double averageResponseTime = filteredLogs.stream().mapToDouble(ServiceLog::getDuration).average()
                            .orElse(0);
                    long requestCount = filteredLogs.size();
                    long failureCount = filteredLogs.stream().filter(log -> "failure".equals(log.getStatus())).count();
                    long exceptionCount = filteredLogs.stream().filter(log -> log.getErrorMessage() != null).count();

                    Map<String, Object> data = new HashMap<>();
                    data.put("time", time.format(formatter));
                    data.put("averageResponseTime", averageResponseTime);
                    data.put("requestCount", requestCount);
                    data.put("failureCount", failureCount);
                    data.put("exceptionCount", exceptionCount);

                    return data;
                })
                .collect(Collectors.toList());

        return result;
    }

    @Override
    public void logRequest(String method, String apiCode, HttpServletRequest request,
            long startTime, long endTime, boolean success, String logMessage) {
        ServiceLog serviceLog = new ServiceLog();
        serviceLog.setMethod(method);
        serviceLog.setServiceId(apiCode);


        LambdaQueryWrapper<DataApi> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(DataApi::getApiCode,apiCode).last("limit 1");

        // 根据ServiceId获取ServiceName
        DataApi dataApi = iDataApiMapper.selectOne(lambdaQueryWrapper);
        if(dataApi != null){
            serviceLog.setServiceName(dataApi.getApiName());
        }
        else{
            serviceLog.setServiceName("未知接口");
        }
        // 获取用户
        serviceLog.setStartTime(new Date(startTime));
        serviceLog.setEndTime(new Date(endTime));
        serviceLog.setDuration((int) (endTime - startTime));

        // 根据授权编码获取用户
        serviceLog.setUser("");
        // 获取IP地址
        serviceLog.setIpAddress(request.getHeader("X-Real-IP"));
        serviceLog.setStatus(success ? "success" : "failure");
        serviceLog.setLogMessage(logMessage);
        serviceLog.setCreatedAt(new Date());
        addServiceLog(serviceLog);
    }

}