package com.cmict.dbapi.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.dbapi.agent.entity.SysPrompt;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 系统提示词 Mapper
 */
@Mapper
public interface SysPromptMapper extends BaseMapper<SysPrompt> {

    /**
     * 根据提示词编码查询（供内部调用）
     */
    @Select("SELECT * FROM t_sys_prompt WHERE prompt_code = #{promptCode} LIMIT 1")
    SysPrompt selectByPromptCode(@Param("promptCode") String promptCode);
}
