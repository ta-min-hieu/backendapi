package com.ringme.superapp.api.dto.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Payment1StepResDto {
    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    private String ResponseCode; // Mã kết quả
    private String ResponseMessage; // Mô tả kết quả
    private String TransDate; // Thời gian thực hiện yêu cầu
    private String TransAmount; // Số tiền giao dịch
    private String TransFee; // Phí giao dịch.
    private String RequestId; // Id yêu cầu.
    private String PaymentCode; // Mã giao dịch, dùng nếu cần refund
    private String TransactionId; // Id giao dịch thực hiện, dùng để đối soát
}
