package com.ringme.superapp.api.dto.layout;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LayoutMiniApp implements Serializable {
    private Long id;
    private String image;
    private String deeplink;
    private String title;
    private Integer status;
    private Integer pId;
    private Integer screenType;
    private Integer headerStyle;
    private Integer type;
    private Integer isMiniAppWeb;
    private String bannerWeb;
}
