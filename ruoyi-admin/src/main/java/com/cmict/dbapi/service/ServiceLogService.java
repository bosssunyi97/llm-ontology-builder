package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.dbapi.entity.ServiceLog;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

public interface ServiceLogService {
    List<ServiceLog> getAllServiceLogs();

    ServiceLog getServiceLogById(Integer id);

    boolean addServiceLog(ServiceLog serviceLog);

    boolean updateServiceLog(ServiceLog serviceLog);

    boolean deleteServiceLog(Integer id);

    IPage<ServiceLog> getServiceLogsByConditions(String folderId, String serviceName, String user,
            String startTime, String endTime, Page<ServiceLog> page);

    List<Map<String, Object>> getMonitoringData(String startTime, String endTime);

    void logRequest(String method, String apiCode, HttpServletRequest request,
            long startTime, long endTime, boolean success, String logMessage);
}