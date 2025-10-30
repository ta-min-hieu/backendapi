package com.ringme.superapp.web;

import com.ringme.superapp.api.common.CacheKey;
import com.ringme.superapp.api.config.Configuration4Burundi;
import com.ringme.superapp.api.utils.RSAEncryptUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Base64;
import java.util.UUID;

@Controller
@RequestMapping("/web")
public class WebHomeController {

    @GetMapping("/home")
    public String test() {
        return "index";
    }

    private static final String ALGORITHM = "AES";
    private static final String CIPHER_TRANSFORMATION = "AES/ECB/PKCS5Padding";

    @Autowired
    static Configuration4Burundi configuration4Burundi;

    public static void main(String[] args) throws Exception {
//        String userPhone = "+25768723959";
//        String uid = encrypt(userPhone, CacheKey.KEY);
//
//        //Ví
//        String pid = "SUPERAPP";
//        String sid = "SUPERAPP";
//        String type = CacheKey.PAYMENT_BY_MPS;
//        String amount = "0";
//        String pkg = "MYLUMITEL";
//        String tid = generateTransaction();
//        Long t = System.currentTimeMillis();
//
//        String data = "{\"uid\" : \"" + uid + "\"," +
//                "\"sid\": \"" + sid + "\"," +
//                "\"type\" : \"" + type + "\"," +
//                "\"amount\" : \"" + amount + "\"," +
//                "\"pkg\" : \"" + pkg + "\"," +
//                "\"tid\": \"" + tid + "\"," +
//                "\"t\": \"" + t + "\"}";
//
//        System.out.println("data : " + data);
//
//        //Mã hóa bằng partner token
//        String dataEncrypt = encrypt(data, CacheKey.SECRET_KEY);
//        System.out.println("dataEncrypt : " + dataEncrypt);
//
////        String dataDecrypt= decrypt("IVkVxMRZfrnx9ZFnya3qdH++eNRz+/4l86sco9MBQl7p084pMQ+URfyTWJ8/TLzAvR0MPAKBjAKpbpQVCHMyXkxByE/I345nCEhJjz2afVb1Q7bkf2baeQ/+5UjG0JoJU5OC8OO7SPpCTcZKDsq0E2242zZaoXwVrcuhbwHwoRUefax5DfBQSTCzeMPVLkYAO59NUTYMmg1u2GATeIf4b5pWneKCxXedydEd/2286sw", "pg3w83ik5ybl8rdhfr7b8egj7qyja5il");
////        String dataDecrypt= decrypt("IVkVxMRZfrnx9ZFnya3qdH++eNRz+/4l86sco9MBQl7p084pMQ+URfyTWJ8/TLzAvR0MPAKBjAKpbpQVCHMyXkxByE/I345nCEhJjz2afVb1Q7bkf2baeQ/+5UjG0JoJU5OC8OO7SPpCTcZKDsq0E2242zZaoXwVrcuhbwHwoRUefax5DfBQSTCzeMPVLkYAO59NUTYMmg1u2GATeIf4bxrlWSosVHTMi/yMQfKSFh8=", "pg3w83ik5ybl8rdhfr7b8egj7qyja5il");
//        String dataDecrypt= decrypt(dataEncrypt, CacheKey.SECRET_KEY);
//        System.out.println("dataDecrypt : " + dataDecrypt);
//
//        String url = "https://lumitelapi.ringme.vn/lumitel-api-v2/request-payment?pid=" + pid + "&data=" + dataEncrypt;
//
//        System.out.println("url : " + url);


        String res = "dryMCqfulphyTSHgUMdJvfcDhSUfNbgTSxGRuoV0vZ5LTAzJN+EEHFDOT92cGnWYfmpqplmopiUygLMDzm+aYHz0DHiXjYwBCv1IBWEbAftP0fR31ImKZhewpd9ru5zzciVa4g0jSiNiCYfv5Kwio3RMmkZHo43uQJqyRc0GkAOcobBNa14/ungUpJ3EToY3Cc6b2bWQjE8DTuulRfwOypptahfWrsZzsm9qDlBNLmKjNHZ7lEcjBRAKDYjz//P5dVhR1I1uBsMRYxjVwffYEVLUvQmR1cZhq3iqm9awMMZ7OaPMjYrLP+syi4W7vCiVLSlQKmMsrqIhdJiIP0noCIO27JAR4DMOk+s610h2RtnGE6PzPXQJYZFDNzPbW9Yc+k3nVwAHB4AwWFNPT8lq0Hckg3AiNlpz9I09Hq6dv3TfoiqwjqspUpCcdQ/YYofB7VBq0kMyxzrX/0Ob0ukxvC64FkBKZkoPFbSbAwCUdd4YQ0ZVoFSArOn8HoUmcIDoDhsN3o5fIFzKCpWxGC4k03Z4hl5TDJG+cr0BsIZPLN0InZ12iFzRhc8sjtt09+w4W1lvqOeVeeSYE/yMzOBMFaJl0VHk16/dXF+PV0YA/ehAVJ0FaRS0Y9f19opuVfS61BUkHpomyO/7n2egLE6fD5q3HHI8pi0BI/PStEDrd3A=&SIG=Jme1F8N2k4KWbvDz32NFK819NsbmuYcLsjlT63BrgrOlWMMPRM9NBTCUuh2B7FFQV0zOlURpQIvYngn2P4hI1HydnrfhSMYZPT3F7rNjwJTgEjH2cLU5LhPcVWYhuXXTZjhutddBWyGND50ePpcHPk45vKyjwEFDzv6xkccmBUhgkT1lrA4uSPrPL5LT3e7QeV%2BHOkinhW8ndW5b%2FSpM9%2BIogTcB20HCa4W3cbeIYKf0DdlFU2n0EdtwNdd2LU4jhW03iRg%2BpP27t2HBosjjyfNTDLEOmFe5ZBWi25pWHJOJWe5v46nt7geFYzEw%2F4OtV6HYbAlEdIcBwpeihgfYLT5yxyGDRGUMwojPgo4W3xzAVIFJ9FiXzhq8G33oXspMEbguJdKZzkFRMVgIzU%2FX66wKgaaA%2F%2BOqeTHEQcuQp4HrFSY68lSqyd2q3v16LYM6QnBPRuBA0ZRm2FR0Iuz2V9sZIKYl%2FUgOlPzQGyJU7LG6jp2wVquYEGYBkxdUCGXjZn5Fwe7qIJowHQebnWIkV1vI4d6BTUg4UsprroOftbnjqlWtep%2BKhTYl7TIbCn%2BsZRiBPodNhNPzH0uklkxmPFGkqZQvuDxVxRSR%2FhlLO6Qnvl0DSYWlE0kTh0rEzE%2BoEURP2SRWJtHxDc0v1ILD4aCOwit1U7HlM88coz8URgg%3D";

        PrivateKey privateKey = RSAEncryptUtil.getPrivateKeyFromString(configuration4Burundi.getPrivateKeyCP());
        String res1 = RSAEncryptUtil.decryptRSA(res, privateKey);

        System.out.println("res: " + res1);
    }

//    public static String decrypt(String encryptedData, String secretKey) throws Exception {
//        SecretKeySpec keySpec = getKeySpec(secretKey);
//        Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
//        cipher.init(Cipher.DECRYPT_MODE, keySpec);
//        byte[] decodedData = Base64.getDecoder().decode(encryptedData);
//        byte[] decryptedData = cipher.doFinal(decodedData);
//        return new String(decryptedData, StandardCharsets.UTF_8);
//    }

    public static String encrypt(String data, String secretKey) throws Exception {
        SecretKeySpec keySpec = getKeySpec(secretKey);
        Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, keySpec);
        byte[] encryptedData = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encryptedData);
    }

    private static SecretKeySpec getKeySpec(String secretKey) throws Exception {
        byte[] key = secretKey.getBytes(StandardCharsets.UTF_8);
        if (key.length != 32) {
            throw new IllegalArgumentException("Khóa phải có độ dài 32 byte (AES-256).");
        }
        return new SecretKeySpec(key, ALGORITHM);
    }

    public static String generateTransaction() {
        // Sử dụng UUID để tạo GUID ngẫu nhiên
        UUID guid = UUID.randomUUID();

        // Trả về chuỗi GUID với định dạng chuẩn (36 ký tự)
        return guid.toString();
    }
}
