package com.ringme.superapp.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ringme.superapp.api.dto.response.LumicashPayReward;
import com.ringme.superapp.api.dto.response.Response;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.*;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.HashMap;
import java.util.Map;

@Log4j2
@Service
public class ApiServiceImpl implements ApiService {
    @Autowired
    private RestTemplate restTemplate;

    @Override
    public <T> ResponseEntity<T> callApi(
            String url,
            HttpMethod httpMethod,
            Map<String, String> headers,
            Object bodyRequest,
            TypeReference<T> responseType) {
        long start = System.currentTimeMillis();
        try {
            HttpHeaders httpHeaders = new HttpHeaders();
            if (headers != null) headers.forEach(httpHeaders::set);

            Object requestBody = bodyRequest;

            // Lấy Content-Type từ header
            String contentType = httpHeaders.getFirst(HttpHeaders.CONTENT_TYPE);
            // Xử lý application/x-www-form-urlencoded
            if ("application/x-www-form-urlencoded".equalsIgnoreCase(contentType)) {
                requestBody = convertToMultiValueMap(bodyRequest);
            }
            // Xử lý multipart/form-data
            if ("multipart/form-data".equalsIgnoreCase(contentType)) {
                requestBody = convertToMultipartMultiValueMap(bodyRequest);
            }

            HttpEntity<Object> entity = new HttpEntity<>(requestBody, httpHeaders);
            log.info("REQUEST | URL: {} | Method: {} | Headers: {} | Body: {}", url, httpMethod, httpHeaders, objectToJson(bodyRequest));

            ResponseEntity<String> responseEntity = restTemplate.exchange(url, httpMethod, entity, String.class);

            log.info("RESPONSE | Status: {} | Headers: {} | Body: {} | Exe: {} ms",
                    responseEntity.getStatusCode(), responseEntity.getHeaders(), objectToJson(responseEntity.getBody()), System.currentTimeMillis() - start);
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            T responseBody = null;
            try {
                responseBody = objectMapper.readValue(responseEntity.getBody(), responseType);
            } catch (Exception e) {
                log.error("CONVERT RESPONSE BODY ERROR | {}", e.getMessage(), e);
            }
            return new ResponseEntity<>(responseBody, responseEntity.getHeaders(), responseEntity.getStatusCode());
        } catch (HttpStatusCodeException e) {
            log.error("HTTP ERROR | Status: {} | Headers: {} | Body: {} | Exe: {} ms | Exception: {}",
                    e.getStatusCode(), e.getResponseHeaders(), e.getResponseBodyAsString(), System.currentTimeMillis() - start, e.getMessage(), e);
            return ResponseEntity.status(e.getRawStatusCode()).headers(e.getResponseHeaders()).body(null);
        } catch (UnknownHttpStatusCodeException e) {
            log.error("UNKNOWN HTTP STATUS ERROR | Status: {} | Headers: {} | Body: {} | Exe: {} ms | Exception: {}",
                    e.getRawStatusCode(), e.getResponseHeaders(), e.getResponseBodyAsString(), System.currentTimeMillis() - start, e.getMessage(), e);
            return ResponseEntity.status(e.getRawStatusCode()).headers(e.getResponseHeaders()).body(null);
        } catch (ResourceAccessException e) {
            log.error("RESOURCE ACCESS ERROR | Exe: {} ms | Exception: {}", System.currentTimeMillis() - start, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT).body(null);
        } catch (RestClientException e) {
            log.error("REST CLIENT ERROR | Exe: {} ms | Exception: {}", System.currentTimeMillis() - start, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(null);
        } catch (Exception e) {
            log.error("EXCEPTION OTHER | Exe: {} ms | Exception: {}", System.currentTimeMillis() - start, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @Override
    public <T> ResponseEntity<T> getJson(String url, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType) {
        if (headers == null) headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        return callApi(url, HttpMethod.GET, headers, bodyRequest, responseType);
    }

    @Override
    public <T> ResponseEntity<T> postJson(String url, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType) {
        if (headers == null) headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        return callApi(url, HttpMethod.POST, headers, bodyRequest, responseType);
    }

    @Override
    public <T> ResponseEntity<T> postForm(String url, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType) {
        if (headers == null) headers = new HashMap<>();
        headers.put("Content-Type", "application/x-www-form-urlencoded");
        return callApi(url, HttpMethod.POST, headers, bodyRequest, responseType);
    }

    @Override
    public <T> ResponseEntity<T> postMultiPartForm(String url, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType) {
        if (headers == null) headers = new HashMap<>();
        headers.put("Content-Type", "multipart/form-data");
        return callApi(url, HttpMethod.POST, headers, bodyRequest, responseType);
    }

    private String objectToJson(Object object) {
        if (object instanceof String) {
            return (String) object; // Nếu object đã là String, trả về nguyên gốc
        }
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            return objectMapper.writeValueAsString(object);
        } catch (Exception e) {
            return "Error converting object to JSON: " + e.getMessage();
        }
    }

    private static MultiValueMap<String, String> convertToMultiValueMap(Object bodyRequest) {
        if (bodyRequest == null) return null;
        MultiValueMap<String, String> formBody = new LinkedMultiValueMap<>();
        ObjectMapper objectMapper = new ObjectMapper();

        if (bodyRequest instanceof Map) {
            ((Map<?, ?>) bodyRequest).forEach((key, value) -> formBody.add(String.valueOf(key), String.valueOf(value)));
        } else {
            // Chuyển POJO thành Map<String, String>
            Map<String, String> paramMap = objectMapper.convertValue(bodyRequest, new TypeReference<Map<String, String>>() {
            });
            formBody.setAll(paramMap);
        }

        return formBody;
    }

    private static MultiValueMap<String, Object> convertToMultipartMultiValueMap(Object bodyRequest) {
        if (bodyRequest == null) return null;
        MultiValueMap<String, Object> multipartBody = new LinkedMultiValueMap<>();
        ObjectMapper objectMapper = new ObjectMapper();

        if (bodyRequest instanceof Map) {
            ((Map<?, ?>) bodyRequest).forEach((key, value) -> multipartBody.add(String.valueOf(key), value));
        } else {
            // Chuyển POJO thành Map<String, Object>
            Map<String, Object> paramMap = objectMapper.convertValue(bodyRequest, new TypeReference<Map<String, Object>>() {
            });
            multipartBody.setAll(paramMap);
        }

        return multipartBody;
    }
}
