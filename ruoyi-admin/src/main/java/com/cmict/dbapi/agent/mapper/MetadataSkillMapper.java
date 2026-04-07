package com.cmict.dbapi.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.dbapi.agent.entity.MetadataSkill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 元数据技能 Mapper
 */
@Mapper
public interface MetadataSkillMapper extends BaseMapper<MetadataSkill> {

    /**
     * 根据技能编码查询（供内部调用）
     */
    @Select("SELECT * FROM t_metadata_skill WHERE skill_code = #{skillCode} LIMIT 1")
    MetadataSkill selectBySkillCode(@Param("skillCode") String skillCode);
}
