package com.ringme.superapp.api.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ringme.superapp.api.dto.response.LumicashPayReward;
import com.ringme.superapp.api.dto.response.Response;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.util.Map;

public interface ApiService {
    <T> ResponseEntity<T> callApi(String url, HttpMethod httpMethod, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType);

    <T> ResponseEntity<T> getJson(String url, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType);

    <T> ResponseEntity<T> postJson(String url, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType);

    <T> ResponseEntity<T> postForm(String url, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType);

    <T> ResponseEntity<T> postMultiPartForm(String url, Map<String, String> headers, Object bodyRequest, TypeReference<T> responseType);
}
