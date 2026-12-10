package com.fci.store.dto.query;

import com.fci.common.api.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
public class CounterShiftQuery extends PageQuery {

    @Schema(description = "门店ID", defaultValue = "1", example = "1")
    private Long storeId;

    @Schema(description = "班次日期", defaultValue = "2026-12-08", example = "2026-12-08")
    private LocalDate shiftDate;

    @Schema(description = "班次时段：早班 中班 晚班", defaultValue = "早班", example = "早班")
    private String shiftTime;
}