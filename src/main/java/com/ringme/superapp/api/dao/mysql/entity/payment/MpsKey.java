package com.ringme.superapp.api.dao.mysql.entity.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class MpsKey {
    private Integer id;
    private String sub;
    private String privateKeyCP;
    private String publicKeyCP;
    private String publicKeyVT;
}
