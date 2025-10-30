package com.ringme.superapp.api.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LumicashPayReward {
    @JsonProperty("ResponseCode")
    private String responseCode; //Mã kết quả xử lý giao dịch thanh toán.
    @JsonProperty("ResponseMessage")
    private String responseMessage; // Mô tả chi tiết kết quả xử lý giao dịch thanh toán.
    @JsonProperty("RequestId")
    private String requestId; // ID của yêu cầu mà đối tác gửi sang.
    @JsonProperty("TransCode")
    private String transCode; // Mã giao dịch của giao dịch thanh toán tại hệ thống Ví.
    @JsonProperty("TransDate")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyyMMddHHmmssSSS")
    private Date transDate; // Dùng LocalDateTime với định dạng chuẩn
    @JsonProperty("TransAmount")
    private Double transAmount; // Số tiền đã thanh toán. Format: ####.##
    @JsonProperty("TransFee")
    private Double transFee; // Số tiền phí của giao dịch thanh toán. Format: ####.##
}
