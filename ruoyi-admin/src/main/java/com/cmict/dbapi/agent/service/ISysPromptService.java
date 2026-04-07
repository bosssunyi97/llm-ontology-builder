package com.cmict.dbapi.agent.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.agent.entity.SysPrompt;
import com.cmict.dbapi.agent.model.ao.SysPromptParam;
import com.cmict.dbapi.agent.model.dto.SysPromptAddDTO;
import com.cmict.dbapi.agent.model.dto.SysPromptUpdateDTO;
import com.cmict.frame.mybatisplus.model.PageParam;

/**
 * 系统提示词 服务接口
 */
public interface ISysPromptService extends IService<SysPrompt> {

    /**
     * 分页查询提示词
     */
    Page<SysPrompt> pagePrompt(PageParam pageParam, SysPromptParam param);

    /**
     * 新增提示词
     */
    boolean addPrompt(SysPromptAddDTO dto);

    /**
     * 更新提示词
     */
    boolean updatePrompt(SysPromptUpdateDTO dto);

    /**
     * 删除提示词（按ID列表）
     */
    boolean deletePrompt(java.util.List<Long> idList);

    /**
     * 根据提示词编码查询（供后端内部调用）
     */
    SysPrompt getByPromptCode(String promptCode);
}
