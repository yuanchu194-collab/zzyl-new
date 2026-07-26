package com.zzyl.nursing.controller.member;

import com.zzyl.common.core.controller.BaseController;
import com.zzyl.common.core.domain.AjaxResult;
import com.zzyl.nursing.dto.ReservationCreateDto;
import com.zzyl.nursing.service.IReservationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/member/reservation")
public class MemberReservationController extends BaseController {
    private final IReservationService reservationService;

    public MemberReservationController(IReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/cancelled-count")
    public AjaxResult cancelledCount() {
        return AjaxResult.success(reservationService.getTodayCancelledCount());
    }

    @GetMapping("/countByTime")
    public AjaxResult countByTime(@RequestParam(required = false) String time) {
        return AjaxResult.success(reservationService.getRemainingCountByTime(parseDate(time)));
    }

    @PostMapping
    public AjaxResult create(@RequestBody ReservationCreateDto createDto) {
        reservationService.createReservation(createDto);
        return AjaxResult.success();
    }

    @GetMapping("/page")
    public AjaxResult page(@RequestParam(required = false) Integer status) {
        startPage();
        return AjaxResult.success(getDataTable(reservationService.getMemberReservationPage(status)));
    }

    @PutMapping("/{id}/cancel")
    public AjaxResult cancel(@PathVariable Long id) {
        reservationService.cancelReservation(id);
        return AjaxResult.success();
    }

    private LocalDate parseDate(String time) {
        if (time == null || time.trim().isEmpty()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(time.trim().substring(0, 10));
        } catch (DateTimeParseException | IndexOutOfBoundsException exception) {
            throw new IllegalArgumentException("time 必须以 yyyy-MM-dd 开头");
        }
    }
}
