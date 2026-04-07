package com.cmict.dbapi.agent.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.agent.entity.MetadataSkill;
import com.cmict.dbapi.agent.model.ao.MetadataSkillParam;
import com.cmict.dbapi.agent.model.dto.MetadataSkillUpdateDTO;
import com.cmict.frame.mybatisplus.model.PageParam;

/**
 * 元数据技能 服务接口
 */
public interface IMetadataSkillService extends IService<MetadataSkill> {

    /**
     * 分页查询
     */
    Page<MetadataSkill> pageSkill(PageParam pageParam, MetadataSkillParam param);

    /**
     * 更新技能
     */
    boolean updateSkill(MetadataSkillUpdateDTO dto);

    /**
     * 删除技能（按ID列表）
     */
    boolean deleteSkill(java.util.List<Long> idList);

    /**
     * 根据技能编码查询（供后端内部调用）
     */
    MetadataSkill getBySkillCode(String skillCode);
}
