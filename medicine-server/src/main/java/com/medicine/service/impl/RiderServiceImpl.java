package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.constant.RiderConstant;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.RiderMapper;
import com.medicine.pojo.dto.RiderDTO;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.service.RiderService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** 骑手资料和接单状态管理实现。 */
@Service
public class RiderServiceImpl extends ServiceImpl<RiderMapper, Rider> implements RiderService {
    private final RiderMapper riderMapper;

    /** 注入骑手持久化 Mapper。 */
    public RiderServiceImpl(RiderMapper riderMapper) {
        this.riderMapper = riderMapper;
    }

    /** 按编号、姓名、手机号和状态分页查询骑手，并转换为展示模型。 */
    @Override
    public PageVO<RiderVO> listRiders(long current, long size, String keyword, String status) {
        // 关键字同时匹配业务编号、姓名和手机号，分页大小限制为最多 100。
        LambdaQueryWrapper<Rider> wrapper = new LambdaQueryWrapper<Rider>()
                .eq(StringUtils.hasText(status), Rider::getStatus, status)
                .and(StringUtils.hasText(keyword), nested -> nested.like(Rider::getName, keyword)
                        .or().like(Rider::getPhone, keyword)
                        .or().like(Rider::getRiderNo, keyword))
                .orderByAsc(Rider::getStatus)
                .orderByDesc(Rider::getId);
        IPage<Rider> page = page(new Page<Rider>(Math.max(current, 1), Math.min(Math.max(size, 1), 100)), wrapper);
        List<RiderVO> records = page.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        return PageVO.<RiderVO>builder().current(page.getCurrent()).size(page.getSize())
                .total(page.getTotal()).pages(page.getPages()).records(records).build();
    }

    /** 校验手机号唯一性，生成骑手编号并创建默认空闲的新骑手。 */
    @Override
    @Transactional
    public RiderVO createRider(RiderDTO dto) {
        // 手机号承担骑手业务唯一标识之一，新增前先给出友好的重复提示。
        ensurePhoneAvailable(dto.getPhone(), null);
        LocalDateTime now = LocalDateTime.now();
        Rider rider = Rider.builder()
                .riderNo("RDR" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase())
                .name(dto.getName().trim())
                .phone(dto.getPhone())
                .status(RiderConstant.AVAILABLE)
                .createTime(now)
                .updateTime(now)
                .build();
        riderMapper.insert(rider);
        return toVo(rider);
    }

    /** 锁定骑手并校验非配送中状态后，更新姓名和唯一手机号。 */
    @Override
    @Transactional
    public RiderVO updateRider(Long riderId, RiderDTO dto) {
        // 锁行后检查忙碌状态，避免配送途中改变订单联系人信息。
        Rider rider = riderMapper.selectByIdForUpdate(riderId);
        if (rider == null) throw riderNotFound();
        if (RiderConstant.DELIVERING.equals(rider.getStatus())) {
            throw new BusinessException("RIDER_BUSY", "配送中的骑手不能修改资料");
        }
        ensurePhoneAvailable(dto.getPhone(), riderId);
        riderMapper.update(null, new LambdaUpdateWrapper<Rider>()
                .eq(Rider::getId, riderId)
                .set(Rider::getName, dto.getName().trim())
                .set(Rider::getPhone, dto.getPhone())
                .set(Rider::getUpdateTime, LocalDateTime.now()));
        rider.setName(dto.getName().trim());
        rider.setPhone(dto.getPhone());
        return toVo(rider);
    }

    /** 锁定骑手并阻止手动修改配送中状态，然后更新可人工设置的工作状态。 */
    @Override
    @Transactional
    public RiderVO updateStatus(Long riderId, String status) {
        // DELIVERING 状态只允许订单流程自动进入和退出。
        Rider rider = riderMapper.selectByIdForUpdate(riderId);
        if (rider == null) throw riderNotFound();
        if (RiderConstant.DELIVERING.equals(rider.getStatus())) {
            throw new BusinessException("RIDER_BUSY", "配送中的骑手不能手动切换状态");
        }
        riderMapper.update(null, new LambdaUpdateWrapper<Rider>()
                .eq(Rider::getId, riderId)
                .set(Rider::getStatus, status)
                .set(Rider::getUpdateTime, LocalDateTime.now()));
        rider.setStatus(status);
        return toVo(rider);
    }

    /** 校验手机号没有被另一名骑手占用，编辑时排除当前骑手 ID。 */
    private void ensurePhoneAvailable(String phone, Long excludedId) {
        LambdaQueryWrapper<Rider> wrapper = new LambdaQueryWrapper<Rider>().eq(Rider::getPhone, phone);
        if (excludedId != null) wrapper.ne(Rider::getId, excludedId);
        if (riderMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("RIDER_PHONE_EXISTS", "该手机号已绑定其他骑手");
        }
    }

    /** 将持久化实体转换为返回前端的展示模型。 */
    private RiderVO toVo(Rider rider) {
        RiderVO vo = new RiderVO();
        BeanUtils.copyProperties(rider, vo);
        return vo;
    }

    /** 创建统一的骑手不存在业务异常。 */
    private BusinessException riderNotFound() {
        return new BusinessException("RIDER_NOT_FOUND", "骑手不存在");
    }
}
