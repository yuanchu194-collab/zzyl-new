package com.zzyl.nursing.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.common.exception.base.BaseException;
import com.zzyl.nursing.context.MemberContextHolder;
import com.zzyl.nursing.domain.Reservation;
import com.zzyl.nursing.dto.ReservationCreateDto;
import com.zzyl.nursing.mapper.ReservationMapper;
import com.zzyl.nursing.service.IReservationService;
import com.zzyl.nursing.vo.ReservationTimeCountVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReservationServiceImpl extends ServiceImpl<ReservationMapper, Reservation> implements IReservationService {
    private static final int DAILY_CANCEL_LIMIT = 3;
    private static final int TIME_SLOT_CAPACITY = 6;

    @Override
    public int getTodayCancelledCount() {
        Long memberId = MemberContextHolder.getRequiredMemberId();
        LocalDate today = LocalDate.now();
        return baseMapper.countCancelledToday(memberId, today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    @Override
    public List<ReservationTimeCountVo> getRemainingCountByTime(LocalDate date) {
        LocalDate selectedDate = date == null ? LocalDate.now() : date;
        return baseMapper.selectRemainingCountByTime(selectedDate.atStartOfDay(), selectedDate.plusDays(1).atStartOfDay());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createReservation(ReservationCreateDto createDto) {
        validateCreateRequest(createDto);
        Long memberId = MemberContextHolder.getRequiredMemberId();
        if (getTodayCancelledCount() >= DAILY_CANCEL_LIMIT) {
            throw new BaseException("今日取消预约已达3次，暂不能继续预约");
        }
        if (baseMapper.countActiveByTime(createDto.getTime()) >= TIME_SLOT_CAPACITY) {
            throw new BaseException("该时间段已约满，请选择其他时间");
        }

        Reservation reservation = new Reservation();
        reservation.setMemberId(memberId);
        reservation.setName(createDto.getName());
        reservation.setMobile(createDto.getMobile());
        reservation.setTime(createDto.getTime());
        reservation.setVisitor(createDto.getVisitor());
        reservation.setType(createDto.getType());
        reservation.setStatus(0);
        save(reservation);
    }

    @Override
    public List<Reservation> getMemberReservationPage(Integer status) {
        return baseMapper.selectMemberReservationPage(MemberContextHolder.getRequiredMemberId(), status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelReservation(Long id) {
        Long memberId = MemberContextHolder.getRequiredMemberId();
        Reservation reservation = getOne(Wrappers.<Reservation>lambdaQuery()
                .eq(Reservation::getId, id)
                .eq(Reservation::getMemberId, memberId));
        if (reservation == null) {
            throw new BaseException("预约记录不存在或无权操作");
        }
        if (Integer.valueOf(2).equals(reservation.getStatus())) {
            throw new BaseException("该预约已取消");
        }
        reservation.setStatus(2);
        updateById(reservation);
    }

    private void validateCreateRequest(ReservationCreateDto createDto) {
        if (createDto == null || isBlank(createDto.getName()) || isBlank(createDto.getMobile())
                || isBlank(createDto.getVisitor()) || createDto.getTime() == null || createDto.getType() == null) {
            throw new BaseException("预约参数不完整");
        }
        if (!createDto.getMobile().matches("^1[3-9]\\d{9}$")) {
            throw new BaseException("手机号格式不正确");
        }
        if (createDto.getType() != 0 && createDto.getType() != 1) {
            throw new BaseException("预约类型不正确");
        }
        if (!createDto.getTime().isAfter(LocalDateTime.now())) {
            throw new BaseException("预约时间必须晚于当前时间");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
