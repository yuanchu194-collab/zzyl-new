package com.zzyl.nursing.service;

import com.zzyl.nursing.domain.Reservation;
import com.zzyl.nursing.dto.ReservationCreateDto;
import com.zzyl.nursing.vo.ReservationTimeCountVo;

import java.time.LocalDate;
import java.util.List;

public interface IReservationService {
    int getTodayCancelledCount();
    List<ReservationTimeCountVo> getRemainingCountByTime(LocalDate date);
    void createReservation(ReservationCreateDto createDto);
    List<Reservation> getMemberReservationPage(Integer status);
    void cancelReservation(Long id);
}
