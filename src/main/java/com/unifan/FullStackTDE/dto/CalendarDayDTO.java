package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarDayDTO {
    private int day;
    private LocalDate date;
    private String status;
    private long contributionsCount;
    private String tooltip;
}
