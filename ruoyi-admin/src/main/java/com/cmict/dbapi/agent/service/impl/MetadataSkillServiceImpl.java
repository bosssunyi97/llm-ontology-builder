package com.cmict.dbapi.agent.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.agent.entity.MetadataSkill;
import com.cmict.dbapi.agent.mapper.MetadataSkillMapper;
import com.cmict.dbapi.agent.model.ao.MetadataSkillParam;
import com.cmict.dbapi.agent.model.dto.MetadataSkillUpdateDTO;
import com.cmict.dbapi.agent.service.IMetadataSkillService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.frame.mybatisplus.model.PageParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 元数据技能 服务实现
 */
@Slf4j
@Service
public class MetadataSkillServiceImpl extends ServiceImpl<MetadataSkillMapper, MetadataSkill>
        implements IMetadataSkillService {

    @Override
    public Page<MetadataSkill> pageSkill(PageParam pageParam, MetadataSkillParam param) {
        Page<MetadataSkill> page = new Page<>(pageParam.getCurrentPage(), pageParam.getPageSize());
        LambdaQueryWrapper<MetadataSkill> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(param.getSkillCode()), MetadataSkill::getSkillCode, param.getSkillCode())
                .like(StrUtil.isNotBlank(param.getSkillName()), MetadataSkill::getSkillName, param.getSkillName())
                .eq(StrUtil.isNotBlank(param.getDsId()), MetadataSkill::getDsId, param.getDsId())
                .orderByDesc(MetadataSkill::getCreateTime);
        return page(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateSkill(MetadataSkillUpdateDTO dto) {
        MetadataSkill exist = getById(dto.getId());
        if (exist == null) {
            throw new ParamErrorException("技能记录不存在");
        }
        // 名称唯一性校验（排除自身）
        long count = count(new LambdaQueryWrapper<MetadataSkill>()
                .eq(MetadataSkill::getSkillName, dto.getSkillName())
                .ne(MetadataSkill::getId, dto.getId()));
        if (count > 0) {
            throw new ParamErrorException("技能名称已存在：" + dto.getSkillName());
        }

        exist.setSkillName(dto.getSkillName())
                .setSkillContent(dto.getSkillContent())
                .setUpdateBy(AuthInfoUtil.getNickName())
                .setUpdateTime(new Date());
        return updateById(exist);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteSkill(List<Long> idList) {
        return removeBatchByIds(idList);
    }

    @Override
    public MetadataSkill getBySkillCode(String skillCode) {
        if (StrUtil.isBlank(skillCode)) {
            return null;
        }
        return baseMapper.selectBySkillCode(skillCode);
    }
}
