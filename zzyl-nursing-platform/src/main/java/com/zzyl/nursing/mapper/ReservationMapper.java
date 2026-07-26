package com.zzyl.nursing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zzyl.nursing.domain.Reservation;
import com.zzyl.nursing.vo.ReservationTimeCountVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {
    Integer countCancelledToday(@Param("memberId") Long memberId,
                                @Param("startTime") LocalDateTime startTime,
                                @Param("endTime") LocalDateTime endTime);

    Integer countActiveByTime(@Param("time") LocalDateTime time);

    List<ReservationTimeCountVo> selectRemainingCountByTime(@Param("startTime") LocalDateTime startTime,
                                                             @Param("endTime") LocalDateTime endTime);

    List<Reservation> selectMemberReservationPage(@Param("memberId") Long memberId,
                                                   @Param("status") Integer status);
}
