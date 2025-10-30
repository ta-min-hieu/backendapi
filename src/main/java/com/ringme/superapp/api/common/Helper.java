package com.ringme.superapp.api.common;

import com.ringme.superapp.api.dto.Page;
import com.ringme.superapp.api.helper.RingmeAuthenticationUser;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@Log4j2
public class Helper {
    private static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final String NUMBERS = "0123456789";

    public static <T> Page<T> pageHandler(List<T> list, int page, int size) {
        int fromIndex = page * size;
        int toIndex = Math.min(fromIndex + size, list.size());

        if (fromIndex >= list.size())
            return new Page<>(Collections.emptyList(), list.size());

        return new Page<>(list.subList(fromIndex, toIndex), list.size());
    }

    public static BigDecimal convertDouble2BigDecimal2f(Double input) {
        Long inputLog;
        try {
            inputLog = Math.round(input * 100);
        } catch (NumberFormatException ex) {
            inputLog = Long.valueOf("0");
        }
        return BigDecimal.valueOf(inputLog, 2);
    }

    public static String getLumicashTimestamp(String pattern) {
        LocalDateTime now = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);

        return now.format(formatter);
    }

    public static String getCurrentUsername() {
        try {
            RingmeAuthenticationUser ringmeAuthenticationUser = ((RingmeAuthenticationUser) SecurityContextHolder.getContext().getAuthentication());
            UserDetails userDetails = (UserDetails) ringmeAuthenticationUser.getPrincipal();
            return userDetails.getUsername();
        } catch (Exception e) {
            log.error(e);
        }
        return "";
    }

    public static boolean validateImageFile(MultipartFile file) {
        if (file.isEmpty()) {
            log.error("file is empty");
            return false;
        }
        // 2. Kiểm tra content type
        String contentType = file.getContentType();
        if (contentType == null ||
                !(contentType.equals("image/jpeg") ||
                contentType.equals("image/png")  ||
                contentType.equals("image/gif")  ||
                contentType.equals("image/webp"))) {
            log.error("Chỉ được upload file ảnh (jpg, png, gif, webp)");
            return false;
        }

        // 3. (Option) Kiểm tra đuôi file để tránh bypass
        String fileName = file.getOriginalFilename();
        if (fileName != null && !fileName.matches(".*\\.(jpg|jpeg|png|gif|webp)$")) {
            log.error("Tên file không hợp lệ, chỉ chấp nhận jpg/jpeg/png/gif/webp");
            return false;
        }

        return true;
    }

    public static String generateRandomNumbersString(int length) {
        Random random = new Random();
        StringBuilder sb = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            int randomIndex = random.nextInt(NUMBERS.length());
            char randomChar = NUMBERS.charAt(randomIndex);
            sb.append(randomChar);
        }

        return sb.toString();
    }

    public static boolean validatePhoneNumber(String phoneNumber) {
        if(phoneNumber == null)
            return false;
        if(!phoneNumber.startsWith("+257"))
            return false;

        return true;
    }
}
