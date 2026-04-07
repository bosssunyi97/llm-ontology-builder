package com.cmict.dbapi.agent.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.agent.entity.SysPrompt;
import com.cmict.dbapi.agent.mapper.SysPromptMapper;
import com.cmict.dbapi.agent.model.ao.SysPromptParam;
import com.cmict.dbapi.agent.model.dto.SysPromptAddDTO;
import com.cmict.dbapi.agent.model.dto.SysPromptUpdateDTO;
import com.cmict.dbapi.agent.service.ISysPromptService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.frame.mybatisplus.model.PageParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 系统提示词 服务实现
 */
@Slf4j
@Service
public class SysPromptServiceImpl extends ServiceImpl<SysPromptMapper, SysPrompt>
        implements ISysPromptService {

    @Override
    public Page<SysPrompt> pagePrompt(PageParam pageParam, SysPromptParam param) {
        Page<SysPrompt> page = new Page<>(pageParam.getCurrentPage(), pageParam.getPageSize());
        LambdaQueryWrapper<SysPrompt> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(param.getPromptCode()), SysPrompt::getPromptCode, param.getPromptCode())
                .like(StrUtil.isNotBlank(param.getPromptName()), SysPrompt::getPromptName, param.getPromptName())
                .orderByDesc(SysPrompt::getCreateTime);
        return page(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addPrompt(SysPromptAddDTO dto) {
        // 编码唯一性校验
        long count = count(new LambdaQueryWrapper<SysPrompt>()
                .eq(SysPrompt::getPromptCode, dto.getPromptCode()));
        if (count > 0) {
            throw new ParamErrorException("提示词编码已存在：" + dto.getPromptCode());
        }

        SysPrompt entity = new SysPrompt();
        entity.setPromptCode(dto.getPromptCode())
                .setPromptName(dto.getPromptName())
                .setPromptContent(dto.getPromptContent())
                .setCreateBy(AuthInfoUtil.getNickName())
                .setCreateTime(new Date())
                .setUpdateBy(AuthInfoUtil.getNickName())
                .setUpdateTime(new Date());
        return save(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updatePrompt(SysPromptUpdateDTO dto) {
        SysPrompt exist = getById(dto.getId());
        if (exist == null) {
            throw new ParamErrorException("提示词不存在");
        }
        // 编码唯一性校验（排除自身）
        long count = count(new LambdaQueryWrapper<SysPrompt>()
                .eq(SysPrompt::getPromptCode, dto.getPromptCode())
                .ne(SysPrompt::getId, dto.getId()));
        if (count > 0) {
            throw new ParamErrorException("提示词编码已存在：" + dto.getPromptCode());
        }

        exist.setPromptCode(dto.getPromptCode())
                .setPromptName(dto.getPromptName())
                .setPromptContent(dto.getPromptContent())
                .setUpdateBy(AuthInfoUtil.getNickName())
                .setUpdateTime(new Date());
        return updateById(exist);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePrompt(List<Long> idList) {
        return removeBatchByIds(idList);
    }

    @Override
    public SysPrompt getByPromptCode(String promptCode) {
        if (StrUtil.isBlank(promptCode)) {
            return null;
        }
        return baseMapper.selectByPromptCode(promptCode);
    }
}
